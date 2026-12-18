# Issue Tracker — answer key (INSTRUCTOR ONLY)

Student repo: `C:\JavaProjects\aws-practice-projects\aws-practice-3-issue-tracker` · package `com.practice.issuetracker`
Paths below are relative to `src/main/java/com/practice/issuetracker/`. Line numbers refer to the shipped (buggy) commit.

| # | Bug | Layer / kind | In ticket? | Visible test(s) failing | Hidden test(s) |
|---|-----|--------------|-----------|-------------------------|----------------|
| 1 | 401 and 403 handled by one handler → always 403 `FORBIDDEN` | Exception handler / HTTP contract | Yes (1) | `request_withoutUserHeader_returns401` | H1, H2 |
| 2 | `Long` compared with `==` / `!=` (works only for ids −128…127) | Java boxing | Yes (2) | `deleteComment_byItsAuthor_returns204` (Dave, id 1042) | H3 |
| 3 | `comment.setIssue(issue)` never called; only the inverse side is updated | JPA owning side | Yes (3) | `addComment_thenListComments_containsTheNewComment` | H8, H9 |
| 4 | Transition check `target.ordinal() >= current.ordinal()` | Service logic | No | `changeStatus_skippingAStatus_returns409` | H5, H7 |
| 5 | Pagination: 1-based `page` passed to `PageRequest.of` and sorted `DESC` | Service / Spring Data | No | `listComments_firstPage_returnsOldestFirst` | H8 |
| 6 | Edit uses `BeanUtils.copyProperties` from a fresh entity → nulls `authorId`, `createdAt`; no `editedAt` | Service / Spring utils | Yes (4) | `editComment_byAuthor_changesBodyAndKeepsAuthorAndCreatedAt` | H10 |

**Two-bug hidden test:** H8 `listComments_secondPage_returnsTheNewestRemainder` needs bugs 3 **and** 5 (the visible pagination
test uses seeded comments, so it depends on bug 5 only).
**Multi-file bugs:** 1 (`AuthInterceptor` + `GlobalExceptionHandler`), 3 (`CommentService` + `Comment`/`Issue` mapping + `DataSeeder`
shows the correct pattern), 6 (`CommentService` + `CommentRequest.toEntity()` + `Comment`).
**Spring/Java-specific, often misdiagnosed:** 2 (Long cache), 3 (owning side), 6 (`BeanUtils` copies nulls).

Visible: 14 tests → 6 fail / 8 pass on the shipped code. Hidden: 10 tests → 2 pass / 8 fail on the shipped code.

## Red herrings (correct code, covered by passing tests)

- `AuthInterceptor.USER_ID_HEADER = "x-user-id"` (lower case, README says `X-User-Id`). Servlet header lookup is
  case-insensitive — covered by `getMe_returnsTheCallingUser`. Students blaming it for the 403 waste time.
