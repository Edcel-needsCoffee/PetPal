package com.petpal.dao;

import com.petpal.model.OngoingSchedule;
import com.petpal.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Reads ongoing schedules and records return visits transactionally. */
public final class ReturnVisitDAO {
    private static final String PROGRESS = """
            SELECT s.schedule_id, v.vaccine_name, s.required_doses,
                   (SELECT COUNT(*) FROM vaccination_doses d
                    WHERE d.schedule_id = s.schedule_id AND d.status = 'DONE'),
                   (SELECT COALESCE(MAX(d.dose_number), 0) + 1 FROM vaccination_doses d
                    WHERE d.schedule_id = s.schedule_id),
                   v.default_interval_days
            FROM vaccination_schedules s
            JOIN vaccine_types v ON v.vaccine_id = s.vaccine_id
            """;

    /** Lists a bounded slice of the selected pet's ongoing schedules. */
    public List<OngoingSchedule> list(int petId, long offset, int limit) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(PROGRESS + """
                 WHERE s.pet_id = ? AND s.status = 'ONGOING'
                 ORDER BY s.schedule_id DESC LIMIT ? OFFSET ?
                 """)) {
            statement.setInt(1, petId);
            statement.setInt(2, limit);
            statement.setLong(3, offset);
            try (ResultSet rows = statement.executeQuery()) {
                List<OngoingSchedule> schedules = new ArrayList<>();
                while (rows.next()) {
                    schedules.add(map(rows));
                }
                return schedules;
            }
        }
    }

    /** Saves the next administered dose and returns whether it completed the schedule. */
    public boolean record(OngoingSchedule expected, LocalDate given, LocalDate nextDate, int staffId)
            throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);
            try {
                lockOngoing(connection, expected.id());
                OngoingSchedule current = readProgress(connection, expected.id());
                if (current.dosesGiven() != expected.dosesGiven()
                        || current.nextDoseNumber() != expected.nextDoseNumber()
                        || current.requiredDoses() != expected.requiredDoses()
                        || current.dosesGiven() >= current.requiredDoses()) {
                    throw changed();
                }
                boolean complete = current.finishesWithNextDose();
                insertDose(connection, current, given, complete ? null : nextDate, staffId);
                if (complete) {
                    try (PreparedStatement update = connection.prepareStatement("""
                            UPDATE vaccination_schedules
                            SET status = 'COMPLETED', completed_at = CURRENT_TIMESTAMP
                            WHERE schedule_id = ?
                            """)) {
                        update.setLong(1, current.id());
                        update.executeUpdate();
                    }
                }
                ActivityDAO.record(connection, staffId, complete ? "Vaccination schedule completed" : "Vaccination dose recorded",
                        "Schedule #" + current.id() + ", dose " + current.nextDoseNumber());
                connection.commit();
                return complete;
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

    private void lockOngoing(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT status FROM vaccination_schedules WHERE schedule_id = ? FOR UPDATE")) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next() || !"ONGOING".equals(rows.getString(1))) {
                    throw changed();
                }
            }
        }
    }

    private OngoingSchedule readProgress(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(PROGRESS + " WHERE s.schedule_id = ?")) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw changed();
                }
                return map(rows);
            }
        }
    }

    private OngoingSchedule map(ResultSet rows) throws SQLException {
        return new OngoingSchedule(rows.getLong(1), rows.getString(2), rows.getInt(3),
                rows.getLong(4), rows.getLong(5), rows.getInt(6));
    }

    private void insertDose(Connection connection, OngoingSchedule schedule, LocalDate given,
                            LocalDate nextDate, int staffId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO vaccination_doses
                    (schedule_id, dose_number, date_given, next_appointment_date, administered_by, status)
                VALUES (?, ?, ?, ?, ?, 'DONE')
                """)) {
            statement.setLong(1, schedule.id());
            statement.setLong(2, schedule.nextDoseNumber());
            statement.setObject(3, given, Types.DATE);
            statement.setObject(4, nextDate, Types.DATE);
            statement.setInt(5, staffId);
            statement.executeUpdate();
        }
    }

    private SQLException changed() {
        return new SQLException("This schedule changed or is no longer ongoing. Reload its schedules.", "40001");
    }
}
