# rfr-e2e — запуск тестов и Allure

Перед UI-тестами нужен живой стек: MySQL → `rfr-auth` (:9001) → `rfr-api` (:8081) → frontend (`http://localhost:3001`).  
Подробный пошаговый запуск — в корневом `README.md`; ниже — Gradle-ярлыки из **корня** репозитория.

## Версия модуля

Версия задаётся в `build.gradle` (`version = 'x.y.z'`). **Одна минорная версия на PR:** при изменении кода модуля подними `MINOR` (в том же PR повторно не бампить). Правки только документации (`*.md`) bump не требуют. Проверка в агентских сессиях: хук `.cursor/hooks/version-bump.py` на событии `stop`.

## Стенд и таски Gradle

| Задача | Команда (из корня) | Что делает |
|--------|-------------------|------------|
| MySQL | `./localenv.sh` или `docker compose up -d --wait` | БД |
| Auth + API | `./gradlew runAll --parallel` | оба бэкенда (**нужен** `--parallel`) |
| Frontend | `cd rfr-gql-client && npm i && npm run dev` | Vite :3001 |
| Браузер Playwright | `./gradlew :rfr-e2e:installPlaywright` | Chromium, один раз (локально) |
| Браузер + OS deps | `./gradlew :rfr-e2e:installPlaywrightWithDeps` | Chromium с `--with-deps` (CI / Linux) |
| Все e2e модуля | `./gradlew runE2e` | то же, что `:rfr-e2e:test`; suite **всегда** перезапускается |
| Alias e2e | `./gradlew :rfr-e2e:e2e --tests '*TabTest'` | тот же suite, удобный `--tests` |
| Стенд + e2e одной командой | `./gradlew e2eStack` | MySQL + бэк + фронт (оставить работать) + `installPlaywrightWithDeps` + `runE2e` |

Windows: `.\gradlew.bat` вместо `./gradlew`. Нужны Docker Desktop и Node/npm в PATH. Логи фона `e2eStack`: `build/e2eStack/`.

Один раз (браузер Playwright), из `rfr-e2e`:

```powershell
..\gradlew.bat :rfr-e2e:installPlaywright
```

Команды ниже — из каталога `rfr-e2e` или из корня репозитория (для `gradlew` путь поправьте).

## Теги (JUnit `@Tag`)

| Тег | Что входит |
|-----|------------|
| `ui` | UI-тесты через `BaseUiTest` (stand / `-DincludeTags=ui`) |
| `UI` | мета-аннотация `@UiTest` на каждом UI-`*Test` |
| `fake` | Без браузера и живого стека: `SimpleTest`, EngineTestKit для extension'ов |

Пакеты по домену: `test.auth`, `test.profile`, `test.travels`, `test.people`, база — `test.BaseUiTest`. Новый UI-тест: наследуйте `BaseUiTest` и пометьте класс `@UiTest`. Новый тег — сначала в эту таблицу и в skill PO.

| Пакет | Назначение |
|-------|------------|
| `network` | GraphQL для UI-тестов: `GqlStubs` (`hold` / `shouldReturnBody` / `shouldPatchBody` / `error`), `HeldOperation`, `StubbedOperation`, `PatchedOperation` (fetch + JsonPath patch), `AwaitedGqlOperation`, `GqlRequest` |
| `jupiter` | JUnit-расширения и аннотации: `@User` / `@StaticUser`, `@Session`, `@UiTest`, `@Theme` (`ThemeExtension`: `mui-mode` в `localStorage` через `addInitScript` + `emulateMedia`; метод сильнее класса, внешний класс действует во `@Nested`, тема применяется и к контексту `@Session`; без аннотации тест светлый), `@TemporaryCountry` (`CountryExtension` создаёт строку справочника до теста и удаляет после), `ScreenshotDiffExtension`, пробы EngineTestKit в `jupiter/probe/` |

Параллельный `e2e` не сериализует весь suite ради справочника стран. Тесты, которые читают таблицу `country` целиком, берут `@ResourceLock(value = "rangiffler-api.country", mode = READ)`; тест, который добавляет временную страну, — тот же ресурс с `READ_WRITE`. Имя ресурса — схема и таблица, не имя класса.

## Рекомендуемый способ (очистка + прогон + отчёт)

Скрипт `allure-report.ps1` чистит старые `allure-results`, гоняет тесты и открывает отчёт.

```powershell
cd rfr-e2e

# вся группа UI
.\allure-report.ps1 -Tag ui

# один класс
.\allure-report.ps1 -Tests io.student.rangiffler.test.profile.ProfileTest

# все тесты модуля
.\allure-report.ps1 -AllTests

# только HTML без браузера Allure
.\allure-report.ps1 -Tag ui -NoServe
```

Уже прогнали тесты вручную — только отчёт:

```powershell
.\allure-report.ps1 -FromExisting
```

Только сбросить историю перед ручным прогоном в IDE:

```powershell
.\allure-report.ps1 -SkipTests
# …запуск из IDE…
.\allure-report.ps1 -FromExisting
```

## Gradle без скрипта

Из **корня** репозитория:

```powershell
# группа по тегу
.\gradlew.bat :rfr-e2e:test -DincludeTags=ui

# несколько тегов
.\gradlew.bat :rfr-e2e:test "-DincludeTags=ui,fake"

# исключить тег
.\gradlew.bat :rfr-e2e:test -DexcludeTags=fake

# один класс / метод
.\gradlew.bat :rfr-e2e:test --tests "io.student.rangiffler.test.profile.ProfileTest"
.\gradlew.bat :rfr-e2e:test --tests "io.student.rangiffler.test.auth.LoginTest"

# все тесты модуля (эквивалент корневой задачи runE2e)
.\gradlew.bat :rfr-e2e:test
.\gradlew.bat runE2e
```

Отчёт (results **накапливаются** — без очистки увидите старые прогоны):

```powershell
.\gradlew.bat :rfr-e2e:allureServe
.\gradlew.bat :rfr-e2e:allureReport
```

HTML: `rfr-e2e/build/reports/allure-report/`.

Пароли тестовых пользователей в Allure маскируются до записи JSON (`AllureSecretsMask`): параметры с `@Param(mode = MASKED)` на формах login/register и вхождения значений в шагах; bcrypt-хеши в SQL-шагах тоже. Категории отчёта (`allurerc.mjs`): `stand` → `data` (SQL/ограничения БД в фикстурах) → `visual`; индекс падений — `failures.md` в корне отчёта.

## Как лучше работать

| Задача | Команда |
|--------|---------|
| Поднять стек вручную | `localenv` + `runAll --parallel` + `npm run dev` (см. таблицу выше) |
| Стенд + полный e2e | `.\gradlew.bat e2eStack` (из корня) |
| Отладка одной фичи + свежий отчёт | `.\allure-report.ps1 -Tests …` или `-Tag ui` |
| Полный прогон модуля | `.\gradlew.bat runE2e` / `:rfr-e2e:test` или `.\allure-report.ps1 -AllTests` |
| Прогон из IDE | `-SkipTests` → IDE → `-FromExisting` |
| CI | чистый `test` + `allureReport`, без `allureServe` |
