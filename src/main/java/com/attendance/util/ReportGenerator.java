package com.attendance.util;

import com.attendance.DatabaseHandler;
import com.attendance.model.AttendanceRow;
import javafx.collections.ObservableList;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ReportGenerator {

    public static boolean exportToExcel() {
        // 1. Create the "reports" directory if it doesn't exist
        File directory = new File("reports");
        if (!directory.exists()) {
            directory.mkdir();
        }

        // 2. Generate Filename
        String course = DatabaseHandler.getCourseCode(); // Get the code
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm"));
        String filename = course + "_Report_" + timestamp + ".csv";
        
        File file = new File(directory, filename);

        try (FileWriter writer = new FileWriter(file)) {
            // ... (The rest of the writing logic remains exactly the same) ...
            
            // Header
            writer.append("Name,Matric Number,Time In,Time Out,Status\n");

            // Data
            ObservableList<AttendanceRow> data = DatabaseHandler.getDailyReport();
            for (AttendanceRow row : data) {
                writer.append(escape(row.getName())).append(",");
                writer.append(escape(row.getMatricNo())).append(",");
                writer.append(escape(row.getTimeIn())).append(",");
                writer.append(escape(row.getTimeOut())).append(",");
                writer.append(escape(row.getStatus())).append("\n");
            }

            System.out.println("Report archived at: " + file.getAbsolutePath());
            return true;

        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Helper to handle commas inside names (e.g. "Doe, John")
    private static String escape(String data) {
        if (data == null) return "";
        String escapedData = data.replaceAll("\"", "\"\"");
        if (data.contains(",") || data.contains("\n")) {
            data = "\"" + data + "\"";
        }
        return data;
    }
}