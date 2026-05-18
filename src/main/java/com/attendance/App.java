package com.attendance;

// 1. IMPORT YOUR NEW VAULT!
import com.attendance.util.ScannerService; 

import com.attendance.ui.AdminLoginScreen;
import com.attendance.ui.AttendanceScreen;
import com.attendance.ui.ParticleView; 
import com.attendance.ui.UIHelper;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class App extends Application {

    // (The 'private BiometricScanner scanner;' variable is completely gone!)

    @Override
    public void start(Stage primaryStage) {
        
        Label titleLabel = new Label("Biometric Attendance System");
        titleLabel.getStyleClass().add("header-label");

        Label statusLabel = new Label("Initializing...");
        statusLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: gray;");

        // 2. WAKE UP THE VAULT AND INITIALIZE THE HARDWARE
        if (ScannerService.getInstance().initialize()) {
            statusLabel.setText("System Ready (Simulation Mode)");
            statusLabel.setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold;"); 
        } else {
            statusLabel.setText("Hardware Error");
            statusLabel.setStyle("-fx-text-fill: #e74c3c;"); 
        }

        DatabaseHandler.initializeDatabase();

        // --- KIOSK BUTTON ---
        Button btnAttendance = new Button("Start Attendance Kiosk");
        btnAttendance.getStyleClass().add("btn-primary");
        btnAttendance.setMinWidth(250);
        
        btnAttendance.setOnAction(e -> {
            String currentSession = DatabaseHandler.getCourseCode();
            
            if (currentSession == null || currentSession.equals("GENERAL")) {
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.WARNING);
                alert.setTitle("No Active Class");
                alert.setHeaderText("Session Not Started");
                alert.setContentText("The lecturer has not started a class session yet.\nPlease ask the Admin to log in and set the Course Code.");
                alert.show();
            } else {
                // 3. CLEAN CONSTRUCTOR (No scanner passed!)
                AttendanceScreen attendance = new AttendanceScreen(primaryStage, primaryStage.getScene(), true);
                UIHelper.changeScene(primaryStage, attendance.getView());
            }
        });

        // --- ADMIN BUTTON ---
        Button btnAdmin = new Button("Admin Panel");
        btnAdmin.getStyleClass().add("btn-neutral");
        btnAdmin.setMinWidth(250);
        btnAdmin.setOnAction(e -> {
            // 4. CLEAN CONSTRUCTOR (No scanner passed!)
            AdminLoginScreen login = new AdminLoginScreen(primaryStage, primaryStage.getScene());
            UIHelper.changeScene(primaryStage, login.getView());
        });

        // --- EXIT BUTTON ---
        Button btnExit = new Button("Exit System");
        btnExit.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold;");
        btnExit.setMinWidth(250);
        btnExit.setOnAction(e -> {
            com.attendance.util.ScannerService.getInstance().close();
            javafx.application.Platform.exit();
            System.exit(0);
        });


        VBox menuBox = new VBox(20, titleLabel, statusLabel, btnAttendance, btnAdmin, btnExit);
        menuBox.setAlignment(Pos.CENTER);
        menuBox.setStyle("-fx-background-color: transparent; -fx-padding: 30;");
        
        ParticleView background = new ParticleView(800, 600);
        StackPane root = new StackPane(background, menuBox);

        Scene scene = new Scene(root, 800, 600);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());

        primaryStage.setScene(scene);
        primaryStage.setTitle("Student Attendance System");
        primaryStage.show();
    }

    @Override
    public void stop() {
        // 5. SAFELY CLOSE THE HARDWARE VAULT ON EXIT
        ScannerService.getInstance().close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}