package org.example.hospitalmanagementsystem.ui;

import javafx.scene.Node;

import java.util.function.Supplier;

/** Lets a screen open a related screen, e.g. from a patient to that patient's appointments. */
interface Navigator {

    String DEPARTMENTS = "Departments";
    String DOCTORS = "Doctors";
    String PATIENTS = "Patients";
    String APPOINTMENTS = "Appointments";
    String RECORDS = "Medical records";
    String USERS = "Users";

    /** True when the signed-in user's role may open the page. */
    boolean canOpen(String page);

    /** Shows the view and highlights the page in the menu. Refused if the role is not allowed. */
    void open(String page, Supplier<Node> view);
}
