package com.petpal.dao;

import com.petpal.model.Appointment;
import com.petpal.model.DashboardTotals;
import com.petpal.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Read queries for the dashboard and the current appointment queue. */
public final class ClinicOverviewDAO {
    private static final String CURRENT_APPOINTMENT = """
            s.status = 'ONGOING'
            AND NOT EXISTS (
                SELECT 1 FROM vaccination_doses later
                WHERE later.schedule_id = d.schedule_id AND later.dose_number > d.dose_number
            )
            """;

    /** Returns dashboard counts from one database statement. */
    public DashboardTotals dashboard(LocalDate today) throws SQLException {
        String sql = """
                SELECT
                    (SELECT COUNT(DISTINCT s.pet_id)
                     FROM vaccination_doses d JOIN vaccination_schedules s ON s.schedule_id = d.schedule_id
                     WHERE d.date_given = ? AND d.status = 'DONE'),
                    (SELECT COUNT(*) FROM vaccination_schedules WHERE status = 'ONGOING'),
                    (SELECT COUNT(*) FROM vaccination_schedules WHERE status = 'COMPLETED'),
                    (SELECT COUNT(*)
                     FROM vaccination_doses d JOIN vaccination_schedules s ON s.schedule_id = d.schedule_id
                     WHERE d.next_appointment_date < ? AND
                """ + CURRENT_APPOINTMENT + ")";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, today, Types.DATE);
            statement.setObject(2, today, Types.DATE);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return new DashboardTotals(rows.getLong(1), rows.getLong(2), rows.getLong(4), rows.getLong(3));
            }
        }
    }

    /** Reads appointments in date order for the inclusive date range. */
    public List<Appointment> appointments(LocalDate from, LocalDate through, long offset, int limit)
            throws SQLException {
        String sql = """
                SELECT s.schedule_id, d.next_appointment_date, p.pet_name, c.full_name, v.vaccine_name
                FROM vaccination_doses d
                JOIN vaccination_schedules s ON s.schedule_id = d.schedule_id
                JOIN pets p ON p.pet_id = s.pet_id
                JOIN clients c ON c.client_id = p.client_id
                JOIN vaccine_types v ON v.vaccine_id = s.vaccine_id
                WHERE d.next_appointment_date BETWEEN ? AND ? AND
                """ + CURRENT_APPOINTMENT + """
                ORDER BY d.next_appointment_date, s.schedule_id
                LIMIT ? OFFSET ?
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, from, Types.DATE);
            statement.setObject(2, through, Types.DATE);
            statement.setInt(3, limit);
            statement.setLong(4, offset);
            try (ResultSet rows = statement.executeQuery()) {
                List<Appointment> appointments = new ArrayList<>();
                while (rows.next()) {
                    appointments.add(new Appointment(rows.getLong(1), rows.getObject(2, LocalDate.class),
                            rows.getString(3), rows.getString(4), rows.getString(5)));
                }
                return appointments;
            }
        }
    }
}
