package com.campus.errandhub.dto.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Body for PUT /api/services/{id}. PUT replaces the whole listing, so every
 * editable field is required. "available" is optional: when it is omitted the
 * current on/off value is kept.
 */
public class UpdateServiceRequest {

    @NotBlank(message = "title is required.")
    private String title;

    @NotBlank(message = "description is required.")
    private String description;

    @NotBlank(message = "category is required.")
    private String category;

    @NotNull(message = "price is required.")
    @PositiveOrZero(message = "price must not be negative.")
    private Double price;

    @NotBlank(message = "location is required.")
    private String location;

    @NotBlank(message = "openTime is required.")
    private String openTime;

    @NotBlank(message = "closeTime is required.")
    private String closeTime;

    @NotNull(message = "durationMinutes is required.")
    @Positive(message = "durationMinutes must be greater than zero.")
    private Integer durationMinutes;

    private Boolean available;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Double getPrice() {
        return price;
    }

    public void setPrice(Double price) {
        this.price = price;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getOpenTime() {
        return openTime;
    }

    public void setOpenTime(String openTime) {
        this.openTime = openTime;
    }

    public String getCloseTime() {
        return closeTime;
    }

    public void setCloseTime(String closeTime) {
        this.closeTime = closeTime;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }
}
