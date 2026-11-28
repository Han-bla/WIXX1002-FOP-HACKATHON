package com.campus.errandhub.demo;

import com.campus.errandhub.dto.errand.ErrandItemRequest;
import com.campus.errandhub.dto.errand.ErrandPlanRequest;
import com.campus.errandhub.dto.errand.ErrandPlanResponse;
import com.campus.errandhub.dto.errand.ErrandStopResponse;
import com.campus.errandhub.manager.ServiceManager;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.ErrandPriority;
import com.campus.errandhub.model.ServiceCategory;
import com.campus.errandhub.model.Student;
import com.campus.errandhub.model.Vendor;
import com.campus.errandhub.security.SessionManager;
import com.campus.errandhub.service.AuthenticationService;
import com.campus.errandhub.service.SmartErrandAssistant;

import java.time.LocalDate;

/**
 * Phase 5 demonstration of the Smart Errand Assistant.
 *
 * <p>It runs entirely in memory and never writes the production data files.
 * From the backend folder:</p>
 *
 * <pre>
 *   mvnw.cmd -q compile
 *   java -cp target\classes com.campus.errandhub.demo.Phase5SchedulingDemo
 * </pre>
 */
public class Phase5SchedulingDemo {

    public static void main(String[] args) {
        UserManager userManager = new UserManager();
        ServiceManager serviceManager = new ServiceManager();
        AuthenticationService authenticationService =
                new AuthenticationService(userManager, new SessionManager());
        SmartErrandAssistant assistant = new SmartErrandAssistant(
                serviceManager, userManager, authenticationService);

        Student student = userManager.registerStudent("demo_student", "Demo Student",
                "demo.student@campus.edu", "0123456789", "hash", "salt", "D1001");
        Vendor vendor = userManager.registerVendor("campus_services", "Campus Services",
                "services@campus.edu", "0199999999", "hash", "salt",
                "Campus Services", "Block A");

        serviceManager.addService(vendor.getId(), "Library printing",
                "Black and white A4 printing", ServiceCategory.PRINTING,
                0.20, "Library", "08:00", "18:00", 10);
        serviceManager.addService(vendor.getId(), "Parcel collection",
                "Collect a parcel from the campus post room", ServiceCategory.PARCEL,
                2.00, "Block C", "09:00", "17:00", 15);
        serviceManager.addService(vendor.getId(), "Notebook",
                "A5 lined notebook", ServiceCategory.ESSENTIALS,
                3.50, "Student Center", "08:00", "20:00", 10);

        ErrandPlanRequest request = new ErrandPlanRequest();
        request.setStartingLocation("Library");
        request.setStartTime("13:00");
        request.setDeadline(LocalDate.now().plusDays(7) + "T14:00");
        request.setErrands(new ErrandItemRequest[]{
                item("Buy notebook", ServiceCategory.ESSENTIALS,
                        ErrandPriority.MEDIUM, "13:55", 10, null),
                item("Collect parcel", ServiceCategory.PARCEL,
                        ErrandPriority.URGENT, "13:40", 15, null),
                item("Print assignment", ServiceCategory.PRINTING,
                        ErrandPriority.HIGH, "13:20", 10, null)
        });

        ErrandPlanResponse plan = assistant.plan(student, request);

        System.out.println("=== Smart Errand Assistant - Phase 5 demo ===");
        System.out.println("Student : " + plan.getStudentName()
                + " (id " + plan.getStudentId() + ")");
        System.out.println("Start   : " + plan.getStartTime()
                + " from " + plan.getStartingLocation());
        System.out.println("Deadline: " + plan.getDeadline());
        System.out.println("Result  : " + plan.getFeasibility()
                + " - " + plan.getMessage());
        System.out.println();

        ErrandStopResponse[] stops = plan.getStops();
        for (int i = 0; i < stops.length; i++) {
            ErrandStopResponse stop = stops[i];
            System.out.println(stop.getOrder() + ". " + stop.getErrandName()
                    + " [" + stop.getPriority() + "]");
            System.out.println("   Provider : " + stop.getVendorName()
                    + " / " + stop.getServiceTitle()
                    + " (" + stop.getProviderType() + ")");
            System.out.println("   Location : " + stop.getLocation()
                    + " | hours " + stop.getOpeningHours());
            System.out.println("   Travel   : " + stop.getTravelMinutes()
                    + " min from " + stop.getTravelFrom());
            System.out.println("   Arrive   : " + stop.getArrivalTime()
                    + " | wait " + stop.getWaitMinutes()
                    + " min | start " + stop.getStartTime());
            System.out.println("   Task     : " + stop.getTaskDurationMinutes()
                    + " min | complete " + stop.getCompletionTime()
                    + " | " + stop.getStatus());
            String[] warnings = stop.getWarnings();
            for (int w = 0; w < warnings.length; w++) {
                System.out.println("   Warning  : " + warnings[w]);
            }
            System.out.println();
        }

        System.out.println("Total travel : " + plan.getTotalTravelMinutes() + " min");
        System.out.println("Total task   : " + plan.getTotalTaskMinutes() + " min");
        System.out.println("Total wait   : " + plan.getTotalWaitMinutes() + " min");
        System.out.println("Total plan   : " + plan.getTotalDurationMinutes() + " min");
        System.out.println("Completion   : " + plan.getEstimatedCompletionTime()
                + " (" + plan.getEstimatedCompletionDateTime() + ")");
        System.out.println("Slack        : " + plan.getSlackMinutes() + " min");
        System.out.println("Optimal      : " + plan.isOptimal());

        System.out.println();
        System.out.println("Warnings:");
        printArray(plan.getWarnings());
        System.out.println("Suggestions:");
        printArray(plan.getSuggestions());
        System.out.println();
        System.out.println(plan.getTextSummary());
    }

    private static ErrandItemRequest item(String name, ServiceCategory category,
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

    private static void printArray(String[] values) {
        if (values.length == 0) {
            System.out.println("  (none)");
            return;
        }
        for (int i = 0; i < values.length; i++) {
            System.out.println("  - " + values[i]);
        }
    }
}
