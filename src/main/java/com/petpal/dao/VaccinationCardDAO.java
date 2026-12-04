package com.petpal.dao;

import com.petpal.model.VaccinationCard;
import com.petpal.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Reads issued vaccination cards for printing. */
public final class VaccinationCardDAO {
    /** Lists a bounded slice of cards issued for one pet. */
    public List<VaccinationCard.Choice> list(int petId, long offset, int limit) throws SQLException {
        String sql = """
                SELECT s.schedule_id, v.vaccine_name, s.status
                FROM vaccination_schedules s JOIN vaccine_types v ON v.vaccine_id = s.vaccine_id
                WHERE s.pet_id = ? AND s.card_issued = TRUE
                ORDER BY s.schedule_id DESC LIMIT ? OFFSET ?
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, petId);
            statement.setInt(2, limit);
            statement.setLong(3, offset);
            try (ResultSet rows = statement.executeQuery()) {
                List<VaccinationCard.Choice> cards = new ArrayList<>();
                while (rows.next()) {
                    cards.add(new VaccinationCard.Choice(rows.getLong(1), rows.getString(2), rows.getString(3)));
                }
                return cards;
            }
        }
    }

    /** Reads one card and its dose history from a single database snapshot. */
    public VaccinationCard load(int petId, long cardId) throws SQLException {
        String sql = """
                SELECT p.pet_name, c.full_name, v.vaccine_name, s.required_doses, s.status,
                       d.dose_number, d.date_given, d.next_appointment_date, d.status
                FROM vaccination_schedules s
                JOIN pets p ON p.pet_id = s.pet_id
                JOIN clients c ON c.client_id = p.client_id
                JOIN vaccine_types v ON v.vaccine_id = s.vaccine_id
                LEFT JOIN vaccination_doses d ON d.schedule_id = s.schedule_id
                WHERE s.pet_id = ? AND s.schedule_id = ? AND s.card_issued = TRUE
                ORDER BY d.dose_number
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, petId);
            statement.setLong(2, cardId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("The issued card could not be found.", "02000");
                }
                String pet = rows.getString(1);
                String client = rows.getString(2);
                String vaccine = rows.getString(3);
                int required = rows.getInt(4);
                String status = rows.getString(5);
                List<VaccinationCard.Dose> doses = new ArrayList<>();
                do {
                    int number = rows.getInt(6);
                    if (!rows.wasNull()) {
                        doses.add(new VaccinationCard.Dose(number, rows.getObject(7, LocalDate.class),
                                rows.getObject(8, LocalDate.class), rows.getString(9)));
                    }
                } while (rows.next());
                return new VaccinationCard(cardId, pet, client, vaccine, required, status, doses);
            }
        }
    }
}
