# Phase 4 — Business Logic and REST API

Phase 4 turns the Phase 2/3 Java model into a usable backend. All rules stay in
Java; the React frontend will only send requests and display the JSON it gets
back.

---

## 1. What this phase adds

| Area | What works now |
| --- | --- |
| Authentication | Student and vendor registration, login by username or email, Bearer tokens, user identification, logout |
| Authorization | Role checks and ownership checks on every protected action |
| Services | Create, edit, soft delete, list, search by keyword, filter by category / price / location / vendor, details, availability check |
| Bookings | Create, student list, vendor list, accept, reject, start, ready for collection, complete, cancel where permitted |
| Validation | Backend field validation, duplicate email/username checks, password policy |
| Errors | One JSON error shape for 400 / 401 / 403 / 404 / 405 / 409 / 500 |
| Persistence | Existing `FileManager` text files, no database |

---

## 2. How to run

From `campus-errand-hub/backend`:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

The default port is **8080**. If another process already owns 8080, use:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
```

Production data is written to `backend/data/`. Automated tests use isolated
directories under `target/`, so they never touch your real demo data.

Health check:

```http
GET http://localhost:8080/api/health
```

```json
{
  "status": "UP",
  "application": "Campus Errand Hub",
  "apiVersion": "0.1.0",
  "timestamp": "2026-11-27T15:00:00Z",
  "javaVersion": "25.0.4.1"
}
```

---

## 3. Authentication and authorization

### 3.1 Token flow

1. `POST /api/auth/register` or `POST /api/auth/login` returns an `AuthResponse`.
2. The response contains a random `token` and the safe `user` profile.
3. The client sends the token on every protected request:

```http
Authorization: Bearer <token>
```

4. `GET /api/auth/me` confirms who the token belongs to.
5. `POST /api/auth/logout` destroys the session.

Tokens are kept in memory only (`SessionManager`), last **8 hours**, and are
never written to the text files. Restarting the server logs everyone out.

### 3.2 Roles

| Role | How it is created | Main abilities |
| --- | --- | --- |
| `STUDENT` | Public registration | Browse services, create bookings, view/cancel own bookings |
| `VENDOR` | Public registration | Create/edit/deactivate own services, view/advance bookings for own services |
| `ADMIN` | Not created by the public API (tests/seed code only) | View any bookings, edit/delete any service, hard-delete an unbooked service |

`ADMIN` self-registration is rejected with **400**. This prevents anyone from
granting themselves admin rights through the public form.

### 3.3 The backend never trusts client IDs or roles

- `POST /api/services` ignores any `vendorId` in the body; it uses the vendor id
  from the token.
- `POST /api/bookings` ignores any `studentId` or `totalPrice` in the body; it
  uses the student id from the token and the price from the service listing.
- A vendor may only edit/delete its own listings.
- A student may only view/cancel its own bookings.
- A vendor may only view/change bookings whose `vendorId` matches its own id.
- A student cannot accept/reject/complete a booking.
- The server re-checks every status transition even if the frontend shows a
  button.

---

## 4. Response shapes

### 4.1 Success wrappers

Lists are wrapped so the frontend gets a count without a top-level JSON array:

```json
{
  "count": 2,
  "services": [ ... ]
}
```

```json
{
  "count": 1,
  "bookings": [ ... ]
}
```

### 4.2 `UserResponse`

Password hash and salt are **never** included. Role-specific fields are `null`
for the other roles.

```json
{
  "id": 1,
  "role": "STUDENT",
  "username": "ali",
  "fullName": "Ali Rahman",
  "email": "ali@campus.edu",
  "phone": "0123456789",
  "active": true,
  "studentNumber": "A1001",
  "businessName": null,
  "businessLocation": null,
  "approved": null,
  "department": null
}
```

### 4.3 `AuthResponse`

```json
{
  "token": "8Yt...43-characters...",
  "tokenType": "Bearer",
  "expiresAt": "2026-11-28T07:30:00Z",
  "user": { ... UserResponse ... }
}
```

### 4.4 `ServiceResponse`

```json
{
  "id": 1,
  "vendorId": 2,
  "vendorName": "Campus Print",
  "title": "A4 Printing",
  "description": "Black and white A4 printing",
  "category": "PRINTING",
  "price": 8.0,
  "location": "Block A",
  "openTime": "08:00",
  "closeTime": "18:00",
  "openingHoursText": "08:00 - 18:00",
  "durationMinutes": 10,
  "available": true
}
```

### 4.5 `BookingResponse`

`nextStatuses` is a UI convenience computed for the **requesting** user. The
server still re-checks every move, so it is not an authorization decision.

```json
{
  "id": 1,
  "studentId": 1,
  "studentName": "Ali Rahman",
  "serviceId": 1,
  "serviceTitle": "A4 Printing",
  "vendorId": 2,
  "vendorName": "Campus Print",
  "scheduledDate": "2026-11-28",
  "scheduledTime": "10:00",
  "notes": "Print 40 pages",
  "status": "PENDING",
  "totalPrice": 8.0,
  "nextStatuses": ["CANCELLED"]
}
```

### 4.6 Error response

Every failure uses this shape:

```json
{
  "timestamp": "2026-11-27T15:21:27.549Z",
  "status": 409,
  "error": "Conflict",
  "message": "Email is already registered: ali@campus.edu.",
  "path": "/api/auth/register",
  "fieldErrors": []
}
```

Bean-validation failures add the first failing field:

```json
{
  "timestamp": "2026-11-27T15:21:27.549Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed.",
  "path": "/api/auth/register",
  "fieldErrors": [
    {
      "field": "email",
      "message": "email must be a valid address."
    }
  ]
}
```

### 4.7 HTTP status map

| Status | Meaning in this API |
| --- | --- |
| 200 | Successful read/update/status change |
| 201 | Registration or resource creation |
| 204 | Logout |
| 400 | Invalid field, bad JSON, bad query value, illegal status transition |
| 401 | Missing/expired token, wrong login |
| 403 | Wrong role or trying to touch another user's data |
| 404 | Service, booking or user not found |
| 405 | Wrong HTTP method |
| 409 | Duplicate email/username, unavailable service, hard-delete conflict |
| 500 | Unexpected server or file-storage failure |

---

## 5. Endpoint reference

Base URL: `http://localhost:8080`

