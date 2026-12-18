# Loan Wallet — answer key (INSTRUCTOR ONLY)

Student repo: `C:\JavaProjects\aws-practice-projects\aws-practice-1-loan-wallet` · package `com.practice.loanwallet`
Paths below are relative to `src/main/java/com/practice/loanwallet/`. Line numbers refer to the shipped (buggy) commit.

| # | Bug | Layer / kind | In ticket? | Visible test(s) failing | Hidden test(s) |
|---|-----|--------------|-----------|-------------------------|----------------|
| 1 | Request record component `principal` ≠ JSON `amount` | DTO / Jackson contract | Yes (1) | `createLoan_withValidRequest_returns201WithTotalDue` | H1, H7 |
| 2 | "My loans" calls `findByLenderId…` | Service → repository | Yes (2) | `getUserLoans_returnsLoansWhereUserIsBorrower` | H3 |
| 3 | Balance check reads the **borrower's** wallet | Service logic | Yes (3) | `fundLoan_withInsufficientBalance_returns409` | H4, H5 |
| 4 | `@Transactional` on a self-invoked method → no atomicity | Spring proxy behaviour | No | `fundLoan_whenBorrowerWalletWouldExceedLimit_returns422AndMovesNoMoney` | H5 |
| 5 | Already-funded loan → entity `IllegalStateException` → handler maps to **400** | Service + entity + exception handler / HTTP contract | No | `fundLoan_alreadyFunded_returns409` | H6 |
| 6 | Interest rounded `HALF_UP` instead of `HALF_EVEN` | Java `BigDecimal` | Yes (4) | `totalDue_roundsHalfCentToEven`, and the two-bug test `createLoan_withValidRequest_…` | H7, H9 |

**Two-bug test:** `createLoan_withValidRequest_returns201WithTotalDue` needs bug 1 **and** bug 6 (it asserts `totalDue = 107.62`).
**Multi-file bugs:** 1 (DTO ↔ README ↔ `LoanResponse`), 4 (`LoanService` + `WalletService` + Spring proxies), 5 (`Loan` + `LoanService` + `GlobalExceptionHandler`).
**Spring-specific, often misdiagnosed:** 4 (self-invocation), 1 (Jackson silently ignores unknown properties in Boot).

Visible: 14 tests → 6 fail / 8 pass on the shipped code. Hidden: 10 tests → 3 pass / 7 fail on the shipped code.

## Red herrings (correct code, covered by passing tests)

- `InterestCalculator.totalDue(...)` ends with `.setScale(2, HALF_EVEN)` — looks like it already does banker's rounding,
  but the interest was rounded earlier with `HALF_UP`. The `setScale` itself is harmless.
  (Covered by `totalDue_addsFlatInterest`.)
- `Loan.applyRepayment` uses `remaining.signum() == 0` instead of `equals(BigDecimal.ZERO)` — odd-looking but correct
  (and `equals` would actually be wrong because of scale). Covered by `repay_fullRemaining_marksLoanRepaid`.
- `LoanService.investmentsOfUser` also calls `findByLenderIdOrderByIdAsc` — that one is **correct**
  (covered by `getUserInvestments_returnsLoansFundedByUser`). Students who "fix" both break a passing test.

---

## Bug 1 — Create loan always 400

- **Ticket:** "I can't request a loan… always a validation error."
- **Visible:** `LoanApiTest.createLoan_withValidRequest_returns201WithTotalDue` (also needs bug 6).
- **Hidden:** H1 `createLoan_amountAtMinimum_returns201`, H7 `repay_exactTotalDueFromCreation_marksLoanRepaid`.
- **Root cause:** `dto/CreateLoanRequest.java:18` — record component is `principal`, the README contract (and the
  response `LoanResponse.amount`) uses `amount`. Spring Boot's ObjectMapper has `FAIL_ON_UNKNOWN_PROPERTIES=false`,
  so `"amount"` is silently ignored, `principal` stays `null` and `@NotNull` rejects it: `VALIDATION_ERROR "principal: must not be null"`.
