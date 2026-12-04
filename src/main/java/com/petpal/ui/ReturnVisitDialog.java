package com.petpal.ui;

import com.petpal.model.OngoingSchedule;
import com.petpal.model.Pet;
import com.petpal.model.Staff;
import com.petpal.service.VaccinationService;
import com.petpal.service.VaccineTypeService;
import com.petpal.util.AppLogger;
import com.petpal.util.Theme;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Selects a pet and records a subsequent dose on an ongoing schedule. */
final class ReturnVisitDialog extends JDialog {
    private final ClientsPetsPanel records = new ClientsPetsPanel();

    ReturnVisitDialog(Window owner, Staff staff) {
        super(owner, "Record Next Dose", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, Theme.SPACE_MEDIUM));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        content.add(records, BorderLayout.CENTER);
        JLabel error = new JLabel(" ");
        error.setForeground(Theme.ERROR);
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(error, BorderLayout.CENTER);
        JButton next = new JButton("Choose schedule");
        JButton cancel = new JButton("Cancel");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(cancel);
        actions.add(next);
        footer.add(actions, BorderLayout.EAST);
        content.add(footer, BorderLayout.SOUTH);
        setContentPane(content);
        next.addActionListener(event -> {
            Pet pet = records.selectedPet();
            if (pet == null) {
                error.setText("Select a pet first.");
                return;
            }
            error.setText(" ");
            new DoseForm(this, staff, pet, this::dispose).setVisible(true);
        });
        cancel.addActionListener(event -> dispose());
        getRootPane().setDefaultButton(next);
        getRootPane().registerKeyboardAction(event -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setSize(940, 600);
        setLocationRelativeTo(owner);
        records.activate();
    }

    /** Opens the dose form for the schedule selected in the dashboard. */
    static void recordSelected(Window owner, Staff staff, Pet pet, long scheduleId, Runnable onSaved) {
        new DoseForm(owner, staff, pet, onSaved, scheduleId).setVisible(true);
    }

    private static final class DoseForm extends FormDialog {
        private final Staff staff;
        private final Pet pet;
        private final Runnable onSaved;
        private final VaccinationService service = new VaccinationService();
        private final JComboBox<OngoingSchedule> schedules = new JComboBox<>();
        private final JButton previous = new JButton("Previous");
        private final JButton next = new JButton("Next");
        private final JButton refresh = new JButton("Refresh");
        private final JTextField given = new JTextField(LocalDate.now().toString());
        private final JTextField appointment = new JTextField();
        private final JButton suggest = new JButton("Use suggested date");
        private final JLabel progress = new JLabel(" ");
        private int page;
        private boolean more;
        private boolean busy;
        private boolean refreshRequired;
        private final long requestedScheduleId;

        DoseForm(Window owner, Staff staff, Pet pet, Runnable onSaved) {
            this(owner, staff, pet, onSaved, 0);
        }

        DoseForm(Window owner, Staff staff, Pet pet, Runnable onSaved, long requestedScheduleId) {
            super(owner, "Record dose for " + pet.petName());
            this.staff = staff;
            this.pet = pet;
            this.onSaved = onSaved;
            this.requestedScheduleId = requestedScheduleId;

            DefaultListCellRenderer renderer = new DefaultListCellRenderer();
            schedules.setEnabled(requestedScheduleId <= 0);
            schedules.setRenderer((list, value, index, selected, focus) ->
                    renderer.getListCellRendererComponent(list,
                            value == null ? "" : value.vaccineName() + " (#" + value.id() + ")",
                            index, selected, focus));
            schedules.setPrototypeDisplayValue(new OngoingSchedule(0, "Select an ongoing schedule", 0, 0, 0, 0));
            addField("Schedule", schedules);
            JPanel paging = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            for (JButton button : List.of(previous, next, refresh)) {
                paging.add(button);
            }
            addField("Schedule pages", paging);
            addField("Progress", progress);
            styleInput(given);
            styleInput(appointment);
            addField("Date given (YYYY-MM-DD)", given);
            addField("Next visit (YYYY-MM-DD)", appointment);
            addField("Appointment", suggest);
            saveButton.setText("Record Dose");

            schedules.addActionListener(event -> {
                suggestAppointment(false);
                updateActions();
            });
            previous.addActionListener(event -> load(page - 1));
            next.addActionListener(event -> load(page + 1));
            refresh.addActionListener(event -> {
                if (this.requestedScheduleId > 0) {
                    loadSchedule(this.requestedScheduleId);
                } else {
                    load(page);
                }
            });
            suggest.addActionListener(event -> suggestAppointment(true));
            finishLayout(620, 500);
            if (requestedScheduleId > 0) {
                loadSchedule(requestedScheduleId);
            } else {
                load(0);
            }
        }

        private OngoingSchedule selection() {
            return (OngoingSchedule) schedules.getSelectedItem();
        }

        private void updateActions() {
            OngoingSchedule schedule = selection();
            boolean requestedScheduleSelected = requestedScheduleId <= 0
                    || schedule != null && schedule.id() == requestedScheduleId;
            boolean ready = !busy && !refreshRequired && requestedScheduleSelected && schedule != null;
            boolean needsAppointment = ready && !schedule.finishesWithNextDose();
            saveButton.setEnabled(ready);
            appointment.setEnabled(needsAppointment);
            suggest.setEnabled(needsAppointment);
            previous.setEnabled(!busy && requestedScheduleId <= 0 && page > 0);
            next.setEnabled(!busy && requestedScheduleId <= 0 && more);
            refresh.setEnabled(!busy);
            progress.setText(schedule == null ? " " : "Dose #" + schedule.nextDoseNumber()
                    + " | " + schedule.dosesGiven() + " of " + schedule.requiredDoses() + " given"
                    + (schedule.finishesWithNextDose() ? " | Final dose" : ""));
        }

