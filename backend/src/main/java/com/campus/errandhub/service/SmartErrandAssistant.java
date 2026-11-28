package com.campus.errandhub.service;

import com.campus.errandhub.dto.errand.ErrandItemRequest;
import com.campus.errandhub.dto.errand.ErrandPlanRequest;
import com.campus.errandhub.dto.errand.ErrandPlanResponse;
import com.campus.errandhub.dto.errand.ErrandStopResponse;
import com.campus.errandhub.exception.ErrandPlanningException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.UserNotFoundException;
import com.campus.errandhub.manager.ServiceManager;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.CampusMap;
import com.campus.errandhub.model.Errand;
import com.campus.errandhub.model.ErrandPlan;
import com.campus.errandhub.model.ErrandPriority;
import com.campus.errandhub.model.ServiceCategory;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;
import com.campus.errandhub.util.Validation;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The Smart Errand Assistant.
 *
 * <p>It turns a structured list of errands into a recommended visiting order.
 * The algorithm is deliberately rule-based and transparent:</p>
 *
 * <ol>
 *   <li>Validate and normalise every errand.</li>
 *   <li>Match each errand category to available, approved marketplace providers.</li>
 *   <li>Repeatedly choose the errand with the earliest target time
 *       (preferred completion time, or the overall deadline), breaking ties by
 *       priority, slack, travel time and submission order.</li>
 *   <li>For that errand, choose the provider with the earliest feasible
 *       completion from the current location, waiting for opening time if needed.</li>
 *   <li>Add travel, waiting and task time to calculate arrival and completion,
 *       then compare the final completion with the deadline.</li>
 * </ol>
 *
 * <p>This is a greedy heuristic, not a proven globally optimal route. The
 * response therefore always sets {@code optimal} to false.</p>
 *
 * <p>No Collections Framework type is used. Errands, stops, warnings and
 * candidate lists are plain arrays with integer counters.</p>
 */
@Service
public class SmartErrandAssistant {

    public static final int MAX_ERRANDS_PER_PLAN = 20;
    public static final int MAX_TASK_MINUTES = 480;
    public static final int TIGHT_SLACK_MINUTES = 15;

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    public static final String ALGORITHM_DESCRIPTION =
            "Rule-based greedy scheduler: (1) validate and normalise every errand; "
                    + "(2) match each category to available, approved providers; "
                    + "(3) repeatedly pick the errand with the earliest target time "
                    + "(preferred completion time or overall deadline), breaking ties by "
                    + "priority weight, slack, travel time and submission order; "
                    + "(4) choose the provider with the earliest feasible completion from "
                    + "the current location, waiting for opening time when needed; "
                    + "(5) add travel, waiting and task time to compute arrival/completion, "
                    + "then compare the final completion with the deadline. "
                    + "This is a transparent heuristic, not a proven globally optimal route.";

    private final ServiceManager serviceManager;
    private final UserManager userManager;
    private final AuthenticationService authenticationService;

    public SmartErrandAssistant(ServiceManager serviceManager,
                                UserManager userManager,
                                AuthenticationService authenticationService) {
        this.serviceManager = serviceManager;
        this.userManager = userManager;
        this.authenticationService = authenticationService;
    }

