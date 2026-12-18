# Failures (3)

Generated: 2026-12-18T08:20:07.185Z

Results dir: `build/allure-results`

## data (1)

### PreparedStatementCallback; bad SQL grammar [INSERT INTO friendship (id, requester_id_TYPO, addressee_id, status, created_at,responded_at) (1)

- `io.student.rangiffler.test.people.FriendsTabTest.shouldShowOnlyFriendWithRemove` — **broken** — [c7ec39e2-d375-4ecd-96f0-7155209c7da5-result.json](c7ec39e2-d375-4ecd-96f0-7155209c7da5-result.json)
  - PreparedStatementCallback; bad SQL grammar [INSERT INTO friendship (id, requester_id_TYPO, addressee_id, status, created_at,responded_at)

## Product errors (1)

### - Assert "hasCount" getByTestId("people-row") with timeout 5000ms (1)

- `io.student.rangiffler.test.people.FriendsTabTest.shouldShowEmptyFriends` — **failed** — [2f587145-7221-455a-abc9-e7b34f497b32-result.json](2f587145-7221-455a-abc9-e7b34f497b32-result.json)
  - - Assert "hasCount" getByTestId("people-row") with timeout 5000ms

## stand (1)

### message='net::ERR_CONNECTION_REFUSED at http://localhost:3999/ (1)

- `io.student.rangiffler.test.auth.LoginTest.shouldAuthorizeExistingUser` — **broken** — [352ef1e2-1c7c-4f50-9d59-2ef66d2694fb-result.json](352ef1e2-1c7c-4f50-9d59-2ef66d2694fb-result.json)
  - message='net::ERR_CONNECTION_REFUSED at http://localhost:3999/
