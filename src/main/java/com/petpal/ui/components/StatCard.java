package com.petpal.ui.components;

import javax.swing.*;
import java.awt.*;
import static com.petpal.util.Theme.Desk.*;

public final class StatCard extends JPanel {
    private final JLabel number = new JLabel("—");

    public StatCard(String title, String badge, PillLabel.Tone tone) {
        super(new BorderLayout());
        setOpaque(false);
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, SMALL / 2), RoundedPanel.Style.CARD, GAP);
        JLabel name = new JLabel(title);
        name.setFont(font(Weight.REGULAR, STAT_LABEL));
        name.setForeground(muted());
        number.setFont(font(Weight.MEDIUM, STAT));
        number.setForeground(ink());
        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badges.setOpaque(false);
        badges.add(new PillLabel(badge, tone));
        card.add(name, BorderLayout.NORTH);
        card.add(number, BorderLayout.CENTER);
        card.add(badges, BorderLayout.SOUTH);
        add(card);
    }

    public void setNumber(String value) { number.setText(value); }
}