    /**
     * Builds a plan for the authenticated student. The student id comes from the
     * token, never from the request body.
     */
    public ErrandPlanResponse plan(User actor, ErrandPlanRequest request) {
        authenticationService.requireRole(actor, "STUDENT");
        if (request == null) {
            throw new InvalidDataException("plan body is required.");
        }

        String startingLocation = requireTextMax(request.getStartingLocation(),
                "startingLocation", 80);
        String deadlineText = Validation.requireDateTime(request.getDeadline(), "deadline");
        LocalDateTime deadline = LocalDateTime.parse(deadlineText);
        LocalDate planDate = deadline.toLocalDate();
        String startTime = resolveStartTime(request.getStartTime(), planDate);
        LocalDateTime startDateTime = planDate.atTime(LocalTime.parse(startTime));
        LocalDateTime now = LocalDateTime.now();

        if (!deadline.isAfter(now)) {
            throw new ErrandPlanningException("deadline must be in the future.");
        }
        if (!startDateTime.isBefore(deadline)) {
            throw new ErrandPlanningException("startTime must be before the deadline.");
        }

        Messages planWarnings = new Messages();
        if (startDateTime.isBefore(now.minusMinutes(1))) {
            planWarnings.add("The requested start time has already passed; the plan is a "
                    + "what-if estimate from " + startTime + ".");
        }
        if (!CampusMap.isKnown(startingLocation)) {
            planWarnings.add("Starting location '" + startingLocation
                    + "' is not in the campus travel matrix; a default "
                    + CampusMap.DEFAULT_TRAVEL_MINUTES + "-minute travel estimate is used.");
        }

        PlanItem[] items = buildItems(actor, request, startingLocation, startTime);
        int deadlineMinutes = deadline.getHour() * 60 + deadline.getMinute();
        int startMinutes = Validation.minutesOfDay(startTime, "startTime");

        ErrandPlan summary = new ErrandPlan(actor.getId(), deadlineText, items.length);
        ErrandStopResponse[] stops = new ErrandStopResponse[items.length];
        PlanItem[] remaining = copyItems(items);
        int remainingCount = remaining.length;
        String currentLocation = startingLocation;
        int currentMinutes = startMinutes;
        int totalTravel = 0;
        int totalTask = 0;
        int totalWait = 0;
        int stopIndex = 0;
        boolean hasOutsideHours = false;
        boolean hasLatePreferred = false;
        boolean hasSelfRun = false;
        boolean hasUnknownLocation = !CampusMap.isKnown(startingLocation);

        while (remainingCount > 0) {
            int chosenIndex = chooseNextIndex(remaining, remainingCount,
                    currentLocation, currentMinutes, deadlineMinutes);
            PlanItem item = remaining[chosenIndex];
            ProviderChoice choice = chooseProvider(item, currentLocation, currentMinutes);

            int targetMinutes = targetMinutes(item, deadlineMinutes);
            int slack = targetMinutes - choice.completionMinutes;
            boolean withinPreferred = item.preferredMinutes < 0
                    ? choice.completionMinutes <= deadlineMinutes
                    : choice.completionMinutes <= item.preferredMinutes;
            boolean withinOpening = choice.withinOpeningHours;
            boolean missesPreferred = item.preferredMinutes >= 0
                    && choice.completionMinutes > item.preferredMinutes;

            String status;
            if (!withinOpening) {
                status = "OUTSIDE_OPENING_HOURS";
                hasOutsideHours = true;
            } else if (slack < 0) {
                status = "LATE";
            } else {
                status = "ON_TIME";
            }
            if (missesPreferred) {
                hasLatePreferred = true;
            }
            if (choice.service == null) {
                hasSelfRun = true;
            }
            if (!CampusMap.isKnown(choice.location)) {
                hasUnknownLocation = true;
            }

            Messages stopWarnings = new Messages();
            if (choice.service == null) {
                stopWarnings.add("No available marketplace provider for category "
                        + item.category.name() + "; planned as a self-run errand at "
                        + choice.location + ".");
            }
            if (!CampusMap.isKnown(choice.location)) {
                stopWarnings.add("Location '" + choice.location
                        + "' is not in the campus travel matrix; a default "
                        + CampusMap.DEFAULT_TRAVEL_MINUTES + "-minute travel estimate is used.");
            }
            if (!withinOpening) {
                stopWarnings.add("The provider is closed at the estimated time (open "
                        + choice.openTime + "-" + choice.closeTime + ").");
            }
            if (choice.waitMinutes > 0) {
                stopWarnings.add("Waiting " + choice.waitMinutes
                        + " minutes for the provider to open at " + choice.openTime + ".");
            }
            if (choice.service != null
                    && choice.service.getDurationMinutes() > item.estimatedDurationMinutes) {
                stopWarnings.add("Using the provider's duration of "
                        + choice.service.getDurationMinutes()
                        + " minutes (your estimate was " + item.estimatedDurationMinutes + ").");
            }
            if (item.preferredMinutes >= 0
                    && choice.completionMinutes > item.preferredMinutes) {
                stopWarnings.add("Estimated completion at "
                        + formatMinutes(choice.completionMinutes)
                        + " is after the preferred time "
                        + item.preferredCompletionTime + ".");
            }
            if (choice.completionMinutes > deadlineMinutes) {
                stopWarnings.add("Estimated completion at "
                        + formatMinutes(choice.completionMinutes)
                        + " is after the overall deadline "
                        + formatMinutes(deadlineMinutes) + ".");
            }
            if (choice.completionMinutes >= 1440) {
                stopWarnings.add("This stop crosses midnight; the MVP supports "
                        + "same-day plans only.");
            }

            String[] stopWarningArray = stopWarnings.toArray();
            for (int i = 0; i < stopWarningArray.length; i++) {
                planWarnings.add(item.errand.getTitle() + ": " + stopWarningArray[i]);
            }

            String providerType = choice.service == null ? "SELF_RUN" : "MARKETPLACE";
            String serviceTitle = choice.service == null
                    ? "Self-run errand" : choice.service.getTitle();
            int serviceId = choice.service == null ? 0 : choice.service.getId();
            int vendorId = choice.vendor == null ? 0 : choice.vendor.getId();
            String vendorName = choice.vendor == null
                    ? "Self-run" : choice.vendor.getBusinessName();
            String openingHours = choice.service == null
                    ? "N/A" : choice.service.getOpeningHoursText();

            stops[stopIndex] = new ErrandStopResponse(
                    stopIndex + 1,
                    item.errand.getId(),
                    item.errand.getTitle(),
                    item.category.name(),
                    item.errand.getPriority().name(),
                    item.preferredCompletionTime,
                    serviceId,
                    serviceTitle,
                    vendorId,
                    vendorName,
                    providerType,
                    choice.location,
                    choice.openTime,
                    choice.closeTime,
                    openingHours,
                    choice.travelMinutes,
                    currentLocation,
                    formatMinutes(choice.arrivalMinutes),
                    choice.waitMinutes,
                    formatMinutes(choice.startMinutes),
                    choice.taskDurationMinutes,
                    formatMinutes(choice.completionMinutes),
                    slack,
                    withinPreferred,
                    withinOpening,
                    status,
                    stopWarningArray);

            summary.addStop(item.errand.getId(), formatClock(choice.startMinutes),
                    choice.travelMinutes, choice.taskDurationMinutes);

            totalTravel += choice.travelMinutes;
            totalTask += choice.taskDurationMinutes;
            totalWait += choice.waitMinutes;
            currentLocation = choice.location;
            currentMinutes = choice.completionMinutes;

            for (int i = chosenIndex; i < remainingCount - 1; i++) {
                remaining[i] = remaining[i + 1];
            }
            remaining[remainingCount - 1] = null;
            remainingCount--;
            stopIndex++;
        }

        int finalMinutes = currentMinutes;
        int slackMinutes = deadlineMinutes - finalMinutes;
        boolean feasible = finalMinutes <= deadlineMinutes && !hasOutsideHours;
        String feasibility;
        if (!feasible) {
            feasibility = "INFEASIBLE";
        } else if (slackMinutes <= TIGHT_SLACK_MINUTES) {
            feasibility = "TIGHT";
        } else {
            feasibility = "FEASIBLE";
        }

        String message = buildMessage(feasible, slackMinutes, hasOutsideHours);
        String[] suggestions = buildSuggestions(feasible, feasibility, slackMinutes,
                hasOutsideHours, hasLatePreferred, hasSelfRun, hasUnknownLocation);

        summary.setFeasible(feasible);
        summary.setMessage(message);

        return new ErrandPlanResponse(
                actor.getId(),
                actor.getFullName(),
                startingLocation,
                startTime,
                deadlineText,
                feasible,
                feasibility,
                slackMinutes,
                formatMinutes(finalMinutes),
                planDate.atStartOfDay().plusMinutes(finalMinutes).toString(),
                totalTravel,
                totalTask,
                totalWait,
                finalMinutes - startMinutes,
                stops.length,
                stops,
                planWarnings.toArray(),
                suggestions,
                ALGORITHM_DESCRIPTION,
                false,
                message,
                summary.displayPlan());
    }

