package com.campus.errandhub.storage;

import com.campus.errandhub.manager.BookingManager;
import com.campus.errandhub.manager.ErrandManager;
import com.campus.errandhub.manager.ReviewManager;
import com.campus.errandhub.manager.ServiceManager;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.Booking;
import com.campus.errandhub.model.Errand;
import com.campus.errandhub.model.Review;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.User;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

/**
 * Runs once when Spring Boot starts, before any request is served.
 *
 * <p>It reads every text file and restores the managers' arrays. Each record is
 * added through addLoadedX(), which does NOT write the file again. A duplicate
 * or invalid record is reported and skipped so one bad line cannot stop startup.</p>
 */
@Component
public class DataLoader {

    private final FileManager fileManager;
    private final UserManager userManager;
    private final ServiceManager serviceManager;
    private final BookingManager bookingManager;
    private final ErrandManager errandManager;
    private final ReviewManager reviewManager;

    public DataLoader(FileManager fileManager,
                      UserManager userManager,
                      ServiceManager serviceManager,
                      BookingManager bookingManager,
                      ErrandManager errandManager,
                      ReviewManager reviewManager) {
        this.fileManager = fileManager;
        this.userManager = userManager;
        this.serviceManager = serviceManager;
        this.bookingManager = bookingManager;
        this.errandManager = errandManager;
        this.reviewManager = reviewManager;
    }

    @PostConstruct
    public void loadAll() {
        fileManager.ensureDataFiles();

        int users = loadUsers();
        int services = loadServices();
        int bookings = loadBookings();
        int errands = loadErrands();
        int reviews = loadReviews();

        System.out.println("[DataLoader] Data directory: " + fileManager.getDataDirectory());
        System.out.println("[DataLoader] Loaded " + users + " users, " + services
                + " services, " + bookings + " bookings, " + errands
                + " errands, " + reviews + " reviews.");
    }

    private int loadUsers() {
        User[] loaded = fileManager.loadUsers();
        int count = 0;
        for (int i = 0; i < loaded.length; i++) {
            try {
                userManager.addLoadedUser(loaded[i]);
                count++;
            } catch (RuntimeException ex) {
                System.err.println("[DataLoader] user record skipped: " + ex.getMessage());
            }
        }
        return count;
    }

    private int loadServices() {
        ServiceListing[] loaded = fileManager.loadServices();
        int count = 0;
        for (int i = 0; i < loaded.length; i++) {
            try {
                serviceManager.addLoadedService(loaded[i]);
                count++;
            } catch (RuntimeException ex) {
                System.err.println("[DataLoader] service record skipped: " + ex.getMessage());
            }
        }
        return count;
    }

    private int loadBookings() {
        Booking[] loaded = fileManager.loadBookings();
        int count = 0;
        for (int i = 0; i < loaded.length; i++) {
            try {
                bookingManager.addLoadedBooking(loaded[i]);
                count++;
            } catch (RuntimeException ex) {
                System.err.println("[DataLoader] booking record skipped: " + ex.getMessage());
            }
        }
        return count;
    }

    private int loadErrands() {
        Errand[] loaded = fileManager.loadErrands();
        int count = 0;
        for (int i = 0; i < loaded.length; i++) {
            try {
                errandManager.addLoadedErrand(loaded[i]);
                count++;
            } catch (RuntimeException ex) {
                System.err.println("[DataLoader] errand record skipped: " + ex.getMessage());
            }
        }
        return count;
    }

    private int loadReviews() {
        Review[] loaded = fileManager.loadReviews();
        int count = 0;
        for (int i = 0; i < loaded.length; i++) {
            try {
                reviewManager.addLoadedReview(loaded[i]);
                count++;
            } catch (RuntimeException ex) {
                System.err.println("[DataLoader] review record skipped: " + ex.getMessage());
            }
        }
        return count;
    }
}
