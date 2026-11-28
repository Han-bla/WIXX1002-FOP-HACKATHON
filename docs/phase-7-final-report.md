# Campus Errand Hub — Phase 7 final report

This document is the competition handover index for the completed React + Spring Boot application.

| Deliverable | Location |
|---|---|
| Test cases and executed results | `docs/phase-7-test-results.md` |
| Compliance checklist | `docs/phase-7-compliance-checklist.md` |
| API contract | `docs/phase-4-api.md`, `docs/phase-5-smart-errand-assistant.md` |
| Text file formats | `docs/phase-3-file-formats.md` |
| Earlier UML (domain model) | `docs/phase-2-uml.md` |
| Frontend guide | `frontend/README.md` |
| Reproducible HTTP tests | `docs/phase-7-http-tests.ps1`, `docs/phase-7-persistence-check.ps1` |

---

## 1. Project folder structure

Generated files (`node_modules`, `target`, `dist`, logs) are omitted for clarity.

```text
campus-errand-hub/
├── README.md
├── backend/
│   ├── .gitattributes
│   ├── .gitignore
│   ├── .mvn/wrapper/maven-wrapper.properties
│   ├── HELP.md
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── pom.xml
│   ├── data/                         # default text-file persistence
│   │   ├── users.txt / users.txt.bak
│   │   ├── services.txt / services.txt.bak
│   │   ├── bookings.txt / bookings.txt.bak
│   │   ├── errands.txt / errands.txt.bak
│   │   └── reviews.txt / reviews.txt.bak
│   └── src/
│       ├── main/
│       │   ├── java/com/campus/errandhub/
│       │   │   ├── CampusErrandHubApplication.java
│       │   │   ├── config/WebConfig.java
│       │   │   ├── controller/        Auth, Booking, Errand, Health, Service
│       │   │   ├── demo/              Phase 2/3/5 console demos
│       │   │   ├── dto/               auth, booking, common, errand, error, service, user
│       │   │   ├── exception/         13 custom exceptions + GlobalExceptionHandler
│       │   │   ├── manager/           Booking, Errand, Review, Service, User
│       │   │   ├── model/             User hierarchy, Booking, ServiceListing, enums, CampusMap, ErrandPlan
│       │   │   ├── security/          Session, SessionManager
│       │   │   ├── service/           Authentication, Booking, ServiceCatalog, SmartErrandAssistant, ErrandTextInterpreter
│       │   │   ├── storage/           DataLoader, FileManager
│       │   │   └── util/              PasswordHasher, Validation
│       │   └── resources/application.properties
│       └── test/java/com/campus/errandhub/
│           ├── controller/            Health + Phase 4/5 API integration
│           ├── manager/               Manager unit tests
│           ├── model/                 CampusMap + ErrandPlan tests
│           ├── service/               Service-layer unit tests
│           ├── storage/               FileManagerPersistenceTest
│           └── util/                  PasswordHasherTest
├── docs/
│   ├── phase-2-uml.md
│   ├── phase-3-file-formats.md
│   ├── phase-4-api.md
│   ├── phase-4-postman.md
│   ├── phase-4-postman-collection.json
│   ├── phase-5-smart-errand-assistant.md
│   ├── phase-5-postman.md
│   ├── phase-5-postman-collection.json
│   ├── phase-7-http-tests.ps1
│   ├── phase-7-persistence-check.ps1
│   ├── phase-7-test-results.md
│   ├── phase-7-compliance-checklist.md
│   └── phase-7-final-report.md
└── frontend/
    ├── .env.example
    ├── .gitignore
    ├── README.md
    ├── index.html
    ├── package.json
    ├── package-lock.json
    ├── vite.config.js
    └── src/
        ├── App.jsx, main.jsx
        ├── api/                       auth, bookings, client, errands, services
        ├── components/                layout, cards, modals, forms, guards, loaders
        ├── context/                   AuthContext, ToastContext
        ├── pages/                     Landing, Login, Register, Marketplace, Details,
        │                              Student dashboards/bookings/assistant, Vendor dashboard, 404
        ├── styles/                    global.css, components.css, pages.css
        └── utils/                     constants, format, navigation
```

