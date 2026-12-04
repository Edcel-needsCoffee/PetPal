package com.petpal.model;

/** Authorization roles supported by the staff table. */
public enum StaffRole {
    ADMIN("Administrator"),
    STAFF("Staff");

    private final String displayName;

    StaffRole(String displayName) {
        this.displayName = displayName;
    }

    /** Returns the label shown in the application. */
    public String displayName() {
        return displayName;
    }
}
