package com.campus.errandhub.model;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.util.Validation;

/**
 * One task a student wants to complete, for example "Collect parcel from
 * Block C". The Smart Errand Assistant reads these fields to build a plan.
 *
 * <p>The student link is {@code studentId}; no Student object is stored here.</p>
 */
public class Errand {

    private final int id;
    private final int studentId;
    private String title;
    private ErrandPriority priority;
    private String location;
    private int durationMinutes;
    private String earliestStart;
    private boolean completed;

    public Errand(int id, int studentId, String title, ErrandPriority priority,
                  String location, int durationMinutes, String earliestStart) {
        if (id <= 0) {
            throw new InvalidDataException("errand id must be greater than zero.");
        }
        if (studentId <= 0) {
            throw new InvalidDataException("studentId must be greater than zero.");
        }
        this.id = id;
        this.studentId = studentId;
        this.title = Validation.requireText(title, "title");
        this.priority = requirePriority(priority);
        this.location = Validation.requireText(location, "location");
        this.durationMinutes = Validation.requirePositive(durationMinutes, "durationMinutes");
        this.earliestStart = Validation.requireTime(earliestStart, "earliestStart");
        this.completed = false;
    }

    public int getId() {
        return id;
    }

    public int getStudentId() {
        return studentId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = Validation.requireText(title, "title");
    }

    public ErrandPriority getPriority() {
        return priority;
    }

    public void setPriority(ErrandPriority priority) {
        this.priority = requirePriority(priority);
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = Validation.requireText(location, "location");
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = Validation.requirePositive(durationMinutes, "durationMinutes");
    }

    public String getEarliestStart() {
        return earliestStart;
    }

    public void setEarliestStart(String earliestStart) {
        this.earliestStart = Validation.requireTime(earliestStart, "earliestStart");
    }

    public boolean isCompleted() {
        return completed;
    }

    public void markCompleted() {
        this.completed = true;
    }

    public void reopen() {
        this.completed = false;
    }

    private ErrandPriority requirePriority(ErrandPriority priority) {
        if (priority == null) {
            throw new InvalidDataException("priority is required.");
        }
        return priority;
    }

    @Override
    public String toString() {
        return "Errand{id=" + id
                + ", studentId=" + studentId
                + ", title=" + title
                + ", priority=" + priority
                + ", location=" + location
                + ", duration=" + durationMinutes + " min"
                + ", earliestStart=" + earliestStart
                + ", completed=" + completed + "}";
    }
}
