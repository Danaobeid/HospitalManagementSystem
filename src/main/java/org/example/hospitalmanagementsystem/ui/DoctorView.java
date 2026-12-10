package org.example.hospitalmanagementsystem.ui;

import org.example.hospitalmanagementsystem.dao.DepartmentDao;
import org.example.hospitalmanagementsystem.dao.DoctorDao;
import org.example.hospitalmanagementsystem.model.Doctor;
import org.example.hospitalmanagementsystem.model.Option;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.security.Session;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class DoctorView extends VBox {

    private final DoctorDao dao = new DoctorDao();
    private final TableView<Doctor> table = new TableView<>();
    private final TextField search = new TextField();
    private final ComboBox<Option> findDepartment = new ComboBox<>();
    private final TextField first = new TextField();
    private final TextField last = new TextField();
    private final TextField specialization = new TextField();
    private final TextField phone = new TextField();
    private final TextField email = new TextField();
    private final ComboBox<Option> department = new ComboBox<>();
    private final Label message = new Label();

    /** The department filter may be null. */
    public DoctorView(Navigator nav, Option departmentFilter) {
        super(16);
        setPadding(new Insets(6, 0, 0, 0));

        Ui.run(() -> {
            List<Option> departments = new DepartmentDao().search("").stream()
                    .map(d -> new Option(d.id(), d.name())).toList();
            findDepartment.getItems().setAll(departments);
            department.getItems().setAll(departments);
        });
        search.setPromptText("Doctor ID, name or specialization");
        search.setPrefWidth(250);
        search.setOnAction(e -> Ui.run(this::refresh));
        findDepartment.setPromptText("Department");
        findDepartment.setPrefWidth(190);
        findDepartment.setValue(departmentFilter);
        Button find = new Button("Search");
        find.setOnAction(e -> Ui.run(this::refresh));
        Button showAll = new Button("Show all");
        showAll.getStyleClass().add("secondary");
        showAll.setOnAction(e -> {
            search.clear();
            findDepartment.setValue(null);
            Ui.run(this::refresh);
        });
        Button visits = new Button("View appointments");
        visits.getStyleClass().add("secondary");
        visits.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        visits.setOnAction(e -> {
            Doctor d = selected();
            if (d != null) {
                nav.open(Navigator.APPOINTMENTS,
                        () -> new AppointmentView(nav, null, String.valueOf(d.id())));
            }
        });
        FlowPane tools = new FlowPane(8, 8, search, findDepartment, find, showAll, visits);
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.getStyleClass().add("toolbar");

        Ui.column(table, "ID", Doctor::id);
        Ui.column(table, "Name", Doctor::fullName);
        Ui.column(table, "Specialization", Doctor::specialization);
        Ui.column(table, "Department", Doctor::departmentName);
        Ui.column(table, "Phone", Doctor::phone);
        Ui.column(table, "Email", Doctor::email);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No doctors found."));
        table.setMinHeight(150);
        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(Ui.pageHeader("Doctors", "Find doctors by name, specialization or department."),
                tools, table);
        // Only the administrator gets the editing form. The DAO checks the role again.
        if (Session.getCurrentUser().getRole() == Role.Administrator) {
            addForm();
        }
        getChildren().add(Ui.statusMessage(message));
        Ui.run(this::refresh);
    }

    private void addForm() {
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, d) -> {
            if (d != null) {
                message.setText("");
                first.setText(d.firstName());
                last.setText(d.lastName());
                specialization.setText(d.specialization());
                phone.setText(d.phone());
                email.setText(d.email());
                department.setValue(new Option(d.departmentId(), d.departmentName()));
            }
        });

        Button add = new Button("Add new");
        add.setOnAction(e -> save(() -> dao.add(first.getText(), last.getText(), specialization.getText(),
                phone.getText(), email.getText(), departmentId(department)), "Doctor added."));

        Button update = new Button("Save changes");
        update.getStyleClass().add("secondary");
        update.setOnAction(e -> {
            Doctor d = selected();
            if (d != null) {
                save(() -> dao.update(d.id(), first.getText(), last.getText(), specialization.getText(),
                        phone.getText(), email.getText(), departmentId(department)), "Doctor updated.");
            }
        });

        Button delete = new Button("Delete");
        delete.getStyleClass().add("danger");
        delete.setOnAction(e -> {
            Doctor d = selected();
            if (d != null && Ui.confirm("Delete Dr. " + d.fullName() + "? This cannot be undone.")) {
                save(() -> dao.delete(d.id()), "Doctor deleted.");
            }
        });

        Button clear = new Button("Clear form");
        clear.getStyleClass().add("ghost");
        clear.setOnAction(e -> clearForm());

        Label heading = new Label("Doctor details");
        heading.getStyleClass().add("section-title");
        department.setPrefWidth(200);
        email.setPrefWidth(220);
        FlowPane fields = new FlowPane(14, 12,
                Ui.field("First name *", first), Ui.field("Last name *", last),
                Ui.field("Specialization *", specialization), Ui.field("Department *", department),
                Ui.field("Phone", phone), Ui.field("Email", email));
        VBox card = new VBox(14, heading, fields, new FlowPane(8, 8, add, update, delete, clear));
        card.getStyleClass().add("card");
        getChildren().add(card);
    }

    private static Integer departmentId(ComboBox<Option> box) {
        return box.getValue() == null ? null : box.getValue().id();
    }

    private Doctor selected() {
        Doctor d = table.getSelectionModel().getSelectedItem();
        if (d == null) {
            message.setText("Select a doctor in the table first.");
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
        for (TextField field : List.of(first, last, specialization, phone, email)) {
            field.clear();
        }
        department.setValue(null);
    }

    private void refresh() throws Exception {
        table.getItems().setAll(dao.search(search.getText(), departmentId(findDepartment)));
    }
}
