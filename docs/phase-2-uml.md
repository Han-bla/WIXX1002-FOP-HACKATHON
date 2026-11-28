# Campus Errand Hub — Phase 2 Class Design

## 1. UML class diagram

```mermaid
classDiagram
    direction LR

    class User {
        <<abstract>>
        -int id
        -String username
        -String fullName
        -String email
        -String phone
        -String passwordHash
        -String passwordSalt
        -boolean active
        +getRole()* String
        +displayProfile()* String
        #commonProfileLines() String
    }

    class Student {
        -String studentNumber
        +getRole() String
        +displayProfile() String
    }

    class Vendor {
        -String businessName
        -String businessLocation
        -boolean approved
        +getRole() String
        +displayProfile() String
    }

    class Admin {
        -String department
        +getRole() String
        +displayProfile() String
    }

    class ServiceListing {
        -int id
        -int vendorId
        -String title
        -ServiceCategory category
        -double price
        -String location
        -String openTime
        -String closeTime
        -int durationMinutes
        -boolean available
        +isOpenAt(String) boolean
        +isOpenDuring(int, int) boolean
    }

    class Booking {
        -int id
        -int studentId
        -int serviceId
        -int vendorId
        -String scheduledDate
        -String scheduledTime
        -BookingStatus status
        -double totalPrice
        +changeStatus(BookingStatus) void
    }

    class Errand {
        -int id
        -int studentId
        -String title
        -ErrandPriority priority
        -String location
        -int durationMinutes
        -String earliestStart
        -boolean completed
    }

    class ErrandPlan {
        -int studentId
        -String deadline
        -PlannedStop[] stops
        -int stopCount
        -boolean feasible
        +addStop(...) void
        +displayPlan() String
    }

    class PlannedStop {
        -int errandId
        -String startTime
        -int travelMinutes
        -int durationMinutes
    }

    class Review {
        -int id
        -int bookingId
        -int studentId
        -int vendorId
        -int serviceId
        -int rating
        -String comment
    }

    class UserManager {
        -User[] users
        -int userCount
        -int nextUserId
    }

    class ServiceManager {
        -ServiceListing[] services
        -int serviceCount
        -int nextServiceId
    }

    class BookingManager {
        -Booking[] bookings
        -int bookingCount
        -int nextBookingId
    }

    class ReviewManager {
        -Review[] reviews
        -int reviewCount
        -int nextReviewId
    }

    User <|-- Student
    User <|-- Vendor
    User <|-- Admin

    Vendor "1" --> "0..*" ServiceListing : owns (vendorId)
    Student "1" --> "0..*" Booking : creates (studentId)
    ServiceListing "1" --> "0..*" Booking : receives (serviceId)
    Student "1" --> "0..*" Errand : creates (studentId)
    Booking "0..1" --> "0..1" Review : reviewed by (bookingId)
    ErrandPlan "1" *-- "0..*" PlannedStop

    UserManager o-- User
    ServiceManager o-- ServiceListing
    BookingManager o-- Booking
    ReviewManager o-- Review
```

## 2. Relationships are IDs, not object references

| Relationship | How it is stored | Why |
|---|---|---|
| Vendor owns listings | `ServiceListing.vendorId` | No `Vendor` object graph; one text line per listing |
| Student creates bookings | `Booking.studentId` | Bookings survive independently of the student object |
| Listing receives bookings | `Booking.serviceId` | Same |
| Vendor sees bookings | `Booking.vendorId` (copied at creation) | One scan instead of joining service -> vendor |
| Student creates errands | `Errand.studentId` | No collection on Student |
| Completed booking gets a review | `Review.bookingId` (+ copied ids) | One review per booking, checked by scan |
| Plan orders errands | `ErrandPlan.PlannedStop.errandId` | Plan is a computed result, not a persisted graph |

Because there are no object references between records, a circular reference is
impossible and each record can be written to a text file as one line.

## 3. No-Collections compliance

| Rule | Implementation |
|---|---|
| No `ArrayList`/`LinkedList` | Every store is `T[]` with a counter |
| No `HashMap`/`HashSet` | Lookup is a linear scan over the array |
| No `List`/`Set`/`Map`/`Queue` | No such import in `src/main/java` |
| No streams | All filters use two passes: count matches, then fill |
| Copies instead of views | `findAll()` returns a trimmed copy |

`java.util.Locale` is used only for case-insensitive text handling. It is not a
collection.

## 4. Password handling

`User` stores `passwordHash` and `passwordSalt`, never a plain-text password.
Phase 3 will add PBKDF2 hashing in `AuthenticationService`. `displayProfile()`
deliberately excludes both fields.
