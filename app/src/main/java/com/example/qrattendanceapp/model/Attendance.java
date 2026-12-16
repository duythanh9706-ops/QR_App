package com.example.qrattendanceapp.model;

import java.io.Serializable;

public class Attendance implements Serializable {
    private int id;
    private String sessionCode;
    private String studentCode;
    private String studentName;
    private String checkInTime;
    private String status;

    public Attendance(int id, String sessionCode, String studentCode, String studentName, String checkInTime, String status) {
        this.id = id;
        this.sessionCode = sessionCode;
        this.studentCode = studentCode;
        this.studentName = studentName;
        this.checkInTime = checkInTime;
        this.status = status;
    }

    public Attendance(String sessionCode, String studentCode, String studentName, String checkInTime, String status) {
        this(0, sessionCode, studentCode, studentName, checkInTime, status);
    }

    public int getId() { return id; }
    public String getSessionCode() { return sessionCode; }
    public String getStudentCode() { return studentCode; }
    public String getStudentName() { return studentName; }
    public String getCheckInTime() { return checkInTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}