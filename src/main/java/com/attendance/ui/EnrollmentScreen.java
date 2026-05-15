package com.attendance.ui;


import com.attendance.DatabaseHandler;
import com.attendance.model.User;
import com.attendance.util.ScannerService;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent; // Import Parent
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane; // Added
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class EnrollmentScreen {

    private final Stage stage;
    private final Scene previousScene;
    private boolean isScanning = false;

    public EnrollmentScreen(Stage stage, Scene previousScene) {
        this.stage = stage;
        this.previousScene = previousScene;
    }

    // CHANGED: Return Parent, name getView
    public Parent getView() {
        Label header = new Label("New Student Registration");
        header.getStyleClass().add("header-label");

        TextField nameInput = new TextField();
        nameInput.setPromptText("Full Name");
        nameInput.setMaxWidth(300);

        TextField matricInput = new TextField();
        matricInput.setPromptText("Matric Number");
        matricInput.setMaxWidth(300);

        Label statusLabel = new Label("Enter details to begin");
        statusLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 14px;");

        Button registerBtn = new Button("🖐️ Capture Fingerprint");
        registerBtn.getStyleClass().add("btn-secondary");
        registerBtn.setMinWidth(300);
        
        registerBtn.setOnAction(e -> {
            String name = nameInput.getText();
            String matric = matricInput.getText();

            if (name.isEmpty() || matric.isEmpty()) {
                statusLabel.setText("⚠️ Please fill all fields");
                statusLabel.setStyle("-fx-text-fill: #e67e22;");
                return;
            }

            if (isScanning) return;
            isScanning = true;
            statusLabel.setText("Place finger on sensor...");
            statusLabel.setStyle("-fx-text-fill: #3498db;");

            new Thread(() -> {
                try {
                    Thread.sleep(1000);
                    byte[] template = ScannerService.getInstance().scanFingerprint();

                    Platform.runLater(() -> {
                        boolean success = DatabaseHandler.addUser(new User(0, name, matric, template));
                        if (success) {
                            statusLabel.setText("✅ Registration Successful!");
                            statusLabel.setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold;");
                            nameInput.clear();
                            matricInput.clear();
                        } else {
                            statusLabel.setText("❌ Error: Matric No may exist");
                            statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                        }
                        isScanning = false;
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        statusLabel.setText("Hardware Error");
                        isScanning = false;
                    });
                }
            }).start();
        });

        Button backBtn = new Button("Back to Admin");
        backBtn.getStyleClass().add("btn-neutral");
        backBtn.setOnAction(e -> {
    System.out.println("Navigating back to a fresh Admin Menu...");
    
    // 1. CRITICAL: Free up the USB port before you leave!
    com.attendance.util.ScannerService.getInstance().close(); 
    
    // 2. Get the actual, live window from the click event
    Stage activeStage = (Stage) ((javafx.scene.Node) e.getSource()).getScene().getWindow();
    
    // 3. Create the BRAND NEW instance, passing your variables back
    AdminMenuScreen freshAdminMenu = new AdminMenuScreen(activeStage, previousScene); 
    
    // 4. Swap the layout using your UIHelper
    UIHelper.changeScene(activeStage, freshAdminMenu.getView()); 
});

        VBox layout = new VBox(15, header, nameInput, matricInput, statusLabel, registerBtn, backBtn);
        layout.setAlignment(Pos.CENTER);
        layout.setStyle("-fx-background-color: transparent; -fx-padding: 30;"); // Transparent

        // ADDED: Particle Background
        ParticleView background = new ParticleView(800, 600);
        StackPane root = new StackPane(background, layout);
        
        return root; // Return Parent
    }
}