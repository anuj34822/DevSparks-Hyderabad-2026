# Legacy Netbanking — All Issues Resolution Plan

## Overview

This plan addresses all 10 open GitHub issues against the **legacy-netbanking** Struts 1.x / SQLite application.
The work is split into 9 focused sub-tasks ordered from foundational (security, DB infrastructure) to feature work, so each task builds safely on the previous.

All changes stay within the existing Struts 1.x / JSP / SQLite stack — no framework migration.

---

## Sub-Task 1 — Security: Hash Passwords (Issue #1)

**Intent**
Passwords are stored and compared as plain text. Replace with BCrypt hashing so credentials at rest are never reversible.

**Expected Outcomes**
- `pom.xml` includes a BCrypt dependency (e.g., `org.mindrot:jbcrypt:0.4`)
- `UserDAO.create()` hashes the password before INSERT
- `UserDAO.findByNameAndPassword()` fetches by username only, then verifies hash with BCrypt
- `seed.sql` (or `DatabaseInitializer`) inserts pre-hashed passwords for the seed users so the app starts in a valid state
- `AdminCreateUserAction` path also hashes passwords on user creation
- Existing plain-text login flow breaks cleanly with a wrong-password error, not a stack trace

**Todo List**
1. Add `org.mindrot:jbcrypt:0.4` to `pom.xml`
2. Add a `PasswordUtil` helper (`src/main/java/com/bank/util/PasswordUtil.java`) with `hash(plain)` and `verify(plain, hash)` wrappers
3. Update `UserDAO.findByNameAndPassword()` — query only by username, load the user, call `PasswordUtil.verify()`
4. Update `UserDAO.create()` — call `PasswordUtil.hash(password)` before INSERT
5. Re-hash seed passwords in `seed.sql` using bcrypt pre-computed strings (admin123, password1, password2)
6. Verify `AdminCreateUserAction` calls the updated `UserDAO.create()` — no additional change needed if it already delegates

**Relevant Context**
- `legacy-netbanking/src/main/java/com/bank/dao/UserDAO.java` — `findByNameAndPassword()` (line 17), `create()` (line 51)
- `legacy-netbanking/src/main/java/com/bank/actions/LoginAction.java` — delegates to `UserDAO` (line 38)
- `legacy-netbanking/src/main/java/com/bank/actions/AdminCreateUserAction.java`
- `legacy-netbanking/src/main/resources/sql/seed.sql`

**Status** — [ ] pending

---

## Sub-Task 2 — Security: CSRF Protection on Fund Transfer Form (Issue #2)

**Intent**
The `/transfer.do` POST form has no CSRF token. Add a synchroniser-token mechanism: generate a random token per session, embed it as a hidden field, and validate it on POST.

**Expected Outcomes**
- A request for `/transferForm.do` generates a CSRF token stored in the session and rendered as `<input type="hidden" name="csrfToken" ...>` in `transfer.jsp`
- `TransferAction` reads the submitted token, compares it to the session token, and returns an error if they do not match
- The token is single-use (regenerated after each successful transfer) to prevent replay

**Todo List**
1. Add a `CsrfUtil` helper (`src/main/java/com/bank/util/CsrfUtil.java`) with `generateToken(session)` and `validateToken(request, session)` methods using `java.security.SecureRandom` + Base64
2. Update `TransferFormAction` — call `CsrfUtil.generateToken(session)` and expose token in request attributes
3. Update `transfer.jsp` — render `<input type="hidden" name="csrfToken" value="${csrfToken}">` inside the form
4. Update `TransferForm` — add `csrfToken` field with getter/setter
5. Update `TransferAction.execute()` — call `CsrfUtil.validateToken(request, session)` as the first check; return `"failure"` with an error message if invalid
6. Add `csrfToken` to `struts-config.xml` form-bean properties if needed