---

## 2. System architecture

```mermaid
flowchart LR
    subgraph Browser["React 19 + Vite SPA (port 5173)"]
        UI["Pages and components"]
        API["api/client.js<br/>Bearer token · JSON · ApiError"]
        AUTH["localStorage<br/>campus-errand-hub.auth"]
        UI --> API
        API --> AUTH
    end

    subgraph Server["Spring Boot 4.2.0 (port 8080)"]
        CTRL["Controllers<br/>Auth · Service · Booking · Errand · Health"]
        SEC["AuthenticationService<br/>SessionManager · PasswordHasher"]
        SVC["Services<br/>ServiceCatalog · Booking · SmartErrandAssistant"]
        MGR["Managers<br/>User · Service · Booking · Errand · Review"]
        ERR["GlobalExceptionHandler<br/>uniform JSON errors"]
        LOAD["DataLoader<br/>@PostConstruct"]
        FM["FileManager<br/>safe write + .bak"]
        CTRL --> SEC
        CTRL --> SVC
        CTRL --> ERR
        SVC --> MGR
        SVC --> SEC
        MGR --> FM
        LOAD --> MGR
    end

    FILES[("Text files<br/>users · services · bookings<br/>errands · reviews")]

    API -- "HTTP/JSON + CORS" --> CTRL
    FM <--> FILES
```

### Request examples

- **Booking:** `ServiceDetailsPage → POST /api/bookings → BookingController → BookingService → BookingManager → FileManager → bookings.txt`. The browser sends only service id, date, time and notes; the student id comes from the token and the price comes from the listing.
- **Assistant:** `AssistantPage → POST /api/errands/plan → ErrandController → AuthenticationService → SmartErrandAssistant → ServiceManager / CampusMap / ErrandPlan → JSON plan`. No file is written.
- **Startup:** `CampusErrandHubApplication → DataLoader → FileManager.load*() → addLoaded*() → managers ready`.

---

## 3. UML class diagram

