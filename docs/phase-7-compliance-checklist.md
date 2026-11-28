# Phase 7 — Competition compliance checklist

**Scope audited:** all Java sources under `backend/src/main/java` (**75 files**) and `backend/src/test/java` (**16 files**), plus React sources under `frontend/src`. Total Java files reviewed: **91**. The audit was read-only; no source changes were required.

**Overall verdict: COMPLIANT.** No application-code violation of the competition constraints was found.

---

## 1. Checklist

| # | Requirement | Status | Evidence |
|---:|---|---|---|
| 1 | No `ArrayList` | PASS | No import, declaration, instantiation or API call in any of the 91 Java files. |
| 2 | No `LinkedList` | PASS | No occurrence in application or test source. |
| 3 | No `HashMap` / `HashSet` | PASS | No occurrence; no hash-based collection storage. |
| 4 | No `List`, `Set`, `Map` interfaces | PASS | No `java.util.List/Set/Map` imports or bare type usages. The only `java.util` imports are `Locale` and `Base64`. |
| 5 | No other Java Collections Framework classes | PASS | No `Queue`, `Deque`, `Vector`, `Stack`, `TreeMap`, `TreeSet`, `Collections`, `Iterator`, streams or `Arrays.asList` in application code. |
| 6 | No unapproved collection storage | PASS | All managers use plain arrays plus separate integer counters. |
| 7 | Arrays + counters only | PASS | `User[] users`/`userCount`/`nextUserId`, `ServiceListing[] services`/`serviceCount`, `Booking[] bookings`/`bookingCount`, `Review[] reviews`, `Errand[] errands`, `Session[] sessions`, `PlannedStop[] stops`/`stopCount`. |
| 8 | No database / JPA / Hibernate ORM / Spring Data | PASS | `pom.xml` has only Web MVC, Validation and test starters. No persistence annotations, repositories, `DataSource`, JDBC or SQL in source. |
| 9 | Text-file persistence only | PASS | `FileManager` reads/writes `users.txt`, `services.txt`, `bookings.txt`, `errands.txt`, `reviews.txt`; `DataLoader` restores managers at startup. |
| 10 | Safe file writes | PASS | `.tmp` → `.bak` → atomic move with non-atomic fallback; corrupt records are logged and skipped. |
| 11 | Salted PBKDF2 password hashes only | PASS | `PasswordHasher`: `PBKDF2WithHmacSHA256`, 120,000 iterations, 256-bit key, 16-byte random salt, constant-time `MessageDigest.isEqual`. No plaintext password is written to disk. |
| 12 | Inheritance present | PASS | Abstract `User` extended by `Student`, `Vendor`, `Admin`; `CampusHubException` extended by 13 custom exceptions. |
| 13 | Polymorphism present and used | PASS | `User[]` holds all roles; `instanceof Student/Vendor/Admin` in `FileManager`, `UserResponse` and services; role subclasses override `getRole()` and `displayProfile()`. |
| 14 | Custom exceptions present and used | PASS | Business exceptions are thrown from services/managers and mapped centrally by `GlobalExceptionHandler` to 400/401/403/404/409/500 JSON responses. |
| 15 | Business logic in Java backend | PASS | Controllers are thin; registration, login, role checks, service CRUD rules, booking lifecycle, price assignment and errand scheduling live in Java services/managers. |
| 16 | React does not implement authoritative business logic | PASS | React sends only raw inputs and renders backend JSON. Booking actions use backend `nextStatuses`; prices come from `BookingResponse.totalPrice`; assistant output comes from `POST /api/errands/plan`. |
| 17 | No fake data for functional features | PASS | Dashboards and marketplace use live API data. The only static plan on the landing page is explicitly labelled "Example plan". |
| 18 | Spring Boot compatibility | PASS | Boot 4.2.0 parent, Java 17 bytecode target, `spring-boot-starter-webmvc`, Jakarta Validation annotations, Boot 4 Web MVC test packages. Application compiles, tests and runs. |
| 19 | No-collections rule compatible with Spring | PASS | Arrays are used in DTOs and request bodies; Jackson binds JSON arrays to Java arrays without introducing collection types in application source. |
| 20 | No source changes needed | PASS | The audit found no violation to fix. |

---

## 2. Details and evidence

### 2.1 Collection-word scan

Grep hits for words such as `list`, `set` and `map` are confined to comments and documentation, for example:

- `SessionManager.java` — comment explaining sessions are in-memory only.
- `UserManager.java` — comment describing the array-backed store.
- `ApiErrorResponse.java` / `FieldErrorResponse.java` — comments describing response fields.
- `CampusMap.java` — comment describing the travel matrix.
- `SmartErrandAssistant.java` — comment explaining the greedy algorithm.

