package com.petpal.ui;

import com.petpal.model.Appointment;
import com.petpal.model.Client;
import com.petpal.model.DashboardTotals;
import com.petpal.model.Pet;
import com.petpal.model.Staff;
import com.petpal.model.VaccinationCard;
import com.petpal.service.ClientService;
import com.petpal.service.ClinicOverviewService;
import com.petpal.service.ClinicOverviewService.Filter;
import com.petpal.service.PetService;
import com.petpal.service.VaccinationService;
import com.petpal.ui.components.*;
import com.petpal.util.AppLogger;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.print.PrinterJob;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;

import static com.petpal.util.Theme.Desk.*;
import static com.petpal.ui.components.PillLabel.Tone.*;

/** Screenshot-based dashboard using the existing clinic services. */
final class DashboardPanel extends JPanel {
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM d");
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("EEEE, MMMM d");
    private final ClinicOverviewService overview = new ClinicOverviewService();
    private final VaccinationService vaccinations = new VaccinationService();
    private final ClientService clients = new ClientService();
    private final PetService pets = new PetService();
    private final Staff staff;
    private final JLabel subtitle = label(" ", Weight.REGULAR, BODY, true);
    private final JLabel notice = label(" ", Weight.REGULAR, SMALL_TEXT, true);
    private final StatCard vaccinated = new StatCard("Vaccinated today", "On track", SUCCESS);
    private final StatCard ongoing = new StatCard("Ongoing schedules", "In progress", WARNING);
    private final StatCard overdue = new StatCard("Overdue visits", "Needs a call", DANGER);
    private final StatCard completed = new StatCard("Completed", "All doses done", SUCCESS);
    private final SearchField search = new SearchField("Search pet, client or number");
    private final Map<Filter, FilterPill> filters = new LinkedHashMap<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"PET", "VACCINE", "DOSE", "DATE", "STATUS"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final ZebraTable table = new ZebraTable(model);
    private final JScrollPane appointmentScroll = new JScrollPane(table);
    private final RoundedPanel preview = new RoundedPanel(new BorderLayout(0, SMALL), RoundedPanel.Style.PREVIEW, GAP);
    private final PrimaryButton record = new PrimaryButton("Record next dose");
    private final OutlineButton print = new OutlineButton("Print");
    private List<Visit> visits = List.of();
    private List<Visit> visible = List.of();
    private Filter filter = Filter.TODAY;
    private LocalDate today = LocalDate.now();
    private SwingWorker<Snapshot, Void> worker;
    private boolean printing;
    private String appointmentNotice = " ";

