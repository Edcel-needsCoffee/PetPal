package com.petpal.ui.components;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import static com.petpal.util.Theme.Desk.*;

public final class LogoIcon implements Icon {
    private final int size;

    public LogoIcon() {
        this(LOGO);
    }

    public LogoIcon(int size) {
        this.size = size;
    }

    public int getIconWidth() { return size; }
    public int getIconHeight() { return size; }

    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = PaintSupport.graphics(graphics);
        g.translate(x, y);
        g.scale(size / 44d, size / 44d);
        g.setColor(GREEN);
        g.fillOval(0, 0, 44, 44);
        Path2D drop = new Path2D.Double();
        drop.moveTo(22, 9);
        drop.curveTo(18, 15, 12, 21, 12, 27);
        drop.curveTo(12, 40, 32, 40, 32, 27);
        drop.curveTo(32, 21, 26, 15, 22, 9);
        drop.closePath();
        g.setColor(WHITE);
        g.fill(drop);
        g.setColor(GREEN);
        g.fillRoundRect(20, 21, 4, 11, 3, 3);
        g.fillRoundRect(17, 24, 10, 4, 3, 3);
        g.dispose();
    }
}
