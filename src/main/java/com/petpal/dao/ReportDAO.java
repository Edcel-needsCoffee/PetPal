package com.petpal.dao;

import com.petpal.util.DBConnection;
import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Reads vaccination histories for the report table and CSV export. */
public final class ReportDAO {
    public static final List<String> HEADERS = List.of(
            "Pet ID", "Pet", "Client", "Vaccine", "Schedule", "Dose", "Date given", "Dose status", "Next visit");

    /** Blank names and null dates act as open filters. */
    public record Filter(String pet, Long petId, String vaccine, LocalDate from, LocalDate through) {}
    private static final String QUERY = """
            SELECT p.pet_id, p.pet_name, c.full_name, v.vaccine_name, s.schedule_id,
                   d.dose_number, d.date_given, d.status, d.next_appointment_date
            FROM vaccination_doses d
            JOIN vaccination_schedules s ON s.schedule_id = d.schedule_id
            JOIN pets p ON p.pet_id = s.pet_id
            JOIN clients c ON c.client_id = p.client_id
            JOIN vaccine_types v ON v.vaccine_id = s.vaccine_id
            WHERE p.pet_name LIKE ? ESCAPE '!' AND (? IS NULL OR p.pet_id = ?)
                AND v.vaccine_name LIKE ? ESCAPE '!'
                AND d.date_given BETWEEN ? AND ?
            ORDER BY d.date_given DESC, d.dose_id DESC
            """;

    /** Loads a bounded slice of the report. */
    public List<String[]> page(Filter filter, long offset, int limit) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(QUERY + " LIMIT ? OFFSET ?")) {
            bind(statement, filter);
            statement.setInt(7, limit);
            statement.setLong(8, offset);
            try (ResultSet result = statement.executeQuery()) {
                List<String[]> rows = new ArrayList<>();
                while (result.next()) {
                    rows.add(row(result));
                }
                return rows;
            }
        }
    }

    /** Receives one CSV row at a time. */
    @FunctionalInterface
    public interface RowWriter {
        void write(String[] row) throws IOException;
    }

    /** Streams every matching row without loading the entire report into memory. */
    public void stream(Filter filter, RowWriter writer) throws SQLException, IOException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(QUERY,
                     ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY)) {
            bind(statement, filter);
            statement.setFetchSize(Integer.MIN_VALUE);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    writer.write(row(result));
                }
            }
        }
    }

    private void bind(PreparedStatement statement, Filter filter) throws SQLException {
        statement.setString(1, pattern(filter.pet()));
        statement.setObject(2, filter.petId(), Types.BIGINT);
        statement.setObject(3, filter.petId(), Types.BIGINT);
        statement.setString(4, pattern(filter.vaccine()));
        statement.setObject(5, filter.from() == null ? LocalDate.of(1000, 1, 1) : filter.from(), Types.DATE);
        statement.setObject(6, filter.through() == null ? LocalDate.of(9999, 12, 31) : filter.through(), Types.DATE);
    }

    private String pattern(String value) {
        return "%" + value.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    private String[] row(ResultSet result) throws SQLException {
        String[] row = new String[HEADERS.size()];
        for (int i = 0; i < row.length; i++) {
            row[i] = result.getString(i + 1);
        }
        return row;
    }
}
