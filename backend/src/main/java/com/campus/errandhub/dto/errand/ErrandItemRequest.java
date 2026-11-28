package com.campus.errandhub.dto.errand;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * One errand inside POST /api/errands/plan.
 *
 * <p>{@code location} is optional and is only used when the marketplace has no
 * available provider for the chosen category. In that case the scheduler plans
 * the errand as a self-run task at that location.</p>
 */
public class ErrandItemRequest {

    @NotBlank(message = "name is required.")
    @Size(max = 120, message = "name must be at most 120 characters.")
    private String name;

    @NotBlank(message = "category is required.")
    private String category;

    @NotBlank(message = "priority is required.")
    private String priority;

    /**
     * Optional HH:mm target. The scheduler uses it as a soft per-errand deadline.
     * The overall {@code deadline} on the plan is still the hard limit.
     */
    private String preferredCompletionTime;

    @NotNull(message = "estimatedDurationMinutes is required.")
    @Min(value = 1, message = "estimatedDurationMinutes must be at least 1.")
    @Max(value = 480, message = "estimatedDurationMinutes must be at most 480.")
    private Integer estimatedDurationMinutes;

    /** Optional fallback location when no marketplace provider matches. */
    @Size(max = 80, message = "location must be at most 80 characters.")
    private String location;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getPreferredCompletionTime() {
        return preferredCompletionTime;
    }

    public void setPreferredCompletionTime(String preferredCompletionTime) {
        this.preferredCompletionTime = preferredCompletionTime;
    }

    public Integer getEstimatedDurationMinutes() {
        return estimatedDurationMinutes;
    }

    public void setEstimatedDurationMinutes(Integer estimatedDurationMinutes) {
        this.estimatedDurationMinutes = estimatedDurationMinutes;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}
