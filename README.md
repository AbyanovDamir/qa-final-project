# QA Final Project — запуск и тестирование в Ubuntu-ВМ

Проект UI-автотестов на Java: Selenium + TestNG для [Books to Scrape](https://books.toscrape.com/), Appium + TestNG для Android-приложения Wikipedia. Репозиторий: [AbyanovDamir/qa-final-project](https://github.com/AbyanovDamir/qa-final-project).

Все команды ниже выполняются **внутри одной Ubuntu-ВМ**, в Bash, от обычного пользователя с правом sudo. В Ubuntu запускаются Maven, Chrome, Android Emulator и Appium. Для эмулятора и Appium используются отдельные терминалы или SSH-сеансы в эту же ВМ.

## Условия полного запуска внутри ВМ

Инструкция рассчитана на Ubuntu 24.04 LTS x86_64. Для совместной работы Maven и Android ориентируйтесь на 6–8 ГБ RAM, 4 vCPU и не менее 30 ГБ свободного места. Это рекомендуемые ресурсы; их доступность зависит от компьютера-хоста.

Для Android-эмулятора Ubuntu должна получать аппаратную виртуализацию от внешнего гипервизора — nested virtualization. В гостевой системе требуется рабочий `/dev/kvm`. [Требования Android Emulator](https://developer.android.com/studio/run/emulator-acceleration).

**Статус проверки:** ранее веб-набор прошёл в Ubuntu-ВМ, мобильный набор — на Android-эмуляторе Windows. Полный мобильный прогон внутри Ubuntu пока не подтверждён. Сохранённые отчёты не являются подтверждением запуска Android внутри Ubuntu; подробности — в [VALIDATION.md](VALIDATION.md).

### 1. Проверить виртуализацию

```bash
uname -m
grep -Ec '(vmx|svm)' /proc/cpuinfo
ls -l /dev/kvm
free -h
df -h /
```

Ожидается архитектура `x86_64`, ненулевое количество флагов виртуализации и устройство `/dev/kvm`. Если флагов нет, настройте передачу виртуализации в параметрах ВМ на хосте и перезапустите Ubuntu. Для VirtualBox соответствующий параметр называется **Enable Nested VT-x/AMD-V**. Возможность его работы зависит от процессора и гипервизора хоста.

Если `/dev/kvm` отсутствует или недоступен, подготовку полного Android-запуска нужно остановить и исправить виртуализацию. Увеличение таймаутов тестов эту проблему не решает. Веб-тесты можно выполнять отдельно.

### 2. Установить базовые зависимости

```bash
sudo apt-get update
sudo apt-get install -y git curl unzip xz-utils python3 ca-certificates \
  openjdk-17-jdk maven qemu-kvm cpu-checker \
  libgl1 libpulse0 libnss3 libx11-6 libxcb1 libxcomposite1 \
  libxcursor1 libxi6 libxrandr2 libxtst6 libasound2t64 fonts-liberation
sudo usermod -aG kvm "$USER"
```

После добавления в группу выйдите из сеанса Ubuntu и войдите заново. В новом сеансе проверьте:

```bash
id
kvm-ok
test -r /dev/kvm && test -w /dev/kvm && echo 'KVM доступен текущему пользователю'
java -version
mvn -version
git --version
```

Для полного запуска KVM должен быть доступен, а Maven должен использовать Java 17 или выше.

### 3. Клонировать репозиторий

В каталоге, где хотите хранить проект:

```bash
git clone https://github.com/AbyanovDamir/qa-final-project.git
cd qa-final-project
ls
```

Далее все команды сборки, тестов, просмотра и очистки результатов выполняются из корня этого клона — рядом с `pom.xml`.

### 4. Установить Chrome и ChromeDriver

```bash
mkdir -p downloads
curl -fL --retry 3 https://dl.google.com/linux/direct/google-chrome-stable_current_amd64.deb \
  -o downloads/google-chrome.deb
sudo apt-get install -y ./downloads/google-chrome.deb
google-chrome --version
```

Для воспроизводимой подготовки скачайте совместимый ChromeDriver из официального Chrome for Testing. Команды выбирают драйвер для установленной сборки Chrome:

```bash
curl -fL --retry 3 \
  https://googlechromelabs.github.io/chrome-for-testing/known-good-versions-with-downloads.json \
  -o downloads/chrome-versions.json

chrome_build=$(google-chrome --product-version | cut -d. -f1-3)
driver_url=$(python3 - "$chrome_build" <<'PY'
import json, sys
with open('downloads/chrome-versions.json', encoding='utf-8') as stream:
    versions = json.load(stream)['versions']
matches = [v for v in versions if v['version'].startswith(sys.argv[1] + '.')]
if not matches:
    raise SystemExit('Для установленной сборки Chrome драйвер не найден')
for item in matches[-1]['downloads']['chromedriver']:
    if item['platform'] == 'linux64':
        print(item['url'])
        break
else:
    raise SystemExit('Нет драйвера linux64')
PY
)
test -n "$driver_url" && \
curl -fL --retry 3 "$driver_url" -o downloads/chromedriver-linux64.zip
unzip -o downloads/chromedriver-linux64.zip -d downloads/chromedriver-package
sudo install -m 755 downloads/chromedriver-package/chromedriver-linux64/chromedriver \
  /usr/local/bin/chromedriver
chromedriver --version
```

При ошибке скачивания или отсутствии подходящего драйвера остановитесь и устраните ошибку до запуска тестов. Не используйте случайную версию драйвера.

### 5. Собрать проект без запуска тестов

```bash
mvn clean test-compile
```

Ожидается `BUILD SUCCESS`, тестовые классы появляются в `target/test-classes`. Проект является набором автотестов: отдельный Java-сервер или JAR для запуска приложения не требуется.

### 6. Запустить веб-тесты

```bash
mvn test -Dwebdriver.chrome.driver=/usr/local/bin/chromedriver
```

Ожидаемый результат: `Tests run: 6, Failures: 0, Errors: 0, Skipped: 0` и `BUILD SUCCESS`. Chrome работает в headless-режиме, графический рабочий стол Ubuntu не требуется. Не запускайте Maven через sudo.

Дальнейшие шаги нужны для Android. Сначала сохраните веб-отчёт, если хотите оставить его отдельно: последующие прогоны обновят файлы отчётов.

```bash
mkdir -p run-results/web
cp -a target/surefire-reports target/evidence run-results/web/
```

### 7. Подготовить Node.js и Android Command-line Tools

Установите локальную копию проверенной версии Node.js:

```bash
mkdir -p "$HOME/.local/share/qa-final-tools"
curl -fL --retry 3 https://nodejs.org/dist/v24.24.0/node-v24.24.0-linux-x64.tar.xz \
  -o downloads/node-linux-x64.tar.xz
tar -xJf downloads/node-linux-x64.tar.xz -C "$HOME/.local/share/qa-final-tools"
```

Скачайте фиксированную версию Android Command-line Tools с официального сервера Google:

```bash
curl -fL --retry 3 \
  https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip \
  -o downloads/android-commandlinetools.zip
mkdir -p downloads/android-tools "$HOME/Android/Sdk/cmdline-tools"
unzip -o downloads/android-commandlinetools.zip -d downloads/android-tools
```

При первой установке SDK выполните:

```bash
test ! -e "$HOME/Android/Sdk/cmdline-tools/latest" && \
cp -a downloads/android-tools/cmdline-tools "$HOME/Android/Sdk/cmdline-tools/latest"
```

Если `latest` уже существует, убедитесь, что внутри есть `bin/sdkmanager`; повторно копировать каталог поверх существующего не требуется.

Создайте файл настроек окружения:

```bash
mkdir -p "$HOME/.config/qa-final"
cat > "$HOME/.config/qa-final/env.sh" <<'EOF'
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export ANDROID_HOME="$HOME/Android/Sdk"
export NPM_CONFIG_PREFIX="$HOME/.local/share/qa-final-tools/npm"
export APPIUM_HOME="$HOME/.local/share/qa-final-tools/appium-home"
export PATH="$JAVA_HOME/bin:$HOME/.local/share/qa-final-tools/node-v24.24.0-linux-x64/bin:$NPM_CONFIG_PREFIX/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
EOF
source "$HOME/.config/qa-final/env.sh"
node --version
npm --version
sdkmanager --version
```

В каждом дополнительном терминале Ubuntu перед командами Android/Appium выполняйте `source "$HOME/.config/qa-final/env.sh"`.

### 8. Установить компоненты SDK и создать AVD

```bash
sdkmanager --licenses
```

Ознакомьтесь с условиями лицензий и подтвердите принимаемые условия. Затем:

```bash
sdkmanager 'platform-tools' 'emulator' 'platforms;android-36' \
  'build-tools;36.0.0' 'system-images;android-36;google_apis_playstore;x86_64'
avdmanager create avd --name QA_Final \
  --package 'system-images;android-36;google_apis_playstore;x86_64'
```

На вопрос о создании собственного hardware profile ответьте `no`. Если AVD с таким именем уже существует, используйте его после проверки образа; не перезаписывайте устройство с нужными данными.

```bash
emulator -list-avds
emulator -accel-check
```

В списке должен быть `QA_Final`, а проверка ускорения должна подтвердить доступный KVM. Если ускорение не работает, не переходите к заявлению об успешном полном запуске в ВМ.

### 9. Запустить Android внутри Ubuntu

Во **втором терминале этой же Ubuntu-ВМ**:

```bash
source "$HOME/.config/qa-final/env.sh"
emulator -avd QA_Final -port 5560 -no-window -no-audio \
  -no-snapshot -gpu swiftshader -accel on -memory 2048 -cores 2
```

Оставьте терминал открытым. В первом терминале проверьте:

```bash
adb devices -l
adb -s emulator-5560 shell getprop sys.boot_completed
```

Дождитесь статуса `device` и значения `1`. Первый запуск может занять несколько минут. При `offline` или незавершённой загрузке APK и тесты запускать рано.

### 10. Установить Wikipedia

В первом терминале из корня проекта:

```bash
curl -fL --retry 3 -A 'QA-Final-Project/1.0 (educational UI testing)' \
  https://releases.wikimedia.org/mobile/android/wikipedia/stable/wikipedia-2.7.50538-r-2025-06-24.apk \
  -o downloads/wikipedia.apk
echo 'ce55d9d55057b25a44f7ec3519b5095c6af9d17a4aa1a3ad92e65699e6b0f93a  downloads/wikipedia.apk' | sha256sum -c -
```

Продолжайте только после `downloads/wikipedia.apk: OK`:

```bash
adb -s emulator-5560 install --no-streaming -r downloads/wikipedia.apk
adb -s emulator-5560 shell cmd package resolve-activity --brief org.wikipedia
```

Ожидается `Success` и Activity `org.wikipedia.main.MainActivity`. Тесты проверены на указанном APK; совместимость с другими релизами требует отдельной проверки.

### 11. Установить и запустить Appium в Ubuntu

В **третьем терминале этой же Ubuntu-ВМ**:

```bash
source "$HOME/.config/qa-final/env.sh"
npm install -g appium@2.19.0
appium driver install uiautomator2@4.2.9
appium driver doctor uiautomator2
appium --address 127.0.0.1 --port 4723
```

Установку сервера и драйвера выполняйте один раз, при повторном запуске достаточно последней команды после загрузки файла окружения. Если драйвер установлен, проверьте версию командой `appium driver list --installed`. Устраните ошибки отсутствующих обязательных зависимостей, показанные doctor.

Оставьте третий терминал открытым. В первом:

```bash
curl -f http://127.0.0.1:4723/status
```

В ответе должно быть `"ready":true`. Здесь `127.0.0.1` — адрес Ubuntu-ВМ: сервер Appium и ADB работают в ней же.

### 12. Выполнить мобильные тесты

В первом терминале из корня проекта:

```bash
source "$HOME/.config/qa-final/env.sh"
mvn test -Pmobile -Dmobile.udid=emulator-5560
```

Для успешного полного мобильного набора ожидается `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` и `BUILD SUCCESS`. Этот вывод является ожидаемым результатом инструкции; новый фактический прогон в Ubuntu нужно подтвердить собственным отчётом.

Тесты самостоятельно открывают Wikipedia, проходят onboarding и используют английский язык. Состояние приложения очищается между сессиями, поэтому используйте выделенный учебный AVD.

### 13. Выполнить общий прогон

При запущенных Android и Appium:

```bash
mvn clean test -Pall -Dmobile.udid=emulator-5560 \
  -Dwebdriver.chrome.driver=/usr/local/bin/chromedriver
```

Ожидается 10 успешных запусков: шесть веб и четыре мобильных. Пропуски не считаются успешными тестами. Если ВМ не хватает памяти, сначала увеличьте её ресурсы; отдельные наборы запускаются командами шагов 6 и 12.

### 14. Просмотреть и сохранить результаты

```bash
cat target/surefire-reports/TestSuite.txt
ls target/evidence
```

В Ubuntu Desktop откройте HTML:

```bash
xdg-open target/surefire-reports/index.html
```

В Ubuntu Server без графического интерфейса используйте TXT/XML либо скопируйте папку отчёта для просмотра на компьютере. HTML-отчёту нужны соседние CSS/JS-файлы — копируйте папку целиком.

Перед очисткой сохраните новый прогон:

```bash
mkdir -p run-results
tar -czf "run-results/test-results-$(date +%Y%m%d-%H%M%S).tar.gz" \
  target/surefire-reports target/evidence
```

После успешной проверки в Ubuntu обновите сведения об окружении и результаты в `VALIDATION.md`. Предыдущие отчёты Windows не следует переименовывать в отчёты Ubuntu.

### 15. Остановить окружение и очистить сборку

Дождитесь завершения Maven. В третьем терминале остановите Appium сочетанием **Ctrl+C**. В первом терминале:

```bash
adb -s emulator-5560 emu kill
mvn clean
```

Удаляется папка `target`. Исходники, сохранённые примеры `reports`, архивы `run-results`, SDK и AVD сохраняются. При необходимости удалить скачанный APK:

```bash
rm -f -- downloads/wikipedia.apk
```

### 16. Повторить запуск

Сборка и веб-тесты:

```bash
mvn clean test -Dwebdriver.chrome.driver=/usr/local/bin/chromedriver
```

Для мобильных снова запустите Android и Appium во втором и третьем терминалах по шагам 9 и 11, затем выполните шаг 12. Повторно устанавливать SDK, Node.js, APK и Appium не требуется, пока они не удалены.

## Структура и настройки

```text
pom.xml                           Maven и зависимости
src/test/java/qa/support/          конфигурация, драйверы, скриншоты
src/test/java/qa/web/pages/        Page Object веб-страниц
src/test/java/qa/web/tests/        веб-проверки
src/test/java/qa/mobile/pages/     Screen Object Wikipedia
src/test/java/qa/mobile/tests/     мобильные проверки
src/test/resources/               config.properties и наборы TestNG
reports/                          сохранённые примеры отчётов
VALIDATION.md                     фактическое окружение и результаты
```

Параметры из `src/test/resources/config.properties` переопределяются через `-Dимя=значение`. Основные: `web.baseUrl`, `web.headless`, `web.timeout`, `web.chromeBinary`, `mobile.serverUrl`, `mobile.udid`, `mobile.appPackage`, `mobile.appActivity`, `mobile.timeout`. Путь к ChromeDriver передаётся системным свойством `webdriver.chrome.driver`.

## Диагностика

| Проблема | Действие |
|---|---|
| В Ubuntu нет `vmx`/`svm` и `/dev/kvm` | Исправить nested virtualization на хосте; полный запуск Android пока недоступен |
| `/dev/kvm` есть, но permission denied | Проверить группу kvm и войти заново после добавления пользователя |
| `sdkmanager` не найден | Загрузить env.sh; проверить каталог cmdline-tools/latest/bin |
| ChromeDriver не найден или несовместим | Повторить шаг 4 после обновления Chrome |
| Appium недоступен | Проверить третий терминал и `/status` внутри Ubuntu |
| Android offline | Дождаться загрузки и `sys.boot_completed=1` |
| Тесты не находят элементы Wikipedia | Проверить версию APK, язык и XML/PNG в target/evidence |
| Maven использует Java ниже 17 | Проверить JAVA_HOME и вывод mvn -version |
| В отчёте есть skipped | Найти ошибку подготовки; исправить и повторить прогон |

Веб-набор содержит пять сценариев, мобильный — три; DataProvider даёт шесть и четыре запуска соответственно. Для сдачи нужны исходники, инструкции и достоверные результаты фактически проверенного окружения.
