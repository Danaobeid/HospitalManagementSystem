package org.example.hospitalmanagementsystem.ui;

import org.example.hospitalmanagementsystem.dao.UserDao;
import org.example.hospitalmanagementsystem.model.UserAccount;
import org.example.hospitalmanagementsystem.security.PasswordService;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/** The two password dialogs. Both stay open when the input is refused, so nothing is lost. */
final class PasswordDialogs {

    private PasswordDialogs() {
    }

    /** Administrator: gives an account a temporary password. Returns true when it was saved. */
    static boolean reset(Node owner, UserAccount account) {
        TextField password = new TextField(PasswordService.generateTemporary());
        Label hint = hint("Copy this temporary password and give it to the user. It cannot be shown again. "
                + "Ask them to change it after logging in.");
        return show(owner, "Reset password for " + account.username(), "Reset password",
                () -> new UserDao().resetPassword(account.id(), password.getText()),
                Ui.field("Temporary password *", password), hint);
    }

    /** Any user: changes their own password. Returns true when it was saved. */
    static boolean changeOwn(Node owner) {
        PasswordField current = new PasswordField();
        PasswordField fresh = new PasswordField();
        PasswordField repeat = new PasswordField();
        return show(owner, "Change your password", "Change password",
                () -> new UserDao().changeOwnPassword(current.getText(), fresh.getText(), repeat.getText()),
                Ui.field("Current password *", current), Ui.field("New password *", fresh),
                Ui.field("Repeat new password *", repeat), hint(PasswordService.RULES));
    }

    private static Label hint(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted");
        label.setWrapText(true);
        return label;
    }

    private static boolean show(Node owner, String title, String buttonText, Ui.Action action, Node... content) {
        ButtonType ok = new ButtonType(buttonText, ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner.getScene().getWindow());
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        VBox box = new VBox(12, content);
        box.setPadding(new Insets(18, 20, 8, 20));
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(ButtonType.CANCEL).getStyleClass().add("secondary");
        Button save = (Button) dialog.getDialogPane().lookupButton(ok);
        save.addEventFilter(ActionEvent.ACTION, e -> {
            if (!Ui.run(action)) {
                e.consume();
            }
        });
        return dialog.showAndWait().orElse(ButtonType.CANCEL) == ok;
    }
}
