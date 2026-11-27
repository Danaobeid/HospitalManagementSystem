module org.example.hospitalmanagementsystem {
    requires javafx.controls;
    requires javafx.fxml;


    opens org.example.hospitalmanagementsystem to javafx.fxml;
    exports org.example.hospitalmanagementsystem;
    requires java.sql;
}