## Запуск

```bash
./gradlew :rfr-e2e:installPlaywright
./gradlew runE2e
# эквивалент: ./gradlew :rfr-e2e:test

# весь стенд + e2e (Win/Mac), стек не гасится:
./gradlew e2eStack
```

`runE2e` всегда перезапускает suite (UP-TO-DATE отключён). Фильтры: `-DincludeTags` / `-DexcludeTags` — детали в `README.md`.

## Версия

Одна **минорная** версия на PR: при изменении кода модуля подними `MINOR` в `build.gradle` (`version = 'x.y.z'`). Повторно в том же PR не бампить. Только `*.md` bump не требует. Проверка: хук `.cursor/hooks/version-bump.py` (`stop`).

## Неочевидное

- Page Objects — skill `page-object-tests` (`.cursor/skills/page-object-tests/SKILL.md`). В `checkThat…` с >1 Playwright-assert — один `Assertions.assertAll` (единственное разрешённое исключение JUnit Assertions в PO). Ожидание GraphQL — только в тесте: `network.AwaitedGqlOperation` (`GET_FEED.await(page, action)`), не в PO. Разбор тела запроса — package-private `network.GqlRequest` (Jackson 3). Стабы GraphQL основного context — ровно один параметр `network.GqlStubs` через `GqlStubsExtension` (Store + AutoCloseable; >1 параметра — ошибка конфигурации). `GqlStubs.hold(operationName)` → `HeldOperation` (паркует matching `/graphql` до `release()` → `Route.resume`; `close()` unroute/abort). `GqlStubs.shouldReturnBody(operationName, classpathResource)` → `StubbedOperation` (`Route.fulfill` JSON из resources; чужая операция — `fallback`). `GqlStubs.shouldPatchBody(operationName, jsonPath, value)` → `PatchedOperation` (`route.fetch` → Jayway JsonPath `set` → `fulfill` с исходными статусом/заголовками; путь без совпадений → `abort` + падение теста; чужая операция — `fallback`; зависимость `com.jayway.jsonpath:json-path`). `GqlStubs.error(operationName, GqlErrorType, text)` → тот же `StubbedOperation` с GraphQL `errors[].extensions.classification` + `message`. Контракт обработчика — `GqlOperation`. Стабы dual-сессии — только `session.stubs()` при `@Session(useStubs = true)`, не отдельным параметром. `data.MockPhoto` — карточки mock-ленты (description/likes/own); `PhotoCard.checkThatLikes(int)` строит текст `1 like` / `N likes` и проверяет кнопку like в `assertAll`.
- `domain/` — enum UI-текстов: `Notification` (snackbar), `PeopleAction` (кнопки строки People), `FriendStatus` (кнопки + Waiting по статусу), `PhotoAction` (меню Photo actions). Проверка уведомлений — только через `page/component/Snackbar` (страницы делегируют `checkThatNotification` / `checkThatProfileUpdated`); статус строки — `PeoplePage.checkThatStatus` / `PeopleRow.checkThatStatus`.
- Вход только через UI; токены в `localStorage` не подставлять.
- Проход через Playwright MCP ≠ зелёный тест; успех — JUnit через Gradle (`README.md`, `allure-report.ps1`).
- Данные `@User TestUser`: `annotation/user` → `extension/user` → `data/fixture/user` (`UserRequest`, `SingleUserFixture`, декораторы), без широких `DELETE`/`TRUNCATE`.
- Dual UI: `@Session` + `SessionExtension` → второй `BrowserContext` на том же `Browser`, что у `BaseUiTest`. Handles: `session/UserSession` (после UI-login в fixture есть `MainPage`) или `session/GuestSession` (открытый лендинг); оба с `Optional<GqlStubs> stubs` — non-empty только при `@Session(useStubs = true)` (default false; владение/close у fixture до `context.close()`). Фикстуры — `session/fixture` (`UserSessionFixture` / `GuestSessionFixture`). Контракт параметра: `@Session @User(…) UserSession` или `@Session GuestSession` (без `@User`). Пользователя для сессии отдаёт `UserExtension.user(context, index)`. Таймауты — `BrowserTimeoutExtension.apply`; trace сессии — `BrowserTraceExtension.start` до UI-login, Store `trace-<index>`, stop/вложение в `SessionExtension.afterTestExecution`. Образец тестов — `FriendshipActionsTest`.
- Пул `@StaticUser`: `annotation/pool` → `extension/pool` → `data/fixture/pool` (`UsersQueue`, `StaticUserFixture`; без create/delete в БД). Пакет `pool`, не `static` (keyword). Общий каркас: `data/fixture` (`UserFixture`, `TearDown`). Skill `rfr-test-data`.
- Тестовые username — префикс `rfr_`; после suite в `friendship`/`user` (auth+api) строк `rfr_%` быть не должно.
- EngineTestKit: мишени `jupiter/probe/user|pool|stand|allure|gql/` (+ `ProbeReports`); оркестраторы `test/extension/user|pool|stand|allure|gql/`. `@ProbeTarget` (`@Tag("probe")`) + exclude `probe`/`*Case` из suite.
- JDBC: plumbing `data.db.Databases` / `Sql`; разделы БД — небольшие immutable-классы (`AuthAccount`, `Profile`, `Friendship`, `Friendships`) с `create`/`exists`/`delete`, не DAO.
- Suite guards (ServiceLoader, порядок в `META-INF/services/...Extension`): `AllureEnvironmentExtension` (первая — `afterSuite` → `environment.properties`) → `StandReadinessExtension` (ждёт стенд перед `@Tag("ui")`) → `StandSchemaExtension` (Flyway). Каркас — `SuiteExtension`. Опрос стенда — `data/stand/StandReadiness` (`awaitFrom`); скрипт — `scripts/wait-for-stand.sh`. Выключить ожидание: `-Drfr.standCheck=false`; Flyway в мишенях: `-Drfr.schemaCheck=false`. Commit в отчёт: `-Drfr.commit` (Gradle).
- Теги: UI — `ui` (`BaseUiTest`) + `UI` (`@UiTest` на каждом UI-`*Test`); без стека — `fake` (в т.ч. EngineTestKit). Задача `:rfr-e2e:e2e` = тот же suite, что `test` (удобно `--tests '*TabTest'`). Новый тег сначала в README и в skill.
- Браузер UI: `BrowserLifecycleExtension` создаёт Playwright/`newContext` и биндит в `BaseUiTest` (`bindBrowser`/`stopBrowser`) в `BeforeEach`/`AfterEach` (чтобы timeout/trace видели контекст уже в `BeforeEachCallback`; в пакете `test` нет `newContext`). Dual — `@Session` + `SessionExtension` (второй context + UI-login; `useStubs` → `Optional<GqlStubs>` в record). Action-timeout — `BrowserTimeoutExtension.apply` / `TestConfig.defaultTimeoutMs`; параметр `Page` резолвится из `BaseUiTest`; параметр `GqlStubs` — строго один, `GqlStubsExtension`. `@UiTest` — мета-тег `UI` + `BrowserTraceExtension` (screenshots/snapshots/sources, вложение только при падении). `BrowserOptionsFactory` — для `@UsePlaywright`, не обязателен для текущего suite.
- Пакетов `api` / `assertions` нет — не заводить без явной нужды. Конфиг URL — `TestConfig` / `-Drfr.*` (см. README).
- `visual/` — эталонные скриншоты: `BaselineStore` (чтение/запись PNG под `<screenshotDir>/<os>/<browser>/`, `current()` из `TestConfig.screenshotDir()` + OS + `browser()`; `-Drfr.screenshotDir`); `ScreenshotAssertions` (экземпляр с store / `current()`, `assertMatches(name, actualPng)` через `image-comparison`); `ScreenshotMismatchError` (`AssertionError` при расхождении); `MissingBaselineException` (`TestAbortedException`, нет эталона); зависимость `com.github.romankh3:image-comparison:4.4.0`.
- Без комментариев к методам/полям (имена + `@Step`); над классом — краткий Javadoc. В Gradle/SQL/properties — без лишних комментариев.
