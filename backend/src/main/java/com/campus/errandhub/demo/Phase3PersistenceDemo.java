package com.campus.errandhub.demo;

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
import com.campus.errandhub.model.Vendor;
import com.campus.errandhub.storage.DataLoader;
import com.campus.errandhub.storage.FileManager;
import com.campus.errandhub.util.PasswordHasher;

/**
 * Phase 3 persistence demonstration. It uses the REAL data directory, so the
 * records it writes are the ones Spring Boot loads on its next start.
 *
 * Run it twice to see that the second run starts by loading the first run's
 * records and that ids continue instead of restarting at 1.
 *
 * From the backend folder:
 *   mvnw.cmd -q compile
 *   java -cp target\classes com.campus.errandhub.demo.Phase3PersistenceDemo
 */
public class Phase3PersistenceDemo {

    public static void main(String[] args) {
        String dataDirectory = args.length > 0 ? args[0] : "data";

        FileManager fileManager = new FileManager(dataDirectory);
        UserManager userManager = new UserManager(fileManager);
        ServiceManager serviceManager = new ServiceManager(fileManager);
        BookingManager bookingManager = new BookingManager(fileManager);
        ErrandManager errandManager = new ErrandManager(fileManager);
        ReviewManager reviewManager = new ReviewManager(fileManager);

        // Same startup step Spring Boot performs.
        DataLoader loader = new DataLoader(fileManager, userManager, serviceManager,
                bookingManager, errandManager, reviewManager);
        loader.loadAll();

        System.out.println("--- Before this run ---");
        System.out.println("users=" + userManager.getUserCount()
                + ", services=" + serviceManager.getServiceCount()
                + ", bookings=" + bookingManager.getBookingCount()
                + ", errands=" + errandManager.getErrandCount()
                + ", reviews=" + reviewManager.getReviewCount());

        String suffix = String.valueOf(System.currentTimeMillis() % 1_000_000L);
        String studentSalt = PasswordHasher.newSalt();
        String vendorSalt = PasswordHasher.newSalt();

        Student student = userManager.registerStudent(
                "demo" + suffix, "Demo Student " + suffix,
                "demo" + suffix + "@campus.edu", "0123456789",
                PasswordHasher.hash("Student@123", studentSalt), studentSalt, "S" + suffix);

        Vendor vendor = userManager.registerVendor(
                "shop" + suffix, "Demo Vendor " + suffix,
                "shop" + suffix + "@campus.edu", "0199999999",
                PasswordHasher.hash("Vendor@123", vendorSalt), vendorSalt,
                "Demo Print Shop " + suffix, "Block A");

        ServiceListing service = serviceManager.addService(
                vendor.getId(), "A4 Printing", "Black and white printing | binding",
                ServiceCategory.PRINTING, 0.20, "Block A", "08:00", "18:00", 10);

        Booking booking = bookingManager.createBooking(
                student.getId(), service.getId(), vendor.getId(),
                "2026-12-01", "10:00", "Print 40 pages", 8.00);
        bookingManager.updateStatus(booking.getId(), BookingStatus.ACCEPTED);
        bookingManager.updateStatus(booking.getId(), BookingStatus.IN_PROGRESS);
        bookingManager.updateStatus(booking.getId(), BookingStatus.READY_FOR_COLLECTION);
        bookingManager.updateStatus(booking.getId(), BookingStatus.COMPLETED);

        reviewManager.addReview(booking, 5, "Fast and friendly");
        errandManager.addErrand(student.getId(), "Collect parcel",
                ErrandPriority.HIGH, "Block C", 15, "09:00");

        System.out.println("--- After this run ---");
        System.out.println("users=" + userManager.getUserCount()
                + ", services=" + serviceManager.getServiceCount()
                + ", bookings=" + bookingManager.getBookingCount()
                + ", errands=" + errandManager.getErrandCount()
                + ", reviews=" + reviewManager.getReviewCount());
        System.out.println("New ids: student=" + student.getId()
                + ", vendor=" + vendor.getId()
                + ", service=" + service.getId()
                + ", booking=" + booking.getId());
        System.out.println("Files written to: " + fileManager.getDataDirectory());
        System.out.println("Run this again: the next run will load these records first.");
    }
}
