package com.petpal.ui.components;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import static com.petpal.util.Theme.Desk.*;

public final class LineIcon implements Icon {
    public enum Kind { DASHBOARD, PEOPLE, SYRINGE, CALENDAR, FLASK, REPORTS, SETTINGS, SEARCH, LOG }
    private final Kind kind;
    public LineIcon(Kind kind) { this.kind = kind; }
    public int getIconWidth() { return ICON; }
    public int getIconHeight() { return ICON; }

    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = PaintSupport.graphics(graphics);
        g.translate(x, y);
        g.scale(ICON / 20d, ICON / 20d);
        g.setColor(component instanceof DeskButton button ? button.iconColor() : component.getForeground());
        g.setStroke(new BasicStroke(LINE_ICON_STROKE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case DASHBOARD -> { for (int i : new int[]{3, 11}) for (int j : new int[]{3, 11}) g.drawRoundRect(i, j, 6, 6, 2, 2); }
            case PEOPLE -> { g.drawOval(5, 3, 5, 5); g.drawArc(2, 10, 11, 7, 0, 180); g.drawArc(10, 4, 5, 5, -85, 170); g.drawArc(12, 11, 6, 6, 0, 130); }
            case SYRINGE -> { line(g, 3,17, 6,14, 6,11, 12,5, 15,8, 9,14, 6,14); line(g, 11,4, 16,9); line(g, 14,6, 17,3); line(g, 15,2, 18,5); }
            case CALENDAR -> { g.drawRoundRect(3, 5, 14, 12, 2, 2); line(g, 3,9, 17,9); line(g, 6,3, 6,7); line(g, 14,3, 14,7); }
            case FLASK -> { line(g, 7,3, 13,3); line(g, 8,3, 8,8, 4,15, 5,17, 15,17, 16,15, 12,8, 12,3); line(g, 6,13, 14,13); }
            case REPORTS -> { line(g, 3,16, 17,16); line(g, 6,13, 6,8); line(g, 10,13, 10,4); line(g, 14,13, 14,9); }
            case SETTINGS -> { g.drawOval(5, 5, 10, 10); g.drawOval(8, 8, 4, 4); line(g,10,2,10,5); line(g,10,15,10,18); line(g,2,10,5,10); line(g,15,10,18,10); line(g,4,4,6,6); line(g,14,14,16,16); line(g,4,16,6,14); line(g,14,6,16,4); }
            case SEARCH -> { g.drawOval(4, 4, 9, 9); line(g, 12,12, 16,16); }
            case LOG -> { g.drawRoundRect(4, 3, 12, 14, 2, 2); line(g, 7,7, 13,7); line(g, 7,10, 13,10); line(g, 7,13, 11,13); }
        }
        g.dispose();
    }

    private void line(Graphics2D g, int... points) {
        Path2D path = new Path2D.Float();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
        g.draw(path);
    }
}
