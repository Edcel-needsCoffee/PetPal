package com.petpal.model;

/** Login record containing a staff identity and stored password hash. */
public record StaffCredential(Staff staff, String passwordHash) {
}
