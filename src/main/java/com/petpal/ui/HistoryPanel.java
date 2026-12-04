package com.petpal.ui;

import com.petpal.dao.ActivityDAO;
import com.petpal.dao.ReportDAO;
import com.petpal.dao.ReportDAO.Filter;
import com.petpal.model.Staff;
import com.petpal.util.AppLogger;
import com.petpal.util.Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Displays paged vaccination reports or the administrator activity log. */
final class HistoryPanel extends JPanel {
    private static final int PAGE_SIZE = 50;
    private final ReportDAO reports = new ReportDAO();
    private final ActivityDAO activity = new ActivityDAO();
    private final Staff staff;
    private final boolean audit;
    private final JTextField pet = new JTextField(12);
    private final JTextField vaccine = new JTextField(12);
    private final JTextField from = new JTextField(10);
    private final JTextField through = new JTextField(10);
    private final JButton apply = new JButton("Apply filters");
    private final JButton export = new JButton("Export CSV");
    private final JButton previous = new JButton("Previous");
    private final JButton next = new JButton("Next");
    private final JLabel status = new JLabel(" ");
    private final DefaultTableModel model;
    private Filter activeFilter = new Filter("", null, "", null, null);
    private int page;
    private boolean more;
    private boolean busy;
    private boolean loaded;

