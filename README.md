# Campus Errand Hub

A competition-ready campus service marketplace built with **React 19 + Vite 8** and **Spring Boot 4.2.0**. Students book services and run the Smart Errand Assistant; vendors manage listings and bookings. All business rules live in Java; persistence is plain UTF-8 text files.

## Start here

| Need | Document |
|---|---|
| Final overview, architecture, UML, setup, user guide and demo script | [`docs/phase-7-final-report.md`](docs/phase-7-final-report.md) |
| Executed test cases and results | [`docs/phase-7-test-results.md`](docs/phase-7-test-results.md) |
| Competition compliance checklist | [`docs/phase-7-compliance-checklist.md`](docs/phase-7-compliance-checklist.md) |
| REST API contract | [`docs/phase-4-api.md`](docs/phase-4-api.md), [`docs/phase-5-smart-errand-assistant.md`](docs/phase-5-smart-errand-assistant.md) |
| Text-file formats | [`docs/phase-3-file-formats.md`](docs/phase-3-file-formats.md) |
| Frontend guide | [`frontend/README.md`](frontend/README.md) |

## Quick start

```powershell
# Backend
cd backend
.\mvnw.cmd test
.\mvnw.cmd package -DskipTests
java -jar .\target\campus-errand-hub-0.0.1-SNAPSHOT.jar

# Frontend (second terminal)
cd frontend
npm.cmd install
npm.cmd run dev
```

Open `http://localhost:5173`. The API runs on `http://localhost:8080`.

## Verified status

- Backend: **119 tests, 0 failures, 0 errors, 0 skipped**.
- Live HTTP suite: **59/59 PASS**.
- Restart persistence: **9/9 PASS**.
- Frontend production build: **successful**.
- Compliance audit: **compliant, no source changes required**.

See `docs/phase-7-test-results.md` for the exact commands and observed results.
