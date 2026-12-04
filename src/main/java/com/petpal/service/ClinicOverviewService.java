package com.petpal.service;

import com.petpal.dao.ClinicOverviewDAO;
import com.petpal.model.Appointment;
import com.petpal.model.DashboardTotals;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/** Applies clinic calendar rules to the dashboard and appointment queue. */
public final class ClinicOverviewService {
    public static final int PAGE_SIZE = 50;
    private final ClinicOverviewDAO dao = new ClinicOverviewDAO();

    /** Available views of the appointment queue. */
    public enum Filter {
        TODAY("Today"), THIS_WEEK("This Week"), OVERDUE("Overdue"), UPCOMING("Upcoming");

        private final String label;

        Filter(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Loads the dashboard for the supplied clinic date. */
    public DashboardTotals dashboard(LocalDate today) throws SQLException {
        return dao.dashboard(today);
    }

    /** Loads a page plus one row to detect a subsequent page. */
    public List<Appointment> appointments(Filter filter, LocalDate today, int page) throws SQLException {
        if (page < 0) {
            throw new IllegalArgumentException("Invalid appointment page.");
        }
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate from = switch (filter) {
            case TODAY -> today;
            case THIS_WEEK -> monday;
            case OVERDUE -> LocalDate.of(1000, 1, 1);
            case UPCOMING -> today.plusDays(1);
        };
        LocalDate through = switch (filter) {
            case TODAY -> today;
            case THIS_WEEK -> monday.plusDays(6);
            case OVERDUE -> today.minusDays(1);
            case UPCOMING -> VaccinationService.LATEST_DATE;
        };
        return dao.appointments(from, through, (long) page * PAGE_SIZE, PAGE_SIZE + 1);
    }
}
