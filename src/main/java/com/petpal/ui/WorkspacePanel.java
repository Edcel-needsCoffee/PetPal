package com.petpal.ui;

import com.petpal.model.Staff;
import com.petpal.model.StaffRole;
import com.petpal.util.Theme;
import com.petpal.util.ClinicPreferences;
import com.petpal.ui.components.GradientPanel;
import com.petpal.ui.components.LineIcon;
import com.petpal.ui.components.LogoIcon;
import com.petpal.ui.components.RoundedPanel;
import com.petpal.ui.components.SidebarButton;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import static com.petpal.util.Theme.Desk.*;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.ImageIcon;
import javax.swing.SwingWorker;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;


import java.util.ArrayList;
import java.util.List;

/** Main role-aware workspace with persistent sidebar and CardLayout pages. */
public final class WorkspacePanel extends JPanel {
    private final Staff staff;
    private final Runnable onLogout;
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pages = new JPanel(pageLayout);
    private final JLabel pageTitle = new JLabel();
    private JPanel header;
    private final List<NavItem> navItems = new ArrayList<>();
    private final ClientsPetsPanel clientsPetsPanel = new ClientsPetsPanel();
    private final DashboardPanel dashboardPanel;
    private final AppointmentsPanel appointmentsPanel = new AppointmentsPanel();
    private final HistoryPanel reports;
    private final HistoryPanel activityLog;
    private final VaccineTypesPanel vaccineTypesPanel;

    /** Creates the workspace for the authenticated staff member. */
    public WorkspacePanel(Staff staff, Runnable onLogout, Runnable appearanceChanged) {
        super(new BorderLayout());
        this.staff = staff;
        this.onLogout = onLogout;
        dashboardPanel = new DashboardPanel(staff);
        vaccineTypesPanel = staff.role() == StaffRole.ADMIN ? new VaccineTypesPanel(staff) : null;
        reports = new HistoryPanel(staff, false);
        activityLog = staff.role() == StaffRole.ADMIN ? new HistoryPanel(staff, true) : null;
        setBackground(Theme.PAGE_BACKGROUND);
        JPanel sidebar = createSidebar();
        add(sidebar, BorderLayout.WEST);
        new com.petpal.ui.util.Breakpoints(this, size -> {
            boolean wide = size == com.petpal.ui.util.Breakpoints.Size.WIDE;
            sidebar.setPreferredSize(new Dimension(wide ? SIDEBAR : Theme.Startup.COLLAPSED_SIDEBAR, 0));
            for (NavItem item : navItems) { item.button().setToolTipText(item.title()); item.button().setText(wide ? item.title() : ""); }
            ((BorderLayout)sidebar.getLayout()).getLayoutComponent(BorderLayout.NORTH).setVisible(wide);
            ((BorderLayout)sidebar.getLayout()).getLayoutComponent(BorderLayout.SOUTH).setVisible(wide);
            sidebar.revalidate(); revalidate();
        });
        add(createMainContent(appearanceChanged), BorderLayout.CENTER);
        showPage("Dashboard");
    }

