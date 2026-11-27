package org.example.hospitalmanagementsystem.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.sql.SQLException;
import java.util.function.Function;

/** Small helpers shared by all screens. */
final class Ui {

    private Ui() {
    }

    interface Action {
        void run() throws Exception;
    }

    /** Runs an action and shows a readable message if it fails. */
    static boolean run(Action action) {
        try {
            action.run();
            return true;
        } catch (IllegalArgumentException | SecurityException e) {
            show(e.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            show("Database problem. Check that the database server is running and try again.");
        } catch (Exception e) {
            e.printStackTrace();
            show("Something went wrong: " + e.getMessage());
        }
        return false;
    }

    static boolean confirm(String question) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.YES, ButtonType.NO);
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    static <T> void column(TableView<T> table, String title, Function<T, Object> value) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> {
            Object v = value.apply(cell.getValue());
            return new SimpleStringProperty(v == null ? "" : v.toString());
        });
        table.getColumns().add(column);
    }

    private static void show(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
