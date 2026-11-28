package com.campus.errandhub.service;

import com.campus.errandhub.dto.auth.AuthResponse;
import com.campus.errandhub.dto.auth.RegisterRequest;
import com.campus.errandhub.dto.booking.BookingListResponse;
import com.campus.errandhub.dto.booking.BookingResponse;
import com.campus.errandhub.dto.booking.CreateBookingRequest;
import com.campus.errandhub.dto.service.CreateServiceRequest;
import com.campus.errandhub.dto.service.ServiceResponse;
import com.campus.errandhub.exception.AccessDeniedException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.ServiceUnavailableException;
import com.campus.errandhub.manager.BookingManager;
import com.campus.errandhub.manager.ServiceManager;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.User;
import com.campus.errandhub.security.SessionManager;
import com.campus.errandhub.storage.FileManager;
import com.campus.errandhub.util.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingServiceTest {

    @TempDir
    Path tempDir;

    private FileManager fileManager;
    private UserManager userManager;
    private ServiceManager serviceManager;
    private BookingManager bookingManager;
    private AuthenticationService authService;
    private ServiceCatalogService catalogService;
    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        fileManager = new FileManager(tempDir.resolve("data").toString());
        userManager = new UserManager(fileManager);
        serviceManager = new ServiceManager(fileManager);
        bookingManager = new BookingManager(fileManager);
        authService = new AuthenticationService(userManager, new SessionManager());
        catalogService = new ServiceCatalogService(
                serviceManager, userManager, bookingManager, authService);
        bookingService = new BookingService(
                bookingManager, serviceManager, userManager, authService);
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

    private User registerAdmin(String username) {
        String salt = PasswordHasher.newSalt();
        return userManager.registerAdmin(username, "Admin User",
                username + "@campus.edu", "0188888888",
                PasswordHasher.hash("Admin@123", salt), salt, "Student Affairs");
    }

    private ServiceResponse createService(User vendor, double price) {
        CreateServiceRequest request = new CreateServiceRequest();
        request.setTitle("A4 Printing");
        request.setDescription("Black and white A4 printing");
        request.setCategory("PRINTING");
        request.setPrice(price);
        request.setLocation("Block A");
        request.setOpenTime("08:00");
        request.setCloseTime("18:00");
        request.setDurationMinutes(10);
        return catalogService.create(vendor, request);
    }

    private CreateBookingRequest bookingRequest(int serviceId, String date, String time) {
        CreateBookingRequest request = new CreateBookingRequest();
        request.setServiceId(serviceId);
        request.setScheduledDate(date);
        request.setScheduledTime(time);
        request.setNotes("Print 40 pages");
        return request;
    }

    private String tomorrow() {
        return LocalDate.now().plusDays(1).toString();
    }

    @Test
    void studentCreatesBookingWithServerPriceAndOwnId() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);

        BookingResponse response = bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00"));

        assertEquals(student.getId(), response.getStudentId());
        assertEquals(service.getId(), response.getServiceId());
        assertEquals(vendor.getId(), response.getVendorId());
        assertEquals(8.00, response.getTotalPrice(), 0.0001);
        assertEquals("PENDING", response.getStatus());
        assertEquals("A4 Printing", response.getServiceTitle());
        assertEquals("Campus Print", response.getVendorName());
        assertArrayEquals(new String[]{"CANCELLED"}, response.getNextStatuses());
    }

    @Test
    void vendorCannotCreateBooking() {
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);

        assertThrows(AccessDeniedException.class, () -> bookingService.create(vendor,
                bookingRequest(service.getId(), tomorrow(), "10:00")));
    }

    @Test
    void unavailableServiceIsRejected() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);
        serviceManager.setAvailability(service.getId(), false);

        assertThrows(ServiceUnavailableException.class, () -> bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00")));
    }

    @Test
    void outsideOpeningHoursIsRejected() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);

        assertThrows(ServiceUnavailableException.class, () -> bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "19:00")));
    }

    @Test
    void pastDateIsRejected() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);

        String past = LocalDate.now().minusDays(1).toString();
        assertThrows(InvalidDataException.class, () -> bookingService.create(student,
                bookingRequest(service.getId(), past, "10:00")));
    }

    @Test
    void duplicateActiveBookingIsRejectedButFinalOneDoesNotBlock() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);
        String date = tomorrow();

        BookingResponse first = bookingService.create(student,
                bookingRequest(service.getId(), date, "10:00"));

        assertThrows(InvalidDataException.class, () -> bookingService.create(student,
                bookingRequest(service.getId(), date, "10:00")));

        bookingService.updateStatus(student, first.getId(), "CANCELLED");
        BookingResponse second = bookingService.create(student,
                bookingRequest(service.getId(), date, "10:00"));
        assertEquals("PENDING", second.getStatus());
    }

    @Test
    void studentSeesOnlyOwnBookingsButAdminSeesAny() {
        User student = registerStudent("ali");
        User other = registerStudent("bala");
        User admin = registerAdmin("admin");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);

        bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00"));

        assertThrows(AccessDeniedException.class,
                () -> bookingService.findByStudent(other, student.getId()));

        BookingListResponse own = bookingService.findByStudent(student, student.getId());
        assertEquals(1, own.getCount());

        BookingListResponse adminView = bookingService.findByStudent(admin, student.getId());
        assertEquals(1, adminView.getCount());
    }

    @Test
    void vendorSeesOnlyOwnBookings() {
        User student = registerStudent("ali");
        User owner = registerVendor("owner");
        User other = registerVendor("other");
        ServiceResponse service = createService(owner, 8.00);

        bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00"));

        assertThrows(AccessDeniedException.class,
                () -> bookingService.findByVendor(other, owner.getId()));

        BookingListResponse own = bookingService.findByVendor(owner, owner.getId());
        assertEquals(1, own.getCount());
        assertArrayEquals(new String[]{"ACCEPTED", "REJECTED", "CANCELLED"},
                own.getBookings()[0].getNextStatuses());
    }

    @Test
    void vendorCanAcceptAndAdvanceBookingThroughEveryStep() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);
        BookingResponse booking = bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00"));

        assertEquals("ACCEPTED", bookingService.updateStatus(
                vendor, booking.getId(), "ACCEPTED").getStatus());
        assertEquals("IN_PROGRESS", bookingService.updateStatus(
                vendor, booking.getId(), "IN_PROGRESS").getStatus());
        assertEquals("READY_FOR_COLLECTION", bookingService.updateStatus(
                vendor, booking.getId(), "READY_FOR_COLLECTION").getStatus());
        assertEquals("COMPLETED", bookingService.updateStatus(
                vendor, booking.getId(), "COMPLETED").getStatus());
    }

    @Test
    void wrongVendorCannotChangeStatus() {
        User student = registerStudent("ali");
        User owner = registerVendor("owner");
        User other = registerVendor("other");
        ServiceResponse service = createService(owner, 8.00);
        BookingResponse booking = bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00"));

        assertThrows(AccessDeniedException.class,
                () -> bookingService.updateStatus(other, booking.getId(), "ACCEPTED"));
    }

    @Test
    void studentCannotAcceptTheirOwnBooking() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);
        BookingResponse booking = bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00"));

        assertThrows(AccessDeniedException.class,
                () -> bookingService.updateStatus(student, booking.getId(), "ACCEPTED"));
    }

    @Test
    void studentCanCancelPendingBooking() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);
        BookingResponse booking = bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00"));

        BookingResponse cancelled = bookingService.updateStatus(
                student, booking.getId(), "CANCELLED");
        assertEquals("CANCELLED", cancelled.getStatus());
    }

    @Test
    void invalidTransitionIsRejectedEvenForVendor() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);
        BookingResponse booking = bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00"));

        assertThrows(InvalidDataException.class,
                () -> bookingService.updateStatus(vendor, booking.getId(), "COMPLETED"));
    }

    @Test
    void completedBookingCannotBeCancelled() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);
        BookingResponse booking = bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00"));

        bookingService.updateStatus(vendor, booking.getId(), "ACCEPTED");
        bookingService.updateStatus(vendor, booking.getId(), "IN_PROGRESS");
        bookingService.updateStatus(vendor, booking.getId(), "READY_FOR_COLLECTION");
        bookingService.updateStatus(vendor, booking.getId(), "COMPLETED");

        assertThrows(InvalidDataException.class,
                () -> bookingService.updateStatus(student, booking.getId(), "CANCELLED"));
    }

    @Test
    void vendorCanRejectPendingBooking() {
        User student = registerStudent("ali");
        User vendor = registerVendor("printshop");
        ServiceResponse service = createService(vendor, 8.00);
        BookingResponse booking = bookingService.create(student,
                bookingRequest(service.getId(), tomorrow(), "10:00"));

        BookingResponse rejected = bookingService.updateStatus(
                vendor, booking.getId(), "REJECTED");
        assertEquals("REJECTED", rejected.getStatus());
    }
}
