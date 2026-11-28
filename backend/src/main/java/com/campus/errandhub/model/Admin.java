package com.campus.errandhub.model;

import com.campus.errandhub.util.Validation;

/** A platform administrator (optional MVP extension). */
public class Admin extends User {

    private String department;

    public Admin(int id, String username, String fullName, String email, String phone,
                 String passwordHash, String passwordSalt, String department) {
        super(id, username, fullName, email, phone, passwordHash, passwordSalt);
        this.department = Validation.requireText(department, "department");
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    public String displayProfile() {
        String nl = System.lineSeparator();
        return "=== Admin Profile ===" + nl
                + commonProfileLines()
                + "Department: " + department + nl;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = Validation.requireText(department, "department");
    }
}
