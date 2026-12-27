# HW12 — отчёт для PR (параллельный запуск)

База ветки: `hw/12-parallel` от `11-hw`.

## Summary

- Перед Б1 конфиг выровнен под конец занятия 12: параллель только у задачи `:rfr-e2e:e2e`, `test` последовательный, потоки из `-Drfr.threads` (default 4).
- **Б1.** Две поломки изоляции: static `Page` и static `Locator`. Каждая — отдельный коммит и `git revert`. В итоговом коде static `Page` / `Locator` нет.
- **Б2.** Замер цены `@Isolated` на самом длинном UI-классе `FriendshipActionsTest`. `@Disabled` и `@Isolated` — отдельные коммиты и `git revert`. В итоговом коде этих аннотаций на классе нет.
- **Б3.** Общий справочник `country`: фикстура `@TemporaryCountry`, два класса `CountryListReadTest` / `CountryListWriteTest`, гонка до блокировки, `@ResourceLock("rangiffler-api.country")`, решения шага 6.
- Версия `rfr-e2e`: `1.6.0`.

## Выравнивание конфига

`junit-platform.properties` больше не содержит `junit.jupiter.execution.parallel.*`. Параллель задаётся только в `rfr-e2e/build.gradle` у задачи `e2e`:

- `mode.classes.default=concurrent`
- `mode.default=same_thread`
- `strategy=fixed`
- `parallelism` и `max-pool-size` из `-Drfr.threads`

Замеры и прогоны Б1 шли через `./gradlew :rfr-e2e:e2e`, не через `runE2e` / `:rfr-e2e:test`.

## Б1. Static-поля Page и локаторов

Затронутые классы модели A: `FriendsTabTest`, `IncomeInvitationsTabTest`, `ProfileTest`. Страница писалась в `SharedPage.page` в начале теста и дальше бралась только оттуда.

Модель B: `PeopleTable.tableRows` стал `static` и создавался только при первом `new PeopleTable(...)`. Гоняли `io.student.rangiffler.test.people.*`.

Прогрев в таблицу не входит. После отката затронутые классы на 4 потоках зелёные.

### Таблица прогонов

| Модель | Потоки | Прогонов | Падений | Текст ошибки |
|---|---|---|---|---|
| A. static `Page` | 1 | 1 | 0 / 13 | — |
| A. static `Page` | 4 | 5 | 10, 10, 11, 11, 11 из 13 | `TargetClosedError`; `Playwright connection closed`; `Object doesn't exist: request@…`; `Page URL expected http://localhost:3001/my-travels Received: http://localhost:3001/people` |
| B. static `Locator` | 1 | 1 | 10 / 25 | `Playwright connection closed` на `hasCount` / `checkThatPeople` |
| B. static `Locator` | 4 | 5 | 10 / 25 в каждом из 5 прогонов | то же: `Playwright connection closed` |

Коммиты:

- `8081d06` модель A
- `b372de7` revert A
- `2fc88d2` модель B
- `5e430d8` revert B

### Разбор падений модели A, 4 потока

Классы шли параллельно и писали в одно JVM-поле `SharedPage.page`. Типичные исходы:

- поток Profile логинился, а другой класс уже сменил static-страницу: URL оставался `/authorized?code=…` или становился `/people` вместо `/my-travels`;
- Playwright-драйвер чужого потока закрывал context: `Target page, context or browser has been closed`, `Playwright connection closed`, `Object doesn't exist: request@…`;
- `net::ERR_ABORTED` на `/people` или `/profile`, когда навигацию оборвал чужой `goto` или `close`.

`same_thread` методы одного класса не пересекает, но static поле общее на все классы.

### Ложнозелёный тест

Прогон модели A, 4 потока, JVM pid `17452`.

`IncomeInvitationsTabTest.shouldShowEmptyIncomeInvitations` **passed**. В Allure логин `rfr_FDFMLfew`, затем:

- `Открыть страницу People` → `Navigate to http://localhost:3001/people` в `5145454`;
- `Открыть вкладку Income invitations`;
- `Проверить пустой список пользователей` в `5146118`.

В том же окне `ProfileTest.shouldPersistAvatarAfterReload` логинится как `rfr_ORaEwPzmw` и **падает**:

```
Page URL expected to be
Expected: http://localhost:3001/my-travels
Received: http://localhost:3001/people
```

По шагам Allure:

1. Profile после Sign in ждёт `/my-travels` с `5144446` по `5149610`.
2. Income в `5145454` открывает `/people`.
3. URL-проверка Profile видит `/people`.
4. Income в `5146118` успешно видит `There are no users yet`.

