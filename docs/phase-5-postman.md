# Phase 5 — Postman manual test

The collection is `docs/phase-5-postman-collection.json`.

It creates its own vendor, three services and a student with a fresh suffix, then
plans three errands. It can be re-run against the same server because the suffix
is new each run.

---

## 1. Import and run

1. Open Postman.
2. **Import** → choose `docs/phase-5-postman-collection.json`.
3. Check the collection variable `baseUrl`:
   - `http://localhost:8080` if the backend uses the default port.
   - `http://localhost:8081` if port 8080 is busy.
4. Click **Run** on the collection and run the requests **in order**.

The collection-level pre-request script:

- creates a six-digit `suffix` if one is not already set;
- computes `deadline` as seven days from today at `14:00`;
- computes `shortDeadline` as seven days from today at `13:05` (for the
  infeasible example).

---

## 2. Requests

| # | Request | What it proves |
| --- | --- | --- |
| 00 | Health | The server is up |
| 01 | Register vendor | Vendor registration works and the vendor token is saved |
| 02 | Create printing service | `PRINTING` at Library, 08:00–18:00, 10 min |
| 03 | Create parcel service | `PARCEL` at Block C, 09:00–17:00, 15 min |
| 04 | Create essentials service | `ESSENTIALS` at Student Center, 08:00–20:00, 10 min |
| 05 | Register student | Student registration works and the student token is saved |
| 06 | Plan three errands | Full happy path: 3 stops, correct order, totals and deadline slack |
| 07 | Plan self-run fallback | No `LAUNDRY` provider: `SELF_RUN`, service/vendor id 0, warning |
| 08 | Plan infeasible deadline | `feasible=false`, `slackMinutes=-5`, warning and suggestion |
| 09 | Plan without token | 401 |
| 10 | Plan with vendor token | 403 |

---

## 3. Expected result for request 06

The request deliberately lists the errands out of order:

1. Buy notebook (target 13:55)
2. Collect parcel (target 13:40)
3. Print assignment (target 13:20)

The response order is:

| Order | Errand | Location | Travel | Start | Complete |
| --- | --- | --- | --- | --- | --- |
| 1 | Print assignment | Library | 0 | 13:00 | 13:10 |
| 2 | Collect parcel | Block C | 8 | 13:18 | 13:33 |
| 3 | Buy notebook | Student Center | 5 | 13:38 | 13:48 |

Totals:

- travel: 13 minutes
- task: 35 minutes
- wait: 0 minutes
- total plan: 48 minutes
- deadline: 14:00
- slack: 12 minutes
- feasibility: `TIGHT`
- `optimal`: `false`

The collection test script asserts these values.

---

## 4. Expected result for request 07

The errand has no marketplace provider, so the response contains:

```json
{
  "providerType": "SELF_RUN",
  "serviceId": 0,
  "vendorId": 0,
  "location": "Hostel",
  "travelMinutes": 10,
  "completionTime": "13:30",
  "warnings": [
    "Do laundry: No available marketplace provider for category LAUNDRY; planned as a self-run errand at Hostel."
  ]
}
```

The collection test checks `providerType`, the zero ids and the warning text.

---

## 5. Expected result for request 08

The deadline is 13:05 and the print task finishes at 13:10:

```json
{
  "feasible": false,
  "feasibility": "INFEASIBLE",
  "slackMinutes": -5,
  "estimatedCompletionTime": "13:10",
  "warnings": [
    "Print assignment: Estimated completion at 13:10 is after the overall deadline 13:05."
  ],
  "suggestions": [
    "Start at least 5 minutes earlier, move the deadline later, or remove a low-priority errand."
  ]
}
```

This is a **200 response**, not an error: the request is valid, but the schedule
is unrealistic. Only malformed input or a past deadline returns 400.

---

## 6. Notes

- The student token is required. The student id comes from the token, not the
  request body.
- A vendor token returns 403 because only students can plan errands.
- The `deadline` must be in the future. The collection computes it seven days
  ahead, so it keeps working when you run it later.
- The plan is same-day only.
- If you re-run the collection against the same server, the new suffix prevents
  duplicate username/email errors.
