package org.example.hospitalmanagementsystem;

import org.example.hospitalmanagementsystem.security.AuthService;
import org.example.hospitalmanagementsystem.security.PasswordService;
import org.example.hospitalmanagementsystem.security.PasswordVerifier;
import org.example.hospitalmanagementsystem.security.Session;
import org.example.hospitalmanagementsystem.ui.LoginView;
import org.example.hospitalmanagementsystem.ui.MainView;
import org.example.hospitalmanagementsystem.ui.SplashScreen;
import org.example.hospitalmanagementsystem.ui.Theme;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class HelloApplication extends Application {

    private static final double WIDTH = 1180;
    private static final double HEIGHT = 740;

    private Stage stage;

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        stage.setTitle("Hospital Management System");
        Theme.install(); // font, stylesheet and logo icon for every window
        stage.setMinWidth(820);
        stage.setMinHeight(580);
        showLogin();
        stage.show();
    }

    private void showLogin() {
        PasswordVerifier verifier = PasswordService::matches;

        LoginView login = new LoginView(new AuthService(verifier), user -> {
            Session.login(user);
            stage.setScene(scene(new MainView(this::showLogin)));
        });
        StackPane host = new StackPane(login);
        stage.setScene(scene(host));
        // First launch: logo intro, then the login form rises in. Afterwards: just the rise-in.
        SplashScreen.playOnce(host, login::playEntrance);
    }

    /** New scenes keep the current window size, so switching screens doesn't jump around. */
    private Scene scene(Parent root) {
        Scene current = stage.getScene();
        Scene scene = current == null
                ? new Scene(root, WIDTH, HEIGHT)
                : new Scene(root, current.getWidth(), current.getHeight());
        Theme.apply(scene);
        return scene;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