Profile-тест сам на `/people` не ходит. Оба смотрели одну static-страницу. У свежего пользователя Profile нет invitations, поэтому слабый assert Income проходит на чужой сессии.

Тот же след в прогреве: `ProfileTest.shouldPersistLocationAfterReload` ждал `/my-travels` у `rfr_cUEbwj` и получил `/people`.

### Модель B: почему один поток уже красный

Методичка ждала зелёный однопоточный прогон. У нас `BrowserLifecycleExtension` закрывает браузер после каждого теста. Static `tableRows` создаётся один раз и остаётся привязан к первой странице. Следующий тест, который зовёт `checkThatUsersCount` / `checkThatPeople`, падает с `Playwright connection closed`.

Зелёными остаются тесты, которые static поле не трогают: пустой текст `There are no users yet`, ARIA snapshot строки, `row()` от своего `page`. В пяти прогонах на 4 потоках картина та же: 10 падений из 25, набор зелёных тестов не менялся. Ложнозелёного `hasCount` не поймали: после закрытия первой страницы счётчик стабильно красный. Опасность в другом: часть assert смотрит свой `page`, часть — чужой/закрытый локатор, и сюита может выглядеть «почти зелёной».

## Ответы на вопросы Б1

**Почему в один поток обе модели зелёные?**

Для static `Page` — да: тесты идут друг за другом, поле перезаписывается своей страницей до `close`. Для static `Locator` в этом репозитории однопоточный прогон уже красный из‑за lifecycle «браузер на тест». Если бы браузер жил на весь класс, второй тест того же класса мог бы читать таблицу первой страницы и иногда пройти по совпавшему `hasCount`.

**Почему `mode.default=same_thread` от этого не спасает?**

Он сериализует методы одного класса. Классы при этом `concurrent`. Static поле одно на JVM, его перезаписывает другой класс в другом потоке.

**Почему `static Locator` опаснее, чем `static Page`, даже если ни один тест не упал?**

`Page` каждый тест хотя бы перезаписывает своим объектом. Static `Locator` навсегда привязан к первой странице. В `PeopleTable` часть проверок идёт через свой `page` (`row()`, пустое сообщение), часть — через static `tableRows`. Можно получить зелёный ARIA-тест на правильной строке и одновременно сломанный счётчик. Если счётчик случайно совпадёт, падения не будет совсем.

## Б2. Цена `@Isolated`

Методичка брала `MyTravelsMockTest`. По прогреву полного `:rfr-e2e:e2e` на 4 потоках самый длинный класс — `FriendshipActionsTest` (6 тестов, dual session): 46.6 с. `MyTravelsMockTest` третий: 23.6 с. Дальше меряли `FriendshipActionsTest`.

Команда: `.\gradlew.bat :rfr-e2e:e2e "-Drfr.threads=4"`. Общее время — wall `Measure-Command`. Время класса — `time` у `<testsuite>`. Прогрев в таблицу не входит. Все зачётные прогоны зелёные: 81 тест, 0 падений. Skipped 7: `PhotoDeleteTest` и visual без эталонов Windows/Chromium.

| Величина | Прогон 1 | Прогон 2 | Прогон 3 | Медиана |
|---|---|---|---|---|
| `T` wall, с | 102.327 | 103.436 | 187.625 | **103.436** |
| `T` `FriendshipActionsTest`, с | 50.786 | 50.375 | 105.165 | **50.786** |
| `T_класс` wall, с | 70.210 | 64.301 | 63.680 | **64.301** |
| `T_класс` XML, с | 57.218 | 54.836 | 54.576 | **54.836** |
| `T_остальные` wall, с | 123.105 | 100.937 | 113.341 | **113.341** |
| `T_iso` wall, с | 129.487 | 124.291 | 122.184 | **124.291** |
| `T_iso` `FriendshipActionsTest`, с | 32.350 | 30.880 | 31.785 | **31.785** |

Коммиты:

- `4ae466b` `@Disabled` на `FriendshipActionsTest`
- `72c6fb0` revert `@Disabled`
- `6e8dd7d` `@Isolated` на `FriendshipActionsTest`
- `7b53ac9` revert `@Isolated`

### Что видно по таймстемпам

Без `@Isolated` класс пересекался с 13–14 другими классами. С `@Isolated` во всех трёх прогонах пересечений 0: класс стартовал после остальных, включая уже изолированные fake EngineTestKit-классы.

`T_iso` (124 с) больше `T` (103 с) примерно на 21 с. Это близко ко времени изолированного класса в том же suite (~32 с), а не к `T_остальные + T_класс` (113 + 55 ≈ 168 с).

Почему сумма завышена:

