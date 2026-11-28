# Campus Errand Hub — React Frontend

This folder contains the **Phase 6 React frontend** for Campus Errand Hub.

It is a Vite + React application. It talks to the existing Spring Boot REST API in
`campus-errand-hub/backend`. The browser does **not** calculate prices, decide booking
statuses, validate business rules, plan errand routes, or store files. Those rules stay in
the Java backend.

---

## 1. Project location

```text
campus-errand-hub/
├── backend/                 Spring Boot REST API
├── docs/                    API and phase documentation
└── frontend/                This React application
```

The frontend entry point is:

```text
campus-errand-hub/frontend/src/main.jsx
```

The route table is:

```text
campus-errand-hub/frontend/src/App.jsx
```

---

## 2. Prerequisites

You need:

1. **Node.js with npm** — install the current LTS version from <https://nodejs.org/>.
2. **Java** — the backend uses the Maven wrapper in `campus-errand-hub/backend`.
3. A terminal opened in the project folder.

Check your installation:

```powershell
node --version
npm.cmd --version
java -version
```

If `npm.cmd` is not recognised, install Node.js and reopen the terminal.

> On Windows PowerShell, use `npm.cmd`. Do not use `npm.ps1`; it can be blocked by the
> PowerShell execution policy.

---

## 3. Install frontend packages

From the project root:

```powershell
cd campus-errand-hub\frontend
npm.cmd install
```

You only need to do this once, or after changing `package.json`.

---

## 4. Start the backend first

Open one terminal and run:

```powershell
cd campus-errand-hub\backend
.\mvnw.cmd spring-boot:run
```

The backend should start on port `8080`.

Check it with:

```text
http://localhost:8080/api/health
```

You should receive a JSON health response.

If you prefer to build and run the jar:

```powershell
cd campus-errand-hub\backend
.\mvnw.cmd clean package
java -jar .\target\campus-errand-hub-0.0.1-SNAPSHOT.jar
```

The backend CORS settings already allow the frontend at `http://localhost:5173`.

---

## 5. Start the React app

Open a second terminal and run:

```powershell
cd campus-errand-hub\frontend
npm.cmd run dev
```

Then open:

```text
http://localhost:5173
```

The frontend uses port `5173`. If that port is already used, Vite will stop with an error
because `strictPort` is enabled in `vite.config.js`.

---

## 6. Optional: change the API address

By default, the frontend calls:

```text
http://localhost:8080
```

If your backend runs somewhere else, copy the example file:

```powershell
cd campus-errand-hub\frontend
Copy-Item .env.example .env.local
```

Then edit `.env.local`:

```env
VITE_API_BASE_URL=http://localhost:8080
```

Restart `npm.cmd run dev` after changing this file.

`.env.local` is ignored by Git.

---

## 7. Pages in this frontend

| Route | Page | Main API calls |
|---|---|---|
| `/` | Landing page | `GET /api/services`, `GET /api/services` for vendor/category counts |
| `/register` | Registration choice | none |
| `/register/student` | Student registration | `POST /api/auth/register` |
| `/register/vendor` | Vendor registration | `POST /api/auth/register` |
| `/login` | Login | `POST /api/auth/login`, `GET /api/auth/me` |
| `/student` | Student dashboard | `GET /api/auth/me`, services and bookings |
| `/marketplace` | Marketplace with search/filters | `GET /api/services` |
| `/services/:id` | Service details and booking form | `GET /api/services/{id}`, `GET /api/services/{id}/availability`, `POST /api/bookings` |
| `/student/assistant` | Smart Errand Assistant | `POST /api/errands/plan` |
| `/student/bookings` | Student bookings | `GET /api/bookings/student/{id}`, `PATCH /api/bookings/{id}/status` |
| `/vendor` | Vendor dashboard | services and vendor bookings, `PUT`/`DELETE /api/services`, `PATCH /api/bookings/{id}/status` |
| any unknown route | 404 page | none |

Protected pages redirect to `/login?next=...` when there is no valid session.

---

## 8. Suggested manual test run

Use the app itself to create test accounts. Do not rely on hard-coded demo users.

### A. Vendor flow

1. Go to `/register/vendor`.
2. Register a vendor. Example values:
   - username: `testvendor`
   - password: `Vendor@123`
   - business name: `Campus Print Lab`
3. You will be redirected to `/vendor`.
4. Click **New service** and create at least one listing.
5. Confirm the listing appears under **My services**.

### B. Student flow

1. Sign out.
2. Go to `/register/student`.
3. Register a student. Example values:
   - username: `teststudent`
   - password: `Student@123`
