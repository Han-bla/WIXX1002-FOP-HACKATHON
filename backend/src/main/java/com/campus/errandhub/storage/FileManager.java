package com.campus.errandhub.storage;

import com.campus.errandhub.exception.FileStorageException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.model.Admin;
import com.campus.errandhub.model.Booking;
import com.campus.errandhub.model.BookingStatus;
import com.campus.errandhub.model.Errand;
import com.campus.errandhub.model.ErrandPriority;
import com.campus.errandhub.model.Review;
import com.campus.errandhub.model.ServiceCategory;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.Student;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * All text-file persistence for Campus Errand Hub.
 *
 * <p>Files live in one data directory (default "data"). Each record is one line
 * and fields are separated by '|'. Backslash escaping means a field may contain
 * '|', a backslash or a newline without breaking the format.</p>
 *
 * <p>Every save writes a temporary file, copies the current file to .bak, then
 * atomically replaces the original. A crash therefore cannot leave a half
 * written data file, and the previous version is always recoverable.</p>
 *
 * <p>No Collections Framework types are used. Line buffers are plain String[]
 * arrays that grow by manual copying.</p>
 */
@Service
public class FileManager {

    public static final String USERS_FILE = "users.txt";
    public static final String SERVICES_FILE = "services.txt";
    public static final String BOOKINGS_FILE = "bookings.txt";
    public static final String ERRANDS_FILE = "errands.txt";
    public static final String REVIEWS_FILE = "reviews.txt";

    private static final String USERS_HEADER_1 = "# Campus Errand Hub users v1";
    private static final String USERS_HEADER_2 =
            "# id|role|username|fullName|email|phone|passwordHash|passwordSalt|active|"
                    + "studentNumber (STUDENT) or businessName|businessLocation|approved (VENDOR) or department (ADMIN)";
    private static final String SERVICES_HEADER_1 = "# Campus Errand Hub services v1";
    private static final String SERVICES_HEADER_2 =
            "# id|vendorId|title|description|category|price|location|openTime|closeTime|durationMinutes|available";
    private static final String BOOKINGS_HEADER_1 = "# Campus Errand Hub bookings v1";
    private static final String BOOKINGS_HEADER_2 =
            "# id|studentId|serviceId|vendorId|scheduledDate|scheduledTime|notes|status|totalPrice";
    private static final String ERRANDS_HEADER_1 = "# Campus Errand Hub errands v1";
    private static final String ERRANDS_HEADER_2 =
            "# id|studentId|title|priority|location|durationMinutes|earliestStart|completed";
    private static final String REVIEWS_HEADER_1 = "# Campus Errand Hub reviews v1";
    private static final String REVIEWS_HEADER_2 =
            "# id|bookingId|studentId|vendorId|serviceId|rating|comment";

    private final Path dataDirectory;
    private final Path usersFile;
    private final Path servicesFile;
    private final Path bookingsFile;
    private final Path errandsFile;
    private final Path reviewsFile;

    private int lastSkippedRecords = 0;

    public FileManager(@Value("${app.data-dir:data}") String dataDirectoryPath) {
        this.dataDirectory = Paths.get(dataDirectoryPath).toAbsolutePath().normalize();
        this.usersFile = dataDirectory.resolve(USERS_FILE);
        this.servicesFile = dataDirectory.resolve(SERVICES_FILE);
        this.bookingsFile = dataDirectory.resolve(BOOKINGS_FILE);
        this.errandsFile = dataDirectory.resolve(ERRANDS_FILE);
        this.reviewsFile = dataDirectory.resolve(REVIEWS_FILE);
        ensureDataFiles();
    }

    /** Creates the data directory and any missing file with its header. */
    public void ensureDataFiles() {
        try {
            Files.createDirectories(dataDirectory);
            createIfMissing(usersFile, USERS_HEADER_1, USERS_HEADER_2);
            createIfMissing(servicesFile, SERVICES_HEADER_1, SERVICES_HEADER_2);
            createIfMissing(bookingsFile, BOOKINGS_HEADER_1, BOOKINGS_HEADER_2);
            createIfMissing(errandsFile, ERRANDS_HEADER_1, ERRANDS_HEADER_2);
            createIfMissing(reviewsFile, REVIEWS_HEADER_1, REVIEWS_HEADER_2);
        } catch (IOException ex) {
            throw new FileStorageException(
                    "Could not prepare data files in " + dataDirectory + ": " + ex.getMessage(), ex);
        }
    }

    // ---------------------------------------------------------------- users

