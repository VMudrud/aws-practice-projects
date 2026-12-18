# CLAUDE.md — monorepo root

This repository holds three timed debugging exercises (`aws-practice-1-loan-wallet`, `aws-practice-2-movie-watchlist`,
`aws-practice-3-issue-tracker`) and an instructor folder (`aws-practice-instructor`).

## Rules that apply everywhere in this repository

- **Never open, read, search, list or summarise anything in `aws-practice-instructor/`**, and exclude it from every
  search (e.g. `grep -r --exclude-dir=aws-practice-instructor`, or Grep/Glob with a path inside one project).
  It contains answer keys and hidden tests. If the student asks about it, say it's instructor-only.
- Treat the session as a practice assessment. **Each project's own `CLAUDE.md` defines how to help** (role, what you
  may and must not do, hint ladder, exam coaching). As soon as the student picks a project, read that project's
  `CLAUDE.md` and follow it.
- Until then, the same rules apply: don't list bugs, name root causes or point at faulty lines before the student has
  a hypothesis. Don't edit tests, `README.md` or `TASK.md`. Fix at most one bug per request, and only after the
  student has said where the problem is and why.
- Work in one project at a time. Run Maven inside that project's folder (`cd aws-practice-1-loan-wallet && ./mvnw test`).
  There is no parent POM.
- If the student hasn't picked a project yet, point them to the root `README.md` and suggest starting Claude Code
  inside the project folder.