- `T_класс` гоняли отдельно: Gradle/JVM и холодный dual-session класс дали ~55 с XML и ~64 с wall. В полном изолированном прогоне тот же класс занял ~32 с.
- `T_остальные` по медиане вышел даже больше `T`: разброс wall большой, третий прогон `T` вообще 188 с. По одному прогону без выброса `T` и `T_остальные` близки: в `T` run2 `ProfileTest` закончился позже `FriendshipActionsTest`, класс не был критическим путём wall time.
- Честная цена изоляции здесь: к параллельному хвосту добавляется время класса, которое раньше пряталось внутри тех же ~100 с.

`@Isolated` на уже существующих fake-классах (`SessionExtensionTest`, `AllureEnvironmentExtensionTest`, `ScreenshotDiffExtensionTest`, `GqlStubsExtensionTest`, `StandReadinessExtensionTest`) не трогали.

### Есть ли общее состояние у `FriendshipActionsTest`

Нет общего изменяемого состояния. Static-полей нет. Каждый тест создаёт своих `@User` / `@Session` пользователей с уникальными `rfr_` username, логинится в свои context и проверяет свои заявки, друзей и пустые списки текущего пользователя. Dual session удлиняет класс, но не требует `@Isolated`. Изоляция нужна, если тест останавливает фронт, меняет настройки стенда или иначе портит общий ресурс.

То же для `MyTravelsMockTest` из методички: mock-лента из JSON, свой пользователь и браузер на тест, static только константы.

## Б3. Общий справочник стран и `@ResourceLock`

Тесты разнесены в два класса, чтобы они могли идти параллельно: `CountryListWriteTest` (`@TemporaryCountry`, ищет созданную страну в Location) и `CountryListReadTest` (число OPTION в Location = `SELECT COUNT(*) FROM country`). Читающий тест сначала открывает список и проверяет `Canada`, затем сравнивает count — это честно расширяет окно без `sleep`.

Фикстура: `CountryFixture` / `AllureCountryFixture`, SQL `create_country.sql` / `delete_country.sql`. Код `rfr_` + 8 символов, имя `Rfrland …`. Флаг копируется у существующей строки. `CountryExtension` кладёт фикстуру в Store до `create()`, в тест уходит имя страны, `afterEach` вызывает `close()`.

### Гонка до блокировки

Команда: `.\gradlew.bat :rfr-e2e:e2e --tests "*CountryList*" "-Drfr.threads=2"`.

Первая серия из 10 прогонов (до проверки `Canada` в читающем тесте): 9 зелёных, одно падение на логине (`/my-travels` vs `/`) — не расхождение числа стран. После расширения окна читающего теста:

| Прогонов | Падений | Сообщение |
|---|---|---|
| 10 | **10 / 10** | `CountryListReadTest`: `Locator expected to have count. Expected: 238, Received: 239` |

Пишущий тест во всех 10 прогонах был зелёный. Читающий видел в UI 239 пунктов (справочник + временная страна), а JDBC после удаления временной строки возвращал 238. После suite в `country` снова 238 строк, хвостов `rfr_%` / `Rfrland %` нет.

### После `@ResourceLock`

`CountryListReadTest` — `@ResourceLock(value = "rangiffler-api.country", mode = READ)`.
`CountryListWriteTest` — тот же ресурс, `READ_WRITE`.

| Потоки | Прогонов | Падений |
|---|---|---|
| 2 | 10 | 0 / 10 |
| 4 | 10 | 0 / 10 |

По XML timestamp классы больше не пересекаются: `READ_WRITE` сериализует писателя относительно читателя. После прогонов снова 238 стран и 0 пользователей `rfr_%`.

### Шаг 6. Кому ещё нужна блокировка

Лишняя блокировка сериализует тесты без нужды. Смотрели тесты, которые трогают страны:

| Тест | Блокировка | Почему |
|---|---|---|
| `ProfileTest.shouldPersistLocationAfterReload` | не нужна | выбирает конкретную `Canada`; лишняя временная страна не мешает клику по имени |
| `ProfileTest.shouldChangeCountryDeterministically` | не нужна | то же: `Canada` → `France`, без сравнения размера справочника |
| `ProfileTest.shouldResetToSavedProfileValues` | не нужна | выбирает `Canada` / `France` по имени, размер списка не проверяет |
| `ProfileNegativeTest.shouldResetUnsavedProfileChanges` | не нужна | `selectLocation` по имени из фиксированного набора |
| `MyTravelsMockTest` | не нужна | страны из mock-ленты JSON, таблицу `country` не читает целиком и не пишет |
| `AddPhotoDialogTest` | не нужна | ARIA-снимок диалога с дефолтной `Russian Federation`, не каталог |

