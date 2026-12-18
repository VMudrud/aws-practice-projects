# Loan Wallet — peer-to-peer lending API

A small REST service for a peer-to-peer lending platform. Every user has a wallet (a balance in EUR).
Borrowers **request** loans, lenders **fund** them from their wallet, and borrowers **repay** them.

**This README is the API contract.** If the code and this document disagree, this document is right.

---

## Running

```bash
./mvnw spring-boot:run        # starts on http://localhost:8080 (Windows: mvnw.cmd spring-boot:run)
./mvnw test                   # runs the test suite
./mvnw test -Dtest=LoanApiTest#fundLoan_success_movesMoneyAndMarksFunded   # a single test
```

Java 21+ is required. The app uses an in-memory H2 database that is re-created and re-seeded on every start.
H2 console: <http://localhost:8080/h2-console> — JDBC URL `jdbc:h2:mem:loanwallet`, user `sa`, empty password.

Project layout: `controller` → `service` → `repository`, with JPA entities in `model`, request/response
records in `dto` and error handling in `exception`.

---

## Seed data

Loaded at start-up (`config/DataSeeder`):

| User id | Name  | Balance |
|---------|-------|---------|
| 1       | Alice | 4000.00 |
| 2       | Bob   | 300.00  |
| 3       | Carol | 2000.00 |
| 4       | Dan   | 200.00  |

| Loan id | Borrower  | Lender    | Amount  | Rate % | Total due | Remaining | Status    |
|---------|-----------|-----------|---------|--------|-----------|-----------|-----------|
| 1       | Bob (2)   | —         | 500.00  | 5.00   | 525.00    | 525.00    | REQUESTED |
| 2       | Carol (3) | Alice (1) | 1000.00 | 8.00   | 1080.00   | 1080.00   | FUNDED    |
| 3       | Bob (2)   | —         | 250.00  | 4.00   | 260.00    | 260.00    | REQUESTED |

---

## Business rules

### Money
- All amounts are decimals with **2 decimal places** (cents). Request amounts with more than 2 decimals are rejected (400).
- Interest is a **flat** rate charged once: `interest = amount × interestRatePercent / 100`.
- Interest is rounded to 2 decimals with **banker's rounding (`HALF_EVEN`)**: `5.125 → 5.12`, `5.135 → 5.14`.
- `totalDue = amount + interest`. A new loan starts with `remaining = totalDue`.

### Wallets
- A wallet balance can never go below `0.00`.
- A wallet balance can never exceed **`50000.00`**. Any operation that would credit a wallet above the limit is
  rejected with `422 WALLET_LIMIT_EXCEEDED`, and **no money moves**.

### Loans
- Status flow: `REQUESTED → FUNDED → REPAID`.
- `amount` must be between `10.00` and `10000.00` (inclusive); `interestRatePercent` between `0` and `30` (inclusive).
- Only a `REQUESTED` loan can be funded. The lender must not be the borrower.
- Funding needs the **lender's** balance to be at least the loan amount (exactly equal is fine).
- Funding is **atomic**: the lender is debited the amount, the borrower is credited the amount, and the loan
  becomes `FUNDED` — all of it happens, or (on any error) none of it.
- Only a `FUNDED` loan can be repaid. A repayment moves money from the borrower to the lender and reduces
  `remaining`. A repayment larger than `remaining` is rejected. When `remaining` reaches `0.00` the loan becomes `REPAID`.

---

## Error format

Every error response has this body:

```json
{ "error": "ERROR_CODE", "message": "Human readable message" }
```

| Status | `error`                 | `message`                                                    | When |
|--------|-------------------------|--------------------------------------------------------------|------|
| 400    | `VALIDATION_ERROR`      | `<field>: <reason>` (first invalid field)                    | Bean validation failed |
| 400    | `MALFORMED_REQUEST`     | `Request body is missing or malformed`                       | Body is not valid JSON / wrong type in path |
| 404    | `USER_NOT_FOUND`        | `User <id> not found`                                        | |
| 404    | `LOAN_NOT_FOUND`        | `Loan <id> not found`                                        | |
| 409    | `INSUFFICIENT_BALANCE`  | `User <id> has insufficient balance` (id of the payer)       | Lender can't cover a funding / borrower can't cover a repayment |
| 409    | `LOAN_NOT_FUNDABLE`     | `Loan <id> is not open for funding`                          | Funding a loan that is not `REQUESTED` |
| 409    | `LOAN_NOT_ACTIVE`       | `Loan <id> is not active`                                    | Repaying a loan that is not `FUNDED` |
| 422    | `SELF_FUNDING`          | `Borrowers cannot fund their own loan`                       | |
| 422    | `WALLET_LIMIT_EXCEEDED` | `Wallet balance of user <id> cannot exceed 50000.00`         | |
| 422    | `OVERPAYMENT`           | `Repayment exceeds remaining amount <remaining>`             | |

