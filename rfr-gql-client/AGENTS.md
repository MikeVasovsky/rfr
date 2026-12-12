## Запуск

```bash
cd rfr-gql-client
npm ci   # или npm i
npm run dev
```

`http://localhost:3001` (часто только `localhost` / `[::1]`). Env — `.env`. Нужен стек MySQL → auth → api. Короткие команды — корневой `README.md` («Быстрый старт»). Маршруты/хуки — `README.md` модуля.

## Версия

Одна **минорная** версия на PR: при изменении кода модуля подними `MINOR` в `package.json` (`"version": "x.y.z"`). Повторно в том же PR не бампить. Только `*.md` bump не требует. Проверка: хук `.cursor/hooks/version-bump.py` (`stop`).

## Неочевидное

- Auth только через UI/OAuth PKCE; в GraphQL уходит **access** token; `id_token` — для logout hint.
- Новые GraphQL-вызовы — в `hooks/` (`operationName` стабилен для e2e), не размазывать `useQuery`/`useMutation` по страницам без нужды.
- Сверять операции со схемой `rfr-api` (`query.graphqls`); mock feed/photo на бэке → UI «успех» ≠ персист.
- Не плодить top-level каталоги под `src/` без явной нужды; стили/тема — в существующем MUI setup.
- Тема: MUI берёт режим из `localStorage["mui-mode"]` (`defaultMode="light"`, `colorSchemeSelector: 'class'`), а не из `prefers-color-scheme`; e2e включает её `@Theme`.
- a11y, на которые опираются e2e ARIA-тесты: вкладки People — `id="simple-tab-*"` (имя `tabpanel` через `aria-labelledby`); `ImageUpload` — блок ошибки `role="alert"` + `id` из `useId()`, у кнопки `aria-describedby` пока есть ошибка; `VisitedCountries` — popper `role="dialog"` + `aria-label="Photos per country"`, у кнопки `aria-haspopup="dialog"`. Менять только атрибуты, не логику.
