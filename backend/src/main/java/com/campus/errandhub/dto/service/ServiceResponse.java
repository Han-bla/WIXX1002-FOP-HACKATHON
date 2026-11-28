package com.campus.errandhub.dto.service;

import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.Vendor;

/** JSON shape of one service listing. Never exposes internal file details. */
public class ServiceResponse {

    private final int id;
    private final int vendorId;
    private final String vendorName;
    private final String title;
    private final String description;
    private final String category;
    private final double price;
    private final String location;
    private final String openTime;
    private final String closeTime;
    private final String openingHoursText;
    private final int durationMinutes;
    private final boolean available;

    private ServiceResponse(int id, int vendorId, String vendorName, String title,
                            String description, String category, double price,
                            String location, String openTime, String closeTime,
                            String openingHoursText, int durationMinutes,
                            boolean available) {
        this.id = id;
        this.vendorId = vendorId;
        this.vendorName = vendorName;
        this.title = title;
        this.description = description;
        this.category = category;
        this.price = price;
        this.location = location;
        this.openTime = openTime;
        this.closeTime = closeTime;
        this.openingHoursText = openingHoursText;
        this.durationMinutes = durationMinutes;
        this.available = available;
    }

    public static ServiceResponse from(ServiceListing listing, Vendor vendor) {
        String vendorName = vendor == null ? "Unknown vendor" : vendor.getBusinessName();
        return new ServiceResponse(
                listing.getId(),
                listing.getVendorId(),
                vendorName,
                listing.getTitle(),
                listing.getDescription(),
                listing.getCategory().name(),
                listing.getPrice(),
                listing.getLocation(),
                listing.getOpenTime(),
                listing.getCloseTime(),
                listing.getOpeningHoursText(),
                listing.getDurationMinutes(),
                listing.isAvailable());
    }

    public int getId() {
        return id;
    }

    public int getVendorId() {
        return vendorId;
    }

    public String getVendorName() {
        return vendorName;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public double getPrice() {
        return price;
    }

    public String getLocation() {
        return location;
    }

    public String getOpenTime() {
        return openTime;
    }

    public String getCloseTime() {
        return closeTime;
    }

    public String getOpeningHoursText() {
        return openingHoursText;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public boolean isAvailable() {
        return available;
    }
}
