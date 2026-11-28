# Phase 4 — Postman Test Guide

This guide tests every Phase 4 endpoint with the Postman collection in
[`phase-4-postman-collection.json`](phase-4-postman-collection.json).

The collection creates its own student and vendor with a fresh numeric suffix
on each run, so it does not depend on the demo users already in `data/`.

---

## 1. Before you start

1. Start the backend from `campus-errand-hub/backend`:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   If port 8080 is busy, use 8081:

   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
   ```

2. Confirm the health endpoint in a browser or Postman:

   ```http
   GET http://localhost:8080/api/health
   ```

   Expected: **200** and `"status": "UP"`.

3. Open Postman → **Import** → choose
   `docs/phase-4-postman-collection.json`.

---

## 2. Configure the base URL

The collection variable `baseUrl` defaults to:

```
http://localhost:8080
```

If you started the server on 8081, open the collection → **Variables** and
change `baseUrl` to:

```
http://localhost:8081
```

The other variables (`suffix`, `bookingDate`, `studentToken`, `vendorToken`,
`studentId`, `vendorId`, `serviceId`, `bookingId`) are filled automatically by
the pre-request and test scripts.

---

## 3. Run the collection

### Option A — Collection Runner (recommended)

1. Select the collection.
2. Click **Run**.
3. Keep the requests in the listed order.
4. Click **Run Campus Errand Hub - Phase 4**.

The pre-request script generates a new suffix on the **01 - Health** request,
so a second run creates a fresh student/vendor instead of hitting duplicate
emails.

### Option B — one request at a time

Run the requests from top to bottom. The later requests use the variables set by
the earlier ones (`{{studentToken}}`, `{{vendorToken}}`, `{{serviceId}}`,
`{{bookingId}}`).

---

## 4. Expected results for every request

| # | Request | Auth | Expected | What the test checks |
| --- | --- | --- | --- | --- |
| 01 | `GET /api/health` | none | **200** | `status = UP` |
| 02 | `POST /api/auth/register` (student) | none | **201** | token returned, role `STUDENT`, saves `studentToken` / `studentId` |
| 03 | `POST /api/auth/register` (vendor) | none | **201** | role `VENDOR`, `approved = true`, saves `vendorToken` / `vendorId` |
| 04 | `POST /api/auth/register` (duplicate email) | none | **409** | conflict body, duplicate email rejected |
| 05 | `POST /api/auth/login` (student email) | none | **200** | token returned, saves `studentToken` |
| 06 | `POST /api/auth/login` (vendor username) | none | **200** | token returned, saves `vendorToken` |
| 07 | `GET /api/auth/me` | student | **200** | role `STUDENT` |
| 08 | `POST /api/services` | vendor | **201** | `available = true`, saves `serviceId` |
| 09 | `GET /api/services` | none | **200** | `services` is an array |
| 10 | `GET /api/services?keyword=print` | none | **200** | at least one match |
| 11 | `GET /api/services?category=PRINTING&minPrice=1&maxPrice=20&availableOnly=true` | none | **200** | `services` is an array |
| 12 | `GET /api/services/{{serviceId}}` | none | **200** | returned id matches `serviceId` |
| 13 | `GET /api/services/{{serviceId}}/availability?time=10:00` | none | **200** | `available = true`, `openAtRequestedTime = true` |
| 14 | `PUT /api/services/{{serviceId}}` | vendor | **200** | title `Colour Printing`, price `9.5` |
| 15 | `POST /api/bookings` | student | **201** | `PENDING`, `totalPrice = 9.5`, student id from token, saves `bookingId` |
| 16 | `GET /api/bookings/student/{{studentId}}` | student | **200** | at least one booking |
| 17 | `GET /api/bookings/vendor/{{vendorId}}` | vendor | **200** | at least one booking |
| 18 | `PATCH /api/bookings/{{bookingId}}/status` `ACCEPTED` | vendor | **200** | status `ACCEPTED` |
| 19 | `PATCH .../status` `IN_PROGRESS` | vendor | **200** | status `IN_PROGRESS` |
| 20 | `PATCH .../status` `READY_FOR_COLLECTION` | vendor | **200** | status `READY_FOR_COLLECTION` |
| 21 | `PATCH .../status` `COMPLETED` | vendor | **200** | status `COMPLETED` |
| 22 | `PATCH .../status` `CANCELLED` | student | **400** | final booking cannot be cancelled |
| 23 | `POST /api/services` | student | **403** | only vendors may create listings |
| 24 | `DELETE /api/services/{{serviceId}}` | vendor | **200** | soft delete message |
| 25 | `GET /api/services/{{serviceId}}` | none | **200** | `available = false` |
| 26 | `DELETE /api/services/{{serviceId}}?hard=true` | vendor | **403** | hard delete is admin-only |
| 27 | `POST /api/auth/register` (bad email) | none | **400** | `fieldErrors[0].field = email` |
| 28 | `GET /api/services/999999` | none | **404** | not-found JSON body |
| 29 | `POST /api/auth/logout` | student | **204** | session destroyed |
| 30 | `GET /api/auth/me` (same token) | student | **401** | logged-out token rejected |

Every failed request still returns the same JSON shape:

```json
{
  "timestamp": "...",
  "status": 400,
  "error": "Bad Request",
  "message": "...",
  "path": "/api/...",
  "fieldErrors": []
}
```

---

## 5. Manual checks (without the collection)

If you prefer raw requests, the following sequence is enough to prove the whole
phase. Replace `8080` with `8081` if needed.

### 5.1 Register a student

```http
POST http://localhost:8080/api/auth/register
Content-Type: application/json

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