    private PlanItem[] buildItems(User actor, ErrandPlanRequest request,
                                  String startingLocation, String startTime) {
        ErrandItemRequest[] requested = request.getErrands();
        if (requested == null || requested.length == 0) {
            throw new InvalidDataException("At least one errand is required.");
        }
        if (requested.length > MAX_ERRANDS_PER_PLAN) {
            throw new InvalidDataException("A plan can contain at most "
                    + MAX_ERRANDS_PER_PLAN + " errands.");
        }

        PlanItem[] items = new PlanItem[requested.length];
        for (int i = 0; i < requested.length; i++) {
            ErrandItemRequest item = requested[i];
            if (item == null) {
                throw new InvalidDataException("errands[" + i + "] must not be null.");
            }

            String name = requireTextMax(item.getName(), "errands[" + i + "].name", 120);
            ServiceCategory category = ServiceCategory.fromText(item.getCategory());
            ErrandPriority priority = ErrandPriority.fromText(item.getPriority());

            if (item.getEstimatedDurationMinutes() == null) {
                throw new InvalidDataException(
                        "errands[" + i + "].estimatedDurationMinutes is required.");
            }
            int estimated = Validation.requireRange(
                    item.getEstimatedDurationMinutes(), 1, MAX_TASK_MINUTES,
                    "errands[" + i + "].estimatedDurationMinutes");

            String preferred = item.getPreferredCompletionTime();
            if (preferred != null && preferred.isBlank()) {
                preferred = null;
            }
            if (preferred != null) {
                preferred = Validation.requireTime(preferred,
                        "errands[" + i + "].preferredCompletionTime");
            }

            String fallbackLocation = item.getLocation();
            if (fallbackLocation == null || fallbackLocation.isBlank()) {
                fallbackLocation = startingLocation;
            } else {
                fallbackLocation = requireTextMax(fallbackLocation,
                        "errands[" + i + "].location", 80);
            }

            Errand errand = new Errand(i + 1, actor.getId(), name, priority,
                    fallbackLocation, estimated, startTime);
            int preferredMinutes = preferred == null ? -1
                    : Validation.minutesOfDay(preferred,
                            "errands[" + i + "].preferredCompletionTime");

            items[i] = new PlanItem(errand, category, preferred, preferredMinutes,
                    fallbackLocation, estimated);
        }
        return items;
    }

