package com.campus.errandhub.demo;

import com.campus.errandhub.manager.BookingManager;
import com.campus.errandhub.manager.ReviewManager;
import com.campus.errandhub.manager.ServiceManager;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.Booking;
import com.campus.errandhub.model.BookingStatus;
import com.campus.errandhub.model.ErrandPlan;
import com.campus.errandhub.model.Review;
import com.campus.errandhub.model.ServiceCategory;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.Student;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;

/**
 * Phase 2 demonstration. This is NOT part of the REST API and NOT a replacement
 * for the React GUI - it simply prints the OOP model so the team can see
 * inheritance, polymorphism and the booking rules working.
 *
 * Run it from IntelliJ by right-clicking main() and choosing Run,
 * or from the backend folder with:
 *   mvnw.cmd -q compile
 *   java -cp target\classes com.campus.errandhub.demo.Phase2Demo
 */
public class Phase2Demo {

    public static void main(String[] args) {
        UserManager userManager = new UserManager();
        ServiceManager serviceManager = new ServiceManager();
        BookingManager bookingManager = new BookingManager();
        ReviewManager reviewManager = new ReviewManager();

        Student student = userManager.registerStudent("ali", "Ali Rahman",
                "ali@campus.edu", "0123456789", "demo-hash", "demo-salt", "A1001");
        Vendor vendor = userManager.registerVendor("printshop", "Campus Print Sdn Bhd",
                "print@campus.edu", "0199999999", "demo-hash", "demo-salt",
                "Campus Print", "Block A");
        userManager.registerAdmin("admin", "Siti Aminah", "admin@campus.edu",
                "0188888888", "demo-hash", "demo-salt", "Student Affairs");

        System.out.println("--- 1. Users stored in one polymorphic User[] array ---");
        User[] users = userManager.findAll();
        for (int i = 0; i < users.length; i++) {
            System.out.println(users[i].displayProfile());
        }

        System.out.println("--- 2. Vendor owns a service listing (linked by vendorId) ---");
        ServiceListing listing = serviceManager.addService(vendor.getId(),
                "A4 Printing", "Black and white A4 printing",
                ServiceCategory.PRINTING, 0.20, "Block A", "08:00", "18:00", 10);
        System.out.println(listing);
        System.out.println("Open at 09:00? " + listing.isOpenAt("09:00"));

        System.out.println("--- 3. Student books the service and the status changes ---");
        Booking booking = bookingManager.createBooking(student.getId(), listing.getId(),
                vendor.getId(), "2026-12-01", "10:00", "Print 40 pages", 8.00);
        System.out.println(booking);
        bookingManager.updateStatus(booking.getId(), BookingStatus.ACCEPTED);
        bookingManager.updateStatus(booking.getId(), BookingStatus.IN_PROGRESS);
        bookingManager.updateStatus(booking.getId(), BookingStatus.READY_FOR_COLLECTION);
        bookingManager.updateStatus(booking.getId(), BookingStatus.COMPLETED);
        System.out.println(booking);

        System.out.println("--- 4. Completed booking receives one review ---");
        Review review = reviewManager.addReview(booking, 5, "Fast and friendly");
        System.out.println(review);
        System.out.println("Average vendor rating: "
                + reviewManager.getAverageRatingForVendor(vendor.getId()));

        System.out.println("--- 5. Errand plan holds an array of stops ---");
        ErrandPlan plan = new ErrandPlan(student.getId(), "2026-12-01T18:00", 4);
        plan.addStop(1, "09:00", 0, 15);
        plan.addStop(2, "09:20", 5, 10);
        plan.addStop(3, "09:35", 8, 20);
        plan.setFeasible(true);
        plan.setMessage("All errands fit before the 18:00 deadline.");
        System.out.println(plan.displayPlan());
    }
}