**Relevant Context**
- `legacy-netbanking/src/main/java/com/bank/actions/TransferFormAction.java`
- `legacy-netbanking/src/main/java/com/bank/actions/TransferAction.java`
- `legacy-netbanking/src/main/java/com/bank/forms/TransferForm.java`
- `legacy-netbanking/src/main/webapp/transfer.jsp`
- `legacy-netbanking/src/main/webapp/WEB-INF/struts-config.xml`

**Status** — [ ] pending

---

## Sub-Task 3 — Enhancement: SQLite Connection Pool (Issue #3)

**Intent**
Every DAO call opens and closes a fresh `DriverManager` connection. Replace `DBUtil.getConnection()` with a small connection pool (Apache Commons DBCP2) to avoid connection-per-request overhead.

**Expected Outcomes**
- `pom.xml` includes `commons-dbcp2` dependency
- `DBUtil` initialises a `BasicDataSource` singleton on first access
- `DBUtil.getConnection()` now draws from the pool; `DBUtil.closeQuietly()` returns the connection to the pool
- All existing DAO code is unchanged (they already call `DBUtil.getConnection()`)

**Todo List**
1. Add `org.apache.commons:commons-dbcp2` (latest stable) to `pom.xml`
2. Rewrite `DBUtil.java` — replace the static `DriverManager.getConnection()` with a `BasicDataSource` singleton (`maxTotal=10`, `minIdle=2`, `testOnBorrow=true`)
3. Keep the `getDbPath()` private helper unchanged so the existing file-path logic still works
4. Smoke-test by confirming `DBUtil.getConnection()` returns a pooled connection wrapper

**Relevant Context**
- `legacy-netbanking/src/main/java/com/bank/util/DBUtil.java` — entire file
- All DAO files in `com/bank/dao/` use `DBUtil.getConnection()` — no changes needed there

**Status** — [ ] pending

---

## Sub-Task 4 — Enhancement: Fund Transfer in a Database Transaction (Issue #9)

**Intent**
The transfer deducts the sender's balance and credits the receiver in two separate `UPDATE` statements with no atomicity. If the second update fails, money is lost. Wrap both updates and the transaction record INSERT in a single JDBC transaction.

**Expected Outcomes**
- `AccountDAO.updateBalance()` accepts an optional `Connection` parameter (or a new overload) so callers can pass a shared connection
- `TransactionDAO.create()` similarly accepts a shared `Connection`
- `TransferAction` opens one `Connection`, disables auto-commit, executes all three statements, commits on success, rolls back on any exception
- No money is lost or double-spent on partial failure

**Todo List**
1. Add overloaded variants of `AccountDAO.updateBalance(Connection conn, int id, BigDecimal balance)` and `TransactionDAO.create(Connection conn, ...)` that accept an existing connection and do NOT close it
2. In `TransferAction`, replace the three DAO calls with a manual transaction block:
   - `conn = DBUtil.getConnection(); conn.setAutoCommit(false);`
   - call overloaded `updateBalance` and `create` with that conn
   - `conn.commit()` on success
   - `conn.rollback()` in catch, then rethrow/set error
   - `conn.close()` in finally
3. Keep the original no-arg DAO methods intact so other callers are unaffected

**Relevant Context**
- `legacy-netbanking/src/main/java/com/bank/actions/TransferAction.java` — lines 91–101
- `legacy-netbanking/src/main/java/com/bank/dao/AccountDAO.java` — `updateBalance()`
- `legacy-netbanking/src/main/java/com/bank/dao/TransactionDAO.java` — `create()`

**Status** — [ ] pending

---

## Sub-Task 5 — Enhancement: Pagination on Transaction History (Issue #4)

**Intent**
All transactions are fetched in a single query with no limit. Add server-side pagination: page number and page size via query parameters, SQL `LIMIT`/`OFFSET`, and prev/next navigation in the JSP.

