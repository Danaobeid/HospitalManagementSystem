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
import javafx.scene.control.ScrollPane;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class MainView extends BorderPane implements Navigator {

    /** A menu entry and the roles that may use it. */
    private record Page(Button button, List<Role> roles) {
    }

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private static final double COMPACT_BELOW = 1000;

    private final VBox menu = new VBox(6);
    private final StackPane content = new StackPane();
    private final FlowPane shortcuts = new FlowPane(18, 18);
    private final List<Button> navButtons = new ArrayList<>();
    private final Map<String, Page> pages = new HashMap<>();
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
        Button password = new Button("Change password");
        password.getStyleClass().add("ghost");
        password.setOnAction(event -> {
            if (PasswordDialogs.changeOwn(this)) {
                new Alert(Alert.AlertType.INFORMATION, "Your password was changed.").showAndWait();
            }
        });
        HBox navbar = new HBox(14, Logo.lockup(34), grow, password, userChip);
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
        BorderPane.setMargin(content, new Insets(0, -16, -16, 0)); // the pages' own padding fills this
        setCenter(content);

        VBox welcome = buildWelcome(user);
        Button home = navButton("Dashboard", Icons.HOME);
        home.setOnAction(event -> {
            show(welcome, home);
            Motion.fadeUp(welcome, 0);
        });

        // Each page is listed with the roles that may open it. The DAOs check the role again.
        addPage(APPOINTMENTS, Icons.CALENDAR, "Schedule, update and track patient visits.",
                () -> new AppointmentView(this, null, null), Role.Administrator, Role.Receptionist, Role.Doctor);
        addPage(PATIENTS, Icons.PATIENT, "Personal details, contacts and blood type.",
                () -> new PatientView(this), Role.Administrator, Role.Receptionist, Role.Doctor);
        addPage(RECORDS, Icons.RECORD, "Patient history, diagnoses and treatments.",
                () -> new MedicalRecordView(this, null, null), Role.Administrator, Role.Doctor);
        addPage(DOCTORS, Icons.HEART, "Specializations, departments and contacts.",
                () -> new DoctorView(this, null), Role.Administrator, Role.Receptionist);
        addPage(DEPARTMENTS, Icons.DEPARTMENT, "Wards, locations and contact numbers.",
                () -> new DepartmentView(this), Role.Administrator, Role.Receptionist);
        addPage(USERS, Icons.USERS, "Accounts, roles and access.",
                () -> new UserView(), Role.Administrator);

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

        show(welcome, home);

        // Responsive: icon-only sidebar on narrow windows.
        widthProperty().addListener((obs, old, w) -> setCompact(w.doubleValue() < COMPACT_BELOW));

        // Entrance: navbar, then sidebar items one by one, then the welcome content.
        Motion.fadeUp(navbar, 0);
        Motion.stagger(menu.getChildren(), 80, 45);
        Motion.stagger(welcome.getChildren(), 200, 90);
        Motion.stagger(shortcuts.getChildren(), 320, 90);
    }

    private void addPage(String title, String icon, String description, Supplier<Node> view, Role... allowed) {
        if (!Arrays.asList(allowed).contains(Session.getCurrentUser().getRole())) {
            return;
        }
        Button button = navButton(title, icon);
        button.setOnAction(event -> open(title, view));
        pages.put(title, new Page(button, List.of(allowed)));
        shortcuts.getChildren().add(featureCard(title, icon, description, button));
    }

    private Button navButton(String title, String icon) {
        Button button = new Button(title, Icons.icon(icon, 18));
        button.getStyleClass().add("nav-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setTooltip(new Tooltip(title));
        menu.getChildren().add(button);
        navButtons.add(button);
        return button;
    }

    @Override
    public boolean canOpen(String title) {
        return pages.containsKey(title);
    }

    @Override
    public void open(String title, Supplier<Node> view) {
        Page page = pages.get(title);
        try {
            if (page == null) {
                throw new SecurityException("You do not have permission to open this page.");
            }
            Authorization.requireRole(page.roles().toArray(new Role[0]));
            Node node = view.get();
            show(node, page.button());
            Motion.enterPage(node);
        } catch (SecurityException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    /** Pages scroll when the window is too short for them; the padding leaves room for card shadows. */
    private void show(Node view, Button button) {
        StackPane room = new StackPane(view);
        room.setPadding(new Insets(0, 16, 24, 16));
        ScrollPane scroll = new ScrollPane(room);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        content.getChildren().setAll(scroll);
        select(button);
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
        if (fullName == null || fullName.isBlank()) {
            return "there";
        }
        // Keep "Dr. Ahmad Khalil" whole: greeting someone as just "Dr." would be odd.
        return fullName.startsWith("Dr.") ? fullName.trim() : fullName.trim().split("\\s+")[0];
    }

    private static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.replaceFirst("^Dr\\.\\s+", "").trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }
}
