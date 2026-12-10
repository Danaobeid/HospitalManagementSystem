package org.example.hospitalmanagementsystem.ui;

import org.example.hospitalmanagementsystem.dao.MedicalRecordDao;
import org.example.hospitalmanagementsystem.model.Appointment;
import org.example.hospitalmanagementsystem.model.MedicalRecord;
import org.example.hospitalmanagementsystem.model.Option;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.model.User;
import org.example.hospitalmanagementsystem.security.Session;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

public class MedicalRecordView extends BorderPane {

    private final MedicalRecordDao dao = new MedicalRecordDao();
    private final User user = Session.getCurrentUser();
    private final TableView<MedicalRecord> table = new TableView<>();
    private final TextField findPatient = new TextField();
    private final TextField findDoctor = new TextField();
    private final TextField findAppointment = new TextField();

    private final Label heading = new Label();
    private final ComboBox<Option> appointment = new ComboBox<>();
    private final DatePicker date = new DatePicker();
    private final TextArea symptoms = area();
    private final TextArea diagnosis = area();
    private final TextArea treatment = area();
    private final TextArea notes = area();
    private final Button create = new Button("Create record");
    private final Button update = new Button("Save changes");
    private final Button delete = new Button("Delete");
    private final Label message = new Label();

    /**
     * Both arguments may be null.
     * patientFilter: patient ID or name to show the history of.
     * start: appointment whose record should be opened, or created when it has none.
     */
    public MedicalRecordView(Navigator nav, String patientFilter, Appointment start) {
        findPatient.setPromptText("Patient name or ID");
        findDoctor.setPromptText("Doctor name or ID");
        findAppointment.setPromptText("Appointment ID");
        findAppointment.setPrefWidth(130);
        findPatient.setText(patientFilter == null ? "" : patientFilter);
        Button find = new Button("Search");
        find.setOnAction(e -> Ui.run(this::refresh));
        for (TextField field : List.of(findPatient, findDoctor, findAppointment)) {
            field.setOnAction(e -> Ui.run(this::refresh));
        }
        Button showAll = new Button("Show all");
        showAll.getStyleClass().add("secondary");
        showAll.setOnAction(e -> {
            findPatient.clear();
            findDoctor.clear();
            findAppointment.clear();
            Ui.run(this::refresh);
        });
        FlowPane tools = new FlowPane(8, 8, findPatient, findDoctor, findAppointment, find, showAll);
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.getStyleClass().add("toolbar");
        VBox top = new VBox(16, Ui.pageHeader("Medical records", "Patient history, diagnoses and treatments."), tools);
        top.setPadding(new Insets(6, 0, 16, 0));
        setTop(top);

        Ui.column(table, "ID", MedicalRecord::id).setMaxWidth(50);
        Ui.column(table, "Date", MedicalRecord::date).setMinWidth(100);
        Ui.column(table, "Patient", r -> r.patientName() + " (#" + r.patientId() + ")");
        Ui.column(table, "Doctor", r -> r.doctorName() + " (#" + r.doctorId() + ")");
        Ui.column(table, "Appt.", r -> "#" + r.appointmentId()).setMaxWidth(65);
        Ui.column(table, "Diagnosis", MedicalRecord::diagnosis);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No medical records found."));
        table.setMinHeight(150);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, r) -> show(r));
        setCenter(table);

        setRight(Ui.sidePanel(buildForm(), 330));
        BorderPane.setMargin(getRight(), new Insets(-2, -14, 0, 4));

        if (start != null && start.hasRecord()) {
            findAppointment.setText(String.valueOf(start.id()));
        }
        Ui.run(this::refresh);
        show(null);
        if (start != null && start.hasRecord()) {
            table.getSelectionModel().selectFirst();
        } else if (start != null) {
            appointment.getItems().stream().filter(o -> o.id() == start.id()).findFirst()
                    .ifPresent(appointment::setValue);
        }
    }

    private VBox buildForm() {
        heading.getStyleClass().add("section-title");
        heading.setWrapText(true);
        appointment.setPromptText("Choose an appointment");
        appointment.setMaxWidth(Double.MAX_VALUE);
        appointment.setPrefWidth(280);
        date.setMaxWidth(Double.MAX_VALUE);
        Ui.dates(date).setEditable(false);

        create.setOnAction(e -> save(() -> dao.create(
                appointment.getValue() == null ? null : appointment.getValue().id(), date.getValue(),
                symptoms.getText(), diagnosis.getText(), treatment.getText(), notes.getText()),
                "Medical record created. The appointment is now Completed."));
        update.getStyleClass().add("secondary");
        update.setOnAction(e -> {
            MedicalRecord r = table.getSelectionModel().getSelectedItem();
            if (r != null) {
                save(() -> dao.update(r.id(), date.getValue(), symptoms.getText(), diagnosis.getText(),
                        treatment.getText(), notes.getText()), "Medical record updated.");
            }
        });
        Button clear = new Button("New / clear");
        clear.getStyleClass().add("ghost");
        clear.setOnAction(e -> {
            message.setText("");
            clearForm();
        });
        FlowPane buttons = new FlowPane(8, 8, create, update, clear);
        if (user.getRole() == Role.Administrator) {
            delete.getStyleClass().add("danger");
            delete.setOnAction(e -> {
                MedicalRecord r = table.getSelectionModel().getSelectedItem();
                if (r != null && Ui.confirm("Delete medical record #" + r.id() + " of " + r.patientName()
                        + "? This cannot be undone.")) {
                    save(() -> dao.delete(r.id()), "Medical record deleted.");
                }
            });
            buttons.getChildren().add(delete);
        }
        message.setWrapText(true);
        return new VBox(12, heading, Ui.statusMessage(message),
                Ui.field("Appointment *", appointment), Ui.field("Record date *", date),
                Ui.field("Symptoms *", symptoms), Ui.field("Diagnosis *", diagnosis),
                Ui.field("Treatment", treatment), Ui.field("Notes", notes), buttons);
    }

    /** Shows a record in the form, or an empty form for a new record when r is null. */
    private void show(MedicalRecord r) {

        boolean canEdit = user.getRole() == Role.Doctor
                && user.getDoctorId() != null
                && (r == null ||
                Integer.valueOf(r.doctorId()).equals(user.getDoctorId()));

        if (r == null) {
            heading.setText(canEdit
                    ? "New medical record"
                    : "Select a medical record");
        } else {
            message.setText("");
            heading.setText("Record #" + r.id()
                    + (canEdit ? "" : " (View only)"));
        }

        appointment.setDisable(r != null || !canEdit);

        appointment.setValue(r == null ? null : new Option(
                r.appointmentId(),
                MedicalRecordDao.label(
                        r.patientName(),
                        r.appointmentDate(),
                        r.doctorName()
                )));

        date.setValue(r == null ? LocalDate.now() : r.date());
        date.setDisable(!canEdit);

        symptoms.setText(r == null ? "" : r.symptoms());
        diagnosis.setText(r == null ? "" : r.diagnosis());
        treatment.setText(r == null ? "" : r.treatment());
        notes.setText(r == null ? "" : r.notes());

        for (TextArea area : List.of(
                symptoms, diagnosis, treatment, notes)) {

            area.setEditable(canEdit);
        }

        create.setDisable(r != null || !canEdit);
        update.setDisable(r == null || !canEdit);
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
        show(null);
    }

    private void refresh() throws Exception {
        table.getItems().setAll(dao.search(findPatient.getText(), findDoctor.getText(), findAppointment.getText()));
        Option chosen = appointment.getValue();
        appointment.getItems().setAll(dao.appointmentsWithoutRecord());
        appointment.setValue(chosen);
    }

    private static TextArea area() {
        TextArea area = new TextArea();
        area.setWrapText(true);
        area.setPrefRowCount(3);
        return area;
    }
}