**Expected Outcomes**
- `TransactionDAO` has a new `findByAccountId(int accountId, int offset, int limit)` that adds `LIMIT ? OFFSET ?` to the existing query
- `TransactionDAO` has a `countByAccountId(int accountId)` method for total-page calculation
- `TransactionHistoryAction` reads `page` (default 1) and `pageSize` (default 20) from request params, calculates offset, sets `transactions`, `currentPage`, `totalPages` as request attributes
- `transactionHistory.jsp` renders Previous/Next links (and optionally page numbers)

**Todo List**
1. Add `findByAccountId(int accountId, int offset, int limit)` to `TransactionDAO`
2. Add `countByAccountId(int accountId)` to `TransactionDAO`
3. Update `TransactionHistoryAction` to read `page` param, compute `offset = (page-1) * pageSize`, call paginated DAO methods, set pagination attributes on request
4. Update `transactionHistory.jsp` — add a pagination control bar below the table with Previous / Next links (and page X of Y label)

**Relevant Context**
- `legacy-netbanking/src/main/java/com/bank/dao/TransactionDAO.java` — `findByAccountId()` (lines 37–43)
- `legacy-netbanking/src/main/java/com/bank/actions/TransactionHistoryAction.java`
- `legacy-netbanking/src/main/webapp/transactionHistory.jsp`

**Status** — [ ] pending

---

## Sub-Task 6 — Enhancement: Audit Log for Security-Sensitive Events (Issue #6)

**Intent**
There is no record of security-sensitive actions (login, logout, failed login, transfer, admin user/account creation). Add an `AUDIT_LOG` table and write a record on each sensitive event.

**Expected Outcomes**
- New `AUDIT_LOG` table in `schema.sql`: `(id, event_type, user_id, description, ip_address, timestamp)`
- `AuditLogDAO` with a single `log(eventType, userId, description, ipAddress)` method
- Events logged: LOGIN_SUCCESS, LOGIN_FAILURE, LOGOUT, TRANSFER, ADMIN_CREATE_USER, ADMIN_CREATE_ACCOUNT
- A new admin page `/adminAuditLog.do` lists the most recent 100 audit entries (paginated)
- `struts-config.xml` wired for the new admin action

**Todo List**
1. Add `AUDIT_LOG` table to `schema.sql`
2. Add `AuditLog` model class and `AuditLogDAO.java` (`log()`, `findRecent(int limit)`)
3. Add audit calls in `LoginAction` (success + failure), `LogoutServlet`, `TransferAction` (success), `AdminCreateUserAction`, `AdminCreateAccountAction`
4. Create `AdminAuditLogAction.java` — fetches recent entries, puts in request, forwards to JSP
5. Create `admin/auditLog.jsp` — table of event_type, user_id, description, ip, timestamp
6. Add action mapping and forward in `struts-config.xml`
7. Add link from `admin/users.jsp` nav area to the audit log page

**Relevant Context**
- `legacy-netbanking/src/main/resources/sql/schema.sql`
- `legacy-netbanking/src/main/java/com/bank/actions/LoginAction.java`
- `legacy-netbanking/src/main/java/com/bank/servlets/LogoutServlet.java`
- `legacy-netbanking/src/main/java/com/bank/actions/TransferAction.java`
- `legacy-netbanking/src/main/webapp/WEB-INF/struts-config.xml`

**Status** — [ ] pending

---

## Sub-Task 7 — Feature: Email/SMS Notification After Fund Transfer (Issue #7)

**Intent**
Users receive no confirmation after a transfer completes. Send an email notification to the account holder after a successful fund transfer using JavaMail (SMTP). SMS is deferred (no carrier API is in scope).

