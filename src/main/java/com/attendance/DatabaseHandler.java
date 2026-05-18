package com.attendance;

import com.attendance.model.AttendanceRow;
import com.attendance.model.User;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class DatabaseHandler {
 
// --- ONLY ONE DEFINITION ALLOWED ---
    private static final String DB_URL = "jdbc:sqlite:attendance_system.db";
    private static java.time.LocalTime lateThreshold = java.time.LocalTime.of(8, 30);
    private static String currentCourseCode = "GENERAL"; // <--- Ensure this appears ONLY ONCE
    // -----------------------------------

    public static void setCourseCode(String code) {
        currentCourseCode = code;
    }
    
    public static String getCourseCode() {
        return currentCourseCode;
    }

    public static java.time.LocalTime getLateThreshold() {
        return lateThreshold;
    }
    
    
    public static void updateStudentStatus(String matric, String newStatus) {
        String sql = "UPDATE attendance_logs SET status = ? WHERE matric_no = ? AND date(timestamp) = date('now', 'localtime')";
        
        try (java.sql.Connection conn = connect();
             java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, newStatus);
            pstmt.setString(2, matric);
            pstmt.executeUpdate();
            System.out.println("Updated " + matric + " to " + newStatus);
            
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
        }
    }

    public static Connection connect() {
        Connection conn = null;
        try {
            conn = DriverManager.getConnection(DB_URL);
        } catch (SQLException e) {
            System.out.println("Connection Error: " + e.getMessage());
        }
        return conn;
    }

      public static void setLateThreshold(int hour, int minute) {
        lateThreshold = LocalTime.of(hour, minute);
        System.out.println("New Lateness Threshold set to: " + lateThreshold);
    }
    
    public static String getLateThresholdString() {
        return lateThreshold.toString();
    }

    public static void initializeDatabase() {
        // 1. SQL to create the ATTENDANCE LOGS table (with course_code)
        String sqlLogs = "CREATE TABLE IF NOT EXISTS attendance_logs (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                         "matric_no TEXT," +
                         "timestamp DATETIME DEFAULT CURRENT_TIMESTAMP," +
                         "status TEXT," +
                         "course_code TEXT" + // <--- Ensure this is here!
                         ")";

        // 2. SQL to create the USERS table (This was missing!)
        String sqlUsers = "CREATE TABLE IF NOT EXISTS users (" +
                          "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                          "name TEXT," +
                          "matric_no TEXT UNIQUE," +
                          "fingerprint BLOB" +
                          ")";

        try (java.sql.Connection conn = connect();
             java.sql.Statement stmt = conn.createStatement()) {

            // Run both commands
            stmt.execute(sqlLogs);
            stmt.execute(sqlUsers); 
            
            System.out.println("Database tables initialized successfully.");

        } catch (java.sql.SQLException e) {
            System.out.println("Error initializing DB: " + e.getMessage());
        }
    }
    // --- USER OPERATIONS ---

    public static boolean addUser(User user) {
        // ERROR WAS HERE: You likely had "fingerprint_blob" inside this string
        // FIX: Change it to just "fingerprint" to match the table we created
        String sql = "INSERT INTO users(name, matric_no, fingerprint) VALUES(?, ?, ?)";

        try (java.sql.Connection conn = connect();
             java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, user.name());
            pstmt.setString(2, user.matricNo());
            pstmt.setBytes(3, user.fingerprintTemplate());

            pstmt.executeUpdate();
            return true;
        } catch (java.sql.SQLException e) {
            System.out.println("Insert User Error: " + e.getMessage());
            return false;
        }
    }
    // --- ATTENDANCE LOGIC ---

   public static boolean hasSignedToday(String matricNo, String courseCode) {
        // Check if there is a 'PRESENT' or 'LATE' record for this student, this course, today.
        String sql = "SELECT COUNT(*) FROM attendance_logs " +
                     "WHERE matric_no = ? " +
                     "AND course_code = ? " +
                     "AND (status = 'PRESENT' OR status = 'LATE') " +
                     "AND date(timestamp) = date('now', 'localtime')";

        try (java.sql.Connection conn = connect();
             java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, matricNo);
            pstmt.setString(2, courseCode);
            
            java.sql.ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0; // Returns true if count > 0
            }
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // 2. UPDATED LOG METHOD (Now returns a String status)
    public static String logAttendance(String matricNo, String mode) {
        String course = getCourseCode();
        
        // --- LOGIC: PREVENT DUPLICATES ---
        // If we are trying to Check-In (Present/Late), but they are already here...
        if (!mode.equals("CHECK-OUT")) {
            if (hasSignedToday(matricNo, course)) {
                System.out.println("Duplicate scan blocked for: " + matricNo);
                return "DUPLICATE"; // <--- STOP HERE
            }
        }
        // ----------------------------------

        String finalStatus = mode;

        // Check Lateness
        if (mode.equals("CHECK-IN")) {
            java.time.LocalTime now = java.time.LocalTime.now();
            if (now.isAfter(lateThreshold)) {
                finalStatus = "LATE";
            } else {
                finalStatus = "PRESENT";
            }
        }

        // Insert into DB
        String sql = "INSERT INTO attendance_logs(matric_no, status, course_code) VALUES(?, ?, ?)";

        try (java.sql.Connection conn = connect();
             java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, matricNo);
            pstmt.setString(2, finalStatus);
            pstmt.setString(3, course);
            
            pstmt.executeUpdate();
            return finalStatus; // Return "PRESENT", "LATE", or "CHECK-OUT"
            
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
            return "ERROR";
        }
    }
  

    public static boolean isCheckedIn(String matricNo) {
        String sql = "SELECT status FROM attendance_logs WHERE matric_no = ? ORDER BY id DESC LIMIT 1";
        
        try (Connection conn = connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
             
            pstmt.setString(1, matricNo);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                String lastStatus = rs.getString("status");
                return lastStatus.equals("PRESENT") || lastStatus.equals("LATE");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false; 
    }

    // --- ANALYTICS ---
    /**
     * Counts how many students are Present, Late, or Checked Out TODAY.
     */
    public static java.util.Map<String, Integer> getAttendanceStats() {
        java.util.Map<String, Integer> stats = new java.util.HashMap<>();
        
        // Initialize with 0 to prevent errors
        stats.put("PRESENT", 0);
        stats.put("LATE", 0);
        stats.put("CHECK-OUT", 0);

        // SQL: Group by status for TODAY only
        String sql = "SELECT status, COUNT(*) as total FROM attendance_logs " +
                     "WHERE date(timestamp) = date('now', 'localtime') " +
                     "GROUP BY status";

        try (java.sql.Connection conn = connect();
             java.sql.Statement stmt = conn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                String status = rs.getString("status");
                int count = rs.getInt("total");
                
                // Store in map (handle case sensitivity if needed)
                stats.put(status.toUpperCase(), count);
            }
            
            // Debug: Print what the dashboard sees
            System.out.println("Dashboard Stats Fetch: " + stats);

        } catch (java.sql.SQLException e) {
            e.printStackTrace();
        }
        
        return stats;
    }

  // 1. UPDATE THIS METHOD (Select 'a.id' and pass it to constructor)
    public static javafx.collections.ObservableList<com.attendance.model.AttendanceRow> getDailyReport() {
        javafx.collections.ObservableList<com.attendance.model.AttendanceRow> list = javafx.collections.FXCollections.observableArrayList();

        // Added 'a.id' to the SELECT statement
        String sql = "SELECT a.id, u.name, u.matric_no, a.timestamp, a.status, a.course_code " + 
                     "FROM attendance_logs a " +
                     "JOIN users u ON a.matric_no = u.matric_no " +
                     "WHERE date(a.timestamp) = date('now', 'localtime') " +
                     "ORDER BY a.timestamp DESC";

        try (java.sql.Connection conn = connect();
             java.sql.Statement stmt = conn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                int id = rs.getInt("id"); // Capture ID
                String name = rs.getString("name");
                String matric = rs.getString("matric_no");
                String fullTime = rs.getString("timestamp");
                String status = rs.getString("status");
                String course = rs.getString("course_code");

                String timeOnly = fullTime.length() > 11 ? fullTime.substring(11) : fullTime;
                String timeIn = timeOnly;
                String timeOut = "-";

                if ("CHECK-OUT".equals(status)) {
                    timeIn = "-"; 
                    timeOut = timeOnly;
                }

                // Pass 'id' to the new constructor
                list.add(new com.attendance.model.AttendanceRow(id, name, matric, timeIn, timeOut, status, course));
            }

        } catch (java.sql.SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // 2. ADD THIS NEW METHOD (The Delete Logic)
    public static void deleteRecord(int id) {
        String sql = "DELETE FROM attendance_logs WHERE id = ?";
        
        try (java.sql.Connection conn = connect();
             java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            int rowsAffected = pstmt.executeUpdate();
            
            if (rowsAffected > 0) {
                System.out.println("✅ Record ID " + id + " deleted successfully.");
            } else {
                System.out.println("⚠️ Record ID " + id + " not found.");
            }
            
        } catch (java.sql.SQLException e) {
            System.out.println("❌ Error deleting record: " + e.getMessage());
            e.printStackTrace();
        }
    }

public static com.attendance.model.User getUserByMatric(String matricNo) {
        // 1. Fetch 'id' alongside the other data
        String sql = "SELECT id, name, matric_no, fingerprint FROM users WHERE matric_no = ?";

        try (java.sql.Connection conn = connect();
             java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, matricNo);
            java.sql.ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                int id = rs.getInt("id"); 
                String name = rs.getString("name");
                String matric = rs.getString("matric_no");
                byte[] template = rs.getBytes("fingerprint"); 

                // 2. Pass 'id' to the constructor (First argument)
                return new com.attendance.model.User(id, name, matric, template);
            }
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Fetches all registered students from the users table.
     */
    public static List<String> getAllRegisteredUsers() {
        List<String> userList = new ArrayList<>();
        String sql = "SELECT matric_no, name FROM users ORDER BY name ASC";

        try (Connection conn = connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                userList.add(rs.getString("name") + " (" + rs.getString("matric_no") + ")");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return userList;
    }

    /**
     * Fetches all registered students as an ObservableList of User objects for TableView.
     */
    public static ObservableList<User> getRegisteredUsersList() {
        ObservableList<User> list = FXCollections.observableArrayList();
        String sql = "SELECT matric_no, name FROM users ORDER BY name ASC";

        try (Connection conn = connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                // Pass 0 for id and null for fingerprint as they aren't needed for the table display
                list.add(new User(0, rs.getString("name"), rs.getString("matric_no"), null));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public static java.util.List<String> getAllMatricNumbers() {
        java.util.List<String> list = new java.util.ArrayList<>();
        String sql = "SELECT matric_no FROM users";
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) { list.add(rs.getString("matric_no")); }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }
    // --- BULK OPERATIONS ---

    /**
     * Calculates attendance history for a specific student.
     * Returns a string like "Present: 4 / 5 (80%)"
     */

    public static String getHistoricalStats(String matric, String targetCourse) {
        int totalClasses = 0;
        int studentAttendance = 0;

        // 1. Total Classes: Count unique dates WHERE course_code matches
        String sqlTotal = "SELECT COUNT(DISTINCT date(timestamp)) as total FROM attendance_logs WHERE course_code = ?";
        
        // 2. Student Attendance: Count rows WHERE matric match AND course match
        String sqlStudent = "SELECT COUNT(*) AS count FROM attendance_logs WHERE matric_no = ? AND course_code = ? AND status != 'CHECK-OUT'";

        try (java.sql.Connection conn = connect();
             java.sql.PreparedStatement pstmtTotal = conn.prepareStatement(sqlTotal);
             java.sql.PreparedStatement pstmtStudent = conn.prepareStatement(sqlStudent)) {

            // Get Total for THIS Course
            pstmtTotal.setString(1, targetCourse);
            java.sql.ResultSet rsTotal = pstmtTotal.executeQuery();
            if (rsTotal.next()) totalClasses = rsTotal.getInt("total");

            // Get Student Count for THIS Course
            pstmtStudent.setString(1, matric);
            pstmtStudent.setString(2, targetCourse);
            java.sql.ResultSet rsStudent = pstmtStudent.executeQuery();
            if (rsStudent.next()) studentAttendance = rsStudent.getInt("count");

        } catch (java.sql.SQLException e) {
            e.printStackTrace();
            return "Error";
        }

        if (totalClasses == 0) return "No classes for " + targetCourse;
        
        double percentage = ((double) studentAttendance / totalClasses) * 100;
        return String.format("[%s] %d / %d (%.1f%%)", targetCourse, studentAttendance, totalClasses, percentage);
    }
    
    /**
     * Automatically signs out everyone who is currently checked in.
     * Returns the number of students affected.
     */
    public static int performBulkCheckOut() {
        int count = 0;
        String sqlSelect = "SELECT DISTINCT matric_no FROM attendance_logs " +
                           "WHERE (status = 'PRESENT' OR status = 'LATE') " +
                           "AND date(timestamp) = date('now')"; // SQLite specific: only today

        // We need a list first because we can't read and write to the table simultaneously easily
        java.util.List<String> activeStudents = new java.util.ArrayList<>();

        try (Connection conn = connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sqlSelect)) {

            while (rs.next()) {
                String matric = rs.getString("matric_no");
                // Check if they already checked out
                if (isCheckedIn(matric)) {
                   activeStudents.add(matric);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Now Check Them Out
        String insertSql = "INSERT INTO attendance_logs(matric_no, status, timestamp) " +
                   "VALUES(?, 'CHECK-OUT', datetime('now', 'localtime'))";
        
        try (Connection conn = connect();
             PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
            
            conn.setAutoCommit(false); // Speed up the loop (Transaction)
            
            for (String matric : activeStudents) {
                pstmt.setString(1, matric);
                pstmt.addBatch();
                count++;
            }
            
            pstmt.executeBatch();
            conn.commit(); // Save all at once
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return count;
    }

    // --- RESET FOR NEXT CLASS ---

    public static void clearAttendanceLogs() {
        String sql = "DELETE FROM attendance_logs";

        try (Connection conn = connect();
             Statement stmt = conn.createStatement()) {
            
            stmt.executeUpdate(sql);
            System.out.println("Success: All records cleared from attendance_logs.");
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}