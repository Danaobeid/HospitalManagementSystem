package org.example.hospitalmanagementsystem.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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

    static <T> TableColumn<T, String> column(TableView<T> table, String title, Function<T, Object> value) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> {
            Object v = value.apply(cell.getValue());
            return new SimpleStringProperty(v == null ? "" : v.toString());
        });
        column.setCellFactory(c -> new TextCell<>());
        if (title.equals("ID")) {
            column.setMaxWidth(70); // leaves the room to names and dates
        }
        table.getColumns().add(column);
        return column;
    }

    /** A one-line cell that shows its full text in a tooltip, because long text is cut off. */
    private static final class TextCell<T> extends TableCell<T, String> {
        private final Tooltip tooltip = new Tooltip();

        TextCell() {
            tooltip.setWrapText(true);
            tooltip.setMaxWidth(420);
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            boolean blank = empty || item == null || item.isBlank();
            setText(blank ? null : item.replaceAll("\\s+", " "));
            tooltip.setText(blank ? "" : item);
            setTooltip(blank ? null : tooltip);
        }
    }

    /** Shows and reads dates as yyyy-MM-dd everywhere. Text that is not a date empties the field. */
    static DatePicker dates(DatePicker picker) {
        picker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : date.toString();
            }

            @Override
            public LocalDate fromString(String text) {
                try {
                    return text == null || text.isBlank() ? null : LocalDate.parse(text.trim());
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
        return picker;
    }

    /** Shows a column's text as a coloured pill, e.g. "Completed" gets the CSS class badge-completed. */
    static <T> TableColumn<T, String> badges(TableColumn<T, String> column) {
        column.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null || item.isBlank()) {
                    setGraphic(null);
                    return;
                }
                badge.setText(item);
                badge.getStyleClass().setAll("label", "badge",
                        "badge-" + item.trim().toLowerCase().replaceAll("\\s+", "-"));
                setGraphic(badge);
            }
        });
        return column;
    }

    /** Page title with a short muted subtitle underneath. */
    static VBox pageHeader(String title, String subtitle) {
        Label heading = new Label(title);
        heading.getStyleClass().addAll("title", "page-title");
        Label sub = new Label(subtitle);
        sub.getStyleClass().add("page-subtitle");
        VBox box = new VBox(2, heading, sub);
        box.getStyleClass().add("page-header");
        return box;
    }

    /** A small label above a form control, as in the reference design. */
    static VBox field(String label, Node control) {
        Label caption = new Label(label);
        caption.getStyleClass().add("field-label");
        caption.setLabelFor(control);
        return new VBox(5, caption, control);
    }

    /**
     * A form beside a table. Long forms scroll, but the buttons (null for none) always stay in view.
     * The padding leaves room for the card shadow.
     */
    static Region sidePanel(VBox form, Node buttons, double width) {
        form.setPadding(new Insets(0, 12, 0, 0));
        ScrollPane scroll = new ScrollPane(form);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinHeight(120);
        VBox card = new VBox(14, scroll);
        card.getStyleClass().add("card");
        if (buttons != null) {
            card.getChildren().add(buttons);
        }
        StackPane room = new StackPane(card);
        room.setPadding(new Insets(2, 14, 30, 14));
        room.setMinWidth(width + 30);
        room.setPrefWidth(width + 30);
        StackPane.setAlignment(card, Pos.TOP_CENTER);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        return room;
    }

    /** Styles a message label as a pill that only takes up space when it has text. */
    static Label statusMessage(Label message) {
        message.getStyleClass().add("status-message");
        message.visibleProperty().bind(message.textProperty().isNotEmpty());
        message.managedProperty().bind(message.visibleProperty());
        return message;
    }

    private static void show(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
