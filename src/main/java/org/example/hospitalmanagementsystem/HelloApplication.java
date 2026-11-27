package org.example.hospitalmanagementsystem;

import org.example.hospitalmanagementsystem.security.AuthService;
import org.example.hospitalmanagementsystem.security.PasswordVerifier;
import org.example.hospitalmanagementsystem.security.Session;
import org.example.hospitalmanagementsystem.ui.LoginView;
import org.example.hospitalmanagementsystem.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class HelloApplication extends Application {

    private Stage stage;

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        stage.setTitle("Hospital Management System");
        showLogin();
        stage.show();
    }

    private void showLogin() {
        // TODO: replace with your partner's password check. Until then every login fails safely.
        PasswordVerifier verifier = (plain, hash) -> {
            throw new SecurityException("Password check is not connected yet.");
        };

        LoginView login = new LoginView(new AuthService(verifier), user -> {
            Session.login(user);
            stage.setScene(new Scene(new MainView(this::showLogin), 1000, 650));
        });
        stage.setScene(new Scene(login, 480, 360));
    }

    public static void main(String[] args) {
        launch(args);
    }
}