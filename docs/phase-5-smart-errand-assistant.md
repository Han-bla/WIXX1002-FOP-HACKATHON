# Phase 5 — Smart Errand Assistant

Phase 5 is the signature feature of Campus Errand Hub. A student enters several
errands and a deadline, and the Java backend returns a recommended visiting
order with travel time, waiting time, task time, provider details, deadline
feasibility and warnings.

The scheduler is **transparent and rule-based**. It is a greedy heuristic, not a
proven globally optimal route solver, and the API says so explicitly
(`"optimal": false`).

---

## 1. What this phase adds

| Area | What works now |
| --- | --- |
| Input | Multiple errands with name, category, priority, preferred time, estimated duration and optional fallback location |
| Providers | Matching by category to available, approved marketplace listings |
| Campus map | Fixed location list and symmetric walking-time matrix |
| Scheduling | Earliest-target-first greedy sequence with priority and travel tie-breakers |
| Opening hours | Waiting for opening time, detecting tasks that cannot finish before closing |
| Deadline | Feasibility, slack minutes and `FEASIBLE` / `TIGHT` / `INFEASIBLE` |
| Warnings | Self-run fallback, unknown locations, waiting, closing time, missed preferred times, missed deadline |
| Suggestions | Start earlier, move the deadline, choose another provider, add marketplace listings |
| AI extension | `ErrandTextInterpreter` interface for a future natural-language adapter |
| Tests | Unit tests, Spring Boot HTTP integration tests and an in-memory demo |

---

## 2. Files added

| File | Purpose |
| --- | --- |
| `model/CampusMap.java` | Campus locations, travel-time matrix and default estimate |
| `dto/errand/ErrandPlanRequest.java` | Request body for `POST /api/errands/plan` |
| `dto/errand/ErrandItemRequest.java` | One errand in the request |
| `dto/errand/ErrandPlanResponse.java` | Plan summary returned to React |
| `dto/errand/ErrandStopResponse.java` | One stop with provider, travel, arrival, wait, task and completion data |
| `service/SmartErrandAssistant.java` | The scheduler |
| `service/ErrandTextInterpreter.java` | Future AI/natural-language extension point |
| `controller/ErrandController.java` | `POST /api/errands/plan` |
| `demo/Phase5SchedulingDemo.java` | In-memory demonstration with sample providers |
| `test/.../CampusMapTest.java` | Matrix symmetry and fallback tests |
| `test/.../SmartErrandAssistantTest.java` | 18 scheduler tests |
| `test/.../Phase5ApiIntegrationTest.java` | 3 HTTP-level tests |

`GlobalExceptionHandler` now maps `ErrandPlanningException` to **400 Bad
Request**.

---

## 3. How to run

From `campus-errand-hub/backend`:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

