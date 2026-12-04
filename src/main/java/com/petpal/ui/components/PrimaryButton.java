package com.petpal.ui.components;

import static com.petpal.util.Theme.Desk.CONTROL_HEIGHT;
public final class PrimaryButton extends DeskButton {
    public PrimaryButton(String text) { super(text, Style.PRIMARY, CONTROL_HEIGHT); }

    public PrimaryButton(String text, int height, int fontSize) {
        super(text, Style.PRIMARY, height, fontSize);
    }
}
