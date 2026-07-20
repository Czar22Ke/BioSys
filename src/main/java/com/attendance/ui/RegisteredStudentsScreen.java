package com.attendance.ui;

import com.attendance.DatabaseHandler;
import com.attendance.model.User;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;

public class RegisteredStudentsScreen {

    private final Stage stage;
    private final Scene previousScene;

    public RegisteredStudentsScreen(Stage stage, Scene previousScene) {
        this.stage = stage;
        this.previousScene = previousScene;
    }

    public Parent getView() {
        Label header = new Label("Registered Students");
        header.getStyleClass().add("header-label");

        TableView<User> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // 1. Matric Number Column
TableColumn<User, String> matricCol = new TableColumn<>("Matric No");
matricCol.setCellValueFactory(cellData -> 
    new javafx.beans.property.SimpleStringProperty(cellData.getValue().matricNo())
);

// 2. Name Column
TableColumn<User, String> nameCol = new TableColumn<>("Name");
nameCol.setCellValueFactory(cellData -> 
    new javafx.beans.property.SimpleStringProperty(cellData.getValue().name())
);

// 3. NEW: Gender Column
TableColumn<User, String> genderCol = new TableColumn<>("Gender");
genderCol.setCellValueFactory(cellData -> 
    new javafx.beans.property.SimpleStringProperty(cellData.getValue().gender())
);

// Make sure you add all three columns to your table!
// (Assuming your TableView variable is named 'table')
table.getColumns().setAll(matricCol, nameCol, genderCol);

        new Thread(() -> {
            ObservableList<User> users = DatabaseHandler.getRegisteredUsersList();
            Platform.runLater(() -> table.setItems(users));
        }).start();

        // New Delete Button
        Button btnDelete = new Button("Delete Selected Student");
        btnDelete.getStyleClass().add("btn-danger"); // Assuming 'btn-danger' CSS class for red background
        btnDelete.setDisable(true); // Disable by default

        // Enable/Disable delete button based on table selection
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            btnDelete.setDisable(newSelection == null);
        });

        // Delete button action
        btnDelete.setOnAction(e -> {
            User selectedUser = table.getSelectionModel().getSelectedItem();
            if (selectedUser != null) {
                Alert confirmationAlert = new Alert(AlertType.CONFIRMATION);
                confirmationAlert.setTitle("Confirm Deletion");
                confirmationAlert.setHeaderText("Delete Student Record");
                confirmationAlert.setContentText("Are you sure you want to delete " + selectedUser.name() + " (" + selectedUser.matricNo() + ")?");

                java.util.Optional<ButtonType> result = confirmationAlert.showAndWait();
                if (result.isPresent() && result.get() == ButtonType.OK) {
                    boolean deleted = DatabaseHandler.deleteStudent(selectedUser.matricNo());
                    if (deleted) {
                        // Remove from TableView's ObservableList to update UI instantly
                        table.getItems().remove(selectedUser);
                        Alert successAlert = new Alert(AlertType.INFORMATION);
                        successAlert.setTitle("Success");
                        successAlert.setHeaderText(null);
                        successAlert.setContentText("Student " + selectedUser.name() + " deleted successfully!");
                        successAlert.showAndWait();
                    } else {
                        Alert errorAlert = new Alert(AlertType.ERROR);
                        errorAlert.setTitle("Error");
                        errorAlert.setHeaderText(null);
                        errorAlert.setContentText("Failed to delete student " + selectedUser.name() + " from the database.");
                        errorAlert.showAndWait();
                    }
                }
            }
        });

        Button backBtn = new Button("Back");
        backBtn.getStyleClass().add("btn-neutral");
        backBtn.setOnAction(e -> {
            System.out.println("Navigating back to Admin Menu...");
            Stage activeStage = (Stage) ((javafx.scene.Node) e.getSource()).getScene().getWindow();
            AdminMenuScreen freshAdminMenu = new AdminMenuScreen(activeStage, previousScene);
            UIHelper.changeScene(activeStage, freshAdminMenu.getView());
        });

        VBox layout = new VBox(20, header, table, btnDelete, backBtn); // Added btnDelete to layout
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(30));
        VBox.setVgrow(table, Priority.ALWAYS);

        return layout;
    }
}
