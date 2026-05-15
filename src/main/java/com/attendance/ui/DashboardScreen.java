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

        Map<String, Integer> stats = DatabaseHandler.getAttendanceStats();
        int presentCount = stats.getOrDefault("PRESENT", 0);
        int lateCount = stats.getOrDefault("LATE", 0);
        int checkoutCount = stats.getOrDefault("CHECK-OUT", 0);
        int total = presentCount + lateCount + checkoutCount; 
        if (total == 0) total = 1;

        PieChart.Data sliceEarly = new PieChart.Data("Early", presentCount);
        PieChart.Data sliceLate = new PieChart.Data("Late", lateCount);
        PieChart.Data sliceOut = new PieChart.Data("Checked Out", checkoutCount);

        ObservableList<PieChart.Data> chartData = javafx.collections.FXCollections.observableArrayList(sliceEarly, sliceLate, sliceOut);
        PieChart chart = new PieChart(chartData);
        chart.setLabelsVisible(false); 
        chart.setLegendVisible(false);

        applyCustomColor(sliceEarly, "#2ecc71");
        applyCustomColor(sliceLate, "#e74c3c");
        applyCustomColor(sliceOut, "#f39c12");

        VBox legendBox = new VBox(10);
        legendBox.getChildren().addAll(
            createStatBlock("Early Students", presentCount, total, "#2ecc71"),
            createStatBlock("Late Students", lateCount, total, "#e74c3c"),
            createStatBlock("Checked Out", checkoutCount, total, "#f39c12")
        );
        legendBox.setAlignment(Pos.CENTER);

        HBox chartContainer = new HBox(20, chart, legendBox); 
        chartContainer.setAlignment(Pos.CENTER);
        
        Button backBtn = new Button("← Back to Admin");
        backBtn.getStyleClass().add("btn-neutral");
        
        // CORRECTED: Uses the Parent variable 'previousView'
        backBtn.setOnAction(e -> UIHelper.changeScene(stage, previousView));
        
        VBox leftPane = new VBox(20, chartHeader, chartContainer, backBtn);
        leftPane.setPadding(new Insets(30));
        leftPane.setAlignment(Pos.TOP_CENTER);
        leftPane.setStyle("-fx-background-color: #f4f7f6;");

        // --- RIGHT PANE (Table) ---
        Label tableHeader = new Label("Student Activity Log");
        tableHeader.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #34495e;");

        Label tipLabel = new Label("💡 Tip: Double-click a student row to view full profile.");
        tipLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #7f8c8d; -fx-font-style: italic;");

        TableView<AttendanceRow> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        TableColumn<AttendanceRow, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        
        TableColumn<AttendanceRow, String> matricCol = new TableColumn<>("Matric No");
        matricCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getMatricNo()));

        TableColumn<AttendanceRow, String> courseCol = new TableColumn<>("Course");
        courseCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCourseCode()));
        
        TableColumn<AttendanceRow, String> inCol = new TableColumn<>("Time In");
        inCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTimeIn()));
        
        TableColumn<AttendanceRow, String> outCol = new TableColumn<>("Time Out");
        outCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTimeOut()));
        
        TableColumn<AttendanceRow, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStatus()));

        TableColumn<AttendanceRow, Void> actionCol = new TableColumn<>("Actions");

        javafx.util.Callback<TableColumn<AttendanceRow, Void>, TableCell<AttendanceRow, Void>> cellFactory = new javafx.util.Callback<>() {
            @Override
            public TableCell<AttendanceRow, Void> call(final TableColumn<AttendanceRow, Void> param) {
    return new TableCell<>() {
        private final Button btnView = new Button("View");
        private final Button btnDelete = new Button("Delete");
        private final HBox pane = new HBox(10, btnView, btnDelete);

        // --- THE MAGIC INITIALIZATION BLOCK STARTS HERE ---
        { 
            pane.setAlignment(Pos.CENTER);

            // --- VIEW BUTTON ---
            btnView.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-size: 10px; -fx-cursor: hand;");
            btnView.setOnAction(event -> {
    AttendanceRow data = getTableRow().getItem();
    if (data != null) {
        System.out.println("Viewing: " + data.getName());
        
        // Let your ProfileModal class handle the heavy lifting!
        ProfileModal.show(data); 
    }
});

            // --- DELETE BUTTON ---
            btnDelete.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 10px; -fx-cursor: hand;");
            btnDelete.setOnAction(event -> {
                AttendanceRow data = getTableRow().getItem();
                if (data != null) {
                    Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                    
                    // Force the alert to pop up IN FRONT of your current window
                    alert.initOwner(btnDelete.getScene().getWindow()); 
                    
                    alert.setTitle("Delete Entry");
                    alert.setHeaderText("Delete record?");
                    alert.setContentText("Remove entry for " + data.getName() + "?");

                    alert.showAndWait().ifPresent(response -> {
                        if (response == ButtonType.OK) {
                            DatabaseHandler.deleteRecord(data.getId());
                            getTableView().setItems(DatabaseHandler.getDailyReport()); 
                        }
                    });
                }
            });
        } 
        // --- THE MAGIC INITIALIZATION BLOCK ENDS HERE ---

        @Override
        public void updateItem(Void item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                setGraphic(null);
            } else {
                setGraphic(pane);
            }
        }
    };
}
        };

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