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
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import com.digitalpersona.uareu.Fid;

public class DatabaseHandler {
 
// --- ONLY ONE DEFINITION ALLOWED ---
    // System.getProperty("user.dir") grabs the absolute path to your main project folder
private static final String DB_URL = "jdbc:sqlite:" + System.getProperty("user.dir") + "/attendance_system.db";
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
    // 1. Setup the Local File System Directory
    String basePath = System.getProperty("user.dir");
    java.io.File datasetDir = new java.io.File(basePath + "/fingerprint_images");
    if (!datasetDir.exists()) {
        datasetDir.mkdirs(); 
        System.out.println("Created ML dataset directory: /fingerprint_images");
    }

    // 2. Safe Logs Table (Do not drop this, so you don't lose past attendance)
    String sqlLogs = "CREATE TABLE IF NOT EXISTS attendance_logs (" +
                     "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                     "matric_no TEXT," +
                     "timestamp DATETIME DEFAULT CURRENT_TIMESTAMP," +
                     "status TEXT," +
                     "course_code TEXT" + 
                     ")";

    // 3. Drop and Recreate the Users Table (The Dual-Storage Schema)
    String sqlUsers = "CREATE TABLE IF NOT EXISTS users (" +
                  "matric_no TEXT PRIMARY KEY," + // B-Tree Indexed
                  "name TEXT," +
                  "gender TEXT," +
                  "fingerprint_hash BLOB," +      // 1:N Linear Search Payload
                  "image_path TEXT" +             // File System Pointer
                  ")";

