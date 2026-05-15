package com.attendance.ui;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class UIHelper {

    // --- METHOD 1: The New Way (Accepts Layouts like StackPane, VBox) ---
    // This is what your new .getView() calls use.
    public static void changeScene(Stage stage, Parent newRoot) {
        Scene currentScene = stage.getScene();

        // 1. Ensure CSS is applied
        if (newRoot.getStylesheets().isEmpty()) {
             newRoot.getStylesheets().add(UIHelper.class.getResource("/styles.css").toExternalForm());
        }

        if (currentScene == null) {
            // First launch fallback
            currentScene = new Scene(newRoot, 800, 600);
            stage.setScene(currentScene);
        } else {
            // THE FIX: Swap content, keep window size/maximized state
            currentScene.setRoot(newRoot);
        }
    }

    // --- METHOD 2: The "Back Button" Fix (Accepts Scene) ---
    // This catches the 'previousScene' errors you are seeing!
    public static void changeScene(Stage stage, Scene scene) {
        if (scene != null) {
            // THE FIX: Do not extract the root. Just swap the entire Scene!
            stage.setScene(scene); 
            stage.show(); // Force the window to refresh
        }
    }
}