4. Confirm `/student` shows the live service count and categories from the backend.
5. Go to `/marketplace`.
6. Search for a keyword such as `parcel`.
7. Filter by category, location, price, and availability.
8. Open a service.
9. Use **Check opening hours** and confirm the backend availability response.
10. Choose a future date and time, add notes, and submit the booking form.
11. Confirm the success panel shows the booking returned by `POST /api/bookings`.

### C. Booking flow

1. Go to `/student/bookings`.
2. Confirm the new booking appears.
3. Check the status tabs: All, Pending, Accepted, In progress, Ready, Completed,
   Cancelled/Rejected.
4. Sign out and log in as the vendor.
5. Open `/vendor` → **Incoming bookings**.
6. Use the backend-provided actions:
   - Accept request
   - Start work
   - Mark ready
   - Complete
7. Open **Overview** and confirm completed bookings and revenue come from the backend.
8. In **My services**, edit a price or toggle availability and confirm the marketplace
   updates after refresh.

### D. Smart Errand Assistant flow

1. Log in as a student.
2. Go to `/student/assistant`.
3. Click **Load example**.
4. Click **Generate schedule**.
5. Confirm the page shows:
   - feasible or infeasible verdict
   - recommended sequence
   - travel, task, waiting, and total time
   - completion time
   - deadline warnings
   - the greedy-heuristic notice and suggestions
6. Tighten the deadline and generate again. The backend may return an infeasible plan with
   HTTP `200`. This is expected: a missed deadline is a valid planning result, not an API
   error.

### E. General checks

- Landing page search sends you to `/marketplace?keyword=...`.
- Unknown URL shows the 404 page.
- Browser console should have no application errors.
- Backend API requests should not return unexpected `4xx` or `5xx` responses.
- A stale session may cause one `401` from `/api/auth/me`; the frontend clears that session
  and asks you to log in again.

---

## 9. Authentication

Successful login or registration returns a token. The frontend stores the auth object in
`window.localStorage` under:

```text
campus-errand-hub.auth
```

Every protected API call sends:

```http
Authorization: Bearer <token>
```

If the backend returns `401`, the stored session is removed and protected pages redirect to
login.

To sign out, click **Sign out** in the navigation bar.

---

## 10. Production build

Build:

```powershell
cd campus-errand-hub\frontend
npm.cmd run build
```

The output is written to:

```text
campus-errand-hub/frontend/dist
```

Preview the production build:

```powershell
npm.cmd run preview
```

Then open `http://localhost:5173`.

---

## 11. Important frontend files

```text
frontend/
├── .env.example
├── index.html
├── package.json
├── vite.config.js
└── src/
    ├── api/
    │   ├── client.js       Fetch wrapper, token header, query builder
    │   ├── auth.js         Login and registration calls
    │   ├── services.js     Service listing and management calls
    │   ├── bookings.js     Booking create, list, and status calls
    │   └── errands.js      Smart Errand Assistant call
    ├── components/         Navbar, cards, forms, dialogs, loaders
    ├── context/
    │   ├── AuthContext.jsx Session state and protected-route helpers
    │   └── ToastContext.jsx
    ├── pages/              One component per required page
    ├── styles/
    │   ├── global.css      Design tokens and base rules
    │   ├── components.css  Shared component styles
    │   └── pages.css       Page-specific styles
    ├── App.jsx             Routes
    └── main.jsx            React entry point
```

---

## 12. Design rules

The approved palette is:

| Name | Hex |
|---|---|
| Navy | `#183B56` |
| Blue | `#3B82F6` |
| Pale Blue | `#EAF4FF` |
| White | `#FFFFFF` |

Design tokens are defined at the top of `src/styles/global.css`.

Currency display uses the `CURRENCY_SYMBOL` constant in `src/utils/constants.js`. Change it
there if needed; do not repeat currency strings throughout the pages.

The layout is responsive for desktop, tablet, and mobile widths.

---

## 13. Backend-only rules

Please keep these rules when extending the app:

- Do not validate booking dates, opening hours, prices, or status transitions in React.
- Do not calculate the booking total in React; use the total returned by the backend.
- Do not implement errand scheduling in React; call `/api/errands/plan`.
- Do not store uploaded files in browser storage or invent a file API.
- Do not replace backend validation with simplified frontend checks.

The landing page example route is illustrative only. Every functional page uses live API
data.

---

## 14. Stopping the app

In each terminal, press `Ctrl + C`.

Stop the React dev server and backend separately. If you used `npm.cmd run dev`, you may need
to press `Ctrl + C` more than once on Windows.

---

## 15. Further documentation

- API contract: `campus-errand-hub/docs/phase-4-api.md`
- Smart Errand Assistant contract: `campus-errand-hub/docs/phase-5-smart-errand-assistant.md`
- Backend file formats: `campus-errand-hub/docs/phase-3-file-formats.md`
