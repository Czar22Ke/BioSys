package com.attendance.model;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

public class AttendanceRow {
    private final SimpleIntegerProperty id;
    private final SimpleStringProperty matricNo;
    private final SimpleStringProperty name;
    private final SimpleStringProperty courseCode;
    private final SimpleStringProperty timeIn;
    private final SimpleStringProperty timeOut;
    private final SimpleStringProperty status;

    // The constructor matches the data you pull from DatabaseHandler
    public AttendanceRow(int id, String matricNo, String name, String gender, String timestamp, String status, String courseCode) {
        this.id = new SimpleIntegerProperty(id);
        this.matricNo = new SimpleStringProperty(matricNo);
        this.name = new SimpleStringProperty(name);
        this.courseCode = new SimpleStringProperty(courseCode);
        this.status = new SimpleStringProperty(status);

        // --- THE MAGIC ROUTING LOGIC ---
        // Format the timestamp slightly if needed, or just use the raw SQLite string
        String displayTime = (timestamp != null) ? timestamp : "Unknown";

        if ("CHECK-OUT".equals(status)) {
            // If they are leaving, put the time in the Out column
            this.timeIn = new SimpleStringProperty("---");
            this.timeOut = new SimpleStringProperty(displayTime);
        } else {
            // For "PRESENT" or "LATE", put the time in the In column
            this.timeIn = new SimpleStringProperty(displayTime);
            this.timeOut = new SimpleStringProperty("---");
        }
    }



    // This constructor directly accepts separate In and Out times for the dashboard
    public AttendanceRow(String matricNo, String name, String courseCode, String timeIn, String timeOut, String status) {
        this.id = new SimpleIntegerProperty(0);
        this.matricNo = new SimpleStringProperty(matricNo);
        this.name = new SimpleStringProperty(name);
        this.courseCode = new SimpleStringProperty(courseCode);
        
        // If the database sends a null time (e.g., they haven't checked out yet), default to "---"
        this.timeIn = new SimpleStringProperty(timeIn != null ? timeIn : "---");
        this.timeOut = new SimpleStringProperty(timeOut != null ? timeOut : "---");
        this.status = new SimpleStringProperty(status != null ? status : "---");
    }
    // ==========================================
    // JavaFX GETTERS (Required for TableView)
    // ==========================================
    public int getId() { return id.get(); }
    public String getMatricNo() { return matricNo.get(); }
    public String getName() { return name.get(); }
    public String getCourseCode() { return courseCode.get(); }
    public String getTimeIn() { return timeIn.get(); }
    public String getTimeOut() { return timeOut.get(); }
    public String getStatus() { return status.get(); }

    // ==========================================
    // PROPERTY GETTERS (Allows UI to auto-update)
    // ==========================================
    public SimpleIntegerProperty idProperty() { return id; }
    public SimpleStringProperty matricNoProperty() { return matricNo; }
    public SimpleStringProperty nameProperty() { return name; }
    public SimpleStringProperty courseCodeProperty() { return courseCode; }
    public SimpleStringProperty timeInProperty() { return timeIn; }
    public SimpleStringProperty timeOutProperty() { return timeOut; }
    public SimpleStringProperty statusProperty() { return status; }



    
}