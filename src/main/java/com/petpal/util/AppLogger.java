package com.petpal.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Configures lightweight file logging for startup and database errors. */
public final class AppLogger {
    private static final Logger LOGGER = Logger.getLogger("com.petpal");
    private static boolean initialized;

    private AppLogger() {
    }

    /** Creates the log directory and attaches a plain-text log file handler. */
    public static synchronized void initialize() {
        if (initialized) {
            return;
        }
        LOGGER.setUseParentHandlers(false);
        try {
            Files.createDirectories(Path.of("logs"));
            FileHandler handler = new FileHandler("logs/app.log", true);
            handler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(handler);
            initialized = true;
        } catch (IOException | SecurityException exception) {
            LOGGER.log(Level.WARNING, "Could not open logs/app.log.", exception);
        }
    }

    /** Writes a diagnostic entry without exposing it in the user-facing message. */
    public static void log(Level level, String message, Throwable cause) {
        LOGGER.log(level, message, cause);
    }
}
