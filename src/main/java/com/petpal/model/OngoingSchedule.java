package com.petpal.model;

/** Progress and vaccine defaults for a schedule offered at a return visit. */
public record OngoingSchedule(long id, String vaccineName, int requiredDoses, long dosesGiven,
                              long nextDoseNumber, int intervalDays) {
    /** Reports whether another administered dose will finish this schedule. */
    public boolean finishesWithNextDose() {
        return dosesGiven + 1 == requiredDoses;
    }
}
