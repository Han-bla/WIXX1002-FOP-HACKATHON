package com.campus.errandhub.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP-level test for POST /api/errands/plan. It uses the real Spring context,
 * real managers, real text files and a fresh OS temp data directory.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Phase5ApiIntegrationTest {

    private static final Path DATA_DIR = createDataDir();

    @DynamicPropertySource
    static void dataDirectory(DynamicPropertyRegistry registry) {
        registry.add("app.data-dir", DATA_DIR::toString);
    }

    @Autowired
    private MockMvc mockMvc;

    private static Path createDataDir() {
        try {
            return Files.createTempDirectory("campus-errandhub-phase5-test-");
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    private String registerBody(String role, String username, String email,
                                String password, String studentNumber,
                                String businessName) {
        return "{"
                + "\"role\":\"" + role + "\","
                + "\"username\":\"" + username + "\","
                + "\"password\":\"" + password + "\","
                + "\"fullName\":\"Test User\","
                + "\"email\":\"" + email + "\","
                + "\"phone\":\"0123456789\","
                + "\"studentNumber\":" + (studentNumber == null ? "null" : "\"" + studentNumber + "\"") + ","
                + "\"businessName\":" + (businessName == null ? "null" : "\"" + businessName + "\"") + ","
                + "\"businessLocation\":" + (businessName == null ? "null" : "\"Block A\"")
                + "}";
    }

    private String serviceBody(String title, String category, double price,
                               String location, String openTime, String closeTime,
                               int durationMinutes) {
        return "{"
                + "\"title\":\"" + title + "\","
                + "\"description\":\"Phase 5 test service\","
                + "\"category\":\"" + category + "\","
                + "\"price\":" + price + ","
                + "\"location\":\"" + location + "\","
                + "\"openTime\":\"" + openTime + "\","
                + "\"closeTime\":\"" + closeTime + "\","
                + "\"durationMinutes\":" + durationMinutes
                + "}";
    }

    private String errand(String name, String category, String priority,
                          String preferred, int duration) {
        return "{"
                + "\"name\":\"" + name + "\","
                + "\"category\":\"" + category + "\","
                + "\"priority\":\"" + priority + "\","
                + "\"preferredCompletionTime\":"
                + (preferred == null ? "null" : "\"" + preferred + "\"") + ","
                + "\"estimatedDurationMinutes\":" + duration
                + "}";
    }

    private String planBody(String startTime, String deadline, String errandsJson) {
        return "{"
                + "\"startingLocation\":\"Library\","
                + "\"startTime\":\"" + startTime + "\","
                + "\"deadline\":\"" + deadline + "\","
                + "\"errands\":" + errandsJson
                + "}";
    }

    private String futureDeadline(String time) {
        return LocalDate.now().plusDays(7) + "T" + time;
    }

    private String register(String role, String username, String email,
                            String password, String studentNumber,
                            String businessName) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody(role, username, email, password,
                                studentNumber, businessName)))
                .andExpect(status().isCreated())
                .andReturn();
        return result.getResponse().getContentAsString();
    }

    private int createService(String vendorToken, String body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/services")
                        .header("Authorization", "Bearer " + vendorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    @Test
    void fullPlanFlow() throws Exception {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000L);
        String vendorBody = register("VENDOR", "p5vendor" + suffix,
                "p5vendor" + suffix + "@campus.edu", "Vendor@123", null,
                "Campus Print");
        String vendorToken = JsonPath.read(vendorBody, "$.token");
        int vendorId = JsonPath.read(vendorBody, "$.user.id");

        createService(vendorToken, serviceBody("Library printing", "PRINTING",
                0.20, "Library", "08:00", "18:00", 10));
        createService(vendorToken, serviceBody("Parcel collection", "PARCEL",
                2.00, "Block C", "09:00", "17:00", 15));
        createService(vendorToken, serviceBody("Notebook", "ESSENTIALS",
                3.50, "Student Center", "08:00", "20:00", 10));

        String studentBody = register("STUDENT", "p5student" + suffix,
                "p5student" + suffix + "@campus.edu", "Student@123",
                "P5" + suffix, null);
        String studentToken = JsonPath.read(studentBody, "$.token");
        int studentId = JsonPath.read(studentBody, "$.user.id");

        String errands = "["
                + errand("Buy notebook", "ESSENTIALS", "MEDIUM", "13:55", 10) + ","
                + errand("Collect parcel", "PARCEL", "URGENT", "13:40", 15) + ","
                + errand("Print assignment", "PRINTING", "HIGH", "13:20", 10)
                + "]";

        mockMvc.perform(post("/api/errands/plan")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(planBody("13:00", futureDeadline("14:00"), errands)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(studentId))
                .andExpect(jsonPath("$.studentName").value("Test User"))
                .andExpect(jsonPath("$.feasible").value(true))
                .andExpect(jsonPath("$.feasibility").value("TIGHT"))
                .andExpect(jsonPath("$.optimal").value(false))
                .andExpect(jsonPath("$.stopCount").value(3))
                .andExpect(jsonPath("$.totalTravelMinutes").value(13))
                .andExpect(jsonPath("$.totalTaskMinutes").value(35))
                .andExpect(jsonPath("$.totalWaitMinutes").value(0))
                .andExpect(jsonPath("$.totalDurationMinutes").value(48))
                .andExpect(jsonPath("$.slackMinutes").value(12))
                .andExpect(jsonPath("$.estimatedCompletionTime").value("13:48"))
                .andExpect(jsonPath("$.stops[0].order").value(1))
                .andExpect(jsonPath("$.stops[0].errandName").value("Print assignment"))
                .andExpect(jsonPath("$.stops[0].category").value("PRINTING"))
                .andExpect(jsonPath("$.stops[0].priority").value("HIGH"))
                .andExpect(jsonPath("$.stops[0].serviceTitle").value("Library printing"))
                .andExpect(jsonPath("$.stops[0].vendorId").value(vendorId))
                .andExpect(jsonPath("$.stops[0].vendorName").value("Campus Print"))
                .andExpect(jsonPath("$.stops[0].providerType").value("MARKETPLACE"))
                .andExpect(jsonPath("$.stops[0].location").value("Library"))
                .andExpect(jsonPath("$.stops[0].travelMinutes").value(0))
                .andExpect(jsonPath("$.stops[0].startTime").value("13:00"))
                .andExpect(jsonPath("$.stops[0].completionTime").value("13:10"))
                .andExpect(jsonPath("$.stops[0].status").value("ON_TIME"))
                .andExpect(jsonPath("$.stops[1].errandName").value("Collect parcel"))
                .andExpect(jsonPath("$.stops[1].travelMinutes").value(8))
                .andExpect(jsonPath("$.stops[1].completionTime").value("13:33"))
                .andExpect(jsonPath("$.stops[2].errandName").value("Buy notebook"))
                .andExpect(jsonPath("$.stops[2].travelMinutes").value(5))
                .andExpect(jsonPath("$.stops[2].completionTime").value("13:48"))
                .andExpect(jsonPath("$.algorithm").isNotEmpty())
                .andExpect(jsonPath("$.textSummary").isNotEmpty());
    }

    @Test
    void selfRunFallbackIsReported() throws Exception {
        String suffix = String.valueOf((System.nanoTime() / 3) % 1_000_000L);
        String studentBody = register("STUDENT", "p5self" + suffix,
                "p5self" + suffix + "@campus.edu", "Student@123",
                "P5S" + suffix, null);
        String studentToken = JsonPath.read(studentBody, "$.token");

        String errands = "["
                + "{\"name\":\"Do laundry\",\"category\":\"LAUNDRY\","
                + "\"priority\":\"MEDIUM\",\"preferredCompletionTime\":null,"
                + "\"estimatedDurationMinutes\":20,\"location\":\"Hostel\"}"
                + "]";

        mockMvc.perform(post("/api/errands/plan")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(planBody("13:00", futureDeadline("14:00"), errands)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feasible").value(true))
                .andExpect(jsonPath("$.stops[0].providerType").value("SELF_RUN"))
                .andExpect(jsonPath("$.stops[0].serviceId").value(0))
                .andExpect(jsonPath("$.stops[0].vendorId").value(0))
                .andExpect(jsonPath("$.stops[0].location").value("Hostel"))
                .andExpect(jsonPath("$.stops[0].travelMinutes").value(10))
                .andExpect(jsonPath("$.stops[0].completionTime").value("13:30"))
                .andExpect(jsonPath("$.warnings").isNotEmpty());
    }

    @Test
    void authAndValidationErrorsReturnJsonBodies() throws Exception {
        String suffix = String.valueOf((System.nanoTime() / 7) % 1_000_000L);
        String vendorBody = register("VENDOR", "p5guard" + suffix,
                "p5guard" + suffix + "@campus.edu", "Vendor@123", null,
                "Guard Print");
        String vendorToken = JsonPath.read(vendorBody, "$.token");
        String studentBody = register("STUDENT", "p5guardstudent" + suffix,
                "p5guardstudent" + suffix + "@campus.edu", "Student@123",
                "P5G" + suffix, null);
        String studentToken = JsonPath.read(studentBody, "$.token");

        String errands = "["
                + errand("Print assignment", "PRINTING", "HIGH", null, 10)
                + "]";
        String validBody = planBody("13:00", futureDeadline("14:00"), errands);

        // No token -> 401.
        mockMvc.perform(post("/api/errands/plan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Vendor token -> 403.
        mockMvc.perform(post("/api/errands/plan")
                        .header("Authorization", "Bearer " + vendorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Empty errands -> bean validation 400.
        mockMvc.perform(post("/api/errands/plan")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(planBody("13:00", futureDeadline("14:00"), "[]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("errands"));

        // Unknown category -> service validation 400.
        String badCategory = "["
                + errand("Strange task", "MAGIC", "HIGH", null, 10)
                + "]";
        mockMvc.perform(post("/api/errands/plan")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(planBody("13:00", futureDeadline("14:00"), badCategory)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Past deadline -> ErrandPlanningException 400.
        String past = LocalDate.now().minusDays(1) + "T14:00";
        mockMvc.perform(post("/api/errands/plan")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(planBody("13:00", past, errands)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("deadline must be in the future."));
    }
}