If port 8080 is already used:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
```

Run the in-memory demonstration (no Spring context, no data files written):

```powershell
.\mvnw.cmd -q compile
java -cp target\classes com.campus.errandhub.demo.Phase5SchedulingDemo
```

The demo prints the same sequence used in the example below.

---

## 4. API

```http
POST /api/errands/plan
Authorization: Bearer <student-token>
Content-Type: application/json
```

Only a **STUDENT** token is accepted. The student id comes from the token, never
from the request body.

### 4.1 Plan-level fields

| Field | Required | Format | Meaning |
| --- | --- | --- | --- |
| `startingLocation` | yes | text, max 80 | Where the student starts |
| `startTime` | no | `HH:mm` | Start clock time on the deadline's date. Defaults to the current time for a same-day plan, otherwise `09:00` |
| `deadline` | yes | `yyyy-MM-ddTHH:mm` | Hard overall deadline; must be in the future |
| `errands` | yes | array, 1–20 items | The tasks to schedule |

### 4.2 Errand fields

| Field | Required | Format | Meaning |
| --- | --- | --- | --- |
| `name` | yes | text, max 120 | Display name |
| `category` | yes | enum text | `PRINTING`, `LAUNDRY`, `PARCEL`, `ESSENTIALS`, `DELIVERY`, `OTHER` |
| `priority` | yes | enum text | `LOW`, `MEDIUM`, `HIGH`, `URGENT` |
| `preferredCompletionTime` | no | `HH:mm` | Soft per-errand target; used before the overall deadline |
| `estimatedDurationMinutes` | yes | 1–480 | Student's task estimate |
| `location` | no | text, max 80 | Fallback location if no marketplace provider matches |

The plan is **same-day only**. `startTime`, `preferredCompletionTime` and the
opening hours are all on the deadline's date. A plan that crosses midnight is
reported as infeasible.

If `startTime` is omitted, the server uses the current clock time for a
same-day plan and `09:00` for a future date. If that default is not before the
deadline, send an explicit `startTime`.

---

## 5. Example request

The date must be in the future when you run this.

```json
{
  "startingLocation": "Library",
  "startTime": "13:00",
  "deadline": "2026-12-05T14:00",
  "errands": [
    {
      "name": "Buy notebook",
      "category": "ESSENTIALS",
      "priority": "MEDIUM",
      "preferredCompletionTime": "13:55",
      "estimatedDurationMinutes": 10
    },
    {
      "name": "Collect parcel",
      "category": "PARCEL",
      "priority": "URGENT",
      "preferredCompletionTime": "13:40",
      "estimatedDurationMinutes": 15
    },
    {
      "name": "Print assignment",
      "category": "PRINTING",
      "priority": "HIGH",
      "preferredCompletionTime": "13:20",
      "estimatedDurationMinutes": 10
    }
  ]
}
```

The request deliberately lists the errands out of order. The scheduler decides
the order.

---

## 6. Example response

This is the real response from a server whose marketplace has these providers:

- `Library printing` — `PRINTING`, Library, 08:00–18:00, 10 min
- `Parcel collection` — `PARCEL`, Block C, 09:00–17:00, 15 min
- `Notebook` — `ESSENTIALS`, Student Center, 08:00–20:00, 10 min

```json
{
  "studentId": 2,
  "studentName": "Ali Rahman",
  "startingLocation": "Library",
  "startTime": "13:00",
  "deadline": "2026-12-05T14:00",
  "feasible": true,
  "feasibility": "TIGHT",
  "slackMinutes": 12,
  "estimatedCompletionTime": "13:48",
  "estimatedCompletionDateTime": "2026-12-05T13:48",
  "totalTravelMinutes": 13,
  "totalTaskMinutes": 35,
  "totalWaitMinutes": 0,
  "totalDurationMinutes": 48,
  "stopCount": 3,
  "stops": [
    {
      "order": 1,
      "errandId": 3,
      "errandName": "Print assignment",
      "category": "PRINTING",
      "priority": "HIGH",
      "preferredCompletionTime": "13:20",
      "serviceId": 1,
      "serviceTitle": "Library printing",
      "vendorId": 1,
      "vendorName": "Campus Services",
      "providerType": "MARKETPLACE",
      "location": "Library",
      "openTime": "08:00",
      "closeTime": "18:00",
      "openingHours": "08:00 - 18:00",
      "travelMinutes": 0,
      "travelFrom": "Library",
      "arrivalTime": "13:00",
      "waitMinutes": 0,
      "startTime": "13:00",
      "taskDurationMinutes": 10,
      "completionTime": "13:10",
      "slackMinutes": 10,
      "withinPreferredTime": true,
      "withinOpeningHours": true,
      "status": "ON_TIME",
      "warnings": []
    },
    {
      "order": 2,
      "errandId": 2,
      "errandName": "Collect parcel",
      "category": "PARCEL",
      "priority": "URGENT",
      "preferredCompletionTime": "13:40",
      "serviceId": 2,
      "serviceTitle": "Parcel collection",
      "vendorId": 1,
      "vendorName": "Campus Services",
      "providerType": "MARKETPLACE",
      "location": "Block C",
      "openTime": "09:00",
      "closeTime": "17:00",
      "openingHours": "09:00 - 17:00",
      "travelMinutes": 8,
      "travelFrom": "Library",
      "arrivalTime": "13:18",
      "waitMinutes": 0,
      "startTime": "13:18",
      "taskDurationMinutes": 15,
      "completionTime": "13:33",
      "slackMinutes": 7,
      "withinPreferredTime": true,
      "withinOpeningHours": true,
      "status": "ON_TIME",
      "warnings": []
    },
    {
      "order": 3,
      "errandId": 1,
      "errandName": "Buy notebook",
      "category": "ESSENTIALS",
      "priority": "MEDIUM",
      "preferredCompletionTime": "13:55",
      "serviceId": 3,
      "serviceTitle": "Notebook",
      "vendorId": 1,
      "vendorName": "Campus Services",
      "providerType": "MARKETPLACE",
      "location": "Student Center",
      "openTime": "08:00",
      "closeTime": "20:00",
      "openingHours": "08:00 - 20:00",
      "travelMinutes": 5,
      "travelFrom": "Block C",
      "arrivalTime": "13:38",
      "waitMinutes": 0,
      "startTime": "13:38",
      "taskDurationMinutes": 10,
      "completionTime": "13:48",
      "slackMinutes": 7,
      "withinPreferredTime": true,
      "withinOpeningHours": true,
      "status": "ON_TIME",
      "warnings": []
    }
  ],
  "warnings": [],
  "suggestions": [
    "Keep a buffer: only 12 minutes of slack remain."
  ],
  "algorithm": "Rule-based greedy scheduler: (1) validate and normalise every errand; (2) match each category to available, approved providers; (3) repeatedly pick the errand with the earliest target time (preferred completion time or overall deadline), breaking ties by priority weight, slack, travel time and submission order; (4) choose the provider with the earliest feasible completion from the current location, waiting for opening time when needed; (5) add travel, waiting and task time to compute arrival/completion, then compare the final completion with the deadline. This is a transparent heuristic, not a proven globally optimal route.",
  "optimal": false,
  "message": "The plan is feasible but tight: only 12 minutes of slack before the deadline.",
  "textSummary": "=== Errand Plan for Student 2 ===\nDeadline : 2026-12-05T14:00\nFeasible : YES\n1. errand 3 | start 13:00 | travel 0 min | task 10 min\n2. errand 2 | start 13:18 | travel 8 min | task 15 min\n3. errand 1 | start 13:38 | travel 5 min | task 10 min\nTotal travel: 13 min\nTotal task  : 35 min\nNote: The plan is feasible but tight: only 12 minutes of slack before the deadline.\n"
}
```

### 6.1 How to read the response

- `stops` is already in visiting order. `order` is 1-based.
- `errandId` is the 1-based position of the errand in the request. It is not a
  database id.
- `serviceId` is `0` and `vendorId` is `0` for a self-run errand.
- `providerType` is `MARKETPLACE` or `SELF_RUN`.
- `arrivalTime` is when the student reaches the location. `waitMinutes` is time
  spent waiting for opening. `startTime` is when the task actually starts.
- `completionTime` is `startTime + taskDurationMinutes`.
- `slackMinutes` on a stop is `target time - completion time`. Negative means
  late.
- `status` is `ON_TIME`, `LATE` or `OUTSIDE_OPENING_HOURS`.
- `feasibility` is `FEASIBLE`, `TIGHT` (15 minutes of slack or less) or
  `INFEASIBLE`.
- `textSummary` is produced by the existing `ErrandPlan.displayPlan()` model, so
  the Phase 2/3 model is still part of the feature.

---

## 7. Scheduling algorithm

`SmartErrandAssistant` follows these steps.

### Step 1 — Validate and normalise

Every field is checked in Java:

- `startingLocation` is required and at most 80 characters.
- `deadline` must parse as `yyyy-MM-ddTHH:mm` and be in the future.
- `startTime` must parse as `HH:mm` and be before the deadline.
- There must be 1–20 errands.
- Each errand name is required and at most 120 characters.
- Category and priority must be valid enum values.
- `estimatedDurationMinutes` must be 1–480.
- `preferredCompletionTime`, when present, must parse as `HH:mm`.
- The fallback `location`, when present, is at most 80 characters.

Each errand is also turned into the existing `Errand` model object. That reuses
the Phase 2 validation for title, priority, location, duration and earliest
start.

### Step 2 — Match providers

For each errand category, the scheduler asks `ServiceManager.search` for
available listings in that category. A listing is usable only when its vendor:

- exists,
- is a `Vendor`,
- is active,
- is approved.

Unavailable listings and listings with a missing/inactive/unapproved vendor are
skipped.

### Step 3 — Choose the next errand

At each step, the scheduler evaluates every remaining errand and picks one using
this order:

1. **Earliest target time.** The target is
   `min(preferredCompletionTime, overall deadline)`.
2. **Higher priority.** `URGENT` > `HIGH` > `MEDIUM` > `LOW`.
3. **Smaller slack.** `target - estimated completion`.
4. **Shorter travel time** from the current location.
5. **Submission order.** The earlier errand in the request wins.

This is why the example prints first (target 13:20), then collects the parcel
(target 13:40), then buys the notebook (target 13:55). The parcel is `URGENT`,
but its target time is later. The algorithm treats a hard 13:20 commitment as
more urgent than a 13:40 urgent task. Priority is the tie-breaker when two
errands have the same target.

### Step 4 — Choose the provider

For the chosen errand, the scheduler picks the provider with:

1. a task that can finish inside opening hours (preferred),
2. the earliest completion,
3. the shortest travel,
4. the lowest price,
5. the smallest service id (stable final tie-breaker).

If the student arrives before opening time, the scheduler waits until the
provider opens. If the task cannot finish before closing, the stop is marked
`OUTSIDE_OPENING_HOURS` and the plan is infeasible.

The task duration is:

```text
max(student estimatedDurationMinutes, provider durationMinutes)
```

If the provider's duration is longer, the response adds a warning so the student
knows the estimate was increased.

### Step 5 — Calculate times

For every stop:

```text
arrival    = current time + travel(current location, provider location)
wait       = max(0, opening time - arrival)
start      = max(arrival, opening time)
completion = start + task duration
```

The current location and current time then become the provider location and the
completion time for the next stop.

### Step 6 — Check the deadline

The final completion is compared with the overall deadline:

```text
slack = deadline - final completion
feasible = final completion <= deadline AND every stop is within opening hours
```

The result is `FEASIBLE`, `TIGHT` or `INFEASIBLE`, with warnings and suggestions.

### Why this is not claimed to be optimal

The algorithm is greedy. It does not try every possible order. For example, if a
nearby errand has a later target and could be completed on the way to an earlier
target, the greedy rule may still visit the earlier target first. A globally
optimal solver would need to search permutations or solve a routing problem.

The response therefore always contains:

```json
"optimal": false
```

and the `algorithm` text says "not a proven globally optimal route".

---

## 8. Campus map and travel matrix

`CampusMap` uses these locations:

| Index | Location |
| --- | --- |
| 0 | Library |
| 1 | Block A |
| 2 | Block B |
| 3 | Block C |
| 4 | Student Center |
| 5 | Hostel |
| 6 | Main Gate |
| 7 | Sports Complex |
| 8 | Cafeteria |

Walking times in minutes:

| From \ To | Library | Block A | Block B | Block C | Student Center | Hostel | Main Gate | Sports Complex | Cafeteria |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Library | 0 | 4 | 6 | 8 | 5 | 10 | 12 | 7 | 3 |
| Block A | 4 | 0 | 3 | 6 | 4 | 11 | 10 | 9 | 5 |
| Block B | 6 | 3 | 0 | 4 | 3 | 9 | 8 | 10 | 6 |
| Block C | 8 | 6 | 4 | 0 | 5 | 8 | 6 | 11 | 7 |
| Student Center | 5 | 4 | 3 | 5 | 0 | 9 | 7 | 8 | 2 |
| Hostel | 10 | 11 | 9 | 8 | 9 | 0 | 14 | 12 | 8 |
| Main Gate | 12 | 10 | 8 | 6 | 7 | 14 | 0 | 13 | 9 |
| Sports Complex | 7 | 9 | 10 | 11 | 8 | 12 | 13 | 0 | 10 |
| Cafeteria | 3 | 5 | 6 | 7 | 2 | 8 | 9 | 10 | 0 |

The matrix is symmetric and the diagonal is zero. Matching is case-insensitive
and tolerant of spaces, hyphens and underscores, so `Block-C`, `block c` and
`BLOCK_C` all match `Block C`.

If a location is not in the matrix, `CampusMap.minutesBetween` returns
`DEFAULT_TRAVEL_MINUTES = 15` and the response adds a warning. The plan still
works, but the estimate is less accurate.

---

## 9. Self-run fallback

Not every errand category has a marketplace listing. For example, the demo data
may have printing providers but no laundry provider.

When no suitable provider exists:

- the errand is still scheduled;
- the provider type is `SELF_RUN`;
- `serviceId` and `vendorId` are `0`;
- the location is the errand's optional `location`, or the starting location if
  the errand has no location;
- the task duration is the student's estimate;
- a warning and a suggestion are added.

Example:

```json
{
  "name": "Do laundry",
  "category": "LAUNDRY",
  "priority": "MEDIUM",
  "estimatedDurationMinutes": 20,
  "location": "Hostel"
}
```

The response contains:

```json
{
  "providerType": "SELF_RUN",
  "serviceId": 0,
  "vendorId": 0,
  "location": "Hostel",
  "travelMinutes": 10,
  "completionTime": "13:30",
  "warnings": [
    "No available marketplace provider for category LAUNDRY; planned as a self-run errand at Hostel."
  ]
}
```

This keeps the MVP useful even when the marketplace is incomplete, without
pretending that a vendor was found.

---

## 10. Warnings and suggestions

### Warning examples

| Situation | Warning |
| --- | --- |
| No provider | `No available marketplace provider for category LAUNDRY; planned as a self-run errand at Hostel.` |
| Unknown location | `Location 'Rooftop' is not in the campus travel matrix; a default 15-minute travel estimate is used.` |
| Waiting | `Waiting 10 minutes for the provider to open at 09:00.` |
| Closed | `The provider is closed at the estimated time (open 08:00-18:00).` |
| Longer provider duration | `Using the provider's duration of 20 minutes (your estimate was 5).` |
| Missed preferred time | `Estimated completion at 13:10 is after the preferred time 13:05.` |
| Missed overall deadline | `Estimated completion at 13:10 is after the overall deadline 13:05.` |
| Crosses midnight | `This stop crosses midnight; the MVP supports same-day plans only.` |