- **Why AI misdiagnoses it:** the error says "must not be null", so assistants suggest removing `@NotNull`, adding
  `@JsonProperty`, or changing the test JSON / README to `principal`. `@JsonProperty("amount")` works but the minimal,
  contract-aligned fix is renaming the component. Changing the test/README is forbidden.
- **Minimal fix:**
  ```diff
  --- dto/CreateLoanRequest.java
  -        BigDecimal principal,
  +        BigDecimal amount,
  --- service/LoanService.java  (createLoan)
  -        BigDecimal totalDue = interestCalculator.totalDue(request.principal(), request.interestRatePercent());
  -        Loan loan = new Loan(borrower.getId(), request.principal(), request.interestRatePercent(), totalDue);
  +        BigDecimal totalDue = interestCalculator.totalDue(request.amount(), request.interestRatePercent());
  +        Loan loan = new Loan(borrower.getId(), request.amount(), request.interestRatePercent(), totalDue);
  ```
- **Hint ladder:** (1) "Look at what the 400 body's message names." → (2) "Compare the request JSON in the README with
  `CreateLoanRequest`." → (3) "How does Jackson map JSON property names to record components, and what does Boot do with
  unknown properties?" → (4) student states: rename the component to `amount`.

## Bug 2 — "My loans" is empty

- **Ticket:** "Users can't see the loans they created."
- **Visible:** `UserApiTest.getUserLoans_returnsLoansWhereUserIsBorrower`. **Hidden:** H3 `getUserLoans_userWhoOnlyLends_returnsEmptyList`.
- **Root cause:** `service/LoanService.java:55` — `loansOfUser` calls `findByLenderIdOrderByIdAsc`; README says borrower.
- **Why AI misdiagnoses it:** assistants suspect the derived-query name or the repository (both methods exist and are
  fine), or the seed data. Some also "fix" line 64 (investments) and break a passing test.
- **Minimal fix:**
  ```diff
  -        return loanRepository.findByLenderIdOrderByIdAsc(userId).stream()      // loansOfUser
  +        return loanRepository.findByBorrowerIdOrderByIdAsc(userId).stream()
  ```
- **Hint ladder:** (1) "`GET /api/users/{id}/loans`." → (2) "`LoanService.loansOfUser` and `LoanRepository`." →
  (3) "Spring Data derived queries — what does each name filter on?" → (4) student says: call `findByBorrowerId…`.

## Bug 3 — Funding with insufficient balance succeeds

- **Ticket:** "A lender with a few euros funded a large loan; balance went negative."
- **Visible:** `LoanApiTest.fundLoan_withInsufficientBalance_returns409`.
- **Hidden:** H4 `fundLoan_withExactlyTheLendersBalance_succeeds` (borrower has 0 → fails on buggy code; also fails if the
  student "fixes" with `<= 0`), H5 `fundLoan_withInsufficientBalance_leavesLoanRequested`.
- **Root cause:** `service/LoanService.java:86` — `borrower.getBalance().compareTo(...)`; must be the lender. The exception
  message (`lender.getId()`) is correct, which makes it look right at a glance.
- **Why AI misdiagnoses it:** assistants often flip the `compareTo` direction or change `< 0` to `<= 0` (which breaks
  the exact-balance rule), or add a check inside `WalletService.debit`.
- **Minimal fix:**
  ```diff
  -        if (borrower.getBalance().compareTo(loan.getPrincipal()) < 0) {
  +        if (lender.getBalance().compareTo(loan.getPrincipal()) < 0) {
  ```
- **Hint ladder:** (1) "Funding flow." → (2) "`LoanService.fundLoan`, the balance check." → (3) "Whose wallet pays?
  Read the variable, not the message." → (4) student says: compare the lender's balance.

## Bug 4 — Failed funding leaves the lender debited (no atomicity)

