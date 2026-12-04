package com.petpal.util;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.ImageIcon;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.prefs.Preferences;

/** Stores workstation appearance preferences separately from clinic records. */
public record ClinicPreferences(String name, String logoPath, boolean dark) {
    private static final Preferences STORE = Preferences.userNodeForPackage(ClinicPreferences.class);

    /** Reads the workstation preferences. */
    public static ClinicPreferences load() {
        return new ClinicPreferences(STORE.get("clinicName", "PetPal"), STORE.get("logoPath", ""),
                STORE.getBoolean("darkTheme", false));
    }

    /** Persists the workstation preferences. */
    public void save() throws java.util.prefs.BackingStoreException {
        STORE.put("clinicName", name);
        STORE.put("logoPath", logoPath);
        STORE.putBoolean("darkTheme", dark);
        STORE.flush();
    }

    /** Reads a logo only after its dimensions have been checked. */
    public ImageIcon readLogo() throws IOException {
        if (logoPath.isBlank()) {
            return null;
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(Path.of(logoPath).toFile())) {
            if (input == null) {
                throw new IOException("Could not open that logo.");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IOException("Choose a PNG or JPEG logo.");
            }
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!"PNG".equalsIgnoreCase(format) && !"JPEG".equalsIgnoreCase(format)) {
                    throw new IOException("Choose a PNG or JPEG logo.");
                }
                reader.setInput(input, true, true);
                if (reader.getWidth(0) > 64 || reader.getHeight(0) > 64) {
                    throw new IOException("Choose a logo no larger than 64 × 64 pixels.");
                }
                return new ImageIcon(reader.read(0));
            } finally {
                reader.dispose();
            }
        }
    }
}
