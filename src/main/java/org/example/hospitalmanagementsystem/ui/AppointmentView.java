package org.example.hospitalmanagementsystem.ui;

import org.example.hospitalmanagementsystem.dao.AppointmentDao;
import org.example.hospitalmanagementsystem.model.Appointment;
import org.example.hospitalmanagementsystem.model.AppointmentStatus;
import org.example.hospitalmanagementsystem.model.Option;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.security.Session;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class AppointmentView extends VBox {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final AppointmentDao dao = new AppointmentDao();
    private final Role role = Session.getCurrentUser().getRole();
    private final TableView<Appointment> table = new TableView<>();
    private final Label message = new Label();

    private final TextField findPatient = new TextField();
    private final TextField findDoctor = new TextField();
    private final DatePicker findDate = new DatePicker();
    private final ComboBox<AppointmentStatus> findStatus = new ComboBox<>();

    private final ComboBox<Option> patient = new ComboBox<>();
    private final ComboBox<Option> doctor = new ComboBox<>();
    private final DatePicker date = new DatePicker();
    private final TextField time = new TextField();
    private final TextField reason = new TextField();
    private final ComboBox<AppointmentStatus> status = new ComboBox<>();

    /** The filters may be null; they take an ID or a name. */
    public AppointmentView(Navigator nav, String patientFilter, String doctorFilter) {
        super(16);
        setPadding(new Insets(6, 0, 0, 0));

        findPatient.setPromptText("Patient name or ID");
        findDoctor.setPromptText("Doctor name or ID");
        findPatient.setText(patientFilter == null ? "" : patientFilter);
        findDoctor.setText(doctorFilter == null ? "" : doctorFilter);
        findPatient.setOnAction(e -> Ui.run(this::refresh));
        findDoctor.setOnAction(e -> Ui.run(this::refresh));
        Ui.dates(findDate).setPromptText("Date");
        findDate.setEditable(false);
        findStatus.setPromptText("Status");
        findStatus.getItems().setAll(AppointmentStatus.values());

        Button find = new Button("Search");
        find.setOnAction(e -> Ui.run(this::refresh));
        Button showAll = new Button("Show all");
        showAll.getStyleClass().add("secondary");
        showAll.setOnAction(e -> {
            findPatient.clear();
            findDoctor.clear();
            findDate.setValue(null);
            findStatus.setValue(null);
            Ui.run(this::refresh);
        });

        FlowPane filters = new FlowPane(8, 8, findPatient);
        if (role != Role.Doctor) {
            filters.getChildren().add(findDoctor);
        }
        filters.getChildren().addAll(findDate, findStatus, find, showAll);
        if (nav.canOpen(Navigator.RECORDS)) {
            Button record = new Button("Medical record");
            record.getStyleClass().add("secondary");
            record.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
            record.setOnAction(e -> openRecord(nav));
            filters.getChildren().add(record);
        }
        filters.getStyleClass().add("toolbar");
        filters.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Ui.column(table, "ID", Appointment::id);
        Ui.column(table, "Patient", a -> a.patientName() + " (#" + a.patientId() + ")");
        Ui.column(table, "Doctor", a -> a.doctorName() + " (#" + a.doctorId() + ")");
        Ui.column(table, "Date and time", a -> a.dateTime().format(DATE_TIME));
        Ui.column(table, "Reason", Appointment::reason);
        Ui.badges(Ui.column(table, "Status", Appointment::status));
        Ui.badges(Ui.column(table, "Medical record", a -> a.hasRecord() ? "Yes" : "No"));
        table.setPlaceholder(new Label("No appointments found."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setMinHeight(150);
        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(Ui.pageHeader("Appointments", role == Role.Doctor
                        ? "Your visits. Select one to open or write its medical record."
                        : "Book, reschedule and track patient visits."),
                filters, table);
        if (role != Role.Doctor) {
            addForm();
        }
        getChildren().add(Ui.statusMessage(message));
        Ui.run(this::refresh);
    }

    /** Opens the appointment's medical record; a doctor can start a new one when there is none yet. */
    private void openRecord(Navigator nav) {
        Appointment a = selected();
        if (a == null) {
            return;
        }
        if (!a.hasRecord() && role != Role.Doctor) {
            message.setText("This appointment has no medical record yet. Only its doctor can write one.");
            return;
        }
        if (!a.hasRecord() && a.status() == AppointmentStatus.Cancelled) {
            message.setText("This appointment is cancelled, so it cannot have a medical record.");
            return;
        }
        if (!a.hasRecord() && a.dateTime().isAfter(LocalDateTime.now())) {
            message.setText("You can write this record after the appointment, from "
                    + a.dateTime().format(DATE_TIME) + ".");
            return;
        }
        nav.open(Navigator.RECORDS, () -> new MedicalRecordView(nav, null, a));
    }

    private void addForm() {
        patient.setPromptText("Patient *");
        doctor.setPromptText("Doctor *");
        Ui.dates(date).setPromptText("Date *");
        date.setEditable(false);
        time.setPromptText("Time * (HH:mm)");
        reason.setPromptText("Reason");
        status.setPromptText("Status (for changes)");
        status.getItems().setAll(AppointmentStatus.values());
        Ui.run(() -> {
            patient.getItems().setAll(dao.patients());
            doctor.getItems().setAll(dao.doctors());
        });

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, a) -> {
            if (a != null) {
                patient.setValue(new Option(a.patientId(), a.patientName()));
                doctor.setValue(new Option(a.doctorId(), a.doctorName()));
                date.setValue(a.dateTime().toLocalDate());
                time.setText(a.dateTime().toLocalTime().format(TIME));
                reason.setText(a.reason());
                status.setValue(a.status());
            }
        });

        Button create = new Button("Create new");
        create.setOnAction(e -> save(() -> dao.create(id(patient), id(doctor), dateTime(), reason.getText()),
                "Appointment created."));

        Button update = new Button("Save changes");
        update.getStyleClass().add("secondary");
        update.setOnAction(e -> {
            Appointment a = selected();
            if (a != null) {
                save(() -> dao.update(a.id(), id(patient), id(doctor), dateTime(), reason.getText(),
                        status.getValue()), "Appointment updated.");
            }
        });

        Button clear = new Button("Clear form");
        clear.getStyleClass().add("ghost");
        clear.setOnAction(e -> clearForm());

        FlowPane buttons = new FlowPane(8, 8, create, update, clear);
        if (role == Role.Administrator) {
            Button delete = new Button("Delete");
            delete.getStyleClass().add("danger");
            delete.setOnAction(e -> {
                Appointment a = selected();
                if (a != null && Ui.confirm("Delete appointment #" + a.id() + "?")) {
                    save(() -> dao.delete(a.id()), "Appointment deleted.");
                }
            });
            buttons.getChildren().add(delete);
        }
        Label heading = new Label("Appointment details");
        heading.getStyleClass().add("section-title");
        patient.setPrefWidth(200);
        doctor.setPrefWidth(200);
        reason.setPrefWidth(220);
        FlowPane fields = new FlowPane(14, 12,
                Ui.field("Patient *", patient), Ui.field("Doctor *", doctor), Ui.field("Date *", date),
                Ui.field("Time *", time), Ui.field("Reason", reason), Ui.field("Status (when editing)", status));
        VBox card = new VBox(14, heading, fields, buttons);
        card.getStyleClass().add("card");
        getChildren().add(card);
    }

    private static Integer id(ComboBox<Option> box) {
        return box.getValue() == null ? null : box.getValue().id();
    }

    private LocalDateTime dateTime() {
        if (date.getValue() == null || time.getText() == null || time.getText().isBlank()) {
            throw new IllegalArgumentException("Date and time are required.");
        }
        try {
            return date.getValue().atTime(LocalTime.parse(time.getText().trim(), TIME));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Write the time as HH:mm, for example 09:30.");
        }
    }

    private Appointment selected() {
        Appointment a = table.getSelectionModel().getSelectedItem();
        if (a == null) {
            message.setText("Select an appointment in the table first.");
        }
        return a;
    }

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
        patient.setValue(null);
        doctor.setValue(null);
        date.setValue(null);
        time.clear();
        reason.clear();
        status.setValue(null);
    }

    private void refresh() throws Exception {
        table.getItems().setAll(dao.search(findPatient.getText(), findDoctor.getText(),
                findDate.getValue(), findStatus.getValue()));
    }
}