```mermaid
classDiagram
    class User {
        <<abstract>>
        +int id
        +String username
        +String fullName
        +String email
        +String phone
        +String passwordHash
        +String passwordSalt
        +boolean active
        +getRole()* String
        +displayProfile()* String
    }
    class Student {
        +String studentNumber
        +getRole() String
        +displayProfile() String
    }
    class Vendor {
        +String businessName
        +String businessLocation
        +boolean approved
        +getRole() String
        +displayProfile() String
    }
    class Admin {
        +String department
        +getRole() String
        +displayProfile() String
    }
    User <|-- Student
    User <|-- Vendor
    User <|-- Admin

    class ServiceListing {
        +int id
        +int vendorId
        +String title
        +String category
        +double price
        +String location
        +String openTime
        +String closeTime
        +int durationMinutes
        +boolean available
        +isOpenAt(String time) boolean
    }
    class Booking {
        +int id
        +int studentId
        +int serviceId
        +int vendorId
        +String scheduledDate
        +String scheduledTime
        +String notes
        +BookingStatus status
        +double totalPrice
        +changeStatus(BookingStatus next) void
    }
    class Review {
        +int id
        +int bookingId
        +int rating
        +String comment
    }
    class Errand {
        +int id
        +int studentId
        +String title
        +ErrandPriority priority
        +String location
        +int durationMinutes
    }
    class ErrandPlan {
        +int studentId
        +String deadline
        +PlannedStop[] stops
        +int stopCount
        +boolean feasible
        +addStop(PlannedStop stop) void
        +getTotalTravelMinutes() int
        +displayPlan() String
    }
    class PlannedStop {
        +int errandId
        +String startTime
        +int travelMinutes
        +int durationMinutes
    }
    ErrandPlan *-- PlannedStop

    class BookingStatus {
        <<enumeration>>
        PENDING
        ACCEPTED
        IN_PROGRESS
        READY_FOR_COLLECTION
        COMPLETED
        REJECTED
        CANCELLED
        +canTransitionTo(BookingStatus next) boolean
    }
    class ErrandPriority {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
        URGENT
    }
    class ServiceCategory {
        <<enumeration>>
        PRINTING
        LAUNDRY
        PARCEL
        ESSENTIALS
        DELIVERY
        OTHER
    }
    Booking --> BookingStatus
    Errand --> ErrandPriority
    ServiceListing --> ServiceCategory

    class CampusMap {
        <<final utility>>
        +String[] LOCATIONS
        +int[][] TRAVEL_MINUTES
        +minutesBetween(String a, String b) int
    }

    class UserManager {
        +User[] users
        +int userCount
        +int nextUserId
    }
    class ServiceManager {
        +ServiceListing[] services
        +int serviceCount
    }
    class BookingManager {
        +Booking[] bookings
        +int bookingCount
    }
    class ErrandManager {
        +Errand[] errands
        +int errandCount
    }
    class ReviewManager {
        +Review[] reviews
        +int reviewCount
    }
    UserManager o-- User
    ServiceManager o-- ServiceListing
    BookingManager o-- Booking
    ErrandManager o-- Errand
    ReviewManager o-- Review

    class Session {
        +String token
        +int userId
        +long expiresAt
    }
    class SessionManager {
        +Session[] sessions
        +int sessionCount
    }
    SessionManager o-- Session

    class FileManager {
        +loadUsers() User[]
        +saveUsers(User[] users) void
        +loadServices() ServiceListing[]
        +saveServices(ServiceListing[] services) void
        +loadBookings() Booking[]
        +saveBookings(Booking[] bookings) void
    }
    class DataLoader {
        +loadAll() void
    }
    DataLoader --> FileManager
    DataLoader --> UserManager
    DataLoader --> ServiceManager
    DataLoader --> BookingManager

    class AuthenticationService {
        +register(RegisterRequest r) AuthResponse
        +login(LoginRequest r) AuthResponse
        +authenticate(String header) User
    }
    class ServiceCatalogService {
        +create(User vendor, CreateServiceRequest r) ServiceResponse
        +search(String keyword, String category) ServiceListResponse
    }
    class BookingService {
        +create(User student, CreateBookingRequest r) BookingResponse
        +updateStatus(User caller, int id, String status) BookingResponse
    }
    class SmartErrandAssistant {
        +plan(User student, ErrandPlanRequest r) ErrandPlanResponse
    }
    AuthenticationService --> UserManager
    AuthenticationService --> SessionManager
    ServiceCatalogService --> ServiceManager
    BookingService --> BookingManager
    BookingService --> ServiceManager
    SmartErrandAssistant --> ServiceManager
    SmartErrandAssistant --> CampusMap

    class CampusHubException {
        <<abstract>>
    }
    CampusHubException <|-- InvalidDataException
    CampusHubException <|-- AuthenticationRequiredException
    CampusHubException <|-- AccessDeniedException
    CampusHubException <|-- ServiceNotFoundException
    CampusHubException <|-- BookingNotFoundException
    CampusHubException <|-- ServiceUnavailableException
    CampusHubException <|-- UserAlreadyExistsException
```

Associations between domain objects are stored as integer IDs, not Java object references, so arrays remain the only storage structure.

---

## 4. API documentation

Full request/response schemas, validation rules and status codes are in `docs/phase-4-api.md` and `docs/phase-5-smart-errand-assistant.md`. Postman collections are provided for both phases.

| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | public | Register STUDENT or VENDOR; returns a Bearer token |
| POST | `/api/auth/login` | public | Login by username or email |
| GET | `/api/auth/me` | Bearer | Validate token and return current user |
| POST | `/api/auth/logout` | Bearer | Invalidate the in-memory session |
| GET | `/api/services` | public | Search/filter listings |
| GET | `/api/services/{id}` | public | Listing detail |
| GET | `/api/services/{id}/availability?time=HH:mm` | public | Check availability and opening hours |
| POST | `/api/services` | VENDOR | Create listing |
| PUT | `/api/services/{id}` | owner/ADMIN | Replace listing fields |
| DELETE | `/api/services/{id}` | owner/ADMIN | Soft delete; hard delete is ADMIN only |
| POST | `/api/bookings` | STUDENT | Create booking; server sets student and price |
| GET | `/api/bookings/student/{id}` | owner/ADMIN | Student bookings |
| GET | `/api/bookings/vendor/{id}` | owner/ADMIN | Vendor bookings |
| PATCH | `/api/bookings/{id}/status` | role/owner | Apply a legal status transition |
| POST | `/api/errands/plan` | STUDENT | Run the greedy Smart Errand Assistant |
| GET | `/api/health` | public | Health check |

Booking lifecycle:

```text
PENDING → ACCEPTED → IN_PROGRESS → READY_FOR_COLLECTION → COMPLETED
PENDING → REJECTED
PENDING/ACCEPTED → CANCELLED
COMPLETED / REJECTED / CANCELLED are final
```

---

## 5. Test results

Full cases and observed results: `docs/phase-7-test-results.md`.

Headline results:

- Backend: **119 tests, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS**.
- Live HTTP suite: **59/59 PASS**.
- Restart persistence: **9/9 PASS**.
- Frontend production build: **65 modules transformed, BUILD SUCCESS**.
- Browser audit: routes, buttons, validation, API error display, dashboards, assistant output and responsive layouts verified.

---

## 6. Compliance checklist

Full checklist with evidence: `docs/phase-7-compliance-checklist.md`.

Headline result: **compliant with no source changes required**.

- No Java Collections Framework classes in application or test code.
- Plain arrays and integer counters only.
- Text-file persistence only; no database, JPA, Hibernate ORM or Spring Data.
- Salted PBKDF2 password hashes only.
- Inheritance, polymorphism and custom exceptions genuinely used.
- All business logic in Java; React is presentation/transport only.

---

## 7. Setup and installation

### Prerequisites

- **JDK 17 or newer.** The project compiles to Java 17 bytecode; it was verified on JDK 25.
- **Node.js 20.19+ / 22.12+** (verified on Node 26.13.1). `npm.cmd` is used on Windows.
- No database installation is required.

### 7.1 Backend

Open a terminal in the project root:

```powershell
cd campus-errand-hub\backend
.\mvnw.cmd test
.\mvnw.cmd package -DskipTests
java -jar .\target\campus-errand-hub-0.0.1-SNAPSHOT.jar
```

The API listens on `http://localhost:8080`. Default text files are created in `backend/data/`.

To use another data directory:

```powershell
java -jar .\target\campus-errand-hub-0.0.1-SNAPSHOT.jar `
  --app.data-dir="C:\path\to\my\data"
```

Health check:

```powershell
curl.exe http://localhost:8080/api/health
```

### 7.2 Frontend

Open a second terminal:

```powershell
cd campus-errand-hub\frontend
npm.cmd install
npm.cmd run dev
```

Open `http://localhost:5173`. The port is fixed (`strictPort: true`).

If the backend is not on port 8080:

```powershell
copy .env.example .env.local
# edit VITE_API_BASE_URL in .env.local
```

CORS allows `localhost:5173`, `localhost:3000` and their `127.0.0.1` equivalents.

### 7.3 Production frontend bundle

```powershell
npm.cmd run build
npm.cmd run preview
```

The bundle is written to `frontend/dist/`.

### 7.4 Stopping and resetting

- Stop each server with `Ctrl+C` in its terminal.
- To reset demo data: stop the backend, delete `backend/data/*.txt` and `backend/data/*.bak`, then restart. Headers and empty files are recreated automatically.
- Restarting the backend logs out all browsers because sessions are intentionally in memory only; persisted users/services/bookings remain.

---

## 8. User guide

### Student

