package com.petpal.ui;

import com.petpal.model.Pet;
import com.petpal.model.Staff;
import com.petpal.model.VaccinationCard;
import com.petpal.service.VaccinationService;
import com.petpal.service.VaccineTypeService;
import com.petpal.util.AppLogger;
import com.petpal.util.Theme;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.print.PrinterJob;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Lets staff select an issued card and send it to a printer. */
final class PrintCardDialog extends JDialog {
    private final ClientsPetsPanel records = new ClientsPetsPanel();

    PrintCardDialog(Window owner, Staff staff) {
        super(owner, "Print Vaccination Card", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, Theme.SPACE_MEDIUM));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        content.add(records, BorderLayout.CENTER);
        JLabel status = new JLabel("Select the pet whose card you want to print.");
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(status, BorderLayout.CENTER);
        JButton choose = new JButton("Choose issued card");
        JButton cancel = new JButton("Close");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(cancel);
        actions.add(choose);
        footer.add(actions, BorderLayout.EAST);
        content.add(footer, BorderLayout.SOUTH);
        setContentPane(content);
        choose.addActionListener(event -> {
            Pet pet = records.selectedPet();
            if (pet == null) {
                status.setText("Select a pet first.");
                status.setForeground(Theme.ERROR);
                return;
            }
            status.setText(" ");
            new CardPicker(this, staff, pet).setVisible(true);
        });
        cancel.addActionListener(event -> dispose());
        getRootPane().setDefaultButton(choose);
        getRootPane().registerKeyboardAction(event -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setSize(940, 600);
        setLocationRelativeTo(owner);
        records.activate();
    }

    private static final class CardPicker extends FormDialog {
        private final VaccinationService service = new VaccinationService();
        private final Staff staff;
        private final Pet pet;
        private final JComboBox<VaccinationCard.Choice> cards = new JComboBox<>();
        private final JButton previous = new JButton("Previous");
        private final JButton next = new JButton("Next");
        private final JButton refresh = new JButton("Refresh");
        private int page;
        private boolean more;
        private boolean busy;

        CardPicker(Window owner, Staff staff, Pet pet) {
            super(owner, "Issued cards for " + pet.petName());
            this.staff = staff;
            this.pet = pet;
            cards.setPrototypeDisplayValue(new VaccinationCard.Choice(0, "Select a vaccination card", "ONGOING"));
            addField("Issued card", cards);
            JPanel paging = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            for (JButton button : List.of(previous, next, refresh)) {
                paging.add(button);
            }
            addField("Card pages", paging);
            previous.addActionListener(event -> load(page - 1));
            next.addActionListener(event -> load(page + 1));
            refresh.addActionListener(event -> load(page));
            cards.addActionListener(event -> updateActions());
            saveButton.setText("Print");
            finishLayout(620, 260);
            load(0);
        }

        private void load(int requestedPage) {
            run(() -> service.issuedCards(staff, pet.petId(), requestedPage), rows -> {
                page = requestedPage;
                more = rows.size() > VaccineTypeService.PAGE_SIZE;
                cards.removeAllItems();
                rows.stream().limit(VaccineTypeService.PAGE_SIZE).forEach(cards::addItem);
                showStatus(rows.isEmpty() ? "No issued cards on this page." : "Page " + (page + 1));
            }, "Could not load issued cards. Select Refresh to retry.", "Loading issued cards...");
        }

        @Override
        protected void saveRecord() {
            VaccinationCard.Choice choice = (VaccinationCard.Choice) cards.getSelectedItem();
            if (!busy && choice != null) {
                run(() -> service.card(staff, pet.petId(), choice.id()), this::choosePrinter,
                        "Could not load this card. Refresh the list and try again.", "Loading card...");
            }
        }

        private void choosePrinter(VaccinationCard card) {
            try {
                if (PrinterJob.lookupPrintServices().length == 0) {
                    showError("No printer is available.");
                    return;
                }
                PrinterJob job = PrinterJob.getPrinterJob();
                job.setJobName("PetPal vaccination card " + card.id());
                job.setPrintable(new VaccinationCardPrintout(card));
                if (job.printDialog()) {
                    run(() -> {
                        job.print();
                        return null;
                    }, ignored -> showStatus("Card sent to printer."),
                            "Could not print. Check the printer and paper size.", "Sending card to printer...");
                }
            } catch (RuntimeException failure) {
                AppLogger.log(Level.WARNING, "Could not open the printer dialog.", failure);
                showError("Could not open the printer dialog.");
            }
        }

        private void updateActions() {
            previous.setEnabled(!busy && page > 0);
            next.setEnabled(!busy && more);
            refresh.setEnabled(!busy);
            saveButton.setEnabled(!busy && cards.getSelectedItem() != null);
        }

        @Override
        public void dispose() {
            if (!busy) {
                super.dispose();
            }
        }

        private <T> void run(Callable<T> task, Consumer<T> success, String failureText, String workingText) {
            busy = true;
            setSaving(true);
            showStatus(workingText);
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            updateActions();
            new SwingWorker<T, Void>() {
                @Override
                protected T doInBackground() throws Exception {
                    return task.call();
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
                        showError(failureText);
                    } catch (ExecutionException failure) {
                        Throwable cause = failure.getCause();
                        AppLogger.log(Level.WARNING, failureText, cause);
                        if (cause instanceof SQLException sql && "02000".equals(sql.getSQLState())) {
                            showError("This card is no longer available. Refresh the list.");
                        } else {
                            showError(failureText);
                        }
                    } finally {
                        updateActions();
                    }
                }
            }.execute();
        }
    }
}
