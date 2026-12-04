package com.petpal.ui;

import com.petpal.model.Staff;
import com.petpal.model.VaccineType;
import com.petpal.service.VaccineTypeService;
import com.petpal.util.AppLogger;
import com.petpal.util.Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Administrator workspace for maintaining the vaccine catalog. */
final class VaccineTypesPanel extends JPanel {
    private final Staff staff;
    private final VaccineTypeService service = new VaccineTypeService();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Vaccine type", "Default doses", "Interval (days)", "Description"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = ClientsPetsPanel.createTable(model);
    private final JButton add = new JButton("Add vaccine type");
    private final JButton edit = new JButton("Edit");
    private final JButton delete = new JButton("Delete");
    private final JButton previous = new JButton("Previous");
    private final JButton next = new JButton("Next");
    private final JLabel status = new JLabel(" ");
    private List<VaccineType> entries = List.of();
    private int page;
    private boolean more;
    private boolean busy;

    VaccineTypesPanel(Staff staff) {
        super(new BorderLayout(0, Theme.SPACE_MEDIUM));
        this.staff = staff;
        setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SMALL, 0));
        actions.setOpaque(false);
        for (JButton button : List.of(add, edit, delete)) {
            button.putClientProperty("JButton.buttonType", "roundRect");
            actions.add(button);
        }
        add(actions, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(3).setPreferredWidth(260);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(status, BorderLayout.CENTER);
        JPanel paging = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SMALL, 0));
        paging.setOpaque(false);
        paging.add(previous);
        paging.add(next);
        footer.add(paging, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        add.addActionListener(event -> new Editor(null).setVisible(true));
        edit.addActionListener(event -> {
            VaccineType selected = selected();
            if (selected != null) {
                new Editor(selected).setVisible(true);
            }
        });
        delete.addActionListener(event -> deleteSelected());
        previous.addActionListener(event -> load(page - 1));
        next.addActionListener(event -> load(page + 1));
        table.getSelectionModel().addListSelectionListener(event -> updateActions());
        updateActions();
    }

    void activate() {
        load(page);
    }

    private void load(int requestedPage) {
        if (busy) {
            return;
        }
        setBusy(true);
        status.setText("Loading vaccine types...");
        run(() -> service.list(staff, requestedPage), rows -> {
            if (rows.isEmpty() && requestedPage > 0) {
                setBusy(false);
                load(requestedPage - 1);
                return;
            }
            page = requestedPage;
            more = rows.size() > VaccineTypeService.PAGE_SIZE;
            entries = List.copyOf(rows.subList(0, Math.min(rows.size(), VaccineTypeService.PAGE_SIZE)));
            model.setRowCount(0);
            for (VaccineType row : entries) {
                model.addRow(new Object[]{row.name(), row.doses(), row.intervalDays(), row.description()});
            }
            status.setText(entries.isEmpty() ? "No vaccine types" : "Page " + (page + 1));
            setBusy(false);
        }, message -> {
            status.setText("Could not load vaccine types");
            setBusy(false);
            showMessage(message, JOptionPane.ERROR_MESSAGE);
        });
    }

    private VaccineType selected() {
        int row = table.getSelectedRow();
        return row < 0 || row >= entries.size() ? null : entries.get(row);
    }

    private void deleteSelected() {
        VaccineType vaccine = selected();
        if (vaccine == null || JOptionPane.showConfirmDialog(this,
                "Delete the selected vaccine type?", "Delete vaccine type",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        setBusy(true);
        run(() -> {
            service.delete(staff, vaccine.id());
            return null;
        }, ignored -> {
            setBusy(false);
            showMessage("Vaccine type deleted.", JOptionPane.INFORMATION_MESSAGE);
            load(page);
        }, message -> {
            setBusy(false);
            showMessage(message, JOptionPane.ERROR_MESSAGE);
        });
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        updateActions();
    }

    private void updateActions() {
        add.setEnabled(!busy);
        edit.setEnabled(!busy && selected() != null);
        delete.setEnabled(edit.isEnabled());
        previous.setEnabled(!busy && page > 0);
        next.setEnabled(!busy && more);
    }

    private void showMessage(String message, int kind) {
        if (isShowing()) {
            JOptionPane.showMessageDialog(this, message, "Vaccine types", kind);
        }
    }

    private static <T> void run(Callable<T> operation, Consumer<T> success, Consumer<String> failure) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                T result;
                try {
                    result = get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    failure.accept("The operation was interrupted. Refresh the catalog before trying again.");
                    return;
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    AppLogger.log(Level.WARNING, "Vaccine catalog operation failed.", cause);
                    failure.accept(errorMessage(cause));
                    return;
                }
                success.accept(result);
            }
        }.execute();
    }

    private static String errorMessage(Throwable cause) {
        if (cause instanceof SecurityException) {
            return "Only administrators can manage vaccine types.";
        }
        if (cause instanceof SQLException sql) {
            if (sql.getErrorCode() == 1062) {
                return "A vaccine type with that name already exists.";
            }
            if (sql.getErrorCode() == 1451) {
                return "This vaccine type is linked to a vaccination schedule and cannot be deleted.";
            }
            if ("02000".equals(sql.getSQLState())) {
                return "This entry may have changed. Reopen Vaccine Types to refresh the catalog.";
            }
        }
        return "Could not complete the operation. Check MySQL and try again.";
    }

    private final class Editor extends FormDialog {
        private final JTextField name = new JTextField();
        private final JTextField description = new JTextField();
        private final JTextField doses = new JTextField("1");
        private final JTextField days = new JTextField("0");
        private final long id;

        private Editor(VaccineType vaccine) {
            super(SwingUtilities.getWindowAncestor(VaccineTypesPanel.this),
                    vaccine == null ? "Add vaccine type" : "Edit vaccine type");
            id = vaccine == null ? 0 : vaccine.id();
            if (vaccine != null) {
                name.setText(vaccine.name());
                description.setText(vaccine.description());
                doses.setText(Integer.toString(vaccine.doses()));
                days.setText(Integer.toString(vaccine.intervalDays()));
            }
            for (JTextField field : List.of(name, description, doses, days)) {
                styleInput(field);
            }
            addField("Name", name);
            addField("Default doses", doses);
            addField("Interval (days)", days);
            addField("Description (optional)", description);
            finishLayout(570, 380);
        }

        @Override
        protected void saveRecord() {
            VaccineType draft;
            try {
                draft = service.draft(id, name.getText(), description.getText(), doses.getText(), days.getText());
            } catch (IllegalArgumentException exception) {
                showError(exception.getMessage());
                return;
            }
            setSaving(true);
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            run(() -> {
                service.save(staff, draft);
                return null;
            }, ignored -> {
                super.dispose();
                showMessage("Vaccine type saved.", JOptionPane.INFORMATION_MESSAGE);
                load(page);
            }, message -> {
                setSaving(false);
                setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                showError(message);
            });
        }

        @Override
        public void dispose() {
            if (getDefaultCloseOperation() != DO_NOTHING_ON_CLOSE) {
                super.dispose();
            }
        }
    }
}
