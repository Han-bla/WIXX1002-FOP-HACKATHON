package com.campus.errandhub.dto.errand;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * Body for POST /api/errands/plan.
 *
 * <p>The student id is NOT part of this body. It comes from the Bearer token,
 * exactly like the student id on a booking.</p>
 *
 * <p>Bean validation checks the plan-level fields and the errands array size.
 * Each errand object is validated in {@code SmartErrandAssistant} so the same
 * rules also protect direct service calls and future AI adapters.</p>
 */
public class ErrandPlanRequest {

    @NotBlank(message = "startingLocation is required.")
    @Size(max = 80, message = "startingLocation must be at most 80 characters.")
    private String startingLocation;

    /**
     * Optional HH:mm. When omitted the server uses the current clock time on the
     * deadline's date. Same-day plans only.
     */
    private String startTime;

    /** Hard overall deadline in yyyy-MM-ddTHH:mm format. */
    @NotBlank(message = "deadline is required.")
    private String deadline;

    @NotEmpty(message = "At least one errand is required.")
    @Size(max = 20, message = "A plan can contain at most 20 errands.")
    private ErrandItemRequest[] errands;

    public String getStartingLocation() {
        return startingLocation;
    }

    public void setStartingLocation(String startingLocation) {
        this.startingLocation = startingLocation;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getDeadline() {
        return deadline;
    }

    public void setDeadline(String deadline) {
        this.deadline = deadline;
    }

    public ErrandItemRequest[] getErrands() {
        return errands;
    }

    public void setErrands(ErrandItemRequest[] errands) {
        this.errands = errands;
    }
}
