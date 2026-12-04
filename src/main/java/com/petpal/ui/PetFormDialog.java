package com.petpal.ui;

import com.petpal.model.Pet;
import com.petpal.model.PetSex;
import com.petpal.service.PetService;
import com.petpal.util.AppLogger;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Dialog for adding or editing a pet linked to the selected client. */
final class PetFormDialog extends FormDialog {
    private final PetService petService;
    private final int clientId;
    private final Pet initial;
    private final Consumer<Pet> onSaved;
    private final JTextField petNameField = new JTextField();
    private final JTextField speciesField = new JTextField();
    private final JTextField breedField = new JTextField();
    private final JComboBox<PetSex> sexField = new JComboBox<>(PetSex.values());
    private final JTextField birthDateField = new JTextField();
    private final JTextField colorField = new JTextField();

    PetFormDialog(Window owner, PetService petService, int clientId, Pet initial, Consumer<Pet> onSaved) {
        super(owner, initial == null ? "Add pet" : "Edit pet");
        this.petService = petService;
        this.clientId = clientId;
        this.initial = initial;
        this.onSaved = onSaved;

        styleInput(petNameField);
        styleInput(speciesField);
        styleInput(breedField);
        styleInput(sexField);
        styleInput(birthDateField);
        styleInput(colorField);
        birthDateField.setToolTipText("YYYY-MM-DD; leave blank if unknown.");
        sexField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof PetSex sex) {
                    setText(sex.displayName());
                }
                return this;
            }
        });
        sexField.setSelectedItem(PetSex.UNKNOWN);
        if (initial != null) {
            petNameField.setText(initial.petName());
            speciesField.setText(initial.species());
            breedField.setText(initial.breed());
            sexField.setSelectedItem(initial.sex());
            birthDateField.setText(initial.birthDate() == null ? "" : initial.birthDate().toString());
            colorField.setText(initial.color() == null ? "" : initial.color());
        }

        addField("Pet name", petNameField);
        addField("Species", speciesField);
        addField("Breed", breedField);
        addField("Sex", sexField);
        addField("Birth date (optional)", birthDateField);
        addField("Color (optional)", colorField);
        finishLayout(540, 530);
    }

    @Override
    protected void saveRecord() {
        LocalDate birthDate;
        String rawBirthDate = birthDateField.getText().trim();
        try {
            birthDate = rawBirthDate.isEmpty() ? null : LocalDate.parse(rawBirthDate);
        } catch (DateTimeParseException exception) {
            showError("Enter the birth date as YYYY-MM-DD, or leave it blank.");
            return;
        }

        PetSex sex = (PetSex) sexField.getSelectedItem();
        Pet draft = new Pet(
                initial == null ? 0 : initial.petId(),
                clientId,
                petNameField.getText(),
                speciesField.getText(),
                breedField.getText(),
                sex,
                birthDate,
                colorField.getText()
        );
        final Pet validPet;
        try {
            validPet = PetService.validate(draft);
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
            return;
        }

        setSaving(true);
        new SwingWorker<Pet, Void>() {
            @Override
            protected Pet doInBackground() throws Exception {
                return petService.save(validPet);
            }

            @Override
            protected void done() {
                try {
                    Pet savedPet = get();
                    onSaved.accept(savedPet);
                    JOptionPane.showMessageDialog(PetFormDialog.this, "Pet saved.",
                            "Saved", JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    AppLogger.log(Level.SEVERE, "Saving a pet was interrupted.", exception);
                    setSaving(false);
                    showError("Saving was interrupted. Please try again.");
                } catch (ExecutionException exception) {
                    AppLogger.log(Level.SEVERE, "Could not save a pet.", exception.getCause());
                    setSaving(false);
                    showError("Could not save this pet. Check the database connection and try again.");
                }
            }
        }.execute();
    }
}
