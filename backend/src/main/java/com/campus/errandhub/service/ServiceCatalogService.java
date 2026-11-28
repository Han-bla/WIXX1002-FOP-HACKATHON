package com.campus.errandhub.service;

import com.campus.errandhub.dto.common.MessageResponse;
import com.campus.errandhub.dto.service.AvailabilityResponse;
import com.campus.errandhub.dto.service.CreateServiceRequest;
import com.campus.errandhub.dto.service.ServiceListResponse;
import com.campus.errandhub.dto.service.ServiceResponse;
import com.campus.errandhub.dto.service.UpdateServiceRequest;
import com.campus.errandhub.exception.AccessDeniedException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.ServiceUnavailableException;
import com.campus.errandhub.exception.UserNotFoundException;
import com.campus.errandhub.manager.BookingManager;
import com.campus.errandhub.manager.ServiceManager;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.ServiceCategory;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;
import com.campus.errandhub.util.Validation;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Marketplace rules: who may create/edit/delete a listing, how filters combine,
 * and what "available right now" means.
 *
 * <p>All filtering is done by ServiceManager on the plain array. This class
 * only validates request-level input and maps objects to response DTOs.</p>
 */
@Service
public class ServiceCatalogService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final ServiceManager serviceManager;
    private final UserManager userManager;
    private final BookingManager bookingManager;
    private final AuthenticationService authenticationService;

    public ServiceCatalogService(ServiceManager serviceManager,
                                 UserManager userManager,
                                 BookingManager bookingManager,
                                 AuthenticationService authenticationService) {
        this.serviceManager = serviceManager;
        this.userManager = userManager;
        this.bookingManager = bookingManager;
        this.authenticationService = authenticationService;
    }

    /**
     * Public browsing. By default only available listings are returned.
     * Every parameter is optional; null/blank means "no filter".
     */
    public ServiceListResponse search(String keyword, String categoryText,
                                      String location, Double minPrice,
                                      Double maxPrice, Boolean availableOnly,
                                      Integer vendorId) {
        ServiceCategory category = parseCategory(categoryText);
        double min = minPrice == null ? -1 : minPrice;
        double max = maxPrice == null ? -1 : maxPrice;

        if (minPrice != null && min < 0) {
            throw new InvalidDataException("minPrice must not be negative.");
        }
        if (maxPrice != null && max < 0) {
            throw new InvalidDataException("maxPrice must not be negative.");
        }
        if (min >= 0 && max >= 0 && min > max) {
            throw new InvalidDataException("minPrice must not be greater than maxPrice.");
        }
        if (vendorId != null && vendorId <= 0) {
            throw new InvalidDataException("vendorId must be greater than zero.");
        }

        boolean onlyAvailable = availableOnly == null || availableOnly;
        int vendorFilter = vendorId == null ? 0 : vendorId;

        ServiceListing[] listings = serviceManager.search(keyword, category, location,
                min, max, onlyAvailable, vendorFilter);
        ServiceResponse[] responses = new ServiceResponse[listings.length];
        for (int i = 0; i < listings.length; i++) {
            responses[i] = toResponse(listings[i]);
        }
        return new ServiceListResponse(responses.length, responses);
    }

    public ServiceResponse getById(int id) {
        return toResponse(serviceManager.findById(id));
    }

    /**
     * "available" is the vendor's on/off switch. "openAtRequestedTime" checks
     * the opening hours. When time is omitted the server's current time is used.
     */
    public AvailabilityResponse checkAvailability(int id, String time) {
        ServiceListing listing = serviceManager.findById(id);
        String at = (time == null || time.isBlank())
                ? LocalTime.now().format(TIME_FORMAT)
                : Validation.requireTime(time, "time");
        boolean open = listing.isOpenAt(at);

        String message;
        if (!listing.isAvailable()) {
            message = "This service is currently unavailable.";
        } else if (!open) {
            message = "This service is closed at " + at + ".";
        } else {
            message = "This service is available at " + at + ".";
        }
        return new AvailabilityResponse(listing.getId(), listing.isAvailable(),
                open, at, listing.getOpeningHoursText(), message);
    }

    /** A vendor may only create listings for itself; vendorId comes from the token. */
    public ServiceResponse create(User actor, CreateServiceRequest request) {
        authenticationService.requireRole(actor, "VENDOR");
        if (request == null) {
            throw new InvalidDataException("service body is required.");
        }
        if (request.getPrice() == null) {
            throw new InvalidDataException("price is required.");
        }
        if (request.getDurationMinutes() == null) {
            throw new InvalidDataException("durationMinutes is required.");
        }
        ServiceCategory category = ServiceCategory.fromText(request.getCategory());

        ServiceListing listing = serviceManager.addService(
                actor.getId(),
                request.getTitle(),
                request.getDescription(),
                category,
                request.getPrice(),
                request.getLocation(),
                request.getOpenTime(),
                request.getCloseTime(),
                request.getDurationMinutes());
        return toResponse(listing);
    }

    /** PUT replaces the whole listing. The vendorId can never be changed. */
    public ServiceResponse update(User actor, int id, UpdateServiceRequest request) {
        ServiceListing existing = serviceManager.findById(id);
        requireVendorOwnerOrAdmin(actor, existing);

        if (request == null) {
            throw new InvalidDataException("service body is required.");
        }
        if (request.getPrice() == null) {
            throw new InvalidDataException("price is required.");
        }
        if (request.getDurationMinutes() == null) {
            throw new InvalidDataException("durationMinutes is required.");
        }
        ServiceCategory category = ServiceCategory.fromText(request.getCategory());
        boolean available = request.getAvailable() == null
                ? existing.isAvailable()
                : request.getAvailable();

        ServiceListing updated = serviceManager.updateService(
                id,
                request.getTitle(),
                request.getDescription(),
                category,
                request.getPrice(),
                request.getLocation(),
                request.getOpenTime(),
                request.getCloseTime(),
                request.getDurationMinutes(),
                available);
        return toResponse(updated);
    }

    /**
     * DELETE deactivates by default, which preserves booking history.
     * ?hard=true permanently removes the row, but only an ADMIN may do that and
     * only when the service has never been booked.
     */
    public MessageResponse delete(User actor, int id, boolean hard) {
        ServiceListing listing = serviceManager.findById(id);
        requireVendorOwnerOrAdmin(actor, listing);

        if (hard) {
            authenticationService.requireRole(actor, "ADMIN");
            if (bookingManager.countByService(id) > 0) {
                throw new ServiceUnavailableException(
                        "This service has booking history and cannot be permanently deleted. "
                                + "Deactivate it instead.");
            }
            serviceManager.deleteService(id);
            return new MessageResponse("Service " + id + " was permanently deleted.");
        }

        serviceManager.setAvailability(id, false);
        return new MessageResponse(
                "Service " + id + " was deactivated. Existing bookings are preserved.");
    }

    /** Maps a listing and looks up the vendor's business name for display. */
    public ServiceResponse toResponse(ServiceListing listing) {
        Vendor vendor = null;
        try {
            User user = userManager.findById(listing.getVendorId());
            if (user instanceof Vendor) {
                vendor = (Vendor) user;
            }
        } catch (UserNotFoundException ex) {
            // The listing can still be displayed; the DTO says "Unknown vendor".
        }
        return ServiceResponse.from(listing, vendor);
    }

    private void requireVendorOwnerOrAdmin(User actor, ServiceListing listing) {
        if ("ADMIN".equals(actor.getRole())) {
            return;
        }
        authenticationService.requireRole(actor, "VENDOR");
        if (listing.getVendorId() != actor.getId()) {
            throw new AccessDeniedException(
                    "You can only manage your own service listings.");
        }
    }

    private ServiceCategory parseCategory(String categoryText) {
        if (categoryText == null || categoryText.isBlank()) {
            return null;
        }
        return ServiceCategory.fromText(categoryText);
    }
}