        private void suggestAppointment(boolean reportInvalidDate) {
            appointment.setText("");
            OngoingSchedule schedule = selection();
            if (schedule == null || schedule.finishesWithNextDose()) {
                return;
            }
            try {
                LocalDate date = parse(given, "date given");
                service.validateDetails(date, schedule.requiredDoses());
                LocalDate suggestion = date.plusDays(Math.max(1, schedule.intervalDays()));
                if (!suggestion.isAfter(VaccinationService.LATEST_DATE)) {
                    appointment.setText(suggestion.toString());
                } else if (reportInvalidDate) {
                    showError("Enter a next appointment within the supported date range.");
                }
            } catch (IllegalArgumentException failure) {
                if (reportInvalidDate) {
                    showError(failure.getMessage());
                }
            }
        }

        private void load(int requestedPage) {
            run(() -> service.ongoing(staff, pet.petId(), requestedPage), rows -> {
                page = requestedPage;
                more = rows.size() > VaccineTypeService.PAGE_SIZE;
                refreshRequired = false;
                schedules.removeAllItems();
                rows.stream().limit(VaccineTypeService.PAGE_SIZE).forEach(schedules::addItem);
                if (rows.isEmpty()) {
                    showStatus(page == 0 ? "This pet has no ongoing schedules." : "No schedules on this page.");
                }
            }, failure -> showError("Could not load schedules. Select Refresh to try again."));
        }

        private void loadSchedule(long scheduleId) {
            run(() -> {
                for (int requestedPage = 0; ; requestedPage++) {
                    List<OngoingSchedule> rows = service.ongoing(staff, pet.petId(), requestedPage);
                    boolean found = rows.stream().limit(VaccineTypeService.PAGE_SIZE)
                            .anyMatch(schedule -> schedule.id() == scheduleId);
                    if (found || rows.size() <= VaccineTypeService.PAGE_SIZE) {
                        return new SchedulePage(requestedPage, rows, found);
                    }
                }
            }, result -> {
                page = result.page();
                more = result.rows().size() > VaccineTypeService.PAGE_SIZE;
                refreshRequired = false;
                schedules.removeAllItems();
                result.rows().stream().limit(VaccineTypeService.PAGE_SIZE).forEach(schedules::addItem);
                if (result.found()) {
                    for (int index = 0; index < schedules.getItemCount(); index++) {
                        if (schedules.getItemAt(index).id() == scheduleId) {
                            schedules.setSelectedIndex(index);
                            break;
                        }
                    }
                } else {
                    showStatus(result.rows().isEmpty()
                            ? "This pet has no ongoing schedules."
                            : "This appointment is no longer ongoing. Refresh the dashboard and choose a current appointment.");
                }
            }, failure -> showError("Could not load the appointment schedule. Select Refresh to try again."));
        }

        private record SchedulePage(int page, List<OngoingSchedule> rows, boolean found) {}

        @Override
        protected void saveRecord() {
            OngoingSchedule schedule = selection();
            if (busy || refreshRequired || schedule == null) {
                return;
            }
            try {
                LocalDate date = parse(given, "date given");
                LocalDate nextDate = schedule.finishesWithNextDose() ? null : parse(appointment, "next visit date");
                service.validateReturnVisit(schedule, date, nextDate);
                run(() -> service.recordNext(staff, schedule, date, nextDate), complete -> {
                    JOptionPane.showMessageDialog(this, complete
                            ? "Vaccination schedule completed."
                            : "Dose recorded. Next appointment: " + nextDate + ".");
                    dispose();
                    onSaved.run();
                }, failure -> {
                    refreshRequired = true;
                    if (failure instanceof SQLException sql && "40001".equals(sql.getSQLState())) {
                        showError("The schedule changed. Refresh and review it before recording a dose.");
                    } else {
                        showError("Could not confirm the save. Verify the record before trying again.");
                    }
                });
            } catch (IllegalArgumentException failure) {
                showError(failure.getMessage());
            }
        }

        private LocalDate parse(JTextField field, String label) {
            try {
                return LocalDate.parse(field.getText().strip());
            } catch (DateTimeParseException failure) {
                throw new IllegalArgumentException("Enter the " + label + " as YYYY-MM-DD.");
            }
        }

        @Override
        public void dispose() {
            if (!busy) {
                super.dispose();
            }
        }

        private <T> void run(Callable<T> action, Consumer<T> success, Consumer<Throwable> failureHandler) {
            busy = true;
            setSaving(true);
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            updateActions();
            new SwingWorker<T, Void>() {
                @Override
                protected T doInBackground() throws Exception {
                    return action.call();
                }

                @Override
                protected void done() {
                    busy = false;
                    setSaving(false);
                    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                    try {
                        success.accept(get());
                    } catch (InterruptedException failure) {
                        Thread.currentThread().interrupt();
                        failureHandler.accept(failure);
                    } catch (ExecutionException failure) {
                        AppLogger.log(Level.WARNING, "Return visit operation failed.", failure.getCause());
                        failureHandler.accept(failure.getCause());
                    } finally {
                        updateActions();
                    }
                }
            }.execute();
        }
    }
}
