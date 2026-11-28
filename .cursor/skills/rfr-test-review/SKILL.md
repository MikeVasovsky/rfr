---
name: rfr-test-review
description: >-
  Ревью тестового кода rfr-e2e на владение ресурсами теста. Применять при diff'ах
  в jupiter/ и data/, новых предусловиях @User и декораторах UserFixture, разборе
  падений с подозрением на утечку данных или общее состояние.
---

# rfr-test-review

Ресурс — всё, что тест получает и обязан вернуть (строки в БД, Page, BrowserContext); для каждого ресурса найти владельца, момент получения, место хранения, момент освобождения.

**Владелец — дерево декораторов.** В Store лежит только корень UserFixture из UserRequest.fixture(), Store закрывает его как AutoCloseable; каждый декоратор владеет своим origin и partners. Поля extension'а, статика и ThreadLocal ресурсом не владеют.

**AutoCloseable-фикстуры — только в `data/fixture`.** Любая фикстура тестовых данных, которая реализует `AutoCloseable` (закрывается через Store / `close()`), живёт в пакете `data/fixture` (и подпакетах `user` / `pool` / …). Ошибка ревью: `AutoCloseable`-фикстура в `jupiter/`, `test/`, `model/`, `data/db` и т.п.

**ParameterResolver отдаёт только `record`.** В параметр тестового метода extension через `ParameterResolver` передаёт снимок данных — Java `record` (как `TestUser`), а не саму `AutoCloseable`-фикстуру и не mutable-класс владения. Фикстура остаётся в Store; в тест уходит только record. Ошибка ревью: `resolveParameter` возвращает `UserFixture` / `StaticUserFixture` / иной non-record; параметр теста типизирован фикстурой вместо record.

**Явная передача fixture в тест запрещена.** Тест не получает и не держит `UserFixture` / декораторы / иные `AutoCloseable`-фикстуры: ни параметром метода (`@User UserFixture …`, `@StaticUser StaticUserFixture …`), ни через `ParameterResolver`, ни полем/локальной переменной из Store/extension. Владение и `close()` — только у дерева фикстур в Store; тест видит только record-снимок. Ошибка ревью: любой путь, где fixture «торчит» в тестовый метод или тестовый класс как аргумент/поле API.

**Слот пула — ресурс; очередь им не владеет.** Взятый из `UsersQueue` пользователь принадлежит `StaticUserFixture` в Store (`put` до `acquire`/`create`, `close` возвращает только взятого). Статическая очередь хранит свободные слоты и ресурсом не владеет; `reset`/seed — только в тестах extension’а, не в UI-сценариях. Проба: после упавшего `@StaticUser`-теста размер пула восстановлен (`UsersQueueExtensionTest`).

**Регистрация до частичной подготовки.** put в Store до create(); create() не атомарен (Account, Profile, партнёры, Friendship), поэтому close() обязан работать после падения на любом шаге.

**Симметрия create/close.** Декоратор удаляет ровно то, что создал, адресно по username, в обратном порядке (свои строки → partners → origin) через Teardown, чтобы шаги были независимы и ошибки не терялись. Без широких DELETE/TRUNCATE.

**Новое предусловие — новый декоратор.** Композиция в UserRequest.fixture(), а не флаг в BaseUserFixture и не ветка в UserExtension; extension знает только UserRequest и UserFixture.

**Один @User — один параметр TestUser и один ключ Store с индексом параметра.** Связанные пользователи — внутри TestUser и дерева фикстур, не отдельными параметрами.

**Браузерными ресурсами владеет BaseUiTest / SessionExtension.** Основной Page/BrowserContext — `BrowserLifecycleExtension` на `BaseUiTest`; второй контекст — `SessionExtension` + `SessionFixture` в Store (не создавать `newContext` в тестах). Трассировка сессии: стартует `SessionExtension` сразу после создания контекста и до UI-login; `Tracing` в Store по ключу `trace-<index>`; останавливает и прикладывает к Allure `SessionExtension.afterTestExecution`, а не `close()` фикстуры (Store закрывается после завершения теста в Allure); у зелёного теста trace-файл не сохраняется.

**Слои.** В jupiter нет SQL и локаторов; в data нет JUnit, SQL только в data/db, db не зависит от data; в test нет локаторов и SQL.

**PO без транспорта и бэка.** В `page/` и `page/component` запрещены `waitForResponse` / `waitForRequest`, `route`/`unroute`, разбор `postData`, фильтры по `/graphql` и GraphQL-операциям, любые ожидания/проверки сети вместо UI. Page Object работает только с UI; синхронизация — snackbar, поля, ошибки, видимость элементов (web-first). Ошибка ревью: транспорт или знание бэка в PO (как `waitForResponse` + `UpdateUser`).

