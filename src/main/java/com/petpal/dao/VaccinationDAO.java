package com.petpal.dao;

import com.petpal.model.FirstVaccination;
import com.petpal.util.DBConnection;

import java.sql.*;

/** Persists a vaccination schedule and its first dose together. */
public final class VaccinationDAO {
    /** Issues the card and returns the committed schedule ID. */
    public long issue(FirstVaccination draft, int staffId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long id = insertSchedule(connection, draft, staffId);
                insertDose(connection, id, draft, staffId);
                ActivityDAO.record(connection, staffId, "Vaccination card issued", "Schedule #" + id);
                connection.commit();
                return id;
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    private long insertSchedule(Connection connection, FirstVaccination draft, int staffId) throws SQLException {
        String sql = """
                INSERT INTO vaccination_schedules
                    (pet_id, vaccine_id, required_doses, status, card_issued, created_by, completed_at)
                VALUES (?, ?, ?, ?, TRUE, ?, IF(? = 1, CURRENT_TIMESTAMP, NULL))
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, draft.petId());
            statement.setLong(2, draft.vaccineId());
            statement.setInt(3, draft.requiredDoses());
            statement.setString(4, draft.requiredDoses() == 1 ? "COMPLETED" : "ONGOING");
            statement.setInt(5, staffId);
            statement.setInt(6, draft.requiredDoses());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No schedule ID returned.");
                }
                return keys.getLong(1);
            }
        }
    }

    private void insertDose(Connection connection, long id, FirstVaccination draft, int staffId)
            throws SQLException {
        String sql = """
                INSERT INTO vaccination_doses
                    (schedule_id, dose_number, date_given, next_appointment_date, administered_by, status)
                VALUES (?, 1, ?, ?, ?, 'DONE')
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setObject(2, draft.dateGiven(), Types.DATE);
            statement.setObject(3, draft.nextAppointment(), Types.DATE);
            statement.setInt(4, staffId);
            statement.executeUpdate();
        }
    }
}
