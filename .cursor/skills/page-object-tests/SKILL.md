---
name: page-object-tests
description: >-
  Develops UI tests with Page Object (Playwright Java, JUnit, Allure) for Rangiffler e2e.
  Use when creating or changing Page Objects, components, UI tests in rfr-e2e,
  or when the user asks how to structure Page Object tests.
---

# Page Object tests (rfr-e2e)

## Rules

1. Класс `final`, поля `private final`: `Page`, `Locator`, компоненты. Исключение — `public static final String URL` с базой из `TestConfig`; он есть у каждой страницы, даже если на неё попадают только переходом.

2. Конструктор принимает только `Page` и только присваивает поля: без переходов, кликов, проверок, ожиданий и SQL.

3. Композиция вместо наследования: общие части (`CredentialsForm`, `HeaderComponent`) — компоненты с тем же `Page`, базовых классов нет.

4. Каждый публичный метод страницы и компонента — с `@Step`, и каждый параметр попадает в текст шага: `@Step("Заполнить форму входа: {username} / {password}")`. Тип объекта в `{…}` обязан иметь осмысленный `toString()` со всем важным содержимым (см. skill `rfr-test-review`, правило Allure `@Step` и `toString`).

5. Переход возвращает объект следующей страницы, действие и проверка на текущей — `this`.

6. Одно бизнес-действие — один метод, имя которого называет форму: это пример необязательно называть так, называй по логике действия на странице `fillLoginForm(username, password)`, `fillRegistrationForm(...)`. Без безликих `fillForm`/`fill`/`submit` и цепочек `fillUsername().fillPassword()`; отдельный метод на поле — только если тесту нужно именно поле (валидация).

7. Действие отдельно от проверки: `fill…`/`click…` ничего не проверяют; `checkThat…` только проверяют и ничего не кликают.
   **Assertions — только Playwright web-first:** `PlaywrightAssertions.assertThat(page|locator)` (`isVisible`, `hasText`, `hasURL`, …). Не использовать `assertThat(apiResponse)` в PO/UI-тестах как замену UI-проверки.
   **Запрещено** любые другие проверки в UI Page Object / UI-тестах: `org.junit.jupiter.api.Assertions` (`assertEquals` / `assertTrue` / …), AssertJ, Hamcrest, TestNG Assert, `locator.isVisible()` / `isHidden()` / `count()` / `textContent()` + ручной assert, `waitForTimeout`, самописные poll/retry. Состояние страницы ждут только web-first assertions и auto-wait у `click`/`fill`.
   **Исключение:** `org.junit.jupiter.api.Assertions.assertAll` (и `Executable`) — разрешён в PO и UI-тестах **только** как обёртка над несколькими Playwright `assertThat` в одном методе. Другие методы `Assertions.*` по-прежнему запрещены.
   **Несколько assert в одном методе:** если в методе больше одного `assertThat` / проверки — обернуть их в один `assertAll("…", …)` (лямбды/`Executable`), чтобы Allure/JUnit показали все падения сразу, а не остановились на первом. Заголовок `assertAll` — понятное **сообщение о сути ошибки** (какое бизнес-ожидание нарушено), не копия `@Step`. Один assert — без `assertAll`.

7a. **PO только UI — без транспорта и бэка.** Page Object и `page/component` ничего не знают про HTTP/GraphQL/REST, URL API, тело запроса, `operationName`, статусы ответа и сеть.
   **Запрещено** в PO: `page.waitForResponse` / `waitForRequest`, `page.route` / `unroute`, разбор `response.request().postData()`, фильтры по `/graphql` и именам операций (`UpdateUser` и т.п.), прямые API-вызовы, ожидание бэка вместо UI.
   Синхронизацию после действия дают UI-сигналы: snackbar, текст ошибки, значение поля, disabled/enabled, появление/исчезновение элемента — через web-first assertions / auto-wait.
   **В UI-тесте** (не в PO) допустимо ждать GraphQL через `network.AwaitedGqlOperation` (`GET_FEED.await(page, action)` или `new AwaitedGqlOperation("…").await(…)`) вокруг действия, которое триггерит запрос, затем вызывать `checkThat…` по UI. Тело запроса разбирает package-private `network.GqlRequest` (Jackson 3).

8. Без `checkThatOpened`, `checkPageLoaded`, `isLoaded`, `waitUntilLoaded`: `click`/`fill` ждут элемент, web-first assertions ждут состояние. URL и видимость страницы проверяем, только когда переход и есть предмет теста.

9. Локаторы: `getByRole` / `getByLabel` / `getByPlaceholder` / `getByText` / `getByTestId`. Без `first()`/`nth()`, MUI-классов и XPath; неуникальный элемент сужай родителем: `page.getByRole(AriaRole.BANNER).getByRole(…)`. Карточка и строка списка ищутся по роли и уникальному тексту (`getByRole` + `filter(hasText)`). Кнопки и действия — только внутри этого компонента, не от страницы.