### Suggestion examples

| Situation | Suggestion |
| --- | --- |
| Infeasible deadline | `Start at least 5 minutes earlier, move the deadline later, or remove a low-priority errand.` |
| Closed provider | `Choose a provider that is open at the estimated arrival time, or start later so the provider is open.` |
| Missed preferred time | `Some errands miss their preferred completion time; consider raising their priority or splitting the plan.` |
| Self-run fallback | `Create marketplace listings for categories without a provider so future plans can include vendor details.` |
| Unknown location | `Use one of the campus locations in the travel matrix for more accurate travel estimates.` |
| Tight but feasible | `Keep a buffer: only 12 minutes of slack remain.` |

An unrealistic schedule is a **normal 200 response** with `"feasible": false`.
Only malformed input or a past deadline is an error.

---

## 11. Error responses

| Status | Cause |
| --- | --- |
| 400 | Missing/invalid fields, unknown category or priority, empty errands, past deadline, `startTime` not before deadline |
| 401 | Missing, invalid or expired Bearer token |
| 403 | A vendor or admin token tries to plan (only STUDENT is allowed) |
| 500 | Unexpected server or storage failure |

Errors use the same JSON shape as Phase 4:

```json
{
  "timestamp": "2026-11-28T09:41:22.000Z",
  "status": 400,
  "error": "Bad Request",
  "message": "deadline must be in the future.",
  "path": "/api/errands/plan",
  "fieldErrors": []
}
```

