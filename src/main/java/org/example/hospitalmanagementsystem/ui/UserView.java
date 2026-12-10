package org.example.hospitalmanagementsystem.ui;

import org.example.hospitalmanagementsystem.dao.UserDao;
import org.example.hospitalmanagementsystem.model.Option;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.model.UserAccount;
import org.example.hospitalmanagementsystem.security.PasswordService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

/** Account management, for the administrator only. Every UserDao method checks the role again. */
public class UserView extends VBox {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final UserDao dao = new UserDao();
    private final TableView<UserAccount> table = new TableView<>();
    private final TextField search = new TextField();
    private final TextField username = new TextField();
    private final TextField fullName = new TextField();
    private final ComboBox<Role> role = new ComboBox<>();
    private final ComboBox<Option> doctor = new ComboBox<>();
    private final TextField password = new TextField();
    private final Label message = new Label();

    public UserView() {
        super(16);
        setPadding(new Insets(6, 0, 0, 0));

        search.setPromptText("Search by username or full name");
        search.setPrefWidth(260);
        search.setOnAction(e -> Ui.run(this::refresh));
        Button find = new Button("Search");
        find.setOnAction(e -> Ui.run(this::refresh));
        Button showAll = new Button("Show all");
        showAll.getStyleClass().add("secondary");
        showAll.setOnAction(e -> {
            search.clear();
            Ui.run(this::refresh);
        });
        HBox tools = new HBox(8, search, find, showAll);
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.getStyleClass().add("toolbar");

        Ui.column(table, "ID", UserAccount::id);
        Ui.column(table, "Username", UserAccount::username);
        Ui.column(table, "Full name", UserAccount::fullName);
        Ui.column(table, "Role", UserAccount::role);
        Ui.badges(Ui.column(table, "Status", u -> u.active() ? "Active" : "Inactive"));
        Ui.column(table, "Linked doctor", u -> u.doctorId() == null ? "" : u.doctorName() + " (#" + u.doctorId() + ")");
        Ui.column(table, "Created", u -> u.createdAt().format(DATE));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No accounts found."));
        table.setMinHeight(150);
        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(Ui.pageHeader("Users", "Create accounts, assign roles and control access."),
                tools, table, buildForm(), Ui.statusMessage(message));
        Ui.run(() -> doctor.getItems().setAll(dao.doctors()));
        Ui.run(this::refresh);
    }

    private VBox buildForm() {
        role.getItems().setAll(Role.values());
        role.setPromptText("Choose a role");
        role.setPrefWidth(160);
        doctor.setPromptText("Doctor accounts only");
        doctor.setPrefWidth(210);
        doctor.disableProperty().bind(role.valueProperty().isNotEqualTo(Role.Doctor));
        fullName.setPrefWidth(200);
        password.setPromptText("8+ letters and digits");

        Button generate = new Button("Generate");
        generate.getStyleClass().add("secondary");
        generate.setOnAction(e -> password.setText(PasswordService.generateTemporary()));
        HBox passwordRow = new HBox(8, password, generate);

        Button create = new Button("Create account");
        create.setOnAction(e -> save(() -> dao.create(username.getText(), fullName.getText(), role.getValue(),
                doctorId(), password.getText()), "Account created. Give the user their temporary password."));

        Button update = new Button("Save changes");
        update.getStyleClass().add("secondary");
        update.setOnAction(e -> {
            UserAccount u = selected();
            if (u != null) {
                save(() -> dao.update(u.id(), username.getText(), fullName.getText(), role.getValue(), doctorId()),
                        "Account updated.");
            }
        });

        Button toggle = new Button("Deactivate");
        toggle.getStyleClass().add("secondary");
        toggle.setOnAction(e -> {
            UserAccount u = selected();
            if (u != null && (!u.active()
                    || Ui.confirm("Deactivate \"" + u.username() + "\"? They will no longer be able to log in."))) {
                save(() -> dao.setActive(u.id(), !u.active()),
                        u.active() ? "Account deactivated." : "Account activated.");
            }
        });

        Button reset = new Button("Reset password");
        reset.getStyleClass().add("secondary");
        reset.setOnAction(e -> {
            UserAccount u = selected();
            if (u != null && PasswordDialogs.reset(this, u)) {
                message.setText("Password reset for " + u.username() + ".");
            }
        });

        Button clear = new Button("Clear form");
        clear.getStyleClass().add("ghost");
        clear.setOnAction(e -> clearForm());

        // A password is only typed for a new account; existing ones use "Reset password".
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, u) -> {
            boolean existing = u != null;
            passwordRow.setDisable(existing);
            create.setDisable(existing);
            toggle.setText(existing && !u.active() ? "Activate" : "Deactivate");
            if (existing) {
                message.setText("");
                username.setText(u.username());
                fullName.setText(u.fullName());
                role.setValue(u.role());
                doctor.setValue(u.doctorId() == null ? null : new Option(u.doctorId(), u.doctorName()));
                password.clear();
            }
        });

        Label heading = new Label("Account details");
        heading.getStyleClass().add("section-title");
        FlowPane fields = new FlowPane(14, 12,
                Ui.field("Username *", username), Ui.field("Full name *", fullName),
                Ui.field("Role *", role), Ui.field("Linked doctor", doctor),
                Ui.field("Temporary password * (new accounts)", passwordRow));
        VBox card = new VBox(14, heading, fields, new FlowPane(8, 8, create, update, toggle, reset, clear));
        card.getStyleClass().add("card");
        return card;
    }

    private Integer doctorId() {
        return doctor.getValue() == null ? null : doctor.getValue().id();
    }

    private UserAccount selected() {
        UserAccount u = table.getSelectionModel().getSelectedItem();
        if (u == null) {
            message.setText("Select an account in the table first.");
        }
        return u;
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
        username.clear();
        fullName.clear();
        role.setValue(null);
        doctor.setValue(null);
        password.clear();
    }

    private void refresh() throws Exception {
        table.getItems().setAll(dao.search(search.getText()));
    }
}
