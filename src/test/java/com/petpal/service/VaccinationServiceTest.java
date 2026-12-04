package com.petpal.service;

import com.petpal.model.FirstVaccination;
import com.petpal.model.OngoingSchedule;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class VaccinationServiceTest {
    private final VaccinationService service = new VaccinationService();
    private final LocalDate today = LocalDate.now();

    @Test
    void firstDoseCompletesSingleDoseScheduleWithoutAppointment() {
        assertDoesNotThrow(() -> service.validate(new FirstVaccination(1, 1, 1, today, null)));
        assertThrows(IllegalArgumentException.class,
                () -> service.validate(new FirstVaccination(1, 1, 1, today, today.plusDays(1))));
    }

    @Test
    void firstDoseOfSeriesRequiresLaterAppointment() {
        assertDoesNotThrow(() -> service.validate(new FirstVaccination(1, 1, 3, today, today.plusDays(1))));
        for (LocalDate invalid : new LocalDate[]{null, today, today.minusDays(1)}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.validate(new FirstVaccination(1, 1, 3, today, invalid)));
        }
    }

    @Test
    void rejectsFutureVaccinationAndNonpositiveDoseCount() {
        assertThrows(IllegalArgumentException.class, () -> service.validateDetails(today.plusDays(1), 1));
        assertThrows(IllegalArgumentException.class, () -> service.validateDetails(today, 0));
    }

    @Test
    void intermediateVisitRequiresAnAppointmentEvenWhenDoseNumbersHaveGaps() {
        OngoingSchedule schedule = new OngoingSchedule(1, "Example", 3, 1, 3, 21);
        assertFalse(schedule.finishesWithNextDose());
        assertDoesNotThrow(() -> service.validateReturnVisit(schedule, today, today.plusDays(21)));
        assertThrows(IllegalArgumentException.class, () -> service.validateReturnVisit(schedule, today, null));
    }

    @Test
    void finalVisitCompletesByAdministeredCountAndRejectsAnyAppointment() {
        OngoingSchedule schedule = new OngoingSchedule(1, "Example", 3, 2, 5, 21);
        assertTrue(schedule.finishesWithNextDose());
        assertDoesNotThrow(() -> service.validateReturnVisit(schedule, today, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.validateReturnVisit(schedule, today, today.plusDays(1)));
    }

    @Test
    void rejectsAnAdditionalDoseAfterTheRequiredCount() {
        OngoingSchedule schedule = new OngoingSchedule(1, "Example", 3, 3, 4, 21);
        assertThrows(IllegalArgumentException.class, () -> service.validateReturnVisit(schedule, today, null));
    }
}
