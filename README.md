# AWS internship OA practice — AI-assisted code repository tasks

Three practice projects for the **AI-assisted code repository** section of the Amazon/AWS internship online assessment
(HackerRank). Each one copies the exam format: a small Spring Boot REST app that *mostly* works, a README that states the
API contract, a bug ticket, a red test suite, and an AI assistant that coaches you but won't hand over the answer.

## The projects

| Folder | Domain | What it does | Endpoints |
|--------|--------|--------------|-----------|
| [`aws-practice-1-loan-wallet`](aws-practice-1-loan-wallet/README.md) | Peer-to-peer lending | Users with wallets request loans, lenders fund them, borrowers repay | 8 |
| [`aws-practice-2-movie-watchlist`](aws-practice-2-movie-watchlist/README.md) | Movies | Watchlists, 1–5 star ratings, "Recommended for you" | 7 |
| [`aws-practice-3-issue-tracker`](aws-practice-3-issue-tracker/README.md) | Jira-like tracker | Issues with a status workflow, comments, `X-User-Id` header auth | 9 |

All three are about the same difficulty as the real exam: about **6 failing tests**, several bugs spread across
layers (controller, DTO, service, repository/JPA, exception handling), and **hidden edge-case tests** that the
instructor runs afterwards. Do them in any order. 1 → 2 → 3 is a good path.

`aws-practice-instructor/` contains the instructor's material. **Don't open it**: it would spoil the exercise.

## What to do (per project)

1. `cd` into **one** project folder and open `TASK.md`. **Start a 60-minute timer.**
2. Read the project's `README.md`. It is the **contract**: endpoints, request/response JSON, status codes, error bodies,
   business rules. When the code and the README disagree, the README is right.
3. Run the tests and note which ones fail:
   ```bash
   ./mvnw test            # macOS / Linux / Git Bash
   mvnw.cmd test          # Windows cmd / PowerShell
   ./mvnw test -Dtest=ClassName#methodName    # just one test
   ```
4. Fix **one failing test at a time**: read the test → reproduce → trace controller → service → repository →
   form a hypothesis → make the **smallest** fix → re-run **all** tests.
5. Don't edit anything under `src/test`, the `README.md` or the `TASK.md`.
6. With ~10 minutes left, re-read the README for edge cases the visible tests may not cover: boundaries, exact-equal
   values, empty results, duplicates, 404 vs 500, 401 vs 403, error body shape, and what happens to the data when a
   request fails. Hidden tests check exactly these.
7. Fill in the self-scoring table at the bottom of `TASK.md`, then ask the instructor to run the hidden tests.

## Using the AI assistant (Claude Code)

Start Claude Code **inside the project folder** you're working on (e.g. `cd aws-practice-1-loan-wallet && claude`).
That project's `CLAUDE.md` makes it behave like the exam's assistant:

- It explains code, Spring/JPA/Jackson behaviour, test output and stack traces, and points you to the right file or flow.
- It won't list the bugs or point at the faulty line before you have a hypothesis. If you're stuck, ask again: it climbs
  a **hint ladder** (flow → file/method → concept → you say the fix, it writes it).
- It writes code once **you** say where the problem is and why, and it fixes one bug per request.
- On the exam the chat is recorded and evaluators read it. Practise asking **narrow** questions, **stating a
  hypothesis**, and **verifying** every suggestion by running the tests.

## Requirements

- **Java 21+** (`java -version`). No Maven install needed: the Maven wrapper (`mvnw`, Maven 3.9.11) downloads it.
- Any IDE. IntelliJ: open a project's `pom.xml` as a project. Opening the root folder works too, but each project
  builds on its own.
- Spring Boot 3.5.16, H2 in-memory database, re-seeded on every start. Each project's README lists its seed data,
  curl examples and the H2 console URL.

## Repository layout

```
aws-practice-projects/
├── README.md                        ← this file
├── CLAUDE.md                        ← assistant rules when Claude Code is started at the root
├── aws-practice-1-loan-wallet/      ← README.md (contract) · TASK.md (ticket + rules) · CLAUDE.md · src/
├── aws-practice-2-movie-watchlist/
├── aws-practice-3-issue-tracker/
└── aws-practice-instructor/         ← instructor only: answer keys, hidden tests, scoring script
```

This is a single git repository. `git diff -- aws-practice-1-loan-wallet` shows your changes to one project, and
`git checkout -- aws-practice-1-loan-wallet` throws them away so you can retry it from scratch.