Прогон `test.profile.*` + `MyTravelsMockTest` + `AddPhotoDialogTest` на 4 потоках вместе с пишущим `CountryListWriteTest` — зелёный.

### Ответы на вопросы Б3

**Почему у читающего теста `READ`, а не `READ_WRITE`?**

Читающий тест справочник не меняет. Несколько читателей могут держать `READ` одновременно и идти параллельно. `READ_WRITE` у читателя запретил бы это без выигрыша в корректности. Если читающих тестов станет три, все трое с `READ` смогут идти вместе; остановит их только писатель с `READ_WRITE`.

**Почему здесь не подходит `@Isolated` из Б2?**

`@Isolated` останавливает весь остальной suite, пока класс идёт. Справочник волнует только тесты, которые читают `country` целиком или пишут в неё. Остальные классы могут продолжать параллельно. `@ResourceLock` сериализует только участников одного ресурса.

**Почему имя ресурса — имя таблицы, а не имя класса теста?**

Ресурс — общая таблица `rangiffler-api.country`, а не конкретный класс. Имя класса связало бы блокировку с одним тестом: другой читатель или писатель той же таблицы не увидел бы тот же lock. Схема и таблица совпадают с тем, что реально шарится.

## Ревью `test-reviewer` (Б3: `jupiter/` и `data/`)

Ревьюер смотрел код без прогона. Каждое замечание сверено строкой кода или уже снятым прогоном.

Ресурсы:

- Временная страна: владелец `AllureCountryFixture` → `CountryFixture` в Store `CountryExtension` (ключ `country-<index>`). Получение: `beforeEach` `put` до `create()`. Хранение: Store, в тест уходит только имя `String`. Освобождение: `afterEach` `remove` + `close()` → `Country.delete()` по `code`. `Country.create` идёт в `Databases.API.run` (транзакция).
- Пользователь `@User`: как раньше, дерево `UserFixture`.
- Page / BrowserContext: `BrowserLifecycleExtension` / `BaseUiTest`.

Ответы на вопросы ДЗ:

- Кто владеет временной страной: фикстура в Store, не тест и не static-поле.
- Удаляется ли страна, если тест упал до проверки: да, `afterEach` вызывается и после падения (`CountryExtension.java:64-74`); `close()` no-op, если `create()` не записал поле (`CountryFixture.java:39-43`). После прогонов в таблице 238 стран, хвостов `rfr_%` / `Rfrland %` нет. Отдельного красного `CountryListWriteTest` не гоняли.
- Может ли страна одного теста попасть в список другого: без `@ResourceLock` — да, 10/10 падений `CountryListReadTest` `Expected: 238, Received: 239`. С блокировкой Read/Write — нет на 20 прогонах.

### Замечание 1. Временная страна может оказаться в списке теста без lock

Подтверждено по коду: `ProfileTest`, `ProfileNegativeTest` и `AddPhotoDialogTest` не берут `@ResourceLock`, а `selectLocation` / ARIA смотрят Location. JUnit сериализует только участников `rangiffler-api.country`.

Не чиним добавлением lock на эти классы. Шаг 6 ДЗ: лишняя блокировка — ошибка. Эти тесты ищут страну по `img` с именем (`ProfilePage.locationOption`), размер справочника не проверяют. Совместный прогон `test.profile.*` + `MyTravelsMockTest` + `AddPhotoDialogTest` с `CountryListWriteTest` на 4 потоках был зелёный (`ProfileTest` и `CountryListWriteTest` стартовали в одну метку XML `2026-12-27T11:51:01.836Z`).

### Замечание 2. `String` вместо `record`

Не ошибка владения и не чиним. Skill просит `record`, ДЗ задаёт `@TemporaryCountry String country`. Фикстура в тест не уходит.

Иных подтверждённых дефектов владения, слоёв и PO нет. Ограничение: отдельной EngineTestKit-пробы для `CountryExtension` нет.

## Что сделал агент / что руками

Агент: выровнял конфиг, смоделировал обе поломки Б1, прогнал классы, разобрал Allure, сделал revert. Для Б2 прогрел полный suite, выбрал самый длинный класс, снял медианы `T` / `T_класс` / `T_остальные` / `T_iso`, сделал commit и revert `@Disabled` и `@Isolated`. Для Б3 написал фикстуру и тесты, воспроизвёл гонку, поставил `@ResourceLock`, повторил прогоны, записал шаг 6 и ответы.

Полный suite для Б1 отдельно не гоняли. Для Б2 гоняли `:rfr-e2e:e2e` на 4 потоках. Для Б3 гоняли `*CountryList*` и связанный набор profile/travels, не весь suite.