    /**
     * Chooses the next errand to visit. The comparison order is the documented
     * rule: earliest target time, then higher priority, then smaller slack,
     * then shorter travel, then the order the student submitted the errands in.
     */
    private int chooseNextIndex(PlanItem[] remaining, int count,
                                String currentLocation, int currentMinutes,
                                int deadlineMinutes) {
        int bestIndex = -1;
        int bestTarget = 0;
        int bestPriority = 0;
        int bestSlack = 0;
        int bestTravel = 0;
        int bestErrandId = 0;

        for (int i = 0; i < count; i++) {
            PlanItem item = remaining[i];
            ProviderChoice choice = chooseProvider(item, currentLocation, currentMinutes);
            int target = targetMinutes(item, deadlineMinutes);
            int slack = target - choice.completionMinutes;
            int priority = item.errand.getPriority().getWeight();

            boolean better;
            if (bestIndex < 0) {
                better = true;
            } else if (target != bestTarget) {
                better = target < bestTarget;
            } else if (priority != bestPriority) {
                better = priority > bestPriority;
            } else if (slack != bestSlack) {
                better = slack < bestSlack;
            } else if (choice.travelMinutes != bestTravel) {
                better = choice.travelMinutes < bestTravel;
            } else {
                better = item.errand.getId() < bestErrandId;
            }

            if (better) {
                bestIndex = i;
                bestTarget = target;
                bestPriority = priority;
                bestSlack = slack;
                bestTravel = choice.travelMinutes;
                bestErrandId = item.errand.getId();
            }
        }
        return bestIndex;
    }

