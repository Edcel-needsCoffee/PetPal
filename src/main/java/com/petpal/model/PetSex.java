package com.petpal.model;

/** Sex values stored in the pets table. */
public enum PetSex {
    MALE("Male"),
    FEMALE("Female"),
    UNKNOWN("Unknown");

    private final String displayName;

    PetSex(String displayName) {
        this.displayName = displayName;
    }

    /** Returns the label shown in forms and tables. */
    public String displayName() {
        return displayName;
    }
}
