package com.campus.errandhub.manager;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.UserAlreadyExistsException;
import com.campus.errandhub.exception.UserNotFoundException;
import com.campus.errandhub.model.Admin;
import com.campus.errandhub.model.Student;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserManagerTest {

    private UserManager manager;

    @BeforeEach
    void setUp() {
        manager = new UserManager();
    }

    private Student newStudent(String username) {
        return manager.registerStudent(username, "Student " + username,
                username + "@campus.edu", "0123456789", "demo-hash", "demo-salt", "S-" + username);
    }

    @Test
    void registersAllRolesWithSequentialIds() {
        Student student = newStudent("ali");
        Vendor vendor = manager.registerVendor("printshop", "Print Shop", "print@campus.edu",
                "0199999999", "demo-hash", "demo-salt", "Campus Print", "Block A");
        Admin admin = manager.registerAdmin("admin", "Siti", "admin@campus.edu",
                "0188888888", "demo-hash", "demo-salt", "Student Affairs");

        assertEquals(1, student.getId());
        assertEquals(2, vendor.getId());
        assertEquals(3, admin.getId());
        assertEquals(3, manager.getUserCount());
        assertEquals("STUDENT", student.getRole());
        assertEquals("VENDOR", vendor.getRole());
        assertEquals("ADMIN", admin.getRole());
    }

    @Test
    void duplicateUsernameIsRejectedIgnoringCase() {
        newStudent("ali");
        assertThrows(UserAlreadyExistsException.class, () -> newStudent("ALI"));
    }

    @Test
    void duplicateEmailIsRejectedIgnoringCase() {
        newStudent("ali");
        assertThrows(UserAlreadyExistsException.class, () -> manager.registerStudent(
                "ali2", "Ali Two", "ALI@CAMPUS.EDU", "0123456789",
                "demo-hash", "demo-salt", "S-2"));
    }

    @Test
    void findByIdThrowsWhenMissing() {
        assertThrows(UserNotFoundException.class, () -> manager.findById(99));
    }

    @Test
    void findAllReturnsACopy() {
        newStudent("ali");
        User[] copy = manager.findAll();
        assertEquals(1, copy.length);

        copy[0] = null; // must not affect the manager's internal array

        assertEquals(1, manager.getUserCount());
        assertNotNull(manager.findById(1));
    }

    @Test
    void polymorphismThroughUserArray() {
        newStudent("ali");
        manager.registerVendor("printshop", "Print Shop", "print@campus.edu",
                "0199999999", "demo-hash", "demo-salt", "Campus Print", "Block A");
        manager.registerAdmin("admin", "Siti", "admin@campus.edu",
                "0188888888", "demo-hash", "demo-salt", "Student Affairs");

        User[] all = manager.findAll();
        assertEquals(3, all.length);

        // Dynamic dispatch: the same call runs a different override per object.
        assertEquals("STUDENT", all[0].getRole());
        assertEquals("VENDOR", all[1].getRole());
        assertEquals("ADMIN", all[2].getRole());
        assertTrue(all[0].displayProfile().contains("Student no"));
        assertTrue(all[1].displayProfile().contains("Business"));
        assertTrue(all[2].displayProfile().contains("Department"));
    }

    @Test
    void profileNeverShowsPasswordHashOrSalt() {
        Student student = newStudent("ali");
        String profile = student.displayProfile();
        assertFalse(profile.contains("demo-hash"));
        assertFalse(profile.contains("demo-salt"));
    }

    @Test
    void capacityIsEnforced() {
        for (int i = 1; i <= UserManager.MAX_USERS; i++) {
            newStudent("user" + i);
        }
        assertEquals(UserManager.MAX_USERS, manager.getUserCount());
        assertThrows(InvalidDataException.class, () -> newStudent("overflow"));
    }

    @Test
    void loadedUserAdvancesNextId() {
        manager.addLoadedUser(new Student(50, "loaded", "Loaded User",
                "loaded@campus.edu", "0123456789", "demo-hash", "demo-salt", "S-50"));

        Student fresh = newStudent("fresh");
        assertEquals(51, fresh.getId());
    }

    @Test
    void findByRoleReturnsOnlyMatchingUsers() {
        newStudent("ali");
        newStudent("bala");
        manager.registerVendor("printshop", "Print Shop", "print@campus.edu",
                "0199999999", "demo-hash", "demo-salt", "Campus Print", "Block A");

        User[] students = manager.findByRole("student");
        assertEquals(2, students.length);
        assertEquals("STUDENT", students[0].getRole());
        assertEquals("STUDENT", students[1].getRole());
    }
}