10. Поля ввода (`getByLabel`, и при необходимости `getByPlaceholder` / `getByRole` для combobox) — **только с полным совпадением** (`exact = true`). Кнопки, ссылки, текст — тоже с `exact`, если ищете по `name`/`text`.

11. Не раздувать аргументы локаторов: повторяющиеся `new Page.GetBy*Options().setExact(true)` выносить в `LocatorOptions` (`exactLabel()`, `exactRole(name)`, `exactLocatorRole(name)`, `exactText()`) и подключать static import. То же для любых часто создаваемых Options/фильтров в аргументах — отдельный метод ради читаемости.

12. Проверка не должна быть тавтологией локатора: `assertThat(heading("Travels map")).hasText("Travels map")` ничего не доказывает. Ожидаемое значение приходит из теста (`checkThatUsername(username)`).

13. Вход только через UI; `access_token`/`id_token` в `localStorage` не подставлять (до занятия 13).

14. Без комментариев к методам и полям: смысл методов передают имена и текст `@Step`. Над каждым классом — краткий Javadoc: за что отвечает класс.

15. Тексты уведомлений — только `domain.Notification`; проверка — только через `page/component/Snackbar` (`checkThatShown`), страница делегирует (`checkThatNotification`, `checkThatProfileUpdated`). Подписи кнопок строки People — `domain.PeopleAction`. Статус friendship в строке — `domain.FriendStatus` (кнопки + плашка Waiting); проверка — `PeopleRow.checkThatStatus` / `PeoplePage.checkThatStatus` (не строковые литералы Waiting/кнопок в PO/тестах). Новый текст UI — новое значение enum.

16. Группы тестов — через JUnit `@Tag` (или мета-аннотацию с `@Tag`). Каждый конкретный UI-`*Test` помечай `@UiTest` (`@Tag("UI")`); `BaseUiTest` поднимает браузер/timeout и даёт `@Tag("ui")` для stand/фильтра. Не-UI заглушки — `@Tag("fake")`. Запуск: `-DincludeTags=ui` / `UI` или `.\allure-report.ps1 -Tag ui`. Допустимые теги — `rfr-e2e/README.md`; новый тег сначала в README и сюда.

17. Каждый `@Test` — с `@DisplayName("…")` (человекочитаемое имя сценария для отчёта). Шаги Allure для UI даёт `@Step` на методах PO (п. 4): в тесте вызывай PO напрямую, **без** обёртки `Allure.step`, если она только дублирует текст `@Step`. `Allure.step` в UI-тесте — исключение: группировка нескольких разнородных действий без общего PO-метода, или проверки **без** PO (`assertEquals` и т.п. в fake/extension). Не плодить вложенность «Allure.step → тот же смысл @Step».

18. Скриншотные проверки — только в PO/компоненте методом `checkThatScreenshot(name)` / `checkThat…Screenshot(name)` с `@Step` и `{name}` в тексте; тест передаёт имя эталона, PO не хранит его.
   - Перед снимком ждём состояние страницы web-first: индикатор загрузки скрыт, `<img>` загружены (`evaluateAll` + `Promise`), число элементов — `hasCount`. Без `waitForTimeout`.
   - Снимок: `ScreenshotAnimations.DISABLED` + `ScreenshotCaret.HIDE`, целевой элемент через `getByTestId` / роль (например `photo-feed`), не вся страница без нужды.
   - Сравнение — только `visual.ScreenshotAssertions.current().assertMatches(name, bytes)`; свои сравнения пикселей и `Assertions.*` запрещены.
   - Имя эталона — kebab-case, при тематических тестах заканчивается темой: `travels-card-paris-light`, `people-friends-dark`. Эталоны лежат в `src/test/resources/screenshots/<os>/<browser>/`; новые снимаются с `-Drfr.updateScreenshots=true` (тест абортится `BaselineWrittenException`), PNG открыть глазами и коммитить отдельным коммитом.
   - Данные кадра должны быть детерминированы: для списков с живыми данными подменять GraphQL через `GqlStubs.shouldReturnBody`, иначе кадр не совпадёт между прогонами.

## Where code lives

- Config: `rfr-e2e/.../config/TestConfig.java`
- Domain enums: `rfr-e2e/.../domain/` (`Notification`, `PeopleAction`, `FriendStatus`, `PhotoAction`)
- Pages: `rfr-e2e/.../page/`
- Components: `rfr-e2e/.../page/component/` (`HeaderComponent`, `CredentialsForm`, `Snackbar`, `PeopleTable` → `PeopleRow`)
- Locator helpers: `rfr-e2e/.../utils/LocatorOptions.java`
- UI tests: `rfr-e2e/.../test/{auth,profile,session}/` (+ `BaseUiTest` in `test/`)
- Browser lifecycle: `BrowserLifecycleExtension` + `BaseUiTest` (`@Tag("ui")`); dual — `@Session` + `SessionExtension`; action-timeout — `BrowserTimeoutExtension`; trace — `BrowserTraceExtension` через `@UiTest`
- Run / Allure: `rfr-e2e/README.md`, `rfr-e2e/allure-report.ps1`
