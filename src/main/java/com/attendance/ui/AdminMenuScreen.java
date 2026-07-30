package com.attendance.ui;

import com.attendance.util.ScannerService;
import com.attendance.App;
import com.attendance.DatabaseHandler;
import com.attendance.util.ReportGenerator;
import javafx.geometry.Pos;
import javafx.scene.Parent; // Import Parent
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class AdminMenuScreen {

    private final Stage stage;
    private final Scene mainScene;
    private Label activeSessionLabel; 

    public AdminMenuScreen(Stage stage, Scene mainScene ) {
        this.stage = stage;
        this.mainScene = mainScene;
    }

    public Parent getView() {
        // 1. Header
        Label header = new Label("Admin Control Panel");
        header.getStyleClass().add("header-label");

        // A. SESSION CONTEXT
        Label sessionHeader = new Label("1. Session Setup (Required)");
        sessionHeader.setStyle("-fx-font-weight: bold; -fx-text-fill: #34495e;");

        activeSessionLabel = new Label("Active: " + DatabaseHandler.getCourseCode());
        activeSessionLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");

        TextField courseInput = new TextField();
        courseInput.setPromptText("Ex: CSC 401");
        courseInput.setMaxWidth(150);

        Button btnSetCourse = new Button("Set Course");
        btnSetCourse.getStyleClass().add("btn-neutral");
        
       

        btnSetCourse.setOnAction(e -> {
            String code = courseInput.getText().trim().toUpperCase();
            if (!code.isEmpty()) {
                DatabaseHandler.setCourseCode(code);
                activeSessionLabel.setText("Active: " + code);
                activeSessionLabel.setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold;");
                showAlert("Session Updated", "Attendance will now be recorded for: " + code);
            }
        });

        HBox sessionBox = new HBox(10, activeSessionLabel, courseInput, btnSetCourse);
        sessionBox.setAlignment(Pos.CENTER);

        // B. TIME SETTINGS
        Label timeHeader = new Label("2. Lateness Rule");
        timeHeader.setStyle("-fx-font-weight: bold; -fx-text-fill: #34495e;");

        ComboBox<Integer> hourBox = new ComboBox<>();
        for (int i = 1; i <= 12; i++) hourBox.getItems().add(i);
        hourBox.setValue(8);

        ComboBox<String> minBox = new ComboBox<>();
        minBox.getItems().addAll("00", "15", "30", "45");
        minBox.setValue("30");

        ComboBox<String> amPmBox = new ComboBox<>();
        amPmBox.getItems().addAll("AM", "PM");
        amPmBox.setValue("AM");

        Button btnSetTime = new Button("Update Time");
        btnSetTime.getStyleClass().add("btn-neutral");
        btnSetTime.setOnAction(e -> {
            int h = hourBox.getValue();
            int m = Integer.parseInt(minBox.getValue());
            String amPm = amPmBox.getValue();
            
            int militaryHour = h;
            if (amPm.equals("PM") && h != 12) militaryHour = h + 12;
            else if (amPm.equals("AM") && h == 12) militaryHour = 0;

            DatabaseHandler.setLateThreshold(militaryHour, m);
            showAlert("Time Updated", "Lates start after " + h + ":" + minBox.getValue() + " " + amPm);
        });

        HBox timeBox = new HBox(10, hourBox, new Label(":"), minBox, amPmBox, btnSetTime);
        timeBox.setAlignment(Pos.CENTER);

        Separator sep = new Separator();
        sep.setMaxWidth(400);

        // C. ACTIONS
        Button btnDashboard = new Button("📊 View Analytics");
        btnDashboard.getStyleClass().add("btn-primary");
        btnDashboard.setMinWidth(280);
        
        btnDashboard.setOnAction(e -> {
            // FIX IS HERE: We get the current Root (Parent), NOT the whole Scene
            Parent currentContent = stage.getScene().getRoot();
            
            DashboardScreen dashboard = new DashboardScreen(stage, currentContent);
            UIHelper.changeScene(stage, dashboard.getView());
        });

        Button btnRegister = new Button("👤 Register Student");
        btnRegister.getStyleClass().add("btn-secondary");
        btnRegister.setMinWidth(280);
        btnRegister.setOnAction(e -> {
            EnrollmentScreen enrollment = new EnrollmentScreen(stage, mainScene);
            UIHelper.changeScene(stage, enrollment.getView());
        });

        Button btnViewStudents = new Button("📋 View Registered Students");
        btnViewStudents.getStyleClass().add("btn-neutral");
        btnViewStudents.setMinWidth(280);
        btnViewStudents.setOnAction(e -> {
            RegisteredStudentsScreen registeredStudentsScreen = new RegisteredStudentsScreen(stage, mainScene);
            UIHelper.changeScene(stage, registeredStudentsScreen.getView());
        });

        Button btnManual = new Button("⚠️ Manual Attendance / Kiosk");
        btnManual.getStyleClass().add("btn-warning");
        btnManual.setMinWidth(280);
        btnManual.setOnAction(e -> {
            if (DatabaseHandler.getCourseCode().equals("GENERAL")) {
                showAlert("Warning", "You are using the default 'GENERAL' course code.\nIt is recommended to set a specific code (e.g., CSC 401).");
            }
            AttendanceScreen attendance = new AttendanceScreen(stage, mainScene, false);
            UIHelper.changeScene(stage, attendance.getView());
        });

        Button btnEndClass = new Button("🏁 End Class (Save Report)");
        btnEndClass.getStyleClass().add("btn-danger");
        btnEndClass.setMinWidth(280);
        btnEndClass.setOnAction(e -> {
    boolean success = ReportGenerator.exportToExcel();
    if (success) {
        // NEW: Wipe the database AFTER saving the report!
        DatabaseHandler.clearAttendanceLogs(); 
        showAlert("Success", "Report Saved and Database Cleared!");
    }
});

        Button btnLogout = new Button("Logout");
btnLogout.getStyleClass().add("btn-neutral");

btnLogout.setOnAction(e -> {
    System.out.println("Logging out...");
    
    // 1. Safely tell the global scanner to close down
    com.attendance.util.ScannerService.getInstance().close(); 
    
    // 2. Get the live window
    Stage activeStage = (Stage) ((javafx.scene.Node) e.getSource()).getScene().getWindow();
    
    // 3. Memorize the exact dimensions of the window right now!
    double currentWidth = activeStage.getWidth();
    double currentHeight = activeStage.getHeight();
    boolean isMaximized = activeStage.isMaximized();
    
    // 4. Spin up a completely fresh instance of your application root
    App freshHome = new App();
    try {
        freshHome.start(activeStage); // App.start() handles the scene swapping automatically!
        
        // 5. Instantly lock the window back to the exact size and state it was
        activeStage.setWidth(currentWidth);
        activeStage.setHeight(currentHeight);
        activeStage.setMaximized(isMaximized);
        
    } catch (Exception ex) {
        System.out.println("Error returning to home screen: " + ex.getMessage());
        ex.printStackTrace();
    } 
});


        VBox layout = new VBox(15, header, sessionHeader, sessionBox, timeHeader, timeBox, sep, btnDashboard, btnRegister, btnViewStudents, btnManual, btnEndClass, btnLogout);
        layout.setAlignment(Pos.CENTER);
        layout.setStyle("-fx-padding: 20; -fx-background-color: transparent;"); 
        
        ParticleView background = new ParticleView(800, 700);
        StackPane root = new StackPane(background, layout);

        return root;
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setContentText(content);
        alert.show();
    }
}