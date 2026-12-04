package com.petpal.ui;

import com.petpal.model.Appointment;
import com.petpal.service.ClinicOverviewService;
import com.petpal.service.ClinicOverviewService.Filter;
import com.petpal.util.AppLogger;
import com.petpal.util.Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;

/** Appointment queue with date filters and 50-row pages. */
final class AppointmentsPanel extends JPanel {
    private final ClinicOverviewService service = new ClinicOverviewService();
    private final JComboBox<Filter> filters = new JComboBox<>(Filter.values());
    private final JButton refresh = new JButton("Refresh");
    private final JButton previous = new JButton("Previous");
    private final JButton next = new JButton("Next");
    private final JLabel status = new JLabel(" ");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Date", "Pet", "Client", "Vaccine", "Schedule", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private int page;
    private boolean more;
    private boolean loading;

    AppointmentsPanel() {
        super(new BorderLayout(0, Theme.SPACE_MEDIUM));
        setOpaque(false);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SMALL, 0));
        toolbar.setOpaque(false);
        JLabel filterLabel = new JLabel("Show appointments");
        filterLabel.setLabelFor(filters);
        toolbar.add(filterLabel);
        toolbar.add(filters);
        toolbar.add(refresh);
        add(toolbar, BorderLayout.NORTH);

        JTable table = ClientsPetsPanel.createTable(model);
        table.getColumnModel().getColumn(3).setPreferredWidth(140);
        TableCellRenderer base = table.getDefaultRenderer(Object.class);
        table.getColumnModel().getColumn(5).setCellRenderer((source, value, selected, focus, row, column) -> {
            Component cell = base.getTableCellRendererComponent(source, value, selected, focus, row, column);
            cell.setForeground(switch (String.valueOf(value)) {
                case "Overdue" -> Theme.ERROR;
                case "Today" -> Theme.ACCENT_TEXT;
                default -> Theme.SUCCESS;
            });
            return cell;
        });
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
        filters.addActionListener(event -> load(0));
        refresh.addActionListener(event -> load(page));
        previous.addActionListener(event -> load(page - 1));
        next.addActionListener(event -> load(page + 1));
        updateActions();
    }

    void activate() {
        load(0);
    }

    private void load(int requestedPage) {
        if (loading) {
            return;
        }
        Filter filter = (Filter) filters.getSelectedItem();
        LocalDate today = LocalDate.now();
        page = requestedPage;
        loading = true;
        more = false;
        model.setRowCount(0);
        status.setForeground(Theme.MUTED_TEXT);
        status.setText("Loading appointments...");
        updateActions();
        new SwingWorker<List<Appointment>, Void>() {
            @Override
            protected List<Appointment> doInBackground() throws Exception {
                return service.appointments(filter, today, requestedPage);
            }

            @Override
            protected void done() {
                try {
                    List<Appointment> rows = get();
                    more = rows.size() > ClinicOverviewService.PAGE_SIZE;
                    rows.stream().limit(ClinicOverviewService.PAGE_SIZE).forEach(row -> {
                        String label = row.date().isBefore(today) ? "Overdue"
                                : row.date().equals(today) ? "Today" : "Upcoming";
                        model.addRow(new Object[]{row.date(), row.pet(), row.client(), row.vaccine(),
                                "#" + row.scheduleId(), label});
                    });
                    status.setText(rows.isEmpty() ? "No appointments on this page" : "Page " + (page + 1));
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    showError(failure);
                } catch (ExecutionException failure) {
                    showError(failure.getCause());
                } finally {
                    loading = false;
                    updateActions();
                }
            }
        }.execute();
    }

    private void updateActions() {
        filters.setEnabled(!loading);
        refresh.setEnabled(!loading);
        previous.setEnabled(!loading && page > 0);
        next.setEnabled(!loading && more);
    }

    private void showError(Throwable cause) {
        AppLogger.log(Level.WARNING, "Could not load appointments.", cause);
        status.setForeground(Theme.ERROR);
        status.setText("Could not load appointments. Select Refresh to try again.");
    }
}
