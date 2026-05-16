package com.attendance.ui;

import com.attendance.App;
import com.attendance.DatabaseHandler;
import com.attendance.util.ScannerService;
import com.attendance.model.User;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.geometry.Pos;
import javafx.scene.Parent; // Import Parent
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;


public class AttendanceScreen {

    private final Stage stage;
    // private final BiometricScanner scanner;
    private final Scene previousScene;
    private boolean isScanning = false;
    private final String ADMIN_PIN = "1234"; 
    private final boolean isKioskMode;

    public AttendanceScreen(Stage stage, Scene previousScene, boolean isKioskMode) {
        this.stage = stage;
        this.previousScene = previousScene;
        this.isKioskMode = isKioskMode;
    }

    // CHANGED: Return Parent, Name getView
    public Parent getView() {
        // 1. HEADER & LABELS
        Label header = new Label("Attendance Kiosk");
        header.getStyleClass().add("header-label");

        Label courseLabel = new Label("Session: " + DatabaseHandler.getCourseCode());
        courseLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #3498db;");

        Label statusLabel = new Label("Ready to Scan");
        statusLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #555;");

        Label nameDisplay = new Label("---");
        nameDisplay.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        // 2. INPUTS
        TextField matricInput = new TextField();
        matricInput.setPromptText("Enter Matric No (Simulates Finger)");
        matricInput.setMaxWidth(300);

        CheckBox checkOutMode = new CheckBox("Enable Check-Out Mode");
        checkOutMode.setStyle("-fx-font-size: 14px; -fx-text-fill: #555;");

        // 3. SCAN BUTTON
        Button bioScanBtn = new Button("🖐️ Touch Sensor (Simulate)");
        bioScanBtn.getStyleClass().add("btn-primary");
        bioScanBtn.setMinWidth(300);
        bioScanBtn.setDefaultButton(true);
        bioScanBtn.setOnAction(e -> {
            processAttendance(matricInput.getText().trim(), false, statusLabel, nameDisplay, checkOutMode.isSelected());
        });

        Separator sep = new Separator();
        sep.setMaxWidth(300);

        // 4. MANUAL OVERRIDE
        Label adminLabel = new Label("Manual Override (Admin Only)");
        adminLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #e74c3c;");

        PasswordField adminPinField = new PasswordField();
        adminPinField.setPromptText("Admin PIN");
        adminPinField.setMaxWidth(300);

        Button manualBtn = new Button("⚠️ Process Manual Entry");
        manualBtn.getStyleClass().add("btn-warning");
        manualBtn.setMinWidth(300);
        manualBtn.setOnAction(e -> {
            String pin = adminPinField.getText().trim();
            if (!pin.equals(ADMIN_PIN)) {
                statusLabel.setText("⛔ Invalid Admin PIN!");
                statusLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                return;
            }
            processAttendance(matricInput.getText().trim(), true, statusLabel, nameDisplay, checkOutMode.isSelected());
        });

       Button backBtn = new Button("Back to Menu");
        backBtn.getStyleClass().add("btn-neutral");

       backBtn.setOnAction(e -> {
    System.out.println("Navigating back to a fresh Admin Menu...");
    
    // 1. CRITICAL: Free up the USB port before you leave!
    com.attendance.util.ScannerService.getInstance().close(); 
    
    // 2. Get the active window (using the fully qualified Node path to be safe)
    Stage activeStage = (Stage) ((javafx.scene.Node) e.getSource()).getScene().getWindow();
    
    // 3. SECURE ROUTING LOGIC
    if (isKioskMode) {
        // Route A: Came from the public Home Screen -> Send them back to Home!
        App freshHome = new App();
        try {
            freshHome.start(activeStage); 
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    } else {
        // Route B: Came from the Admin Menu -> Safe to return to Admin Menu!
        AdminMenuScreen freshAdminMenu = new AdminMenuScreen(activeStage, previousScene); 
        UIHelper.changeScene(activeStage, freshAdminMenu.getView()); 
    } 
});


        // 5. LAYOUT CONTAINER (Foreground)
        VBox foregroundContent = new VBox(15, header, courseLabel, statusLabel, nameDisplay, matricInput, checkOutMode, bioScanBtn, sep, adminLabel, adminPinField, manualBtn, backBtn);
        foregroundContent.setAlignment(Pos.CENTER);
        foregroundContent.setStyle("-fx-padding: 30; -fx-background-color: transparent;");

        // 6. BUILD THE ROOT
        ParticleView background = new ParticleView(800, 700); 
        StackPane root = new StackPane(background, foregroundContent);
        
        // CORRECT: Return the StackPane directly
        return root;
    }

    // (processAttendance method remains the same as your code)
    private void processAttendance(String matric, boolean isManual, Label statusLabel, Label nameDisplay, boolean isCheckOut) {
        // ... (Paste your existing processAttendance logic here) ...
         if (isScanning) return;
        if (matric.isEmpty()) {
            statusLabel.setText("⚠️ Enter Matric No First");
            statusLabel.setStyle("-fx-text-fill: orange; -fx-font-size: 16px;");
            return;
        }

        isScanning = true;
        statusLabel.setText("Processing...");
        statusLabel.setStyle("-fx-text-fill: blue; -fx-font-size: 16px;");

        new Thread(() -> {
            try {
                Thread.sleep(500);
                User user = DatabaseHandler.getUserByMatric(matric);

                Platform.runLater(() -> {
                    if (user != null) {
                        String requestMode = isCheckOut ? "CHECK-OUT" : "CHECK-IN";
                        
                        // 1. CALL DB AND GET RESULT
                        String result = DatabaseHandler.logAttendance(user.matricNo(), requestMode);

                        // 2. UPDATE UI BASED ON RESULT
                        if (result.equals("DUPLICATE")) {
                            nameDisplay.setText(user.name());
                            statusLabel.setText("Already Signed In! ⚠️");
                            statusLabel.setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold; -fx-font-size: 18px;");
                        
                        } else if (result.equals("CHECK-OUT")) {
                            nameDisplay.setText(user.name());
                            statusLabel.setText("Checked Out (Goodbye!) 👋");
                            statusLabel.setStyle("-fx-text-fill: #e67e22; -fx-font-weight: bold; -fx-font-size: 18px;");

                        } else if (result.equals("LATE")) {
                            nameDisplay.setText(user.name());
                            statusLabel.setText("Marked LATE ⚠️");
                            statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-font-size: 18px;");

                        } else if (result.equals("PRESENT")) {
                            nameDisplay.setText(user.name());
                            String msg = isManual ? "Present (Manual) ✅" : "Present ✅";
                            statusLabel.setText(msg);
                            statusLabel.setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold; -fx-font-size: 18px;");

                        } else {
                            statusLabel.setText("Database Error ❌");
                        }

                    } else {
                        statusLabel.setText("User Not Found ❌");
                        statusLabel.setStyle("-fx-text-fill: #c0392b; -fx-font-weight: bold; -fx-font-size: 18px;");
                        nameDisplay.setText("---");
                    }
                    isScanning = false;
                });
            } catch (Exception ex) {
                Platform.runLater(() -> isScanning = false);
            }
        }).start();
    }
}