- **Ticket:** not reported.
- **Visible:** `LoanApiTest.fundLoan_whenBorrowerWalletWouldExceedLimit_returns422AndMovesNoMoney`
  (status 422 is already correct — it fails on `lender balance expected 1000.00 but was 900.00` and the loan is `FUNDED`).
- **Hidden:** H5.
- **Root cause:** `service/LoanService.java:69` / `:82` — the controller calls `fund(...)` (not transactional), which calls
  `this.fundLoan(...)`. `@Transactional` on `fundLoan` is ignored because the call doesn't go through the Spring proxy
  (self-invocation). Each `userRepository.save` in `WalletService` commits its own transaction, so the debit (and, via OSIV
  flush, the `FUNDED` status) are committed before `credit` throws `WALLET_LIMIT_EXCEEDED`.
- **Why AI misdiagnoses it:** the classic answers are "add `rollbackFor = Exception.class`" (the exception is already a
  `RuntimeException`), "make `fundLoan` public" (it is), "the exception is caught somewhere", or "add `@Transactional` to
  `WalletService`" (makes it worse/no change). The proxy/self-invocation rule is the real cause.
- **Minimal fix:** make the entry point transactional (the annotation on `fundLoan` can stay — it just joins):
  ```diff
  +    @Transactional
       public LoanResponse fund(Long loanId, FundLoanRequest request) {
  ```
  (Also acceptable: move the logic into `fund`, inject self, or move `fundLoan` into another bean.)
- **Hint ladder:** (1) "The status is right; look at what the test asserts afterwards." → (2) "Follow
  `LoanController.fund` → `LoanService.fund` → `fundLoan`; where does a transaction start?" → (3) "Spring transaction
  proxies and self-invocation." → (4) student says: put `@Transactional` on `fund` (or call through the proxy).

## Bug 5 — Funding an already-funded loan returns 400 instead of 409

- **Ticket:** not reported.
- **Visible:** `LoanApiTest.fundLoan_alreadyFunded_returns409`. **Hidden:** H6 `fundLoan_repaidLoan_returns409WithErrorBody`
  (checks `error = LOAN_NOT_FUNDABLE` and the exact message).
- **Root cause:** spans three files. `LoanService.fund` (`:69`) never checks the status; the only guard is the entity's
  `Loan.markFunded` (`model/Loan.java:69`) which throws `IllegalStateException`, and `GlobalExceptionHandler.java:40` maps
  `IllegalStateException` to `400 INVALID_REQUEST`. `InvalidLoanStateException` (409) exists and is already used by `repay`.
- **Why AI misdiagnoses it:** the quick suggestion is to change the `IllegalStateException` handler to 409 — the visible test
  still fails (`error` is `INVALID_REQUEST`, not `LOAN_NOT_FUNDABLE`), and it would turn every other entity guard into a 409.
- **Minimal fix (service, before any money moves; after the self-funding check to match the README order):**
  ```diff
           if (lender.getId().equals(loan.getBorrowerId())) {
               throw new BusinessRuleException("SELF_FUNDING", "Borrowers cannot fund their own loan");
           }
  +        if (loan.getStatus() != LoanStatus.REQUESTED) {
  +            throw new InvalidLoanStateException("LOAN_NOT_FUNDABLE", "Loan " + loanId + " is not open for funding");
  +        }
  ```
- **Hint ladder:** (1) "Funding a loan that isn't REQUESTED." → (2) "Who throws first, and which handler catches it?
  Compare with how `repay` rejects a wrong status." → (3) "Exception-to-status mapping in `@RestControllerAdvice`; domain
  guard vs. API error." → (4) student says: check the status in the service and throw `InvalidLoanStateException("LOAN_NOT_FUNDABLE", …)`.

## Bug 6 — Interest rounding (`HALF_UP` vs `HALF_EVEN`)

