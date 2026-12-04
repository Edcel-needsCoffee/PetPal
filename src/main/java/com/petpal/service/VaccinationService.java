package com.petpal.service;

import com.petpal.dao.VaccinationDAO;
import com.petpal.dao.VaccinationCardDAO;
import com.petpal.dao.ReturnVisitDAO;
import com.petpal.dao.VaccineTypeDAO;
import com.petpal.model.FirstVaccination;
import com.petpal.model.OngoingSchedule;
import com.petpal.model.Staff;
import com.petpal.model.VaccinationCard;
import com.petpal.model.VaccineType;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Validates and issues the first vaccination card for an authenticated staff member. */
public final class VaccinationService {
    private static final LocalDate EARLIEST_DATE = LocalDate.of(1000, 1, 1);
    public static final LocalDate LATEST_DATE = LocalDate.of(9999, 12, 31);
    private final VaccineTypeDAO catalog = new VaccineTypeDAO();
    private final VaccinationDAO vaccinations = new VaccinationDAO();
    private final VaccinationCardDAO cards = new VaccinationCardDAO();

    /** Lists issued cards for one pet, with one extra row for pagination. */
    public List<VaccinationCard.Choice> issuedCards(Staff staff, int petId, int page) throws SQLException {
        requireStaff(staff);
        return cards.list(petId, (long) page * VaccineTypeService.PAGE_SIZE, VaccineTypeService.PAGE_SIZE + 1);
    }

    /** Loads the requested issued card for printing. */
    public VaccinationCard card(Staff staff, int petId, long cardId) throws SQLException {
        requireStaff(staff);
        return cards.load(petId, cardId);
    }
    private final ReturnVisitDAO returnVisits = new ReturnVisitDAO();

    /** Lists ongoing schedules for a pet with one extra row for pagination. */
    public List<OngoingSchedule> ongoing(Staff staff, int petId, int page) throws SQLException {
        requireStaff(staff);
        if (petId <= 0 || page < 0) {
            throw new IllegalArgumentException("Select a pet and a valid page.");
        }
        return returnVisits.list(petId, (long) page * VaccineTypeService.PAGE_SIZE,
                VaccineTypeService.PAGE_SIZE + 1);
    }

    /** Records a return visit using the progress reviewed by the staff member. */
    public boolean recordNext(Staff staff, OngoingSchedule schedule, LocalDate given, LocalDate next)
            throws SQLException {
        requireStaff(staff);
        validateReturnVisit(schedule, given, next);
        return returnVisits.record(schedule, given, next, staff.staffId());
    }

    /** Checks the dose date and whether the schedule still needs an appointment. */
    public void validateReturnVisit(OngoingSchedule schedule, LocalDate given, LocalDate next) {
        validateDetails(given, schedule.requiredDoses());
        if (schedule.dosesGiven() >= schedule.requiredDoses()) {
            throw new IllegalArgumentException("This schedule already has all required doses.");
        }
        if (schedule.nextDoseNumber() < 1 || schedule.nextDoseNumber() > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("This schedule has no available dose number.");
        }
        if (schedule.finishesWithNextDose() ? next != null
                : next == null || !next.isAfter(given) || next.isAfter(LATEST_DATE)) {
            throw new IllegalArgumentException(schedule.finishesWithNextDose()
                    ? "A completed schedule cannot have a next appointment."
                    : "Enter a next appointment after the vaccination date.");
        }
    }

    /** Returns available catalog choices plus a row to indicate another page. */
    public List<VaccineType> choices(Staff staff, int page) throws SQLException {
        requireStaff(staff);
        return catalog.list((long) page * VaccineTypeService.PAGE_SIZE, VaccineTypeService.PAGE_SIZE + 1);
    }

    /** Validates the date and dose count. */
    public void validateDetails(LocalDate given, int doses) {
        if (given == null || given.isBefore(EARLIEST_DATE) || given.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Enter a valid vaccination date on or before today.");
        }
        if (doses < 1) {
            throw new IllegalArgumentException("Required doses must be at least 1.");
        }
    }

    /** Validates a proposed card, including its next appointment. */
    public void validate(FirstVaccination draft) {
        validateDetails(draft.dateGiven(), draft.requiredDoses());
        if (draft.petId() <= 0 || draft.vaccineId() <= 0) {
            throw new IllegalArgumentException("Select a pet and vaccine type.");
        }
        LocalDate next = draft.nextAppointment();
        if (draft.requiredDoses() == 1) {
            if (next != null) {
                throw new IllegalArgumentException("A completed schedule cannot have a next appointment.");
            }
        } else if (next == null || !next.isAfter(draft.dateGiven()) || next.isAfter(LATEST_DATE)) {
            throw new IllegalArgumentException("Enter a next appointment after the vaccination date.");
        }
    }

    /** Records the first dose and issues the card. */
    public long issue(Staff staff, FirstVaccination draft) throws SQLException {
        requireStaff(staff);
        validate(draft);
        return vaccinations.issue(draft, staff.staffId());
    }

    private void requireStaff(Staff staff) {
        if (staff == null || staff.staffId() <= 0 || staff.role() == null) {
            throw new SecurityException("Sign in to issue a vaccination card.");
        }
    }
}
