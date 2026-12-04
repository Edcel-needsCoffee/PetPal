package com.petpal.dao;

import com.petpal.model.Staff;
import com.petpal.model.StaffRole;
import com.petpal.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Writes audit entries and reads the administrator activity log. */
public final class ActivityDAO {
    /** Records an event using the caller's transaction. */
    public static void record(Connection connection, int staffId, String action, String details) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO activity_log (staff_id, action, details) VALUES (?, ?, ?)")) {
            statement.setInt(1, staffId);
            statement.setString(2, action);
            statement.setString(3, details);
            statement.executeUpdate();
        }
    }

    /** Reads a page in newest first order for an administrator. */
    public List<String[]> page(Staff staff, long offset, int limit) throws SQLException {
        if (staff == null || staff.role() != StaffRole.ADMIN) {
            throw new SecurityException("Only administrators can view the activity log.");
        }
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                SELECT a.created_at, s.full_name, a.action, a.details
                FROM activity_log a JOIN staff s ON s.staff_id = a.staff_id
                ORDER BY a.created_at DESC, a.log_id DESC LIMIT ? OFFSET ?
                """)) {
            statement.setInt(1, limit);
            statement.setLong(2, offset);
            try (ResultSet result = statement.executeQuery()) {
                List<String[]> rows = new ArrayList<>();
                while (result.next()) {
                    rows.add(new String[]{result.getString(1), result.getString(2),
                            result.getString(3), result.getString(4)});
                }
                return rows;
            }
        }
    }
}