1. Choose **Student sign up** and complete the form. Password must be 8–64 characters with at least one letter and one digit.
2. Log in with username or email.
3. Open **Marketplace** and search by keyword, category, location or price.
4. Open a service, choose a future date/time inside opening hours and submit the booking.
5. Open **My bookings** to track status. You may cancel a `PENDING` or `ACCEPTED` booking.
6. Open **Smart Assistant**, use **Load example** or enter your own errands, then choose **Generate schedule**. Review feasibility, sequence, warnings and time breakdown. Planning does not create bookings.

### Vendor

1. Choose **Vendor sign up**. New vendors are approved automatically in this build.
2. Log in and open **Vendor dashboard**.
3. Use **New service** to add a listing. It goes live immediately.
4. In **My services**, toggle availability or deactivate a listing. Soft deletion preserves existing bookings.
5. In **Incoming bookings**, accept, start, mark ready and complete requests in the allowed order.

### Assistant interpretation

- `FEASIBLE` means the greedy plan finishes before the deadline.
- `INFEASIBLE` is still returned as a normal result with negative slack; it is advice, not an error.
- Per-stop warnings show preferred-time misses or provider duration differences.
- `Greedy heuristic` and `optimal: false` are shown deliberately: this is a transparent rule-based planner, not an optimal solver.

---

## 9. Hackathon demo script (about 5 minutes)

| Step | Action | Point to demonstrate |
|---:|---|---|
| 1 | Start backend and frontend; open `http://localhost:5173` | Two-process React + Spring Boot integration |
| 2 | Register a fresh student and a fresh vendor | Salted PBKDF2 stored in `users.txt`; no plaintext |
| 3 | Vendor creates a printing service | Java validates fields; listing appears in marketplace |
| 4 | Student searches `printing`, opens the service and books tomorrow at 09:00 | Server sets student id and price; browser sends no price |
| 5 | Vendor dashboard → Incoming bookings → Accept → In progress → Ready → Completed | Backend `nextStatuses` drives buttons; illegal jumps are rejected |
| 6 | Student opens Smart Assistant, loads the example and generates a plan | Java matches providers, travel time, opening hours and deadline |
| 7 | Open `backend/data/*.txt` in a text editor | Text-file persistence, `.bak` files, pipe-delimited records |
| 8 | Stop the backend and restart it; log in again | Users, services and bookings survive; sessions correctly do not |
| 9 | Try a duplicate registration and a wrong password | 409/401 JSON errors rendered as readable banners |
| 10 | Show `docs/phase-7-test-results.md` | 119 backend tests + 59 HTTP checks + 9 persistence checks + GUI audit |

Reset instructions are in §7.4 so the demo can be repeated from a clean state.

---

## 10. Limitations and future improvements

1. **Assistant is greedy, not globally optimal.** It is transparent and deterministic; a future version could implement exact search for small plans or a smarter heuristic.
2. **Sessions are in memory.** Restarting the backend signs everyone out. This is intentional and documented; persistent refresh tokens would be a future enhancement.
3. **No reviews or saved-errand REST endpoints.** `ReviewManager` and `ErrandManager` exist and persist data, but only demos/tests use them. The planner is read-only.
4. **Fixed-capacity arrays.** Managers have documented maximum sizes. A future version could add explicit capacity APIs or paging.
5. **Client-side validation gaps.** Browser registration forms do not enforce the letter+digit password pattern, booking errors are not mapped field-by-field, and the service form does not pre-check opening-hour order. Backend validation remains authoritative.
6. **Display-only revenue.** Vendor dashboard revenue is computed from completed booking totals already returned by the backend; no browser-side pricing decision is made.
7. **No pagination.** List endpoints return all matches within the fixed array capacity.
8. **No deployment configuration.** The project is a local competition demo; containerisation and production secrets management are out of scope.
9. **Framework warnings.** Hibernate Validator's array-container deprecation warning and Mockito's dynamic-agent warning are non-fatal and documented in the compliance checklist.
10. **No frontend unit tests.** The frontend was verified by production build and browser checks; adding component tests would be a useful next step.
