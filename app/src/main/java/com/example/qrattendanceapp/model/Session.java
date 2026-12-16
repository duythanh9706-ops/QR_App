package com.example.qrattendanceapp.model;

import java.io.Serializable;

public class Session implements Serializable {
    private String sessionCode;
    private String classCode;
    private String sessionDate;
    private String note;

    public Session(String sessionCode, String classCode, String sessionDate, String note) {
        this.sessionCode = sessionCode;
        this.classCode = classCode;
        this.sessionDate = sessionDate;
        this.note = note;
    }

    public String getSessionCode() { return sessionCode; }
    public void setSessionCode(String sessionCode) { this.sessionCode = sessionCode; }
    public String getClassCode() { return classCode; }
    public void setClassCode(String classCode) { this.classCode = classCode; }
    public String getSessionDate() { return sessionDate; }
    public void setSessionDate(String sessionDate) { this.sessionDate = sessionDate; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
