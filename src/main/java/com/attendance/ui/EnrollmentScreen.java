package com.attendance.ui;


import com.attendance.DatabaseHandler;
import com.attendance.model.User;
import com.digitalpersona.uareu.*;
import javafx.application.Platform;

import com.attendance.util.ScannerService;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent; // Import Parent
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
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

    // NEW: Gender ComboBox
    ComboBox<String> genderBox = new ComboBox<>();
    genderBox.getItems().addAll("Male", "Female");
    genderBox.setPromptText("Select Gender");
    genderBox.setMaxWidth(300);
    // Optional: Add a style class if you have one for inputs
    // genderBox.getStyleClass().add("input-field"); 

    Label statusLabel = new Label("Enter details to begin");
    statusLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 14px;");

    Button registerBtn = new Button("🖐️ Capture Fingerprint");
    registerBtn.getStyleClass().add("btn-secondary");
    registerBtn.setMinWidth(300);
    
    registerBtn.setOnAction(e -> {
        String name = nameInput.getText();
        String matric = matricInput.getText();
        String gender = genderBox.getValue(); // Get selected gender
        

        // NEW: Validate that a gender was actually selected
        if (name.isEmpty() || matric.isEmpty() || gender == null) {
            statusLabel.setText("⚠️ Please fill all fields");
            statusLabel.setStyle("-fx-text-fill: #e67e22;");
            return;
        }

        // Prevent double-clicking the button while the scanner is running
        if (isScanning) return;
        isScanning = true;

        statusLabel.setText("🔵 Please place your finger on the scanner...");
        statusLabel.setStyle("-fx-text-fill: #3498db; -fx-font-weight: bold;");

        // Run the physical hardware on a background thread
        new Thread(() -> {
    try {
        // 1. Initialize DigitalPersona Scanner
        ReaderCollection readers = UareUGlobal.GetReaderCollection();
        readers.GetReaders();

        if (readers.isEmpty()) {
            Platform.runLater(() -> {
                statusLabel.setText("❌ Error: No scanner detected. Check USB.");
                statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                isScanning = false; // Unlock button
            });
            return; 
        }

        // 2. Open the first scanner found
        Reader reader = readers.get(0);
        reader.Open(Reader.Priority.EXCLUSIVE);

        // 3. Wait for finger (-1 = infinite wait)
        int nativeDPI = reader.GetCapabilities().resolutions[0];
        Reader.CaptureResult captureResult = reader.Capture(Fid.Format.ANSI_381_2004, Reader.ImageProcessing.IMG_PROC_DEFAULT, nativeDPI, -1);

        if (captureResult.quality == Reader.CaptureQuality.GOOD) {
            // 4. Extract Image & Generate Hash
            Fid capturedFid = captureResult.image;
            Engine engine = UareUGlobal.GetEngine();
            Fmd fmd = engine.CreateFmd(capturedFid, Fmd.Format.ANSI_378_2004);
            byte[] generatedHash = fmd.getData(); 

            reader.Close();

           // 5. Jump back to UI Thread to save data
            Platform.runLater(() -> {
                String result = DatabaseHandler.enrollStudent(
                    matricInput.getText(), 
                    nameInput.getText(), 
                    genderBox.getValue(), 
                    generatedHash, 
                    capturedFid
                );
                
                if (result.equals("SUCCESS")) {
                    statusLabel.setText("✅ Registration Successful! Image saved.");
                    statusLabel.setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold;");
                    nameInput.clear();
                    matricInput.clear();
                    genderBox.getSelectionModel().clearSelection(); 
                    
                } else if (result.equals("DUPLICATE_MATRIC")) {
                    statusLabel.setText("❌ Error: This Matric Number is already registered.");
                    statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                    
                } else if (result.equals("DUPLICATE_FINGER")) {
                    statusLabel.setText("❌ Error: This exact Fingerprint is already tied to another student.");
                    statusLabel.setStyle("-fx-text-fill: #e67e22; -fx-font-weight: bold;"); // Orange warning
                    
                } else {
                    statusLabel.setText("❌ Database Error: Failed to save student.");
                    statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                }
                
                isScanning = false; // Unlock button
            });

        } else {
            // Poor scan quality (e.g., finger moved too fast)
            Platform.runLater(() -> {
                statusLabel.setText("❌ Poor scan quality. Try again.");
                statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                isScanning = false; // Unlock button
            });
            reader.Close();
        }

    } catch (UareUException ex) {
        // Hardware or driver crash
        Platform.runLater(() -> {
            statusLabel.setText("❌ Hardware Error: " + ex.getMessage());
            statusLabel.setStyle("-fx-text-fill: #e74c3c;");
            isScanning = false; // Unlock button
        });
        ex.printStackTrace();
    }
}).start();
    });

    Button backBtn = new Button("Back to Admin");
    backBtn.getStyleClass().add("btn-neutral");
    backBtn.setOnAction(e -> {
        System.out.println("Navigating back to a fresh Admin Menu...");
        com.attendance.util.ScannerService.getInstance().close(); 
        Stage activeStage = (Stage) ((javafx.scene.Node) e.getSource()).getScene().getWindow();
        AdminMenuScreen freshAdminMenu = new AdminMenuScreen(activeStage, previousScene); 
        UIHelper.changeScene(activeStage, freshAdminMenu.getView()); 
    });

    // NEW: Added genderBox to the VBox layout array
    VBox layout = new VBox(15, header, nameInput, matricInput, genderBox, statusLabel, registerBtn, backBtn);
    layout.setAlignment(Pos.CENTER);
    layout.setStyle("-fx-background-color: transparent; -fx-padding: 30;"); 

    ParticleView background = new ParticleView(800, 600);
    StackPane root = new StackPane(background, layout);
    
    return root; 
}}