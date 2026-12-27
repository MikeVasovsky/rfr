# HW12 — отчёт для PR (параллельный запуск)

База ветки: `hw/12-parallel` от `11-hw`. Б2 и Б3 ещё не делались.

## Summary

- Перед Б1 конфиг выровнен под конец занятия 12: параллель только у задачи `:rfr-e2e:e2e`, `test` последовательный, потоки из `-Drfr.threads` (default 4).
- **Б1.** Две поломки изоляции: static `Page` и static `Locator`. Каждая — отдельный коммит и `git revert`. В итоговом коде static `Page` / `Locator` нет.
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

## Что сделал агент / что руками

Агент: выровнял конфиг, смоделировал обе поломки, прогнал классы, разобрал Allure, сделал revert.

Не гоняли полный `./gradlew e2e`: после отката проверяли только затронутые классы на 4 потоках.
