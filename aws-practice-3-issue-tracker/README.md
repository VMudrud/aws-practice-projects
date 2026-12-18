# Issue Tracker — issues, comments and header authentication

A small Jira-like REST service. Team members create **issues**, move them through a simple workflow
and discuss them in **comments**.

**This README is the API contract.** If the code and this document disagree, this document is right.

---

## Running

```bash
./mvnw spring-boot:run        # starts on http://localhost:8080 (Windows: mvnw.cmd spring-boot:run)
./mvnw test                   # runs the test suite
./mvnw test -Dtest=IssueApiTest#getIssue_unknownId_returns404   # a single test
```

Java 21+ is required. The app uses an in-memory H2 database that is re-created and re-seeded on every start.
H2 console: <http://localhost:8080/h2-console> — JDBC URL `jdbc:h2:mem:issuetracker`, user `sa`, empty password.

Project layout: `controller` → `service` → `repository`, with JPA entities in `model`, request/response
records in `dto`, error handling in `exception`, and web configuration (authentication) in `config`.

---

## Authentication

The API gateway in front of this service authenticates users and passes the user's id in the
**`X-User-Id`** header. Every `/api/**` request must carry it.

| Situation                                          | Response |
|----------------------------------------------------|----------|
| Header missing or blank                            | `401 UNAUTHENTICATED` |
| Header is not a number                             | `401 UNAUTHENTICATED` |
| Header is a number but no such user exists         | `401 UNAUTHENTICATED` |
| User is known but not allowed to do the action     | `403 FORBIDDEN` |

`401` means "we don't know who you are"; `403` means "we know who you are, and you may not do this".

Users have the role `MEMBER` or `ADMIN`. User ids come from the company directory and can be any positive
number (e.g. `1042`).

---

## Seed data

Loaded at start-up (`config/DataSeeder`).

| User id | Name  | Role   |
|---------|-------|--------|
| 1       | Alice | ADMIN  |
| 2       | Bob   | MEMBER |
| 3       | Carol | MEMBER |
| 1042    | Dave  | MEMBER |

| Issue id | Title                | Status      | Reporter |
|----------|----------------------|-------------|----------|
| 1        | Login page times out | OPEN        | Bob      |
| 2        | Add dark mode        | IN_PROGRESS | Carol    |
| 3        | Fix typo in footer   | DONE        | Dave     |

Issue 1 has three comments, oldest first: Bob *"I can reproduce this on Chrome."*, Carol *"Happens on Firefox too."*,
Alice *"Assigning to the platform team."*

---

## Business rules

### Issue workflow
- Statuses in order: `OPEN → IN_PROGRESS → DONE`. New issues start `OPEN`.
- A **MEMBER** may only move an issue to the **immediate next** status (`OPEN → IN_PROGRESS`, `IN_PROGRESS → DONE`).
  Skipping a status (`OPEN → DONE`) or going back is rejected.
- An **ADMIN** may move an issue to **any other** status, including back (e.g. `DONE → OPEN`).
- "Changing" to the status the issue already has is never a valid transition — for anyone.
- Invalid transitions: `409 INVALID_TRANSITION`, message `Cannot move issue from <FROM> to <TO>`; the issue is unchanged.

### Comments
- Any authenticated user can comment on any issue. A new comment shows up immediately in the issue's comment list
  and in its `commentCount`.
- A comment can be **edited** or **deleted** only by its **author** or by an **ADMIN**. Anybody else: `403 FORBIDDEN`.
- Editing changes **only** `body` and sets `editedAt` to the time of the edit. `id`, `authorId` and `createdAt`
  never change. `editedAt` is `null` until the first edit.
- Comment lists are **paginated**: `page` is **1-based** (default `1`), `size` defaults to `10`, max `50`.
  Comments are sorted **oldest first** (by `createdAt`).

---

## Error format

```json
{ "error": "ERROR_CODE", "message": "Human readable message" }
```

| Status | `error`              | When |
|--------|----------------------|------|
| 400    | `VALIDATION_ERROR`   | Invalid body or query parameter; message `<field>: <reason>` |
| 400    | `MALFORMED_REQUEST`  | Body is not valid JSON, unknown status value, non-numeric path id; message `Request is missing or malformed` |
| 401    | `UNAUTHENTICATED`    | See *Authentication* |
| 403    | `FORBIDDEN`          | See *Comments* |
| 404    | `ISSUE_NOT_FOUND`    | message `Issue <id> not found` |
| 404    | `COMMENT_NOT_FOUND`  | message `Comment <id> not found` |
| 409    | `INVALID_TRANSITION` | See *Issue workflow* |

