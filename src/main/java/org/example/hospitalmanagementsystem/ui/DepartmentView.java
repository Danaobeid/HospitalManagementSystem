package org.example.hospitalmanagementsystem.ui;

import org.example.hospitalmanagementsystem.dao.DepartmentDao;
import org.example.hospitalmanagementsystem.model.Department;
import org.example.hospitalmanagementsystem.model.Option;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.security.Session;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class DepartmentView extends VBox {

    private final DepartmentDao dao = new DepartmentDao();
    private final TableView<Department> table = new TableView<>();
    private final TextField search = new TextField();
    private final TextField name = new TextField();
    private final TextField location = new TextField();
    private final TextField phone = new TextField();
    private final Label message = new Label();

    public DepartmentView(Navigator nav) {
        super(16);
        setPadding(new Insets(6, 0, 0, 0));

        search.setPromptText("Search by name or location");
        search.setPrefWidth(260);
        Button find = new Button("Search");
        find.setOnAction(e -> Ui.run(this::refresh));
        search.setOnAction(e -> Ui.run(this::refresh));
        Button showAll = new Button("Show all");
        showAll.getStyleClass().add("secondary");
        showAll.setOnAction(e -> {
            search.clear();
            Ui.run(this::refresh);
        });

        Ui.column(table, "ID", Department::id);
        Ui.column(table, "Name", Department::name);
        Ui.column(table, "Location", Department::location);
        Ui.column(table, "Phone", Department::phone);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No departments found."));
        table.setMinHeight(150);
        VBox.setVgrow(table, Priority.ALWAYS);

        Button doctors = new Button("View doctors");
        doctors.getStyleClass().add("secondary");
        doctors.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        doctors.setOnAction(e -> {
            Department d = selected();
            if (d != null) {
                nav.open(Navigator.DOCTORS, () -> new DoctorView(nav, new Option(d.id(), d.name())));
            }
        });
        HBox tools = new HBox(8, search, find, showAll, doctors);
        tools.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        tools.getStyleClass().add("toolbar");
        getChildren().addAll(Ui.pageHeader("Departments", "Wards and units, where to find them and how to reach them."),
                tools, table);

        // Only the administrator gets the editing form. The DAO checks the role again.
        if (Session.getCurrentUser().getRole() == Role.Administrator) {
            addForm();
        }
        getChildren().add(Ui.statusMessage(message));
        Ui.run(this::refresh);
    }

    private void addForm() {
        name.setPromptText("Name *");
        location.setPromptText("Location");
        phone.setPromptText("Phone");

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, d) -> {
            if (d != null) {
                name.setText(d.name());
                location.setText(d.location());
                phone.setText(d.phone());
            }
        });

        Button add = new Button("Add new");
        add.setOnAction(e -> save(() -> dao.add(name.getText(), location.getText(), phone.getText()),
                "Department added."));

        Button update = new Button("Save changes");
        update.getStyleClass().add("secondary");
        update.setOnAction(e -> {
            Department d = selected();
            if (d != null) {
                save(() -> dao.update(d.id(), name.getText(), location.getText(), phone.getText()),
                        "Department updated.");
            }
        });

        Button delete = new Button("Delete");
        delete.getStyleClass().add("danger");
        delete.setOnAction(e -> {
            Department d = selected();
            if (d != null && Ui.confirm("Delete the department \"" + d.name() + "\"?")) {
                save(() -> dao.delete(d.id()), "Department deleted.");
            }
        });

        Button clear = new Button("Clear form");
        clear.getStyleClass().add("ghost");
        clear.setOnAction(e -> clearForm());

        Label heading = new Label("Department details");
        heading.getStyleClass().add("section-title");
        HBox fields = new HBox(14, Ui.field("Name *", name), Ui.field("Location", location), Ui.field("Phone", phone));
        fields.getChildren().forEach(f -> HBox.setHgrow(f, Priority.ALWAYS));
        FlowPane buttons = new FlowPane(8, 8, add, update, delete, clear);
        VBox card = new VBox(14, heading, fields, buttons);
        card.getStyleClass().add("card");
        getChildren().add(card);
    }

    private Department selected() {
        Department d = table.getSelectionModel().getSelectedItem();
        if (d == null) {
            message.setText("Select a department in the table first.");
        }
        return d;
    }

    /** The form is cleared only on success, so input is kept after an error. */
    private void save(Ui.Action action, String success) {
        message.setText("");
        if (Ui.run(action)) {
            clearForm();
            Ui.run(this::refresh);
            message.setText(success);
        }
    }

    private void clearForm() {
        table.getSelectionModel().clearSelection();
        name.clear();
        location.clear();
        phone.clear();
    }

    private void refresh() throws Exception {
        table.getItems().setAll(dao.search(search.getText()));
    }
}