### 5.1 `POST /api/auth/register`

Public. Creates a `STUDENT` or `VENDOR`, hashes the password with PBKDF2, saves
the user, and logs them in immediately.

Request:

```json
{
  "role": "STUDENT",
  "username": "ali",
  "password": "Student@123",
  "fullName": "Ali Rahman",
  "email": "ali@campus.edu",
  "phone": "0123456789",
  "studentNumber": "A1001"
}
```

Vendor request:

```json
{
  "role": "VENDOR",
  "username": "printshop",
  "password": "Vendor@123",
  "fullName": "Campus Print",
  "email": "print@campus.edu",
  "phone": "0199999999",
  "businessName": "Campus Print",
  "businessLocation": "Block A"
}
```

Rules:

- `username` 3–20 characters, letters, digits, `_` and `.`.
- `password` 8–64 characters, at least one letter and one digit.
- `STUDENT` requires `studentNumber`.
- `VENDOR` requires `businessName` and `businessLocation`.
- `ADMIN` is rejected.
- Email and username are unique (case-insensitive).
- New vendors are `approved = true` for this MVP.

Response **201**:

```json
{
  "token": "...",
  "tokenType": "Bearer",
  "expiresAt": "2026-11-28T07:30:00Z",
  "user": { ... }
}
```

Errors: **400** validation/role, **409** duplicate email/username.

---

### 5.2 `POST /api/auth/login`

Public. `identifier` may be a username **or** an email (case-insensitive).

