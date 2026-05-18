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

        TableColumn<User, String> matricCol = new TableColumn<>("Matric Number");
        matricCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().matricNo()));

        TableColumn<User, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().name()));

        table.getColumns().addAll(matricCol, nameCol);

        new Thread(() -> {
            ObservableList<User> users = DatabaseHandler.getRegisteredUsersList();
            Platform.runLater(() -> table.setItems(users));
        }).start();

        Button backBtn = new Button("Back");
        backBtn.getStyleClass().add("btn-neutral");
        backBtn.setOnAction(e -> {
    System.out.println("Navigating back to Admin Menu...");
    
    // 1. Get the actual, live window from the click event
    Stage activeStage = (Stage) ((javafx.scene.Node) e.getSource()).getScene().getWindow();
    
    // 2. Create the BRAND NEW instance of the Admin Menu
    // (Make sure 'previousScene' matches whatever you named the variable in your constructor!)
    AdminMenuScreen freshAdminMenu = new AdminMenuScreen(activeStage, previousScene); 
    
    // 3. Swap the layout using your UIHelper
    UIHelper.changeScene(activeStage, freshAdminMenu.getView()); 
});

        VBox layout = new VBox(20, header, table, backBtn);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(30));
        VBox.setVgrow(table, Priority.ALWAYS);

        return layout;
    }
}
