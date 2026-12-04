package com.petpal.ui.components;

import javax.swing.*;
import java.awt.*;
import static com.petpal.util.Theme.Desk.*;

public final class SearchField extends JPanel {
    private final JTextField field = new JTextField();

    public SearchField(String placeholder) {
        super(new BorderLayout(SMALL, 0));
        setOpaque(false);
        Dimension fixedSize = new Dimension(SEARCH, CONTROL_HEIGHT);
        setPreferredSize(fixedSize);
        setMaximumSize(fixedSize);
        setMinimumSize(fixedSize);
        setBorder(BorderFactory.createEmptyBorder(0, SEARCH_PADDING, 0, SEARCH_PADDING));
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder());
        field.setFont(font(Weight.REGULAR, SMALL_TEXT));
        field.setForeground(ink());
        field.putClientProperty("JTextField.placeholderText", placeholder);
        field.getAccessibleContext().setAccessibleName(placeholder);
        JLabel icon = new JLabel(new LineIcon(LineIcon.Kind.SEARCH));
        icon.setForeground(muted());
        add(icon, BorderLayout.WEST);
        add(field, BorderLayout.CENTER);
    }

    public JTextField input() { return field; }
    @Override public Dimension getPreferredSize() { return new Dimension(SEARCH, CONTROL_HEIGHT); }
    @Override public Dimension getMinimumSize() { return new Dimension(SEARCH, CONTROL_HEIGHT); }
    @Override public Dimension getMaximumSize() { return new Dimension(SEARCH, CONTROL_HEIGHT); }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = PaintSupport.graphics(graphics);
        g.setColor(top());
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 2 * CONTROL, 2 * CONTROL);
        g.setColor(line());
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 2 * CONTROL, 2 * CONTROL);
        g.dispose();
        super.paintComponent(graphics);
    }
}
