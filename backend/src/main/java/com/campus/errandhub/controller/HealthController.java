package com.campus.errandhub.controller;

import com.campus.errandhub.dto.HealthResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Technical health check. It proves that Tomcat is running, Spring MVC is
 * dispatching requests and JSON serialization works.
 *
 * <p>This is infrastructure only - it contains no business logic.</p>
 */
@RestController
@RequestMapping(path = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
public class HealthController {

    private static final String APPLICATION_NAME = "Campus Errand Hub";
    private static final String API_VERSION = "0.1.0";

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse(
                "UP",
                APPLICATION_NAME,
                API_VERSION,
                Instant.now().toString(),
                System.getProperty("java.version")
        );
    }
}