    /**
     * Finds the best provider for one errand from the current location. A
     * provider whose vendor is missing, inactive or unapproved is skipped.
     * If no marketplace provider matches, the errand becomes a self-run task.
     */
    private ProviderChoice chooseProvider(PlanItem item, String fromLocation,
                                          int currentMinutes) {
        ServiceListing[] candidates = serviceManager.search(null, item.category,
                null, -1, -1, true, 0);
        ProviderChoice best = null;
        for (int i = 0; i < candidates.length; i++) {
            ServiceListing service = candidates[i];
            Vendor vendor = findActiveVendor(service.getVendorId());
            if (vendor == null) {
                continue;
            }
            ProviderChoice choice = buildChoice(item, service, vendor,
                    fromLocation, currentMinutes);
            if (best == null || isBetter(choice, best)) {
                best = choice;
            }
        }
        if (best == null) {
            return selfRunChoice(item, fromLocation, currentMinutes);
        }
        return best;
    }

    private Vendor findActiveVendor(int vendorId) {
        try {
            User user = userManager.findById(vendorId);
            if (user instanceof Vendor) {
                Vendor vendor = (Vendor) user;
                if (vendor.isActive() && vendor.isApproved()) {
                    return vendor;
                }
            }
        } catch (UserNotFoundException ex) {
            // A listing can outlive a deleted vendor; skip it during planning.
        }
        return null;
    }

    private ProviderChoice buildChoice(PlanItem item, ServiceListing service,
                                       Vendor vendor, String fromLocation,
                                       int currentMinutes) {
        int travel = CampusMap.minutesBetween(fromLocation, service.getLocation());
        int arrival = currentMinutes + travel;
        int open = Validation.minutesOfDay(service.getOpenTime(), "openTime");
        int close = Validation.minutesOfDay(service.getCloseTime(), "closeTime");
        int taskDuration = Math.max(item.estimatedDurationMinutes,
                service.getDurationMinutes());
        int start = Math.max(arrival, open);
        int completion = start + taskDuration;
        boolean within = start >= open && completion > start && completion <= close;
        return new ProviderChoice(service, vendor, service.getLocation(), taskDuration,
                travel, arrival, start - arrival, start, completion, within,
                service.getOpenTime(), service.getCloseTime());
    }

    private ProviderChoice selfRunChoice(PlanItem item, String fromLocation,
                                         int currentMinutes) {
        int travel = CampusMap.minutesBetween(fromLocation, item.fallbackLocation);
        int arrival = currentMinutes + travel;
        int taskDuration = item.estimatedDurationMinutes;
        return new ProviderChoice(null, null, item.fallbackLocation, taskDuration,
                travel, arrival, 0, arrival, arrival + taskDuration, true,
                "N/A", "N/A");
    }

