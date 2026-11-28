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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full HTTP-level flow through the real Spring context, real managers and real
 * text files. The data directory is a fresh OS temp directory, so this test
 * never touches backend/data.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Phase4ApiIntegrationTest {

    private static final Path DATA_DIR = createDataDir();

    @DynamicPropertySource
    static void dataDirectory(DynamicPropertyRegistry registry) {
        registry.add("app.data-dir", DATA_DIR::toString);
    }

    @Autowired
    private MockMvc mockMvc;

    private static Path createDataDir() {
        try {
            return Files.createTempDirectory("campus-errandhub-api-test-");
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

    private String serviceBody(String title, String category, double price) {
        return "{"
                + "\"title\":\"" + title + "\","
                + "\"description\":\"Black and white A4 printing\","
                + "\"category\":\"" + category + "\","
                + "\"price\":" + price + ","
                + "\"location\":\"Block A\","
                + "\"openTime\":\"08:00\","
                + "\"closeTime\":\"18:00\","
                + "\"durationMinutes\":10"
                + "}";
    }

    @Test
    void fullApiFlow() throws Exception {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000L);
        String studentUsername = "student" + suffix;
        String vendorUsername = "vendor" + suffix;
        String studentEmail = studentUsername + "@campus.edu";
        String vendorEmail = vendorUsername + "@campus.edu";
        String studentPassword = "Student@123";
        String vendorPassword = "Vendor@123";

        // 1. Register a student. Registration logs the user in and returns a token.
        MvcResult studentResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("STUDENT", studentUsername, studentEmail,
                                studentPassword, "A" + suffix, null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.user.studentNumber").value("A" + suffix))
                .andReturn();
        String studentBody = studentResult.getResponse().getContentAsString();
        String studentToken = JsonPath.read(studentBody, "$.token");
        int studentId = JsonPath.read(studentBody, "$.user.id");

        // 2. Register a vendor.
        MvcResult vendorResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("VENDOR", vendorUsername, vendorEmail,
                                vendorPassword, null, "Campus Print")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("VENDOR"))
                .andExpect(jsonPath("$.user.businessName").value("Campus Print"))
                .andExpect(jsonPath("$.user.approved").value(true))
                .andReturn();
        String vendorBody = vendorResult.getResponse().getContentAsString();
        String vendorToken = JsonPath.read(vendorBody, "$.token");
        int vendorId = JsonPath.read(vendorBody, "$.user.id");

        // 3. Duplicate email -> 409.
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("STUDENT", "other" + suffix, studentEmail,
                                studentPassword, "B" + suffix, null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));

        // 4. Wrong password -> 401 with a generic message.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + studentUsername
                                + "\",\"password\":\"Wrong@123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 5. Login with the email address -> 200.
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + studentEmail
                                + "\",\"password\":\"" + studentPassword + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(studentId))
                .andReturn();
        String loginToken = JsonPath.read(
                loginResult.getResponse().getContentAsString(), "$.token");

        // 6. User identification.
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.email").value(studentEmail));

        // 7. No token -> 401.
        mockMvc.perform(post("/api/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(serviceBody("A4 Printing", "PRINTING", 8.00)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 8. Student token on a vendor action -> 403.
        mockMvc.perform(post("/api/services")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(serviceBody("A4 Printing", "PRINTING", 8.00)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 9. Vendor creates a listing; vendorId comes from the token.
        MvcResult serviceResult = mockMvc.perform(post("/api/services")
                        .header("Authorization", "Bearer " + vendorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(serviceBody("A4 Printing", "PRINTING", 8.00)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vendorId").value(vendorId))
                .andExpect(jsonPath("$.vendorName").value("Campus Print"))
                .andExpect(jsonPath("$.available").value(true))
                .andReturn();
        int serviceId = JsonPath.read(
                serviceResult.getResponse().getContentAsString(), "$.id");

        // 10. Public list and search.
        mockMvc.perform(get("/api/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.services[0].title").value("A4 Printing"));

        mockMvc.perform(get("/api/services").param("keyword", "print"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));

        mockMvc.perform(get("/api/services").param("category", "LAUNDRY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));

        // 11. Details.
        mockMvc.perform(get("/api/services/" + serviceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(serviceId))
                .andExpect(jsonPath("$.openingHoursText").value("08:00 - 18:00"));

        // 12. Availability at a requested time.
        mockMvc.perform(get("/api/services/" + serviceId + "/availability")
                        .param("time", "10:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.openAtRequestedTime").value(true));

        // 13. Student creates a booking. Price comes from the service.
        String bookingDate = LocalDate.now().plusDays(1).toString();
        MvcResult bookingResult = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceId\":" + serviceId
                                + ",\"scheduledDate\":\"" + bookingDate
                                + "\",\"scheduledTime\":\"10:00\","
                                + "\"notes\":\"Print 40 pages\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(studentId))
                .andExpect(jsonPath("$.vendorId").value(vendorId))
                .andExpect(jsonPath("$.totalPrice").value(8.00))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.nextStatuses[0]").value("CANCELLED"))
                .andReturn();
        int bookingId = JsonPath.read(
                bookingResult.getResponse().getContentAsString(), "$.id");

        // 14. Student booking list.
        mockMvc.perform(get("/api/bookings/student/" + studentId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.bookings[0].id").value(bookingId));

        // 15. Vendor booking list.
        mockMvc.perform(get("/api/bookings/vendor/" + vendorId)
                        .header("Authorization", "Bearer " + vendorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.bookings[0].nextStatuses[0]").value("ACCEPTED"));

        // 16. Accept -> start -> ready -> complete.
        mockMvc.perform(patch("/api/bookings/" + bookingId + "/status")
                        .header("Authorization", "Bearer " + vendorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        mockMvc.perform(patch("/api/bookings/" + bookingId + "/status")
                        .header("Authorization", "Bearer " + vendorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/bookings/" + bookingId + "/status")
                        .header("Authorization", "Bearer " + vendorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"READY_FOR_COLLECTION\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY_FOR_COLLECTION"));

        mockMvc.perform(patch("/api/bookings/" + bookingId + "/status")
                        .header("Authorization", "Bearer " + vendorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 17. Illegal transition after COMPLETED -> 400.
        mockMvc.perform(patch("/api/bookings/" + bookingId + "/status")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 18. Soft delete deactivates but keeps the listing.
        mockMvc.perform(delete("/api/services/" + serviceId)
                        .header("Authorization", "Bearer " + vendorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/services/" + serviceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        mockMvc.perform(get("/api/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));

        mockMvc.perform(get("/api/services").param("availableOnly", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));

        // 19. Logout invalidates the token.
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validationAndNotFoundErrorsReturnJsonBodies() throws Exception {
        String suffix = String.valueOf((System.nanoTime() / 7) % 1_000_000L);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("STUDENT", "bad" + suffix,
                                "not-an-email", "Student@123", "A" + suffix, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("email"));

        mockMvc.perform(get("/api/services/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));

        mockMvc.perform(get("/api/services/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound());
    }
}
