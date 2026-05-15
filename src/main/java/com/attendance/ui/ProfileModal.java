package com.attendance.ui;

import com.attendance.DatabaseHandler; // Import Handler
import com.attendance.model.AttendanceRow;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class ProfileModal {

    public static void show(AttendanceRow student) {
        Stage window = new Stage();
        window.initModality(Modality.APPLICATION_MODAL);
        window.setTitle("Student Profile");

        // 1. Header Info
        Label lblName = new Label(student.getName());
        lblName.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Label lblMatric = new Label(student.getMatricNo());
        lblMatric.setStyle("-fx-font-size: 14px; -fx-text-fill: #7f8c8d;");

        Separator sep1 = new Separator();

        // 2. Today's Status
        Label lblStatusHeader = new Label("Today's Activity");
        lblStatusHeader.setStyle("-fx-font-weight: bold;");
        
        Label lblStatus = new Label(student.getStatus());
        String statusColor = "#2c3e50"; 
        if (student.getStatus().contains("PRESENT")) statusColor = "#27ae60"; // Green
        if (student.getStatus().contains("LATE")) statusColor = "#e74c3c";    // Red
        if (student.getStatus().contains("CHECK-OUT")) statusColor = "#f39c12"; // Orange
        lblStatus.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + statusColor + ";");

        Label lblTime = new Label("In: " + student.getTimeIn() + "  |  Out: " + student.getTimeOut());
        lblTime.setStyle("-fx-font-size: 13px; -fx-text-fill: #555;");

        Separator sep2 = new Separator();

        // 3. Historical Stats (NEW FEATURE)
        Label lblHistoryHeader = new Label("Attendance Record: " + student.getCourseCode());
        lblHistoryHeader.setStyle("-fx-font-weight: bold; -fx-text-fill: #34495e;");

        // Fetch the stats string from DB
        String statsText = DatabaseHandler.getHistoricalStats(student.getMatricNo(), student.getCourseCode());

        
        
        
        Label lblStats = new Label(statsText);
        lblStats.setStyle("-fx-font-size: 15px; -fx-text-fill: #2980b9; -fx-font-weight: bold;");


        // --- NEW: ELIGIBILITY CHECK ---
        Label lblEligible = new Label();
        double percentage = 0.0;
        
        // Extract number from string "4 / 5 (80.0%)"
        if (statsText.contains("%")) {
            try {
                String pct = statsText.substring(statsText.indexOf("(") + 1, statsText.indexOf("%"));
                percentage = Double.parseDouble(pct);
            } catch (Exception e) {}
        }

        if (percentage >= 70.0) {
            lblEligible.setText("✅ ELIGIBLE FOR EXAM");
            lblEligible.setStyle("-fx-text-fill: white; -fx-background-color: #2ecc71; -fx-padding: 5; -fx-font-weight: bold; -fx-background-radius: 5;");
        } else {
            lblEligible.setText("⚠️ NOT ELIGIBLE (<70%)");
            lblEligible.setStyle("-fx-text-fill: white; -fx-background-color: #e74c3c; -fx-padding: 5; -fx-font-weight: bold; -fx-background-radius: 5;");
        }
        // ------------------------------

        // Optional: Progress Bar for Visual Flair
        ProgressBar pb = new ProgressBar();
        pb.setPrefWidth(200);
        // Parse the percentage for the bar (simple extraction)
        double progress = 0;
        if (statsText.contains("%")) {
            try {
                String pct = statsText.substring(statsText.indexOf("(") + 1, statsText.indexOf("%"));
                progress = Double.parseDouble(pct) / 100.0;
            } catch (Exception e) {}
        }
        pb.setProgress(progress);
        pb.setStyle("-fx-accent: #2ecc71;"); // Green bar

        Button closeBtn = new Button("Close Profile");
        closeBtn.getStyleClass().add("btn-neutral");
        closeBtn.setOnAction(e -> window.close());

        VBox layout = new VBox(12, lblName, lblMatric, sep1, 
                               lblStatusHeader, lblStatus, lblTime, sep2, 
                               lblHistoryHeader, lblStats, pb, closeBtn);
        layout.setAlignment(Pos.CENTER);
        layout.setStyle("-fx-padding: 25; -fx-background-color: white; -fx-border-color: #bdc3c7; -fx-border-width: 1;");

        Scene scene = new Scene(layout, 350, 420);
        scene.getStylesheets().add(ProfileModal.class.getResource("/styles.css").toExternalForm());

        window.setScene(scene);
        window.showAndWait();
    }
}