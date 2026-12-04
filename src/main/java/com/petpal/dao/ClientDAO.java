package com.petpal.dao;

import com.petpal.model.Client;
import com.petpal.model.Page;
import com.petpal.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** JDBC access to client records and paginated client searches. */
public final class ClientDAO {
    private static final String SEARCH_WHERE = """
            WHERE (? = '' OR c.full_name LIKE ? OR c.contact_number LIKE ?
                   OR EXISTS (SELECT 1 FROM pets p WHERE p.client_id = c.client_id AND p.pet_name LIKE ?))
            """;

    /** Searches clients by client name, contact number, or pet name and returns one page. */
    public Page<Client> search(String query, int offset, int pageSize) throws SQLException {
        String normalizedQuery = query == null ? "" : query.trim();
        String pattern = normalizedQuery + "%";
        try (Connection connection = DBConnection.getConnection()) {
            long totalCount;
            try (PreparedStatement countStatement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM clients c " + SEARCH_WHERE)) {
                bindSearch(countStatement, normalizedQuery, pattern);
                try (ResultSet resultSet = countStatement.executeQuery()) {
                    resultSet.next();
                    totalCount = resultSet.getLong(1);
                }
            }

            String sql = """
                    SELECT c.client_id, c.full_name, c.contact_number, c.address, c.email
                    FROM clients c
                    """ + SEARCH_WHERE + " ORDER BY c.full_name, c.client_id LIMIT ? OFFSET ?";
            List<Client> clients = new ArrayList<>();
            try (PreparedStatement pageStatement = connection.prepareStatement(sql)) {
                bindSearch(pageStatement, normalizedQuery, pattern);
                pageStatement.setInt(5, pageSize);
                pageStatement.setInt(6, offset);
                try (ResultSet resultSet = pageStatement.executeQuery()) {
                    while (resultSet.next()) {
                        clients.add(mapClient(resultSet));
                    }
                }
            }
            return new Page<>(clients, totalCount, offset, pageSize);
        }
    }

    /** Inserts a client and returns the generated ID. */
    public int insert(Client client) throws SQLException {
        String sql = "INSERT INTO clients (full_name, contact_number, address, email) VALUES (?, ?, ?, ?)";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindClient(statement, client);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("MySQL did not return the new client ID.");
                }
                return keys.getInt(1);
            }
        }
    }

    /** Updates a client record. */
    public void update(Client client) throws SQLException {
        String sql = "UPDATE clients SET full_name = ?, contact_number = ?, address = ?, email = ? WHERE client_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindClient(statement, client);
            statement.setInt(5, client.clientId());
            if (statement.executeUpdate() == 0) {
                try (PreparedStatement exists = connection.prepareStatement(
                        "SELECT 1 FROM clients WHERE client_id = ?")) {
                    exists.setInt(1, client.clientId());
                    try (ResultSet resultSet = exists.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new SQLException("The client record no longer exists.");
                        }
                    }
                }
            }
        }
    }

    /** Deletes one client; MySQL prevents deletion while related pet records exist. */
    public void delete(int clientId) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM clients WHERE client_id = ?")) {
            statement.setInt(1, clientId);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("The client record no longer exists.");
            }
        }
    }

    private void bindSearch(PreparedStatement statement, String query, String pattern) throws SQLException {
        statement.setString(1, query);
        statement.setString(2, pattern);
        statement.setString(3, pattern);
        statement.setString(4, pattern);
    }

    private void bindClient(PreparedStatement statement, Client client) throws SQLException {
        statement.setString(1, client.fullName());
        statement.setString(2, client.contactNumber());
        statement.setString(3, client.address());
        if (client.email() == null) {
            statement.setNull(4, java.sql.Types.VARCHAR);
        } else {
            statement.setString(4, client.email());
        }
    }

    private Client mapClient(ResultSet resultSet) throws SQLException {
        return new Client(
                resultSet.getInt("client_id"),
                resultSet.getString("full_name"),
                resultSet.getString("contact_number"),
                resultSet.getString("address"),
                resultSet.getString("email")
        );
    }
}
