package com.campus.errandhub.model;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.util.Validation;

import java.util.Locale;

/**
 * A service offered by one vendor.
 *
 * <p>The link to the vendor is {@code vendorId}, a plain int. No object graph
 * and no collection is stored on either side, which keeps text-file storage
 * simple and avoids circular references.</p>
 */
public class ServiceListing {

    private final int id;
    private final int vendorId;
    private String title;
    private String description;
    private ServiceCategory category;
    private double price;
    private String location;
    private String openTime;
    private String closeTime;
    private int durationMinutes;
    private boolean available;

    public ServiceListing(int id, int vendorId, String title, String description,
                          ServiceCategory category, double price, String location,
                          String openTime, String closeTime, int durationMinutes) {
        if (id <= 0) {
            throw new InvalidDataException("service id must be greater than zero.");
        }
        if (vendorId <= 0) {
            throw new InvalidDataException("vendorId must be greater than zero.");
        }
        this.id = id;
        this.vendorId = vendorId;
        this.title = Validation.requireText(title, "title");
        this.description = Validation.requireText(description, "description");
        this.category = requireCategory(category);
        this.price = Validation.requireNonNegative(price, "price");
        this.location = Validation.requireText(location, "location");
        this.openTime = Validation.requireTime(openTime, "openTime");
        this.closeTime = Validation.requireTime(closeTime, "closeTime");
        if (Validation.minutesOfDay(closeTime, "closeTime") <= Validation.minutesOfDay(openTime, "openTime")) {
            throw new InvalidDataException("closeTime must be later than openTime (same-day hours only).");
        }
        this.durationMinutes = Validation.requirePositive(durationMinutes, "durationMinutes");
        this.available = true;
    }

    /** True when the given HH:mm falls inside the opening hours. */
    public boolean isOpenAt(String time) {
        int minutes = Validation.minutesOfDay(time, "time");
        return minutes >= Validation.minutesOfDay(openTime, "openTime")
                && minutes < Validation.minutesOfDay(closeTime, "closeTime");
    }

    /** True when a task from startMinutes to endMinutes fits inside opening hours. */
    public boolean isOpenDuring(int startMinutes, int endMinutes) {
        int open = Validation.minutesOfDay(openTime, "openTime");
        int close = Validation.minutesOfDay(closeTime, "closeTime");
        return endMinutes > startMinutes && startMinutes >= open && endMinutes <= close;
    }

    /** Convenience text used by the React service card later. */
    public String getOpeningHoursText() {
        return openTime + " - " + closeTime;
    }

    public int getId() {
        return id;
    }

    public int getVendorId() {
        return vendorId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = Validation.requireText(title, "title");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = Validation.requireText(description, "description");
    }

    public ServiceCategory getCategory() {
        return category;
    }

    public void setCategory(ServiceCategory category) {
        this.category = requireCategory(category);
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = Validation.requireNonNegative(price, "price");
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = Validation.requireText(location, "location");
    }

    public String getOpenTime() {
        return openTime;
    }

    public String getCloseTime() {
        return closeTime;
    }

    /** Updates both times together so the pair can never become invalid. */
    public void setOpeningHours(String openTime, String closeTime) {
        String open = Validation.requireTime(openTime, "openTime");
        String close = Validation.requireTime(closeTime, "closeTime");
        if (Validation.minutesOfDay(close, "closeTime") <= Validation.minutesOfDay(open, "openTime")) {
            throw new InvalidDataException("closeTime must be later than openTime (same-day hours only).");
        }
        this.openTime = open;
        this.closeTime = close;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = Validation.requirePositive(durationMinutes, "durationMinutes");
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    private ServiceCategory requireCategory(ServiceCategory category) {
        if (category == null) {
            throw new InvalidDataException("category is required.");
        }
        return category;
    }

    /** Used by logging and tests; prices are shown with two decimals. */
    @Override
    public String toString() {
        return "ServiceListing{id=" + id
                + ", vendorId=" + vendorId
                + ", title=" + title
                + ", category=" + category
                + ", price=" + String.format(Locale.ROOT, "%.2f", price)
                + ", location=" + location
                + ", hours=" + getOpeningHoursText()
                + ", available=" + available + "}";
    }
}
