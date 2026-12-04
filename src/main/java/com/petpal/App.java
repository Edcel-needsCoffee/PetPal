package com.petpal;

import com.petpal.ui.MainFrame;
import com.petpal.ui.SplashScreen;
import com.petpal.util.AppLogger;
import com.petpal.util.DBConnection;
import com.petpal.util.Theme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;

/** Starts PetPal with a connection-checked splash screen. */
public final class App {
    private App() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AppLogger.initialize();
            Theme.applyLookAndFeel();
            showSplash();
        });
    }

    private static void showSplash() {
        SplashScreen splash = new SplashScreen();
        splash.setVisible(true);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                try (Connection connection = DBConnection.getConnection();
                     PreparedStatement statement = connection.prepareStatement("SELECT 1");
                     ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new IllegalStateException("The database connection check returned no result.");
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                Throwable failure = null;
                try {
                    get();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    failure = interrupted;
                } catch (ExecutionException exception) {
                    failure = exception.getCause();
                }

                boolean connected = failure == null;
                if (!connected) {
                    AppLogger.log(Level.SEVERE, "Could not connect to MySQL during startup.", failure);
                }
                splash.finish(connected, () -> {
                    if (connected) {
                        MainFrame frame = new MainFrame();
                        frame.setDatabaseConnected(true);
                        frame.setVisible(true);
                    } else {
                        showConnectionError();
                    }
                });
            }
        }.execute();
    }

    private static void showConnectionError() {
        Object[] choices = {"Retry", "Exit"};
        int choice = JOptionPane.showOptionDialog(
                null,
                "PetPal could not connect to the clinic database. Check that MySQL is running and review config.properties.",
                "Database connection unavailable",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.ERROR_MESSAGE,
                null,
                choices,
                choices[0]
        );
        if (choice == 0) {
            showSplash();
        } else {
            System.exit(0);
        }
    }
}
