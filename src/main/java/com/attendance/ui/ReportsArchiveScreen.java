package com.attendance.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class ReportsArchiveScreen {

    private final Stage stage;
    private final Scene previousScene;
    private final File reportDir = new File("reports");

    public ReportsArchiveScreen(Stage stage, Scene previousScene) {
        this.stage = stage;
        this.previousScene = previousScene;
    }

    public Scene getScene() {
        Label header = new Label("Saved Class Reports");
        header.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        // 1. List View (Shows filenames)
        ListView<String> fileList = new ListView<>();
        refreshList(fileList);

        // 2. Action Buttons
        
        // REPLACED: "Open" -> "Save to Desktop"
        Button saveToDesktopBtn = new Button("💾 Save to Desktop");
        saveToDesktopBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white;");
        saveToDesktopBtn.setOnAction(e -> {
            String selected = fileList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                copyToDesktop(selected);
            } else {
                showAlert("No File Selected", "Please select a report first.");
            }
        });

        Button deleteBtn = new Button("🗑️ Delete File");
        deleteBtn.setStyle("-fx-background-color: #c0392b; -fx-text-fill: white;");
        deleteBtn.setOnAction(e -> {
            String selected = fileList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                File f = new File(reportDir, selected);
                if (f.delete()) {
                    refreshList(fileList); 
                }
            }
        });

        Button backBtn = new Button("Back to Admin");
        backBtn.setOnAction(e -> stage.setScene(previousScene));

        HBox actions = new HBox(15, saveToDesktopBtn, deleteBtn);
        actions.setAlignment(Pos.CENTER);

        VBox layout = new VBox(20, header, fileList, actions, backBtn);
        layout.setAlignment(Pos.CENTER);
        layout.setStyle("-fx-padding: 30;");

        return new Scene(layout, 600, 500);
    }

    private void refreshList(ListView<String> list) {
        if (!reportDir.exists()) reportDir.mkdir();

        File[] files = reportDir.listFiles((dir, name) -> name.endsWith(".csv"));
        ObservableList<String> filenames = FXCollections.observableArrayList();

        if (files != null) {
            for (File f : files) {
                filenames.add(f.getName());
            }
        }
        list.setItems(filenames);
    }

    // New Helper: Copies file to user's Desktop
    private void copyToDesktop(String filename) {
        File source = new File(reportDir, filename);
        File userDesktop = new File(System.getProperty("user.home") + "/Desktop/" + filename);

        try {
            Files.copy(source.toPath(), userDesktop.toPath(), StandardCopyOption.REPLACE_EXISTING);
            showAlert("Success", "File saved to your Desktop:\n" + filename);
        } catch (IOException e) {
            showAlert("Error", "Could not save file: " + e.getMessage());
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}