**Expected Outcomes**
- `pom.xml` includes `javax.mail:mail:1.4.7` (or `jakarta.mail`)
- `EmailService.java` in `com.bank.util` wraps JavaMail SMTP; SMTP host/port/credentials configured via system properties or `web.xml` init params
- `TransferAction` calls `EmailService.sendTransferConfirmation(...)` after successful commit (fire-and-forget in a background thread to avoid blocking the HTTP response)
- A basic HTML email template with amount, to-account, and timestamp
- If SMTP is not configured, the service logs a warning and does nothing (graceful no-op)

**Todo List**
1. Add `javax.mail:mail:1.4.7` to `pom.xml`
2. Create `EmailService.java` — reads `mail.smtp.host`, `mail.smtp.port`, `mail.smtp.user`, `mail.smtp.password` from system properties; has `sendTransferConfirmation(String toEmail, BigDecimal amount, String toAccountNumber)` method
3. Extend `User` model (or `UserDAO`) to store/retrieve an email field — add `email VARCHAR(100)` column to `USERS` table migration and update seed data
4. Update `schema.sql` to add `email` column to USERS
5. Wire `TransferAction` to call `EmailService` in a fire-and-forget `new Thread(...).start()` after the DB commit
6. Document required system properties in a comment block in `EmailService.java`

**Relevant Context**
- `legacy-netbanking/src/main/java/com/bank/actions/TransferAction.java` — success block (lines 103–105)
- `legacy-netbanking/src/main/java/com/bank/dao/User.java`
- `legacy-netbanking/src/main/java/com/bank/dao/UserDAO.java`
- `legacy-netbanking/src/main/resources/sql/schema.sql`

**Status** — [ ] pending

---

## Sub-Task 8 — Feature: Export Account Statement as PDF (Issue #8)

**Intent**
Users should be able to download their transaction history as a PDF. Add a `/statementPdf.do` route that generates a PDF statement on-the-fly using iText (or Apache PDFBox) and streams it as a download.

**Expected Outcomes**
- `pom.xml` includes a PDF library (`com.itextpdf:itextpdf:5.5.13.3` or `org.apache.pdfbox:pdfbox:2.x`)
- New `StatementPdfAction.java` — fetches the user's transactions, builds a PDF with account info + transaction table, writes to `HttpServletResponse` output stream with `Content-Type: application/pdf`
- A "Download Statement" button/link added to `transactionHistory.jsp`
- Action mapped in `struts-config.xml`

**Todo List**
1. Add PDF library dependency to `pom.xml`
2. Create `StatementPdfAction.java` — authenticate session, load accounts + transactions, build PDF document, set response headers, stream bytes
3. Add `/statementPdf` action mapping in `struts-config.xml` (no forward needed — action writes directly to response)
4. Add "Download Statement (PDF)" link to `transactionHistory.jsp`

**Relevant Context**
- `legacy-netbanking/src/main/java/com/bank/dao/TransactionDAO.java` — `findByAccountId()`
- `legacy-netbanking/src/main/java/com/bank/dao/AccountDAO.java` — `findByUserId()`
- `legacy-netbanking/src/main/webapp/transactionHistory.jsp`
- `legacy-netbanking/src/main/webapp/WEB-INF/struts-config.xml`

**Status** — [ ] pending

---

## Sub-Task 9 — Feature: Admin Analytics Dashboard (Issue #5)

**Intent**
The admin area has only a user list and account list. Add an analytics dashboard showing key KPIs: total users, total accounts, total transaction volume, recent activity, and a simple bar chart rendered server-side (or with an inline SVG/JS chart).

**Expected Outcomes**
- New `AdminDashboardAction.java` — queries aggregate stats (user count, account count, total balance across all accounts, transaction count and volume in last 30 days)
- `admin/dashboard.jsp` — renders KPI cards and a simple chart (Chart.js CDN or inline SVG bars)
- `/adminDashboard.do` route added to `struts-config.xml`
- Link in the admin nav added from `admin/users.jsp`

