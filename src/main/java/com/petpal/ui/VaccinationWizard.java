package com.petpal.ui;

import com.petpal.model.*;
import com.petpal.service.VaccinationService;
import com.petpal.service.VaccineTypeService;
import com.petpal.util.AppLogger;
import com.petpal.util.Theme;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Guides staff through the first vaccination visit and card issuance. */
final class VaccinationWizard extends JDialog {
    private static final String[] STEPS = {
            "Select a client and pet", "Record vaccination details",
            "Set the next appointment", "Review the vaccination card"
    };
    private final Staff staff;
    private final VaccinationService service = new VaccinationService();
    private final ClientsPetsPanel records = new ClientsPetsPanel();
    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);
    private final JLabel heading = new JLabel();
    private final JLabel error = new JLabel(" ");
    private final JTextField given = new JTextField(LocalDate.now().toString(), 12);
    private final JComboBox<VaccineType> vaccines = new JComboBox<>();
    private final JTextField doses = new JTextField(10);
    private final JTextField appointment = new JTextField(12);
    private final JLabel appointmentHint = new JLabel();
    private final JTextArea preview = new JTextArea();
    private final JButton back = new JButton("Back");
    private final JButton next = new JButton("Next");
    private final JButton cancel = new JButton("Cancel");
    private final JButton previousTypes = new JButton("Previous types");
    private final JButton nextTypes = new JButton("More types");
    private Client client;
    private Pet pet;
    private FirstVaccination draft;
    private FirstVaccination details;
    private int step;
    private int vaccinePage;
    private boolean moreTypes;
    private boolean catalogLoaded;
    private boolean busy;

    VaccinationWizard(Window owner, Staff staff) {
        super(owner, "New Vaccination", ModalityType.APPLICATION_MODAL);
        this.staff = staff;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, Theme.SPACE_MEDIUM));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        heading.setFont(Theme.headingFont(22));
        content.add(heading, BorderLayout.NORTH);
        cards.add(records, "0");
        cards.add(detailsPanel(), "1");
        JPanel appointmentPanel = new JPanel(new BorderLayout(0, 12));
        appointmentPanel.add(appointmentHint, BorderLayout.NORTH);
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        dateRow.add(fieldLabel("Next appointment (YYYY-MM-DD)", appointment));
        dateRow.add(appointment);
        appointmentPanel.add(dateRow, BorderLayout.CENTER);
        cards.add(appointmentPanel, "2");

        preview.setEditable(false);
        preview.setMargin(new java.awt.Insets(16, 16, 16, 16));
        preview.setFont(Theme.bodyFont(15));
        preview.setLineWrap(true);
        preview.setWrapStyleWord(true);
        cards.add(new JScrollPane(preview), "3");
        content.add(cards, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        error.setForeground(Theme.ERROR);
        footer.add(error, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        for (JButton button : List.of(cancel, back, next)) {
            button.putClientProperty("JButton.buttonType", "roundRect");
            buttons.add(button);
        }
        footer.add(buttons, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.SOUTH);
        setContentPane(content);

        back.addActionListener(event -> showStep(step - 1));
        next.addActionListener(event -> advance());
        cancel.addActionListener(event -> dispose());
        getRootPane().setDefaultButton(next);
        getRootPane().registerKeyboardAction(event -> {
            if (!busy) {
                dispose();
            }
        }, KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        setSize(940, 600);
        setMinimumSize(new Dimension(760, 510));
        setLocationRelativeTo(owner);
        showStep(0);
        records.activate();
    }

    private JPanel detailsPanel() {
        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        vaccines.setPrototypeDisplayValue(new VaccineType(0, "Select a vaccine type", null, 1, 0));
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        vaccines.setRenderer((list, value, index, selected, focus) ->
                renderer.getListCellRendererComponent(
                        list, value == null ? "" : value.name(), index, selected, focus));
        vaccines.addActionListener(event -> {
            VaccineType type = (VaccineType) vaccines.getSelectedItem();
            if (type != null) {
                doses.setText(Integer.toString(type.doses()));
            }
        });
        previousTypes.addActionListener(event -> loadTypes(vaccinePage - 1));
        nextTypes.addActionListener(event -> loadTypes(vaccinePage + 1));
        JPanel vaccineRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        vaccineRow.add(fieldLabel("Vaccine type", vaccines));
        vaccineRow.add(vaccines);
        vaccineRow.add(previousTypes);
        vaccineRow.add(nextTypes);
        fields.add(vaccineRow);
        fields.add(row("Vaccination date (YYYY-MM-DD)", given));
        fields.add(row("Required doses", doses));
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(fields, BorderLayout.NORTH);
        return panel;
    }

    private JPanel row(String label, JTextField field) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row.add(fieldLabel(label, field));
        row.add(field);
        return row;
    }

    private JLabel fieldLabel(String text, JComponent field) {
        JLabel label = new JLabel(text);
        label.setLabelFor(field);
        return label;
    }

    private void showStep(int index) {
        step = index;
        heading.setText((index + 1) + " of " + STEPS.length + "   " + STEPS[index]);
        error.setText(" ");
        layout.show(cards, Integer.toString(index));
        next.setText(index == 3 ? "Save and Issue Card" : "Next");
        setBusy(false);
    }

    private void advance() {
        error.setText(" ");
        try {
            switch (step) {
                case 0 -> selectPet();
                case 1 -> recordDetails();
                case 2 -> reviewCard();
                case 3 -> issueCard();
                default -> throw new IllegalStateException("Invalid wizard step.");
            }
        } catch (IllegalArgumentException failure) {
            error.setText(failure.getMessage());
        }
    }

    private void selectPet() {
        Client selectedClient = records.selectedClient();
        Pet selectedPet = records.selectedPet();
        if (selectedClient == null || selectedPet == null || selectedPet.clientId() != selectedClient.clientId()) {
            throw new IllegalArgumentException("Select a client and one of their pets.");
        }
        client = selectedClient;
        pet = selectedPet;
        showStep(1);
        if (!catalogLoaded) {
            loadTypes(0);
        }
    }

    private void recordDetails() {
        VaccineType type = (VaccineType) vaccines.getSelectedItem();
        if (type == null) {
            throw new IllegalArgumentException("Select a vaccine type. Go back and return to retry loading the list.");
        }
        LocalDate date = parseDate(given, "vaccination date");
        int count;
        try {
            count = Integer.parseInt(doses.getText().strip());
        } catch (NumberFormatException failure) {
            throw new IllegalArgumentException("Enter a whole number for required doses.");
        }
        service.validateDetails(date, count);
        FirstVaccination updated = new FirstVaccination(pet.petId(), type.id(), count, date, null);
        if (count == 1) {
            appointment.setText("");
            appointmentHint.setText("Dose 1 completes this schedule. No next appointment is needed.");
        } else {
            if (!updated.equals(details)) {
                LocalDate suggestion = date.plusDays(Math.max(1, type.intervalDays()));
                appointment.setText(suggestion.isAfter(VaccinationService.LATEST_DATE) ? "" : suggestion.toString());
            }
            appointmentHint.setText("Confirm the suggested next appointment or enter a different date.");
        }
        details = updated;
        appointment.setEnabled(count > 1);
        showStep(2);
    }

    private void reviewCard() {
        LocalDate nextDate = details.requiredDoses() == 1 ? null : parseDate(appointment, "next appointment");
        draft = new FirstVaccination(details.petId(), details.vaccineId(), details.requiredDoses(),
                details.dateGiven(), nextDate);
        service.validate(draft);
        VaccineType type = (VaccineType) vaccines.getSelectedItem();
        preview.setText("""
                Vaccination card

                Client: %s
                Pet: %s
                Vaccine: %s
                Vaccination date: %s
                Dose: 1 of %d
                Next appointment: %s
                Schedule: %s
                """.formatted(client.fullName(), pet.petName(), type.name(), draft.dateGiven(),
                draft.requiredDoses(), nextDate == null ? "None" : nextDate,
                nextDate == null ? "Completed" : "Ongoing"));
        preview.setCaretPosition(0);
        showStep(3);
    }

    private LocalDate parseDate(JTextField field, String label) {
        try {
            return LocalDate.parse(field.getText().strip());
        } catch (DateTimeParseException failure) {
            throw new IllegalArgumentException("Enter the " + label + " as YYYY-MM-DD.");
        }
    }

    private void loadTypes(int requestedPage) {
        setBusy(true);
        error.setText("Loading vaccine types...");
        run(() -> service.choices(staff, requestedPage), items -> {
            vaccinePage = requestedPage;
            catalogLoaded = true;
            moreTypes = items.size() > VaccineTypeService.PAGE_SIZE;
            vaccines.removeAllItems();
            items.stream().limit(VaccineTypeService.PAGE_SIZE).forEach(vaccines::addItem);
            error.setText(items.isEmpty() ? "No vaccine types on this page." : " ");
        }, "Could not load vaccine types. Use the page controls or go back and return to retry.");
    }

    private void issueCard() {
        setBusy(true);
        error.setText("Issuing vaccination card...");
        run(() -> service.issue(staff, draft), id -> {
            String message = "Vaccination card issued. Schedule #" + id + ".";
            if (draft.requiredDoses() == 1) {
                message += " Vaccination schedule completed.";
            }
            JOptionPane.showMessageDialog(this, message);
            dispose();
        }, "Could not confirm issuance. Check MySQL and review the records before retrying.");
    }

    private void setBusy(boolean value) {
        busy = value;
        setDefaultCloseOperation(value ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        back.setEnabled(!value && step > 0);
        cancel.setEnabled(!value);
        next.setEnabled(!value);
        vaccines.setEnabled(!value);
        previousTypes.setEnabled(!value && vaccinePage > 0);
        nextTypes.setEnabled(!value && moreTypes);
    }

    private <T> void run(Callable<T> operation, Consumer<T> success, String failureMessage) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                try {
                    success.accept(get());
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    error.setText(failureMessage);
                } catch (ExecutionException failure) {
                    AppLogger.log(Level.WARNING, failureMessage, failure.getCause());
                    error.setText(failureMessage);
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }
}
