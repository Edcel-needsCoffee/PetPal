package com.petpal.ui.components;

import javax.swing.*;
import java.awt.*;
import static com.petpal.util.Theme.Desk.*;

public final class StepCircle extends JComponent {
    private final String text;
    private final boolean done;

    public StepCircle(String text, boolean done) {
        this.text = text;
        this.done = done;
        setPreferredSize(new Dimension(CIRCLE, CIRCLE));
        setToolTipText("…".equals(text) ? "Additional doses" : "Dose " + text + (done ? " given" : " pending"));
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = PaintSupport.graphics(graphics);
        g.setColor(done ? GREEN : PENDING);
        if (done) {
            g.fillOval(0, 0, CIRCLE - 1, CIRCLE - 1);
        } else {
            g.setStroke(new BasicStroke(STROKE));
            g.drawOval(1, 1, CIRCLE - 3, CIRCLE - 3);
        }
        g.setFont(font(Weight.MEDIUM, SMALL_TEXT));
        g.setColor(done ? WHITE : muted());
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (CIRCLE - metrics.stringWidth(text)) / 2,
                (CIRCLE + metrics.getAscent() - metrics.getDescent()) / 2);
        g.dispose();
    }

    public static JComponent connector(boolean done) {
        return new JComponent() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = PaintSupport.graphics(graphics);
                g.setColor(done ? GREEN : DASH);
                g.fillRect(0, (getHeight() - CONNECTOR) / 2, getWidth(), CONNECTOR);
                g.dispose();
            }
        };
    }
}
