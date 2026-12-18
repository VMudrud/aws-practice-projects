# Task — Issue Tracker bug-fix ticket

**Timebox: 60 minutes.** Start a timer before you read on.

## Ticket IT-512 — Bug report from support/QA

> Priority: High · Component: issues & comments API · Reported by: Internal users + mobile team

1. **"The app says 'Forbidden' when my session is missing."** The mobile team says that when the gateway
   forgets to send the user header, the API answers *Forbidden*, so the app shows "You don't have permission"
   instead of sending the user to the login screen.
2. **"I can't delete my own comment."** Dave says he gets "Forbidden" when deleting a comment he wrote himself.
   Bob and Carol say it works fine for them.
3. **"My comment disappeared."** After posting a comment it looks fine, but when I reload the issue my comment
   isn't in the list.
4. **"Editing a comment removes who wrote it."** After editing, the comment no longer shows an author
   or a creation date.

QA also says: *"Several automated tests are red. Please make them green without changing them."*

> Note: the ticket describes what users saw, not the cause. It is not necessarily a complete list —
> some failing tests point at problems nobody has reported yet.

## Rules

- **Do not edit** anything under `src/test`, or `README.md` / `TASK.md`.
- **`README.md` is the contract.** When code and README disagree, change the code to match the README.
- Keep fixes **minimal**: fix the bug, don't rewrite the module.
- Your score = number of passing tests: the visible tests in this repo **plus hidden edge-case tests**
  that the instructor runs afterwards. Hidden tests only check behaviour described in the README.

## Suggested workflow

1. **Read `README.md`** (5 min) — authentication, workflow rules, error codes.
2. **Run the tests:** `./mvnw test` (Windows: `mvnw.cmd test`). Note which tests fail.
3. **Pick one failing test.** Read it: what request does it send, what does it expect?
4. **Reproduce** — run just that test (`./mvnw test -Dtest=ClassName#methodName`) or curl the endpoint.
5. **Trace** the request: interceptor → controller → service → repository / entity / DTO / exception handler.
6. **Form a hypothesis**, make the **smallest fix** that makes the code match the README.
7. **Re-run all tests** — did it go green, and did anything else go red?
8. Repeat. Use `git diff` to review your changes.
9. **Last 10 minutes:** re-read the README for edge cases the visible tests may not cover —
   401 vs 403, other users and other ids, boundaries, empty pages, "no-op" requests, and whether
   every place that enforces a rule was fixed — not just the one the test hit.

## Using the AI assistant well

The assistant (Claude Code, configured by `CLAUDE.md`) behaves like the exam's assistant: it helps you
think, it won't hand you the answer. Your conversation with it may be reviewed.

- Ask **narrow questions**: "What's the difference between a `HandlerInterceptor` and a servlet `Filter`?"
  beats "fix my code".
- **State a hypothesis** and ask it to challenge it: "I think the problem is in the service, not the controller — does the
  stack trace agree?"
- **Verify everything** it suggests by running the tests. AI suggestions can be plausible and wrong.
- Once you know *where* and *why*, ask it to implement **your** fix — one bug at a time.

## Self-scoring

| Item                              | Result     |
|-----------------------------------|------------|
| Visible tests passing             | ___ / 14   |
| Failing tests at start            | ___        |
| Time used                         | ___ min    |
| Number of AI prompts              | ___        |
| Hidden tests (filled by instructor) | ___ / 10 |
| Notes (what took longest?)        |            |
