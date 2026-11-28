# Campus Errand Hub — Phase 3 Text File Formats

All files are UTF-8 text. One record per line. Fields are separated by `|`.
Lines starting with `#` are comments and are skipped. Blank lines are skipped.

## Escaping

Because a field may contain the delimiter or a line break, three characters are escaped:

| Character | Written as |
|---|---|
| `\` | `\\` |
| `\|` | `\|` |
| newline | `\n` |
| carriage return | `\r` |

Example: the description `Black and white printing | binding` is stored as
`Black and white printing \| binding`.

## users.txt

```
id|role|username|fullName|email|phone|passwordHash|passwordSalt|active|<role fields>
```

Role fields:

- `STUDENT`: `studentNumber`
- `VENDOR`: `businessName|businessLocation|approved`
- `ADMIN`: `department`

Example (credential values shortened here only for readability):

```
1|STUDENT|ali|Ali Rahman|ali@campus.edu|0123456789|BASE64_HASH|BASE64_SALT|true|A1001
2|VENDOR|printshop|Campus Print|print@campus.edu|0199999999|BASE64_HASH|BASE64_SALT|true|Campus Print|Block A|true
3|ADMIN|admin|Siti Aminah|admin@campus.edu|0188888888|BASE64_HASH|BASE64_SALT|true|Student Affairs
```

Passwords are never stored in plain text. `passwordHash` is PBKDF2-HMAC-SHA256
(120,000 iterations, 256-bit output) and `passwordSalt` is a random 16-byte
Base64 salt. Both are produced by `PasswordHasher`.

## services.txt

```
id|vendorId|title|description|category|price|location|openTime|closeTime|durationMinutes|available
```

```
1|2|A4 Printing|Black and white printing \| binding|PRINTING|0.20|Block A|08:00|18:00|10|true
```

## bookings.txt

```
id|studentId|serviceId|vendorId|scheduledDate|scheduledTime|notes|status|totalPrice
```

```
1|1|1|2|2026-12-01|10:00|Print 40 pages|COMPLETED|8.00
```

`status` is one of `PENDING, ACCEPTED, IN_PROGRESS, READY_FOR_COLLECTION, COMPLETED, REJECTED, CANCELLED`.

## errands.txt

```
id|studentId|title|priority|location|durationMinutes|earliestStart|completed
```

```
1|1|Collect parcel|HIGH|Block C|15|09:00|false
```

`priority` is one of `LOW, MEDIUM, HIGH, URGENT`.

## reviews.txt

```
id|bookingId|studentId|vendorId|serviceId|rating|comment
```

```
1|1|1|2|1|5|Fast and friendly
```

`rating` must be 1 to 5. A review can only be created for a `COMPLETED` booking,
and only one review per booking.

## Safe write procedure

For every save:

1. Write the complete new content to `file.txt.tmp`.
2. Copy the existing `file.txt` to `file.txt.bak`.
3. Move `file.txt.tmp` over `file.txt` with `ATOMIC_MOVE` (fallback: replace).
4. On any I/O error, delete the temp file and leave the original untouched.

If the process crashes, `file.txt` is either the old or the new complete version,
never a half-written one. The `.bak` file holds the previous version.

## Corruption handling

- A malformed line is reported on stderr and skipped; the remaining records load.
- The raw user line is never printed, because it contains the password hash.
- Invalid enum values, missing fields, bad numbers and bad booleans are all caught
  per record, so one bad line cannot stop the application from starting.
- Because a save rewrites the file from the in-memory arrays, a skipped corrupted
  line is not written back. The previous version remains in `file.txt.bak`.

## Resetting the data

Stop the application, delete the `data` folder (or the individual `.txt` files),
and start again. `FileManager` recreates the files with headers automatically.
