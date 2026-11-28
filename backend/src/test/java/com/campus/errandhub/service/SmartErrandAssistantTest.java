package com.campus.errandhub.service;

import com.campus.errandhub.dto.errand.ErrandItemRequest;
import com.campus.errandhub.dto.errand.ErrandPlanRequest;
import com.campus.errandhub.dto.errand.ErrandPlanResponse;
import com.campus.errandhub.dto.errand.ErrandStopResponse;
import com.campus.errandhub.exception.AccessDeniedException;
import com.campus.errandhub.exception.ErrandPlanningException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.manager.ServiceManager;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.ErrandPriority;
import com.campus.errandhub.model.ServiceCategory;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.Student;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;
import com.campus.errandhub.security.SessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmartErrandAssistantTest {

    private UserManager userManager;
    private ServiceManager serviceManager;
    private SmartErrandAssistant assistant;
    private Student student;
    private Vendor vendor;

    @BeforeEach
    void setUp() {
        userManager = new UserManager();
        serviceManager = new ServiceManager();
        AuthenticationService authenticationService =
                new AuthenticationService(userManager, new SessionManager());
        assistant = new SmartErrandAssistant(serviceManager, userManager,
                authenticationService);

        student = userManager.registerStudent("ali", "Ali Rahman",
                "ali@campus.edu", "0123456789", "hash", "salt", "A1001");
        vendor = userManager.registerVendor("printshop", "Campus Print",
                "print@campus.edu", "0199999999", "hash", "salt",
                "Campus Print", "Block A");
    }

    private ServiceListing addService(String title, ServiceCategory category,
                                      String location, String openTime,
                                      String closeTime, int durationMinutes) {
        return serviceManager.addService(vendor.getId(), title, "Test service",
                category, 5.00, location, openTime, closeTime, durationMinutes);
    }

    private ErrandItemRequest item(String name, ServiceCategory category,
                                   ErrandPriority priority, String preferred,
                                   int duration, String location) {
        ErrandItemRequest request = new ErrandItemRequest();
        request.setName(name);
        request.setCategory(category.name());
        request.setPriority(priority.name());
        request.setPreferredCompletionTime(preferred);
        request.setEstimatedDurationMinutes(duration);
        request.setLocation(location);
        return request;
    }

    private ErrandPlanRequest planRequest(String startTime, String deadline,
                                          ErrandItemRequest... items) {
        ErrandPlanRequest request = new ErrandPlanRequest();
        request.setStartingLocation("Library");
        request.setStartTime(startTime);
        request.setDeadline(deadline);
        request.setErrands(items);
        return request;
    }

    private String futureDeadline(String time) {
        return LocalDate.now().plusDays(7) + "T" + time;
    }

    private boolean contains(String[] values, String text) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].contains(text)) {
                return true;
            }
        }
        return false;
    }

    @Test
    void plansErrandsInEarliestTargetOrder() {
        addService("Print", ServiceCategory.PRINTING, "Library",
                "08:00", "18:00", 10);
        addService("Parcel", ServiceCategory.PARCEL, "Block C",
                "09:00", "17:00", 15);
        addService("Notebook", ServiceCategory.ESSENTIALS, "Student Center",
                "08:00", "20:00", 10);

        ErrandPlanResponse response = assistant.plan(student,
                planRequest("13:00", futureDeadline("14:00"),
                        item("Buy notebook", ServiceCategory.ESSENTIALS,
                                ErrandPriority.MEDIUM, "13:55", 10, null),
                        item("Collect parcel", ServiceCategory.PARCEL,
                                ErrandPriority.URGENT, "13:40", 15, null),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, "13:20", 10, null)));

        assertEquals(3, response.getStopCount());
        assertEquals("Print assignment", response.getStops()[0].getErrandName());
        assertEquals("Collect parcel", response.getStops()[1].getErrandName());
        assertEquals("Buy notebook", response.getStops()[2].getErrandName());
        assertEquals(13, response.getTotalTravelMinutes());
        assertEquals(35, response.getTotalTaskMinutes());
        assertEquals(0, response.getTotalWaitMinutes());
        assertEquals(48, response.getTotalDurationMinutes());
        assertEquals(12, response.getSlackMinutes());
        assertEquals("TIGHT", response.getFeasibility());
        assertTrue(response.isFeasible());
        assertEquals("13:48", response.getEstimatedCompletionTime());

        ErrandStopResponse first = response.getStops()[0];
        assertEquals(1, first.getOrder());
        assertEquals("Library", first.getLocation());
        assertEquals("MARKETPLACE", first.getProviderType());
        assertEquals(0, first.getTravelMinutes());
        assertEquals("13:00", first.getStartTime());
        assertEquals("13:10", first.getCompletionTime());
        assertEquals("ON_TIME", first.getStatus());

        ErrandStopResponse second = response.getStops()[1];
        assertEquals(8, second.getTravelMinutes());
        assertEquals("13:18", second.getArrivalTime());
        assertEquals("13:33", second.getCompletionTime());

        ErrandStopResponse third = response.getStops()[2];
        assertEquals(5, third.getTravelMinutes());
        assertEquals("13:38", third.getArrivalTime());
        assertEquals("13:48", third.getCompletionTime());

        assertFalse(response.isOptimal());
        assertTrue(response.getAlgorithm().contains("not a proven globally optimal"));
        assertTrue(response.getTextSummary().contains("Errand Plan"));
    }

    @Test
    void breaksTiesByPriorityWhenTargetsMatch() {
        addService("High print", ServiceCategory.PRINTING, "Library",
                "08:00", "18:00", 10);
        addService("Low laundry", ServiceCategory.LAUNDRY, "Library",
                "08:00", "18:00", 10);

        ErrandPlanResponse response = assistant.plan(student,
                planRequest("13:00", futureDeadline("14:00"),
                        item("Low errand", ServiceCategory.LAUNDRY,
                                ErrandPriority.LOW, null, 10, null),
                        item("High errand", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 10, null)));

        assertEquals("High errand", response.getStops()[0].getErrandName());
        assertEquals("Low errand", response.getStops()[1].getErrandName());
    }

    @Test
    void waitsForOpeningTime() {
        addService("Print", ServiceCategory.PRINTING, "Library",
                "09:00", "18:00", 10);

        ErrandPlanResponse response = assistant.plan(student,
                planRequest("08:50", futureDeadline("10:00"),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 10, null)));

        ErrandStopResponse stop = response.getStops()[0];
        assertEquals(10, stop.getWaitMinutes());
        assertEquals("08:50", stop.getArrivalTime());
        assertEquals("09:00", stop.getStartTime());
        assertEquals("09:10", stop.getCompletionTime());
        assertEquals(10, response.getTotalWaitMinutes());
        assertTrue(contains(stop.getWarnings(), "Waiting 10 minutes"));
    }

    @Test
    void detectsInfeasibleDeadline() {
        addService("Print", ServiceCategory.PRINTING, "Library",
                "08:00", "18:00", 10);

        ErrandPlanResponse response = assistant.plan(student,
                planRequest("13:00", futureDeadline("13:05"),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 10, null)));

        assertFalse(response.isFeasible());
        assertEquals("INFEASIBLE", response.getFeasibility());
        assertEquals(-5, response.getSlackMinutes());
        assertEquals("13:10", response.getEstimatedCompletionTime());
        assertTrue(response.getMessage().contains("not feasible"));
        assertTrue(response.getWarnings().length > 0);
        assertTrue(response.getSuggestions().length > 0);
    }

    @Test
    void fallsBackToSelfRunWhenNoProviderExists() {
        ErrandPlanResponse response = assistant.plan(student,
                planRequest("13:00", futureDeadline("14:00"),
                        item("Do laundry", ServiceCategory.LAUNDRY,
                                ErrandPriority.MEDIUM, null, 20, "Hostel")));

        ErrandStopResponse stop = response.getStops()[0];
        assertEquals("SELF_RUN", stop.getProviderType());
        assertEquals(0, stop.getServiceId());
        assertEquals(0, stop.getVendorId());
        assertEquals("Self-run", stop.getVendorName());
        assertEquals("Hostel", stop.getLocation());
        assertEquals(10, stop.getTravelMinutes());
        assertEquals("13:30", stop.getCompletionTime());
        assertTrue(response.isFeasible());
        assertTrue(contains(stop.getWarnings(), "No available marketplace provider"));
        assertTrue(contains(response.getSuggestions(), "Create marketplace listings"));
    }

    @Test
    void usesProviderDurationWhenItIsLongerThanTheStudentEstimate() {
        addService("Slow print", ServiceCategory.PRINTING, "Library",
                "08:00", "18:00", 20);

        ErrandPlanResponse response = assistant.plan(student,
                planRequest("13:00", futureDeadline("14:00"),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 5, null)));

        ErrandStopResponse stop = response.getStops()[0];
        assertEquals(20, stop.getTaskDurationMinutes());
        assertEquals("13:20", stop.getCompletionTime());
        assertEquals(20, response.getTotalTaskMinutes());
        assertTrue(contains(stop.getWarnings(), "provider's duration of 20"));
    }

    @Test
    void marksStopsOutsideOpeningHours() {
        addService("Morning print", ServiceCategory.PRINTING, "Library",
                "08:00", "10:00", 10);

        ErrandPlanResponse response = assistant.plan(student,
                planRequest("11:00", futureDeadline("14:00"),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 10, null)));

        ErrandStopResponse stop = response.getStops()[0];
        assertEquals("OUTSIDE_OPENING_HOURS", stop.getStatus());
        assertFalse(stop.isWithinOpeningHours());
        assertFalse(response.isFeasible());
        assertEquals("INFEASIBLE", response.getFeasibility());
        assertTrue(response.getMessage().contains("closed"));
        assertTrue(contains(stop.getWarnings(), "closed"));
    }

    @Test
    void rejectsPastDeadline() {
        String past = LocalDate.now().minusDays(1) + "T14:00";
        assertThrows(ErrandPlanningException.class, () -> assistant.plan(student,
                planRequest("13:00", past,
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 10, null))));
    }

    @Test
    void rejectsEmptyErrandArray() {
        ErrandPlanRequest request = planRequest("13:00", futureDeadline("14:00"));
        request.setErrands(new ErrandItemRequest[0]);
        assertThrows(InvalidDataException.class,
                () -> assistant.plan(student, request));
    }

    @Test
    void rejectsUnknownCategory() {
        ErrandItemRequest bad = item("Strange task", ServiceCategory.PRINTING,
                ErrandPriority.HIGH, null, 10, null);
        bad.setCategory("MAGIC");
        assertThrows(InvalidDataException.class, () -> assistant.plan(student,
                planRequest("13:00", futureDeadline("14:00"), bad)));
    }

    @Test
    void rejectsInvalidEstimatedDuration() {
        ErrandItemRequest bad = item("Print assignment", ServiceCategory.PRINTING,
                ErrandPriority.HIGH, null, 10, null);
        bad.setEstimatedDurationMinutes(0);
        assertThrows(InvalidDataException.class, () -> assistant.plan(student,
                planRequest("13:00", futureDeadline("14:00"), bad)));
    }

    @Test
    void vendorCannotPlan() {
        assertThrows(AccessDeniedException.class, () -> assistant.plan(vendor,
                planRequest("13:00", futureDeadline("14:00"),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 10, null))));
    }

    @Test
    void unknownStartingLocationUsesDefaultTravelAndWarns() {
        addService("Print", ServiceCategory.PRINTING, "Library",
                "08:00", "18:00", 10);

        ErrandPlanRequest request = planRequest("13:00", futureDeadline("14:00"),
                item("Print assignment", ServiceCategory.PRINTING,
                        ErrandPriority.HIGH, null, 10, null));
        request.setStartingLocation("Rooftop");

        ErrandPlanResponse response = assistant.plan(student, request);

        assertEquals(15, response.getStops()[0].getTravelMinutes());
        assertEquals("13:25", response.getStops()[0].getCompletionTime());
        assertTrue(contains(response.getWarnings(), "not in the campus travel matrix"));
        assertTrue(contains(response.getSuggestions(), "campus locations"));
    }

    @Test
    void preferredTimeMissAddsWarningButKeepsPlanFeasible() {
        addService("Print", ServiceCategory.PRINTING, "Library",
                "08:00", "18:00", 10);

        ErrandPlanResponse response = assistant.plan(student,
                planRequest("13:00", futureDeadline("14:00"),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, "13:05", 10, null)));

        ErrandStopResponse stop = response.getStops()[0];
        assertFalse(stop.isWithinPreferredTime());
        assertEquals("LATE", stop.getStatus());
        assertEquals(-5, stop.getSlackMinutes());
        assertTrue(response.isFeasible());
        assertTrue(contains(stop.getWarnings(), "preferred time"));
        assertTrue(contains(response.getSuggestions(), "preferred completion time"));
    }

    @Test
    void picksTheProviderWithTheEarliestFeasibleCompletion() {
        ServiceListing library = addService("Library print",
                ServiceCategory.PRINTING, "Library", "08:00", "18:00", 10);
        addService("Gate print", ServiceCategory.PRINTING, "Main Gate",
                "08:00", "18:00", 5);

        ErrandPlanResponse response = assistant.plan(student,
                planRequest("13:00", futureDeadline("14:00"),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 10, null)));

        assertEquals(library.getId(), response.getStops()[0].getServiceId());
        assertEquals("Library print", response.getStops()[0].getServiceTitle());
    }

    @Test
    void inactiveVendorIsSkipped() {
        addService("Print", ServiceCategory.PRINTING, "Library",
                "08:00", "18:00", 10);
        userManager.deactivateUser(vendor.getId());

        ErrandPlanResponse response = assistant.plan(student,
                planRequest("13:00", futureDeadline("14:00"),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 10, null)));

        assertEquals("SELF_RUN", response.getStops()[0].getProviderType());
    }

    @Test
    void unavailableServiceIsSkipped() {
        ServiceListing service = addService("Print", ServiceCategory.PRINTING,
                "Library", "08:00", "18:00", 10);
        serviceManager.setAvailability(service.getId(), false);

        ErrandPlanResponse response = assistant.plan(student,
                planRequest("13:00", futureDeadline("14:00"),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 10, null)));

        assertEquals("SELF_RUN", response.getStops()[0].getProviderType());
    }

    @Test
    void studentIdComesFromTheAuthenticatedUser() {
        addService("Print", ServiceCategory.PRINTING, "Library",
                "08:00", "18:00", 10);

        User other = userManager.registerStudent("bala", "Bala",
                "bala@campus.edu", "0123456780", "hash", "salt", "A1002");

        ErrandPlanResponse response = assistant.plan(other,
                planRequest("13:00", futureDeadline("14:00"),
                        item("Print assignment", ServiceCategory.PRINTING,
                                ErrandPriority.HIGH, null, 10, null)));

        assertEquals(other.getId(), response.getStudentId());
        assertEquals("Bala", response.getStudentName());
    }
}
