package com.attendance.ui;

import com.attendance.DatabaseHandler;
import com.attendance.model.AttendanceRow;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent; // Import Parent
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.util.Map;

public class DashboardScreen {

    private final Stage stage;
    private final Parent previousView; // CHANGED: Scene -> Parent

    // CHANGED: Constructor now accepts Parent
    public DashboardScreen(Stage stage, Parent previousView) {
        this.stage = stage;
        this.previousView = previousView;
    }

    public Parent getView() {
        // --- LEFT PANE (Chart) ---
        Label chartHeader = new Label("Attendance Overview");
chartHeader.getStyleClass().add("header-label");

// 1. Create the chart slices empty at first
PieChart.Data sliceEarly = new PieChart.Data("Early", 0);
PieChart.Data sliceLate = new PieChart.Data("Late", 0);
PieChart.Data sliceOut = new PieChart.Data("Checked Out", 0);

javafx.collections.ObservableList<PieChart.Data> chartData = javafx.collections.FXCollections.observableArrayList(sliceEarly, sliceLate, sliceOut);
PieChart chart = new PieChart(chartData);
chart.setLabelsVisible(false); 
chart.setLegendVisible(false);

VBox legendBox = new VBox(10);
legendBox.setAlignment(javafx.geometry.Pos.CENTER);

// 2. THE MAGIC: A reusable command that instantly syncs the chart with the table
Runnable refreshOverview = () -> {
    int presentCount = 0;
    int lateCount = 0;
    int checkoutCount = 0;

    // THE FIX: We pull the fresh list straight from the database to avoid the "table" scope error!
    for (com.attendance.model.AttendanceRow row : com.attendance.DatabaseHandler.getDailyReport()) {
        if (!"---".equals(row.getTimeOut())) {
            checkoutCount++; // If they have a Time Out, they are checked out
        } else if ("PRESENT".equalsIgnoreCase(row.getStatus())) {
            presentCount++;
        } else if ("LATE".equalsIgnoreCase(row.getStatus())) {
            lateCount++;
        }
    }

    int total = presentCount + lateCount + checkoutCount; 
    if (total == 0) total = 1; // Prevent division by zero in UI

    // Update the visual pie slices
    sliceEarly.setPieValue(presentCount);
    sliceLate.setPieValue(lateCount);
    sliceOut.setPieValue(checkoutCount);

    // Rebuild the legend blocks with the new numbers
    legendBox.getChildren().clear();
    legendBox.getChildren().addAll(
        createStatBlock("Early Students", presentCount, total, "#2ecc71"),
        createStatBlock("Late Students", lateCount, total, "#e74c3c"),
        createStatBlock("Checked Out", checkoutCount, total, "#f39c12")
    );

    // Apply your custom colors
    applyCustomColor(sliceEarly, "#2ecc71");
    applyCustomColor(sliceLate, "#e74c3c");
    applyCustomColor(sliceOut, "#f39c12");
};

// 3. Run it immediately once to build the initial view
refreshOverview.run();

javafx.scene.layout.HBox chartContainer = new javafx.scene.layout.HBox(20, chart, legendBox); 
chartContainer.setAlignment(javafx.geometry.Pos.CENTER);

Button backBtn = new Button("← Back to Admin");
backBtn.getStyleClass().add("btn-neutral");

// CORRECTED: Uses the Parent variable 'previousView'
backBtn.setOnAction(e -> UIHelper.changeScene(stage, previousView));

javafx.scene.layout.VBox leftPane = new javafx.scene.layout.VBox(20, chartHeader, chartContainer, backBtn);
leftPane.setPadding(new javafx.geometry.Insets(30));
leftPane.setAlignment(javafx.geometry.Pos.TOP_CENTER);
leftPane.setStyle("-fx-background-color: #f4f7f6;");

        // --- RIGHT PANE (Table) ---
Label tableHeader = new Label("Student Activity Log");
tableHeader.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #34495e;");

Label tipLabel = new Label("💡 Tip: You can View student full profile.");
tipLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #7f8c8d; -fx-font-style: italic;");

TableView<AttendanceRow> table = new TableView<>();
table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

TableColumn<com.attendance.model.AttendanceRow, String> nameCol = new TableColumn<>("Name");
nameCol.setCellValueFactory(data -> data.getValue().nameProperty());

TableColumn<com.attendance.model.AttendanceRow, String> matricCol = new TableColumn<>("Matric No");
matricCol.setCellValueFactory(data -> data.getValue().matricNoProperty());

TableColumn<com.attendance.model.AttendanceRow, String> courseCol = new TableColumn<>("Course");
courseCol.setCellValueFactory(data -> data.getValue().courseCodeProperty());

TableColumn<com.attendance.model.AttendanceRow, String> inCol = new TableColumn<>("Time In");
inCol.setCellValueFactory(data -> data.getValue().timeInProperty());

TableColumn<com.attendance.model.AttendanceRow, String> outCol = new TableColumn<>("Time Out");
outCol.setCellValueFactory(data -> data.getValue().timeOutProperty());

TableColumn<com.attendance.model.AttendanceRow, String> statusCol = new TableColumn<>("Status");

TableColumn<com.attendance.model.AttendanceRow, Void> actionCol = new TableColumn<>("Actions");
statusCol.setCellValueFactory(data -> data.getValue().statusProperty());
        javafx.util.Callback<TableColumn<com.attendance.model.AttendanceRow, Void>, javafx.scene.control.TableCell<com.attendance.model.AttendanceRow, Void>> cellFactory = new javafx.util.Callback<>() {
    @Override
    public javafx.scene.control.TableCell<com.attendance.model.AttendanceRow, Void> call(final TableColumn<com.attendance.model.AttendanceRow, Void> param) {
        return new javafx.scene.control.TableCell<>() {
            
            // 1. Create the buttons
            private final javafx.scene.control.Button btnView = new javafx.scene.control.Button("View");
            private final javafx.scene.control.Button btnDelete = new javafx.scene.control.Button("Delete");
            private final javafx.scene.layout.HBox pane = new javafx.scene.layout.HBox(10, btnView, btnDelete);

            {
                
               // -- VIEW BUTTON LOGIC --
btnView.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-size: 10px; -fx-cursor: hand;");
btnView.setOnAction(event -> {
    // Safely grab the row data
    com.attendance.model.AttendanceRow data = getTableView().getItems().get(getIndex());
    
    if (data != null) {
        System.out.println("Viewing: " + data.getName());
        
        // Let your ProfileModal class handle the heavy lifting!
        ProfileModal.show(data); 
    }
});

                // -- DELETE BUTTON LOGIC --
                btnDelete.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-cursor: hand;");
                btnDelete.setOnAction(event -> {
                    com.attendance.model.AttendanceRow data = getTableView().getItems().get(getIndex());
                    if (data != null) {
                        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
                        alert.initOwner(btnDelete.getScene().getWindow()); 
                        alert.setTitle("Delete Entry");
                        alert.setHeaderText("Delete record?");
                        alert.setContentText("Remove today's attendance for " + data.getName() + "?");

                        alert.showAndWait().ifPresent(response -> {
                            if (response == javafx.scene.control.ButtonType.OK) {
                                // Calls the new database method
                                com.attendance.DatabaseHandler.undoLastScan(data.getMatricNo());
                                // Refreshes the table
                                getTableView().setItems(com.attendance.DatabaseHandler.getDailyReport()); 
                                // 3. INSTANTLY SYNC THE CHART!
                                refreshOverview.run();
                            }
                        });
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                // If the row is empty, don't show the buttons
                setGraphic(empty ? null : pane);
            }
        };
    }
};

// Finally, apply the factory to your column
actionCol.setCellFactory(cellFactory);
        table.getColumns().addAll(nameCol, matricCol, courseCol, inCol, outCol, statusCol, actionCol);

        // Context Menu
        ContextMenu contextMenu = new ContextMenu();
        MenuItem itemPresent = new MenuItem("Mark as Present");
        itemPresent.setOnAction(e -> {
            AttendanceRow selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                DatabaseHandler.updateStudentStatus(selected.getMatricNo(), "PRESENT");
                table.setItems(DatabaseHandler.getDailyReport());
            }
        });
        MenuItem itemLate = new MenuItem("Mark as Late");
        itemLate.setOnAction(e -> {
            AttendanceRow selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                DatabaseHandler.updateStudentStatus(selected.getMatricNo(), "LATE");
                table.setItems(DatabaseHandler.getDailyReport());
            }
        });
        contextMenu.getItems().addAll(itemPresent, itemLate);
        table.setContextMenu(contextMenu);

        table.setItems(DatabaseHandler.getDailyReport());
        table.setPlaceholder(new Label("No attendance records found for today."));
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox rightPane = new VBox(10, tableHeader, tipLabel, table);
        rightPane.setPadding(new Insets(20));

        SplitPane splitPane = new SplitPane(leftPane, rightPane);
        splitPane.setDividerPositions(0.4);

        return splitPane; 
    }

    private void applyCustomColor(PieChart.Data data, String colorHex) {
        data.nodeProperty().addListener((obs, oldNode, newNode) -> {
            if (newNode != null) newNode.setStyle("-fx-pie-color: " + colorHex + ";");
        });
        if (data.getNode() != null) data.getNode().setStyle("-fx-pie-color: " + colorHex + ";");
    }

    private HBox createStatBlock(String label, int count, int total, String colorHex) {
        Label colorBox = new Label();
        colorBox.setMinSize(15, 15);
        colorBox.setStyle("-fx-background-color: " + colorHex + "; -fx-background-radius: 3;");
        double percentage = (total == 0) ? 0 : ((double) count / total) * 100;
        Label text = new Label(String.format("%s: %d (%.1f%%)", label, count, percentage));
        text.setStyle("-fx-font-size: 14px; -fx-text-fill: #555;");
        return new HBox(10, colorBox, text);
    }
}
 