```json
{
  "identifier": "ali@campus.edu",
  "password": "Student@123"
}
```

Response **200**: same `AuthResponse` shape.

Errors: **401** wrong password, unknown user, or inactive account. Unknown user
and wrong password deliberately return the same message.

---

### 5.3 `GET /api/auth/me`

Requires a Bearer token. Returns the current `UserResponse`.

Errors: **401** missing/invalid/expired token.

---

### 5.4 `POST /api/auth/logout`

Requires a Bearer token. Destroys the session.

Response **204** with no body. A later request with the same token gets **401**.

---

### 5.5 `GET /api/services`

Public. Every query parameter is optional.

| Parameter | Meaning |
| --- | --- |
| `keyword` | Case-insensitive match on title or description |
| `category` | `PRINTING`, `LAUNDRY`, `PARCEL`, `ESSENTIALS`, `DELIVERY`, `OTHER` |
| `location` | Case-insensitive substring match |
| `minPrice` | Inclusive minimum price (≥ 0) |
| `maxPrice` | Inclusive maximum price (≥ 0) |
| `availableOnly` | Default `true`; `false` also returns deactivated listings |
| `vendorId` | Only listings owned by that vendor |

Example:

```http
GET /api/services?keyword=print&category=PRINTING&minPrice=1&maxPrice=10&availableOnly=true
```

Response **200**:

```json
{
  "count": 1,
  "services": [
    {
      "id": 1,
      "vendorId": 2,
      "vendorName": "Campus Print",
      "title": "A4 Printing",
      "description": "Black and white A4 printing",
      "category": "PRINTING",
      "price": 8.0,
      "location": "Block A",
      "openTime": "08:00",
      "closeTime": "18:00",
      "openingHoursText": "08:00 - 18:00",
      "durationMinutes": 10,
      "available": true
    }
  ]
}
```

Errors: **400** unknown category, negative price, `minPrice > maxPrice`, or
`vendorId <= 0`.

---

### 5.6 `GET /api/services/{id}`

Public. Returns one `ServiceResponse`.

Errors: **404** service not found, **400** non-numeric id.

---

### 5.7 `GET /api/services/{id}/availability?time=HH:mm`

Public. `time` is optional; when omitted the server's current time is used.

```json
{
  "serviceId": 1,
  "available": true,
  "openAtRequestedTime": true,
  "requestedTime": "10:00",
  "openingHours": "08:00 - 18:00",
  "message": "This service is available at 10:00."
}
```

`available` is the vendor's on/off switch. `openAtRequestedTime` is the
opening-hours check. Both must be true before a booking can be created.

Errors: **404**, **400** invalid time.

---

### 5.8 `POST /api/services`

Requires **VENDOR**. The vendor id comes from the token.

```json
{
  "title": "A4 Printing",
  "description": "Black and white A4 printing",
  "category": "PRINTING",
  "price": 8.00,
  "location": "Block A",
  "openTime": "08:00",
  "closeTime": "18:00",
  "durationMinutes": 10
}
```

Response **201**: `ServiceResponse` with `vendorId` set from the token and
`available = true`.

Errors: **400** invalid fields, **401** no token, **403** not a vendor.

---

### 5.9 `PUT /api/services/{id}`

Requires **VENDOR owner** or **ADMIN**. PUT replaces the whole listing, so all
editable fields are required. `available` is optional; when omitted the current
value is kept.

```json
{
  "title": "Colour Printing",
  "description": "Colour A4 printing",
  "category": "PRINTING",
  "price": 9.50,
  "location": "Block A",
  "openTime": "08:00",
  "closeTime": "18:00",
  "durationMinutes": 10,
  "available": true
}
```

Response **200**: updated `ServiceResponse`.

Errors: **400**, **401**, **403** wrong vendor/role, **404**.

---

### 5.10 `DELETE /api/services/{id}`

Requires **VENDOR owner** or **ADMIN**.

Default behaviour is a **soft delete**: the listing is marked
`available = false` so booking history stays readable.