---

## 12. AI enhancement design

The core MVP does **not** call an external AI service. The design keeps the
boundary clean so an AI adapter can be added later without changing the
scheduler or the React display layer.

### 12.1 Extension point

`service/ErrandTextInterpreter.java` defines:

```java
public interface ErrandTextInterpreter {
    ErrandPlanRequest interpret(String text, String startingLocation,
                                String deadline, String startTime);
}
```

A future adapter can call an external model and return the same
`ErrandPlanRequest` that a hand-written JSON request uses.

### 12.2 Flow

```text
React text box
    -> optional AI adapter (external model)
    -> ErrandPlanRequest
    -> Java validation (SmartErrandAssistant)
    -> Java scheduling (SmartErrandAssistant)
    -> ErrandPlanResponse
    -> React display only
```

### 12.3 Rules for the AI layer

- The AI may only **extract** structured fields from a sentence.
- Java validates every field and performs every scheduling decision.
- The AI is never trusted to calculate travel times, opening hours, feasibility
  or prices.
- If the AI returns an invalid category, priority, time or duration, Java rejects
  the request with the same 400 errors as a hand-written request.
- The API key must stay on the server. It must never be shipped in the React
  bundle.
- The structured form remains available as a fallback when the AI service is
  down or returns low-confidence output.
