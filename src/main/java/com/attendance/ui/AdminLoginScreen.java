package com.attendance.ui;

import com.attendance.App;
import com.attendance.util.ScannerService;
import javafx.geometry.Pos;
import javafx.scene.Parent; // Import Parent
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class AdminLoginScreen {

    private final Stage stage;
    private final Scene previousScene;

    public AdminLoginScreen(Stage stage, Scene previousScene) {
        this.stage = stage;
        this.previousScene = previousScene;
    }

    // CHANGED: Return Parent, Name getView
    public Parent getView() {
        // --- 1. UI COMPONENTS ---
        Label header = new Label("Admin Access");
        header.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Label statusLabel = new Label("Enter PIN to continue");
        statusLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 12px;");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("PIN");
        pinField.setMaxWidth(220);
        pinField.setStyle("-fx-background-color: white; -fx-border-color: #bdc3c7; -fx-border-radius: 3;");

        Button loginBtn = new Button("Login");
        loginBtn.setStyle("-fx-background-color: #2c3e50; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        loginBtn.setMinWidth(220);
        loginBtn.setDefaultButton(true);

        loginBtn.setOnAction(e -> {
            if (pinField.getText().equals("1234")) {
                AdminMenuScreen adminHub = new AdminMenuScreen(stage, previousScene);
                 UIHelper.changeScene(stage, adminHub.getView()); 
            } else {
                statusLabel.setText("⛔ Wrong PIN");
                statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                pinField.clear();
            }
        });

        Button backBtn = new Button("Back");
        backBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #7f8c8d; -fx-underline: true; -fx-cursor: hand;");
        backBtn.setOnAction(e -> {
            System.out.println("Canceling login...");
            
            // 1. Safely tell the global scanner to stop
            ScannerService.getInstance().close(); 
            
            // 2. Memorize the exact dimensions of the window right now
            double currentWidth = stage.getWidth();
            double currentHeight = stage.getHeight();
            boolean isMaximized = stage.isMaximized();
            
            // 3. Spin up a fresh home screen using App's built-in start() method
            App freshHome = new App();
            try {
                freshHome.start(stage); 
                
                // 4. Instantly lock the window back to the exact size and state it was!
                stage.setWidth(currentWidth);
                stage.setHeight(currentHeight);
                stage.setMaximized(isMaximized);
                
            } catch (Exception ex) {
                System.out.println("Error returning to home screen: " + ex.getMessage());
                ex.printStackTrace();
            } 
        });


        // --- 2. THE LOGIN BOX ---
        VBox loginBox = new VBox(15, header, statusLabel, pinField, loginBtn, backBtn);
        loginBox.setAlignment(Pos.CENTER);
        loginBox.setMaxWidth(300);
        loginBox.setMaxHeight(350);

        loginBox.setStyle(
            "-fx-background-color: #f4f7f6; " +
            "-fx-padding: 30; " +
            "-fx-background-radius: 10; " +
            "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.2), 10, 0, 0, 0);"
        );

        // --- 3. THE ROOT CONTAINER ---
        StackPane root = new StackPane();
        root.getChildren().add(loginBox);

        try {
            String imageUrl = getClass().getResource("/AdminBg.jpg").toExternalForm();
            root.setStyle(
                "-fx-background-image: url('" + imageUrl + "'); " +
                "-fx-background-position: center center; " +
                "-fx-background-repeat: no-repeat; " +
                "-fx-background-size: cover;"
            );
        } catch (NullPointerException e) {
            System.out.println("❌ Background image not found.");
            root.setStyle("-fx-background-color: #bdc3c7;");
        }

        // CORRECT: Returning the StackPane (Parent), not a Scene
        return root; 
    }
}