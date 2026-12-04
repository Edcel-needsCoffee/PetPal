package com.petpal.service;

import com.petpal.dao.VaccineTypeDAO;
import com.petpal.model.Staff;
import com.petpal.model.StaffRole;
import com.petpal.model.VaccineType;

import java.sql.SQLException;
import java.util.List;

/** Validates catalog changes and requires an administrator session. */
public final class VaccineTypeService {
    public static final int PAGE_SIZE = 50;
    private final VaccineTypeDAO dao = new VaccineTypeDAO();

    /** Reads a page plus one row to detect another page. */
    public List<VaccineType> list(Staff staff, int page) throws SQLException {
        requireAdmin(staff);
        if (page < 0) {
            throw new IllegalArgumentException("Invalid page.");
        }
        return dao.list((long) page * PAGE_SIZE, PAGE_SIZE + 1);
    }

    /** Validates form values and builds a catalog entry. */
    public VaccineType draft(long id, String name, String description, String doses, String days) {
        name = name.strip();
        description = description.strip();
        if (name.isEmpty() || name.codePointCount(0, name.length()) > 100) {
            throw new IllegalArgumentException("Enter a vaccine name of 1 to 100 characters.");
        }
        if (description.codePointCount(0, description.length()) > 500) {
            throw new IllegalArgumentException("Use 500 characters or fewer for the description.");
        }
        return new VaccineType(id, name, description.isEmpty() ? null : description,
                parse(doses, 1, "Default doses"), parse(days, 0, "Interval days"));
    }

    /** Saves an entry for an administrator. */
    public void save(Staff staff, VaccineType vaccine) throws SQLException {
        requireAdmin(staff);
        dao.save(draft(vaccine.id(), vaccine.name(), vaccine.description() == null ? "" : vaccine.description(),
                Integer.toString(vaccine.doses()), Integer.toString(vaccine.intervalDays())));
    }

    /** Deletes an entry for an administrator. */
    public void delete(Staff staff, long id) throws SQLException {
        requireAdmin(staff);
        dao.delete(id);
    }

    private void requireAdmin(Staff staff) {
        if (staff == null || staff.role() != StaffRole.ADMIN) {
            throw new SecurityException("Only administrators can manage vaccine types.");
        }
    }

    private int parse(String input, int minimum, String label) {
        try {
            int value = Integer.parseInt(input.strip());
            if (value >= minimum) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // Report the same range for invalid text and out-of-range numbers.
        }
        throw new IllegalArgumentException(label + " must be a whole number from " + minimum + " to 2147483647.");
    }
}
