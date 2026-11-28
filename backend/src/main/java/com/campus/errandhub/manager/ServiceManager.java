package com.campus.errandhub.manager;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.ServiceNotFoundException;
import com.campus.errandhub.model.ServiceCategory;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.storage.FileManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Stores service listings in a plain ServiceListing[] array plus a counter.
 * Search and vendor filtering use the same two-pass pattern as UserManager.
 */
@Service
public class ServiceManager {

    public static final int MAX_SERVICES = 200;

    private final ServiceListing[] services = new ServiceListing[MAX_SERVICES];
    private int serviceCount = 0;
    private int nextServiceId = 1;
    private final FileManager fileManager;

    /** Used by unit tests that do not need persistence. */
    public ServiceManager() {
        this.fileManager = null;
    }

    @Autowired
    public ServiceManager(FileManager fileManager) {
        this.fileManager = fileManager;
    }

    public ServiceListing addService(int vendorId, String title, String description,
                                     ServiceCategory category, double price, String location,
                                     String openTime, String closeTime, int durationMinutes) {
        ensureCapacity();
        int id = nextServiceId;
        ServiceListing listing = new ServiceListing(id, vendorId, title, description, category,
                price, location, openTime, closeTime, durationMinutes);
        services[serviceCount] = listing;
        serviceCount++;
        nextServiceId++;
        saveServices();
        return listing;
    }

    public ServiceListing findById(int id) {
        int index = indexOf(id);
        if (index < 0) {
            throw new ServiceNotFoundException("No service found with id " + id + ".");
        }
        return services[index];
    }

    public ServiceListing[] findAll() {
        ServiceListing[] copy = new ServiceListing[serviceCount];
        for (int i = 0; i < serviceCount; i++) {
            copy[i] = services[i];
        }
        return copy;
    }

    /** Only listings whose vendor has not switched them off. */
    public ServiceListing[] findAvailable() {
        int matches = 0;
        for (int i = 0; i < serviceCount; i++) {
            if (services[i].isAvailable()) {
                matches++;
            }
        }
        ServiceListing[] result = new ServiceListing[matches];
        int index = 0;
        for (int i = 0; i < serviceCount; i++) {
            if (services[i].isAvailable()) {
                result[index] = services[i];
                index++;
            }
        }
        return result;
    }

    public ServiceListing[] findByVendor(int vendorId) {
        int matches = 0;
        for (int i = 0; i < serviceCount; i++) {
            if (services[i].getVendorId() == vendorId) {
                matches++;
            }
        }
        ServiceListing[] result = new ServiceListing[matches];
        int index = 0;
        for (int i = 0; i < serviceCount; i++) {
            if (services[i].getVendorId() == vendorId) {
                result[index] = services[i];
                index++;
            }
        }
        return result;
    }

    /**
     * Search used by GET /api/services. A null category, empty keyword/location,
     * a negative price and vendorId 0 all mean "no filter". availableOnly=true
     * hides listings the vendor has switched off.
     */
    public ServiceListing[] search(String keyword, ServiceCategory category, String location,
                                   double minPrice, double maxPrice,
                                   boolean availableOnly, int vendorId) {
        String cleanKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        String cleanLocation = location == null ? "" : location.trim().toLowerCase(Locale.ROOT);

        int matches = 0;
        for (int i = 0; i < serviceCount; i++) {
            if (matches(services[i], cleanKeyword, category, cleanLocation,
                    minPrice, maxPrice, availableOnly, vendorId)) {
                matches++;
            }
        }
        ServiceListing[] result = new ServiceListing[matches];
        int index = 0;
        for (int i = 0; i < serviceCount; i++) {
            if (matches(services[i], cleanKeyword, category, cleanLocation,
                    minPrice, maxPrice, availableOnly, vendorId)) {
                result[index] = services[i];
                index++;
            }
        }
        return result;
    }

    /**
     * Backwards-compatible search used by the Phase 2 tests: no price filter,
     * no availability filter and no vendor filter.
     */
    public ServiceListing[] search(String keyword, ServiceCategory category, String location) {
        return search(keyword, category, location, -1, -1, false, 0);
    }

