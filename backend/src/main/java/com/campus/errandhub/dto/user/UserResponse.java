package com.campus.errandhub.dto.user;

import com.campus.errandhub.model.Admin;
import com.campus.errandhub.model.Student;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;

/**
 * Safe public view of a user. It never contains passwordHash or passwordSalt.
 * Role-specific fields are null for the other roles, which tells the React app
 * which profile fields to render.
 */
public class UserResponse {

    private final int id;
    private final String role;
    private final String username;
    private final String fullName;
    private final String email;
    private final String phone;
    private final boolean active;
    private final String studentNumber;
    private final String businessName;
    private final String businessLocation;
    private final Boolean approved;
    private final String department;

    private UserResponse(int id, String role, String username, String fullName,
                         String email, String phone, boolean active,
                         String studentNumber, String businessName,
                         String businessLocation, Boolean approved, String department) {
        this.id = id;
        this.role = role;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.active = active;
        this.studentNumber = studentNumber;
        this.businessName = businessName;
        this.businessLocation = businessLocation;
        this.approved = approved;
        this.department = department;
    }

    public static UserResponse from(User user) {
        String studentNumber = null;
        String businessName = null;
        String businessLocation = null;
        Boolean approved = null;
        String department = null;

        if (user instanceof Student) {
            studentNumber = ((Student) user).getStudentNumber();
        } else if (user instanceof Vendor) {
            Vendor vendor = (Vendor) user;
            businessName = vendor.getBusinessName();
            businessLocation = vendor.getBusinessLocation();
            approved = vendor.isApproved();
        } else if (user instanceof Admin) {
            department = ((Admin) user).getDepartment();
        }

        return new UserResponse(user.getId(), user.getRole(), user.getUsername(),
                user.getFullName(), user.getEmail(), user.getPhone(), user.isActive(),
                studentNumber, businessName, businessLocation, approved, department);
    }

    public int getId() {
        return id;
    }

    public String getRole() {
        return role;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isActive() {
        return active;
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    public String getBusinessName() {
        return businessName;
    }

    public String getBusinessLocation() {
        return businessLocation;
    }

    public Boolean getApproved() {
        return approved;
    }

    public String getDepartment() {
        return department;
    }
}
