# Автотесты веб-каталога и Wikipedia Android

Учебный проект на Java 17, Maven и TestNG. Веб-часть проверяет публичный каталог [Books to Scrape](https://books.toscrape.com/), мобильная — официальное приложение Wikipedia. Page Object отделяет локаторы и действия от проверок. Каждый тест получает новый драйвер; сценарии не зависят от порядка выполнения.

## Стек

| Компонент | Версия |
|---|---|
| Java | 17 или выше |
| Selenium | 4.34.0 |
| Appium Java Client | 9.5.0 |
| TestNG | 7.11.0 |
| Maven Surefire | 3.5.3 |
| Appium Server | 2.19.0 |
| UiAutomator2 Driver | 4.2.9 |

Версии Selenium и Appium Java Client согласованы с [таблицей совместимости](https://github.com/appium/java-client#compatibility-matrix). Selenium BOM фиксирует транзитивные Selenium-зависимости. Драйвер браузера автоматически подбирает Selenium Manager, входящий в Selenium.

## Покрытие веб-интерфейса

| Метод | Действия и ожидаемый результат |
|---|---|
| `catalogDisplaysBooksAndPrices` | Главная страница: заголовок All products, 20 карточек, цена в GBP у каждой |
| `categoryNavigationFiltersBooks` | Переход через боковое меню: Travel — 11 книг; Poetry — 19 книг; правильные URL и заголовки |
| `bookDetailsMatchSelectedBook` | Открытие выбранной книги: совпадение полного названия, цена, наличие и UPC |
| `breadcrumbReturnsToCategory` | Возврат из карточки через breadcrumb: исходная категория и прежний набор книг |
| `paginationLoadsNextBooks` | Следующая страница: URL page-2, индикатор Page 2 of 50, 20 других книг |

Это пять сценариев и шесть запусков благодаря DataProvider. Каталог не имеет поиска: покрываются доступные реальные функции.

## Окружение и запуск веб-тестов

Нужны JDK 17+, Maven 3.8+, установленный Chrome и доступ в интернет. Проверка инструментов:

```shell
java -version
mvn -version
```

Из корня проекта:

```shell
mvn test
```

По умолчанию используется Chrome headless. Для видимого браузера:

```shell
mvn test -Dweb.headless=false
```

При необходимости путь к браузеру передаётся через `-Dweb.chromeBinary=...`, путь к уже установленному ChromeDriver — `-Dwebdriver.chrome.driver=...`. Параметры из `src/test/resources/config.properties` можно переопределять одноимёнными `-D` свойствами. Неявные ожидания отключены, синхронизация выполняется через WebDriverWait.

## Подготовка Android

1. Установите Android SDK с platform-tools, build-tools, emulator и системным образом Android x86_64. Создайте AVD в Android Studio и запустите его. На Windows включите доступное аппаратное ускорение Android Emulator.
2. Установите Node.js 20.19+ и npm. Настройте `ANDROID_HOME` на каталог SDK и `JAVA_HOME` на JDK. Добавьте `platform-tools` в PATH.
3. Установите Appium и совместимый драйвер:

```shell
npm install -g appium@2.19.0
appium driver install uiautomator2@4.2.9
appium driver doctor uiautomator2
```

4. Скачайте [официальный APK Wikipedia 2.7.50538](https://releases.wikimedia.org/mobile/android/wikipedia/stable/wikipedia-2.7.50538-r-2025-06-24.apk) и сохраните файл как `wikipedia.apk`. Версия приложения зафиксирована для воспроизводимости локаторов; другие релизы требуют отдельной проверки. Установите APK:

```shell
adb devices -l
adb -s emulator-5560 install -r wikipedia.apk
adb -s emulator-5560 shell cmd package resolve-activity --brief org.wikipedia
```

SHA-256 проверенного APK: `ce55d9d55057b25a44f7ec3519b5095c6af9d17a4aa1a3ad92e65699e6b0f93a`.

5. Запустите сервер только на локальном интерфейсе:

```shell
appium --address 127.0.0.1 --port 4723
```

6. Проверьте `mobile.udid` в конфигурации. Не привязывайте тесты к имени AVD: Appium использует идентификатор из `adb devices`.

## Запуск мобильных тестов

| Метод | Действия и ожидаемый результат |
|---|---|
| `mainScreenDisplaysSearch` | После пропуска onboarding открыт пакет org.wikipedia и доступна строка поиска |
| `searchReturnsMatchingArticle` | Запросы Appium и Selenium: в результатах присутствует точное название, поле содержит введённый запрос |
| `selectedArticleHasCorrectHeading` | Открытие конкретного результата Appium: заголовок Appium внутри WebView и видимое содержимое статьи |

Три независимых сценария и четыре запуска с учётом DataProvider. Результат выбирается по точному названию, а не по нестабильному первому месту в выдаче.

```shell
mvn test -Pmobile -Dmobile.udid=emulator-5560
```

Для общего последовательного запуска:

```shell
mvn test -Pall -Dmobile.udid=emulator-5560
```

Сервер Appium и эмулятор должны быть запущены заранее. APK должен быть установлен. `noReset=false` обеспечивает чистое состояние приложения при создании сессии; используйте выделенный учебный эмулятор. Язык устройства задаётся `en_US` для воспроизводимых проверок текста. Screen Object обрабатывает onboarding и вводное окно Wikipedia Games, которое приложение может включить через удалённую конфигурацию. Заголовок читается из отдельного элемента рядом с описанием статьи, а не определяется по совпадению слова в её тексте.

## Структура

```text
src/test/java/qa/
  support/         конфигурация, драйверы, скриншоты
  web/pages/       Page Object каталога и карточки
  web/tests/       проверки веб-сценариев
  mobile/pages/    Screen Object Wikipedia
  mobile/tests/    независимые мобильные сценарии
src/test/resources/
  config.properties
  testng-web.xml
  testng-mobile.xml
  testng-all.xml
```

## Отчёты и диагностика

Surefire сохраняет HTML/XML/TXT в `target/surefire-reports/`. TestNG создаёт `index.html`, `emailable-report.html` и `testng-results.xml`. Скриншот каждого теста сохраняется в `target/evidence/`, при ошибке дополнительно сохраняется дерево элементов. Повторный запуск обновляет отчёты, поэтому для сравнения прогонов копируйте каталог `target` отдельно.

Окончательные результаты фактических прогонов и точные версии окружения приведены в `VALIDATION.md`. Не используйте список зависимостей как доказательство успешного выполнения тестов.

В проект включены проверенные примеры отчётов и скриншоты: `reports/validated-web` и `reports/validated-mobile`. Откройте `surefire-reports/index.html` внутри нужного примера.

## Подготовка к сдаче

Проект готов для размещения в собственном GitHub-репозитории. Публикуйте исходники и документацию, добавляйте выбранный отчёт при необходимости. SDK, диски ВМ, локальные ключи SSH, APK и node_modules в репозиторий не входят. Ссылка для формы сдачи появится после создания и публикации вашего репозитория.