    /**
     * A provider is better when it can finish during opening hours. After that,
     * the earliest completion wins, then the shortest travel, then the lowest
     * price, then the smallest service id for a stable result.
     */
    private boolean isBetter(ProviderChoice candidate, ProviderChoice current) {
        if (candidate.withinOpeningHours != current.withinOpeningHours) {
            return candidate.withinOpeningHours;
        }
        if (candidate.completionMinutes != current.completionMinutes) {
            return candidate.completionMinutes < current.completionMinutes;
        }
        if (candidate.travelMinutes != current.travelMinutes) {
            return candidate.travelMinutes < current.travelMinutes;
        }
        double candidatePrice = candidate.service == null
                ? Double.MAX_VALUE : candidate.service.getPrice();
        double currentPrice = current.service == null
                ? Double.MAX_VALUE : current.service.getPrice();
        if (candidatePrice != currentPrice) {
            return candidatePrice < currentPrice;
        }
        int candidateId = candidate.service == null
                ? Integer.MAX_VALUE : candidate.service.getId();
        int currentId = current.service == null
                ? Integer.MAX_VALUE : current.service.getId();
        return candidateId < currentId;
    }

    private int targetMinutes(PlanItem item, int deadlineMinutes) {
        if (item.preferredMinutes >= 0 && item.preferredMinutes < deadlineMinutes) {
            return item.preferredMinutes;
        }
        return deadlineMinutes;
    }

    private String resolveStartTime(String requested, LocalDate planDate) {
        if (requested == null || requested.isBlank()) {
            if (planDate.equals(LocalDate.now())) {
                return LocalTime.now().format(TIME_FORMAT);
            }
            return "09:00";
        }
        return Validation.requireTime(requested, "startTime");
    }

    private String requireTextMax(String value, String fieldName, int maxLength) {
        String text = Validation.requireText(value, fieldName);
        if (text.length() > maxLength) {
            throw new InvalidDataException(fieldName + " must be at most "
                    + maxLength + " characters.");
        }
        return text;
    }

    private String buildMessage(boolean feasible, int slackMinutes,
                                boolean hasOutsideHours) {
        if (feasible) {
            if (slackMinutes <= TIGHT_SLACK_MINUTES) {
                return "The plan is feasible but tight: only " + slackMinutes
                        + " minutes of slack before the deadline.";
            }
            return "The plan is feasible with " + slackMinutes
                    + " minutes of slack before the deadline.";
        }
        StringBuilder message = new StringBuilder("The plan is not feasible.");
        if (slackMinutes < 0) {
            message.append(" It finishes ").append(-slackMinutes)
                    .append(" minutes after the deadline.");
        }
        if (hasOutsideHours) {
            message.append(" At least one provider is closed at the estimated time.");
        }
        return message.toString();
    }

    private String[] buildSuggestions(boolean feasible, String feasibility,
                                      int slackMinutes, boolean hasOutsideHours,
                                      boolean hasLatePreferred, boolean hasSelfRun,
                                      boolean hasUnknownLocation) {
        Messages suggestions = new Messages();
        if (!feasible) {
            if (slackMinutes < 0) {
                suggestions.add("Start at least " + (-slackMinutes)
                        + " minutes earlier, move the deadline later, or remove "
                        + "a low-priority errand.");
            }
            if (hasOutsideHours) {
                suggestions.add("Choose a provider that is open at the estimated "
                        + "arrival time, or start later so the provider is open.");
            }
        }
        if (hasLatePreferred) {
            suggestions.add("Some errands miss their preferred completion time; "
                    + "consider raising their priority or splitting the plan.");
        }
        if (hasSelfRun) {
            suggestions.add("Create marketplace listings for categories without a "
                    + "provider so future plans can include vendor details.");
        }
        if (hasUnknownLocation) {
            suggestions.add("Use one of the campus locations in the travel matrix "
                    + "for more accurate travel estimates.");
        }
        if (feasible && "TIGHT".equals(feasibility)) {
            suggestions.add("Keep a buffer: only " + slackMinutes
                    + " minutes of slack remain.");
        }
        if (feasible && suggestions.isEmpty()) {
            suggestions.add("The plan fits before the deadline; use the remaining "
                    + slackMinutes + " minutes as a buffer.");
        }
        return suggestions.toArray();
    }

