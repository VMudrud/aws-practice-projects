# Instructor folder — do NOT share with students

| Folder | Student repo | Bugs | Visible tests (fail/pass at start) | Hidden tests |
|--------|--------------|------|------------------------------------|--------------|
| `loan-wallet/`     | `..\aws-practice-1-loan-wallet`     | 6 | 6 / 8 (14) | 10 |
| `movie-watchlist/` | `..\aws-practice-2-movie-watchlist` | 6 (5a+5b) | 6 / 8 (14) | 10 |
| `issue-tracker/`   | `..\aws-practice-3-issue-tracker`   | 6 | 6 / 8 (14) | 10 |

Each folder has:
- `SOLUTION.md` — per bug: ticket symptom, failing visible/hidden tests, root cause with `file:line`, why an AI assistant
  tends to misdiagnose it, a minimal diff, a 4-step hint ladder, and an example of a good AI transcript.
- `solution.patch` — `git diff` of all fixes against the student repo's single commit (`git apply solution.patch`).
- `hidden-tests/` — tests in package `com.practice.<domain>.hidden`.

## Scoring a student

```powershell
# copies the student's folder to %TEMP%, adds hidden tests, runs mvnw test, prints a table, deletes the copy
.\run-hidden-tests.ps1 C:\path\to\student\aws-practice-1-loan-wallet

# keep the copy (to read the log or debug)
.\run-hidden-tests.ps1 C:\path\to\student\aws-practice-1-loan-wallet -KeepCopy

# sanity check of the answer key: apply solution.patch first (expect 14/14 visible and 10/10 hidden)
.\run-hidden-tests.ps1 C:\JavaProjects\aws-practice-projects\aws-practice-1-loan-wallet -ApplySolution
```

If PowerShell blocks the script: `powershell -ExecutionPolicy Bypass -File .\run-hidden-tests.ps1 <folder>`.
The student's folder is never modified. Hidden tests are self-contained (they only use the project's entities and
repositories), so they compile against any student solution that keeps the public model/repository API.

## Resetting a project

All projects live in one monorepo (`aws-practice-projects`). From the repo root, this restores one project to its
committed (buggy) state:

```bash
git checkout -- aws-practice-1-loan-wallet && git clean -fd aws-practice-1-loan-wallet
```

`solution.patch` paths are relative to the project folder. To apply one in place, run this from the repo root:
`git apply --directory=aws-practice-1-loan-wallet aws-practice-instructor/loan-wallet/solution.patch`.
To check the answer key without touching the project, use `run-hidden-tests.ps1 -ApplySolution`, which works on a
temporary copy.
