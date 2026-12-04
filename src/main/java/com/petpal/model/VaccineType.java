package com.petpal.model;

/** A catalog entry with the clinic's default dose count and interval. */
public record VaccineType(long id, String name, String description, int doses, int intervalDays) {
}