**Декларативная регистрация class-level extension.** Extension с областью класса (`BeforeAll`/`AfterAll` и всё, что должно жить на классном контексте) через `@ExtendWith` / meta-annotation с `@ExtendWith` вешается **только** на сам тестовый класс (`TYPE`) или на **статическое** поле класса. Любое другое место объявления такого extension — **ошибка** ревью: instance-поле, метод, параметр метода/конструктора/lifecycle, meta на этих элементах. Пример ошибки: `@Test void t(@ExtendWith(ClassScopedExtension.class) …)` или `@ExtendWith(ClassScopedExtension.class)` на методе. Method/parameter-level `@ExtendWith` допустим **только** если extension по смыслу method/parameter-scoped (не class-level).

**Без программной регистрации extension.** Предпочтение — `@ExtendWith` / meta-annotation с `@ExtendWith`; глобально — `junit-platform.properties` (в т.ч. `junit.jupiter.extensions.autodetection.enabled` для регистрации через ServiceLoader). `@RegisterExtension`, ручной `registerExtension` / API launcher ради «просто повесить» extension — **ошибка** ревью, если экземпляр **не** настраивается через конструктор или builder (аргументы, флаги, зависимости). Допустимо `@RegisterExtension` только когда без сконструированного экземпляра конфигурацию не выразить декларативно. Ошибка ревью: `@RegisterExtension static final X x = new X()` при наличии no-arg и отсутствии настройки — заменить на `@ExtendWith(X.class)` или на запись в `junit-platform.properties`, если нужен глобальный scope.

**Extension безопасен для любого тестового метода.** Нельзя опираться на то, что extension зарегистрирован только над «своими» тестами с нужной аннотацией/параметром. Callback'и (`beforeEach` / `afterEach` / resolver и т.д.) обязаны быть no-op или иначе безопасны, когда метод без `@User` / `@StaticUser` / нужного параметра: без NPE, без лишних create/delete, без порчи Store и без предположения «раз меня вызвали — значит ресурс нужен». Код должен выдерживать регистрацию на тестовом **классе** и **глобально** через `junit-platform.properties` (включая autodetection ServiceLoader), когда Jupiter вызывает extension и для чужих методов suite. Ошибка ревью: ранний обязательный side-effect без проверки аннотации/параметра; жёсткая привязка к одному probe/UI-классу; падение на методе без предусловия.

**Реализации `SuiteExtension` — только ServiceLoader.** `StandReadinessExtension`, `StandSchemaExtension`, `AllureEnvironmentExtension` и другие impl `SuiteExtension` регистрируются через `META-INF/services/org.junit.jupiter.api.extension.Extension` (при `junit.jupiter.extensions.autodetection.enabled=true`). Подключение через `@ExtendWith` / meta с `@ExtendWith` / `@RegisterExtension` на тестовом классе — **ошибка** ревью (ломает единый suite-порядок и обходит SPI). Проба: временный `@ExtendWith(StandReadinessExtension.class)` должен дать это замечание.

**Allure `@Step` и `toString`.** Если объект (enum, record, class) подставляется в текст шага Allure через плейсхолдер `{name}` в `@Step("… {name} …")`, у типа обязан быть осмысленный `toString()`, который выводит **всё важное содержимое** для отчёта (не default `Enum.name()` / identity hash и не «пустой» toString). Примеры: `FriendStatus` — имя статуса, список кнопок (`PeopleAction`) и флаг/лейбл Waiting; `Notification` / `PeopleAction` / `PeopleTab` — UI-текст. Ошибка ревью: тип в `{…}` шага без override `toString` или toString без полей, по которым читают шаг в Allure.

**Несколько assert → `assertAll`.** В методе PO / UI-теста с **более чем одной** проверкой (`PlaywrightAssertions.assertThat` и т.п.) все assert оборачиваются в один `org.junit.jupiter.api.Assertions.assertAll` с **заголовком-сообщением о сути ошибки** (какое бизнес-ожидание нарушено; не дублировать `@Step` без смысла). Это **исключение** из запрета JUnit Assertions в PO: разрешены только `assertAll` и `Executable` как обёртка; `assertEquals` / `assertTrue` / … по-прежнему ошибка. Один assert — без `assertAll`. Ошибка ревью: два и более подряд `assertThat` в одном методе без `assertAll`; `assertAll` без понятного business-сообщения.

**Каждый вывод подтверждён** пробой в `jupiter/probe/user|pool/*` через оркестраторы `test/extension/user|pool/*` (EngineTestKit, exists() из db, цели Observed и Failing) или конкретной строкой кода; без найденной причины изменений не предлагать.

## Формат ответа

Для каждого ресурса — владелец, получение, хранение, освобождение; для каждого замечания — файл и строка, сценарий сбоя, как воспроизвести (какая проба или какой падающий шаг create()); три списка — «подтверждено запуском», «по чтению кода», «не проверено». Если дефектов нет — так и сказать и перечислить ограничения решения.
