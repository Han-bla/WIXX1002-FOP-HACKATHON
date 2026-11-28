package com.campus.errandhub.model;

import com.campus.errandhub.util.Validation;

/** A student who books services and creates errands. */
public class Student extends User {

    private String studentNumber;

    public Student(int id, String username, String fullName, String email, String phone,
                   String passwordHash, String passwordSalt, String studentNumber) {
        super(id, username, fullName, email, phone, passwordHash, passwordSalt);
        this.studentNumber = Validation.requireText(studentNumber, "studentNumber");
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }

    @Override
    public String displayProfile() {
        String nl = System.lineSeparator();
        return "=== Student Profile ===" + nl
                + commonProfileLines()
                + "Student no: " + studentNumber + nl;
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    public void setStudentNumber(String studentNumber) {
        this.studentNumber = Validation.requireText(studentNumber, "studentNumber");
    }
}
