package com.petpal.ui.components;

import javax.swing.*;
import java.awt.Dimension;
import static com.petpal.util.Theme.Desk.*;
public final class SidebarButton extends DeskButton {
    public SidebarButton(String text, Icon icon) {
        super(text, Style.SIDEBAR, NAV);
        setIcon(icon);
        setDisabledIcon(icon);
        setIconTextGap(NAV_ICON_GAP);
        setHorizontalAlignment(LEFT);
        setAlignmentX(LEFT_ALIGNMENT);
        setMaximumSize(new Dimension(Integer.MAX_VALUE, NAV));
    }
}
