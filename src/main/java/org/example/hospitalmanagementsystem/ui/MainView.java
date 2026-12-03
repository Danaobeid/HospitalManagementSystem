package org.example.hospitalmanagementsystem.ui;

import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.model.User;
import org.example.hospitalmanagementsystem.security.Authorization;
import org.example.hospitalmanagementsystem.security.Session;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.util.Arrays;
import java.util.function.Supplier;

public class MainView extends BorderPane {

    private final VBox menu = new VBox(8);

    public MainView(Runnable onLogout) {
        Authorization.requireRole(Role.values());
        User user = Session.getCurrentUser();

        Label who = new Label(user.getFullName() + " (" + user.getRole() + ")");
        who.setPadding(new Insets(10));
        setTop(who);

        menu.setPadding(new Insets(10));
        menu.setPrefWidth(180);
        setLeft(menu);
        setCenter(new Label("Choose a section from the menu."));

        // Your partner can add her screens here in the same way.
        addPage("Departments", () -> new DepartmentView(),
                Role.Administrator, Role.Receptionist);
        addPage("Appointments", () -> new AppointmentView(),
                Role.Administrator, Role.Receptionist, Role.Doctor);
        addPage("Patients", () -> new PatientView(),
                Role.Administrator, Role.Receptionist, Role.Doctor);


        Button logout = new Button("Log out");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(event -> {
            Session.logout();
            onLogout.run();
        });
        menu.getChildren().add(logout);
    }

    private void addPage(String title, Supplier<Node> page, Role... allowed) {
        if (!Arrays.asList(allowed).contains(Session.getCurrentUser().getRole())) {
            return;
        }
        Button button = new Button(title);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> {
            try {
                Authorization.requireRole(allowed);
                setCenter(page.get());
            } catch (SecurityException e) {
                new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
            }
        });
        menu.getChildren().add(button);
    }
}
