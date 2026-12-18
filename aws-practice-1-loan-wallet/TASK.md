# Task — Loan Wallet bug-fix ticket

**Timebox: 60 minutes.** Start a timer before you read on.

## Ticket LW-214 — Bug report from support/QA

> Priority: High · Component: lending API · Reported by: Customer Support

Customers and the QA team reported the following problems after the last release:

1. **"I can't request a loan."** Borrowers say the loan request form always comes back with a validation
   error, even when every field is filled in correctly.
2. **"My loans page is empty."** Users say they can't see the loans they created on their "My loans" page.
3. **"A lender funded a loan with money they didn't have."** A lender with only a few euros in their wallet
   managed to fund a large loan, and their balance went negative.
4. **"I'm charged a cent too much."** Some borrowers say their total due is one cent higher than the
   pricing page promises — e.g. a 102.50 loan at 5 % should cost 107.62 in total, the app says 107.63.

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
   boundaries (min/max, exactly equal), empty results, duplicates, wrong status codes, missing resources,
   error body shape, and what happens to the data when a request fails.

## Using the AI assistant well

The assistant (Claude Code, configured by `CLAUDE.md`) behaves like the exam's assistant: it helps you
think, it won't hand you the answer. Your conversation with it may be reviewed.

- Ask **narrow questions**: "What does `@Valid` do on a controller parameter?" beats "fix my code".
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