```json
{
  "message": "Service 1 was deactivated. Existing bookings are preserved."
}
```

`?hard=true` permanently removes the row, but:

- only an **ADMIN** may do it;
- the service must have **no bookings** (otherwise **409**).

Errors: **401**, **403**, **404**, **409**.

---

### 5.11 `POST /api/bookings`

Requires **STUDENT**. The student id and price are taken from the token and the
service listing; they are not accepted from the client.

```json
{
  "serviceId": 1,
  "scheduledDate": "2026-11-28",
  "scheduledTime": "10:00",
  "notes": "Print 40 pages"
}
```

Checks performed in Java:

1. Service exists and is available.
2. Vendor exists, is active and is approved.
3. Date is not in the past.
4. Time is not in the past when the date is today.
5. The whole service duration fits inside the opening hours.
6. The student has no other active booking for the same service/date/time.
7. `totalPrice = service.price`.

Response **201**:

```json
{
  "id": 1,
  "studentId": 1,
  "studentName": "Ali Rahman",
  "serviceId": 1,
  "serviceTitle": "A4 Printing",
  "vendorId": 2,
  "vendorName": "Campus Print",
  "scheduledDate": "2026-11-28",
  "scheduledTime": "10:00",
  "notes": "Print 40 pages",
  "status": "PENDING",
  "totalPrice": 8.0,
  "nextStatuses": ["CANCELLED"]
}
```

Errors: **400** past/duplicate/invalid data, **401**, **403** not a student,
**404** service missing, **409** service unavailable/outside hours.

---

### 5.12 `GET /api/bookings/student/{id}`

Requires **STUDENT owner** or **ADMIN**.

Response **200**:

```json
{
  "count": 1,
  "bookings": [ ... BookingResponse ... ]
}
```

Errors: **401**, **403** another student, **404** user missing.

---

### 5.13 `GET /api/bookings/vendor/{id}`

Requires **VENDOR owner** or **ADMIN**.

Response **200**: same `BookingListResponse` shape.

Errors: **401**, **403** another vendor, **404** user missing.

---

### 5.14 `PATCH /api/bookings/{id}/status`

Requires a Bearer token. The role and ownership decide **who** may ask; the
lifecycle table decides **whether** the move is legal.

```json
{
  "status": "ACCEPTED"
}
```

Accept = `ACCEPTED`, reject = `REJECTED`, cancel = `CANCELLED`.

Response **200**: updated `BookingResponse`, with `nextStatuses` recomputed for
the caller.

Errors: **400** unknown status or illegal transition, **401**, **403** wrong
role/owner, **404** booking missing.

---

## 6. Booking lifecycle

```
PENDING ──► ACCEPTED ──► IN_PROGRESS ──► READY_FOR_COLLECTION ──► COMPLETED
   │            │
   ├──► REJECTED│
   └──► CANCELLED ◄──┘
```

| From | To | Student owner | Vendor owner | Admin |
| --- | --- | --- | --- | --- |
| PENDING | ACCEPTED | No | Yes | Yes |
| PENDING | REJECTED | No | Yes | Yes |
| PENDING | CANCELLED | Yes | Yes | Yes |
| ACCEPTED | IN_PROGRESS | No | Yes | Yes |
| ACCEPTED | CANCELLED | Yes | Yes | Yes |
| IN_PROGRESS | READY_FOR_COLLECTION | No | Yes | Yes |
| READY_FOR_COLLECTION | COMPLETED | No | Yes | Yes |
| COMPLETED / REJECTED / CANCELLED | anything | No | No | No |

The table lives in `BookingStatus.canTransitionTo`; `Booking.changeStatus`
enforces it. `BookingService` adds the role/ownership check on top.

---

## 7. Validation and security notes

- Passwords are never stored in plain text. `PasswordHasher` uses
  PBKDF2-HMAC-SHA256, 120,000 iterations, a random 16-byte salt per user, and
  Base64 encoding.
