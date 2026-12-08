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

import java.net.URL;
import java.util.function.Function;

public class PatientView extends BorderPane {

    private static final String CSS = "/org/example/hospitalmanagementsystem/styles.css";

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
        setPadding(new Insets(0));
        URL css = getClass().getResource(CSS);
        if (css != null) getStylesheets().add(css.toExternalForm());
        buildTable();
        setTop(buildSearchBar());
        setCenter(table);
        setRight(scrollable(buildForm()));
        refresh();
    }

    private HBox buildSearchBar() {
        search.setPromptText("Search by patient ID or name");
        search.setPrefWidth(280);
        VBox title = Ui.pageHeader("Patients", "Search, add and update patient records.");
        Button go = new Button("Search");
        Button all = new Button("Show all");
        all.getStyleClass().add("secondary");
        go.setOnAction(e -> refresh());
        search.setOnAction(e -> refresh());
        all.setOnAction(e -> { search.clear(); refresh(); });
        HBox tools = new HBox(8, search, go, all);
        tools.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        tools.getStyleClass().add("toolbar");
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox box = new HBox(16, title, grow, tools);
        box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        box.setPadding(new Insets(6, 0, 16, 0));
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
        table.setPlaceholder(new Label("No patients found."));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, p) -> fill(p));
    }

    private VBox buildForm() {
        VBox box = new VBox(12);
        box.getStyleClass().add("card");
        box.setPrefWidth(310);
        gender.setMaxWidth(Double.MAX_VALUE);
        blood.setMaxWidth(Double.MAX_VALUE);
        dob.setMaxWidth(Double.MAX_VALUE);
        Label heading = new Label("Patient details");
        heading.getStyleClass().add("section-title");
        box.getChildren().addAll(heading,
                Ui.field("First name *", first), Ui.field("Last name *", last),
                Ui.field("Date of birth *", dob), Ui.field("Gender *", gender),
                Ui.field("Blood type", blood));
        if (!isDoctor) {
            box.getChildren().addAll(
                    Ui.field("Phone", phone), Ui.field("Email", email),
                    Ui.field("Address", address));
        }

        boolean canEdit = role == Role.Administrator || role == Role.Receptionist;
        if (canEdit) {
            Button add = new Button("Add"), upd = new Button("Update"), clr = new Button("Clear");
            upd.getStyleClass().add("secondary");
            clr.getStyleClass().add("ghost");
            add.setOnAction(e -> save(true));
            upd.setOnAction(e -> save(false));
            clr.setOnAction(e -> { table.getSelectionModel().clearSelection(); fill(null); });
            FlowPane row = new FlowPane(8, 8, add, upd, clr);
            VBox.setMargin(row, new Insets(6, 0, 0, 0));
            if (role == Role.Administrator) {
                Button del = new Button("Delete");
                del.getStyleClass().add("danger");
                del.setOnAction(e -> delete());
                row.getChildren().add(del);
            }
            box.getChildren().add(row);
        } else {
            for (TextField f : new TextField[]{first, last, phone, email, address}) f.setEditable(false);
            dob.setDisable(true);
            gender.setDisable(true);
            blood.setDisable(true);
            Label view = new Label("View only.");
            view.getStyleClass().add("muted");
            box.getChildren().add(view);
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
        Alert ask = styled(new Alert(Alert.AlertType.CONFIRMATION,
                "Delete patient " + sel.fullName() + "? This cannot be undone.",
                ButtonType.YES, ButtonType.NO));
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

    /** Lets the long form scroll on short windows; the padding leaves room for the card shadow. */
    private ScrollPane scrollable(VBox form) {
        StackPane room = new StackPane(form);
        room.setPadding(new Insets(2, 14, 30, 14));
        ScrollPane scroll = new ScrollPane(room);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("form-scroll");
        scroll.setMinWidth(form.getPrefWidth() + 30);
        BorderPane.setMargin(scroll, new Insets(-2, -14, 0, 4));
        return scroll;
    }

    private Alert styled(Alert a) {
        URL css = getClass().getResource(CSS);
        if (css != null) a.getDialogPane().getStylesheets().add(css.toExternalForm());
        return a;
    }

    private String nz(String s) { return s == null ? "" : s; }

    private void info(String m) { styled(new Alert(Alert.AlertType.INFORMATION, m)).showAndWait(); }

    private void error(String m) { styled(new Alert(Alert.AlertType.ERROR, m)).showAndWait(); }
}