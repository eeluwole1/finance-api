# Finance API

> A backend REST API simulating the core systems of **Priscy Trust Insurance**, a fictional insurance and wealth-management company - accounts, policies, claims, payments, and rewards, all scoped to the client who owns them.

---

## Table of Contents

- [Overview](#overview)
- [User Story](#user-story)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Testing](#testing)
- [Branch Workflow](#branch-workflow)
- [How the Modules Connect](#how-the-modules-connect)
- [Authentication & Authorization](#authentication--authorization)
- [API Endpoints](#api-endpoints)
  - [Auth](#auth)
  - [Client](#client)
  - [Account](#account)
  - [Policy](#policy)
  - [Beneficiary](#beneficiary)
  - [Payment](#payment)
  - [Claims](#claims)
  - [Policy Loans](#policy-loans)
  - [Transaction](#transaction)
  - [Rewards](#rewards)
- [Data Relationships](#data-relationships)
- [Endpoint Flow Examples](#endpoint-flow-examples)

---

## Overview

`finance-api` is a Spring Boot REST API that simulates the core backend systems of **Priscy Trust Insurance**, a fictional insurance and wealth management company. It handles:

- **Authentication** - Secure JWT-based register and login
- **Clients** - Register and manage policyholders
- **Accounts** - Savings, chequing, and investment accounts with deposit/withdraw
- **Policies** - Life, health, auto, and home insurance policies
- **Beneficiaries** - Policy beneficiaries who receive payouts
- **Payments** - Premium payments with full status tracking
- **Claims** - Insurance claim submissions with adjudication workflow
- **Policy Loans** - Borrowing against life insurance cash value
- **Transactions** - Deposits, withdrawals, and transfers between clients
- **Rewards** - Loyalty points for on-time payments and healthy behaviour

**75 endpoints** across 10 modules, secured with JWT authentication, with staff-only decisions and a one-click demo.

**Live site:** the React front end lives in a separate repo and is planned for `priscytrust.com`.

---

## User Story

> **As a Priscy Trust Insurance policyholder, I want to securely manage my own accounts, insurance policies, payments, and claims online - and be confident that no one else can see or touch my financial data - so that I can handle my finances and coverage without needing to call an agent for every request.**

**The 30-second interview version:** This is a backend API for an insurance/wealth-management platform. A client registers, gets a JWT, and from there owns everything hanging off their profile - savings/chequing/investment accounts, life/health/auto/home insurance policies, the beneficiaries on those policies, premium payments, claims, policy loans, and reward points.

The part worth highlighting: I found and fixed a broken-access-control bug where any logged-in user could read or edit *any* client's data, not just their own - the `User` who authenticates had no relationship at all to the `Client` records the API actually protects. I added an ownership layer (`Client.ownerUserId` + a shared `ClientAccessGuard`) so a regular `USER` can only touch their own client and everything under it, while an `ADMIN` role can see everything - matching how a real back-office employee would need broader access than a self-service customer. A non-owned record and a missing record both return an identical `404`, so a caller can't even probe which client IDs exist. That fix, plus the tests that back it up, is the part of this project I'd want to walk through in an interview.

The second round of work turned it into something a front end can safely sit on: customers can no longer approve their own claims or change their own policy status (status changes and decisions are staff-only and return `403`), claims follow a real workflow with who-decided-when and a full history, beneficiary shares can't pass 100%, and two seeded demo accounts let anyone try the customer and staff sides in one click without being able to delete anything.

---

## Tech Stack

| Layer          | Technology                              |
|----------------|-----------------------------------------|
| Language       | Java 21 (Eclipse Temurin)               |
| Framework      | Spring Boot 3.4.5                       |
| Build Tool     | Maven                                   |
| ORM            | Spring Data JPA / Hibernate 6           |
| Database       | PostgreSQL                              |
| Security       | Spring Security 6 + JWT (JJWT 0.12.3)  |
| Boilerplate    | Lombok                                  |
| Documentation  | Springdoc OpenAPI 2.8.8 (Swagger UI)    |
| Config         | spring-dotenv (.env file support)       |
| Testing        | JUnit 5 · Mockito · EqualsVerifier 3.15 |

---

## Project Structure

```
src/
├── main/java/com/eeluwole/finance_api/
│   ├── auth/
│   │   ├── User.java
│   │   ├── UserRepository.java
│   │   ├── UserDetailsServiceImpl.java
│   │   ├── JwtUtil.java
│   │   ├── JwtAuthFilter.java
│   │   ├── SecurityConfig.java
│   │   ├── AuthService.java
│   │   ├── AuthController.java
│   │   ├── DemoLoginService.java
│   │   └── dto/
│   ├── client/
│   │   ├── Client.java
│   │   ├── ClientRepository.java
│   │   ├── ClientService.java
│   │   ├── ClientController.java
│   │   └── dto/
│   ├── account/
│   ├── policy/
│   ├── beneficiary/
│   ├── payment/
│   ├── claims/        (Claim, ClaimEvent history, workflow rules)
│   ├── advanced/
│   ├── transaction/
│   ├── rewards/
│   └── FinanceApiApplication.java
└── test/java/com/eeluwole/finance_api/
    ├── account/   (AccountTest, AccountServiceTest)
    ├── advanced/  (AdvancedTest, AdvancedServiceTest)
    ├── DemoFlowIntegrationTest  (end-to-end demo journey on H2)
    ├── auth/      (UserTest, AuthServiceTest, DemoLoginServiceTest)
    ├── beneficiary/ (BeneficiaryTest, BeneficiaryServiceTest)
    ├── claims/    (ClaimTest, ClaimServiceTest)
    ├── client/    (ClientTest, ClientServiceTest)
    ├── payment/   (PaymentTest, PaymentServiceTest)
    ├── policy/    (PolicyTest, PolicyServiceTest)
    ├── rewards/   (RewardTest, RewardServiceTest)
    └── transaction/ (TransactionTest, TransactionServiceTest)
```

---

## Getting Started

### Prerequisites
- Java 21 (Eclipse Temurin recommended)
- Maven 3.9+
- PostgreSQL (running on port 5432 or 5434)
- Git

### 1. Clone the repository
```bash
git clone https://github.com/eeluwole1/finance-api.git
cd finance-api
```

### 2. Create a `.env` file in the project root
```env
DB_URL=jdbc:postgresql://localhost:5434/financedb
DB_USERNAME=your_db_username
DB_PASSWORD=your_db_password
JWT_SECRET=replace-with-a-random-base64-secret-at-least-32-bytes
JWT_EXPIRATION=86400000
# Optional
DEMO_ENABLED=true
ALLOWED_ORIGINS=http://localhost:5173,http://localhost:4200,http://localhost:3000
```

> **Never commit your `.env` file.** It is listed in `.gitignore`.

### 3. Create the database
In pgAdmin or psql:
```sql
CREATE DATABASE financedb;
```

### 4. Run the application
```bash
mvn spring-boot:run
```

The server starts at `http://localhost:8080`.  
Hibernate will auto-create all tables on first run (`ddl-auto=update`).  
Seed data (2 demo accounts, 3 clients, 4 policies, 2 beneficiaries, a claim, payments and reward points) is inserted automatically via `data.sql`.

### 5. Open Swagger UI
```
http://localhost:8080/swagger-ui/index.html
```

All 10 controllers and 75 endpoints are listed and testable from the browser. Call `POST /api/v1/auth/demo/customer` or `POST /api/v1/auth/demo/staff` (see [Seed Data](#seed-data)), copy the returned token, click **Authorize** at the top of the page, and paste it in. Every "Try it out" call will carry it from then on.

---

## Testing

The project has **133 tests**: unit tests across all 10 modules plus end-to-end tests of the demo journey and of a new customer signing up. The suite runs on an in-memory H2 database, so no real database connection is needed.

### Run all tests
```bash
mvn test
```

### Test coverage by module

| Module      | Entity Test | Service Tests | Test Count |
|-------------|-------------|---------------|------------|
| account     | AccountTest | AccountServiceTest | 19 |
| advanced    | AdvancedTest | AdvancedServiceTest | 10 |
| auth        | UserTest | AuthServiceTest, DemoLoginServiceTest | 9 |
| beneficiary | BeneficiaryTest | BeneficiaryServiceTest | 14 |
| claims      | ClaimTest | ClaimServiceTest | 18 |
| client      | ClientTest | ClientServiceTest | 14 |
| payment     | PaymentTest | PaymentServiceTest | 10 |
| policy      | PolicyTest | PolicyServiceTest | 14 |
| rewards     | RewardTest | RewardServiceTest | 11 |
| transaction | TransactionTest | TransactionServiceTest | 11 |
| app         | | FinanceApiApplicationTests, DemoFlowIntegrationTest | 3 |
| **Total**   | | | **133** |

### Test patterns used

**Entity tests** - verify `equals()` and `hashCode()` correctness using EqualsVerifier:
```java
@Test
void equalsVerifier() throws Exception {
    EqualsVerifier.forClass(Client.class).verify();
}
```

**Service tests** - full Mockito unit tests using `@Mock` repositories and `@InjectMocks` service:
```java
@ExtendWith(MockitoExtension.class)
class ClientServiceTest {
    @Mock private ClientRepository clientRepository;
    @InjectMocks private ClientService clientService;

    @Test
    void createClient_duplicateEmail_throwsException() {
        when(clientRepository.existsByEmail(request.getEmail())).thenReturn(true);
        assertThatThrownBy(() -> clientService.createClient(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Client with this email already exists");
    }
}
```

---

## Branch Workflow

`dev` is where new work gets built and verified (`mvn test`, plus a manual boot against the local database) before anything ships. `main` is the stable branch - once a change on `dev` looks right, it's fast-forward merged into `main`. When this project is deployed to Azure, deployment will be wired to trigger off pushes to `main` only, the same way the sibling `LedgerApp`/`LedgerClient` projects work, so `dev` can be pushed and iterated on freely without touching anything live.

```bash
git checkout dev
# ...make changes, mvn test...
git checkout main
git merge dev
git push origin main
git checkout dev
```

---

## How the Modules Connect

Every module in this API is connected through the **Client**. A client is the central entity - everything else belongs to or originates from a client.

```
AUTH (User registers or logs in → receives JWT token)
  ↓
CLIENT (John Smith is registered as a policyholder)
  │
  ├── ACCOUNT (John opens a savings/investment account)
  │     └── TRANSACTION (deposits, withdrawals, transfers)
  │
  ├── POLICY (John gets a Life Insurance policy - $500,000 coverage)
  │     ├── BENEFICIARY (Jane Smith - receives 100% payout on death)
  │     ├── PAYMENT (monthly $120 premium)
  │     ├── CLAIM (hospital bill - submitted, reviewed, approved)
  │     └── POLICY LOAN (John borrows $5,000 against policy cash value)
  │
  └── REWARDS (John earns loyalty points for on-time payments)
```

---

## Authentication & Authorization

**How a request becomes authenticated:**

1. `POST /api/v1/auth/register` or `POST /api/v1/auth/login` validates credentials (password hashed via `PasswordHasher`-equivalent `PasswordEncoder`, never stored or compared as plain text) and returns a signed JWT.
2. Every other request sends that token as `Authorization: Bearer <token>`. `JwtAuthFilter` validates it and loads the corresponding `User` as the Spring Security principal.
3. In **Swagger UI**, click the **Authorize** button (top right), paste the token returned from `/auth/login`, and every subsequent "Try it out" call carries it automatically - no manual header editing needed.

**How ownership is enforced (not just authentication):**

Being logged in only proves *who* you are - it doesn't by itself stop you from reading or editing *someone else's* data. Every domain in this API (accounts, policies, claims, payments, loans, transactions, rewards) ultimately belongs to a `Client`, and every `Client` has an `ownerUserId` pointing back to the `User` who created it:

- A `USER` can only read or modify their own client and everything hanging off it. A shared `ClientAccessGuard` component performs this check everywhere, so it isn't duplicated (or accidentally skipped) per controller.
- An `ADMIN` bypasses ownership and can see every client, modeling how a back-office employee (an adjuster) needs broader access than a self-service customer.
- A client that exists but isn't yours, and a client that doesn't exist at all, both return an identical `404` - so a caller can't even probe which client IDs are real.

**What only staff (`ADMIN`) can do:**

Customers manage their own data, but they can't make decisions about it. These return `403` for a `USER`:

- Changing the status of a client, account, policy, payment, claim, loan, transaction or reward
- Creating or editing a policy, and awarding reward points
- Deleting clients, accounts, policies, payments, claims, loans, transactions and rewards

Customers can still open accounts, deposit and withdraw, record payments, file claims and manage their beneficiaries.

**New customers:** `POST /auth/register` creates the login, then `POST /clients` creates the customer's profile (one per customer account; staff can create profiles for anyone). Staff then add policies with `POST /policies`. The `policyNumber` is optional: left blank, the next free number in the `POL-001` series is used, and the end date must be after the start date.

**Demo accounts can't delete:** users with `demo = true` get `403` on every delete (beneficiaries included), so the shared demo data stays intact.

**Request validation:**

Every `POST`/`PUT` body is validated with Bean Validation (`@NotBlank`, `@Positive`, `@Email`, etc.) before it reaches a service. A failed validation returns `400` with a field-level breakdown:

```json
{
  "message": "Validation failed",
  "errors": {
    "firstName": "must not be blank",
    "email": "must be a well-formed email address"
  }
}
```

---

## API Endpoints

Base URL: `http://localhost:8080/api/v1`

---

### Auth

> Handles user registration and login. Returns a JWT token used to authenticate all subsequent requests.

| Method | Endpoint         | Description                             |
|--------|------------------|-----------------------------------------|
| POST   | `/auth/register` | Register a new user - returns JWT       |
| POST   | `/auth/login`    | Login with email/password - returns JWT |
| POST   | `/auth/demo/{who}` | One-click demo sign-in, `who` is `customer` or `staff` (needs `DEMO_ENABLED=true`) |

**Example register:**
```json
POST /api/v1/auth/register
{
  "firstName": "Eluwole",
  "lastName": "Dev",
  "email": "eluwole@email.com",
  "password": "password123"
}
```

**Example response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "email": "eluwole@email.com",
  "firstName": "Eluwole",
  "lastName": "Dev",
  "role": "USER"
}
```

> The `token` is valid for **24 hours** (86400000 ms). Use it as a Bearer token on all other requests.

---

### Client

> The core entity. Every policy, payment, claim, and account belongs to a client. Represents a policyholder. `GET` endpoints here (and everywhere else in the API) are scoped to the caller's own client unless they're an `ADMIN` - see [Authentication & Authorization](#authentication--authorization).

| Method | Endpoint                       | Description               |
|--------|--------------------------------|---------------------------|
| GET    | `/clients`                     | Get all clients           |
| GET    | `/clients/me`                  | Get the signed-in user's own client profile |
| GET    | `/clients/{id}`                | Get a single client by ID |
| GET    | `/clients/status/{status}`     | Get clients by status     |
| POST   | `/clients`                     | Register a new client     |
| PUT    | `/clients/{id}`                | Update client information |
| PATCH  | `/clients/{id}/status?status=` | Change client status      |
| DELETE | `/clients/{id}`                | Remove a client           |

**Client statuses:** `ACTIVE` · `INACTIVE` · `SUSPENDED`

---

### Account

> Savings, chequing, and investment accounts held by a client. Supports real-time deposits and withdrawals with balance tracking (max balance: $1,000,000).

| Method | Endpoint                            | Description                        |
|--------|-------------------------------------|------------------------------------|
| GET    | `/accounts`                         | Get all accounts                   |
| GET    | `/accounts/{id}`                    | Get a single account               |
| GET    | `/accounts/client/{clientId}`       | Get all accounts for a client      |
| GET    | `/accounts/status/{status}`         | Filter accounts by status          |
| POST   | `/accounts`                         | Open a new account                 |
| PATCH  | `/accounts/{id}/deposit?amount=`    | Deposit funds into an account      |
| PATCH  | `/accounts/{id}/withdraw?amount=`   | Withdraw funds from an account     |
| PATCH  | `/accounts/{id}/status?status=`     | Activate, freeze, or close account |
| DELETE | `/accounts/{id}`                    | Delete an account                  |

**Account types:** `SAVINGS` · `CHEQUING` · `INVESTMENT`

**Account statuses:** `ACTIVE` · `FROZEN` · `CLOSED`

---

### Policy

> An insurance contract between Priscy Trust Insurance and a client. A client can hold multiple policies. The policy defines coverage type, premium amount, and term dates.

| Method | Endpoint                            | Description              |
|--------|-------------------------------------|--------------------------|
| GET    | `/policies`                         | Get all policies         |
| GET    | `/policies/{id}`                    | Get a single policy      |
| GET    | `/policies/client/{clientId}`       | Get policies for a client|
| GET    | `/policies/status/{status}`         | Filter by status         |
| POST   | `/policies`                         | Create a new policy      |
| PUT    | `/policies/{id}`                    | Update policy details    |
| PATCH  | `/policies/{id}/status?status=`     | Change policy status     |
| DELETE | `/policies/{id}`                    | Delete a policy          |

**Policy types:** `LIFE` · `HEALTH` · `AUTO` · `HOME`

**Policy statuses:** `ACTIVE` · `SUSPENDED` · `CANCELLED` · `EXPIRED`

---

### Beneficiary

> The person designated to receive the insurance payout when a client passes away. Multiple beneficiaries can split a payout by percentage.

| Method | Endpoint                               | Description                       |
|--------|----------------------------------------|-----------------------------------|
| GET    | `/beneficiaries`                       | Get all beneficiaries             |
| GET    | `/beneficiaries/{id}`                  | Get a single beneficiary          |
| GET    | `/beneficiaries/policy/{policyId}`     | Get all beneficiaries on a policy |
| POST   | `/beneficiaries`                       | Add a beneficiary to a policy     |
| PUT    | `/beneficiaries/{id}`                  | Update beneficiary details        |
| PATCH  | `/beneficiaries/{id}/status?status=`   | Activate or deactivate            |
| DELETE | `/beneficiaries/{id}`                  | Remove a beneficiary              |

**Example:**
```json
POST /api/v1/beneficiaries
{
  "policyId": 1,
  "firstName": "Jane",
  "lastName": "Smith",
  "email": "jane@email.com",
  "phone": "416-555-0001",
  "relationship": "Spouse",
  "percentage": 100.0
}
```

**Beneficiary statuses:** `ACTIVE` · `INACTIVE`

**Rule:** the active beneficiaries on a policy can't add up to more than 100%. Adding, editing or reactivating one that would pass 100% returns `400` with a message such as "This makes the total 120%."

---

### Payment

> Records of premium payments made by clients to keep their policies active.

| Method | Endpoint                            | Description               |
|--------|-------------------------------------|---------------------------|
| GET    | `/payments`                         | Get all payments          |
| GET    | `/payments/{id}`                    | Get a single payment      |
| GET    | `/payments/client/{clientId}`       | Get payments by a client  |
| GET    | `/payments/policy/{policyId}`       | Get payments on a policy  |
| GET    | `/payments/status/{status}`         | Filter by status          |
| POST   | `/payments`                         | Record a new payment      |
| PATCH  | `/payments/{id}/status?status=`     | Update payment status     |
| DELETE | `/payments/{id}`                    | Delete a payment          |

**Payment methods:** `CREDIT_CARD` · `BANK_TRANSFER` · `CHEQUE` · `DIRECT_DEBIT`

**Payment statuses:** `PENDING` · `COMPLETED` · `FAILED` · `REFUNDED`

---

### Claims

> When a client experiences a covered event (illness, accident, etc.), they submit a claim to receive compensation. Claims go through a status-driven adjudication workflow.

| Method | Endpoint                          | Description                    |
|--------|-----------------------------------|--------------------------------|
| GET    | `/claims`                         | Get all claims                 |
| GET    | `/claims/{id}`                    | Get a single claim             |
| GET    | `/claims/client/{clientId}`       | Get all claims by a client     |
| GET    | `/claims/policy/{policyId}`       | Get all claims on a policy     |
| GET    | `/claims/status/{status}`         | Filter claims by status        |
| POST   | `/claims`                         | Submit a new claim             |
| PATCH  | `/claims/{id}/status?status=&note=` | Advance claim through workflow (staff only) |
| DELETE | `/claims/{id}`                    | Delete a claim                 |

**Claim types:** `MEDICAL` · `AUTO` · `HOME` · `LIFE`

**Claim statuses:** `SUBMITTED` · `UNDER_REVIEW` · `APPROVED` · `REJECTED` · `PAID`

**Workflow:**

```
SUBMITTED ──> UNDER_REVIEW ──> APPROVED ──> PAID
    │               │
    └──> REJECTED <─┘          (REJECTED and PAID are final)
```

- Any other move returns `400`, for example "A submitted claim can't be moved to approved."
- A rejection needs a `note` with the reason. Approvals can have one too.
- Approving or rejecting records `decidedByName`, `decidedAt` and `decisionNote` on the claim.
- Every step (including the original submission) is stored as a `ClaimEvent`. `GET /claims/{id}` returns them as `history`, and every claim response includes `nextStatuses` so a front end knows which buttons to show.
- A claim can only be filed on one of the client's own, active policies.

---

### Policy Loans

> A loan a client can take against the accumulated cash value of their life insurance policy. No credit check required - the policy itself is the collateral.

| Method | Endpoint                        | Description          |
|--------|---------------------------------|----------------------|
| GET    | `/loans`                        | Get all policy loans |
| GET    | `/loans/{id}`                   | Get a single loan    |
| GET    | `/loans/client/{clientId}`      | Get loans for a client|
| GET    | `/loans/status/{status}`        | Filter by status     |
| POST   | `/loans`                        | Create a policy loan |
| PATCH  | `/loans/{id}/status?status=`    | Update loan status   |
| DELETE | `/loans/{id}`                   | Delete a loan        |

**Loan statuses:** `ACTIVE` · `REPAID` · `DEFAULTED`

---

### Transaction

> Financial movements linked to a client - deposits, withdrawals, and transfers. Transfer transactions can reference a destination client for inter-client transfers.

| Method | Endpoint                              | Description                    |
|--------|---------------------------------------|--------------------------------|
| GET    | `/transactions`                       | Get all transactions           |
| GET    | `/transactions/{id}`                  | Get a single transaction       |
| GET    | `/transactions/client/{clientId}`     | Get transactions for a client  |
| GET    | `/transactions/type/{type}`           | Filter by type                 |
| GET    | `/transactions/status/{status}`       | Filter by status               |
| POST   | `/transactions`                       | Create a new transaction       |
| PATCH  | `/transactions/{id}/status?status=`   | Update transaction status      |
| DELETE | `/transactions/{id}`                  | Delete a transaction           |

**Transaction types:** `DEPOSIT` · `WITHDRAWAL` · `TRANSFER`

**Transaction statuses:** `PENDING` · `COMPLETED` · `FAILED` · `REVERSED`

**Example transfer:**
```json
POST /api/v1/transactions
{
  "clientId": 1,
  "toClientId": 2,
  "amount": 250.00,
  "type": "TRANSFER",
  "description": "Rent payment to Jane"
}
```

---

### Rewards

> A loyalty program that rewards clients for on-time premium payments and engagement. Points are tracked per client and can be redeemed.

| Method | Endpoint                                | Description                        |
|--------|-----------------------------------------|------------------------------------|
| GET    | `/rewards`                              | Get all reward records             |
| GET    | `/rewards/{id}`                         | Get a single reward record         |
| GET    | `/rewards/client/{clientId}`            | Get all rewards for a client       |
| GET    | `/rewards/client/{clientId}/points`     | Get total active points for client |
| GET    | `/rewards/type/{type}`                  | Filter rewards by type             |
| POST   | `/rewards`                              | Award points to a client           |
| PATCH  | `/rewards/{id}/status?status=`          | Update reward status               |
| DELETE | `/rewards/{id}`                         | Delete a reward record             |

**Reward types:** `EARNED` · `REDEEMED`

**Reward statuses:** `ACTIVE` · `EXPIRED` · `USED`

---

## Data Relationships

```
User (auth)
    ↓ authenticates via JWT
Client
    ├── has many → Policy
    │                 ├── has many → Payment
    │                 ├── has many → Claim
    │                 ├── has many → Beneficiary
    │                 └── has many → Advanced (Policy Loans)
    ├── has many → Account
    ├── has many → Transaction (fromClient / toClient)
    └── has many → Reward
```

---

## Endpoint Flow Examples

### Flow 1: New Client Gets Life Insurance
```
1. POST /api/v1/auth/register         → Create user account, receive JWT
2. POST /api/v1/clients               → Register John Smith as policyholder
3. POST /api/v1/policies              → Create Life Insurance policy for John
4. POST /api/v1/beneficiaries         → Add Jane Smith as 100% beneficiary
5. POST /api/v1/payments              → Record first monthly premium ($120)
6. PATCH /api/v1/payments/1/status    → status=COMPLETED (payment cleared)
7. POST /api/v1/rewards               → Award 100 points for on-time payment
```

### Flow 2: Payment Fails
```
1. POST /api/v1/payments              → Record monthly premium attempt
2. PATCH /api/v1/payments/2/status    → status=FAILED (insufficient funds)
3. PATCH /api/v1/clients/1/status     → status=SUSPENDED
4. POST /api/v1/payments              → Client retries payment
5. PATCH /api/v1/payments/3/status    → status=COMPLETED (success)
6. PATCH /api/v1/clients/1/status     → status=ACTIVE (restored)
```

### Flow 3: Client Files a Claim, Staff Decide
```
1. POST /api/v1/auth/demo/customer    → Sign in as John (customer)
2. POST /api/v1/claims                → John submits a home claim ($3,200)
3. POST /api/v1/auth/demo/staff       → Sign in as Morgan Lee (adjuster)
4. PATCH /api/v1/claims/1/status      → status=UNDER_REVIEW
5. PATCH /api/v1/claims/1/status      → status=APPROVED&note=Invoice verified
6. PATCH /api/v1/claims/1/status      → status=PAID
7. GET  /api/v1/claims/1 (as John)    → Sees the decision, note and full history
```

### Flow 4: Client Takes a Policy Loan
```
1. POST /api/v1/loans                 → John requests $5,000 against policy
2. PATCH /api/v1/loans/1/status       → status=ACTIVE (loan disbursed)
3. PATCH /api/v1/loans/1/status       → status=REPAID (loan paid back)
```

### Flow 5: Account & Transactions
```
1. POST /api/v1/accounts              → Open a savings account for John
2. PATCH /api/v1/accounts/1/deposit   → ?amount=1000 (John deposits $1,000)
3. PATCH /api/v1/accounts/1/deposit   → ?amount=500  (John deposits $500)
4. PATCH /api/v1/accounts/1/withdraw  → ?amount=200  (John withdraws $200)
5. POST /api/v1/transactions          → TRANSFER $250 from John to Jane
6. GET  /api/v1/transactions/client/1 → View John's full transaction history
```

---

## Seed Data

The API auto-inserts sample data on every startup via `data.sql` (idempotent - safe to restart without duplicating rows).

**Demo accounts** - signed in with one click, no password (password login is impossible for them), and they can't delete anything:

| Sign in with                    | Name       | Role            | Sees |
|---------------------------------|------------|-----------------|------|
| `POST /api/v1/auth/demo/customer` | John Smith | USER (customer) | John's own client, policies, beneficiaries and claims |
| `POST /api/v1/auth/demo/staff`    | Morgan Lee | ADMIN (adjuster) | Every client, and the claims queue |

Real staff (`ADMIN`) accounts are never seeded. Create one by registering and then setting `role = 'ADMIN'` in the database.

| Client        | Email             | Status |
|---------------|-------------------|--------|
| John Smith    | john@email.com    | ACTIVE |
| Jane Doe      | jane@email.com    | ACTIVE |
| Michael Brown | michael@email.com | ACTIVE |

| Policy  | Type   | Client  | Coverage  | Premium | Status  |
|---------|--------|---------|-----------|---------|---------|
| POL-001 | LIFE   | John    | $500,000  | $120/mo | ACTIVE  |
| POL-002 | HEALTH | Jane    | $100,000  | $85/mo  | ACTIVE  |
| POL-003 | AUTO   | Michael | $50,000   | $210/mo | EXPIRED |
| POL-004 | HOME   | John    | $750,000  | $175/mo | ACTIVE  |

John's life policy (POL-001) has two beneficiaries, Jane Smith 70% and Ava Smith 30%, and his home policy (POL-004) has one `SUBMITTED` claim waiting in the staff queue. Both policies have their last two monthly premiums recorded as paid, and John has 100 reward points.

---

## Deployment

The API runs on Azure App Service (`priscillatrust-api`), deployed from `main` by the GitHub Actions workflow. App settings:

| Setting | Value |
|---------|-------|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL connection |
| `JWT_SECRET`, `JWT_EXPIRATION` | Token signing |
| `ALLOWED_ORIGINS` | Front-end origins, comma-separated, e.g. `https://priscytrust.com,https://www.priscytrust.com` |
| `DEMO_ENABLED` | `true` to allow the one-click demo sign-in |

---

## Author

**Elusiyan Mathew Eluwole**  
A personal project built to practice backend architecture, JWT authentication, and secure access-control design in a realistic, insurance-domain data model.

---

*Priscy Trust Insurance - a fictional insurance, wealth management, and financial services platform, built for learning and portfolio purposes.*
