# HW12 — отчёт для PR (параллельный запуск)

База ветки: `hw/12-parallel` от `11-hw`. Б3 ещё не делался.

## Summary

- Перед Б1 конфиг выровнен под конец занятия 12: параллель только у задачи `:rfr-e2e:e2e`, `test` последовательный, потоки из `-Drfr.threads` (default 4).
- **Б1.** Две поломки изоляции: static `Page` и static `Locator`. Каждая — отдельный коммит и `git revert`. В итоговом коде static `Page` / `Locator` нет.
- **Б2.** Замер цены `@Isolated` на самом длинном UI-классе `FriendshipActionsTest`. `@Disabled` и `@Isolated` — отдельные коммиты и `git revert`. В итоговом коде этих аннотаций на классе нет.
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

## Что сделал агент / что руками

Агент: выровнял конфиг, смоделировал обе поломки Б1, прогнал классы, разобрал Allure, сделал revert. Для Б2 прогрел полный suite, выбрал самый длинный класс, снял медианы `T` / `T_класс` / `T_остальные` / `T_iso`, сделал commit и revert `@Disabled` и `@Isolated`.

Полный suite для Б1 отдельно не гоняли. Для Б2 гоняли `:rfr-e2e:e2e` на 4 потоках.
