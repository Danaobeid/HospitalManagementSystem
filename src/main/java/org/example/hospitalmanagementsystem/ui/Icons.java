package org.example.hospitalmanagementsystem.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/** Small line-art icons on a 24 x 24 grid. Colour them with the CSS class "icon" (-fx-fill). */
final class Icons {

    static final String PATIENT = "M12 12a4.5 4.5 0 1 0 0-9 4.5 4.5 0 0 0 0 9Zm0 2c-4.4 0-8 2.5-8 5.5V21h16v-1.5"
            + "c0-3-3.6-5.5-8-5.5Z";
    static final String CALENDAR = "M7 2h2v2h6V2h2v2h2a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1"
            + " 2-2h2V2Zm12 8H5v9h14v-9ZM7 12h4v4H7v-4Z";
    static final String DEPARTMENT = "M4 21V5a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v4h2a2 2 0 0 1 2 2v10h-6v-4h-4v4H4Z"
            + "m5-14v2H7v2h2v2h2v-2h2V9h-2V7H9Z";
    static final String LOGOUT = "M10 3h9a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-9v-2h9V5h-9V3Zm1.6 4.6L13 6.2 18.8 12"
            + " 13 17.8l-1.4-1.4 3.4-3.4H3v-2h12l-3.4-3.4Z";
    static final String HEART = "M12 21s-7.5-4.6-9.6-9.4C.9 8.2 3 4 7 4c2.1 0 3.6 1.1 5 3 1.4-1.9 2.9-3 5-3 4 0"
            + " 6.1 4.2 4.6 7.6C19.5 16.4 12 21 12 21Z";

    static final String HOME = "M12 3 3 10.5V21h6v-6h6v6h6V10.5Z";
    static final String RECORD = "M6 2h8l5 5v13a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2Z"
            + "M11 10v3H8v2h3v3h2v-3h3v-2h-3v-3Z";
    static final String USERS = "M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm0 2c-4 0-7 2.2-7 5v2h14v-2c0-2.8-3-5-7-5Z"
            + "M16 11a4 4 0 0 0 0-8 5.5 5.5 0 0 1 0 8Zm1.5 2.3A6 6 0 0 1 18 18v2h4v-2c0-2.3-1.9-4.1-4.5-4.7Z";

    private Icons() {
    }

    /** An icon in a fixed size x size box, so labels next to different icons line up. */
    static Node icon(String path, double size) {
        SVGPath svg = new SVGPath();
        svg.setContent(path);
        svg.getStyleClass().add("icon");
        double scale = size / 24.0;
        svg.setScaleX(scale);
        svg.setScaleY(scale);
        StackPane box = new StackPane(new Group(svg));
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        return box;
    }
}
