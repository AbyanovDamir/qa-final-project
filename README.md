# QA Final Project — воспроизведение в Ubuntu-ВМ

Проект UI-автотестов на Java: Selenium + TestNG для публичного каталога [Books to Scrape](https://books.toscrape.com/) и Appium + TestNG для официального приложения Wikipedia.

**Весь стенд работает внутри Ubuntu:** Maven, Chrome, Appium, ADB и виртуальное Android-устройство. Android запускается в контейнере [redroid](https://github.com/remote-android/redroid-doc), предназначенном в том числе для автоматизированного тестирования. Это контейнерная Android-среда с настоящим Android Framework и установленным APK Wikipedia. Она отличается от Android Emulator AVD: для данного варианта не требуется вложенный KVM, но нужен модуль ядра Binder.

Репозиторий: [AbyanovDamir/qa-final-project](https://github.com/AbyanovDamir/qa-final-project). Фактически проверенные версии окружения, результаты и ограничения приведены в [VALIDATION.md](VALIDATION.md).

## Окружение и стек

Инструкция рассчитана на **Ubuntu 24.04 LTS x86_64**. Ориентир для ВМ: 4 ГБ RAM, 2 vCPU и не менее 15 ГБ свободного диска. При недостатке ресурсов выделите больше памяти. Команды выполняются в Bash от обычного пользователя с правом sudo; Maven запускается без sudo.

| Компонент | Версия / назначение |
|---|---|
| Java | JDK 17 |
| Maven | 3.8+ |
| Selenium | 4.34.0 |
| TestNG | 7.11.0 |
| Appium Java Client | 9.5.0 |
| Appium Server | 2.19.0 |
| UiAutomator2 Driver | 4.2.9 |
| Node.js | 24.24.0 |
| Android | redroid 13, x86_64; образ фиксируется по digest |
| Wikipedia | 2.7.50538-r-2025-06-24, официальный APK |

## 1. Клонирование репозитория

Откройте терминал **внутри Ubuntu-ВМ**. Если Git ещё не установлен:

```bash
sudo apt-get update
sudo apt-get install -y git
```

Клонируйте проект:

```bash
git clone https://github.com/AbyanovDamir/qa-final-project.git
cd qa-final-project
ls
```

Все дальнейшие команды выполняйте из этой папки, рядом с `pom.xml`. При работе по SSH второй терминал означает ещё один SSH-сеанс в эту же Ubuntu-ВМ.

## 2. Подготовка Ubuntu

```bash
bash scripts/setup-ubuntu.sh
```

Скрипт устанавливает JDK, Maven, Docker, Android platform-tools/build-tools, Chrome и совместимый ChromeDriver; загружает Node.js, Appium, UiAutomator2 и образ Android; скачивает APK Wikipedia и проверяет его SHA-256. Первая подготовка требует интернета и времени на загрузку образа Android размером в сотни мегабайт.

Node.js и Appium устанавливаются в пользовательский каталог `~/.local/share/qa-final-tools`. Нужные переменные задаются файлом `scripts/ubuntu-env.sh`, который автоматически загружают остальные скрипты проекта.

Проверьте окружение:

```bash
source scripts/ubuntu-env.sh
java -version
mvn -version
node --version
appium --version
appium driver list --installed
adb version
google-chrome --version
chromedriver --version
sudo docker version
modinfo binder_linux | head
```

Если установка завершилась ошибкой, сначала исправьте её. Для Binder скрипт устанавливает пакет `linux-modules-extra` именно для работающего ядра. Не продолжайте запуск Android, если модуль не удалось загрузить. Вариант с AVD потребовал бы другой подготовки и рабочего KVM; эта инструкция описывает redroid.

## 3. Сборка без запуска тестов

```bash
bash scripts/ubuntu.sh build
```

Выполняется `mvn clean test-compile`. Ожидается `BUILD SUCCESS`, классы тестов появляются в `target/test-classes`.

Проект содержит автотесты, поэтому отдельный Java-сервер для тестируемого сайта запускать не нужно: Books to Scrape уже опубликован в интернете.

## 4. Запуск Android и установка Wikipedia

В первом терминале:

```bash
bash scripts/ubuntu.sh start
```

Скрипт создаёт или запускает контейнер `qa-final-android`, ждёт завершения загрузки Android и устанавливает Wikipedia. Постоянные данные Android находятся в `.runtime/android-data` внутри клона проекта. Контейнер использует привилегированный режим для работы с Binder внутри Ubuntu-ВМ; ADB опубликован только на локальном адресе Ubuntu `127.0.0.1:5555`.

Проверьте устройство:

```bash
source scripts/ubuntu-env.sh
adb devices -l
adb -s 127.0.0.1:5555 shell getprop sys.boot_completed
adb -s 127.0.0.1:5555 shell getprop ro.build.version.release
adb -s 127.0.0.1:5555 shell cmd package resolve-activity --brief org.wikipedia
```

Ожидаются статус `device`, значение загрузки `1`, Android `13` и Activity `org.wikipedia.main.MainActivity`. Если Android не загрузился, тесты запускать рано. Диагностика:

```bash
sudo docker ps -a
sudo docker logs qa-final-android
sudo docker exec qa-final-android ls -l /dev/binder /dev/hwbinder /dev/vndbinder
```

## 5. Запуск Appium

Откройте **второй терминал Ubuntu**, перейдите в каталог клона и запустите:

```bash
cd /путь/к/qa-final-project
bash scripts/ubuntu.sh appium
```

Замените путь своим. Оставьте этот терминал открытым: Appium должен продолжать работать во время мобильных тестов.

В первом терминале:

```bash
curl -f http://127.0.0.1:4723/status
```

Ожидается `"ready":true`. Appium и ADB здесь находятся в Ubuntu; подключения к серверу Appium на Windows не используются.

## 6. Веб-тестирование

В первом терминале:

```bash
bash scripts/ubuntu.sh web
```

Ожидается **6 успешных запусков**, без ошибок и пропусков. Chrome работает headless, графический рабочий стол не требуется. Скрипт явно передаёт путь к установленному ChromeDriver.

Покрытие: каталог и цены; категории Travel и Poetry; карточка книги; возврат по breadcrumb; следующая страница каталога. Это пять сценариев и шесть запусков с учётом DataProvider.

## 7. Мобильное тестирование Wikipedia

При работающих Android и Appium:

```bash
bash scripts/ubuntu.sh mobile
```

Ожидается **4 успешных запуска**, без ошибок и пропусков. Тесты проверяют главный экран, поиск Appium и Selenium и открытие статьи Appium с проверкой заголовка. Это три сценария и четыре запуска с DataProvider.

Wikipedia запускается автоматически; onboarding обрабатывается Screen Object. Тесты используют английский язык и очищают состояние приложения между сессиями. Используйте выделенное учебное Android-устройство.

## 8. Общий прогон

```bash
bash scripts/ubuntu.sh all
```

Ожидается **10 успешных запусков**: шесть веб и четыре мобильных. Скрипт проверяет код завершения Maven и XML TestNG: количество успешных проверок должно совпадать, ошибки и пропуски должны отсутствовать.

Эквивалентные Maven-команды при подготовленном окружении:

```bash
source scripts/ubuntu-env.sh
mvn clean test -Dwebdriver.chrome.driver=/usr/local/bin/chromedriver
mvn clean test -Pmobile -Dmobile.udid=127.0.0.1:5555
mvn clean test -Pall -Dmobile.udid=127.0.0.1:5555 \
  -Dwebdriver.chrome.driver=/usr/local/bin/chromedriver
```

Каждая из трёх команд — отдельный запуск, выбирайте нужный набор. Все три подряд выполнять необязательно.

## 9. Просмотр и сохранение отчётов

```bash
cat target/surefire-reports/TestSuite.txt
ls target/evidence
bash scripts/ubuntu.sh save
```

Последняя команда сохраняет отчёт и скриншоты в отдельный архив `run-results/results-ДАТА-ВРЕМЯ.tar.gz`.

| Путь | Содержимое |
|---|---|
| `target/surefire-reports/index.html` | HTML-отчёт TestNG |
| `target/surefire-reports/testng-results.xml` | Машиночитаемые результаты |
| `target/evidence/*.png` | Скриншоты завершённых тестов |
| `target/evidence/*.xml` | Дерево элементов при ошибке, если удалось его сохранить |
| `reports/` | Примеры ранее выполненных прогонов; окружение каждого указано в VALIDATION.md |

В Ubuntu Desktop можно открыть `target/surefire-reports/index.html` браузером. В Ubuntu Server используйте TXT/XML или скопируйте всю папку `surefire-reports` для просмотра HTML. Не копируйте только index.html: ему нужны соседние CSS/JS-файлы. GitHub показывает исходный код HTML, поэтому для просмотра отчёт нужно скачать.

## 10. Остановка и очистка

Дождитесь завершения Maven. Во втором терминале остановите Appium сочетанием **Ctrl+C**. В первом:

```bash
bash scripts/ubuntu.sh stop
bash scripts/ubuntu.sh clean
```

Android-контейнер останавливается, папка `target` удаляется. Исходники, примеры `reports`, сохранённые архивы `run-results`, данные Android в `.runtime`, Docker-образ и установленные инструменты остаются для повторного запуска.

Для нового цикла выполните `start`, запустите Appium во втором терминале и выберите `web`, `mobile` или `all`. Повторять установку всех инструментов не требуется.

## Настройки и структура

Параметры находятся в `src/test/resources/config.properties` и переопределяются через `-Dимя=значение`. Для контейнерного Android скрипт явно задаёт `mobile.udid=127.0.0.1:5555`; для другого подготовленного устройства можно задать переменную `ANDROID_UDID` перед вызовом скрипта.

```text
pom.xml                         зависимости и профили Maven
scripts/setup-ubuntu.sh          подготовка Ubuntu и загрузка APK
scripts/ubuntu-env.sh            окружение JDK, SDK, Node.js и Appium
scripts/ubuntu.sh                сборка, запуск, тесты, отчёты, очистка
src/test/java/qa/support/        конфигурация, драйверы, диагностика
src/test/java/qa/web/            Page Object и веб-тесты
src/test/java/qa/mobile/         Screen Object и мобильные тесты
src/test/resources/             config.properties и XML-наборы TestNG
reports/                        сохранённые отчёты
VALIDATION.md                   фактические результаты и версии
```

`downloads`, `.runtime`, `run-results`, `target` и APK исключены из Git. Приватные SSH-ключи и диски ВМ в репозиторий не входят.

## Если возникла ошибка

| Симптом | Действие |
|---|---|
| Binder отсутствует | Проверить установку linux-modules-extra для текущего uname -r и вывод modprobe |
| Образ Android не загрузился | Проверить интернет, свободный диск и ошибки docker pull |
| Android offline | Дождаться загрузки, проверить docker logs и adb connect 127.0.0.1:5555 |
| Порт 5555 занят | Найти существующий стенд; не запускать два Android-контейнера на одном порту |
| Appium недоступен | Проверить второй терминал и ответ /status |
| Wikipedia не установлена | Повторить start и проверить завершение adb install |
| ChromeDriver несовместим | Повторить подготовку драйвера после обновления Chrome |
| Тест не находит элемент | Проверить версию APK, язык, скриншот и XML в target/evidence |
| Есть skipped | Исправить ошибку подготовки и повторить прогон; пропуски не считаются успехом |

Если в VirtualBox на Windows с активным гипервизором Ubuntu периодически зависает, а `dmesg` показывает `soft lockup`, проверьте источник времени:

```bash
cat /sys/devices/system/clocksource/clocksource0/current_clocksource
cat /sys/devices/system/clocksource/clocksource0/available_clocksource
```

В проверенной ВМ использован `kvm-clock`: это предоставляемый VirtualBox источник времени, его название не означает необходимость вложенного KVM. Если он присутствует в списке доступных, переключение до следующей перезагрузки выполняется внутри Ubuntu:

```bash
echo kvm-clock | sudo tee /sys/devices/system/clocksource/clocksource0/current_clocksource
```

Для сохранения выбора при загрузке этой ВМ:

```bash
printf '%s\n' 'GRUB_CMDLINE_LINUX_DEFAULT="$GRUB_CMDLINE_LINUX_DEFAULT clocksource=kvm-clock"' \
  | sudo tee /etc/default/grub.d/99-qa-clocksource.cfg
sudo update-grub
```

Эта настройка относится к гостевой Ubuntu. Изменять параметры безопасности Windows для запуска контейнерного стенда не требуется.

Для сдачи используется ссылка на репозиторий с исходниками, данной инструкцией и достоверными отчётами. Подробности фактически выполненной проверки — в [VALIDATION.md](VALIDATION.md).
