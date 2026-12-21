#!/usr/bin/env bash
set -euo pipefail
project_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
cd "$project_root"
source scripts/ubuntu-env.sh
device=${ANDROID_UDID:-127.0.0.1:5555}
container=qa-final-android
action=${1:-help}
owned_container() {
  local label
  label=$(sudo docker inspect "$container" --format '{{index .Config.Labels "qa.final.project"}}')
  [ "$label" = 'qa-final-project' ] || { echo 'Container name belongs to another configuration.' >&2; return 1; }
}
run_suite() {
  local expected=$1
  shift
  mvn -B clean test "$@"
  python3 - "$expected" <<'PY'
import sys, xml.etree.ElementTree as ET
root = ET.parse('target/surefire-reports/testng-results.xml').getroot()
expected = int(sys.argv[1])
assert int(root.get('passed', 0)) == expected, root.attrib
assert int(root.get('failed', 0)) == 0, root.attrib
assert int(root.get('skipped', 0)) == 0, root.attrib
print('Verified passing tests:', expected)
PY
}
case "$action" in
  build) mvn -B clean test-compile ;;
  start)
    sudo modprobe binder_linux devices="binder,hwbinder,vndbinder"
    mkdir -p .runtime/android-data
    if sudo docker container inspect "$container" >/dev/null 2>&1; then
      owned_container
      sudo docker start "$container"
    else
      image=$(cat downloads/android-image.txt)
      sudo docker run -d --name "$container" --label qa.final.project=qa-final-project \
        --privileged -v "$project_root/.runtime/android-data:/data" -p 127.0.0.1:5555:5555 \
        "$image" androidboot.use_memfd=1 androidboot.redroid_gpu_mode=guest \
        androidboot.redroid_width=720 androidboot.redroid_height=1280 androidboot.redroid_dpi=320
    fi
    ready=false
    for _ in $(seq 1 120); do
      adb connect "$device" >/dev/null 2>&1 || true
      if [ "$(adb -s "$device" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = '1' ]; then ready=true; break; fi
      sleep 2
    done
    [ "$ready" = true ] || { echo 'Android did not boot. Check: sudo docker logs qa-final-android' >&2; exit 1; }
    adb -s "$device" shell svc bluetooth disable
    adb -s "$device" install --no-streaming -r downloads/wikipedia.apk
    adb -s "$device" shell getprop ro.build.version.release
    adb devices -l
    ;;
  appium) exec appium --address 127.0.0.1 --port 4723 ;;
  web) run_suite 6 -Dwebdriver.chrome.driver=/usr/local/bin/chromedriver ;;
  mobile|all)
    adb -s "$device" shell getprop sys.boot_completed | grep -q '^1'
    curl -fsS http://127.0.0.1:4723/status | python3 -c 'import json,sys; assert json.load(sys.stdin)["value"]["ready"]'
    if [ "$action" = mobile ]; then run_suite 4 -Pmobile "-Dmobile.udid=$device";
    else run_suite 10 -Pall "-Dmobile.udid=$device" -Dwebdriver.chrome.driver=/usr/local/bin/chromedriver; fi
    ;;
  save)
    mkdir -p run-results
    destination="run-results/results-$(date +%Y%m%d-%H%M%S).tar.gz"
    tar -czf "$destination" target/surefire-reports target/evidence
    echo "$destination"
    ;;
  stop)
    if sudo docker container inspect "$container" >/dev/null 2>&1; then owned_container; sudo docker stop "$container"; fi
    adb disconnect "$device" || true
    ;;
  clean) mvn -B clean ;;
  *) echo 'Usage: bash scripts/ubuntu.sh {build|start|appium|web|mobile|all|save|stop|clean}' ;;
esac
