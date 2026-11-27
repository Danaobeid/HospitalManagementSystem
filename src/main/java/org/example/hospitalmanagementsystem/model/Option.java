package org.example.hospitalmanagementsystem.model;

/** One choice in a patient or doctor drop-down list. */
public record Option(int id, String name) {
    @Override
    public String toString() {
        return name + " (#" + id + ")";
    }
}
