package com.petpal.dao;

import com.petpal.model.VaccineType;
import com.petpal.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** JDBC operations for the vaccine catalog. */
public final class VaccineTypeDAO {
    /** Reads a bounded slice in name order. */
    public List<VaccineType> list(long offset, int limit) throws SQLException {
        String sql = """
                SELECT vaccine_id, vaccine_name, description, default_required_doses, default_interval_days
                FROM vaccine_types ORDER BY vaccine_name, vaccine_id LIMIT ? OFFSET ?
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            statement.setLong(2, offset);
            try (ResultSet rows = statement.executeQuery()) {
                List<VaccineType> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(new VaccineType(rows.getLong(1), rows.getString(2), rows.getString(3),
                            rows.getInt(4), rows.getInt(5)));
                }
                return result;
            }
        }
    }

    /** Inserts or updates a catalog entry. */
    public void save(VaccineType vaccine) throws SQLException {
        String sql = vaccine.id() == 0
                ? "INSERT INTO vaccine_types (vaccine_name, description, default_required_doses, default_interval_days) VALUES (?, ?, ?, ?)"
                : "UPDATE vaccine_types SET vaccine_name=?, description=?, default_required_doses=?, default_interval_days=? WHERE vaccine_id=?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, vaccine.name());
            statement.setString(2, vaccine.description());
            statement.setInt(3, vaccine.doses());
            statement.setInt(4, vaccine.intervalDays());
            if (vaccine.id() != 0) {
                statement.setLong(5, vaccine.id());
            }
            if (statement.executeUpdate() == 0) {
                try (PreparedStatement lookup = connection.prepareStatement(
                        "SELECT 1 FROM vaccine_types WHERE vaccine_id = ?")) {
                    lookup.setLong(1, vaccine.id());
                    try (ResultSet rows = lookup.executeQuery()) {
                        if (!rows.next()) {
                            throw new SQLException("The vaccine type no longer exists.", "02000");
                        }
                    }
                }
            }
        }
    }

    /** Deletes a catalog entry, subject to the schedule foreign key. */
    public void delete(long id) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM vaccine_types WHERE vaccine_id=?")) {
            statement.setLong(1, id);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("The vaccine type no longer exists.", "02000");
            }
        }
    }
}
