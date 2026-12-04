package com.petpal.ui;

import com.petpal.util.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;

/** Shared keyboard-friendly layout and inline status for client and pet forms. */
abstract class FormDialog extends JDialog {
    protected final JPanel fields = new JPanel(new GridBagLayout());
    protected final JButton saveButton = new JButton("Save");
    private final JButton cancelButton = new JButton("Cancel");
    private final JLabel statusLabel = new JLabel(" ");
    private int nextRow;

    protected FormDialog(Window owner, String title) {
        super(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Theme.SURFACE);
        body.setBorder(new EmptyBorder(22, 24, 12, 24));
        fields.setOpaque(false);
        body.add(fields, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        statusLabel.setFont(Theme.bodyFont(12));
        statusLabel.setForeground(Theme.ERROR);
        statusLabel.setVerticalAlignment(SwingConstants.TOP);

        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setBackground(Theme.SURFACE);
        actions.setBorder(new EmptyBorder(10, 24, 20, 24));
        actions.add(statusLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        cancelButton.setFont(Theme.bodyFont(13));
        cancelButton.putClientProperty("JButton.buttonType", "roundRect");
        cancelButton.addActionListener(event -> dispose());
        saveButton.setFont(Theme.headingFont(13));
        saveButton.setForeground(Color.WHITE);
        saveButton.setBackground(Theme.PRIMARY);
        saveButton.putClientProperty("JButton.buttonType", "roundRect");
        saveButton.addActionListener(event -> saveRecord());
        buttons.add(cancelButton);
        buttons.add(saveButton);
        actions.add(buttons, BorderLayout.EAST);
        add(actions, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(saveButton);
        getRootPane().registerKeyboardAction(
                event -> {
                    if (cancelButton.isEnabled()) {
                        dispose();
                    }
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    /** Adds one labeled input row. */
    protected final void addField(String labelText, JComponent input) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = nextRow;
        labelConstraints.anchor = GridBagConstraints.NORTHWEST;
        labelConstraints.insets = new Insets(0, 0, 14, 14);
        JLabel label = new JLabel(labelText);
        label.setFont(Theme.headingFont(13));
        label.setForeground(Theme.PRIMARY_TEXT);
        label.setLabelFor(input);
        fields.add(label, labelConstraints);

        GridBagConstraints inputConstraints = new GridBagConstraints();
        inputConstraints.gridx = 1;
        inputConstraints.gridy = nextRow++;
        inputConstraints.weightx = 1;
        inputConstraints.fill = GridBagConstraints.HORIZONTAL;
        inputConstraints.insets = new Insets(0, 0, 14, 0);
        fields.add(input, inputConstraints);
    }

    /** Applies standard input font, size, and border. */
    protected final void styleInput(JComponent input) {
        input.setFont(Theme.bodyFont(13));
        input.setForeground(Theme.PRIMARY_TEXT);
        input.setPreferredSize(new Dimension(300, 38));
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
    }

    /** Sizes and centers the completed form. */
    protected final void finishLayout(int width, int height) {
        pack();
        setSize(Math.max(width, getWidth()), Math.max(height, getHeight()));
        setMinimumSize(new Dimension(width, height));
        setLocationRelativeTo(getOwner());
    }

    /** Sets an inline validation or save error. */
    protected final void showError(String message) {
        statusLabel.setForeground(Theme.ERROR);
        statusLabel.setText("<html><body style='width: 310px'>" + message + "</body></html>");
    }

    /** Sets a non-error status such as Saving. */
    protected final void showStatus(String message) {
        statusLabel.setForeground(Theme.MUTED_TEXT);
        statusLabel.setText(message);
    }

    /** Disables the form while a database operation is in progress. */
    protected final void setSaving(boolean saving) {
        setDefaultCloseOperation(saving ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        saveButton.setEnabled(!saving);
        cancelButton.setEnabled(!saving);
        fields.setEnabled(!saving);
        for (Component component : fields.getComponents()) {
            component.setEnabled(!saving);
        }
        showStatus(saving ? "Saving..." : " ");
    }

    protected abstract void saveRecord();
}