    try (java.sql.Connection conn = connect();
         java.sql.Statement stmt = conn.createStatement()) {

        stmt.execute(sqlLogs); // Wipe the slate clean
        stmt.execute(sqlUsers);  // Build the new schema
        
        System.out.println("Database initialized: Dual-Storage Schema ready.");

    } catch (java.sql.SQLException e) {
        System.out.println("Error initializing DB: " + e.getMessage());
    }
}
// --- USER OPERATIONS ---
public static String enrollStudent(String matricNo, String name, String gender, byte[] fingerprintHash, com.digitalpersona.uareu.Fid rawFid) {

    if (getUserByMatric(matricNo) != null) {
        return "DUPLICATE_MATRIC"; // Prevent duplicates
    }

    // Check 2: Is the physical Fingerprint already in use?
    if (isFingerprintDuplicate(fingerprintHash)) {
        return "DUPLICATE_FINGER";
    }

    String savedImagePath = "";

    try {
        // 1. Ensure your specific FImages folder exists dynamically
        String basePath = System.getProperty("user.dir");
        java.io.File datasetDir = new java.io.File(basePath + "/src/main/resources/FImages");
        if (!datasetDir.exists()) {
            datasetDir.mkdirs(); 
        }

        // 2. Extract Fid to BufferedImage
        com.digitalpersona.uareu.Fid.Fiv view = rawFid.getViews()[0];
        int width = view.getWidth();
        int height = view.getHeight();
        byte[] imageData = view.getImageData();

        java.awt.image.BufferedImage bufferedImage = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_BYTE_GRAY);
        bufferedImage.getRaster().setDataElements(0, 0, width, height, imageData);

        // 3. Save as .bmp in your specified folder
        java.io.File outputFile = new java.io.File(datasetDir, matricNo + ".bmp");
        javax.imageio.ImageIO.write(bufferedImage, "bmp", outputFile);
        
        // 4. Store the absolute path for the database
        savedImagePath = outputFile.getAbsolutePath();

        
        
    } catch (Exception e) {
        System.out.println("❌ Failed to write image to disk: " + e.getMessage());
        return "ERROR"; 
    }

    // 5. Insert into SQLite
    String sql = "INSERT INTO users(matric_no, name, gender, fingerprint_hash, image_path) VALUES(?,?,?,?,?)";
    try (java.sql.Connection conn = connect();
         java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {
        
        pstmt.setString(1, matricNo);
        pstmt.setString(2, name);
        pstmt.setString(3, gender);
        pstmt.setBytes(4, fingerprintHash); 
        pstmt.setString(5, savedImagePath); 
        
        pstmt.executeUpdate();
        return "SUCCESS"; // <--- Update the final return
        
    } catch (java.sql.SQLException e) {
        System.out.println("❌ Error saving user to database: " + e.getMessage());
        return "ERROR"; // <--- Update the catch return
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
        // We added "timestamp" to the columns, and "datetime('now', 'localtime')" to the values
String sql = "INSERT INTO attendance_logs(matric_no, status, course_code, timestamp) VALUES(?, ?, ?, datetime('now', 'localtime'))";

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
        // Change the SQL string to this:
String sql = "SELECT matric_no, name, gender, fingerprint_template FROM users";
        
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
    // 1. Notice the return type is now javafx.collections.ObservableList
public static javafx.collections.ObservableList<com.attendance.model.AttendanceRow> getDailyReport() {
    javafx.collections.ObservableList<com.attendance.model.AttendanceRow> logs = javafx.collections.FXCollections.observableArrayList();

    // THE MAGIC: We use MIN and MAX to filter the timestamps based on the scan status, 
    // and GROUP BY to merge it all into one row per student!
    String sql = "SELECT a.matric_no, u.name, a.course_code, " +
                 "MIN(CASE WHEN a.status != 'CHECK-OUT' THEN time(a.timestamp) END) as time_in, " +
                 "MAX(CASE WHEN a.status = 'CHECK-OUT' THEN time(a.timestamp) END) as time_out, " +
                 "MIN(CASE WHEN a.status != 'CHECK-OUT' THEN a.status END) as day_status " +
                 "FROM attendance_logs a " +
                 "JOIN users u ON a.matric_no = u.matric_no " +
                 "WHERE date(a.timestamp) = date('now', 'localtime') " +
                 "GROUP BY a.matric_no, u.name, a.course_code " +
                 "ORDER BY time_in DESC";

    try (java.sql.Connection conn = connect();
         java.sql.Statement stmt = conn.createStatement();
         java.sql.ResultSet rs = stmt.executeQuery(sql)) {

        while (rs.next()) {
            // We use the new 6-parameter constructor we just built!
            logs.add(new com.attendance.model.AttendanceRow(
                rs.getString("matric_no"), 
                rs.getString("name"), 
                rs.getString("course_code"),
                rs.getString("time_in"),
                rs.getString("time_out"),
                rs.getString("day_status")
            ));
        }
    } catch (java.sql.SQLException e) {
        System.out.println("❌ Error fetching merged daily report: " + e.getMessage());
    }
    
    return logs;
}   


// 2. ADD THIS NEW METHOD (The Delete Logic)
// We replaced the old 'int id' with 'String matricNo'
public static void undoLastScan(String matricNo) {
    // Safely targets ONLY the most recent scan for this specific student today
    String sql = "DELETE FROM attendance_logs WHERE rowid = (" +
                 "SELECT rowid FROM attendance_logs " +
                 "WHERE matric_no = ? AND date(timestamp) = date('now', 'localtime') " +
                 "ORDER BY timestamp DESC LIMIT 1)";

    try (java.sql.Connection conn = connect();
         java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {
        
        pstmt.setString(1, matricNo);
        int rows = pstmt.executeUpdate();
        
        if (rows > 0) {
            System.out.println("✅ Undid the last scan for: " + matricNo);
        }
        
    } catch (java.sql.SQLException e) {
        System.out.println("❌ Error undoing scan: " + e.getMessage());
    }
}



public static com.attendance.model.User getUserByMatric(String matricNo) {
    String sql = "SELECT matric_no, name, gender, fingerprint_hash FROM users WHERE matric_no = ?";

    try (java.sql.Connection conn = connect();
         java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {

        pstmt.setString(1, matricNo);
        java.sql.ResultSet rs = pstmt.executeQuery();

        if (rs.next()) {
            String matric = rs.getString("matric_no");
            String name = rs.getString("name");
            String gender = rs.getString("gender");
            byte[] template = rs.getBytes("fingerprint_hash"); 


            // Matches our new record perfectly
            return new com.attendance.model.User(matric, name, gender, template,"");
        }
    } catch (java.sql.SQLException e) {
        e.printStackTrace();
    }
    return null;
} 

    /**
     * Deletes a student record from the 'users' table based on their matriculation number.
     * @param matricNumber The matriculation number of the student to delete.
     * @return true if the student was successfully deleted, false otherwise.
     */
    
    public static boolean deleteStudent(String matricNumber) {
        String sql = "DELETE FROM users WHERE matric_no = ?";

        try (java.sql.Connection conn = connect();
             java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, matricNumber);
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0; // Returns true if one or more rows were deleted

        } catch (java.sql.SQLException e) {
            System.out.println("Error deleting student: " + e.getMessage());
            return false;
        }
    }

    

    /**
     * Fetches all registered students as an ObservableList of User objects for TableView.
     */
    public static javafx.collections.ObservableList<com.attendance.model.User> getRegisteredUsersList() {
    javafx.collections.ObservableList<com.attendance.model.User> list = javafx.collections.FXCollections.observableArrayList();
    
    // We only need these three columns for the table UI
    String sql = "SELECT matric_no, name, gender FROM users";

    try (java.sql.Connection conn = connect();
         java.sql.Statement stmt = conn.createStatement();
         java.sql.ResultSet rs = stmt.executeQuery(sql)) {

        while (rs.next()) {
            // Match our new User record constructor: matric, name, gender, fingerprint(null)
            list.add(new com.attendance.model.User(
                rs.getString("matric_no"),
                rs.getString("name"),
                rs.getString("gender"),
                null, "" 
            ));
        }
        
        // THE ULTIMATE SANITY CHECK: Prints exactly how many students it found
        System.out.println("🔍 Database fetched " + list.size() + " students!");
        
    } catch (Exception e) {
        System.out.println("⚠️ Error fetching students: " + e.getMessage());
    }
    
    return list;
}

    public static java.util.List<com.attendance.model.User> getAllFingerprints() {
    java.util.List<com.attendance.model.User> list = new java.util.ArrayList<>();
    String sql = "SELECT matric_no, name, gender, fingerprint_hash, image_path FROM users";

    try (java.sql.Connection conn = connect();
         java.sql.Statement stmt = conn.createStatement();
         java.sql.ResultSet rs = stmt.executeQuery(sql)) {

        while (rs.next()) {
            list.add(new com.attendance.model.User(
                rs.getString("matric_no"),
                rs.getString("name"),
                rs.getString("gender"),
                rs.getBytes("fingerprint_hash"),
                rs.getString("image_path")
            ));
        }
    } catch (Exception ex) {
        System.out.println("❌ Error loading templates to RAM: " + ex.getMessage());
    }
    return list;
}

public static com.attendance.model.User identifyFingerprint(byte[] scannedTemplateHash) {
    java.util.List<com.attendance.model.User> allStudents = getAllFingerprints();

    for (com.attendance.model.User student : allStudents) {
        byte[] dbTemplate = student.fingerprintTemplate(); 
        if (dbTemplate == null) continue;

        if (java.util.Arrays.equals(scannedTemplateHash, dbTemplate)) {
            return student; 
        }
    }
    return null; 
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

    public static String getStudentGender(String matricNo) {
    String sql = "SELECT gender FROM users WHERE matric_no = ?";
    
    // Note: Change 'connect()' to whatever method you use to get your database connection!
    // (It might be getConnection() or something similar in your file)
    try (java.sql.Connection conn = connect(); java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {
         
        pstmt.setString(1, matricNo);
        java.sql.ResultSet rs = pstmt.executeQuery();
        
        if (rs.next()) {
            String gender = rs.getString("gender");
            return (gender != null && !gender.isEmpty()) ? gender : "Male"; 
        }
    } catch (Exception e) {
        System.out.println("⚠️ Error fetching gender: " + e.getMessage());
    }
    return "Male"; // Safe default fallback if anything goes wrong
}

public static boolean isFingerprintDuplicate(byte[] newTemplateHash) {
    try {
        com.digitalpersona.uareu.Engine engine = com.digitalpersona.uareu.UareUGlobal.GetEngine();
        
        // 1. Convert the incoming byte array back into an SDK Fmd object
        com.digitalpersona.uareu.Fmd newFmd = com.digitalpersona.uareu.UareUGlobal.GetImporter().ImportFmd(
            newTemplateHash, 
            com.digitalpersona.uareu.Fmd.Format.ANSI_378_2004, 
            com.digitalpersona.uareu.Fmd.Format.ANSI_378_2004
        );

        // 2. Fetch all registered users
        java.util.List<com.attendance.model.User> allStudents = getAllFingerprints();

        // 3. Define the strictness of the match (False Accept Rate of 0.001%)
        int target_false_accept_rate = com.digitalpersona.uareu.Engine.PROBABILITY_ONE / 100000;

        // 4. Loop through the database and compare
        for (com.attendance.model.User student : allStudents) {
            byte[] dbTemplate = student.fingerprintTemplate();
            if (dbTemplate == null || dbTemplate.length == 0) continue;

            // Convert database byte array back into an Fmd object
            com.digitalpersona.uareu.Fmd dbFmd = com.digitalpersona.uareu.UareUGlobal.GetImporter().ImportFmd(
                dbTemplate, 
                com.digitalpersona.uareu.Fmd.Format.ANSI_378_2004, 
                com.digitalpersona.uareu.Fmd.Format.ANSI_378_2004
            );

            // Compare the two fingerprints. A lower score means a better match.
            int score = engine.Compare(newFmd, 0, dbFmd, 0);

            if (score < target_false_accept_rate) {
                return true; // 🚨 MATCH FOUND! This finger is already in the database.
            }
        }
    } catch (Exception e) {
        System.out.println("❌ Error checking for duplicate fingerprint: " + e.getMessage());
    }
    
    return false; // Unique finger!
}

public static void exportAttendanceReport(String courseCode) {
    // 1. The SQL JOIN: Grabs the name from 'users' and the logs from 'attendance_logs'
    String query = "SELECT u.name, a.matric_no, a.timestamp, a.status " +
                   "FROM attendance_logs a " +
                   "JOIN users u ON a.matric_no = u.matric_no " +
                   "WHERE a.course_code = ? " +
                   "ORDER BY a.timestamp ASC";

    // 2. NEW: Ensure the "reports" directory exists to match your Archive Screen
    String basePath = System.getProperty("user.dir");
    java.io.File reportDir = new java.io.File(basePath + "/reports");
    if (!reportDir.exists()) {
        reportDir.mkdir(); // Creates the folder automatically!
    }

    // 3. Generate the filename inside the reports folder
    // Added hours/minutes to the filename so you can save multiple reports in one day without overwriting
    String timeStr = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH-mm"));
    String dateStr = java.time.LocalDate.now().toString();
    String fileName = reportDir.getAbsolutePath() + "/" + courseCode + "_Report_" + dateStr + "_" + timeStr + ".csv";

    try (java.sql.Connection conn = connect();
         java.sql.PreparedStatement pstmt = conn.prepareStatement(query);
         java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.FileWriter(fileName))) {

        pstmt.setString(1, courseCode);
        java.sql.ResultSet rs = pstmt.executeQuery();

        // 4. Write the exact CSV Header
        writer.println("Name,Matric Number,Time In,Time Out,Status");

        int count = 0;
        while (rs.next()) {
            String name = rs.getString("name");
            String matric = rs.getString("matric_no");
            String rawTimestamp = rs.getString("timestamp"); 
            String status = rs.getString("status");

            // Extract just the time (HH:MM:SS)
            String timeOnly = rawTimestamp;
            if (rawTimestamp != null && rawTimestamp.contains(" ")) {
                timeOnly = rawTimestamp.split(" ")[1];
            }

            // Format Time In / Time Out
            String timeIn = status.equalsIgnoreCase("PRESENT") ? timeOnly : "-";
            String timeOut = status.equalsIgnoreCase("CHECK-OUT") ? timeOnly : "-";

            // Write the row
            writer.println(name + "," + matric + "," + timeIn + "," + timeOut + "," + status);
            count++;
        }

        System.out.println("✅ Report saved to Archive: " + fileName + " (" + count + " records)");

    } catch (Exception e) {
        System.out.println("❌ Error exporting report: " + e.getMessage());
    }
}


// 1. The in-memory cache list
private static java.util.List<com.attendance.model.User> verifiedCache = new java.util.ArrayList<>();

// 2. The method to load data into the cache
public static void loadVerificationCache() {
    try {
        verifiedCache = getAllFingerprints(); 
        System.out.println("⚡ Pipeline primed: Cached " + verifiedCache.size() + " student fingerprint templates.");
    } catch (Exception e) {
        System.out.println("❌ Failed to initialize verification cache: " + e.getMessage());
    }
}

// 3. The high-speed RAM matching method
public static com.attendance.model.User verifyLiveFingerprint(byte[] liveFmdData) {
    if (verifiedCache.isEmpty()) {
        loadVerificationCache();
    }

    try {
        com.digitalpersona.uareu.Engine engine = com.digitalpersona.uareu.UareUGlobal.GetEngine();
        com.digitalpersona.uareu.Importer importer = com.digitalpersona.uareu.UareUGlobal.GetImporter();
        
        com.digitalpersona.uareu.Fmd liveFmd = importer.ImportFmd(liveFmdData, com.digitalpersona.uareu.Fmd.Format.ANSI_378_2004, com.digitalpersona.uareu.Fmd.Format.ANSI_378_2004);
        int targetFalseAcceptRate = com.digitalpersona.uareu.Engine.PROBABILITY_ONE / 100000;

        for (com.attendance.model.User student : verifiedCache) {
            byte[] dbTemplate = student.fingerprintTemplate();
            if (dbTemplate == null || dbTemplate.length == 0) continue;

            com.digitalpersona.uareu.Fmd dbFmd = importer.ImportFmd(dbTemplate, com.digitalpersona.uareu.Fmd.Format.ANSI_378_2004, com.digitalpersona.uareu.Fmd.Format.ANSI_378_2004);
            int score = engine.Compare(liveFmd, 0, dbFmd, 0);

            if (score < targetFalseAcceptRate) {
                return student; // Target identified instantly!
            }
        }
    } catch (Exception e) {
        System.out.println("❌ Verification pipeline processing error: " + e.getMessage());
    }
    return null; // Unknown fingerprint
}

}   