Expected **201**. Copy `token` and `user.id`.

### 5.2 Register a vendor

```http
POST http://localhost:8080/api/auth/register
Content-Type: application/json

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

Expected **201**. Copy `token` and `user.id`.

### 5.3 Create a service

```http
POST http://localhost:8080/api/services
Authorization: Bearer <VENDOR_TOKEN>
Content-Type: application/json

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

Expected **201**. Copy `id`.

### 5.4 Browse and check availability

```http
GET http://localhost:8080/api/services
GET http://localhost:8080/api/services?keyword=print&category=PRINTING&minPrice=1&maxPrice=10
GET http://localhost:8080/api/services/<SERVICE_ID>
GET http://localhost:8080/api/services/<SERVICE_ID>/availability?time=10:00
```

Expected **200** for each. The availability response should contain
`"available": true` and `"openAtRequestedTime": true`.

### 5.5 Create a booking

```http
POST http://localhost:8080/api/bookings
Authorization: Bearer <STUDENT_TOKEN>
Content-Type: application/json

{
  "serviceId": <SERVICE_ID>,
  "scheduledDate": "2026-11-28",
  "scheduledTime": "10:00",
  "notes": "Print 40 pages"
}
```

Expected **201**. `status` is `PENDING`, `totalPrice` equals the service price,
and `studentId` is the token's student (not a value from the body).

### 5.6 Move the booking

Use the **vendor** token for the first four calls:

```http
PATCH http://localhost:8080/api/bookings/<BOOKING_ID>/status
Authorization: Bearer <VENDOR_TOKEN>
Content-Type: application/json

{"status":"ACCEPTED"}
```

Then `IN_PROGRESS`, `READY_FOR_COLLECTION`, `COMPLETED`.

Expected **200** each time.

### 5.7 Prove the guards

| Request | Expected |
| --- | --- |
| `PATCH .../status` `{"status":"CANCELLED"}` with the student token after `COMPLETED` | **400** |
| `PATCH .../status` `{"status":"ACCEPTED"}` with the student token | **403** |
| `POST /api/services` with the student token | **403** |
| `POST /api/services` with no token | **401** |
| `GET /api/bookings/student/<OTHER_STUDENT_ID>` with the student token | **403** |
| `GET /api/services/999999` | **404** |
| `GET /api/services/abc` | **400** |
| `GET /api/does-not-exist` | **404** |

### 5.8 Deactivate the service

```http
DELETE http://localhost:8080/api/services/<SERVICE_ID>
Authorization: Bearer <VENDOR_TOKEN>
```

Expected **200**:

```json
{
  "message": "Service <SERVICE_ID> was deactivated. Existing bookings are preserved."
}
```

A later `GET /api/services/<SERVICE_ID>` still returns **200** with
`"available": false`. The default `GET /api/services` hides it;
`GET /api/services?availableOnly=false` still shows it.

`DELETE ...?hard=true` with the vendor token returns **403** because hard delete
is admin-only.

### 5.9 Logout

```http
POST http://localhost:8080/api/auth/logout
Authorization: Bearer <STUDENT_TOKEN>
```

Expected **204**. Reusing the same token on `GET /api/auth/me` now returns
**401**.

---

## 6. Troubleshooting

| Symptom | Cause / fix |
| --- | --- |
| `401 Authorization header with a Bearer token is required.` | The request has no `Authorization` header, or the variable is empty. Run the register/login requests first. |
| `401 Your session is invalid or has expired.` | The server was restarted, the token is older than 8 hours, or you logged out. Log in again. |
| `403 This action requires role VENDOR.` | You used a student token on a vendor endpoint. |
| `403 You can only manage your own service listings.` | The service belongs to a different vendor. |
| `409 Email is already registered.` | Re-run the collection (it generates a new suffix) or use a different email. |
| `409 This service is currently unavailable.` | The vendor deactivated the listing, or you are booking outside opening hours. |
| `400 Booking ... cannot move from COMPLETED to CANCELLED.` | The lifecycle table rejects the move; this is expected in request 22. |
| `404 No service found with id ...` | The id does not exist. Check `serviceId`. |
| Connection refused | The server is not running, or `baseUrl` points to the wrong port. |
| Port 8080 already in use | Start on 8081 and update `baseUrl`. |

---

## 7. Resetting demo data

The app writes to `backend/data/`:

```
users.txt
services.txt
bookings.txt
errands.txt
reviews.txt
```

To start from an empty marketplace:

1. Stop the server.
2. Delete the five `.txt` files (and their `.bak` files if present).
3. Start the server again; `FileManager.ensureDataFiles()` recreates empty
   files.

Do not delete files while the server is running: the atomic replace logic
expects to own them.

---

## 8. What “pass” means

- All 30 requests show the expected status.
- The Collection Runner shows every request green (30 requests, all assertions
  passing).
- `POST /api/bookings` returns the service price, not a price sent by the client.
- A student token cannot create a service or accept a booking.
- A vendor token cannot touch another vendor's listing or booking.
- `COMPLETED → CANCELLED` is rejected.
- The deactivated service disappears from the default list but remains
  retrievable by id.
- Logout invalidates the token.
