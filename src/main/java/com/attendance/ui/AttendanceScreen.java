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
    private com.digitalpersona.uareu.Reader activeReader;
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
        matricInput.setPromptText("Enter Matric No: ");
        matricInput.setMaxWidth(300);

        CheckBox checkOutMode = new CheckBox("Enable Check-Out Mode");
        checkOutMode.setStyle("-fx-font-size: 14px; -fx-text-fill: #555;");

        // 3. SCAN BUTTON
        Button bioScanBtn = new Button("🖐️Please Touch Sensor");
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
    System.out.println("Navigating back to a fresh Menu...");
    
    // 1. CRITICAL: Break the pipeline loop and turn off the hardware LED!
    // (If statusLabel is not accessible in this part of your code, you can just pass 'null')
    stopAttendancePipeline(statusLabel); 
    
    // 2. Get the active window (using the fully qualified Node path to be safe)
    javafx.stage.Stage activeStage = (javafx.stage.Stage) ((javafx.scene.Node) e.getSource()).getScene().getWindow();
    
    // 3. SECURE ROUTING LOGIC
    if (isKioskMode) {
        // Route A: Came from the public Home Screen -> Send them back to Home!
        com.attendance.App freshHome = new com.attendance.App();
        try {
            freshHome.start(activeStage); 
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    } else {
        // Route B: Came from the Admin Menu -> Safe to return to Admin Menu!
        // Route B: Came from the Admin Menu -> Safe to return to Admin Menu!
com.attendance.ui.AdminMenuScreen freshAdminMenu = new com.attendance.ui.AdminMenuScreen(activeStage, previousScene); 

// Swap the internal UI without destroying the actual window (Scene)
javafx.scene.Parent newRoot = (javafx.scene.Parent) freshAdminMenu.getView();
activeStage.getScene().setRoot(newRoot);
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
    public void processAttendance(String matric, boolean isManual, Label statusLabel, Label nameDisplay, boolean isCheckOut) {
    if (isScanning) return; // Prevent double-clicks

    if (isManual) {
        // ==========================================
        // MANUAL ENTRY MODE (Single-Shot Lookup)
        // ==========================================
        if (matric.isEmpty()) {
            statusLabel.setText("⚠️ Enter Matric No First");
            statusLabel.setStyle("-fx-text-fill: orange; -fx-font-size: 16px;");
            return;
        }

        statusLabel.setText("Processing Manual Entry...");
        statusLabel.setStyle("-fx-text-fill: blue; -fx-font-size: 16px;");
        
        // Run database query on a background thread
        new Thread(() -> {
            com.attendance.model.User user = DatabaseHandler.getUserByMatric(matric);
            handleAttendanceUI(user, true, isCheckOut, statusLabel, nameDisplay);
        }).start();

    } else {
        // ==========================================
        // HARDWARE PIPELINE MODE (Continuous Loop)
        // ==========================================
        isScanning = true;
        DatabaseHandler.loadVerificationCache(); // Pre-load RAM for instant matching
        
        String modeText = isCheckOut ? "CHECK-OUT" : "CHECK-IN";
        statusLabel.setText("🔵 " + modeText + " Pipeline Active. Waiting for fingerprints...");
        statusLabel.setStyle("-fx-text-fill: #3498db; -fx-font-weight: bold; -fx-font-size: 16px;");
        nameDisplay.setText("---");

        new Thread(() -> {
            try {
                // 1. Initialize Hardware
                com.digitalpersona.uareu.ReaderCollection readers = com.digitalpersona.uareu.UareUGlobal.GetReaderCollection();
                readers.GetReaders();

                if (readers.isEmpty()) {
                    Platform.runLater(() -> {
                        statusLabel.setText("❌ Error: No scanner detected.");
                        statusLabel.setStyle("-fx-text-fill: #c0392b; -fx-font-weight: bold; -fx-font-size: 18px;");
                        isScanning = false;
                    });
                    return;
                }

                activeReader = readers.get(0);
                activeReader.Open(com.digitalpersona.uareu.Reader.Priority.EXCLUSIVE);
                int nativeDPI = activeReader.GetCapabilities().resolutions[0];

                // 2. The Continuous Pipeline Loop
                while (isScanning) {
                    com.digitalpersona.uareu.Reader.CaptureResult captureResult = activeReader.Capture(
                        com.digitalpersona.uareu.Fid.Format.ANSI_381_2004, 
                        com.digitalpersona.uareu.Reader.ImageProcessing.IMG_PROC_DEFAULT, 
                        nativeDPI, 
                        -1
                    );

                    if (captureResult.quality != com.digitalpersona.uareu.Reader.CaptureQuality.GOOD) {
                        Platform.runLater(() -> {
                            statusLabel.setText("⚠️ Poor scan quality. Try again.");
                            statusLabel.setStyle("-fx-text-fill: orange; -fx-font-size: 16px;");
                        });
                        continue; 
                    }

                    // 3. Match Fingerprint in RAM
                    com.digitalpersona.uareu.Engine engine = com.digitalpersona.uareu.UareUGlobal.GetEngine();
                    com.digitalpersona.uareu.Fmd liveFmd = engine.CreateFmd(captureResult.image, com.digitalpersona.uareu.Fmd.Format.ANSI_378_2004);
                    
                    com.attendance.model.User matchedStudent = DatabaseHandler.verifyLiveFingerprint(liveFmd.getData());

                    // 4. Process result and update UI
                    handleAttendanceUI(matchedStudent, false, isCheckOut, statusLabel, nameDisplay);

                    // 5. Briefly pause the thread so the same student doesn't trigger 2 scans
                    if (matchedStudent != null) {
                        Thread.sleep(1500); 
                    } else {
                        Thread.sleep(1000);
                    }
                }
            } catch (Exception e) {
                Platform.runLater(() -> {
                    statusLabel.setText("Scanner Stopped.");
                    isScanning = false;
                });
            } finally {
                isScanning = false;
                try {
                    if (activeReader != null) activeReader.Close();
                } catch (Exception ex) {}
            }
        }).start();
    }
}

// ==========================================
// SHARED UI HELPER METHOD (Preserves your old logic exactly)
// ==========================================
private void handleAttendanceUI(com.attendance.model.User user, boolean isManual, boolean isCheckOut, Label statusLabel, Label nameDisplay) {
    Platform.runLater(() -> {
        if (user != null) {
            String requestMode = isCheckOut ? "CHECK-OUT" : "CHECK-IN";
            
            // Log to database (Synchronous DB write is safe here because we are on a background thread!)
            String result = DatabaseHandler.logAttendance(user.matricNo(), requestMode);

            nameDisplay.setText(user.name());

            if (result.equals("DUPLICATE")) {
                statusLabel.setText("Already Signed In! ⚠️");
                statusLabel.setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold; -fx-font-size: 18px;");
            } else if (result.equals("CHECK-OUT")) {
                statusLabel.setText("Checked Out (Goodbye!) 👋");
                statusLabel.setStyle("-fx-text-fill: #e67e22; -fx-font-weight: bold; -fx-font-size: 18px;");
            } else if (result.equals("LATE")) {
                statusLabel.setText("Marked LATE ⚠️");
                statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-font-size: 18px;");
            } else if (result.equals("PRESENT")) {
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
        
        // If it was a manual entry, unlock the button immediately
        if (isManual) {
            isScanning = false; 
        }
    });
}


// Add "javafx.scene.control.Label statusLabel" inside the parentheses
public void stopAttendancePipeline(javafx.scene.control.Label statusLabel) {
    isScanning = false; // This instantly breaks the while-loop
    try {
        if (activeReader != null) {
            activeReader.CancelCapture(); // Interrupts the waiting hardware
            activeReader.Close();         // Turns off the LED
        }
    } catch (Exception e) {
        System.out.println("Hardware closed.");
    }
    
    // Safety check so it doesn't crash if no label is provided
    if (statusLabel != null) {
        Platform.runLater(() -> {
            statusLabel.setText("🛑 Scanner Offline.");
            statusLabel.setStyle("-fx-text-fill: #7f8c8d;");
        });
    }
}


}