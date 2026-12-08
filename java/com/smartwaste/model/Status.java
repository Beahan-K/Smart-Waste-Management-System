package com.smartwaste.model;

/** Complaint workflow: Submitted -> Under Review -> Assigned -> In Progress -> Resolved (or Rejected). */
public enum Status {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    REJECTED("Rejected");

    private final String label;

    Status(String label) { this.label = label; }

    public String label() { return label; }

    /** A closed complaint cannot change status any more. */
    public boolean isFinal() { return this == RESOLVED || this == REJECTED; }

    public static Status parse(String text) {
        if (text == null) return null;
        try {
            return valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