- The AI adapter should have a timeout, a size limit and a rate limit.

### 12.4 Example future adapter (not part of the MVP)

```java
public class OpenAiErrandInterpreter implements ErrandTextInterpreter {

    @Override
    public ErrandPlanRequest interpret(String text, String startingLocation,
                                       String deadline, String startTime) {
        // 1. Build a strict JSON-schema prompt for the model.
        // 2. Call the model with a short timeout.
        // 3. Parse the response into ErrandPlanRequest.
        // 4. Return it. SmartErrandAssistant validates it before scheduling.
        throw new UnsupportedOperationException("Phase 6+ adapter");
    }
}
```

The `ErrandTextInterpreter` interface is intentionally not wired into
`ErrandController` yet, so the MVP has no external dependency and no API key
requirement.

---

## 13. Test scenarios

### 13.1 Unit tests (`SmartErrandAssistantTest`)

| Scenario | Expected |
| --- | --- |
| Three errands with different preferred times | Print (13:20), parcel (13:40), notebook (13:55); 13 travel, 35 task, 48 total, 12 slack, `TIGHT` |
| Two errands with the same target | Higher priority goes first |
| Provider opens at 09:00, start 08:50 | 10-minute wait, start 09:00, complete 09:10 |
| Deadline 13:05, task ends 13:10 | `INFEASIBLE`, slack -5, warning and suggestion |
| No laundry provider | `SELF_RUN` at Hostel, 10-minute travel, completion 13:30, warning |
| Provider duration 20, student estimate 5 | Task duration 20, warning about the longer provider duration |
| Service closes at 10:00, start 11:00 | `OUTSIDE_OPENING_HOURS`, infeasible, warning |
| Past deadline | `ErrandPlanningException` |
| Empty errand array | `InvalidDataException` |
| Unknown category | `InvalidDataException` |
| Duration 0 | `InvalidDataException` |
| Vendor tries to plan | `AccessDeniedException` |
| Unknown starting location | 15-minute default travel, warning and suggestion |
| Preferred time 13:05, completion 13:10 | `LATE`, preferred-time warning, still feasible against the 14:00 deadline |
| Two printing providers | The one with the earliest feasible completion wins |
| Inactive vendor | Listing skipped, self-run fallback |
| Unavailable service | Listing skipped, self-run fallback |
| Student id | Comes from the authenticated user, not the request |

