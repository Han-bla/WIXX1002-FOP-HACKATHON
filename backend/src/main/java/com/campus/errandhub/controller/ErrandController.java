package com.campus.errandhub.controller;

import com.campus.errandhub.dto.errand.ErrandPlanRequest;
import com.campus.errandhub.dto.errand.ErrandPlanResponse;
import com.campus.errandhub.model.User;
import com.campus.errandhub.service.AuthenticationService;
import com.campus.errandhub.service.SmartErrandAssistant;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Smart Errand Assistant endpoints.
 *
 * <p>Only a STUDENT may plan errands, and the student id comes from the Bearer
 * token. The request body contains the errands and the plan constraints, never
 * the student's identity.</p>
 */
@RestController
@RequestMapping(path = "/api/errands", produces = MediaType.APPLICATION_JSON_VALUE)
public class ErrandController {

    private final SmartErrandAssistant smartErrandAssistant;
    private final AuthenticationService authenticationService;

    public ErrandController(SmartErrandAssistant smartErrandAssistant,
                            AuthenticationService authenticationService) {
        this.smartErrandAssistant = smartErrandAssistant;
        this.authenticationService = authenticationService;
    }

    /**
     * POST /api/errands/plan
     *
     * <p>Validates the structured errands, matches providers, calculates the
     * recommended sequence and returns warnings/suggestions. An unrealistic
     * schedule is a normal 200 response with {@code feasible=false}; malformed
     * input or a past deadline is a 400 error.</p>
     */
    @PostMapping(path = "/plan", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ErrandPlanResponse plan(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization,
            @Valid @RequestBody ErrandPlanRequest request) {
        User student = authenticationService.authenticate(authorization);
        return smartErrandAssistant.plan(student, request);
    }
}
