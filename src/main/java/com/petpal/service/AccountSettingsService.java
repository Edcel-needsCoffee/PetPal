package com.petpal.service;

import com.petpal.dao.ActivityDAO;
import com.petpal.model.Staff;
import com.petpal.util.DBConnection;
import com.petpal.util.PasswordHasher;

import java.security.GeneralSecurityException;
import java.sql.*;

/** Changes the signed-in account's password after checking its current password. */
public final class AccountSettingsService {
    /** Updates the password and audit entry in one transaction. */
    public void changePassword(Staff staff, char[] current, char[] replacement)
            throws SQLException, GeneralSecurityException {
        if (staff == null || staff.staffId() <= 0) {
            throw new SecurityException("Sign in to change your password.");
        }
        if (replacement.length < 8 || replacement.length > 128) {
            throw new IllegalArgumentException("Use 8 to 128 characters for the new password.");
        }
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String hash = currentHash(connection, staff.staffId());
                if (!PasswordHasher.verify(current, hash)) {
                    throw new IllegalArgumentException("The current password is incorrect.");
                }
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE staff SET password_hash = ? WHERE staff_id = ?")) {
                    update.setString(1, PasswordHasher.hash(replacement));
                    update.setInt(2, staff.staffId());
                    update.executeUpdate();
                }
                ActivityDAO.record(connection, staff.staffId(), "Password changed", null);
                connection.commit();
            } catch (SQLException | GeneralSecurityException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    private String currentHash(Connection connection, int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT password_hash FROM staff WHERE staff_id = ? FOR UPDATE")) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getString(1) : null;
            }
        }
    }
}
