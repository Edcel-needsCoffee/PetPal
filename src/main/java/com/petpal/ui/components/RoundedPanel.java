package com.petpal.ui.components;

import javax.swing.*;
import java.awt.*;
import static com.petpal.util.Theme.Desk.*;
import static com.petpal.util.Theme.Startup.*;

public final class RoundedPanel extends JPanel {
    public enum Style { CARD, PLAIN, PREVIEW, LOGIN }
    private final Style style;

    public RoundedPanel(LayoutManager layout, Style style, int padding) {
        this(layout, style, new Insets(padding, padding, padding, padding));
    }

    public RoundedPanel(LayoutManager layout, Style style, Insets padding) {
        super(layout);
        this.style = style;
        setOpaque(false);
        int shadowInset = hasShadow() ? SHADOW_EXTENT : 0;
        setBorder(BorderFactory.createEmptyBorder(padding.top, padding.left,
                padding.bottom + shadowInset, padding.right + shadowInset));
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = PaintSupport.graphics(graphics);
        int radius = style == Style.LOGIN ? LOGIN_RADIUS
                : 2 * (style == Style.PREVIEW ? PREVIEW : CARD);
        int shadowInset = hasShadow() ? SHADOW_EXTENT : 0;
        int x = hasShadow() ? 0 : 1;
        int width = getWidth() - shadowInset - (hasShadow() ? 0 : 2);
        int height = getHeight() - shadowInset - (hasShadow() ? 0 : 1);
        if (hasShadow()) {
            for (int i = 0; i < SHADOW_LAYERS; i++) {
                int offset = (i + 1) * SHADOW_STEP;
                int expansion = (i + 1) * SHADOW_STEP;
                g.setComposite(AlphaComposite.SrcOver.derive(SHADOW_ALPHA[i] / 255f));
                g.setColor(SHADOW_INK);
                g.fillRoundRect(x, offset, width + expansion, height + expansion,
                        radius + expansion, radius + expansion);
            }
            g.setComposite(AlphaComposite.SrcOver);
        }
        g.setColor(style == Style.PREVIEW ? previewFill() : style == Style.LOGIN ? WHITE : top());
        g.fillRoundRect(x, 0, width, height, radius, radius);
        if (style == Style.CARD || style == Style.LOGIN) {
            g.setColor(style == Style.LOGIN ? LOGIN_CARD_BORDER : CARD_BORDER);
            g.setStroke(new BasicStroke(style == Style.LOGIN ? LOGIN_CARD_BORDER_WIDTH : CARD_BORDER_WIDTH));
            g.drawRoundRect(x, 0, width - 1, height - 1, radius, radius);
        }
        if (style == Style.PREVIEW) {
            g.setColor(DASH);
            g.setStroke(new BasicStroke(STROKE, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, DASH_PATTERN, 0));
            g.drawRoundRect(x, 1, width - 1, height - 2, radius, radius);
        }
        g.dispose();
        super.paintComponent(graphics);
    }

    private boolean hasShadow() {
        return style == Style.CARD || style == Style.LOGIN;
    }
}
