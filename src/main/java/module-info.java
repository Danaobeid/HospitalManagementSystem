module org.example.hospitalmanagementsystem {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires jbcrypt;

    opens org.example.hospitalmanagementsystem to javafx.fxml;
    opens org.example.hospitalmanagementsystem.model to javafx.base;

    exports org.example.hospitalmanagementsystem;
}