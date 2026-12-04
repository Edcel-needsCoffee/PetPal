package com.petpal.ui.components;

import javax.swing.*;
import java.awt.*;
import static com.petpal.util.Theme.Desk.*;

public final class PillLabel extends JLabel {
    public enum Tone { SUCCESS, WARNING, DANGER }
    private final Color fill;

    public PillLabel(String text, Tone tone) {
        super(text, CENTER);
        fill = switch (tone) { case SUCCESS -> SUCCESS_BG; case WARNING -> WARNING_BG; case DANGER -> DANGER_BG; };
        setForeground(switch (tone) { case SUCCESS -> SUCCESS_TEXT; case WARNING -> WARNING_TEXT; case DANGER -> DANGER_TEXT; });
        setFont(font(Weight.MEDIUM, BADGE_TEXT));
        setBorder(BorderFactory.createEmptyBorder(SMALL / 2, SMALL, SMALL / 2, SMALL));
        setOpaque(false);
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = PaintSupport.graphics(graphics);
        g.setColor(fill);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g.dispose();
        super.paintComponent(graphics);
    }
}
