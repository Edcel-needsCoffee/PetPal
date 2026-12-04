package com.petpal.model;

import java.time.LocalDate;

/** Details recorded when issuing a vaccination card and its first dose. */
public record FirstVaccination(int petId, long vaccineId, int requiredDoses,
                               LocalDate dateGiven, LocalDate nextAppointment) {
}
