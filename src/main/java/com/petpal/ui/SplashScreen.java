package com.petpal.ui;

import com.petpal.ui.components.GradientPanel;
import com.petpal.ui.components.LogoIcon;
import com.petpal.util.Theme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.Timer;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.awt.font.TextAttribute;
import java.util.Map;

import static com.petpal.util.Theme.Desk.Weight;
import static com.petpal.util.Theme.Desk.font;
import static com.petpal.util.Theme.Startup.*;

/** Connection-check splash shown before the sign-in window. */
public final class SplashScreen extends JWindow {
    private final long shownAt = System.currentTimeMillis();
    private final JLabel status = new JLabel("Connecting to the clinic database\u2026", SwingConstants.CENTER);
    private final ProgressTrack progress = new ProgressTrack();
    private final Timer progressTimer = new Timer(32, event -> advanceProgress());
    private int progressValue;
    private boolean finishing;
    private Runnable completion;

    public SplashScreen() {
        setType(Window.Type.POPUP);
        GradientPanel background = new GradientPanel(new BorderLayout(), false, GRADIENT_START, GRADIENT_END);
        background.setBorder(new EmptyBorder(20, 24, 0, 24));

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JLabel logo = new JLabel(new LogoIcon(SPLASH_LOGO));
        logo.setAlignmentX(CENTER_ALIGNMENT);
        center.add(logo);
        center.add(Box.createVerticalStrut(SPLASH_LOGO_GAP));

        JLabel name = new JLabel("Pawprint", SwingConstants.CENTER);
        name.setFont(font(Weight.MEDIUM, SPLASH_TITLE));
        name.setForeground(Theme.Desk.ink());
        name.setAlignmentX(CENTER_ALIGNMENT);
        center.add(name);
        center.add(Box.createVerticalStrut(SPLASH_TITLE_GAP));

        JLabel subtitle = new JLabel("VACCINATION DESK", SwingConstants.CENTER);
        subtitle.setFont(font(Weight.REGULAR, SPLASH_SUBTITLE)
                .deriveFont(Map.of(TextAttribute.TRACKING, SPLASH_SUBTITLE_TRACKING)));
        subtitle.setForeground(Theme.Desk.muted());
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        center.add(subtitle);
        center.add(Box.createVerticalStrut(SPLASH_PROGRESS_GAP));

        progress.setAlignmentX(CENTER_ALIGNMENT);
        center.add(progress);
        center.add(Box.createVerticalStrut(SPLASH_STATUS_GAP));

        status.setFont(font(Weight.REGULAR, SPLASH_STATUS));
        status.setForeground(Theme.Desk.muted());
        status.setAlignmentX(CENTER_ALIGNMENT);
        center.add(status);

        JLabel version = new JLabel("Version 1.0", SwingConstants.CENTER);
        version.setFont(font(Weight.REGULAR, SPLASH_VERSION));
        version.setForeground(Theme.Desk.muted());
        version.setBorder(new EmptyBorder(0, 0, SPLASH_VERSION_BOTTOM, 0));

        background.add(center, BorderLayout.CENTER);
        background.add(version, BorderLayout.SOUTH);
        setContentPane(background);
        setSize(SPLASH_WIDTH, SPLASH_HEIGHT);
        setLocationRelativeTo(null);
        try {
            setBackground(SPLASH_TRANSPARENT);
            setShape(new RoundRectangle2D.Double(0, 0, SPLASH_WIDTH, SPLASH_HEIGHT,
                    2 * SPLASH_RADIUS, 2 * SPLASH_RADIUS));
        } catch (RuntimeException unsupported) {
            setBackground(GRADIENT_START);
        }
        progressTimer.start();
    }

    /** Completes the startup display after the progress reaches its end. */
    public void finish(boolean connected, Runnable completion) {
        status.setText(connected ? "Loading\u2026" : "Database connection unavailable");
        this.completion = completion;
        finishing = true;
    }

    private void advanceProgress() {
        progressValue = Math.min(finishing ? 100 : 90, progressValue + (finishing ? 5 : 2));
        progress.setValue(progressValue);
        if (finishing && progressValue == 100
                && System.currentTimeMillis() - shownAt >= SPLASH_MINIMUM_MS) {
            progressTimer.stop();
            dispose();
            if (completion != null) {
                completion.run();
            }
        }
    }

    private static final class ProgressTrack extends JComponent {
        private int value;

        private ProgressTrack() {
            setPreferredSize(new Dimension(SPLASH_PROGRESS_WIDTH, SPLASH_PROGRESS_HEIGHT));
            setMinimumSize(getPreferredSize());
            setMaximumSize(getPreferredSize());
        }

        private void setValue(int value) {
            this.value = value;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            g.setColor(SPLASH_TRACK);
            g.fillRoundRect(0, 0, width, height, height, height);
            int fill = width * value / 100;
            if (fill > 0) {
                g.setColor(Theme.Desk.GREEN);
                g.fillRoundRect(0, 0, fill, height, height, height);
            }
            g.dispose();
        }
    }
}