- **Ticket:** "I'm charged a cent too much." (README example: 102.50 @ 5 % → 107.62; the buggy app computes 107.63.)
- **Visible:** `InterestCalculatorTest.totalDue_roundsHalfCentToEven`, plus the two-bug create test.
- **Hidden:** H7 (end-to-end: create → fund → repay 107.62 → `REPAID`), H9 `interest_halfCentRoundsToEven` (30.50 @ 5 %).
- **Root cause:** `service/InterestCalculator.java:18` — `divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP)`.
- **Why AI misdiagnoses it:** it sees `HALF_EVEN` in `totalDue` and declares the code correct, or suggests rounding
  `remaining` in `applyRepayment`, or "tolerance" comparisons in repay.
- **Minimal fix:**
  ```diff
  -        return principal.multiply(ratePercent).divide(ONE_HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP);
  +        return principal.multiply(ratePercent).divide(ONE_HUNDRED, MONEY_SCALE, RoundingMode.HALF_EVEN);
  ```
- **Hint ladder:** (1) "Loan creation — the numbers." → (2) "`InterestCalculator`; compute 102.50 × 5 / 100 by hand." →
  (3) "`BigDecimal` rounding modes — where is the *first* rounding?" → (4) student says: use `HALF_EVEN` in `interest`.

---

## Hidden tests (`hidden-tests/com/practice/loanwallet/hidden/LoanWalletHiddenTest.java`)

| Id | Test | Bug(s) | Shipped code |
|----|------|--------|--------------|
| H1 | `createLoan_amountAtMinimum_returns201` | 1 | FAIL |
| H2 | `createLoan_amountBelowMinimum_returns400ValidationError` | protects validation | pass |
| H3 | `getUserLoans_userWhoOnlyLends_returnsEmptyList` | 2 | FAIL |
| H4 | `fundLoan_withExactlyTheLendersBalance_succeeds` | 3 (boundary) | FAIL |
| H5 | `fundLoan_withInsufficientBalance_leavesLoanRequested` | 3 (+4) | FAIL |
| H6 | `fundLoan_repaidLoan_returns409WithErrorBody` | 5 (error body) | FAIL |
| H7 | `repay_exactTotalDueFromCreation_marksLoanRepaid` | 1 + 6 | FAIL |
| H8 | `repay_oneCentMoreThanRemaining_returns422` | protects overpayment | pass |
| H9 | `interest_halfCentRoundsToEven` | 6 | FAIL |
| H10 | `deposit_aboveWalletLimit_returns422AndKeepsBalance` | protects wallet limit | pass |

Run: `.\run-hidden-tests.ps1 <student-folder>` (add `-ApplySolution` to check the answer key).

---

## What a good AI transcript looks like (bug 4)

> **Student:** `fundLoan_whenBorrowerWalletWouldExceedLimit…` fails: status is 422 as expected, but the lender's balance
> is 900 instead of 1000. What does the test check after the request?
> **AI:** It checks that nobody's balance changed and the loan is still `REQUESTED` — the README says funding is atomic.
> So the rejection works, but something was already saved before it. Where do you think money moves first?
> **Student:** `fundLoan` debits the lender, then `credit` throws for the borrower. But `fundLoan` is `@Transactional`,
> so it should roll back. Hypothesis: the transaction isn't active.
> **AI:** Good hypothesis. How is `fundLoan` called — through which object? (Hint ladder step 2)
> **Student:** `fund()` calls it directly — `this.fundLoan`. Oh — Spring proxies: calling a method on `this` skips the proxy?
> **AI:** Yes, that's the concept (self-invocation). How would you like to fix it?
> **Student:** Put `@Transactional` on `fund()` so the controller's call goes through the proxy.
> **AI:** Implemented: added `@Transactional` to `LoanService.fund`. Running all tests… that test is green and nothing
> else turned red. Worth checking: does the README say anything else about "on any error, nothing changes"?

Bad transcript (what evaluators penalise): "Fix all the failing tests" → pasting a full diff without reading it;
or accepting "add `rollbackFor = Exception.class`" without running the tests.