### 13.2 HTTP integration tests (`Phase5ApiIntegrationTest`)

| Scenario | Expected |
| --- | --- |
| Full flow: register vendor, create 3 services, register student, plan | 200, 3 stops, correct order and totals, `optimal=false` |
| No laundry provider | 200, `SELF_RUN`, service/vendor id 0, warning |
| No token | 401 |
| Vendor token | 403 |
| Empty errands | 400 with a field error on `errands` |
| Unknown category | 400 |
| Past deadline | 400 with `"deadline must be in the future."` |

### 13.3 Run the tests

```powershell
.\mvnw.cmd test
```

Phase 5 adds 26 tests (5 campus-map, 18 scheduler, 3 HTTP). The full suite is
**119 tests, 0 failures**.

### 13.4 Manual HTTP verification

The Phase 5 verification ran against a fresh data directory on port 8081:

```powershell
java -jar target\campus-errand-hub-0.0.1-SNAPSHOT.jar `
  --server.port=8081 --app.data-dir=target\phase5-verify-data
```

Checks performed:

| Check | Result |
| --- | --- |
| `GET /api/health` | 200, `UP` |
| Register vendor | 201 |
| Create printing, parcel and essentials services | 201 each |
| Register student | 201 |
| Plan the three errands | 200, feasible, `TIGHT`, 3 stops, 13 travel, 35 task, 48 total, 12 slack, completion 13:48 |
| Stop order | Print → Parcel → Notebook |
| `optimal` | `false` |
| No token | 401 |
| Vendor token | 403 |
| Empty errands | 400 |
| Past deadline | 400 |
| Self-run laundry fallback | 200, `SELF_RUN`, warning |
| Infeasible 13:05 deadline | 200, `feasible=false`, slack -5, warning and suggestion |
| Closed provider at 19:00 | 200, `OUTSIDE_OPENING_HOURS`, warning |
| Unknown starting location | 200, 15-minute default travel, warning |

---

## 14. Limitations and next steps

- **Same-day plans only.** Opening hours and the travel matrix are same-day.
  Overnight plans are reported as infeasible.
- **Fixed walking matrix.** It is a transparent MVP estimate, not real-time
  traffic or a map service.
- **Greedy, not optimal.** The response says so explicitly.
- **Category matching only.** The scheduler does not yet match service titles to
  errand names with keywords.
- **No provider capacity or queue.** It assumes a provider can accept the task at
  the estimated time.
- **No plan persistence.** Planning is read-only; it does not create bookings or
  write `errands.txt`. The plan is built from the request body. `ErrandManager`
  still stores saved errands for a future "plan my saved errands" feature.
- **No external AI.** The `ErrandTextInterpreter` interface is ready for a future
  adapter, but the MVP does not require one.
- **React display only.** Phase 6 can add the planner screen, a timeline view,
  warning badges and a natural-language input box that calls the future AI
  adapter.

Possible next improvements:

1. Add a real campus map or a configurable travel matrix.
2. Add keyword matching between errand names and service titles.
3. Add provider capacity and booking integration.
4. Add a multi-day planner.
5. Add an AI adapter behind `ErrandTextInterpreter` with strict validation and a
   structured-form fallback.