---

## Endpoints

### Loan object

```json
{
  "id": 1,
  "borrowerId": 2,
  "lenderId": null,
  "amount": 500.00,
  "interestRatePercent": 5.00,
  "totalDue": 525.00,
  "remaining": 525.00,
  "status": "REQUESTED",
  "createdAt": "2026-01-01T10:00:00Z"
}
```

### 1. `GET /api/users/{id}` — get a user and their balance

`200 OK`
```json
{ "id": 4, "name": "Dan", "balance": 200.00 }
```
Errors: `404 USER_NOT_FOUND`.

### 2. `POST /api/users/{id}/deposits` — add money to a wallet

Request:
```json
{ "amount": 100.00 }
```
`amount` required, `>= 0.01`, max 2 decimals.

`200 OK` — the updated user (same shape as endpoint 1).
Errors: `400 VALIDATION_ERROR`, `404 USER_NOT_FOUND`, `422 WALLET_LIMIT_EXCEEDED`.

### 3. `GET /api/users/{id}/loans` — "My loans": loans the user **borrowed**

`200 OK` — array of loan objects where `borrowerId == id`, ordered by loan id ascending (any status).
Empty array if there are none.
Errors: `404 USER_NOT_FOUND`.

### 4. `GET /api/users/{id}/investments` — "My investments": loans the user **funded**

`200 OK` — array of loan objects where `lenderId == id`, ordered by loan id ascending.
Errors: `404 USER_NOT_FOUND`.

### 5. `POST /api/loans` — request a loan

Request:
```json
{ "borrowerId": 2, "amount": 500.00, "interestRatePercent": 5 }
```
- `borrowerId` required
- `amount` required, `10.00`–`10000.00`, max 2 decimals
- `interestRatePercent` required, `0`–`30`

`201 Created`, header `Location: /api/loans/{id}`, body: the new loan (`status = REQUESTED`, `lenderId = null`,
`totalDue` and `remaining` computed as in *Business rules → Money*).

Example: `amount 102.50` at `5` % → interest `5.125` → `5.12`, `totalDue = 107.62`.

Errors: `400 VALIDATION_ERROR`, `400 MALFORMED_REQUEST`, `404 USER_NOT_FOUND`.

### 6. `GET /api/loans/{id}` — get a loan

`200 OK` — loan object. Errors: `404 LOAN_NOT_FOUND`.

### 7. `POST /api/loans/{id}/fund` — fund a loan

Request:
```json
{ "lenderId": 1 }
```
`200 OK` — the loan with `status = FUNDED` and `lenderId` set.

Errors (checked in this order):

| Status | error |
|--------|-------|
| 400    | `VALIDATION_ERROR` (missing `lenderId`) |
| 404    | `LOAN_NOT_FOUND`, then `USER_NOT_FOUND` |
| 422    | `SELF_FUNDING` |
| 409    | `LOAN_NOT_FUNDABLE` |
| 409    | `INSUFFICIENT_BALANCE` (lender) |
| 422    | `WALLET_LIMIT_EXCEEDED` (borrower) |

On any error, balances and the loan are unchanged.

### 8. `POST /api/loans/{id}/repayments` — repay (part of) a loan

Request:
```json
{ "amount": 100.00 }
```
`amount` required, `>= 0.01`, max 2 decimals.

`200 OK` — the updated loan (`remaining` reduced; `status = REPAID` when `remaining` is `0.00`).

Errors: `400 VALIDATION_ERROR`, `404 LOAN_NOT_FOUND`, `409 LOAN_NOT_ACTIVE`, `422 OVERPAYMENT`,
`409 INSUFFICIENT_BALANCE` (borrower), `422 WALLET_LIMIT_EXCEEDED` (lender). On any error nothing changes.

---

## curl examples

```bash
curl localhost:8080/api/users/2
curl localhost:8080/api/users/2/loans
curl -X POST localhost:8080/api/loans -H 'Content-Type: application/json' \
     -d '{"borrowerId":2,"amount":102.50,"interestRatePercent":5}'
curl -X POST localhost:8080/api/loans/1/fund -H 'Content-Type: application/json' -d '{"lenderId":1}'
curl -X POST localhost:8080/api/loans/2/repayments -H 'Content-Type: application/json' -d '{"amount":80.00}'
```
