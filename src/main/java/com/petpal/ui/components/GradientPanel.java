package com.petpal.ui.components;

import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.JViewport;
import java.awt.*;
import static com.petpal.util.Theme.Desk.*;

public final class GradientPanel extends JPanel implements Scrollable {
    private final boolean sidebar;
    private final Color startColor;
    private final Color endColor;

    public GradientPanel(LayoutManager layout, boolean sidebar) {
        this(layout, sidebar, null, null);
    }

    public GradientPanel(LayoutManager layout, boolean sidebar, Color startColor, Color endColor) {
        super(layout);
        this.sidebar = sidebar;
        this.startColor = startColor;
        this.endColor = endColor;
        setOpaque(false);
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = PaintSupport.graphics(graphics);
        Color from = startColor == null ? top() : startColor;
        Color to = endColor == null ? (sidebar ? sideEnd() : pageEnd()) : endColor;
        g.setPaint(new GradientPaint(0, 0, from, sidebar ? 0 : getWidth(), Math.max(1, getHeight()), to));
        g.fillRect(0, 0, getWidth(), getHeight());
        if (sidebar) {
            g.setColor(line());
            g.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
        }
        g.dispose();
        super.paintComponent(graphics);
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return GAP; }
    @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return Math.max(GAP, (orientation == javax.swing.SwingConstants.VERTICAL ? visible.height : visible.width) - GAP);
    }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() {
        return getParent() instanceof JViewport viewport && viewport.getHeight() > getPreferredSize().height;
    }
}