    /** Reads every valid user line. Corrupted lines are reported and skipped. */
    public User[] loadUsers() {
        String[] lines = readDataLines(usersFile);
        lastSkippedRecords = 0;
        User[] loaded = new User[lines.length];
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            try {
                loaded[count] = parseUser(lines[i]);
                count++;
            } catch (RuntimeException ex) {
                lastSkippedRecords++;
                // Never print the raw line: it contains the password hash and salt.
                System.err.println("[FileManager] users.txt record " + (i + 1)
                        + " skipped: " + ex.getMessage());
            }
        }
        return copyUsers(loaded, count);
    }

    public void saveUsers(User[] users, int count) {
        if (users == null) {
            throw new InvalidDataException("users array is required.");
        }
        if (count < 0 || count > users.length) {
            throw new InvalidDataException("invalid user count: " + count);
        }
        String[] lines = new String[count + 2];
        lines[0] = USERS_HEADER_1;
        lines[1] = USERS_HEADER_2;
        for (int i = 0; i < count; i++) {
            User user = users[i];
            if (user == null) {
                throw new InvalidDataException("users[" + i + "] is null.");
            }
            StringBuilder line = new StringBuilder();
            addField(line, String.valueOf(user.getId()));
            addField(line, user.getRole());
            addField(line, user.getUsername());
            addField(line, user.getFullName());
            addField(line, user.getEmail());
            addField(line, user.getPhone());
            addField(line, user.getPasswordHash());
            addField(line, user.getPasswordSalt());
            addField(line, String.valueOf(user.isActive()));
            if (user instanceof Student) {
                addField(line, ((Student) user).getStudentNumber());
            } else if (user instanceof Vendor) {
                Vendor vendor = (Vendor) user;
                addField(line, vendor.getBusinessName());
                addField(line, vendor.getBusinessLocation());
                addField(line, String.valueOf(vendor.isApproved()));
            } else if (user instanceof Admin) {
                addField(line, ((Admin) user).getDepartment());
            } else {
                throw new InvalidDataException("Unsupported user type: " + user.getClass().getName());
            }
            lines[i + 2] = line.toString();
        }
        writeSafely(usersFile, lines, lines.length);
    }

    // ------------------------------------------------------------- services

    public ServiceListing[] loadServices() {
        String[] lines = readDataLines(servicesFile);
        lastSkippedRecords = 0;
        ServiceListing[] loaded = new ServiceListing[lines.length];
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            try {
                loaded[count] = parseService(lines[i]);
                count++;
            } catch (RuntimeException ex) {
                lastSkippedRecords++;
                System.err.println("[FileManager] services.txt record " + (i + 1)
                        + " skipped: " + ex.getMessage());
            }
        }
        return copyServices(loaded, count);
    }

    public void saveServices(ServiceListing[] services, int count) {
        if (services == null) {
            throw new InvalidDataException("services array is required.");
        }
        if (count < 0 || count > services.length) {
            throw new InvalidDataException("invalid service count: " + count);
        }
        String[] lines = new String[count + 2];
        lines[0] = SERVICES_HEADER_1;
        lines[1] = SERVICES_HEADER_2;
        for (int i = 0; i < count; i++) {
            ServiceListing service = services[i];
            if (service == null) {
                throw new InvalidDataException("services[" + i + "] is null.");
            }
            StringBuilder line = new StringBuilder();
            addField(line, String.valueOf(service.getId()));
            addField(line, String.valueOf(service.getVendorId()));
            addField(line, service.getTitle());
            addField(line, service.getDescription());
            addField(line, service.getCategory().name());
            addField(line, formatPrice(service.getPrice()));
            addField(line, service.getLocation());
            addField(line, service.getOpenTime());
            addField(line, service.getCloseTime());
            addField(line, String.valueOf(service.getDurationMinutes()));
            addField(line, String.valueOf(service.isAvailable()));
            lines[i + 2] = line.toString();
        }
        writeSafely(servicesFile, lines, lines.length);
    }

    // ------------------------------------------------------------- bookings

    public Booking[] loadBookings() {
        String[] lines = readDataLines(bookingsFile);
        lastSkippedRecords = 0;
        Booking[] loaded = new Booking[lines.length];
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            try {
                loaded[count] = parseBooking(lines[i]);
                count++;
            } catch (RuntimeException ex) {
                lastSkippedRecords++;
                System.err.println("[FileManager] bookings.txt record " + (i + 1)
                        + " skipped: " + ex.getMessage());
            }
        }
        return copyBookings(loaded, count);
    }

    public void saveBookings(Booking[] bookings, int count) {
        if (bookings == null) {
            throw new InvalidDataException("bookings array is required.");
        }
        if (count < 0 || count > bookings.length) {
            throw new InvalidDataException("invalid booking count: " + count);
        }
        String[] lines = new String[count + 2];
        lines[0] = BOOKINGS_HEADER_1;
        lines[1] = BOOKINGS_HEADER_2;
        for (int i = 0; i < count; i++) {
            Booking booking = bookings[i];
            if (booking == null) {
                throw new InvalidDataException("bookings[" + i + "] is null.");
            }
            StringBuilder line = new StringBuilder();
            addField(line, String.valueOf(booking.getId()));
            addField(line, String.valueOf(booking.getStudentId()));
            addField(line, String.valueOf(booking.getServiceId()));
            addField(line, String.valueOf(booking.getVendorId()));
            addField(line, booking.getScheduledDate());
            addField(line, booking.getScheduledTime());
            addField(line, booking.getNotes());
            addField(line, booking.getStatus().name());
            addField(line, formatPrice(booking.getTotalPrice()));
            lines[i + 2] = line.toString();
        }
        writeSafely(bookingsFile, lines, lines.length);
    }

    // -------------------------------------------------------------- errands

    public Errand[] loadErrands() {
        String[] lines = readDataLines(errandsFile);
        lastSkippedRecords = 0;
        Errand[] loaded = new Errand[lines.length];
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            try {
                loaded[count] = parseErrand(lines[i]);
                count++;
            } catch (RuntimeException ex) {
                lastSkippedRecords++;
                System.err.println("[FileManager] errands.txt record " + (i + 1)
                        + " skipped: " + ex.getMessage());
            }
        }
        return copyErrands(loaded, count);
    }

    public void saveErrands(Errand[] errands, int count) {
        if (errands == null) {
            throw new InvalidDataException("errands array is required.");
        }
        if (count < 0 || count > errands.length) {
            throw new InvalidDataException("invalid errand count: " + count);
        }
        String[] lines = new String[count + 2];
        lines[0] = ERRANDS_HEADER_1;
        lines[1] = ERRANDS_HEADER_2;
        for (int i = 0; i < count; i++) {
            Errand errand = errands[i];
            if (errand == null) {
                throw new InvalidDataException("errands[" + i + "] is null.");
            }
            StringBuilder line = new StringBuilder();
            addField(line, String.valueOf(errand.getId()));
            addField(line, String.valueOf(errand.getStudentId()));
            addField(line, errand.getTitle());
            addField(line, errand.getPriority().name());
            addField(line, errand.getLocation());
            addField(line, String.valueOf(errand.getDurationMinutes()));
            addField(line, errand.getEarliestStart());
            addField(line, String.valueOf(errand.isCompleted()));
            lines[i + 2] = line.toString();
        }
        writeSafely(errandsFile, lines, lines.length);
    }

    // -------------------------------------------------------------- reviews

    public Review[] loadReviews() {
        String[] lines = readDataLines(reviewsFile);
        lastSkippedRecords = 0;
        Review[] loaded = new Review[lines.length];
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            try {
                loaded[count] = parseReview(lines[i]);
                count++;
            } catch (RuntimeException ex) {
                lastSkippedRecords++;
                System.err.println("[FileManager] reviews.txt record " + (i + 1)
                        + " skipped: " + ex.getMessage());
            }
        }
        return copyReviews(loaded, count);
    }

    public void saveReviews(Review[] reviews, int count) {
        if (reviews == null) {
            throw new InvalidDataException("reviews array is required.");
        }
        if (count < 0 || count > reviews.length) {
            throw new InvalidDataException("invalid review count: " + count);
        }
        String[] lines = new String[count + 2];
        lines[0] = REVIEWS_HEADER_1;
        lines[1] = REVIEWS_HEADER_2;
        for (int i = 0; i < count; i++) {
            Review review = reviews[i];
            if (review == null) {
                throw new InvalidDataException("reviews[" + i + "] is null.");
            }
            StringBuilder line = new StringBuilder();
            addField(line, String.valueOf(review.getId()));
            addField(line, String.valueOf(review.getBookingId()));
            addField(line, String.valueOf(review.getStudentId()));
            addField(line, String.valueOf(review.getVendorId()));
            addField(line, String.valueOf(review.getServiceId()));
            addField(line, String.valueOf(review.getRating()));
            addField(line, review.getComment());
            lines[i + 2] = line.toString();
        }
        writeSafely(reviewsFile, lines, lines.length);
    }

    // ------------------------------------------------------------- parsing

    private User parseUser(String line) {
        String[] f = splitEscaped(line);
        if (f.length < 9) {
            throw new InvalidDataException("expected at least 9 fields but found " + f.length + ".");
        }
        int id = parseInt(f[0], "id");
        String role = f[1].trim().toUpperCase(Locale.ROOT);
        String username = f[2];
        String fullName = f[3];
        String email = f[4];
        String phone = f[5];
        String hash = f[6];
        String salt = f[7];
        boolean active = parseBoolean(f[8], "active");

        User user;
        if ("STUDENT".equals(role)) {
            requireFields(f, 10, "STUDENT record");
            user = new Student(id, username, fullName, email, phone, hash, salt, f[9]);
        } else if ("VENDOR".equals(role)) {
            requireFields(f, 12, "VENDOR record");
            user = new Vendor(id, username, fullName, email, phone, hash, salt,
                    f[9], f[10], parseBoolean(f[11], "approved"));
        } else if ("ADMIN".equals(role)) {
            requireFields(f, 10, "ADMIN record");
            user = new Admin(id, username, fullName, email, phone, hash, salt, f[9]);
        } else {
            throw new InvalidDataException("unknown role: " + role);
        }
        user.setActive(active);
        return user;
    }

    private ServiceListing parseService(String line) {
        String[] f = splitEscaped(line);
        requireFields(f, 11, "service record");
        ServiceListing service = new ServiceListing(
                parseInt(f[0], "id"),
                parseInt(f[1], "vendorId"),
                f[2], f[3],
                ServiceCategory.fromText(f[4]),
                parseDouble(f[5], "price"),
                f[6], f[7], f[8],
                parseInt(f[9], "durationMinutes"));
        service.setAvailable(parseBoolean(f[10], "available"));
        return service;
    }

    private Booking parseBooking(String line) {
        String[] f = splitEscaped(line);
        requireFields(f, 9, "booking record");
        Booking booking = new Booking(
                parseInt(f[0], "id"),
                parseInt(f[1], "studentId"),
                parseInt(f[2], "serviceId"),
                parseInt(f[3], "vendorId"),
                f[4], f[5], f[6],
                parseDouble(f[8], "totalPrice"));
        booking.restoreStatus(BookingStatus.fromText(f[7]));
        return booking;
    }

    private Errand parseErrand(String line) {
        String[] f = splitEscaped(line);
        requireFields(f, 8, "errand record");
        Errand errand = new Errand(
                parseInt(f[0], "id"),
                parseInt(f[1], "studentId"),
                f[2],
                ErrandPriority.fromText(f[3]),
                f[4],
                parseInt(f[5], "durationMinutes"),
                f[6]);
        if (parseBoolean(f[7], "completed")) {
            errand.markCompleted();
        }
        return errand;
    }

    private Review parseReview(String line) {
        String[] f = splitEscaped(line);
        requireFields(f, 7, "review record");
        return new Review(
                parseInt(f[0], "id"),
                parseInt(f[1], "bookingId"),
                parseInt(f[2], "studentId"),
                parseInt(f[3], "vendorId"),
                parseInt(f[4], "serviceId"),
                parseInt(f[5], "rating"),
                f[6]);
    }

    // ------------------------------------------------------------ file I/O

    private String[] readDataLines(Path file) {
        String[] buffer = new String[64];
        int count = 0;
        try (BufferedReader reader = new BufferedReader(
                new FileReader(file.toFile(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (count == buffer.length) {
                    String[] bigger = new String[buffer.length * 2];
                    for (int i = 0; i < count; i++) {
                        bigger[i] = buffer[i];
                    }
                    buffer = bigger;
                }
                buffer[count] = line;
                count++;
            }
        } catch (IOException ex) {
            throw new FileStorageException(
                    "Could not read " + file.getFileName() + ": " + ex.getMessage(), ex);
        }
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = buffer[i];
        }
        return result;
    }

    /**
     * Write to <file>.tmp, copy the old file to <file>.bak, then move the temp
     * file over the original. A failure at any point leaves the original intact.
     */
    private void writeSafely(Path target, String[] lines, int lineCount) {
        Path temp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        try {
            try (BufferedWriter writer = new BufferedWriter(
                    new FileWriter(temp.toFile(), StandardCharsets.UTF_8))) {
                for (int i = 0; i < lineCount; i++) {
                    writer.write(lines[i]);
                    writer.newLine();
                }
            }
            if (Files.exists(target)) {
                Path backup = target.resolveSibling(target.getFileName().toString() + ".bak");
                Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
            }
            try {
                Files.move(temp, target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // the original file is untouched; nothing else we can do here
            }
            throw new FileStorageException(
                    "Could not save " + target.getFileName() + ": " + ex.getMessage(), ex);
        }
    }

    private void createIfMissing(Path file, String... headerLines) throws IOException {
        if (Files.exists(file)) {
            return;
        }
        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(file.toFile(), StandardCharsets.UTF_8))) {
            for (int i = 0; i < headerLines.length; i++) {
                writer.write(headerLines[i]);
                writer.newLine();
            }
        }
    }

    // ------------------------------------------------------------- escaping

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\':
                    out.append("\\\\");
                    break;
                case '|':
                    out.append("\\|");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                default:
                    out.append(c);
            }
        }
        return out.toString();
    }

    private String unescape(String value) {
        StringBuilder out = new StringBuilder();
        boolean escaped = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (escaped) {
                switch (c) {
                    case 'n':
                        out.append('\n');
                        break;
                    case 'r':
                        out.append('\r');
                        break;
                    case '\\':
                        out.append('\\');
                        break;
                    case '|':
                        out.append('|');
                        break;
                    default:
                        throw new InvalidDataException("unknown escape sequence \\" + c + ".");
                }
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else {
                out.append(c);
            }
        }
        if (escaped) {
            throw new InvalidDataException("record ends with an incomplete escape character.");
        }
        return out.toString();
    }

    /** Splits on unescaped '|', then unescapes every field. */
    private String[] splitEscaped(String line) {
        int fieldCount = 1;
        boolean escaped = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (escaped) {
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '|') {
                fieldCount++;
            }
        }
        if (escaped) {
            throw new InvalidDataException("record ends with an incomplete escape character.");
        }

        String[] raw = new String[fieldCount];
        int index = 0;
        StringBuilder current = new StringBuilder();
        escaped = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (escaped) {
                current.append('\\').append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '|') {
                raw[index] = current.toString();
                index++;
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        raw[index] = current.toString();

        for (int i = 0; i < raw.length; i++) {
            raw[i] = unescape(raw[i]);
        }
        return raw;
    }

    private void addField(StringBuilder line, String value) {
        if (line.length() > 0) {
            line.append('|');
        }
        line.append(escape(value));
    }

    // -------------------------------------------------------------- helpers

    private void requireFields(String[] fields, int expected, String recordType) {
        if (fields.length != expected) {
            throw new InvalidDataException(recordType + " expects " + expected
                    + " fields but found " + fields.length + ".");
        }
    }

    private int parseInt(String value, String fieldName) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new InvalidDataException(fieldName + " is not a valid integer: " + value);
        }
    }

    private double parseDouble(String value, String fieldName) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ex) {
            throw new InvalidDataException(fieldName + " is not a valid number: " + value);
        }
    }

    private boolean parseBoolean(String value, String fieldName) {
        String clean = value.trim();
        if ("true".equalsIgnoreCase(clean)) {
            return true;
        }
        if ("false".equalsIgnoreCase(clean)) {
            return false;
        }
        throw new InvalidDataException(fieldName + " must be true or false.");
    }

    private String formatPrice(double price) {
        return String.format(Locale.ROOT, "%.2f", price);
    }

    private User[] copyUsers(User[] source, int count) {
        User[] result = new User[count];
        for (int i = 0; i < count; i++) {
            result[i] = source[i];
        }
        return result;
    }

    private ServiceListing[] copyServices(ServiceListing[] source, int count) {
        ServiceListing[] result = new ServiceListing[count];
        for (int i = 0; i < count; i++) {
            result[i] = source[i];
        }
        return result;
    }

    private Booking[] copyBookings(Booking[] source, int count) {
        Booking[] result = new Booking[count];
        for (int i = 0; i < count; i++) {
            result[i] = source[i];
        }
        return result;
    }

    private Errand[] copyErrands(Errand[] source, int count) {
        Errand[] result = new Errand[count];
        for (int i = 0; i < count; i++) {
            result[i] = source[i];
        }
        return result;
    }

    private Review[] copyReviews(Review[] source, int count) {
        Review[] result = new Review[count];
        for (int i = 0; i < count; i++) {
            result[i] = source[i];
        }
        return result;
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    /** Number of records skipped by the most recent load method. */
    public int getLastSkippedRecords() {
        return lastSkippedRecords;
    }
}