    private JPanel createSidebar() {
        JPanel sidebar = new GradientPanel(new BorderLayout(0, GAP), true);
        sidebar.setPreferredSize(new Dimension(SIDEBAR, WINDOW_HEIGHT));
        sidebar.setBorder(new EmptyBorder(SECTION, GAP, GAP, GAP));

        ClinicPreferences preferences = ClinicPreferences.load();
        JPanel brand = new JPanel(new BorderLayout(SMALL, 0));
        brand.setOpaque(false);
        JLabel mark = new JLabel(new LogoIcon());
        brand.add(mark, BorderLayout.WEST);
        JPanel names = new JPanel(new BorderLayout());
        names.setOpaque(false);
        String clinicName = "PetPal".equals(preferences.name()) ? "Pawprint" : preferences.name();
        JLabel name = deskLabel(clinicName, Weight.MEDIUM, HEADING, ink());
        name.setToolTipText(clinicName);
        names.add(name, BorderLayout.NORTH);
        names.add(deskLabel("Vaccination Desk", Weight.REGULAR, SMALL_TEXT, muted()), BorderLayout.CENTER);
        brand.add(names, BorderLayout.CENTER);
        sidebar.add(brand, BorderLayout.NORTH);
        if (!preferences.logoPath().isBlank()) {
            new SwingWorker<ImageIcon, Void>() {
                @Override protected ImageIcon doInBackground() throws Exception {
                    return preferences.readLogo();
                }

                @Override protected void done() {
                    try {
                        mark.setIcon(get());
                    } catch (InterruptedException failure) {
                        Thread.currentThread().interrupt();
                    } catch (java.util.concurrent.ExecutionException failure) {
                        com.petpal.util.AppLogger.log(java.util.logging.Level.WARNING,
                                "Could not load the clinic logo.", failure.getCause());
                    }
                }
            }.execute();
        }

        JPanel navigation = new JPanel();
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setOpaque(false);
        addNavItem(navigation, "Dashboard", "Dashboard", LineIcon.Kind.DASHBOARD);
        addNavItem(navigation, "Clients and Pets", "Clients & Pets", LineIcon.Kind.PEOPLE);
        addNavItem(navigation, "Vaccinations", "Vaccinations", LineIcon.Kind.SYRINGE);
        addNavItem(navigation, "Appointments", "Appointments", LineIcon.Kind.CALENDAR);
        if (staff.role() == StaffRole.ADMIN) {
            addNavItem(navigation, "Vaccine Types", "Vaccine Types", LineIcon.Kind.FLASK);
        }
        addNavItem(navigation, "Reports", "Reports", LineIcon.Kind.REPORTS);
        addNavItem(navigation, "Settings", "Settings", LineIcon.Kind.SETTINGS);
        if (staff.role() == StaffRole.ADMIN) {
            addNavItem(navigation, "Staff", "Staff", LineIcon.Kind.PEOPLE);
            addNavItem(navigation, "Activity Log", "Activity Log", LineIcon.Kind.LOG);
        }
        JScrollPane navScroll = new JScrollPane(navigation, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        navScroll.setBorder(BorderFactory.createEmptyBorder());
        navScroll.setOpaque(false);
        navScroll.getViewport().setOpaque(false);
        navScroll.getVerticalScrollBar().setUnitIncrement(NAV);
        sidebar.add(navScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, SMALL));
        footer.setOpaque(false);
        RoundedPanel account = new RoundedPanel(new BorderLayout(SMALL, 0), RoundedPanel.Style.PLAIN, SMALL);
        JLabel avatar = new JLabel(initials(staff.fullName()), SwingConstants.CENTER) {
            @Override protected void paintComponent(java.awt.Graphics graphics) {
                java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
                g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setColor(AVATAR_FILL);
                g.fillOval(0, (getHeight() - AVATAR) / 2, AVATAR, AVATAR);
                super.paintComponent(g);
                g.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(AVATAR, AVATAR));
        avatar.setFont(font(Weight.MEDIUM, SMALL_TEXT));
        avatar.setForeground(SUCCESS_TEXT);
        account.add(avatar, BorderLayout.WEST);
        JPanel staffInfo = new JPanel(new BorderLayout());
        staffInfo.setOpaque(false);
        JLabel fullName = deskLabel(staff.fullName(), Weight.MEDIUM, USER_NAME, ink());
        fullName.setToolTipText(staff.fullName());
        staffInfo.add(fullName, BorderLayout.NORTH);
        staffInfo.add(deskLabel(staff.role().displayName(), Weight.REGULAR, USER_ROLE, muted()), BorderLayout.CENTER);
        account.add(staffInfo, BorderLayout.CENTER);
        footer.add(account, BorderLayout.NORTH);
        SidebarButton logout = new SidebarButton("Log out", null);
        logout.addActionListener(event -> onLogout.run());
        footer.add(logout, BorderLayout.SOUTH);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private String initials(String fullName) {
        String[] names = fullName.strip().split("\s+");
        if (names[0].isEmpty()) {
            return "?";
        }
        String first = names[0].substring(0, names[0].offsetByCodePoints(0, 1));
        String last = names[names.length - 1];
        return (first + (names.length > 1 ? last.substring(0, last.offsetByCodePoints(0, 1)) : ""))
                .toUpperCase(java.util.Locale.ROOT);
    }

    private JLabel deskLabel(String text, Weight weight, int size, Color color) {
        JLabel label = new JLabel();
        label.putClientProperty("html.disable", true);
        label.setText(text);
        label.setFont(font(weight, size));
        label.setForeground(color);
        return label;
    }

    private JPanel createMainContent(Runnable appearanceChanged) {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.PAGE_BACKGROUND);

        header = new JPanel(new BorderLayout());
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                new EmptyBorder(16, 28, 16, 28)
        ));
        pageTitle.setFont(font(Weight.SEMIBOLD, WORKSPACE_PAGE_TITLE));
        pageTitle.setForeground(Theme.PRIMARY_TEXT);
        header.add(pageTitle, BorderLayout.WEST);

