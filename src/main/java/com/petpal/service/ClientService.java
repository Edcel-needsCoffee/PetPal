package com.petpal.service;

import com.petpal.dao.ClientDAO;
import com.petpal.model.Client;
import com.petpal.model.Page;

import java.sql.SQLException;
import java.util.regex.Pattern;

/** Validates and coordinates client record operations. */
public final class ClientService {
    public static final int PAGE_SIZE = 50;
    private static final Pattern PHONE_CHARACTERS = Pattern.compile("[0-9+() .-]{7,30}");
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");

    private final ClientDAO clientDAO;

    /** Creates the client service with its JDBC data access object. */
    public ClientService() {
        this(new ClientDAO());
    }

    ClientService(ClientDAO clientDAO) {
        this.clientDAO = clientDAO;
    }

    /** Searches client name, contact number, and pet name using 50-row pages. */
    public Page<Client> search(String query, int pageNumber) throws SQLException {
        if (pageNumber < 0) {
            throw new IllegalArgumentException("Page number cannot be negative.");
        }
        int offset = Math.multiplyExact(pageNumber, PAGE_SIZE);
        return clientDAO.search(query, offset, PAGE_SIZE);
    }

    /** Validates and creates or updates one client. */
    public Client save(Client input) throws SQLException {
        Client client = validate(input);
        if (client.clientId() == 0) {
            return new Client(clientDAO.insert(client), client.fullName(), client.contactNumber(),
                    client.address(), client.email());
        }
        clientDAO.update(client);
        return client;
    }

    /** Deletes one client record. Pet foreign keys prevent accidental history loss. */
    public void delete(int clientId) throws SQLException {
        if (clientId < 1) {
            throw new IllegalArgumentException("Select a client to delete.");
        }
        clientDAO.delete(clientId);
    }

    /** Normalizes and validates client input for inline form feedback. */
    public static Client validate(Client input) {
        if (input == null || input.clientId() < 0) {
            throw new IllegalArgumentException("Client information is missing.");
        }
        String name = required(input.fullName(), "Client name", 120);
        String contact = required(input.contactNumber(), "Contact number", 30);
        if (!PHONE_CHARACTERS.matcher(contact).matches()
                || contact.chars().filter(Character::isDigit).count() < 7) {
            throw new IllegalArgumentException("Enter a contact number with at least 7 digits.");
        }
        String address = required(input.address(), "Address", 255);
        String email = optional(input.email());
        if (email != null && (email.length() > 160 || !EMAIL.matcher(email).matches())) {
            throw new IllegalArgumentException("Enter a valid email address or leave it blank.");
        }
        return new Client(input.clientId(), name, contact, address, email);
    }

    private static String required(String value, String field, int maxLength) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be " + maxLength + " characters or fewer.");
        }
        return normalized;
    }

    private static String optional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
