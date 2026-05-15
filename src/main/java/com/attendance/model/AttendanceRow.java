package com.attendance.model;

public class AttendanceRow {
    private final int id; // Added ID field
    private final String name;
    private final String matricNo;
    private final String timeIn;
    private final String timeOut;
    private final String status;
    private final String courseCode;

    // Updated Constructor to include ID
    public AttendanceRow(int id, String name, String matricNo, String timeIn, String timeOut, String status, String courseCode) {
        this.id = id;
        this.name = name;
        this.matricNo = matricNo;
        this.timeIn = timeIn;
        this.timeOut = timeOut;
        this.status = status;
        this.courseCode = courseCode;
    }

    public int getId() { return id; } // Getter for ID
    public String getName() { return name; }
    public String getMatricNo() { return matricNo; }
    public String getTimeIn() { return timeIn; }
    public String getTimeOut() { return timeOut; }
    public String getStatus() { return status; }
    public String getCourseCode() { return courseCode; }
}