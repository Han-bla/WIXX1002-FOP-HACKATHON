package com.campus.errandhub.service;

import com.campus.errandhub.dto.auth.AuthResponse;
import com.campus.errandhub.dto.auth.RegisterRequest;
import com.campus.errandhub.dto.service.AvailabilityResponse;
import com.campus.errandhub.dto.service.CreateServiceRequest;
import com.campus.errandhub.dto.service.ServiceListResponse;
import com.campus.errandhub.dto.service.ServiceResponse;
import com.campus.errandhub.dto.service.UpdateServiceRequest;
import com.campus.errandhub.exception.AccessDeniedException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.ServiceNotFoundException;
import com.campus.errandhub.exception.ServiceUnavailableException;
import com.campus.errandhub.manager.BookingManager;
import com.campus.errandhub.manager.ServiceManager;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.User;
import com.campus.errandhub.security.SessionManager;
import com.campus.errandhub.storage.FileManager;
import com.campus.errandhub.util.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceCatalogServiceTest {

    @TempDir
    Path tempDir;

    private FileManager fileManager;
    private UserManager userManager;
    private ServiceManager serviceManager;
    private BookingManager bookingManager;
    private AuthenticationService authService;
    private ServiceCatalogService catalogService;

    @BeforeEach
    void setUp() {
        fileManager = new FileManager(tempDir.resolve("data").toString());
        userManager = new UserManager(fileManager);
        serviceManager = new ServiceManager(fileManager);
        bookingManager = new BookingManager(fileManager);
        authService = new AuthenticationService(userManager, new SessionManager());
        catalogService = new ServiceCatalogService(
                serviceManager, userManager, bookingManager, authService);
    }

    private User registerVendor(String username) {
        RegisterRequest request = new RegisterRequest();
        request.setRole("VENDOR");
        request.setUsername(username);
        request.setPassword("Vendor@123");
        request.setFullName("Campus Print");
        request.setEmail(username + "@campus.edu");
        request.setPhone("0199999999");
        request.setBusinessName("Campus Print");
        request.setBusinessLocation("Block A");
        AuthResponse response = authService.register(request);
        return userManager.findById(response.getUser().getId());
    }

    private User registerStudent(String username) {
        RegisterRequest request = new RegisterRequest();
        request.setRole("STUDENT");
        request.setUsername(username);
        request.setPassword("Student@123");
        request.setFullName("Ali Rahman");
        request.setEmail(username + "@campus.edu");
        request.setPhone("0123456789");
        request.setStudentNumber("A1001");
        AuthResponse response = authService.register(request);
        return userManager.findById(response.getUser().getId());
    }

    private User registerAdmin(String username) {
        String salt = PasswordHasher.newSalt();
        return userManager.registerAdmin(username, "Admin User",
                username + "@campus.edu", "0188888888",
                PasswordHasher.hash("Admin@123", salt), salt, "Student Affairs");
    }

    private CreateServiceRequest serviceRequest(String title, String category,
                                                double price, String location,
                                                String open, String close, int duration) {
        CreateServiceRequest request = new CreateServiceRequest();
        request.setTitle(title);
        request.setDescription(title + " description");
        request.setCategory(category);
        request.setPrice(price);
        request.setLocation(location);
        request.setOpenTime(open);
        request.setCloseTime(close);
        request.setDurationMinutes(duration);
        return request;
    }

    private UpdateServiceRequest updateRequest(String title, String category,
                                               double price, String location,
                                               String open, String close,
                                               int duration, Boolean available) {
        UpdateServiceRequest request = new UpdateServiceRequest();
        request.setTitle(title);
        request.setDescription(title + " updated description");
        request.setCategory(category);
        request.setPrice(price);
        request.setLocation(location);
        request.setOpenTime(open);
        request.setCloseTime(close);
        request.setDurationMinutes(duration);
        request.setAvailable(available);
        return request;
    }

    @Test
    void vendorCreatesListingWithItsOwnId() {
        User vendor = registerVendor("printshop");

        ServiceResponse response = catalogService.create(vendor,
                serviceRequest("A4 Printing", "PRINTING", 5.00,
                        "Block A", "08:00", "18:00", 10));

        assertEquals(1, response.getId());
        assertEquals(vendor.getId(), response.getVendorId());
        assertEquals("Campus Print", response.getVendorName());
        assertEquals("PRINTING", response.getCategory());
        assertEquals(5.00, response.getPrice(), 0.0001);
        assertTrue(response.isAvailable());
    }

    @Test
    void studentCannotCreateListing() {
        User student = registerStudent("ali");
        assertThrows(AccessDeniedException.class, () -> catalogService.create(student,
                serviceRequest("A4 Printing", "PRINTING", 5.00,
                        "Block A", "08:00", "18:00", 10)));
    }

    @Test
    void vendorCannotEditOrDeleteAnotherVendorsListing() {
        User owner = registerVendor("owner");
        User other = registerVendor("other");
        ServiceResponse listing = catalogService.create(owner,
                serviceRequest("A4 Printing", "PRINTING", 5.00,
                        "Block A", "08:00", "18:00", 10));

        assertThrows(AccessDeniedException.class, () -> catalogService.update(other,
                listing.getId(), updateRequest("Hacked", "PRINTING", 1.00,
                        "Block A", "08:00", "18:00", 10, true)));
        assertThrows(AccessDeniedException.class, () -> catalogService.delete(
                other, listing.getId(), false));
    }

    @Test
    void updateReplacesAllEditableFieldsAndPersists() {
        User vendor = registerVendor("printshop");
        ServiceResponse created = catalogService.create(vendor,
                serviceRequest("A4 Printing", "PRINTING", 5.00,
                        "Block A", "08:00", "18:00", 10));

        ServiceResponse updated = catalogService.update(vendor, created.getId(),
                updateRequest("Colour Printing", "PRINTING", 7.50,
                        "Block B", "09:00", "17:00", 15, false));

        assertEquals("Colour Printing", updated.getTitle());
        assertEquals(7.50, updated.getPrice(), 0.0001);
        assertEquals("Block B", updated.getLocation());
        assertEquals("09:00", updated.getOpenTime());
        assertEquals("17:00", updated.getCloseTime());
        assertEquals(15, updated.getDurationMinutes());
        assertFalse(updated.isAvailable());

        // Reload from disk to prove the update was saved, not just changed in memory.
        FileManager restarted = new FileManager(tempDir.resolve("data").toString());
        ServiceManager restartedServices = new ServiceManager(restarted);
        ServiceListing[] loaded = restarted.loadServices();
        for (int i = 0; i < loaded.length; i++) {
            restartedServices.addLoadedService(loaded[i]);
        }
        ServiceListing saved = restartedServices.findById(created.getId());
        assertEquals("Colour Printing", saved.getTitle());
        assertEquals(7.50, saved.getPrice(), 0.0001);
        assertFalse(saved.isAvailable());
    }

    @Test
    void softDeleteDeactivatesAndKeepsRecord() {
        User vendor = registerVendor("printshop");
        ServiceResponse created = catalogService.create(vendor,
                serviceRequest("A4 Printing", "PRINTING", 5.00,
                        "Block A", "08:00", "18:00", 10));

        catalogService.delete(vendor, created.getId(), false);

        assertEquals(1, serviceManager.getServiceCount());
        assertFalse(serviceManager.findById(created.getId()).isAvailable());
    }

    @Test
    void hardDeleteIsAdminOnlyAndBlockedByBookingHistory() {
        User vendor = registerVendor("printshop");
        User student = registerStudent("ali");
        User admin = registerAdmin("admin");
        ServiceResponse created = catalogService.create(vendor,
                serviceRequest("A4 Printing", "PRINTING", 5.00,
                        "Block A", "08:00", "18:00", 10));

        assertThrows(AccessDeniedException.class,
                () -> catalogService.delete(vendor, created.getId(), true));

        catalogService.delete(admin, created.getId(), true);
        assertEquals(0, serviceManager.getServiceCount());

        ServiceResponse booked = catalogService.create(vendor,
                serviceRequest("Binding", "PRINTING", 3.00,
                        "Block A", "08:00", "18:00", 10));
        bookingManager.createBooking(student.getId(), booked.getId(), vendor.getId(),
                "2026-12-01", "10:00", "", 3.00);

        assertThrows(ServiceUnavailableException.class,
                () -> catalogService.delete(admin, booked.getId(), true));
        assertEquals(1, serviceManager.getServiceCount());
    }

    @Test
    void searchFiltersKeywordCategoryPriceAvailabilityAndVendor() {
        User vendor = registerVendor("printshop");
        ServiceResponse printing = catalogService.create(vendor,
                serviceRequest("A4 Printing", "PRINTING", 5.00,
                        "Block A", "08:00", "18:00", 10));
        catalogService.create(vendor,
                serviceRequest("Laundry Wash", "LAUNDRY", 10.00,
                        "Block B", "08:00", "18:00", 30));
        catalogService.create(vendor,
                serviceRequest("Parcel Pickup", "PARCEL", 15.00,
                        "Block C", "08:00", "18:00", 20));

        assertEquals(1, catalogService.search("print", null, null,
                null, null, null, null).getCount());
        assertEquals(1, catalogService.search(null, "LAUNDRY", null,
                null, null, null, null).getCount());
        assertEquals(1, catalogService.search(null, null, null,
                6.0, 12.0, null, null).getCount());
        assertEquals(1, catalogService.search(null, null, "Block B",
                null, null, null, null).getCount());
        assertEquals(3, catalogService.search(null, null, null,
                null, null, null, vendor.getId()).getCount());

        catalogService.delete(vendor, printing.getId(), false);
        assertEquals(2, catalogService.search(null, null, null,
                null, null, null, null).getCount());
        assertEquals(3, catalogService.search(null, null, null,
                null, null, Boolean.FALSE, null).getCount());
    }

    @Test
    void invalidPriceRangeIsRejected() {
        assertThrows(InvalidDataException.class, () -> catalogService.search(
                null, null, null, 10.0, 5.0, null, null));
    }

    @Test
    void invalidCategoryIsRejected() {
        assertThrows(InvalidDataException.class, () -> catalogService.search(
                null, "NOT_A_CATEGORY", null, null, null, null, null));
    }

    @Test
    void availabilityChecksOpeningHoursAndSwitch() {
        User vendor = registerVendor("printshop");
        ServiceResponse created = catalogService.create(vendor,
                serviceRequest("A4 Printing", "PRINTING", 5.00,
                        "Block A", "08:00", "18:00", 10));

        AvailabilityResponse open = catalogService.checkAvailability(created.getId(), "10:00");
        assertTrue(open.isAvailable());
        assertTrue(open.isOpenAtRequestedTime());

        AvailabilityResponse closed = catalogService.checkAvailability(created.getId(), "20:00");
        assertFalse(closed.isOpenAtRequestedTime());
        assertTrue(closed.getMessage().contains("closed"));

        catalogService.delete(vendor, created.getId(), false);
        AvailabilityResponse off = catalogService.checkAvailability(created.getId(), "10:00");
        assertFalse(off.isAvailable());
        assertTrue(off.getMessage().contains("unavailable"));
    }

    @Test
    void missingServiceThrowsNotFound() {
        assertThrows(ServiceNotFoundException.class, () -> catalogService.getById(999));
    }

    @Test
    void getByIdIncludesVendorBusinessName() {
        User vendor = registerVendor("printshop");
        ServiceResponse created = catalogService.create(vendor,
                serviceRequest("A4 Printing", "PRINTING", 5.00,
                        "Block A", "08:00", "18:00", 10));

        ServiceResponse loaded = catalogService.getById(created.getId());
        assertEquals("Campus Print", loaded.getVendorName());
    }
}
