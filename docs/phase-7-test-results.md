# Phase 7 — Test cases and verified results

**Rule applied:** a test is reported as PASS only when it was actually executed and its observed result was checked.

All times below are local machine time (`+08:00`) on **2026-11-28**.

---

## 1. Summary

| Test layer | Command / method | Executed result |
|---|---|---|
| Backend unit + integration suite | `.\mvnw.cmd test` | **119 tests, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS** |
| Backend executable jar | `.\mvnw.cmd package -DskipTests` | **BUILD SUCCESS** |
| Frontend production build | `npm.cmd run build` | **65 modules transformed, build completed in 4.25 s** |
| Live HTTP API suite | `phase-7-http-tests.ps1` against a running jar | **59 checks, 59 PASS, 0 FAIL** |
| Restart persistence suite | `phase-7-persistence-check.ps1` after a real stop/restart | **9 checks, 9 PASS, 0 FAIL** |
| GUI/browser audit | Chromium via in-app browser + iframe viewport simulation | Required pages, flows, errors, dashboards and responsive layouts verified |

Raw result files:

- `backend/target/phase7-final-backend-test.txt`
- `backend/target/phase7-final-backend-package.txt`
- `frontend/phase7-final-frontend-build.txt`
- `backend/target/phase7-http-results.txt`
- `backend/target/phase7-persistence-results.txt`

Reproducible scripts:

- `docs/phase-7-http-tests.ps1`
- `docs/phase-7-persistence-check.ps1`

> On this Windows machine PowerShell script execution is restricted, so the scripts were run with
> `powershell.exe -NoProfile -ExecutionPolicy Bypass -File "<script>"`.

---

## 2. Backend test suite

Command executed from `backend/`:

```powershell
.\mvnw.cmd test
```

Final verification run finished at **22:04:14 +08:00**:

```text
Tests run: 119, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Coverage by class (all executed):

| Test class | Tests |
|---|---:|
| `CampusErrandHubApplicationTests` | 1 |
| `controller/HealthControllerTest` | 1 |
| `controller/Phase4ApiIntegrationTest` | 2 |
| `controller/Phase5ApiIntegrationTest` | 3 |
| `manager/BookingManagerTest` | 7 |
| `manager/ReviewManagerTest` | 5 |
| `manager/ServiceManagerTest` | 7 |
| `manager/UserManagerTest` | 10 |
| `model/CampusMapTest` | 5 |
| `model/ErrandPlanTest` | 5 |
| `service/AuthenticationServiceTest` | 16 |
| `service/BookingServiceTest` | 15 |
| `service/ServiceCatalogServiceTest` | 12 |
| `service/SmartErrandAssistantTest` | 18 |
| `storage/FileManagerPersistenceTest` | 7 |
| `util/PasswordHasherTest` | 5 |
| **Total** | **119** |

Non-fatal log messages observed during the run:

- Mockito self-attaching / dynamic agent warnings from the JDK.
- One intentional corrupted-record line in `FileManagerPersistenceTest` (`record 2 skipped`), which is the test proving corrupt lines are ignored safely.

Neither affected the result.

---

## 3. Build verification

### Backend jar

```powershell
.\mvnw.cmd package -DskipTests
```

Result: **BUILD SUCCESS**. The executable jar was produced at:

```text
backend/target/campus-errand-hub-0.0.1-SNAPSHOT.jar
```

### Frontend production build

```powershell
npm.cmd run build
```

Result:

```text
✓ 65 modules transformed.
dist/index.html                   0.59 kB │ gzip:   0.35 kB
dist/assets/index-CbsUXC7s.css   51.93 kB │ gzip:  10.31 kB
dist/assets/index-BxchGGGW.js   384.17 kB │ gzip: 110.20 kB
✓ built in 4.25s
```

`npm.ps1` fails on this machine because of the execution policy; `npm.cmd` was used successfully.

---

## 4. Live HTTP API tests

Backend was started from a fresh isolated data directory:

```powershell
java -jar ".\target\campus-errand-hub-0.0.1-SNAPSHOT.jar" `
  --server.port=8080 `
  --app.data-dir="C:\Users\user\OneDrive\Documents\Default Project\campus-errand-hub\backend\target\phase7-http-data"
