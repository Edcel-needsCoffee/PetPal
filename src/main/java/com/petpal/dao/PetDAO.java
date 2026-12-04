package com.petpal.dao;

import com.petpal.model.Pet;
import com.petpal.model.PetSex;
import com.petpal.model.Page;
import com.petpal.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** JDBC access to pets owned by a client. */
public final class PetDAO {
    private static final String SELECT_PETS = """
            SELECT pet_id, client_id, pet_name, species, breed, sex, birth_date, color
            FROM pets
            WHERE client_id = ?
            ORDER BY pet_name, pet_id
            LIMIT ? OFFSET ?
            """;

    /** Returns one page of pet records belonging to one selected client. */
    public Page<Pet> findByClientId(int clientId, int offset, int pageSize) throws SQLException {
        List<Pet> pets = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection()) {
            long totalCount;
            try (PreparedStatement countStatement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM pets WHERE client_id = ?")) {
                countStatement.setInt(1, clientId);
                try (ResultSet resultSet = countStatement.executeQuery()) {
                    resultSet.next();
                    totalCount = resultSet.getLong(1);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(SELECT_PETS)) {
                statement.setInt(1, clientId);
                statement.setInt(2, pageSize);
                statement.setInt(3, offset);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        pets.add(mapPet(resultSet));
                    }
                }
            }
            return new Page<>(pets, totalCount, offset, pageSize);
        }
    }

    /** Inserts a pet and returns its generated ID. */
    public int insert(Pet pet) throws SQLException {
        String sql = """
                INSERT INTO pets (client_id, pet_name, species, breed, sex, birth_date, color)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindPet(statement, pet);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("MySQL did not return the new pet ID.");
                }
                return keys.getInt(1);
            }
        }
    }

    /** Updates a pet record. */
    public void update(Pet pet) throws SQLException {
        String sql = """
                UPDATE pets
                SET pet_name = ?, species = ?, breed = ?, sex = ?, birth_date = ?, color = ?
                WHERE pet_id = ? AND client_id = ?
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pet.petName());
            statement.setString(2, pet.species());
            statement.setString(3, pet.breed());
            statement.setString(4, pet.sex().name());
            setNullableDate(statement, 5, pet.birthDate());
            setNullableString(statement, 6, pet.color());
            statement.setInt(7, pet.petId());
            statement.setInt(8, pet.clientId());
            if (statement.executeUpdate() == 0) {
                try (PreparedStatement exists = connection.prepareStatement(
                        "SELECT 1 FROM pets WHERE pet_id = ? AND client_id = ?")) {
                    exists.setInt(1, pet.petId());
                    exists.setInt(2, pet.clientId());
                    try (ResultSet resultSet = exists.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new SQLException("The pet record no longer exists.");
                        }
                    }
                }
            }
        }
    }

    /** Deletes one pet record. */
    public void delete(int clientId, int petId) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM pets WHERE pet_id = ? AND client_id = ?")) {
            statement.setInt(1, petId);
            statement.setInt(2, clientId);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("The pet record no longer exists.");
            }
        }
    }

    private void bindPet(PreparedStatement statement, Pet pet) throws SQLException {
        statement.setInt(1, pet.clientId());
        statement.setString(2, pet.petName());
        statement.setString(3, pet.species());
        statement.setString(4, pet.breed());
        statement.setString(5, pet.sex().name());
        setNullableDate(statement, 6, pet.birthDate());
        setNullableString(statement, 7, pet.color());
    }

    private void setNullableDate(PreparedStatement statement, int index, java.time.LocalDate date)
            throws SQLException {
        if (date == null) {
            statement.setNull(index, Types.DATE);
        } else {
            statement.setDate(index, Date.valueOf(date));
        }
    }

    private void setNullableString(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    private Pet mapPet(ResultSet resultSet) throws SQLException {
        Date birthDate = resultSet.getDate("birth_date");
        return new Pet(
                resultSet.getInt("pet_id"),
                resultSet.getInt("client_id"),
                resultSet.getString("pet_name"),
                resultSet.getString("species"),
                resultSet.getString("breed"),
                PetSex.valueOf(resultSet.getString("sex")),
                birthDate == null ? null : birthDate.toLocalDate(),
                resultSet.getString("color")
        );
    }
}
