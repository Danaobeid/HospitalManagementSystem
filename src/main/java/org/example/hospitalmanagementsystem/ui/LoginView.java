package org.example.hospitalmanagementsystem.ui;

import org.example.hospitalmanagementsystem.model.User;
import org.example.hospitalmanagementsystem.security.AuthService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class LoginView extends VBox {

    public LoginView(AuthService authService, Consumer<User> onSuccess) {
        super(10);
        setAlignment(Pos.CENTER);
        setPadding(new Insets(40));

        Label title = new Label("Hospital Management System");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        TextField username = new TextField();
        username.setPromptText("Username *");
        username.setMaxWidth(260);

        PasswordField password = new PasswordField();
        password.setPromptText("Password *");
        password.setMaxWidth(260);

        Label error = new Label();
        error.setStyle("-fx-text-fill: #b00020;");
        error.setWrapText(true);

        Button login = new Button("Log in");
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

        getChildren().addAll(title, username, password, login, error);
    }
}