These are descriptive text, not collection usage.

`GlobalExceptionHandler.java` calls `ex.getBindingResult().getFieldError()` (singular) and copies the first field error into a plain `FieldErrorResponse[]`. It does not call `getFieldErrors()` or store a framework `List`.

Framework internals inside Spring, Jackson and Hibernate Validator may use collections. That is outside the application source and is unavoidable when using Spring Boot; the competition rule is satisfied by this project's own code.

### 2.2 Array-backed managers

| Manager | Storage | Counter(s) |
|---|---|---|
| `UserManager` | `User[] users` | `userCount`, `nextUserId` |
| `ServiceManager` | `ServiceListing[] services` | `serviceCount`, `nextServiceId` |
| `BookingManager` | `Booking[] bookings` | `bookingCount`, `nextBookingId` |
| `ReviewManager` | `Review[] reviews` | `reviewCount`, `nextReviewId` |
| `ErrandManager` | `Errand[] errands` | `errandCount`, `nextErrandId` |
| `SessionManager` | `Session[] sessions` | `sessionCount` |

Capacity is checked manually before append; deletions compact the array in place. IDs are advanced with integer counters and are not reused after soft deletion.

Array-based DTOs include `ServiceListResponse.services`, `BookingListResponse.bookings`, `ErrandPlanResponse.stops/warnings/suggestions` and `ApiErrorResponse.fieldErrors`.

### 2.3 Inheritance and polymorphism examples

```text
User (abstract)
├── Student
├── Vendor
└── Admin

CampusHubException (extends RuntimeException)
├── AccessDeniedException
├── AuthenticationRequiredException
├── BookingNotFoundException
├── ErrandNotFoundException
├── ErrandPlanningException
├── FileStorageException
├── InvalidDataException
├── InvalidLoginException
├── ReviewNotFoundException
├── ServiceNotFoundException
├── ServiceUnavailableException
├── UserAlreadyExistsException
└── UserNotFoundException
```

Runtime dispatch is real, not decorative:

- `FileManager.saveUsers()` writes role-specific trailing fields using `instanceof`.
- `FileManager.parseUser()` constructs the correct subclass from the persisted role.
- `UserResponse.from(User)` fills role-specific public fields without exposing password data.
- `BookingService` and `ServiceCatalogService` check vendor approval via `Vendor`.

### 2.4 File persistence

`FileManager` owns all five text files. `DataLoader` calls `ensureDataFiles()` and the five `load*()` methods in a `@PostConstruct` method. Managers call `save*()` after mutations. No ORM, JDBC or database driver is present.

Format details are documented in `docs/phase-3-file-formats.md`, and live restart recovery was verified in `docs/phase-7-test-results.md` §5.

### 2.5 Business-logic boundary

React responsibilities:

- collect and submit form values;
- display JSON returned by the API;
- display backend `message` and `fieldErrors`;
- derive display-only counts/sorting/revenue from backend data.

Java responsibilities:

- registration/login, PBKDF2 hashing, session tokens and role checks;
- service validation, filtering, availability and ownership;
- booking validation, server-set price, duplicate rules and status transitions;
- greedy errand scheduling, travel matrix, provider matching and deadline feasibility.

This boundary was verified by source audit and by browser tests that observed real API calls and backend error messages.

---

## 3. Non-fatal compatibility notes

These were observed but do **not** violate the constraints and do **not** affect correctness:

1. **`HV000271: Using @Valid on a container ([Lcom.campus.errandhub.dto.errand.ErrandItemRequest;) is deprecated`**  
   Hibernate Validator emits this because the planner request uses a Java array (`ErrandItemRequest[]`) to satisfy the no-collections rule. Validation still runs correctly: the live suite verified missing errands, invalid duration and past-deadline cases all return HTTP 400. A future refinement could move to container-element constraints, but that is not required for this competition build.

2. **Mockito dynamic-agent warnings during tests**  
   Emitted by the JDK/Mockito combination; the suite still reports 119 tests with 0 failures and 0 errors.

3. **OneDrive file locking**  
   `FileManager` uses safe atomic replacement with a fallback. No lock-related failure occurred in Phase 7.

---

## 4. Compliance statement

Campus Errand Hub satisfies the stated competition constraints:

- collections: **arrays and integer counters only**;
- persistence: **plain UTF-8 text files only**;
- password storage: **salted PBKDF2-HMAC-SHA256 only**;
- object-oriented design: **inheritance and polymorphism genuinely used**;
- error handling: **custom exceptions with central HTTP mapping**;
- architecture: **all business rules in the Spring Boot backend**;
- frontend: **presentation and transport only**;
- framework: **Spring Boot 4.2.0 / Java 17 target, compiled, tested and running**.

No violation was found; no corrective source change was necessary.
