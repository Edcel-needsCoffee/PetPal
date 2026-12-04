package com.petpal.model;

import java.time.LocalDate;
import java.util.List;

/** Snapshot of an issued vaccination card and its dose history. */
public record VaccinationCard(long id, String pet, String client, String vaccine, int requiredDoses,
                              String status, List<Dose> doses) {
    public VaccinationCard {
        doses = List.copyOf(doses);
    }

    /** One row in the card's dose history. */
    public record Dose(int number, LocalDate given, LocalDate nextAppointment, String status) {
    }

    /** Returns the appointment associated with the current dose on an ongoing card. */
    public LocalDate nextAppointment() {
        return "ONGOING".equals(status) && !doses.isEmpty()
                ? doses.get(doses.size() - 1).nextAppointment() : null;
    }

    /** A compact choice for the issued card picker. */
    public record Choice(long id, String vaccine, String status) {
        @Override
        public String toString() {
            return "#" + id + "   " + vaccine + " (" + status + ")";
        }
    }
}
