package com.petpal.model;

import java.time.LocalDate;

/** The current appointment for an ongoing vaccination schedule. */
public record Appointment(long scheduleId, LocalDate date, String pet, String client, String vaccine) {
}
