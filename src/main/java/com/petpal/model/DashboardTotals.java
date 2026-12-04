package com.petpal.model;

/** Counts displayed on the clinic dashboard. */
public record DashboardTotals(long vaccinatedToday, long ongoing, long overdue, long completed) {
}
