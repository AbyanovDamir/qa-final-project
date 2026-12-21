#!/usr/bin/env bash
set -euo pipefail
project_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
cd "$project_root"
if [ "$EUID" -eq 0 ]; then echo 'Run as an ordinary Ubuntu user with sudo access.' >&2; exit 1; fi
sudo apt-get update
sudo apt-get install -y openjdk-17-jdk maven git curl unzip xz-utils python3 ca-certificates \
  docker.io android-sdk-platform-tools android-sdk-build-tools \
  "linux-modules-extra-$(uname -r)" fonts-liberation
sudo modprobe binder_linux devices="binder,hwbinder,vndbinder"
sudo systemctl enable --now docker
mkdir -p downloads "$HOME/.local/share/qa-final-tools"
curl -fL --retry 3 https://dl.google.com/linux/direct/google-chrome-stable_current_amd64.deb -o downloads/google-chrome.deb
sudo apt-get install -y ./downloads/google-chrome.deb
curl -fL --retry 3 https://googlechromelabs.github.io/chrome-for-testing/known-good-versions-with-downloads.json -o downloads/chrome-versions.json
chrome_build=$(google-chrome --product-version | cut -d. -f1-3)
driver_url=$(python3 - "$chrome_build" <<'PY'
import json, sys
with open('downloads/chrome-versions.json', encoding='utf-8') as stream:
    versions = json.load(stream)['versions']
matches = [v for v in versions if v['version'].startswith(sys.argv[1] + '.')]
if not matches:
    raise SystemExit('No compatible ChromeDriver build')
print(next(d['url'] for d in matches[-1]['downloads']['chromedriver'] if d['platform'] == 'linux64'))
PY
)
curl -fL --retry 3 "$driver_url" -o downloads/chromedriver-linux64.zip
unzip -o downloads/chromedriver-linux64.zip -d downloads/chromedriver-package
sudo install -m 755 downloads/chromedriver-package/chromedriver-linux64/chromedriver /usr/local/bin/chromedriver
if [ ! -x "$HOME/.local/share/qa-final-tools/node-v24.24.0-linux-x64/bin/node" ]; then
  curl -fL --retry 3 https://nodejs.org/dist/v24.24.0/node-v24.24.0-linux-x64.tar.xz -o downloads/node.tar.xz
  tar -xJf downloads/node.tar.xz -C "$HOME/.local/share/qa-final-tools"
fi
source scripts/ubuntu-env.sh
npm install -g appium@2.19.0 || NODE_OPTIONS=--tls-max-v1.2 npm install -g appium@2.19.0
if ! appium driver list --installed 2>&1 | grep -q 'uiautomator2'; then
  appium driver install uiautomator2@4.2.9 || NODE_OPTIONS=--tls-max-v1.2 appium driver install uiautomator2@4.2.9
fi
appium driver list --installed
android_image=$(cat android-image.txt)
sudo docker pull "$android_image"
sudo docker image inspect "$android_image" --format '{{index .RepoDigests 0}}' > downloads/android-image.txt
curl -fL --retry 3 -A 'QA-Final-Project/1.0 (educational UI testing)' \
  https://releases.wikimedia.org/mobile/android/wikipedia/stable/wikipedia-2.7.50538-r-2025-06-24.apk -o downloads/wikipedia.apk
echo 'ce55d9d55057b25a44f7ec3519b5095c6af9d17a4aa1a3ad92e65699e6b0f93a  downloads/wikipedia.apk' | sha256sum -c -
echo 'Setup complete. Run: bash scripts/ubuntu.sh start'
