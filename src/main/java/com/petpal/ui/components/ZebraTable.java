package com.petpal.ui.components;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.*;
import static com.petpal.util.Theme.Desk.*;

public final class ZebraTable extends JTable {
    public ZebraTable(TableModel model) {
        super(model);
        setRowHeight(ROW);
        setShowGrid(false);
        setIntercellSpacing(new Dimension(0, 0));
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setAutoResizeMode(AUTO_RESIZE_ALL_COLUMNS);
        setFillsViewportHeight(true);
        setBackground(top());
        setSelectionBackground(selection());
        getTableHeader().setReorderingAllowed(false);
        getTableHeader().setBackground(top());
        getTableHeader().setPreferredSize(new Dimension(0, TABLE_HEADER));
        getTableHeader().setDefaultRenderer((table, value, selected, focus, row, col) -> {
            JLabel label = new JLabel(String.valueOf(value).toUpperCase(java.util.Locale.ROOT));
            label.setFont(font(Weight.MEDIUM, TABLE_HEADER_TEXT).deriveFont(
                    java.util.Map.of(java.awt.font.TextAttribute.TRACKING, 0.06f)));
            label.setForeground(muted());
            label.setOpaque(true);
            label.setBackground(top());
            label.setBorder(BorderFactory.createEmptyBorder(0, TABLE_CELL_PADDING, 0, TABLE_CELL_PADDING));
            return label;
        });
        setDefaultRenderer(Object.class, (table, value, selected, focus, row, col) -> {
            JLabel label = new JLabel(value == null ? "" : value.toString());
            label.setFont(font(Weight.REGULAR, TABLE_TEXT));
            label.setForeground(ink());
            return wrap(label, row, selected, focus);
        });
    }

    public JPanel wrap(JComponent content, int row, boolean selected, boolean focus) {
        JPanel panel = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = PaintSupport.graphics(graphics);
                doLayout();
                if (content instanceof JPanel child) {
                    child.doLayout();
                }
                super.paintComponent(g);
                g.dispose();
            }
        };
        panel.setBackground(selected ? selection() : row % 2 == 0 ? top() : stripe());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, focus ? PENDING : divider()),
                BorderFactory.createEmptyBorder(0, TABLE_CELL_PADDING, 0, TABLE_CELL_PADDING)));
        panel.add(content);
        return panel;
    }
}