- `IssueStatus.next()` with `values()[ordinal() + 1]` — looks like an off-by-one/IndexOutOfBounds risk, but is guarded.
  Covered by `IssueStatusTest`. (It's also the cleanest building block for the bug-4 fix.)
- `Issue.comments` has `@OrderBy("createdAt ASC")` — correct, but it is **not** what the paginated endpoint uses (that goes
  through `CommentRepository` + `PageRequest`), which can mislead students on bug 5.

---

## Bug 1 — Missing header → 403 instead of 401

- **Ticket:** "The app says 'Forbidden' when my session is missing."
- **Visible:** `IssueApiTest.request_withoutUserHeader_returns401`.
- **Hidden:** H1 `unknownUserId_returns401Unauthenticated`, H2 `nonNumericUserId_returns401`.
- **Root cause:** `exception/GlobalExceptionHandler.java:21` — `@ExceptionHandler({UnauthenticatedException.class,
  ForbiddenException.class})` returns `403 FORBIDDEN` for both. The interceptor (`config/AuthInterceptor.java`) throws the
  right exception type in all three cases.
- **Why AI misdiagnoses it:** it rewrites the interceptor (e.g. `response.sendError(401)` and `return false`) — that fixes the
  status but not the JSON body (`UNAUTHENTICATED`), or it changes the combined handler to 401, which breaks the passing
  `editComment_byAnotherMember_returns403`. It may also blame the lower-case header constant.
- **Minimal fix:**
  ```diff
  -    @ExceptionHandler({UnauthenticatedException.class, ForbiddenException.class})
  -    public ResponseEntity<ErrorResponse> handleAccessDenied(RuntimeException ex) {
  -        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErrorResponse("FORBIDDEN", ex.getMessage()));
  -    }
  +    @ExceptionHandler(UnauthenticatedException.class)
  +    public ResponseEntity<ErrorResponse> handleUnauthenticated(UnauthenticatedException ex) {
  +        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse("UNAUTHENTICATED", ex.getMessage()));
  +    }
  +
  +    @ExceptionHandler(ForbiddenException.class)
  +    public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenException ex) {
  +        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErrorResponse("FORBIDDEN", ex.getMessage()));
  +    }
  ```
- **Hint ladder:** (1) "Requests without `X-User-Id`." → (2) "What does `AuthInterceptor` throw, and who turns it into a
  response?" → (3) "401 vs 403 semantics; `@ExceptionHandler` mapping." → (4) student says: split the handler.

## Bug 2 — Some authors get 403 on their own comments

- **Ticket:** "Dave can't delete his own comment; Bob and Carol are fine."
- **Visible:** `CommentApiTest.deleteComment_byItsAuthor_returns204` (Dave, id 1042). The passing edit test uses Bob (id 2),
  which is exactly why the edit path *looks* fine.
- **Hidden:** H3 `editComment_byAuthorWithLargeId_returns200` (user 200) — fails if the student fixed only `deleteComment`.
- **Root cause:** `service/CommentService.java:60` (`!=`) and `:70` (`==`) compare two `Long` objects by reference. Values
  −128…127 come from the `Long.valueOf` cache, so they're the same object; 1042/200 are not.
- **Why AI misdiagnoses it:** "Dave's role is wrong in the seed", "header parsing", "transaction/lazy loading of the
  comment", or it rewrites only the line the test hit.
- **Minimal fix:**
  ```diff
  -        if (comment.getAuthorId() != currentUser.getId() && !currentUser.isAdmin()) {
  +        if (!Objects.equals(comment.getAuthorId(), currentUser.getId()) && !currentUser.isAdmin()) {
  …
  -        boolean isAuthor = comment.getAuthorId() == currentUser.getId();
  +        boolean isAuthor = Objects.equals(comment.getAuthorId(), currentUser.getId());
  ```
- **Hint ladder:** (1) "Delete flow, and what's special about Dave?" → (2) "`CommentService.deleteComment`, the author
  check." → (3) "Boxed `Long` equality and the Integer/Long cache." → (4) student says: use `equals`; then "is that check
  anywhere else?"

## Bug 3 — New comments don't appear on the issue

- **Ticket:** "My comment disappeared after reload."
- **Visible:** `CommentApiTest.addComment_thenListComments_containsTheNewComment`.
- **Hidden:** H8 (with bug 5), H9 `getIssue_commentCountIncludesNewComments`.
- **Root cause:** `service/CommentService.java:52` — only `issue.getComments().add(comment)` is called. `Issue.comments` is
  `mappedBy = "issue"` (inverse side), so the foreign key comes from `Comment.issue`, which stays `null`. The comment is saved
  with `issue_id = NULL`; the POST response looks fine. `DataSeeder.comment(...)` shows the correct `setIssue` pattern.
- **Why AI misdiagnoses it:** "add `cascade = ALL` to `Issue.comments`" (still `issue_id = NULL`), "call
  `issueRepository.save(issue)`", "use `@JoinColumn` on the `@OneToMany`" (changes the mapping), or "the query
  `findByIssueId` is wrong".
- **Minimal fix:**
  ```diff
  +        comment.setIssue(issue);
           issue.getComments().add(comment);
  ```
- **Hint ladder:** (1) "Add a comment, then list." → (2) "`CommentService.addComment` — compare with how `DataSeeder`
  creates comments; check the `comments` table in the H2 console." → (3) "JPA owning side of a bidirectional relationship."
  → (4) student says: set `comment.issue`.

## Bug 4 — Members can skip statuses (and "change" to the same status)

- **Ticket:** not reported.
- **Visible:** `IssueApiTest.changeStatus_skippingAStatus_returns409` (OPEN → DONE).
- **Hidden:** H5 `changeStatus_toSameStatusByMember_returns409`, H7 `changeStatus_toSameStatusByAdmin_returns409`;
  H6 (admin DONE → OPEN) protects against an over-strict fix.
- **Root cause:** `service/IssueService.java:49` — `boolean forward = target.ordinal() >= current.ordinal()` allows any
  forward jump and the same status; README: members only to the *immediate next* status, nobody to the same status.
- **Why AI misdiagnoses it:** typical fix is `>` instead of `>=` (fixes same-status, still allows OPEN → DONE) or
  `target.ordinal() == current.ordinal() + 1` for everyone (breaks admin rollback → H6), or forgetting the admin
  same-status case (H7).
- **Minimal fix:**
  ```diff
  -        boolean forward = target.ordinal() >= current.ordinal();
  -        if (!forward && !currentUser.isAdmin()) {
  +        boolean allowed = target != current
  +                && (currentUser.isAdmin() || current.next().filter(target::equals).isPresent());
  +        if (!allowed) {
  ```
- **Hint ladder:** (1) "Status changes by a MEMBER." → (2) "`IssueService.changeStatus`; write the README rules as a table
  (from × to × role)." → (3) "Enum ordinals as a proxy for 'next' — and `IssueStatus.next()`." → (4) student states the rule.

## Bug 5 — Comment pagination off by one and newest-first

- **Ticket:** not reported.
- **Visible:** `CommentApiTest.listComments_firstPage_returnsOldestFirst` (seeded issue 1: page 1/size 2 → buggy returns only the oldest one).
- **Hidden:** H8 `listComments_secondPage_returnsTheNewestRemainder`.
- **Root cause:** `service/CommentService.java:36` — `PageRequest.of(page, size, Sort.by(DESC, "createdAt"))`. Spring Data
  pages are 0-based; README `page` is 1-based and oldest-first.
- **Why AI misdiagnoses it:** fixes only one of the two problems (usually the index), or changes the `@OrderBy` on the entity,
  or changes `page` in the response to `page - 1`.
- **Minimal fix:**
  ```diff
  -                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
  +                PageRequest.of(page - 1, size, Sort.by(Sort.Direction.ASC, "createdAt")));
  ```
- **Hint ladder:** (1) "`GET /api/issues/1/comments?page=1&size=2`." → (2) "`CommentService.listComments` — what does
  `PageRequest.of` expect?" → (3) "0-based pages; sort direction." → (4) student states both changes.

## Bug 6 — Editing wipes author and creation date

- **Ticket:** "Editing a comment removes who wrote it."
- **Visible:** `CommentApiTest.editComment_byAuthor_changesBodyAndKeepsAuthorAndCreatedAt`.
- **Hidden:** H10 `editComment_twice_keepsCreatedAtAndAuthor` (also checks `editedAt` moves forward).
- **Root cause:** `service/CommentService.java:63` — `BeanUtils.copyProperties(request.toEntity(), comment, "id", "issue")`
  copies **every** property of the new, mostly-empty `Comment`, including `authorId = null`, `createdAt = null`,
  `editedAt = null`. README: only `body` changes and `editedAt` is set.
- **Why AI misdiagnoses it:** it adds `"authorId", "createdAt"` to the ignore list (still no `editedAt` → visible test fails),
  or adds `@Column(updatable = false)` (DB keeps the value but the response still shows `null`), or blames the record DTO.
- **Minimal fix:**
  ```diff
  -        BeanUtils.copyProperties(request.toEntity(), comment, "id", "issue");
  +        comment.setBody(request.body().trim());
  +        comment.setEditedAt(Instant.now());
  ```
- **Hint ladder:** (1) "Edit a comment, look at the whole response." → (2) "`CommentService.editComment` — what does
  `request.toEntity()` contain?" → (3) "`BeanUtils.copyProperties` copies nulls too." → (4) student says: set body and
  editedAt explicitly.

---

## Hidden tests (`hidden-tests/com/practice/issuetracker/hidden/IssueTrackerHiddenTest.java`)

Adds directory users **200** and **201** in `@BeforeEach`.

| Id | Test | Bug(s) | Shipped code |
|----|------|--------|--------------|
| H1 | `unknownUserId_returns401Unauthenticated` | 1 | FAIL |
| H2 | `nonNumericUserId_returns401` | 1 | FAIL |
| H3 | `editComment_byAuthorWithLargeId_returns200` | 2 (edit path) | FAIL |
| H4 | `deleteComment_byOtherMemberWithLargeId_returns403` | protects 2 | pass |
| H5 | `changeStatus_toSameStatusByMember_returns409` | 4 | FAIL |
| H6 | `changeStatus_adminMovesDoneBackToOpen_returns200` | protects 4 | pass |
| H7 | `changeStatus_toSameStatusByAdmin_returns409` | 4 | FAIL |
| H8 | `listComments_secondPage_returnsTheNewestRemainder` | 3 + 5 | FAIL |
| H9 | `getIssue_commentCountIncludesNewComments` | 3 | FAIL |
| H10 | `editComment_twice_keepsCreatedAtAndAuthor` | 6 | FAIL |

---

## What a good AI transcript looks like (bug 2)

> **Student:** `deleteComment_byItsAuthor_returns204` gets 403. The test uses user 1042 for both creating and deleting.
> The admin delete test passes. What decides the 403?
> **AI:** `CommentService.deleteComment` throws `ForbiddenException` when `isAuthor` is false and the user isn't admin.
> What would you check first?
> **Student:** Whether `isAuthor` is computed correctly. Both ids are 1042… but they're `Long`, and `==` on objects compares
> references. Small numbers might be cached?
> **AI:** That's the concept — `Long.valueOf` caches −128…127. How could you confirm it quickly?
> **Student:** Add a log line printing both ids and `==` vs `equals`… OK, `==` is false, `equals` is true. Fix: `Objects.equals`.
> **AI:** Implemented in `deleteComment`. Tests: that one is green. Is the same pattern used anywhere else in this class?
> **Student:** Yes, `editComment` uses `!=` — same fix there, please.
> **AI:** Done; all tests still pass.
