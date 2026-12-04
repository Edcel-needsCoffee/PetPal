package com.petpal.ui;

import com.petpal.model.Staff;
import com.petpal.service.AuthService;
import com.petpal.ui.components.GradientPanel;
import com.petpal.ui.components.LogoIcon;
import com.petpal.ui.components.PrimaryButton;
import com.petpal.ui.components.RoundedPanel;
import com.petpal.util.AppLogger;
import com.petpal.util.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FocusTraversalPolicy;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;

import static com.petpal.util.Theme.Desk.Weight;
import static com.petpal.util.Theme.Desk.font;
import static com.petpal.util.Theme.Startup.*;

/** Centered sign-in card with inline validation and background authentication. */
public final class LoginPanel extends JPanel {
    private final AuthService authService;
    private final Consumer<Staff> onAuthenticated;
    private final JTextField usernameField = new RoundedTextField();
    private final JPasswordField passwordField = new RoundedPasswordField();
    private javax.swing.JButton showButton;
    private final JCheckBox showPassword = new JCheckBox("Show password");
    private final PrimaryButton submitButton = new PrimaryButton("Sign in", LOGIN_BUTTON_HEIGHT, LOGIN_BUTTON_TEXT);
    private final JLabel usernameError = validationLabel();
    private final JLabel passwordError = validationLabel();
    private final JLabel connectionLabel = new JLabel(" ");
    private final StatusDot connectionDot = new StatusDot();
    private final char passwordEchoChar;
    private boolean databaseConnected;

