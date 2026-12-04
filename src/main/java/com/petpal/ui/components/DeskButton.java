package com.petpal.ui.components;

import javax.swing.*;
import java.awt.*;
import static com.petpal.util.Theme.Desk.*;

abstract class DeskButton extends JButton {
    enum Style { PRIMARY, OUTLINE, FILTER, SIDEBAR }
    private final Style style;
    private final int height;
    private final int fontSize;
    private boolean active;

    DeskButton(String text, Style style, int height) {
        this(text, style, height, BUTTON_TEXT);
    }

    DeskButton(String text, Style style, int height, int fontSize) {
        super(text);
        this.style = style;
        this.height = height;
        this.fontSize = fontSize;
        setFont(font(style == Style.SIDEBAR ? Weight.REGULAR : Weight.MEDIUM,
                style == Style.SIDEBAR ? NAV_TEXT : fontSize));
        int padding = switch (style) {
            case FILTER -> FILTER_PADDING;
            case PRIMARY -> PRIMARY_BUTTON_PADDING;
            case SIDEBAR -> 0;
            case OUTLINE -> BUTTON_PADDING;
        };
        setBorder(BorderFactory.createEmptyBorder(0, padding, 0, padding));
        setContentAreaFilled(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFocusPainted(false);
        setActive(false);
    }

    public final void setActive(boolean active) {
        this.active = active;
        setFont(style == Style.SIDEBAR
                ? font(active ? Weight.MEDIUM : Weight.REGULAR, NAV_TEXT)
                : font(Weight.MEDIUM, fontSize));
        setForeground(active || style == Style.PRIMARY ? WHITE : ink());
        repaint();
    }

    Color iconColor() {
        return style == Style.SIDEBAR && !active ? NAV_ICON : getForeground();
    }

    @Override public Dimension getPreferredSize() {
        int width = super.getPreferredSize().width;
        if (style == Style.PRIMARY) {
            width = Math.max(width, BUTTON_MIN_WIDTH);
        }
        return new Dimension(width, height);
    }

    @Override public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = PaintSupport.graphics(graphics);
        boolean filled = style == Style.PRIMARY || active;
        boolean hover = getModel().isRollover();
        int radius = style == Style.FILTER ? height : 2 * CONTROL;
        if (filled || hover) {
            g.setColor(filled ? (hover ? GREEN.darker() : GREEN) : selection());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
        }
        if (!filled && style != Style.SIDEBAR || isFocusOwner()) {
            Object configuredFocusColor = getClientProperty("petpal.focusBorderColor");
            Color focusColor = configuredFocusColor instanceof Color color ? color : PENDING;
            g.setColor(isFocusOwner() ? focusColor : style == Style.OUTLINE ? DASH : line());
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, radius, radius);
        }
        g.dispose();
        super.paintComponent(graphics);
    }
}
