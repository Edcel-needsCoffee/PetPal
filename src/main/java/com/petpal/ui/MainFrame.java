package com.petpal.ui;

import com.petpal.model.Staff;
import com.petpal.service.AuthService;
import com.petpal.util.Theme;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Single application window containing login and role-aware workspace cards. */
public final class MainFrame extends JFrame {
    private static final String LOGIN_CARD = "login";
    private static final String WORKSPACE_CARD = "workspace";

    private final CardLayout screenLayout = new CardLayout();
    private final JPanel screens = new JPanel(screenLayout);
    private LoginPanel loginPanel;
    private WorkspacePanel workspacePanel;
    private boolean databaseConnected;

    /** Creates the single PetPal window and its initial login screen. */
    public MainFrame() {
        super("Pawprint | Pet Vaccination Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(Theme.Startup.LOGIN_MIN_WIDTH, Theme.Startup.LOGIN_MIN_HEIGHT));
        setSize(Theme.Startup.LOGIN_WINDOW_WIDTH, Theme.Startup.LOGIN_WINDOW_HEIGHT);
        java.util.List<java.awt.Image> icons = new java.util.ArrayList<>();
        for (int size : new int[]{32,64}) { java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(size,size,java.awt.image.BufferedImage.TYPE_INT_ARGB); java.awt.Graphics2D g=image.createGraphics(); new com.petpal.ui.components.LogoIcon(size).paintIcon(this,g,0,0); g.dispose(); icons.add(image); }
        setIconImages(icons);
        setLocationRelativeTo(null);

        rebuildLogin();
        screens.setBorder(BorderFactory.createEmptyBorder());
        setContentPane(screens);
        getRootPane().setDefaultButton(loginPanel.getSubmitButton());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                loginPanel.focusUsername();
            }
        });
    }

    /** Updates the connection status shown on the login screen. */
    public void setDatabaseConnected(boolean connected) {
        databaseConnected = connected;
        if (loginPanel != null) {
            loginPanel.setDatabaseConnected(connected);
        }
    }

    private void showWorkspace(Staff staff) {
        dispose();
        JFrame main = new JFrame(getTitle());
        main.setIconImages(getIconImages());
        main.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        main.setMinimumSize(new Dimension(Theme.Startup.APP_MIN_WIDTH, Theme.Startup.APP_MIN_HEIGHT));
        final WorkspacePanel[] workspace = new WorkspacePanel[1];
        Runnable logout = () -> { main.dispose(); MainFrame login = new MainFrame(); login.setDatabaseConnected(true); login.setVisible(true); };
        workspace[0] = new WorkspacePanel(staff, logout, () -> { Theme.applyLookAndFeel(); SwingUtilities.updateComponentTreeUI(main); });
        main.setContentPane(workspace[0]);
        java.awt.GraphicsConfiguration display = getGraphicsConfiguration();
        java.awt.Rectangle available = new java.awt.Rectangle(display.getBounds());
        java.awt.Insets insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(display);
        available.x += insets.left; available.y += insets.top;
        available.width -= insets.left + insets.right;
        available.height -= insets.top + insets.bottom;
        int width = Math.min(available.width, Math.max(Theme.Startup.APP_MIN_WIDTH,
                (int)(available.width * Theme.Startup.APP_SCREEN_FRACTION)));
        int height = Math.min(available.height, Math.max(Theme.Startup.APP_MIN_HEIGHT,
                (int)(available.height * Theme.Startup.APP_SCREEN_FRACTION)));
        main.setSize(width, height);
        main.setLocation(available.x + (available.width-width)/2, available.y + (available.height-height)/2);
        main.setVisible(true);
        screens.removeAll();
        loginPanel = null;
    }

    private void rebuildLogin() {
        if (loginPanel != null) {
            screens.remove(loginPanel);
        }
        loginPanel = new LoginPanel(new AuthService(), this::showWorkspace);
        loginPanel.setDatabaseConnected(databaseConnected);
        screens.add(loginPanel, LOGIN_CARD);
    }

    private void applyAppearance(Staff staff) {
        Theme.applyLookAndFeel();
        rebuildLogin();
        showWorkspace(staff);
        workspacePanel.showPage("Settings");
        SwingUtilities.updateComponentTreeUI(this);
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Log out of PetPal?",
                "Log out",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (choice == JOptionPane.YES_OPTION) {
            if (workspacePanel != null) {
                screens.remove(workspacePanel);
            }
            workspacePanel = null;
            loginPanel.reset();
            getRootPane().setDefaultButton(loginPanel.getSubmitButton());
            screenLayout.show(screens, LOGIN_CARD);
            SwingUtilities.invokeLater(loginPanel::focusUsername);
        }
    }
}