Authentication is checked **before** anything else (a request without a valid user is a 401 even if the issue
doesn't exist).

---

## Endpoints

All endpoints require `X-User-Id`.

### Issue object

```json
{
  "id": 1,
  "title": "Login page times out",
  "description": "After 30 seconds the login page shows a gateway timeout.",
  "status": "OPEN",
  "nextStatus": "IN_PROGRESS",
  "reporterId": 2,
  "commentCount": 3,
  "createdAt": "2026-01-01T10:00:00Z"
}
```
`nextStatus` is the status a MEMBER may move the issue to, or `null` when the issue is `DONE`.

### Comment object

```json
{ "id": 7, "authorId": 2, "body": "I can reproduce this on Chrome.", "createdAt": "2026-01-01T10:00:00Z", "editedAt": null }
```

### 1. `GET /api/me` — the calling user

`200 OK` `{ "id": 3, "name": "Carol", "role": "MEMBER" }`

### 2. `GET /api/issues` — list issues

`200 OK` — array of issue objects ordered by id.

### 3. `POST /api/issues` — create an issue

Request: `{ "title": "Search is slow", "description": "Takes 10 s" }` — `title` required, not blank, max 200;
`description` optional, max 4000.
`201 Created` — the issue (`status = OPEN`, `reporterId` = caller). Errors: `400 VALIDATION_ERROR`.

### 4. `GET /api/issues/{id}` — get an issue

`200 OK` — issue object. Errors: `404 ISSUE_NOT_FOUND`.

### 5. `PATCH /api/issues/{id}/status` — change the status

Request: `{ "status": "IN_PROGRESS" }`
`200 OK` — the updated issue. Errors: `400 VALIDATION_ERROR` (missing status), `400 MALFORMED_REQUEST`
(unknown status), `404 ISSUE_NOT_FOUND`, `409 INVALID_TRANSITION`.

### 6. `GET /api/issues/{id}/comments?page=1&size=10` — list an issue's comments

`200 OK`
```json
{
  "items": [ { "id": 1, "authorId": 2, "body": "I can reproduce this on Chrome.", "createdAt": "…", "editedAt": null } ],
  "page": 1,
  "size": 10,
  "totalItems": 3,
  "totalPages": 1
}
```
`page` in the response echoes the requested (1-based) page. A page beyond the last returns an empty `items` list.
Errors: `400 VALIDATION_ERROR` (`page < 1`, `size < 1` or `size > 50`), `404 ISSUE_NOT_FOUND`.

### 7. `POST /api/issues/{id}/comments` — add a comment

Request: `{ "body": "Looks fixed on staging." }` — `body` required, not blank, max 2000.
`201 Created` — the comment (`authorId` = caller, `editedAt = null`).
Errors: `400 VALIDATION_ERROR`, `404 ISSUE_NOT_FOUND`.

### 8. `PUT /api/comments/{id}` — edit a comment

Request: `{ "body": "Looks fixed on staging and prod." }`
`200 OK` — the updated comment. Errors: `400 VALIDATION_ERROR`, `403 FORBIDDEN`, `404 COMMENT_NOT_FOUND`.

### 9. `DELETE /api/comments/{id}` — delete a comment

`204 No Content`. Errors: `403 FORBIDDEN`, `404 COMMENT_NOT_FOUND`.

---

## curl examples

```bash
curl -H 'X-User-Id: 2' localhost:8080/api/issues
curl -H 'X-User-Id: 2' 'localhost:8080/api/issues/1/comments?page=1&size=2'
curl -X POST -H 'X-User-Id: 3' -H 'Content-Type: application/json' \
     -d '{"body":"Me too"}' localhost:8080/api/issues/1/comments
curl -X PATCH -H 'X-User-Id: 2' -H 'Content-Type: application/json' \
     -d '{"status":"IN_PROGRESS"}' localhost:8080/api/issues/1/status
curl -i localhost:8080/api/issues        # no header
```
