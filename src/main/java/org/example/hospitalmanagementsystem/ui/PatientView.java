package org.example.hospitalmanagementsystem.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.example.hospitalmanagementsystem.model.Patient;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.security.Session;
import org.example.hospitalmanagementsystem.service.PatientService;

import java.util.function.Function;

public class PatientView extends BorderPane {

    private final PatientService service = new PatientService();
    private final Role role = Session.getCurrentUser().getRole();
    private final boolean isDoctor = role == Role.Doctor;
    private final TableView<Patient> table = new TableView<>();
    private final TextField search = new TextField();
    private final TextField first = new TextField(), last = new TextField(),
            phone = new TextField(), email = new TextField(), address = new TextField();
    private final DatePicker dob = new DatePicker();
    private final ComboBox<String> gender = new ComboBox<>(
            FXCollections.observableArrayList(PatientService.GENDERS));
    private final ComboBox<String> blood = new ComboBox<>(
            FXCollections.observableArrayList(PatientService.BLOOD_TYPES));

    public PatientView() {
        setPadding(new Insets(12));
        buildTable();
        setTop(buildSearchBar());
        setCenter(table);
        setRight(buildForm());
        refresh();
    }

    private HBox buildSearchBar() {
        search.setPromptText("Search by patient ID or name");
        Button go = new Button("Search");
        Button all = new Button("Show all");
        go.setOnAction(e -> refresh());
        search.setOnAction(e -> refresh());
        all.setOnAction(e -> { search.clear(); refresh(); });
        HBox box = new HBox(8, new Label("Patients"), search, go, all);
        box.setPadding(new Insets(0, 0, 10, 0));
        return box;
    }

    @SuppressWarnings("unchecked")
    private void buildTable() {
        table.getColumns().addAll(
                col("ID", p -> String.valueOf(p.patientId())),
                col("Name", Patient::fullName),
                col("Date of birth", p -> String.valueOf(p.dateOfBirth())),
                col("Gender", Patient::gender),
                col("Blood", p -> nz(p.bloodType())));
        if (!isDoctor) {
            table.getColumns().addAll(
                    col("Phone", p -> nz(p.phone())),
                    col("Email", p -> nz(p.email())));
        }
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, p) -> fill(p));
    }

    private VBox buildForm() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(0, 0, 0, 14));
        box.setPrefWidth(290);
        gender.setMaxWidth(Double.MAX_VALUE);
        blood.setMaxWidth(Double.MAX_VALUE);
        box.getChildren().addAll(
                new Label("First name *"), first, new Label("Last name *"), last,
                new Label("Date of birth *"), dob, new Label("Gender *"), gender,
                new Label("Blood type"), blood);
        if (!isDoctor) {
            box.getChildren().addAll(
                    new Label("Phone"), phone, new Label("Email"), email,
                    new Label("Address"), address);
        }

        boolean canEdit = role == Role.Administrator || role == Role.Receptionist;
        if (canEdit) {
            Button add = new Button("Add"), upd = new Button("Update"), clr = new Button("Clear");
            add.setOnAction(e -> save(true));
            upd.setOnAction(e -> save(false));
            clr.setOnAction(e -> { table.getSelectionModel().clearSelection(); fill(null); });
            HBox row = new HBox(6, add, upd, clr);
            if (role == Role.Administrator) {
                Button del = new Button("Delete");
                del.setOnAction(e -> delete());
                row.getChildren().add(del);
            }
            box.getChildren().add(row);
        } else {
            for (TextField f : new TextField[]{first, last, phone, email, address}) f.setEditable(false);
            dob.setDisable(true);
            gender.setDisable(true);
            blood.setDisable(true);
            box.getChildren().add(new Label("View only."));
        }
        return box;
    }

    private void save(boolean isNew) {
        try {
            Patient sel = table.getSelectionModel().getSelectedItem();
            if (!isNew && sel == null) { info("Select a patient from the table first."); return; }
            Patient p = new Patient(isNew ? 0 : sel.patientId(), first.getText(), last.getText(),
                    dob.getValue(), gender.getValue(), phone.getText(), email.getText(),
                    address.getText(), blood.getValue());
            if (isNew) service.add(p); else service.update(p);
            info(isNew ? "Patient added successfully." : "Patient updated successfully.");
            table.getSelectionModel().clearSelection();
            fill(null);
            refresh();
        } catch (IllegalArgumentException | SecurityException e) {
            error(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            error("Database error. Please check the connection and try again.");
        }
    }

    private void delete() {
        Patient sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) { info("Select a patient from the table first."); return; }
        Alert ask = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete patient " + sel.fullName() + "? This cannot be undone.",
                ButtonType.YES, ButtonType.NO);
        ask.setHeaderText("Confirm delete");
        if (ask.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        try {
            service.delete(sel.patientId());
            info("Patient deleted.");
            table.getSelectionModel().clearSelection();
            fill(null);
            refresh();
        } catch (IllegalArgumentException | SecurityException e) {
            error(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            error("Database error. Please check the connection and try again.");
        }
    }

    private void refresh() {
        try {
            table.setItems(FXCollections.observableArrayList(service.search(search.getText())));
        } catch (SecurityException e) {
            error(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            error("Could not load patients. Please check the database connection.");
        }
    }

    private void fill(Patient p) {
        first.setText(p == null ? "" : p.firstName());
        last.setText(p == null ? "" : p.lastName());
        dob.setValue(p == null ? null : p.dateOfBirth());
        gender.setValue(p == null ? null : p.gender());
        blood.setValue(p == null ? null : p.bloodType());
        phone.setText(p == null ? "" : nz(p.phone()));
        email.setText(p == null ? "" : nz(p.email()));
        address.setText(p == null ? "" : nz(p.address()));
    }

    private TableColumn<Patient, String> col(String title, Function<Patient, String> f) {
        TableColumn<Patient, String> c = new TableColumn<>(title);
        c.setCellValueFactory(x -> new SimpleStringProperty(f.apply(x.getValue())));
        return c;
    }

    private String nz(String s) { return s == null ? "" : s; }

    private void info(String m) { new Alert(Alert.AlertType.INFORMATION, m).showAndWait(); }

    private void error(String m) { new Alert(Alert.AlertType.ERROR, m).showAndWait(); }
}