    public void updatePrice(int serviceId, double price) {
        findById(serviceId).setPrice(price);
        saveServices();
    }

    public void updateOpeningHours(int serviceId, String openTime, String closeTime) {
        findById(serviceId).setOpeningHours(openTime, closeTime);
        saveServices();
    }

    public void setAvailability(int serviceId, boolean available) {
        findById(serviceId).setAvailable(available);
        saveServices();
    }

    /**
     * Replaces every editable field at once. A brand-new ServiceListing is built
     * first, so if any value is invalid the old object is left untouched. This
     * is safer than calling setters one by one on the live object.
     */
    public ServiceListing updateService(int serviceId, String title, String description,
                                        ServiceCategory category, double price, String location,
                                        String openTime, String closeTime, int durationMinutes,
                                        boolean available) {
        int index = indexOf(serviceId);
        if (index < 0) {
            throw new ServiceNotFoundException("No service found with id " + serviceId + ".");
        }
        ServiceListing existing = services[index];
        ServiceListing updated = new ServiceListing(serviceId, existing.getVendorId(),
                title, description, category, price, location, openTime, closeTime,
                durationMinutes);
        updated.setAvailable(available);
        services[index] = updated;
        saveServices();
        return updated;
    }

    /** Persists direct edits made to a ServiceListing object. */
    public void saveAll() {
        saveServices();
    }

    /** Removes a listing by shifting the following elements left (array compaction). */
    public void deleteService(int serviceId) {
        int index = -1;
        for (int i = 0; i < serviceCount; i++) {
            if (services[i].getId() == serviceId) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new ServiceNotFoundException("No service found with id " + serviceId + ".");
        }
        for (int i = index; i < serviceCount - 1; i++) {
            services[i] = services[i + 1];
        }
        services[serviceCount - 1] = null;
        serviceCount--;
        // nextServiceId is intentionally NOT decreased: ids are never reused.
        saveServices();
    }

    public int getServiceCount() {
        return serviceCount;
    }

    public int getNextServiceId() {
        return nextServiceId;
    }

    /** Used by FileManager in Phase 4. */
    public void addLoadedService(ServiceListing listing) {
        if (listing == null) {
            throw new InvalidDataException("service must not be null.");
        }
        ensureCapacity();
        for (int i = 0; i < serviceCount; i++) {
            if (services[i].getId() == listing.getId()) {
                throw new InvalidDataException("Duplicate service id " + listing.getId() + ".");
            }
        }
        services[serviceCount] = listing;
        serviceCount++;
        if (listing.getId() >= nextServiceId) {
            nextServiceId = listing.getId() + 1;
        }
    }

    private boolean matches(ServiceListing listing, String keyword,
                            ServiceCategory category, String location,
                            double minPrice, double maxPrice,
                            boolean availableOnly, int vendorId) {
        if (availableOnly && !listing.isAvailable()) {
            return false;
        }
        if (vendorId > 0 && listing.getVendorId() != vendorId) {
            return false;
        }
        if (minPrice >= 0 && listing.getPrice() < minPrice) {
            return false;
        }
        if (maxPrice >= 0 && listing.getPrice() > maxPrice) {
            return false;
        }
        if (category != null && listing.getCategory() != category) {
            return false;
        }
        if (!location.isEmpty()
                && !listing.getLocation().toLowerCase(Locale.ROOT).contains(location)) {
            return false;
        }
        if (keyword.isEmpty()) {
            return true;
        }
        return listing.getTitle().toLowerCase(Locale.ROOT).contains(keyword)
                || listing.getDescription().toLowerCase(Locale.ROOT).contains(keyword);
    }

    private int indexOf(int serviceId) {
        for (int i = 0; i < serviceCount; i++) {
            if (services[i].getId() == serviceId) {
                return i;
            }
        }
        return -1;
    }

    private void ensureCapacity() {
        if (serviceCount >= services.length) {
            throw new InvalidDataException("Service storage is full (maximum " + MAX_SERVICES + " services).");
        }
    }

    private void saveServices() {
        if (fileManager != null) {
            fileManager.saveServices(services, serviceCount);
        }
    }
}
