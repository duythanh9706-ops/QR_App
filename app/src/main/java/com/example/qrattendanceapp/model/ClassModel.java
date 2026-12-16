package com.example.qrattendanceapp.model;

import java.io.Serializable;

public class ClassModel implements Serializable {
    private String classCode;
    private String className;
    private String semester;

    public ClassModel(String classCode, String className, String semester) {
        this.classCode = classCode;
        this.className = className;
        this.semester = semester;
    }

    public String getClassCode() { return classCode; }
    public void setClassCode(String classCode) { this.classCode = classCode; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }
}
