package com.petpal.service;

import com.petpal.dao.StaffDAO;
import com.petpal.model.Staff;
import com.petpal.model.StaffCredential;
import com.petpal.util.PasswordHasher;

import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Optional;

/** Validates sign-in credentials and returns a safe session identity. */
public final class AuthService {
    private final StaffDAO staffDAO;

    /** Creates the authentication service with its JDBC data access object. */
    public AuthService() {
        this(new StaffDAO());
    }

    AuthService(StaffDAO staffDAO) {
        this.staffDAO = staffDAO;
    }

    /** Authenticates a user; returns null when the username or password is invalid. */
    public Staff authenticate(String username, char[] password)
            throws SQLException, GeneralSecurityException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password is required.");
        }

        Optional<StaffCredential> credential = staffDAO.findCredentialByUsername(username.trim());
        if (credential.isEmpty()) {
            return null;
        }

        StaffCredential account = credential.get();
        return PasswordHasher.verify(password, account.passwordHash()) ? account.staff() : null;
    }
}
