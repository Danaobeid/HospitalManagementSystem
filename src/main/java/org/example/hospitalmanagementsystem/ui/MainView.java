package org.example.hospitalmanagementsystem.ui;

import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.model.User;
import org.example.hospitalmanagementsystem.security.Authorization;
import org.example.hospitalmanagementsystem.security.Session;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

public class MainView extends BorderPane {

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private static final double COMPACT_BELOW = 1000;

    private final VBox menu = new VBox(6);
    private final StackPane content = new StackPane();
    private final FlowPane shortcuts = new FlowPane(18, 18);
    private final List<Button> navButtons = new ArrayList<>();
    private Button active;

    public MainView(Runnable onLogout) {
        Authorization.requireRole(Role.values());
        User user = Session.getCurrentUser();
        getStyleClass().add("app-root");
        setPadding(new Insets(16));

        // ----- Top: glass navbar with logo and the signed-in user -----
        Label who = new Label(user.getFullName());
        who.getStyleClass().add("user-name");
        Label role = new Label(String.valueOf(user.getRole()));
        role.getStyleClass().add("user-role");
        StackPane avatar = new StackPane(new Label(initials(user.getFullName())));
        avatar.getStyleClass().add("avatar");
        HBox userChip = new HBox(10, avatar, new VBox(0, who, role));
        userChip.setAlignment(Pos.CENTER_LEFT);
        userChip.getStyleClass().add("user-chip");

        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox navbar = new HBox(14, Logo.lockup(34), grow, userChip);
        navbar.setAlignment(Pos.CENTER_LEFT);
        navbar.getStyleClass().add("navbar");
        setTop(navbar);
        BorderPane.setMargin(navbar, new Insets(0, 0, 16, 0));

        // ----- Left: glass sidebar -----
        Label menuLabel = new Label("MENU");
        menuLabel.getStyleClass().add("sidebar-label");
        menu.getStyleClass().add("sidebar");
        menu.setPrefWidth(220);
        menu.getChildren().add(menuLabel);
        setLeft(menu);
        BorderPane.setMargin(menu, new Insets(0, 16, 0, 0));
        setCenter(content);

        // Your partner can add her screens here in the same way.
        addPage("Departments", Icons.DEPARTMENT, "Wards, locations and contact numbers.",
                () -> new DepartmentView(), Role.Administrator, Role.Receptionist);
        addPage("Appointments", Icons.CALENDAR, "Schedule, update and track patient visits.",
                () -> new AppointmentView(), Role.Administrator, Role.Receptionist, Role.Doctor);
        addPage("Patients", Icons.PATIENT, "Personal details, contacts and blood type.",
                () -> new PatientView(), Role.Administrator, Role.Receptionist, Role.Doctor);

        Region push = new Region();
        VBox.setVgrow(push, Priority.ALWAYS);

        Button logout = new Button("Log out", Icons.icon(Icons.LOGOUT, 16));
        logout.getStyleClass().addAll("secondary", "logout-button");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(event -> {
            Session.logout();
            onLogout.run();
        });
        menu.getChildren().addAll(push, logout);
        navButtons.add(logout);

        VBox welcome = buildWelcome(user);
        content.getChildren().setAll(welcome);

        // Responsive: icon-only sidebar on narrow windows.
        widthProperty().addListener((obs, old, w) -> setCompact(w.doubleValue() < COMPACT_BELOW));

        // Entrance: navbar, then sidebar items one by one, then the welcome content.
        Motion.fadeUp(navbar, 0);
        Motion.stagger(menu.getChildren(), 80, 45);
        Motion.stagger(welcome.getChildren(), 200, 90);
        Motion.stagger(shortcuts.getChildren(), 320, 90);
    }

    private void addPage(String title, String icon, String description, Supplier<Node> page, Role... allowed) {
        if (!Arrays.asList(allowed).contains(Session.getCurrentUser().getRole())) {
            return;
        }
        Button button = new Button(title, Icons.icon(icon, 18));
        button.getStyleClass().add("nav-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setTooltip(new Tooltip(title));
        button.setOnAction(event -> {
            try {
                Authorization.requireRole(allowed);
                Node view = page.get();
                content.getChildren().setAll(view);
                select(button);
                Motion.enterPage(view);
            } catch (SecurityException e) {
                new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
            }
        });
        menu.getChildren().add(button);
        navButtons.add(button);
        shortcuts.getChildren().add(featureCard(title, icon, description, button));
    }

    private void select(Button button) {
        if (active != null) {
            active.pseudoClassStateChanged(SELECTED, false);
        }
        active = button;
        active.pseudoClassStateChanged(SELECTED, true);
    }

    /** Start page: greeting plus a card for each section this user may open. */
    private VBox buildWelcome(User user) {
        Label eyebrow = new Label("DASHBOARD");
        eyebrow.getStyleClass().add("eyebrow");
        Label greeting = new Label(greeting() + ", " + firstName(user.getFullName()));
        greeting.getStyleClass().add("display-title");
        greeting.setStyle("-fx-font-size: 30px;");
        Label hint = new Label("Choose a section from the menu, or jump straight in below.");
        hint.getStyleClass().add("page-subtitle");

        Label section = new Label("Your workspace");
        section.getStyleClass().add("section-title");

        VBox box = new VBox(10, eyebrow, greeting, hint, new Region(), section, shortcuts);
        VBox.setMargin(section, new Insets(18, 0, 4, 0));
        box.setPadding(new Insets(14, 8, 8, 8));
        return box;
    }

    private static VBox featureCard(String title, String icon, String description, Button target) {
        StackPane tile = new StackPane(Icons.icon(icon, 26));
        tile.getStyleClass().add("icon-tile");
        Label name = new Label(title);
        name.getStyleClass().add("section-title");
        Label text = new Label(description);
        text.getStyleClass().add("muted");
        text.setWrapText(true);
        Label open = new Label("Open  →");
        open.getStyleClass().add("eyebrow");

        VBox card = new VBox(12, tile, name, text, open);
        card.getStyleClass().add("feature-card");
        card.setPrefWidth(240);
        card.setFocusTraversable(true);
        card.setOnMouseClicked(e -> target.fire());
        card.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                target.fire();
            }
        });
        Motion.hoverLift(card);
        return card;
    }

    private void setCompact(boolean compact) {
        menu.setPrefWidth(compact ? 72 : 220);
        menu.getChildren().get(0).setVisible(!compact);
        for (Button b : navButtons) {
            b.setContentDisplay(compact ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
        }
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();
        return hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
    }

    private static String firstName(String fullName) {
        return fullName == null || fullName.isBlank() ? "there" : fullName.trim().split("\\s+")[0];
    }

    private static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }
}