- Login failures do not reveal whether the username/email exists.
- Every protected endpoint re-loads the user from `UserManager`; a token cannot
  claim a role that the stored user does not have.
- The `UserResponse` DTO never exposes `passwordHash` or `passwordSalt`.
- Bean validation runs on request DTOs; business validation runs in the service
  layer. Both are required, because a service can also be called directly by
  tests or future code.
- CORS is enabled for the React dev servers on ports 5173 and 3000.
- Tokens are random 256-bit values encoded with URL-safe Base64.

---

## 8. Files added or changed in Phase 4

### New — security and services

- `security/Session.java`
- `security/SessionManager.java`
- `service/AuthenticationService.java`
- `service/ServiceCatalogService.java`
- `service/BookingService.java`

### New — DTOs

- `dto/auth/RegisterRequest.java`, `LoginRequest.java`, `AuthResponse.java`
- `dto/user/UserResponse.java`
- `dto/service/CreateServiceRequest.java`, `UpdateServiceRequest.java`,
  `ServiceResponse.java`, `ServiceListResponse.java`, `AvailabilityResponse.java`
- `dto/booking/CreateBookingRequest.java`, `UpdateBookingStatusRequest.java`,
  `BookingResponse.java`, `BookingListResponse.java`
- `dto/common/MessageResponse.java`
- `dto/error/ApiErrorResponse.java`, `FieldErrorResponse.java`

### New — web layer

- `controller/AuthController.java`
- `controller/ServiceController.java`
- `controller/BookingController.java`
- `exception/AuthenticationRequiredException.java`
- `exception/AccessDeniedException.java`
- `exception/GlobalExceptionHandler.java`
- `config/WebConfig.java` (CORS)

### New — tests

- `service/AuthenticationServiceTest.java` (16 tests)
- `service/ServiceCatalogServiceTest.java` (12 tests)
- `service/BookingServiceTest.java` (15 tests)
- `controller/Phase4ApiIntegrationTest.java` (2 end-to-end tests)

### Changed

- `model/BookingStatus.java` — added `READY_FOR_COLLECTION` and its transitions.
- `util/Validation.java` — added `requirePassword`.
- `manager/UserManager.java` — `findByIdentifier`, `findByEmail`,
  `emailExists`, `usernameExists`.
- `manager/ServiceManager.java` — price/availability/vendor search overload,
  `findAvailable`, atomic `updateService`, `indexOf`.
- `manager/BookingManager.java` — `countByService`.
- Phase 2/3 demos and tests — updated for the new lifecycle step.
- `docs/phase-3-file-formats.md` — status list updated.

---

## 9. Verification

Run:

```powershell
.\mvnw.cmd test
```

Expected:

```
Tests run: 93, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The Phase 4 integration test starts the real Spring context with a temporary
data directory and drives the API through MockMvc: registration, duplicate
email, login, role checks, service CRUD, booking creation, the full status
flow, illegal transitions, soft delete, and logout.

A manual HTTP run on port 8081 with an isolated data directory passed
**35/35** checks, including role guards, illegal transitions, soft delete, and
logout.

For the manual HTTP run and Postman steps, see
[`phase-4-postman.md`](phase-4-postman.md).

---

## 10. What Phase 5 will build on

The React app can now:

- store the token from register/login;
- attach `Authorization: Bearer <token>` to protected calls;
- render `ServiceResponse` cards from `GET /api/services`;
- render `BookingResponse` lists with `status` and `nextStatuses`;
- show `message` / `fieldErrors` from failed calls.

No business rule needs to be duplicated in JavaScript.

---

## 11. Phase 5

Phase 5 adds the Smart Errand Assistant:

```http
POST /api/errands/plan
```

It accepts multiple errands and a deadline, matches marketplace providers,
calculates a greedy visiting order and returns warnings and deadline
feasibility. See
[`phase-5-smart-errand-assistant.md`](phase-5-smart-errand-assistant.md).