    DashboardPanel(Staff staff) {
        super(new BorderLayout());
        this.staff = staff;
        setOpaque(false);
        GradientPanel background = new GradientPanel(new BorderLayout(0, SECTION), false);
        background.setBorder(BorderFactory.createEmptyBorder(PAD_Y, PAD_X, PAD_Y, PAD_X));
        JPanel top = transparent(new BorderLayout(0, SECTION));
        top.add(header(), BorderLayout.NORTH);
        JPanel stats = transparent(new GridLayout(1, 4, GAP, 0));
        for (StatCard card : List.of(vaccinated, ongoing, overdue, completed)) {
            stats.add(card);
        }
        top.add(stats, BorderLayout.CENTER);
        background.add(top, BorderLayout.NORTH);

        JPanel queue = appointments();
        JPanel card = cardPreview();
        JPanel details = transparent(new GridBagLayout());
        new com.petpal.ui.util.Breakpoints(this, size -> {
            boolean compact = size == com.petpal.ui.util.Breakpoints.Size.COMPACT;
            stats.setLayout(new GridLayout(compact ? 2 : 1, compact ? 2 : 4, GAP, GAP));
            details.removeAll();
            GridBagConstraints c = new GridBagConstraints(); c.fill=GridBagConstraints.HORIZONTAL; c.anchor=GridBagConstraints.NORTHWEST;
            c.weightx=compact?1:(size==com.petpal.ui.util.Breakpoints.Size.WIDE?1.5:1.3); c.gridx=0;c.gridy=0;c.insets=new Insets(0,0,compact?SECTION:0,compact?0:SECTION); details.add(queue,c);
            c.gridx=compact?0:1;c.gridy=compact?1:0;c.weightx=1;c.insets=new Insets(0,0,0,0);details.add(card,c);
            c.gridx=0;c.gridy=2;c.weighty=1;details.add(Box.createVerticalGlue(),c);
            details.revalidate(); background.revalidate();
        });
        background.add(details, BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(background);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(GAP);
        add(scroll);
        details.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent event) {
                details.revalidate();
                background.revalidate();
                scroll.revalidate();
            }
        });
        renderPreview(null);
    }

    private JPanel header() {
        JPanel greeting = transparent(new BorderLayout(0, SMALL / 2));
        String first = staff.fullName().strip().split("\\s+", 2)[0];
        greeting.add(label("Good morning, " + first, Weight.MEDIUM, TITLE, false), BorderLayout.NORTH);
        subtitle.setText(LONG_DATE.format(today));
        greeting.add(subtitle, BorderLayout.SOUTH);
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PrimaryButton create = new PrimaryButton("+ New Vaccination");
        create.addActionListener(event -> {
            new VaccinationWizard(SwingUtilities.getWindowAncestor(this), staff).setVisible(true);
            activate();
        });
        actions.add(search);
        actions.add(Box.createHorizontalStrut(HEADER_CONTROL_GAP));
        actions.add(create);

        JPanel header = transparent(new BorderLayout(HEADER_CONTROL_GAP, HEADER_CONTROL_GAP));
        header.add(greeting, BorderLayout.WEST); header.add(actions, BorderLayout.EAST);
        new com.petpal.ui.util.Breakpoints(this, size -> {
            boolean compact=size==com.petpal.ui.util.Breakpoints.Size.COMPACT;
            header.removeAll(); header.add(greeting, compact?BorderLayout.NORTH:BorderLayout.WEST); header.add(actions,compact?BorderLayout.SOUTH:BorderLayout.EAST);
            create.setText(compact?"+ New":"+ New Vaccination");header.revalidate();
        });

        search.input().setToolTipText("Filter the displayed appointments by pet, client, contact number or schedule number.");
        search.input().getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { applySearch(); }
            @Override public void removeUpdate(DocumentEvent event) { applySearch(); }
            @Override public void changedUpdate(DocumentEvent event) { applySearch(); }
        });
        return header;
    }

    private JPanel appointments() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, SMALL), RoundedPanel.Style.CARD, SECTION);
        JPanel title = transparent(new BorderLayout(SMALL, 0));
        JLabel heading = label("Upcoming appointments", Weight.MEDIUM, HEADING, false);
        Dimension headingSize = heading.getPreferredSize();
        heading.setPreferredSize(headingSize);
        heading.setMinimumSize(headingSize);
        title.add(heading, BorderLayout.WEST);
        JPanel choices = transparent(new FlowLayout(FlowLayout.RIGHT, SMALL / 2, 0));
        addFilter(choices, Filter.TODAY, "Today");
        addFilter(choices, Filter.THIS_WEEK, "This week");
        addFilter(choices, Filter.OVERDUE, "Overdue");
        addFilter(choices, Filter.UPCOMING, "Upcoming");
        JPanel filterPanel = transparent(new BorderLayout());
        filterPanel.add(choices, BorderLayout.EAST);
        title.add(filterPanel, BorderLayout.EAST);
        card.add(title, BorderLayout.NORTH);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setFillsViewportHeight(true);
        for (int i = 0; i < TABLE_WIDTH_RATIOS.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(
                    TABLE_BASE_WIDTH * TABLE_WIDTH_RATIOS[i] / TABLE_RATIO_SCALE);
        }
        table.getColumnModel().getColumn(0).setCellRenderer((source, value, selected, focus, row, col) -> {
            Visit visit = (Visit) value;
            JPanel box = transparent(new GridLayout(2, 1));
            box.add(label(visit.appointment().pet(), Weight.MEDIUM, TABLE_TEXT, false));
            String description = visit.petDescription();
            box.add(label(description.isBlank() ? visit.appointment().client()
                    : description + " · " + visit.appointment().client(), Weight.REGULAR, TABLE_DESCRIPTION, true));
            return table.wrap(box, row, selected, focus);
        });
        table.getColumnModel().getColumn(4).setCellRenderer((source, value, selected, focus, row, col) -> {
            String status = String.valueOf(value);
            JPanel box = transparent(new GridBagLayout());
            GridBagConstraints pill = new GridBagConstraints();
            pill.anchor = GridBagConstraints.CENTER;
            box.add(new PillLabel(status,
                    status.equals("Overdue") ? DANGER : status.equals("Today") ? WARNING : SUCCESS), pill);
            return table.wrap(box, row, selected, focus);
        });
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                renderPreview(selected());
            }
        });
        JScrollPane scrolling = appointmentScroll;
        scrolling.setBorder(BorderFactory.createEmptyBorder());
        scrolling.setOpaque(false);
        scrolling.getViewport().setOpaque(false);
        scrolling.setColumnHeaderView(table.getTableHeader());
        scrolling.getColumnHeader().setOpaque(false);
        scrolling.getColumnHeader().setBackground(top());
        scrolling.setMinimumSize(new Dimension(0, TABLE_MIN_HEIGHT));
        updateAppointmentScrollSize();
        card.add(scrolling, BorderLayout.CENTER);
        card.add(notice, BorderLayout.SOUTH);
        return card;
    }

    private void addFilter(JPanel panel, Filter option, String text) {
        FilterPill pill = new FilterPill(text);
        pill.setActive(option == filter);
        pill.addActionListener(event -> {
            filter = option;
            filters.forEach((key, button) -> button.setActive(key == filter));
            activate();
        });
        filters.put(option, pill);
        panel.add(pill);
    }

    private JPanel cardPreview() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, SMALL), RoundedPanel.Style.CARD, SECTION);
        card.add(label("Vaccination card", Weight.MEDIUM, HEADING, false), BorderLayout.NORTH);
        card.add(preview, BorderLayout.CENTER);
        JPanel actions = transparent(new BorderLayout(SMALL, 0));
        actions.add(record, BorderLayout.CENTER);
        actions.add(print, BorderLayout.EAST);
        record.addActionListener(event -> {
            Visit visit = selected();
            if (visit == null) {
                return;
            }
            if (visit.pet() == null) {
                JOptionPane.showMessageDialog(this,
                        "Pet details are unavailable for this appointment. Refresh the dashboard and try again.",
                        "Record next dose", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            ReturnVisitDialog.recordSelected(SwingUtilities.getWindowAncestor(this), staff, visit.pet(),
                    visit.appointment().scheduleId(), this::activate);
        });
        print.addActionListener(event -> printSelected());
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private void renderPreview(Visit visit) {
        preview.removeAll();
        record.setEnabled(visit != null && visit.pet() != null);
        VaccinationCard card = visit == null ? null : visit.card();
        print.setEnabled(card != null && !printing);
        if (visit == null) {
            preview.add(label("Select an appointment", Weight.MEDIUM, BODY, true), BorderLayout.NORTH);
        } else {
            Appointment appointment = visit.appointment();
            JPanel names = transparent(new GridLayout(1, 2, SMALL, 0));
            names.add(nameBlock("PET", appointment.pet(), PET, false));
            names.add(nameBlock("CLIENT", appointment.client(), CLIENT, true));
            preview.add(names, BorderLayout.NORTH);

            JPanel middle = transparent(new BorderLayout(0, SMALL));
            middle.add(label(appointment.vaccine() + (card == null ? "" : " · " + card.requiredDoses()
                    + " doses required"), Weight.MEDIUM, SMALL_TEXT, false), BorderLayout.NORTH);
            if (card != null) {
                middle.add(steps(card.requiredDoses(), visit.done()), BorderLayout.CENTER);
            } else {
                middle.add(label("Dose details unavailable", Weight.REGULAR, SMALL_TEXT, true));
            }
            preview.add(middle, BorderLayout.CENTER);
            JPanel footer = transparent(new BorderLayout(SMALL, 0));
            LocalDate last = card == null ? null : card.doses().stream()
                    .filter(dose -> "DONE".equals(dose.status())).map(VaccinationCard.Dose::given)
                    .max(LocalDate::compareTo).orElse(null);
            footer.add(label("Last dose: " + format(last), Weight.REGULAR, TABLE_HEADER_TEXT, true), BorderLayout.CENTER);
            JLabel next = label("Next: " + format(appointment.date()), Weight.MEDIUM, STAT_LABEL, false);
            next.setHorizontalAlignment(SwingConstants.RIGHT);
            footer.add(next, BorderLayout.EAST);
            preview.add(footer, BorderLayout.SOUTH);
        }
        preview.revalidate();
        preview.repaint();
    }

    private JPanel nameBlock(String caption, String name, int size, boolean right) {
        JPanel block = transparent(new BorderLayout());
        JLabel heading = label(caption, Weight.REGULAR, TABLE_HEADER_TEXT, true);
        JLabel person = label(name, Weight.MEDIUM, size, false);
        person.setToolTipText(name);
        if (right) {
            heading.setHorizontalAlignment(SwingConstants.RIGHT);
            person.setHorizontalAlignment(SwingConstants.RIGHT);
        }
        block.add(heading, BorderLayout.NORTH);
        block.add(person, BorderLayout.CENTER);
        return block;
    }

    private JPanel steps(int required, long done) {
        JPanel steps = transparent(new GridBagLayout());
        int[] positions = required <= 4 ? java.util.stream.IntStream.rangeClosed(1, required).toArray()
                : new int[]{1, 2, 0, required};
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridy = 0;
        for (int i = 0; i < positions.length; i++) {
            int number = positions[i];
            int nextPosition = number == 0 ? required : number;
            if (i > 0) {
                cell.gridx = 2 * i - 1;
                cell.weightx = 1;
                cell.fill = GridBagConstraints.BOTH;
                steps.add(StepCircle.connector(nextPosition <= done), cell);
            }
            cell.gridx = 2 * i;
            cell.weightx = 0;
            cell.fill = GridBagConstraints.NONE;
            steps.add(new StepCircle(number == 0 ? "…" : Integer.toString(number), number > 0 && number <= done), cell);
        }
        return steps;
    }

    void activate() {
        if (worker != null && !worker.isDone()) {
            return;
        }
        today = LocalDate.now();
        LocalDate day = today;
        Filter requested = filter;
        appointmentNotice = "Loading appointments…";
        filters.values().forEach(button -> button.setEnabled(false));
        visits = List.of();
        applySearch();
        worker = new SwingWorker<Snapshot, Void>() {
            @Override protected Snapshot doInBackground() throws Exception {
                DashboardTotals totals = overview.dashboard(day);
                List<Appointment> appointments = overview.appointments(requested, day, 0);
                List<Visit> details = new ArrayList<>();
                for (Appointment appointment : appointments.stream().limit(PAGE_ROWS).toList()) {
                    if (isCancelled()) {
                        break;
                    }
                    try {
                        details.add(loadVisit(appointment));
                    } catch (SQLException failure) {
                        AppLogger.log(Level.WARNING, "Could not load dashboard card details.", failure);
                        details.add(new Visit(appointment, null, null, "", ""));
                    }
                }
                Set<List<String>> expected = new HashSet<>();
                for (int page = 0; !isCancelled(); page++) {
                    List<Appointment> daily = requested == Filter.TODAY && page == 0 ? appointments
                            : overview.appointments(Filter.TODAY, day, page);
                    daily.stream().limit(ClinicOverviewService.PAGE_SIZE).forEach(appointment ->
                            expected.add(List.of(appointment.client(), appointment.pet())));
                    if (daily.size() <= ClinicOverviewService.PAGE_SIZE) {
                        break;
                    }
                }
                return new Snapshot(totals, details, expected.size(), appointments.size() > PAGE_ROWS);
            }

            @Override protected void done() {
                if (this != worker || isCancelled()) {
                    return;
                }
                try {
                    Snapshot result = get();
                    NumberFormat numbers = NumberFormat.getIntegerInstance();
                    vaccinated.setNumber(numbers.format(result.totals().vaccinatedToday()));
                    ongoing.setNumber(numbers.format(result.totals().ongoing()));
                    overdue.setNumber(numbers.format(result.totals().overdue()));
                    completed.setNumber(numbers.format(result.totals().completed()));
                    subtitle.setText(LONG_DATE.format(day) + " · " + result.expected()
                            + (result.expected() == 1 ? " pet is expected today" : " pets are expected today"));
                    visits = result.visits();
                    appointmentNotice = visits.isEmpty() ? "No appointments for this filter"
                            : result.more() ? "Showing the first " + PAGE_ROWS + " · See Appointments for the full list" : " ";
                    applySearch();
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    showLoadError(failure);
                } catch (ExecutionException failure) {
                    showLoadError(failure.getCause());
                } finally {
                    filters.values().forEach(button -> button.setEnabled(true));
                }
            }
        };
        worker.execute();
    }

    private Visit loadVisit(Appointment appointment) throws SQLException {
        // The current appointment API exposes a schedule ID and display names, but no pet ID.
        for (int clientPage = 0; !Thread.currentThread().isInterrupted(); clientPage++) {
            var owners = clients.search(appointment.client(), clientPage);
            for (Client owner : owners.items()) {
                if (!owner.fullName().equalsIgnoreCase(appointment.client())) {
                    continue;
                }
                for (int petPage = 0; !Thread.currentThread().isInterrupted(); petPage++) {
                    var owned = pets.findByClient(owner.clientId(), petPage);
                    for (Pet pet : owned.items()) {
                        if (!pet.petName().equalsIgnoreCase(appointment.pet())) {
                            continue;
                        }
                        try {
                            VaccinationCard card = vaccinations.card(staff, pet.petId(), appointment.scheduleId());
                            String descriptor = pet.breed().isBlank() ? pet.species() : pet.breed();
                            return new Visit(appointment, card, pet, descriptor, owner.contactNumber());
                        } catch (SQLException failure) {
                            if (!"02000".equals(failure.getSQLState())) {
                                throw failure;
                            }
                        }
                    }
                    if ((long) owned.offset() + owned.items().size() >= owned.totalCount() || owned.items().isEmpty()) {
                        break;
                    }
                }
            }
            if ((long) owners.offset() + owners.items().size() >= owners.totalCount() || owners.items().isEmpty()) {
                break;
            }
        }
        return new Visit(appointment, null, null, "", "");
    }

    private void applySearch() {
        long selectedId = selected() == null ? -1 : selected().appointment().scheduleId();
        String query = search.input().getText().strip().toLowerCase(Locale.ROOT);
        visible = visits.stream().filter(visit -> visit.matches(query)).toList();
        model.setRowCount(0);
        int rowToSelect = 0;
        for (int i = 0; i < visible.size(); i++) {
            Visit visit = visible.get(i);
            Appointment appointment = visit.appointment();
            String status = appointment.date().equals(today) ? "Today"
                    : appointment.date().isBefore(today) ? "Overdue" : "Upcoming";
            model.addRow(new Object[]{visit, appointment.vaccine(), visit.card() == null ? "—"
                    : visit.done() + " of " + visit.card().requiredDoses(), format(appointment.date()), status});
            if (selectedId == appointment.scheduleId()) {
                rowToSelect = i;
            }
        }
        updateAppointmentScrollSize();
        if (visible.isEmpty()) {
            renderPreview(null);
        } else {
            table.setRowSelectionInterval(rowToSelect, rowToSelect);
        }
        notice.setText(!query.isEmpty() && visible.isEmpty() && !visits.isEmpty()
                ? "No displayed appointments match your search" : appointmentNotice);
        appointmentScroll.revalidate();
        revalidate();
        repaint();
    }

    private void updateAppointmentScrollSize() {
        int rows = Math.max(TABLE_MIN_ROWS, model.getRowCount());
        int height = TABLE_HEADER + ROW * rows;
        appointmentScroll.setPreferredSize(new Dimension(TABLE_BASE_WIDTH, height));
    }

    private Visit selected() {
        int row = table.getSelectedRow();
        return row < 0 || row >= visible.size() ? null : visible.get(row);
    }

    private void printSelected() {
        Visit visit = selected();
        if (visit == null || visit.card() == null || printing) {
            return;
        }
        try {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setJobName("PetPal vaccination card " + visit.card().id());
            job.setPrintable(new VaccinationCardPrintout(visit.card()));
            if (!job.printDialog()) {
                return;
            }
            printing = true;
            print.setEnabled(false);
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() throws Exception {
                    job.print();
                    return null;
                }

                @Override protected void done() {
                    try {
                        get();
                    } catch (InterruptedException failure) {
                        Thread.currentThread().interrupt();
                        showPrintError(failure);
                    } catch (ExecutionException failure) {
                        showPrintError(failure.getCause());
                    } finally {
                        printing = false;
                        renderPreview(selected());
                    }
                }
            }.execute();
        } catch (RuntimeException failure) {
            showPrintError(failure);
        }
    }

    private void showPrintError(Throwable failure) {
        AppLogger.log(Level.WARNING, "Dashboard printing failed.", failure);
        if (isShowing()) {
            JOptionPane.showMessageDialog(this, "Could not print the vaccination card.",
                    "Print", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showLoadError(Throwable failure) {
        AppLogger.log(Level.WARNING, "Could not load dashboard data.", failure);
        appointmentNotice = "Could not load appointments. Select a filter to retry.";
        notice.setText(appointmentNotice);
    }

    private static String format(LocalDate date) { return date == null ? "—" : SHORT_DATE.format(date); }

    private static JLabel label(String text, Weight weight, int size, boolean subdued) {
        JLabel label = new JLabel(text);
        if (!text.startsWith("<html>Upcoming")) {
            label.putClientProperty("html.disable", true);
        }
        label.setFont(font(weight, size));
        label.setForeground(subdued ? muted() : ink());
        return label;
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private record Snapshot(DashboardTotals totals, List<Visit> visits, int expected, boolean more) {}

    private record Visit(Appointment appointment, VaccinationCard card, Pet pet,
                         String petDescription, String contact) {
        long done() {
            return card == null ? 0 : card.doses().stream().filter(dose -> "DONE".equals(dose.status())).count();
        }

        boolean matches(String query) {
            return appointment.pet().toLowerCase(Locale.ROOT).contains(query)
                    || appointment.client().toLowerCase(Locale.ROOT).contains(query)
                    || contact.contains(query)
                    || Long.toString(appointment.scheduleId()).contains(query.replaceFirst("^#", ""));
        }
    }
}
