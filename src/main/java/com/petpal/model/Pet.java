package com.petpal.model;

import java.time.LocalDate;

/** A pet linked to a client. */
public record Pet(
        int petId,
        int clientId,
        String petName,
        String species,
        String breed,
        PetSex sex,
        LocalDate birthDate,
        String color
) {
}
