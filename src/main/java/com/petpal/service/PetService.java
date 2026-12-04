package com.petpal.service;

import com.petpal.dao.PetDAO;
import com.petpal.model.Page;
import com.petpal.model.Pet;
import com.petpal.model.PetSex;

import java.sql.SQLException;
import java.time.LocalDate;

/** Validates and coordinates pet record operations. */
public final class PetService {
    public static final int PAGE_SIZE = 50;
    private final PetDAO petDAO;

    /** Creates the pet service with its JDBC data access object. */
    public PetService() {
        this(new PetDAO());
    }

    PetService(PetDAO petDAO) {
        this.petDAO = petDAO;
    }

    /** Returns one page of pets linked to a selected client. */
    public Page<Pet> findByClient(int clientId, int pageNumber) throws SQLException {
        if (clientId < 1) {
            throw new IllegalArgumentException("Select a client to view pets.");
        }
        if (pageNumber < 0) {
            throw new IllegalArgumentException("Page number cannot be negative.");
        }
        int offset = Math.multiplyExact(pageNumber, PAGE_SIZE);
        return petDAO.findByClientId(clientId, offset, PAGE_SIZE);
    }

    /** Validates and creates or updates one pet. */
    public Pet save(Pet input) throws SQLException {
        Pet pet = validate(input);
        if (pet.petId() == 0) {
            return new Pet(petDAO.insert(pet), pet.clientId(), pet.petName(), pet.species(), pet.breed(),
                    pet.sex(), pet.birthDate(), pet.color());
        }
        petDAO.update(pet);
        return pet;
    }

    /** Deletes one pet from its selected client. */
    public void delete(int clientId, int petId) throws SQLException {
        if (clientId < 1 || petId < 1) {
            throw new IllegalArgumentException("Select a pet to delete.");
        }
        petDAO.delete(clientId, petId);
    }

    /** Normalizes and validates pet input for inline form feedback. */
    public static Pet validate(Pet input) {
        if (input == null || input.petId() < 0 || input.clientId() < 1) {
            throw new IllegalArgumentException("Select a client for this pet.");
        }
        String petName = required(input.petName(), "Pet name", 100);
        String species = required(input.species(), "Species", 60);
        String breed = required(input.breed(), "Breed", 100);
        if (input.sex() == null) {
            throw new IllegalArgumentException("Select the pet's sex.");
        }
        if (input.birthDate() != null && input.birthDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }
        String color = optional(input.color());
        if (color != null && color.length() > 80) {
            throw new IllegalArgumentException("Color must be 80 characters or fewer.");
        }
        return new Pet(input.petId(), input.clientId(), petName, species, breed,
                input.sex(), input.birthDate(), color);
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
