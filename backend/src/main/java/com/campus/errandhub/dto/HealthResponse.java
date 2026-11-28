package com.campus.errandhub.dto;

/**
 * Response body for GET /api/health.
 *
 * <p>This is a plain Java class, not a Map or any other Collection Framework type.
 * Spring Boot's Jackson library converts the public getters into JSON automatically.</p>
 */
public class HealthResponse {

    private final String status;
    private final String application;
    private final String apiVersion;
    private final String timestamp;
    private final String javaVersion;

    public HealthResponse(String status,
                          String application,
                          String apiVersion,
                          String timestamp,
                          String javaVersion) {
        this.status = status;
        this.application = application;
        this.apiVersion = apiVersion;
        this.timestamp = timestamp;
        this.javaVersion = javaVersion;
    }

    public String getStatus() {
        return status;
    }

    public String getApplication() {
        return application;
    }

    public String getApiVersion() {
        return apiVersion;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public String getJavaVersion() {
        return javaVersion;
    }
}
