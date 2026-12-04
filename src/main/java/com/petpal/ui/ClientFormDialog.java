package com.petpal.ui;

import com.petpal.model.Client;
import com.petpal.service.ClientService;
import com.petpal.util.AppLogger;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.Window;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Dialog for adding or editing a client record. */
final class ClientFormDialog extends FormDialog {
    private final ClientService clientService;
    private final Client initial;
    private final Consumer<Client> onSaved;
    private final JTextField fullNameField = new JTextField();
    private final JTextField contactField = new JTextField();
    private final JTextField addressField = new JTextField();
    private final JTextField emailField = new JTextField();

    ClientFormDialog(Window owner, ClientService clientService, Client initial, Consumer<Client> onSaved) {
        super(owner, initial == null ? "Add client" : "Edit client");
        this.clientService = clientService;
        this.initial = initial;
        this.onSaved = onSaved;

        styleInput(fullNameField);
        styleInput(contactField);
        styleInput(addressField);
        styleInput(emailField);
        if (initial != null) {
            fullNameField.setText(initial.fullName());
            contactField.setText(initial.contactNumber());
            addressField.setText(initial.address());
            emailField.setText(initial.email() == null ? "" : initial.email());
        }

        addField("Full name", fullNameField);
        addField("Contact number", contactField);
        addField("Address", addressField);
        addField("Email (optional)", emailField);
        finishLayout(540, 390);
    }

    @Override
    protected void saveRecord() {
        Client draft = new Client(
                initial == null ? 0 : initial.clientId(),
                fullNameField.getText(),
                contactField.getText(),
                addressField.getText(),
                emailField.getText()
        );
        final Client validClient;
        try {
            validClient = ClientService.validate(draft);
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
            return;
        }

        setSaving(true);
        new SwingWorker<Client, Void>() {
            @Override
            protected Client doInBackground() throws Exception {
                return clientService.save(validClient);
            }

            @Override
            protected void done() {
                try {
                    Client savedClient = get();
                    onSaved.accept(savedClient);
                    JOptionPane.showMessageDialog(ClientFormDialog.this, "Client saved.",
                            "Saved", JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    AppLogger.log(Level.SEVERE, "Saving a client was interrupted.", exception);
                    setSaving(false);
                    showError("Saving was interrupted. Please try again.");
                } catch (ExecutionException exception) {
                    AppLogger.log(Level.SEVERE, "Could not save a client.", exception.getCause());
                    setSaving(false);
                    showError("Could not save this client. Check the database connection and try again.");
                }
            }
        }.execute();
    }
}
