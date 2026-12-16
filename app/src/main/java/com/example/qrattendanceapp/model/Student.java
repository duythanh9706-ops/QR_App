package com.example.qrattendanceapp.model;

import java.io.Serializable;

public class Student implements Serializable {
    private String studentCode;
    private String fullName;
    private String classCode;

    public Student(String studentCode, String fullName, String classCode) {
        this.studentCode = studentCode;
        this.fullName = fullName;
        this.classCode = classCode;
    }

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getClassCode() { return classCode; }
    public void setClassCode(String classCode) { this.classCode = classCode; }
}
