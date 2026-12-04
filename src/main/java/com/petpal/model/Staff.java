package com.petpal.model;

/** Authenticated staff identity for the active application session. */
public record Staff(int staffId, String fullName, String username, StaffRole role) {
}