```

`GET /api/health` returned `200` before the suite ran.

Final harness run: **TOTAL 59 — PASS 59 — FAIL 0**.

| ID | Case | Expected | Actual | Result |
|---|---|---:|---:|---|
| A01 | Health endpoint | 200 | 200 | PASS |
| B01 | Valid student registration | 201 | 201 | PASS |
| B02 | Duplicate student registration | 409 | 409 | PASS |
| B03 | Invalid student registration | 400 | 400 | PASS |
| B04 | Student login by username | 200 | 200 | PASS |
| B05 | Student login by email | 200 | 200 | PASS |
| B06 | Invalid student login password | 401 | 401 | PASS |
| B07 | Unknown login identifier | 401 | 401 | PASS |
| B08 | Authenticated identity | 200 | 200 | PASS |
| B09 | Invalid Bearer token | 401 | 401 | PASS |
| C01 | Valid vendor registration | 201 | 201 | PASS |
| C02 | Duplicate vendor registration | 409 | 409 | PASS |
| C03 | Vendor login | 200 | 200 | PASS |
| C04 | Invalid vendor login | 401 | 401 | PASS |
| D01 | Create printing service | 201 | 201 | PASS |
| D02 | Create parcel service | 201 | 201 | PASS |
| D03 | Create essentials service | 201 | 201 | PASS |
| D04 | Create service without token | 401 | 401 | PASS |
| D05 | Invalid service price | 400 | 400 | PASS |
| D06 | Service keyword search | 200 | 200 | PASS |
| D07 | Service category filter | 200 | 200 | PASS |
| D08 | Service location filter | 200 | 200 | PASS |
| D09 | Service price range filter | 200 | 200 | PASS |
| D10 | Invalid category filter | 400 | 400 | PASS |
| D11 | Invalid price range filter | 400 | 400 | PASS |
| D12 | Service detail by id | 200 | 200 | PASS |
| D13 | Invalid service id detail | 404 | 404 | PASS |
| D14 | Service availability at open time | 200 | 200 | PASS |
| D15 | Invalid availability time | 400 | 400 | PASS |
| E01 | Valid errand schedule | 200 | 200 | PASS |
| E02 | Impossible deadline returns infeasible plan | 200 | 200 | PASS |
| E03 | Plan with missing errands | 400 | 400 | PASS |
| E04 | Plan with invalid errand duration | 400 | 400 | PASS |
| E05 | Plan with past deadline | 400 | 400 | PASS |
| E06 | Vendor cannot use student planner | 403 | 403 | PASS |
| F01 | Create booking | 201 | 201 | PASS |
| F02 | Create second booking for status flow | 201 | 201 | PASS |
| F03 | Booking with invalid service id | 404 | 404 | PASS |
| F04 | Booking with missing service id | 400 | 400 | PASS |
| F05 | Student booking list | 200 | 200 | PASS |
| F06 | Vendor booking list | 200 | 200 | PASS |
| F07 | Student cancels booking | 200 | 200 | PASS |
| F08 | Illegal pending to completed transition | 400 | 400 | PASS |
| F09 | Invalid booking id status update | 404 | 404 | PASS |
| F10 | Vendor accepts booking | 200 | 200 | PASS |
| F11 | Vendor starts booking | 200 | 200 | PASS |
| F12 | Vendor marks booking ready | 200 | 200 | PASS |
| F13 | Vendor completes booking | 200 | 200 | PASS |
| G01 | Edit service price | 200 | 200 | PASS |
| G02 | Invalid service edit | 400 | 400 | PASS |
| G03 | Mark service unavailable | 200 | 200 | PASS |
| G04 | Availability check on unavailable service | 200 | 200 | PASS |
| G05 | Booking unavailable service | 409 | 409 | PASS |
| G06 | Soft delete service | 200 | 200 | PASS |
| G07 | Available services after deletion | 200 | 200 | PASS |
| G08 | All services including inactive | 200 | 200 | PASS |
| H01 | Register logout test student | 201 | 201 | PASS |
| H02 | Logout | 204 | 204 | PASS |
| H03 | Token invalid after logout | 401 | 401 | PASS |

Notable observed bodies:

- `E01`: `feasible=true`, `stopCount=3`, `optimal=false`, completion `09:58`.
- `E02`: `feasible=false`, `slackMinutes=-61` — an impossible deadline returns a normal `200` plan, not an error.
- `F01`: server-set price `7.0`; the request contained no price or student id.
- `F08`: `Booking 2 cannot move from PENDING to COMPLETED.`
- `G04`: the availability endpoint reports `available=false` with HTTP `200`; booking creation for the same service correctly returns `409`.

The initial draft of the harness expected `409` for G04. It was corrected to the actual API contract (`200` + `available=false`) before the final passing run.

---

## 5. Persistence restart test

After the HTTP suite, the Spring Boot process was genuinely stopped, then restarted with the **same** `phase7-http-data` directory.

Startup log on restart:

```text
[DataLoader] Loaded 3 users, 3 services, 2 bookings, 0 errands, 0 reviews.
```

Text files were also read directly from disk and contained the expected records, for example:

```text
users.txt:    3 user records (PBKDF2 hash + salt, no plaintext passwords)
services.txt: 3 records; service 1 price 7.50; service 3 available=false
bookings.txt: 2 records; booking 1 CANCELLED; booking 2 COMPLETED
```

Final persistence check result: **TOTAL 9 — PASS 9 — FAIL 0**.

| ID | Case | Expected | Actual | Result |
|---|---|---:|---:|---|
| P01 | Backend restarted and healthy | 200 | 200 | PASS |
| P02 | Student account restored | 200 | 200 | PASS |
| P03 | Vendor account restored | 200 | 200 | PASS |
| P04 | All three services restored | 200 | 200 | PASS |
| P05 | Availability flag restored | 200 | 200 | PASS |
| P06 | Edited price restored | 200 | 200 | PASS |
| P07 | Student bookings and statuses restored | 200 | 200 | PASS |
| P08 | Vendor booking view restored | 200 | 200 | PASS |
| P09 | Assistant works with restored data | 200 | 200 | PASS |

Observed values included `count=3` services with `availableOnly=false`, `count=2` with `availableOnly=true`, price `7.5`, booking statuses `CANCELLED` and `COMPLETED`, and a feasible 3-stop plan.

Session tokens are intentionally **not** persisted: the browser was logged out after restart and had to log in again. This is expected and documented.

---

## 6. GUI / browser audit

Two methods were used:

1. **Runtime browser checks** in Chromium against the live backend and Vite dev server.
2. **Static source audit** of every route, page and button in `frontend/src`.

The runtime window was **912 px** wide. Responsive layouts were additionally exercised in same-origin iframes sized **390 px**, **768 px** and **1280 px**, so the real CSS media queries applied inside each iframe.

### 6.1 Runtime checks

| ID | Check | How it was verified | Result |
|---|---|---|---|
| G01 | Landing page loads live data | `/` showed 2 live services and 1 campus vendor from the API; no console errors | PASS |
| G02 | Invalid login shows API error | Wrong password produced HTTP 401 and banner `Invalid username/email or password.` | PASS |
| G03 | Valid student login | Redirected to `/student`; stored role `STUDENT` | PASS |
| G04 | Student dashboard is API-backed | After data settled: Active bookings 0, Completed 1, Live services 2, Campus vendors 1, 2 recommended service cards | PASS |
| G05 | Student bookings page | 2 booking cards rendered with statuses `COMPLETED` and `CANCELLED`; no illegal action buttons on closed bookings | PASS |
| G06 | Assistant button flow | `Load example` then `Generate schedule` called `POST /api/errands/plan` (200) and rendered a feasible 3-stop plan with travel/task/wait/total times, slack, warnings and a `Greedy heuristic` badge | PASS |
| G07 | Sign out | Backend logout returned 204; `localStorage` auth entry removed; redirected to login | PASS |
| G08 | Vendor login | Redirected to `/vendor`; stored role `VENDOR` | PASS |
| G09 | Vendor dashboard is API-backed | Showed `2/3` active services, 1 completed booking, 1 cancelled booking and display-only completed revenue `RM 8.00` | PASS |
| G10 | Vendor service actions | `My services` tab showed 3 real rows with availability labels; `New service` opened the create modal and `Cancel` closed it without data change | PASS |
| G11 | Vendor booking actions | `Incoming bookings` tab showed both real bookings and status filter counts | PASS |
| G12 | Registration HTML validation | Empty student form returned `checkValidity() = false` with 8 invalid fields and made no registration request | PASS |
| G13 | Backend validation error display | Duplicate student registration returned HTTP 409 and the banner `Username is already taken: phase7student.` | PASS |
| G14 | Responsive marketplace | At 390/768 px the mobile toggle was visible and desktop nav hidden; at 1280 px desktop nav was visible and toggle hidden; no horizontal overflow (`scrollWidth <= innerWidth`) | PASS |
| G15 | Responsive service/login/assistant at 390 px | All three pages rendered expected headings, hamburger navigation and no horizontal overflow | PASS |
| G16 | Final console check | No browser console errors after the final pass | PASS |

One expected 401 appeared in an earlier run when an in-flight protected request completed just after sign-out invalidated the token. The app handled it by clearing auth and redirecting; the final clean pass had zero console errors.

### 6.2 Static GUI audit

Verified from source (no dead actions found):

- Required routes: `/`, `/login`, `/register`, `/register/student`, `/register/vendor`, `/marketplace`, `/services/:id`, `/student`, `/student/bookings`, `/student/assistant`, `/vendor`, `*` 404.
- Protected routes redirect unauthenticated users to `/login?next=...` and wrong-role users to their role home.
- No `TODO`, `FIXME`, `coming soon`, `not implemented`, `href="#"`, `javascript:void`, `alert()` or placeholder console calls.
- All dashboards use API responses; no fake booking/service arrays.
- Booking action buttons come from backend `nextStatuses`, not browser lifecycle rules.
- Assistant renders feasibility, order, priorities, deadline warnings, per-stop warnings, suggestions, travel/task/wait/total times and `optimal: false`.
- Backend field errors are displayed via `ErrorBanner` and `fieldErrorFor`.
- Minor client-side UX gaps remain: browser password inputs do not enforce the "letter + digit" pattern, service booking errors are not mapped per field, and the service form does not pre-check `openTime < closeTime`. Backend validation is authoritative in all three cases.

---

## 7. What was deliberately not claimed

- No Lighthouse/performance score is claimed.
- No physical-device testing is claimed; responsive checks used real CSS media queries in sized browser frames.
- No frontend unit-test suite exists in the repository; only the production build and browser checks were run.
- No review or saved-errand API endpoint exists, so no GUI test claims one.
- The Smart Errand Assistant is a greedy heuristic; no claim of globally optimal routing is made.
