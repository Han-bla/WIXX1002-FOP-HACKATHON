package com.campus.errandhub.service;

import com.campus.errandhub.dto.auth.AuthResponse;
import com.campus.errandhub.dto.auth.LoginRequest;
import com.campus.errandhub.dto.auth.RegisterRequest;
import com.campus.errandhub.exception.AccessDeniedException;
import com.campus.errandhub.exception.AuthenticationRequiredException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.InvalidLoginException;
import com.campus.errandhub.exception.UserAlreadyExistsException;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.User;
import com.campus.errandhub.security.SessionManager;
import com.campus.errandhub.storage.FileManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticationServiceTest {

    @TempDir
    Path tempDir;

    private FileManager fileManager;
    private UserManager userManager;
    private AuthenticationService authService;

    @BeforeEach
    void setUp() {
        fileManager = new FileManager(tempDir.resolve("data").toString());
        userManager = new UserManager(fileManager);
        authService = new AuthenticationService(userManager, new SessionManager());
    }

    private RegisterRequest studentRequest(String username, String email) {
        RegisterRequest request = new RegisterRequest();
        request.setRole("STUDENT");
        request.setUsername(username);
        request.setPassword("Student@123");
        request.setFullName("Ali Rahman");
        request.setEmail(email);
        request.setPhone("0123456789");
        request.setStudentNumber("A1001");
        return request;
    }

    private RegisterRequest vendorRequest(String username, String email) {
        RegisterRequest request = new RegisterRequest();
        request.setRole("VENDOR");
        request.setUsername(username);
        request.setPassword("Vendor@123");
        request.setFullName("Campus Print");
        request.setEmail(email);
        request.setPhone("0199999999");
        request.setBusinessName("Campus Print");
        request.setBusinessLocation("Block A");
        return request;
    }

    @Test
    void registersStudentWithHashedPasswordAndToken() throws Exception {
        AuthResponse response = authService.register(
                studentRequest("ali", "ALI@Campus.edu"));

        assertNotNull(response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals("STUDENT", response.getUser().getRole());
        assertEquals(1, response.getUser().getId());
        assertEquals("ali@campus.edu", response.getUser().getEmail());
        assertEquals("A1001", response.getUser().getStudentNumber());
        assertTrue(response.getUser().isActive());

        String usersFile = Files.readString(
                fileManager.getDataDirectory().resolve("users.txt"), StandardCharsets.UTF_8);
        assertTrue(usersFile.contains("STUDENT"));
        assertFalse(usersFile.contains("Student@123"));
    }

    @Test
    void registersVendorWithBusinessFields() {
        AuthResponse response = authService.register(
                vendorRequest("printshop", "print@campus.edu"));

        assertEquals("VENDOR", response.getUser().getRole());
        assertEquals("Campus Print", response.getUser().getBusinessName());
        assertEquals("Block A", response.getUser().getBusinessLocation());
        assertEquals(Boolean.TRUE, response.getUser().getApproved());
    }

    @Test
    void duplicateEmailIsRejected() {
        authService.register(studentRequest("ali", "ali@campus.edu"));

        RegisterRequest second = studentRequest("bala", "ali@campus.edu");
        assertThrows(UserAlreadyExistsException.class, () -> authService.register(second));
    }

    @Test
    void duplicateUsernameIsRejected() {
        authService.register(studentRequest("ali", "ali@campus.edu"));

        RegisterRequest second = studentRequest("ali", "other@campus.edu");
        assertThrows(UserAlreadyExistsException.class, () -> authService.register(second));
    }

    @Test
    void adminCannotSelfRegisterThroughPublicApi() {
        RegisterRequest request = studentRequest("admin", "admin@campus.edu");
        request.setRole("ADMIN");
        assertThrows(InvalidDataException.class, () -> authService.register(request));
    }

    @Test
    void missingStudentNumberIsRejected() {
        RegisterRequest request = studentRequest("ali", "ali@campus.edu");
        request.setStudentNumber("   ");
        assertThrows(InvalidDataException.class, () -> authService.register(request));
    }

    @Test
    void weakPasswordIsRejected() {
        RegisterRequest request = studentRequest("ali", "ali@campus.edu");
        request.setPassword("password");
        assertThrows(InvalidDataException.class, () -> authService.register(request));
    }

    @Test
    void loginAcceptsUsernameOrEmail() {
        authService.register(studentRequest("ali", "ali@campus.edu"));

        LoginRequest byUsername = new LoginRequest();
        byUsername.setIdentifier("ali");
        byUsername.setPassword("Student@123");
        assertNotNull(authService.login(byUsername).getToken());

        LoginRequest byEmail = new LoginRequest();
        byEmail.setIdentifier("ALI@campus.edu");
        byEmail.setPassword("Student@123");
        assertNotNull(authService.login(byEmail).getToken());
    }

    @Test
    void wrongPasswordIsRejected() {
        authService.register(studentRequest("ali", "ali@campus.edu"));

        LoginRequest login = new LoginRequest();
        login.setIdentifier("ali");
        login.setPassword("Wrong@123");
        assertThrows(InvalidLoginException.class, () -> authService.login(login));
    }

    @Test
    void unknownUserIsRejectedWithGenericMessage() {
        LoginRequest login = new LoginRequest();
        login.setIdentifier("nobody");
        login.setPassword("Student@123");
        InvalidLoginException error = assertThrows(InvalidLoginException.class,
                () -> authService.login(login));
        assertEquals("Invalid username/email or password.", error.getMessage());
    }

    @Test
    void inactiveAccountCannotLogin() {
        AuthResponse response = authService.register(
                studentRequest("ali", "ali@campus.edu"));
        userManager.deactivateUser(response.getUser().getId());

        LoginRequest login = new LoginRequest();
        login.setIdentifier("ali");
        login.setPassword("Student@123");
        assertThrows(InvalidLoginException.class, () -> authService.login(login));
    }

    @Test
    void tokenIdentifiesTheUser() {
        AuthResponse response = authService.register(
                studentRequest("ali", "ali@campus.edu"));

        User user = authService.authenticate("Bearer " + response.getToken());
        assertEquals(response.getUser().getId(), user.getId());
        assertEquals("STUDENT", user.getRole());
    }

    @Test
    void missingOrInvalidTokenIsRejected() {
        assertThrows(AuthenticationRequiredException.class,
                () -> authService.authenticate(null));
        assertThrows(AuthenticationRequiredException.class,
                () -> authService.authenticate("Token abc"));
        assertThrows(AuthenticationRequiredException.class,
                () -> authService.authenticate("Bearer not-a-real-token"));
    }

    @Test
    void requireRoleRejectsWrongRole() {
        authService.register(studentRequest("ali", "ali@campus.edu"));
        User student = userManager.findByUsername("ali");

        assertThrows(AccessDeniedException.class,
                () -> authService.requireRole(student, "VENDOR"));
        assertEquals(student, authService.requireRole(student, "STUDENT"));
    }

    @Test
    void logoutInvalidatesTheToken() {
        AuthResponse response = authService.register(
                studentRequest("ali", "ali@campus.edu"));
        String header = "Bearer " + response.getToken();

        authService.logout(header);
        assertThrows(AuthenticationRequiredException.class,
                () -> authService.authenticate(header));
    }

    @Test
    void registeredUserCanLoginAfterReloadFromDisk() {
        authService.register(studentRequest("ali", "ali@campus.edu"));

        FileManager restartedFileManager = new FileManager(
                tempDir.resolve("data").toString());
        UserManager restartedUsers = new UserManager(restartedFileManager);
        User[] loaded = restartedFileManager.loadUsers();
        for (int i = 0; i < loaded.length; i++) {
            restartedUsers.addLoadedUser(loaded[i]);
        }
        AuthenticationService restartedAuth = new AuthenticationService(
                restartedUsers, new SessionManager());

        LoginRequest login = new LoginRequest();
        login.setIdentifier("ali");
        login.setPassword("Student@123");
        assertNotNull(restartedAuth.login(login).getToken());
    }
}
