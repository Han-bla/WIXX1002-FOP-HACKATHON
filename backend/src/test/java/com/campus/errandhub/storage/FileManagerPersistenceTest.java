package com.campus.errandhub.storage;

import com.campus.errandhub.manager.BookingManager;
import com.campus.errandhub.manager.ErrandManager;
import com.campus.errandhub.manager.ReviewManager;
import com.campus.errandhub.manager.ServiceManager;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.Booking;
import com.campus.errandhub.model.BookingStatus;
import com.campus.errandhub.model.ErrandPriority;
import com.campus.errandhub.model.ServiceCategory;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.Student;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;
import com.campus.errandhub.util.PasswordHasher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileManagerPersistenceTest {

    @TempDir
    Path tempDir;

    private FileManager newFileManager() {
        return new FileManager(tempDir.resolve("data").toString());
    }

    @Test
    void createsAllFiveFilesWithHeaders() {
        FileManager fileManager = newFileManager();
        Path data = fileManager.getDataDirectory();

        assertTrue(Files.exists(data.resolve("users.txt")));
        assertTrue(Files.exists(data.resolve("services.txt")));
        assertTrue(Files.exists(data.resolve("bookings.txt")));
        assertTrue(Files.exists(data.resolve("errands.txt")));
        assertTrue(Files.exists(data.resolve("reviews.txt")));
    }

    @Test
    void savesAndReloadsEveryEntity() throws IOException {
        FileManager fileManager = newFileManager();
        UserManager users = new UserManager(fileManager);
        ServiceManager services = new ServiceManager(fileManager);
        BookingManager bookings = new BookingManager(fileManager);
        ErrandManager errands = new ErrandManager(fileManager);
        ReviewManager reviews = new ReviewManager(fileManager);

        String studentSalt = PasswordHasher.newSalt();
        String vendorSalt = PasswordHasher.newSalt();
        Student student = users.registerStudent("ali", "Ali Rahman", "ali@campus.edu",
                "0123456789", PasswordHasher.hash("Student@123", studentSalt),
                studentSalt, "A1001");
        Vendor vendor = users.registerVendor("printshop", "Campus Print", "print@campus.edu",
                "0199999999", PasswordHasher.hash("Vendor@123", vendorSalt),
                vendorSalt, "Campus Print", "Block A");

        ServiceListing service = services.addService(vendor.getId(), "A4 Printing",
                "Prints | binds\nand more \\ fast", ServiceCategory.PRINTING,
                0.20, "Block A", "08:00", "18:00", 10);

        Booking booking = bookings.createBooking(student.getId(), service.getId(),
                vendor.getId(), "2026-12-01", "10:00", "Handle | with care", 8.00);
        bookings.updateStatus(booking.getId(), BookingStatus.ACCEPTED);
        bookings.updateStatus(booking.getId(), BookingStatus.IN_PROGRESS);
        bookings.updateStatus(booking.getId(), BookingStatus.READY_FOR_COLLECTION);
        bookings.updateStatus(booking.getId(), BookingStatus.COMPLETED);

        reviews.addReview(booking, 5, "Great | fast\nservice");
        errands.addErrand(student.getId(), "Collect parcel", ErrandPriority.HIGH,
                "Block C", 15, "09:00");

        // ---- simulate an application restart with fresh objects ----
        FileManager restarted = newFileManager();
        UserManager users2 = new UserManager(restarted);
        ServiceManager services2 = new ServiceManager(restarted);
        BookingManager bookings2 = new BookingManager(restarted);
        ErrandManager errands2 = new ErrandManager(restarted);
        ReviewManager reviews2 = new ReviewManager(restarted);

        new DataLoader(restarted, users2, services2, bookings2, errands2, reviews2).loadAll();

        assertEquals(2, users2.getUserCount());
        assertEquals("A1001", ((Student) users2.findById(student.getId())).getStudentNumber());
        assertEquals("Campus Print", ((Vendor) users2.findById(vendor.getId())).getBusinessName());

        assertEquals(1, services2.getServiceCount());
        ServiceListing reloadedService = services2.findById(service.getId());
        assertEquals("A4 Printing", reloadedService.getTitle());
        assertTrue(reloadedService.getDescription().contains("|"));
        assertTrue(reloadedService.getDescription().contains("\n"));
        assertTrue(reloadedService.getDescription().contains("\\"));

        Booking reloadedBooking = bookings2.findById(booking.getId());
        assertEquals(BookingStatus.COMPLETED, reloadedBooking.getStatus());
        assertEquals("Handle | with care", reloadedBooking.getNotes());
        assertEquals(8.00, reloadedBooking.getTotalPrice(), 0.0001);

        assertEquals(1, errands2.findByStudent(student.getId()).length);
        assertEquals("Collect parcel", errands2.findByStudent(student.getId())[0].getTitle());

        assertEquals(1, reviews2.getReviewCount());
        assertEquals(5, reviews2.findByBooking(booking.getId()).getRating());
        assertTrue(reviews2.findByBooking(booking.getId()).getComment().contains("|"));

        // ---- security: the file must not contain the plain password ----
        String usersFile = Files.readString(
                restarted.getDataDirectory().resolve("users.txt"), StandardCharsets.UTF_8);
        assertFalse(usersFile.contains("Student@123"));
        assertFalse(usersFile.contains("Vendor@123"));
    }

    @Test
    void corruptedRecordIsSkippedAndValidOneSurvives() throws IOException {
        FileManager fileManager = newFileManager();
        Path usersFile = fileManager.getDataDirectory().resolve("users.txt");

        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("Student@123", salt);
        String valid = "1|STUDENT|ali|Ali|ali@campus.edu|0123456789|" + hash + "|"
                + salt + "|true|A1001";
        String corrupted = "2|STUDENT|this line is missing fields";

        Files.writeString(usersFile,
                "# header\n" + valid + "\n" + corrupted + "\n",
                StandardCharsets.UTF_8);

        User[] loaded = fileManager.loadUsers();

        assertEquals(1, loaded.length);
        assertEquals("ali", loaded[0].getUsername());
        assertEquals(1, fileManager.getLastSkippedRecords());
    }

    @Test
    void emptyFileLoadsAsEmptyArray() throws IOException {
        FileManager fileManager = newFileManager();
        Path usersFile = fileManager.getDataDirectory().resolve("users.txt");
        Files.writeString(usersFile, "", StandardCharsets.UTF_8);

        assertEquals(0, fileManager.loadUsers().length);
    }

    @Test
    void backupExistsAndNoTempFileIsLeftBehind() {
        FileManager fileManager = newFileManager();
        UserManager users = new UserManager(fileManager);
        String salt = PasswordHasher.newSalt();
        users.registerStudent("ali", "Ali", "ali@campus.edu", "0123456789",
                PasswordHasher.hash("Student@123", salt), salt, "A1001");

        Path data = fileManager.getDataDirectory();
        assertTrue(Files.exists(data.resolve("users.txt.bak")));
        assertFalse(Files.exists(data.resolve("users.txt.tmp")));
    }

    @Test
    void idsContinueAfterReload() {
        FileManager first = newFileManager();
        UserManager firstUsers = new UserManager(first);
        String salt1 = PasswordHasher.newSalt();
        Student original = firstUsers.registerStudent("ali", "Ali", "ali@campus.edu",
                "0123456789", PasswordHasher.hash("Student@123", salt1), salt1, "A1001");
        assertEquals(1, original.getId());

        FileManager restarted = newFileManager();
        UserManager secondUsers = new UserManager(restarted);
        User[] loaded = restarted.loadUsers();
        for (int i = 0; i < loaded.length; i++) {
            secondUsers.addLoadedUser(loaded[i]);
        }

        String salt2 = PasswordHasher.newSalt();
        Student next = secondUsers.registerStudent("bala", "Bala", "bala@campus.edu",
                "0123456789", PasswordHasher.hash("Student@123", salt2), salt2, "A1002");
        assertEquals(2, next.getId());
    }

    @Test
    void deactivationSurvivesRestart() {
        FileManager first = newFileManager();
        UserManager firstUsers = new UserManager(first);
        String salt = PasswordHasher.newSalt();
        Student student = firstUsers.registerStudent("ali", "Ali", "ali@campus.edu",
                "0123456789", PasswordHasher.hash("Student@123", salt), salt, "A1001");

        firstUsers.deactivateUser(student.getId());

        FileManager restarted = newFileManager();
        User[] loaded = restarted.loadUsers();
        assertEquals(1, loaded.length);
        assertFalse(loaded[0].isActive());
        assertNotNull(loaded[0]);
    }
}
