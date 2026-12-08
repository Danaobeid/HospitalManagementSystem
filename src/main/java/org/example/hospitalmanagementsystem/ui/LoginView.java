package org.example.hospitalmanagementsystem.ui;

import org.example.hospitalmanagementsystem.model.User;
import org.example.hospitalmanagementsystem.security.AuthService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class LoginView extends VBox {

    private final List<Node> entrance = new ArrayList<>();

    public LoginView(AuthService authService, Consumer<User> onSuccess) {
        super(10);
        getStyleClass().add("login-root");
        setAlignment(Pos.CENTER);
        setPadding(new Insets(40));

        // ----- Left: hero text (hidden on narrow windows) -----
        Label eyebrow = new Label("CARE TEAM PORTAL");
        eyebrow.getStyleClass().add("eyebrow");
        Label headline = new Label("Your patients,\nour priority.");
        headline.getStyleClass().add("display-title");
        Label pitch = new Label("Patients, appointments and departments, organised in one calm and secure place.");
        pitch.getStyleClass().add("display-subtitle");
        pitch.setWrapText(true);
        pitch.setMaxWidth(400);
        FlowPane chips = new FlowPane(10, 10,
                chip(Icons.PATIENT, "Patients"),
                chip(Icons.CALENDAR, "Appointments"),
                chip(Icons.DEPARTMENT, "Departments"));
        VBox hero = new VBox(18, eyebrow, headline, pitch, chips);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setMaxWidth(460);
        HBox.setHgrow(hero, Priority.ALWAYS);

        // ----- Right: sign-in card -----
        Label title = new Label("Welcome back");
        title.getStyleClass().add("title");
        Label subtitle = new Label("Sign in to continue to your workspace.");
        subtitle.getStyleClass().add("muted");

        TextField username = new TextField();
        username.setPromptText("Username *");
        username.setMaxWidth(Double.MAX_VALUE);

        PasswordField password = new PasswordField();
        password.setPromptText("Password *");
        password.setMaxWidth(Double.MAX_VALUE);

        Label error = new Label();
        error.getStyleClass().add("error-text");
        error.setWrapText(true);

        Button login = new Button("Log in");
        login.getStyleClass().add("large");
        login.setMaxWidth(Double.MAX_VALUE);
        login.setDefaultButton(true);
        login.setOnAction(event -> {
            String name = username.getText().trim();
            String secret = password.getText();
            if (name.isEmpty() || secret.isEmpty()) {
                error.setText("Enter both your username and password.");
                return;
            }
            error.setText("");
            login.setDisable(true);

            // Database work runs in the background so the window does not freeze.
            Task<User> task = new Task<>() {
                @Override
                protected User call() throws Exception {
                    return authService.authenticate(name, secret);
                }
            };
            task.setOnSucceeded(done -> onSuccess.accept(task.getValue()));
            task.setOnFailed(failed -> {
                Throwable problem = task.getException();
                if (problem instanceof SecurityException) {
                    error.setText(problem.getMessage());
                } else {
                    problem.printStackTrace();
                    error.setText("Login failed. Check that the database server is running and try again.");
                }
                password.clear();
                login.setDisable(false);
            });
            new Thread(task).start();
        });

        HBox logo = Logo.lockup(40);
        Region gap = new Region();
        gap.setMinHeight(6);
        VBox heading = new VBox(4, title, subtitle);
        VBox card = new VBox(14, logo, gap, heading,
                Ui.field("Username", username),
                Ui.field("Password", password),
                login, error);
        card.getStyleClass().add("login-card");
        card.setPrefWidth(390);
        card.setMaxWidth(390);
        card.setMinWidth(320);

        HBox split = new HBox(64, hero, card);
        split.setAlignment(Pos.CENTER);
        split.setMaxWidth(1000);

        // Responsive: the hero only shows when there is room for it.
        hero.visibleProperty().bind(widthProperty().greaterThan(860));
        hero.managedProperty().bind(hero.visibleProperty());

        getChildren().add(split);
        entrance.addAll(List.of(eyebrow, headline, pitch, chips, card));
    }

    /** Staggered fade-up of the hero text and the sign-in card. */
    public void playEntrance() {
        Motion.stagger(entrance, 0, 80);
    }

    private static HBox chip(String icon, String text) {
        HBox chip = new HBox(8, Icons.icon(icon, 16), new Label(text));
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.getStyleClass().add("hero-chip");
        return chip;
    }
}
