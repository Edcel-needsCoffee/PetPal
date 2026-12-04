package com.petpal.dao;

import com.petpal.model.Staff;
import com.petpal.model.StaffCredential;
import com.petpal.model.StaffRole;
import com.petpal.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** JDBC access to staff login records. */
public final class StaffDAO {
    private static final String FIND_CREDENTIAL_BY_USERNAME = """
            SELECT staff_id, full_name, username, password_hash, role
            FROM staff
            WHERE username = ?
            """;

    /** Finds a staff credential record by exact username. */
    public Optional<StaffCredential> findCredentialByUsername(String username) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_CREDENTIAL_BY_USERNAME)) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                Staff staff = new Staff(
                        resultSet.getInt("staff_id"),
                        resultSet.getString("full_name"),
                        resultSet.getString("username"),
                        StaffRole.valueOf(resultSet.getString("role"))
                );
                return Optional.of(new StaffCredential(staff, resultSet.getString("password_hash")));
            }
        }
    }
}