    public LoginPanel(AuthService authService, Consumer<Staff> onAuthenticated) {
        super(new BorderLayout());
        this.authService = authService;
        this.onAuthenticated = onAuthenticated;
        this.passwordEchoChar = passwordField.getEchoChar();
        setOpaque(false);

        GradientPanel background = new GradientPanel(new java.awt.GridBagLayout(), false,
                GRADIENT_START, GRADIENT_END);
        RoundedPanel card = createLoginCard();
        java.awt.GridBagConstraints center = new java.awt.GridBagConstraints();
        center.gridx = 0;
        center.gridy = 0;
        center.anchor = java.awt.GridBagConstraints.CENTER;
        background.add(card, center);
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(background);
        scroll.setBorder(null); scroll.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER); scroll.getVerticalScrollBar().setUnitIncrement(Theme.Desk.GAP);
        add(scroll, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER)); bottom.setBackground(GRADIENT_END); bottom.add(connectionDot); bottom.add(connectionLabel); add(bottom, BorderLayout.SOUTH);
        background.addComponentListener(new java.awt.event.ComponentAdapter() { public void componentResized(java.awt.event.ComponentEvent e) { card.setPreferredSize(new Dimension(Math.max(1,Math.min(LOGIN_CARD_WIDTH,background.getWidth()-LOGIN_WINDOW_MARGIN)),card.getPreferredSize().height)); background.revalidate(); } });

        submitButton.addActionListener(event -> signIn());
        showPassword.addActionListener(event -> passwordField.setEchoChar(
                showPassword.isSelected() ? (char) 0 : passwordEchoChar));
        getAccessibleContext().setAccessibleName("Pet vaccination clinic sign in");
    }

    private RoundedPanel createLoginCard() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setFocusTraversalPolicyProvider(true);
        content.setFocusTraversalPolicy(new LoginTraversalPolicy());

        content.add(centeredText("Sign in", Weight.MEDIUM, LOGIN_TITLE, LOGIN_TEXT));
        content.add(Box.createVerticalStrut(LOGIN_HELPER_GAP));

        styleInput(usernameField);
        usernameField.setName("username");
        usernameField.getAccessibleContext().setAccessibleName("Username");
        JPanel usernameGroup = fieldGroup("Username", usernameField, usernameError);
        content.add(usernameGroup);
        content.add(Box.createVerticalStrut(LOGIN_FIELD_GAP));

        styleInput(passwordField);
        passwordField.setName("password");
        passwordField.getAccessibleContext().setAccessibleName("Password");
        JPanel passwordGroup = fieldGroup("Password", passwordField, passwordError);

        javax.swing.JButton show = new javax.swing.JButton("Show"); showButton=show; show.setFont(font(Weight.REGULAR, LOGIN_VALIDATION_TEXT)); show.setForeground(LOGIN_FOCUS); show.setBorder(new EmptyBorder(4,4,4,4)); show.setContentAreaFilled(false); show.setFocusPainted(false);
        show.addActionListener(e -> { boolean visible=passwordField.getEchoChar()!=0; passwordField.setEchoChar(visible?(char)0:passwordEchoChar); show.setText(visible?"Hide":"Show"); });
        passwordGroup.remove(passwordField);
        JPanel passwordRow = new JPanel(new BorderLayout()); passwordRow.setOpaque(false); passwordRow.setAlignmentX(LEFT_ALIGNMENT); passwordRow.add(passwordField,BorderLayout.CENTER);passwordRow.add(show,BorderLayout.EAST);passwordGroup.add(passwordRow,2);
        content.add(passwordGroup);
        content.add(Box.createVerticalStrut(LOGIN_BUTTON_GAP));

        submitButton.setPreferredSize(new Dimension(LOGIN_CONTENT_WIDTH, LOGIN_BUTTON_HEIGHT));
        submitButton.setMinimumSize(new Dimension(LOGIN_CONTENT_WIDTH, LOGIN_BUTTON_HEIGHT));
        submitButton.setMaximumSize(new Dimension(LOGIN_CONTENT_WIDTH, LOGIN_BUTTON_HEIGHT));
        submitButton.setFocusPainted(false);
        submitButton.putClientProperty("JComponent.focusColor", LOGIN_FOCUS);
        submitButton.putClientProperty("Button.focusedBorderColor", LOGIN_FOCUS);
        submitButton.putClientProperty("petpal.focusBorderColor", LOGIN_FOCUS);
        submitButton.setAlignmentX(CENTER_ALIGNMENT);
        content.add(submitButton);

        for (Component child : content.getComponents()) { if(child instanceof JComponent c) { c.setAlignmentX(LEFT_ALIGNMENT); c.setMaximumSize(new Dimension(Integer.MAX_VALUE,c.getPreferredSize().height)); } }
        RoundedPanel card = new RoundedPanel(new BorderLayout(), RoundedPanel.Style.LOGIN,
                new Insets(LOGIN_PAD_TOP, LOGIN_PAD_SIDE, LOGIN_PAD_BOTTOM, LOGIN_PAD_SIDE));
        card.add(content, BorderLayout.CENTER);
        Dimension preferred = card.getPreferredSize();
        card.setPreferredSize(new Dimension(LOGIN_CARD_WIDTH, preferred.height));
        return card;
    }

    private JPanel fieldGroup(String labelText, JTextComponent field, JLabel error) {
        JPanel group = new JPanel();
        group.setOpaque(false);
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));

        JLabel label = new JLabel(labelText);
        label.setFont(font(Weight.MEDIUM, LOGIN_LABEL));
        label.setForeground(LOGIN_LABEL_COLOR);
        label.setLabelFor(field);
        label.setAlignmentX(LEFT_ALIGNMENT);
        group.add(label);
        group.add(Box.createVerticalStrut(LOGIN_LABEL_GAP));
        field.setAlignmentX(LEFT_ALIGNMENT);
        group.add(field);
        error.setAlignmentX(LEFT_ALIGNMENT);
        group.add(error);

        group.setPreferredSize(new Dimension(LOGIN_CONTENT_WIDTH, group.getPreferredSize().height));
        group.setMinimumSize(group.getPreferredSize());
        group.setMaximumSize(new Dimension(Integer.MAX_VALUE, group.getPreferredSize().height));
        return group;
    }

    private void styleInput(JTextComponent field) {
        field.setFont(font(Weight.REGULAR, LOGIN_FIELD_TEXT));
        field.setForeground(LOGIN_TEXT);
        field.setCaretColor(LOGIN_FOCUS);
        field.setOpaque(false);
        field.setBorder(new RoundedInputBorder());
        field.setPreferredSize(new Dimension(LOGIN_CONTENT_WIDTH, LOGIN_FIELD_HEIGHT));
        field.setMinimumSize(new Dimension(0, LOGIN_FIELD_HEIGHT));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, LOGIN_FIELD_HEIGHT));
    }

    private JLabel centeredText(String text, Weight weight, int size, Color color) {
        JLabel label = new JLabel(text, SwingConstants.LEFT);
        label.setFont(font(weight, size));
        label.setForeground(color);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private static JLabel validationLabel() {
        JLabel label = new JLabel(" ");
        label.setFont(font(Weight.REGULAR, LOGIN_VALIDATION_TEXT));
        label.setForeground(LOGIN_ERROR);
        label.setPreferredSize(new Dimension(LOGIN_CONTENT_WIDTH, 0));
        label.setMinimumSize(new Dimension(LOGIN_CONTENT_WIDTH, 0));
        label.setMaximumSize(new Dimension(LOGIN_CONTENT_WIDTH, LOGIN_VALIDATION_HEIGHT));
        label.setVisible(false);
        return label;
    }

    public javax.swing.JButton getSubmitButton() {
        return submitButton;
    }

    public void setDatabaseConnected(boolean connected) {
        databaseConnected = connected;
        connectionDot.setDotColor(connected ? Theme.Desk.GREEN : LOGIN_ERROR);
        connectionLabel.setText(connected ? "Database connected" : "Database not connected");
        connectionLabel.setForeground(LOGIN_MUTED);
    }

    public void reset() {
        usernameField.setText("");
        passwordField.setText("");
        showPassword.setSelected(false);
        passwordField.setEchoChar(passwordEchoChar);
        clearMessages();
        setDatabaseConnected(databaseConnected);
    }

    public void focusUsername() {
        usernameField.requestFocusInWindow();
    }

    private void signIn() {
        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();
        clearMessages();

        boolean valid = true;
        if (username.isEmpty()) {
            setValidation(usernameError, "Enter your username.");
            valid = false;
        }
        if (password.length == 0) {
            setValidation(passwordError, "Enter your password.");
            valid = false;
        }
        if (!valid) {
            Arrays.fill(password, '\0');
            (username.isEmpty() ? usernameField : passwordField).requestFocusInWindow();
            return;
        }

        submitButton.setEnabled(false);
        submitButton.setText("Signing in...");
        new SwingWorker<Staff, Void>() {
            @Override
            protected Staff doInBackground() throws Exception {
                try {
                    return authService.authenticate(username, password);
                } finally {
                    Arrays.fill(password, '\0');
                }
            }

            @Override
            protected void done() {
                submitButton.setEnabled(true);
                submitButton.setText("Sign in");
                passwordField.setText("");
                try {
                    Staff staff = get();
                    if (staff == null) {
                        setValidation(passwordError, "Username or password is incorrect.");
                        passwordField.requestFocusInWindow();
                        return;
                    }
                    clearMessages();
                    onAuthenticated.accept(staff);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    AppLogger.log(Level.SEVERE, "Login was interrupted.", exception);
                    setValidation(passwordError, "Sign-in was interrupted. Please try again.");
                } catch (ExecutionException exception) {
                    AppLogger.log(Level.SEVERE, "Login could not be completed.", exception.getCause());
                    setDatabaseConnected(false);
                    setValidation(passwordError, "Could not sign in. Check MySQL and config.properties.");
                }
            }
        }.execute();
    }

    private void clearMessages() {
        hideValidation(usernameError);
        hideValidation(passwordError);
    }

    private void setValidation(JLabel target, String message) {
        target.setText(message);
        target.setPreferredSize(new Dimension(LOGIN_CONTENT_WIDTH, LOGIN_VALIDATION_HEIGHT));
        target.setMinimumSize(new Dimension(LOGIN_CONTENT_WIDTH, LOGIN_VALIDATION_HEIGHT));
        target.setVisible(true);
        target.getParent().revalidate();
        revalidate();
        repaint();
    }

    private void hideValidation(JLabel target) {
        target.setText(" ");
        target.setPreferredSize(new Dimension(LOGIN_CONTENT_WIDTH, 0));
        target.setMinimumSize(new Dimension(LOGIN_CONTENT_WIDTH, 0));
        target.setVisible(false);
    }

    private static void paintInputBackground(JComponent component, Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(LOGIN_FIELD_BACKGROUND);
        g.fillRoundRect(0, 0, component.getWidth() - 1, component.getHeight() - 1,
                2 * LOGIN_FIELD_RADIUS, 2 * LOGIN_FIELD_RADIUS);
        g.dispose();
    }

    private static final class RoundedTextField extends JTextField {
        @Override
        protected void paintComponent(Graphics graphics) {
            paintInputBackground(this, graphics);
            super.paintComponent(graphics);
        }
    }

    private static final class RoundedPasswordField extends JPasswordField {
        @Override
        protected void paintComponent(Graphics graphics) {
            paintInputBackground(this, graphics);
            super.paintComponent(graphics);
        }
    }

    private static final class RoundedInputBorder extends AbstractBorder {
        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.top = 0;
            insets.left = LOGIN_FIELD_PADDING;
            insets.bottom = 0;
            insets.right = LOGIN_FIELD_PADDING;
            return insets;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean focused = component.isFocusOwner();
            float stroke = focused ? LOGIN_FOCUS_STROKE : LOGIN_FIELD_STROKE;
            int inset = focused ? LOGIN_FOCUS_BORDER_WIDTH / 2 : LOGIN_FIELD_BORDER_WIDTH / 2;
            g.setColor(focused ? LOGIN_FOCUS : LOGIN_FIELD_BORDER);
            g.setStroke(new java.awt.BasicStroke(stroke));
            g.drawRoundRect(x + inset, y + inset, width - 1 - 2 * inset, height - 1 - 2 * inset,
                    2 * LOGIN_FIELD_RADIUS, 2 * LOGIN_FIELD_RADIUS);
            g.dispose();
        }
    }

    private static final class LoginCheckIcon implements javax.swing.Icon {
        @Override public int getIconWidth() { return LOGIN_CHECKBOX_ICON; }
        @Override public int getIconHeight() { return LOGIN_CHECKBOX_ICON; }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            JCheckBox box = (JCheckBox) component;
            g.setColor(box.isSelected() ? Theme.Desk.GREEN : Color.WHITE);
            g.fillRoundRect(x, y, LOGIN_CHECKBOX_ICON - 1, LOGIN_CHECKBOX_ICON - 1,
                    Theme.Desk.SMALL / 2, Theme.Desk.SMALL / 2);
            g.setColor(box.isSelected() ? Theme.Desk.GREEN : LOGIN_FIELD_BORDER);
            g.setStroke(new java.awt.BasicStroke(LOGIN_FIELD_STROKE));
            g.drawRoundRect(x, y, LOGIN_CHECKBOX_ICON - 1, LOGIN_CHECKBOX_ICON - 1,
                    Theme.Desk.SMALL / 2, Theme.Desk.SMALL / 2);
            if (box.isSelected()) {
                g.setColor(Color.WHITE);
                g.setStroke(new java.awt.BasicStroke(LOGIN_FOCUS_STROKE,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                g.drawLine(x + 3, y + 8, x + 6, y + 11);
                g.drawLine(x + 6, y + 11, x + 12, y + 4);
            }
            g.dispose();
        }
    }

    private static final class StatusDot extends JComponent {
        private Color dotColor = Theme.Desk.GREEN;

        private StatusDot() {
            setPreferredSize(new Dimension(LOGIN_STATUS_DOT, LOGIN_STATUS_DOT));
            setMinimumSize(getPreferredSize());
            setMaximumSize(getPreferredSize());
            setFocusable(false);
        }

        private void setDotColor(Color color) {
            dotColor = color;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(dotColor);
            g.fillOval(0, 0, LOGIN_STATUS_DOT, LOGIN_STATUS_DOT);
            g.dispose();
        }
    }

    private final class LoginTraversalPolicy extends FocusTraversalPolicy {
        private Component[] order() { return new Component[]{usernameField, passwordField, showButton, submitButton}; }

        @Override public Component getComponentAfter(java.awt.Container root, Component current) {
            return order()[(indexOf(current) + 1) % order().length];
        }

        @Override public Component getComponentBefore(java.awt.Container root, Component current) {
            return order()[(indexOf(current) + order().length - 1) % order().length];
        }

        @Override public Component getFirstComponent(java.awt.Container root) { return order()[0]; }
        @Override public Component getLastComponent(java.awt.Container root) { return order()[order().length - 1]; }
        @Override public Component getDefaultComponent(java.awt.Container root) { return order()[0]; }

        private int indexOf(Component component) {
            for (int index = 0; index < order().length; index++) {
                if (order()[index] == component) {
                    return index;
                }
            }
            return -1;
        }
    }
}
