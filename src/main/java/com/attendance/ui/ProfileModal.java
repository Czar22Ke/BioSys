package com.attendance.ui;

import com.attendance.DatabaseHandler;
import com.attendance.model.AttendanceRow;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class ProfileModal {

    public static void show(AttendanceRow student) {
        Stage window = new Stage();
        window.initModality(Modality.APPLICATION_MODAL);
        window.setTitle("Student Profile");

        // --- NEW: AVATAR IMAGE LOGIC ---
        // 1. Fetch gender from the database using the Matric Number
        String gender = DatabaseHandler.getStudentGender(student.getMatricNo());
        
        // 2. Select the correct image path
        String imagePath = gender.equalsIgnoreCase("Female") ? "/images/female_avatar.png" : "/images/male_avatar.png";
        
        // 3. Build the ImageView
        ImageView avatarView = new ImageView();
        try {
            Image avatarImg = new Image(ProfileModal.class.getResourceAsStream(imagePath));
            avatarView.setImage(avatarImg);
            avatarView.setFitWidth(100);
            avatarView.setFitHeight(100);
            avatarView.setPreserveRatio(true);
            
            // Optional UI Polish: Make the image perfectly circular
            Circle clip = new Circle(50, 50, 50);
            avatarView.setClip(clip);
        } catch (Exception e) {
            System.out.println("⚠️ Could not load avatar image: " + imagePath);
        }
        // -------------------------------

        // Header Info
        Label lblName = new Label(student.getName());
        lblName.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Label lblMatric = new Label(student.getMatricNo());
        lblMatric.setStyle("-fx-font-size: 14px; -fx-text-fill: #7f8c8d;");

        Separator sep1 = new Separator();

        // Today's Status
        Label lblStatusHeader = new Label("Today's Activity");
        lblStatusHeader.setStyle("-fx-font-weight: bold;");
        
        Label lblStatus = new Label(student.getStatus());
        String statusColor = "#2c3e50"; 
        if (student.getStatus().contains("PRESENT")) statusColor = "#27ae60"; // Green
        if (student.getStatus().contains("LATE")) statusColor = "#e74c3c";    // Red
        if (student.getStatus().contains("CHECK-OUT")) statusColor = "#f39c12"; // Orange
        lblStatus.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + statusColor + ";");

        Label lblTime = new Label("In: " + student.getTimeIn());
        lblTime.setStyle("-fx-font-size: 13px; -fx-text-fill: #555;");

        Separator sep2 = new Separator();

        // Historical Stats
        Label lblHistoryHeader = new Label("Attendance Record: " + student.getCourseCode());
        lblHistoryHeader.setStyle("-fx-font-weight: bold; -fx-text-fill: #34495e;");

        String statsText = DatabaseHandler.getHistoricalStats(student.getMatricNo(), student.getCourseCode());
        
        Label lblStats = new Label(statsText);
        lblStats.setStyle("-fx-font-size: 15px; -fx-text-fill: #2980b9; -fx-font-weight: bold;");

        // ELIGIBILITY CHECK
        Label lblEligible = new Label();
        double percentage = 0.0;
        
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

        // Progress Bar
        ProgressBar pb = new ProgressBar();
        pb.setPrefWidth(200);
        double progress = 0;
        if (statsText.contains("%")) {
            try {
                String pct = statsText.substring(statsText.indexOf("(") + 1, statsText.indexOf("%"));
                progress = Double.parseDouble(pct) / 100.0;
            } catch (Exception e) {}
        }
        pb.setProgress(progress);
        pb.setStyle("-fx-accent: #2ecc71;");

        Button closeBtn = new Button("Close Profile");
        closeBtn.getStyleClass().add("btn-neutral");
        closeBtn.setOnAction(e -> window.close());

        // --- NEW: Added avatarView to the top of the VBox ---
        VBox layout = new VBox(12, avatarView, lblName, lblMatric, sep1, 
                               lblStatusHeader, lblStatus, lblTime, sep2, 
                               lblHistoryHeader, lblStats, lblEligible, pb, closeBtn);
        layout.setAlignment(Pos.CENTER);
        layout.setStyle("-fx-padding: 25; -fx-background-color: white; -fx-border-color: #bdc3c7; -fx-border-width: 1;");

        // Adjusted height to fit the new avatar image
        Scene scene = new Scene(layout, 350, 550);
        scene.getStylesheets().add(ProfileModal.class.getResource("/styles.css").toExternalForm());

        window.setScene(scene);
        window.showAndWait();
    }
}