    HistoryPanel(Staff staff, boolean audit) {
        super(new BorderLayout(0, Theme.SPACE_MEDIUM));
        this.staff = staff;
        this.audit = audit;
        setOpaque(false);
        List<String> headings = audit ? List.of("Time", "Staff", "Action", "Details") : ReportDAO.HEADERS;
        model = new DefaultTableModel(headings.toArray(), 0) {
            @Override public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = ClientsPetsPanel.createTable(model);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < headings.size(); i++) {
            int width = audit ? (i == 3 ? 320 : 175)
                    : switch (i) {
                        case 1, 2, 3 -> 150;
                        case 6, 8 -> 110;
                        default -> 75;
                    };
            table.getColumnModel().getColumn(i).setPreferredWidth(width);
        }
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(apply);
        if (audit) {
            apply.setText("Refresh");
        } else {
            JPanel fields = new JPanel(new GridLayout(2, 2, 8, 6));
            fields.setOpaque(false);
            fields.add(field("Pet name or #ID", pet));
            fields.add(field("Vaccine name", vaccine));
            fields.add(field("From (YYYY-MM-DD)", from));
            fields.add(field("Through (YYYY-MM-DD)", through));
            toolbar.add(fields, BorderLayout.NORTH);
            actions.add(export);
        }
        toolbar.add(actions, BorderLayout.SOUTH);
        add(toolbar, BorderLayout.NORTH);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(status, BorderLayout.CENTER);
        JPanel paging = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        paging.setOpaque(false);
        paging.add(previous);
        paging.add(next);
        footer.add(paging, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        apply.addActionListener(event -> apply());
        for (JTextField input : List.of(pet, vaccine, from, through)) {
            input.addActionListener(event -> apply());
        }
        previous.addActionListener(event -> load(page - 1));
        next.addActionListener(event -> load(page + 1));
        export.addActionListener(event -> export());
        updateActions();
    }

    void activate() {
        load(0);
    }

    private JPanel field(String text, JTextField input) {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setOpaque(false);
        JLabel label = new JLabel(text);
        label.setLabelFor(input);
        panel.add(label, BorderLayout.WEST);
        panel.add(input, BorderLayout.CENTER);
        return panel;
    }

    private void apply() {
        if (busy) {
            return;
        }
        try {
            if (!audit) {
                LocalDate start = date(from.getText(), "From");
                LocalDate end = date(through.getText(), "Through");
                if (start != null && end != null && start.isAfter(end)) {
                    throw new IllegalArgumentException("The From date must be on or before the Through date.");
                }
                String petText = pet.getText().strip();
                Long petId = petText.startsWith("#") ? petId(petText.substring(1)) : null;
                activeFilter = new Filter(petId == null ? petText : "", petId,
                        vaccine.getText().strip(), start, end);
            }
            load(0);
        } catch (IllegalArgumentException failure) {
            setStatus(failure.getMessage(), true);
        }
    }

    private long petId(String input) {
        try {
            long id = Long.parseLong(input);
            if (id > 0 && id <= 4_294_967_295L) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // Report invalid IDs through the same form message.
        }
        throw new IllegalArgumentException("Enter a valid pet ID after #.");
    }

    private LocalDate date(String input, String field) {
        if (input.isBlank()) {
            return null;
        }
        try {
            LocalDate value = LocalDate.parse(input.strip());
            if (value.getYear() >= 1000 && value.getYear() <= 9999) {
                return value;
            }
        } catch (DateTimeParseException ignored) {
            // Report invalid or unsupported dates through the same form message.
        }
        throw new IllegalArgumentException(field + " must be a date in YYYY-MM-DD format.");
    }

    private void load(int requested) {
        if (busy || requested < 0) {
            return;
        }
        Filter filter = activeFilter;
        long offset = (long) requested * PAGE_SIZE;
        loaded = false;
        model.setRowCount(0);
        run(() -> audit ? activity.page(staff, offset, PAGE_SIZE + 1)
                : reports.page(filter, offset, PAGE_SIZE + 1), rows -> {
            page = requested;
            more = rows.size() > PAGE_SIZE;
            rows.stream().limit(PAGE_SIZE).forEach(model::addRow);
            loaded = true;
            setStatus(rows.isEmpty() ? "No records on this page" : "Page " + (page + 1), false);
        }, "Loading records...", "Could not load records. Try again.");
    }

    private void export() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("vaccination-history.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath().toAbsolutePath();
        if (!target.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".csv")) {
            target = target.resolveSibling(target.getFileName() + ".csv");
        }
        boolean replace = Files.exists(target);
        if (replace && JOptionPane.showConfirmDialog(this, "Replace the existing CSV file?", "Export CSV",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        Path destination = target;
        Filter filter = activeFilter;
        run(() -> {
            writeCsv(destination, filter, replace);
            return null;
        }, ignored -> setStatus("CSV saved to " + destination.getFileName(), false),
                "Exporting all matching rows...", "Could not export the CSV. Check the destination and try again.");
    }

    private void writeCsv(Path destination, Filter filter, boolean replace) throws Exception {
        Path temporary = Files.createTempFile(destination.getParent(), "petpal-report-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                csvLine(writer, ReportDAO.HEADERS.toArray(String[]::new));
                reports.stream(filter, row -> csvLine(writer, row));
            }
            if (replace) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(temporary, destination);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private void csvLine(BufferedWriter writer, String[] cells) throws IOException {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                writer.write(',');
            }
            String cell = cells[i] == null ? "" : cells[i];
            String trimmed = cell.stripLeading();
            if ((!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
                    || cell.startsWith("\t") || cell.startsWith("\r") || cell.startsWith("\n")) {
                cell = "'" + cell;
            }
            writer.write("\"" + cell.replace("\"", "\"\"") + "\"");
        }
        writer.write("\r\n");
    }

    private <T> void run(Callable<T> work, Consumer<T> success, String working, String error) {
        busy = true;
        updateActions();
        setStatus(working, false);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override protected void done() {
                try {
                    success.accept(get());
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    setStatus(error, true);
                } catch (ExecutionException failure) {
                    AppLogger.log(Level.WARNING, error, failure.getCause());
                    setStatus(error, true);
                } finally {
                    busy = false;
                    updateActions();
                }
            }
        }.execute();
    }

    private void setStatus(String text, boolean error) {
        status.setForeground(error ? Theme.ERROR : Theme.MUTED_TEXT);
        status.setText(text);
    }

    private void updateActions() {
        apply.setEnabled(!busy);
        export.setEnabled(!busy && loaded);
        previous.setEnabled(!busy && page > 0);
        next.setEnabled(!busy && loaded && more);
        for (JTextField input : List.of(pet, vaccine, from, through)) {
            input.setEnabled(!busy);
        }
    }
}
