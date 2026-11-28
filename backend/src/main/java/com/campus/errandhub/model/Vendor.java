package com.campus.errandhub.model;

import com.campus.errandhub.util.Validation;

/** A campus vendor that owns service listings and receives bookings. */
public class Vendor extends User {

    private String businessName;
    private String businessLocation;
    private boolean approved;

    public Vendor(int id, String username, String fullName, String email, String phone,
                  String passwordHash, String passwordSalt,
                  String businessName, String businessLocation, boolean approved) {
        super(id, username, fullName, email, phone, passwordHash, passwordSalt);
        this.businessName = Validation.requireText(businessName, "businessName");
        this.businessLocation = Validation.requireText(businessLocation, "businessLocation");
        this.approved = approved;
    }

    @Override
    public String getRole() {
        return "VENDOR";
    }

    @Override
    public String displayProfile() {
        String nl = System.lineSeparator();
        return "=== Vendor Profile ===" + nl
                + commonProfileLines()
                + "Business : " + businessName + nl
                + "Location : " + businessLocation + nl
                + "Approved : " + approved + nl;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = Validation.requireText(businessName, "businessName");
    }

    public String getBusinessLocation() {
        return businessLocation;
    }

    public void setBusinessLocation(String businessLocation) {
        this.businessLocation = Validation.requireText(businessLocation, "businessLocation");
    }

    public boolean isApproved() {
        return approved;
    }

    /**
     * Self-registration sets this to true so the MVP works without an admin.
     * Phase 6 lets an Admin flip it through the admin screens.
     */
    public void setApproved(boolean approved) {
        this.approved = approved;
    }
}