**Todo List**
1. Add aggregate query methods to `UserDAO.count()`, `AccountDAO.totalBalance()`, and `TransactionDAO.countRecent(int days)` / `TransactionDAO.volumeRecent(int days)`
2. Create `AdminDashboardAction.java` — calls the aggregate methods, sets results as request attributes, forwards to JSP
3. Create `admin/dashboard.jsp` — 4 KPI cards (Total Users, Total Accounts, Total Balance, Transfers Last 30 Days) + a Chart.js bar chart of daily transfer volumes (last 7 days)
4. Add action mapping and forward in `struts-config.xml`
5. Add "Dashboard" nav link to the admin pages

**Relevant Context**
- `legacy-netbanking/src/main/java/com/bank/dao/UserDAO.java`, `AccountDAO.java`, `TransactionDAO.java`
- `legacy-netbanking/src/main/webapp/admin/users.jsp` — for nav link
- `legacy-netbanking/src/main/webapp/WEB-INF/struts-config.xml`

**Status** — [ ] pending

---

## Sub-Task 10 — Feature: Scheduled and Recurring Transfers (Issue #10)

**Intent**
Users can set up a recurring transfer (daily/weekly/monthly) that executes automatically. Implement this using a `java.util.Timer` (or `ScheduledExecutorService`) started at app init and a new `SCHEDULED_TRANSFERS` table.

**Expected Outcomes**
- New `SCHEDULED_TRANSFERS` table: `(id, from_account_id, to_account_number, amount, description, frequency ENUM, next_run TIMESTAMP, active BOOLEAN)`
- UI to create/cancel scheduled transfers for the logged-in user
- A `TransferScheduler` class started in `InitServlet` that checks due transfers every minute and executes them by reusing the transactional transfer logic
- Completed runs logged to `AUDIT_LOG` (from Sub-Task 6)
- Scheduled transfers listed on a new `/scheduledTransfers.do` page

**Todo List**
1. Add `SCHEDULED_TRANSFERS` table to `schema.sql`
2. Create `ScheduledTransfer` model and `ScheduledTransferDAO` — `create()`, `findByUserId()`, `findDue()`, `markExecuted(id, nextRun)`, `deactivate(id)`
3. Create `TransferScheduler.java` — uses `ScheduledExecutorService`, runs `executeDueTransfers()` every 60 seconds; each due transfer calls the same atomic JDBC-transaction logic from Sub-Task 4
4. Start `TransferScheduler` in `InitServlet.init()` and shut it down in `InitServlet.destroy()`
5. Create `ScheduledTransferFormAction.java` (GET) and `ScheduledTransferAction.java` (POST) for creating schedules
6. Create `scheduledTransfers.jsp` — list active schedules with a Cancel button; a form to add a new one
7. Create `CancelScheduledTransferAction.java` (POST) — deactivates a schedule owned by the logged-in user
8. Add all route mappings to `struts-config.xml`

**Relevant Context**
- `legacy-netbanking/src/main/java/com/bank/servlets/InitServlet.java` — startup hook
- `legacy-netbanking/src/main/java/com/bank/actions/TransferAction.java` — logic to reuse
- `legacy-netbanking/src/main/resources/sql/schema.sql`
- Sub-Task 4 (transactional transfer) must be complete before this task

**Status** — [ ] pending

---

## Execution Order

| Order | Sub-Task | Issues | Depends On |
|-------|----------|--------|------------|
| 1 | Password Hashing | #1 | — |
| 2 | CSRF Protection | #2 | — |
| 3 | Connection Pool | #3 | — |
| 4 | Transactional Transfer | #9 | Sub-Task 3 |
| 5 | Transaction Pagination | #4 | — |
| 6 | Audit Log | #6 | — |
| 7 | Email Notification | #7 | Sub-Task 4 |
| 8 | PDF Statement Export | #8 | Sub-Task 5 |
| 9 | Admin Dashboard | #5 | — |
| 10 | Scheduled Transfers | #10 | Sub-Tasks 4, 6 |
