module com.attendance {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;          // <--- Fixes "java.sql is not visible"
    requires org.xerial.sqlitejdbc; // <--- Allows the SQLite driver to work

    exports com.attendance;
    exports com.attendance.hardware; // Allows your MockScanner to be seen
}