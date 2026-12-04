package com.petpal.ui;

import com.petpal.model.Staff;
import com.petpal.service.AccountSettingsService;
import com.petpal.util.AppLogger;
import com.petpal.util.ClinicPreferences;
import com.petpal.util.Theme;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;

/** Workstation appearance and signed-in account settings. */
final class SettingsPanel extends JPanel {
    private final JTextField clinicName = new JTextField(24);
    private final JTextField logo = new JTextField(24);
    private final JCheckBox dark = new JCheckBox("Use dark theme");
    private final JLabel status = new JLabel(" ");
    private final JButton save = new JButton("Save appearance");

    SettingsPanel(Staff staff, Runnable appearanceChanged) {
        super(new BorderLayout(0, Theme.SPACE_MEDIUM));
        setOpaque(false);
        ClinicPreferences preferences = ClinicPreferences.load();
        clinicName.setText(preferences.name());
        logo.setText(preferences.logoPath());
        logo.setEditable(false);
        dark.setSelected(preferences.dark());

        JPanel rows = new JPanel(new GridLayout(0, 1, 0, 10));
        rows.setOpaque(false);
        rows.add(row("Clinic name", clinicName));
        JPanel logoRow = row("Logo (PNG or JPEG, up to 64 × 64 px)", logo);
        JButton browse = new JButton("Choose logo");
        JButton remove = new JButton("Remove");
        logoRow.add(browse);
        logoRow.add(remove);
        rows.add(logoRow);
        JPanel actions = row("Appearance", dark);
        actions.add(save);
        rows.add(actions);
        JButton password = new JButton("Change password");
        rows.add(row("Account", password));
        rows.add(status);
        add(rows, BorderLayout.NORTH);

        browse.addActionListener(event -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("PNG or JPEG images", "png", "jpg", "jpeg"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                logo.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        remove.addActionListener(event -> logo.setText(""));
        save.addActionListener(event -> saveAppearance(appearanceChanged, browse, remove));
        password.addActionListener(event -> new PasswordDialog(staff).setVisible(true));
    }

    private JPanel row(String text, JComponent control) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        JLabel label = new JLabel(text);
        label.setLabelFor(control);
        panel.add(label);
        panel.add(control);
        return panel;
    }

    private void saveAppearance(Runnable changed, JButton browse, JButton remove) {
        String name = clinicName.getText().strip();
        if (name.isEmpty() || name.length() > 80) {
            message("Enter a clinic name of 1 to 80 characters.", true);
            return;
        }
        ClinicPreferences preferences = new ClinicPreferences(name, logo.getText(), dark.isSelected());
        setAppearanceEnabled(false, browse, remove);
        message("Saving appearance...", false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                preferences.readLogo();
                preferences.save();
                return null;
            }

            @Override protected void done() {
                try {
                    get();
                    if (isDisplayable()) {
                        java.awt.Window owner = SwingUtilities.getWindowAncestor(SettingsPanel.this);
                        changed.run();
                        JOptionPane.showMessageDialog(owner, "Appearance saved.");
                    }
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    message("Saving appearance was interrupted.", true);
                } catch (ExecutionException failure) {
                    AppLogger.log(Level.WARNING, "Could not save appearance.", failure.getCause());
                    message("Could not save appearance. Check the logo file and its dimensions.", true);
                } finally {
                    setAppearanceEnabled(true, browse, remove);
                }
            }
        }.execute();
    }

    private void setAppearanceEnabled(boolean enabled, JButton browse, JButton remove) {
        for (JComponent control : new JComponent[]{clinicName, dark, save, browse, remove}) {
            control.setEnabled(enabled);
        }
    }

    private void message(String text, boolean error) {
        status.setForeground(error ? Theme.ERROR : Theme.MUTED_TEXT);
        status.setText(text);
    }

    private final class PasswordDialog extends FormDialog {
        private final JPasswordField current = new JPasswordField();
        private final JPasswordField replacement = new JPasswordField();
        private final JPasswordField confirm = new JPasswordField();
        private final Staff staff;
        private boolean busy;

        PasswordDialog(Staff staff) {
            super(SwingUtilities.getWindowAncestor(SettingsPanel.this), "Change password");
            this.staff = staff;
            for (JPasswordField field : new JPasswordField[]{current, replacement, confirm}) {
                styleInput(field);
            }
            addField("Current password", current);
            addField("New password", replacement);
            addField("Confirm new password", confirm);
            finishLayout(570, 300);
        }

        @Override protected void saveRecord() {
            char[] oldPassword = current.getPassword();
            char[] newPassword = replacement.getPassword();
            char[] repeated = confirm.getPassword();
            boolean matches = Arrays.equals(newPassword, repeated);
            Arrays.fill(repeated, '\0');
            if (oldPassword.length == 0 || !matches || newPassword.length < 8 || newPassword.length > 128) {
                Arrays.fill(oldPassword, '\0');
                Arrays.fill(newPassword, '\0');
                showError(oldPassword.length == 0 ? "Enter your current password."
                        : !matches ? "The new passwords do not match."
                        : "Use 8 to 128 characters for the new password.");
                return;
            }
            current.setText("");
            replacement.setText("");
            confirm.setText("");
            busy = true;
            setSaving(true);
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() throws Exception {
                    try {
                        new AccountSettingsService().changePassword(staff, oldPassword, newPassword);
                        return null;
                    } finally {
                        Arrays.fill(oldPassword, '\0');
                        Arrays.fill(newPassword, '\0');
                    }
                }

                @Override protected void done() {
                    busy = false;
                    setSaving(false);
                    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                    try {
                        get();
                        JOptionPane.showMessageDialog(PasswordDialog.this, "Password changed.");
                        dispose();
                    } catch (InterruptedException failure) {
                        Thread.currentThread().interrupt();
                        showError("Password change was interrupted.");
                    } catch (ExecutionException failure) {
                        if (failure.getCause() instanceof IllegalArgumentException problem) {
                            showError(problem.getMessage());
                        } else {
                            AppLogger.log(Level.WARNING, "Could not change password.", failure.getCause());
                            showError("Could not change your password. Check MySQL and try again.");
                        }
                    }
                }
            }.execute();
        }

        @Override public void dispose() {
            if (!busy) {
                super.dispose();
            }
        }
    }
}
