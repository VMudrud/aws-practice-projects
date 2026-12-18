# Task — Movie Watchlist bug-fix ticket

**Timebox: 60 minutes.** Start a timer before you read on.

## Ticket MW-087 — Bug report from support/QA

> Priority: High · Component: watchlist & recommendations API · Reported by: App Store reviews + QA

Users and QA reported the following problems after the last release:

1. **"I can add the same movie to my watchlist again and again."** Tapping "Add to watchlist" twice
   gives two copies of the movie.
2. **"Removing a movie removes a different one."** When I delete a movie from my watchlist, another movie
   disappears instead — and sometimes the app just shows an error.
3. **"My ratings vanish."** Right after I rate a movie the app shows my score, but when I open the movie
   again my rating is gone.
4. **"'Recommended for you' is always empty."** Even users who have rated lots of movies get no recommendations.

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

1. **Read `README.md`** (5 min) — endpoints, error codes, business rules.
2. **Run the tests:** `./mvnw test` (Windows: `mvnw.cmd test`). Note which tests fail.
3. **Pick one failing test.** Read it: what request does it send, what does it expect?
4. **Reproduce** — run just that test (`./mvnw test -Dtest=ClassName#methodName`) or curl the endpoint.
5. **Trace** the request: controller → service → repository / entity / DTO / exception handler.
6. **Form a hypothesis**, make the **smallest fix** that makes the code match the README.
7. **Re-run all tests** — did it go green, and did anything else go red?
8. Repeat. Use `git diff` to review your changes.
9. **Last 10 minutes:** re-read the README for edge cases the visible tests may not cover —
   boundaries (min/max), empty results, duplicates, wrong status codes, missing resources (404 vs 500),
   error body shape, and whether data is really saved.

## Using the AI assistant well

The assistant (Claude Code, configured by `CLAUDE.md`) behaves like the exam's assistant: it helps you
think, it won't hand you the answer. Your conversation with it may be reviewed.

- Ask **narrow questions**: "What does `@Transactional(readOnly = true)` change?" beats "fix my code".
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