    private PlanItem[] copyItems(PlanItem[] source) {
        PlanItem[] copy = new PlanItem[source.length];
        for (int i = 0; i < source.length; i++) {
            copy[i] = source[i];
        }
        return copy;
    }

    /** Formats minutes after midnight as HH:mm, with a day suffix after 24:00. */
    private static String formatMinutes(int minutes) {
        int dayOffset = 0;
        int normalized = minutes;
        while (normalized >= 1440) {
            normalized -= 1440;
            dayOffset++;
        }
        while (normalized < 0) {
            normalized += 1440;
            dayOffset--;
        }
        String clock = String.format(Locale.ROOT, "%02d:%02d",
                normalized / 60, normalized % 60);
        if (dayOffset > 0) {
            return clock + " (+" + dayOffset + " day)";
        }
        if (dayOffset < 0) {
            return clock + " (" + dayOffset + " day)";
        }
        return clock;
    }

    /** Plain HH:mm for the ErrandPlan text summary. */
    private static String formatClock(int minutes) {
        int normalized = minutes % 1440;
        if (normalized < 0) {
            normalized += 1440;
        }
        return String.format(Locale.ROOT, "%02d:%02d",
                normalized / 60, normalized % 60);
    }

    /** One validated errand plus the fields the scheduler needs. */
    private static class PlanItem {

        private final Errand errand;
        private final ServiceCategory category;
        private final String preferredCompletionTime;
        private final int preferredMinutes;
        private final String fallbackLocation;
        private final int estimatedDurationMinutes;

        private PlanItem(Errand errand, ServiceCategory category,
                         String preferredCompletionTime, int preferredMinutes,
                         String fallbackLocation, int estimatedDurationMinutes) {
            this.errand = errand;
            this.category = category;
            this.preferredCompletionTime = preferredCompletionTime;
            this.preferredMinutes = preferredMinutes;
            this.fallbackLocation = fallbackLocation;
            this.estimatedDurationMinutes = estimatedDurationMinutes;
        }
    }

    /** A provider option (or a self-run fallback) with calculated times. */
    private static class ProviderChoice {

        private final ServiceListing service;
        private final Vendor vendor;
        private final String location;
        private final int taskDurationMinutes;
        private final int travelMinutes;
        private final int arrivalMinutes;
        private final int waitMinutes;
        private final int startMinutes;
        private final int completionMinutes;
        private final boolean withinOpeningHours;
        private final String openTime;
        private final String closeTime;

        private ProviderChoice(ServiceListing service, Vendor vendor, String location,
                               int taskDurationMinutes, int travelMinutes,
                               int arrivalMinutes, int waitMinutes, int startMinutes,
                               int completionMinutes, boolean withinOpeningHours,
                               String openTime, String closeTime) {
            this.service = service;
            this.vendor = vendor;
            this.location = location;
            this.taskDurationMinutes = taskDurationMinutes;
            this.travelMinutes = travelMinutes;
            this.arrivalMinutes = arrivalMinutes;
            this.waitMinutes = waitMinutes;
            this.startMinutes = startMinutes;
            this.completionMinutes = completionMinutes;
            this.withinOpeningHours = withinOpeningHours;
            this.openTime = openTime;
            this.closeTime = closeTime;
        }
    }

    /** Growable String[] used for warnings and suggestions. */
    private static class Messages {

        private String[] items = new String[8];
        private int count = 0;

        private void add(String message) {
            if (message == null || message.isBlank()) {
                return;
            }
            if (count == items.length) {
                String[] bigger = new String[items.length * 2];
                for (int i = 0; i < count; i++) {
                    bigger[i] = items[i];
                }
                items = bigger;
            }
            items[count] = message;
            count++;
        }

        private boolean isEmpty() {
            return count == 0;
        }

        private String[] toArray() {
            String[] copy = new String[count];
            for (int i = 0; i < count; i++) {
                copy[i] = items[i];
            }
            return copy;
        }
    }
}