        JPanel account = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        account.setOpaque(false);
        JLabel accountName = new JLabel(staff.fullName());
        accountName.setFont(Theme.bodyFont(13));
        accountName.setForeground(Theme.PRIMARY_TEXT);
        JLabel roleBadge = new JLabel(staff.role().displayName());
        roleBadge.setFont(Theme.headingFont(11));
        roleBadge.setForeground(Theme.ACCENT_TEXT);
        roleBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PALE_TEAL),
                new EmptyBorder(5, 9, 5, 9)
        ));
        account.add(accountName);
        account.add(roleBadge);
        header.add(account, BorderLayout.EAST);
        main.add(header, BorderLayout.NORTH);

        pages.setBackground(Theme.PAGE_BACKGROUND);
        pages.setBorder(new EmptyBorder(26, 28, 28, 28));
        pages.add(dashboardPanel, "Dashboard");
        pages.add(clientsPetsPanel, "Clients and Pets");
        JPanel vaccinations = new JPanel(new FlowLayout(FlowLayout.LEFT));
        vaccinations.setOpaque(false);
        JButton newVaccination = new JButton("New Vaccination");
        newVaccination.putClientProperty("JButton.buttonType", "roundRect");
        newVaccination.addActionListener(event -> new VaccinationWizard(
                javax.swing.SwingUtilities.getWindowAncestor(this), staff).setVisible(true));
        vaccinations.add(newVaccination);
        JButton recordDose = new JButton("Record Next Dose");
        recordDose.putClientProperty("JButton.buttonType", "roundRect");
        recordDose.addActionListener(event -> new ReturnVisitDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this), staff).setVisible(true));
        vaccinations.add(recordDose);
        JButton printCard = new JButton("Print Vaccination Card");
        printCard.putClientProperty("JButton.buttonType", "roundRect");
        printCard.addActionListener(event -> new PrintCardDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this), staff).setVisible(true));
        vaccinations.add(printCard);
        pages.add(vaccinations, "Vaccinations");
        pages.add(appointmentsPanel, "Appointments");
        if (staff.role() == StaffRole.ADMIN) {
            pages.add(vaccineTypesPanel, "Vaccine Types");
            addPage("Staff", "Staff account management is available to administrators.");
            pages.add(activityLog, "Activity Log");
        }
        pages.add(reports, "Reports");
        pages.add(new SettingsPanel(staff, appearanceChanged), "Settings");
        main.add(pages, BorderLayout.CENTER);
        return main;
    }

    private void addNavItem(JPanel navigation, String title, String label, LineIcon.Kind icon) {
        SidebarButton button = new SidebarButton(label, new LineIcon(icon));
        button.addActionListener(event -> showPage(title));
        navigation.add(button);
        navigation.add(Box.createVerticalStrut(NAV_ITEM_GAP));
        navItems.add(new NavItem(title, button));
    }

    private void addPage(String title, String message) {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);

        JPanel copy = new JPanel(new BorderLayout(0, 12));
        copy.setOpaque(false);
        copy.setBorder(new EmptyBorder(10, 4, 0, 4));
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.headingFont(24));
        heading.setForeground(Theme.PRIMARY_TEXT);
        copy.add(heading, BorderLayout.NORTH);

        JPanel welcomeCard = new JPanel(new BorderLayout());
        welcomeCard.setBackground(Theme.SURFACE);
        welcomeCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(24, 26, 24, 26)
        ));
        JLabel cardMessage = new JLabel(message);
        cardMessage.setFont(Theme.bodyFont(14));
        cardMessage.setForeground(Theme.MUTED_TEXT);
        welcomeCard.add(cardMessage, BorderLayout.NORTH);

        page.add(copy, BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(24, 0, 0, 0));
        body.add(welcomeCard, BorderLayout.NORTH);
        page.add(body, BorderLayout.CENTER);
        pages.add(page, title);
    }

    void showPage(String title) {
        boolean dashboard = "Dashboard".equals(title);
        header.setVisible(!dashboard);
        pages.setBorder(dashboard ? BorderFactory.createEmptyBorder()
                : new EmptyBorder(26, 28, 28, 28));
        pageTitle.setText(title);
        pageLayout.show(pages, title);
        if ("Reports".equals(title)) {
            reports.activate();
        }
        if ("Activity Log".equals(title) && activityLog != null) {
            activityLog.activate();
        }
        if ("Dashboard".equals(title)) {
            dashboardPanel.activate();
        }
        if ("Appointments".equals(title)) {
            appointmentsPanel.activate();
        }
        if ("Clients and Pets".equals(title)) {
            clientsPetsPanel.activate();
        }
        if ("Vaccine Types".equals(title) && vaccineTypesPanel != null) {
            vaccineTypesPanel.activate();
        }
        for (NavItem item : navItems) {
            item.button().setActive(item.title().equals(title));
        }
    }

    private record NavItem(String title, SidebarButton button) {
    }
}
