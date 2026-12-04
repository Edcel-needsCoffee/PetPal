package com.petpal.util;

import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.util.logging.Level;

/** Shared colors, typography, spacing, and look-and-feel setup. */
public final class Theme {
    public static final Color PRIMARY = new Color(0x0F766E);
    public static final Color SIDEBAR_BACKGROUND = new Color(0x104842);
    public static final Color SIDEBAR_HOVER = new Color(0x1A5C54);
    public static final Color SIDEBAR_TEXT = new Color(0xD1FAE5);
    public static final Color SIDEBAR_RULE = new Color(0x3A6E66);
    public static final Color PALE_TEAL = new Color(0x99F6E4);
    public static Color PAGE_BACKGROUND = new Color(0xF3F4F6);
    public static Color SURFACE = Color.WHITE;
    public static Color PRIMARY_TEXT = new Color(0x1F2937);
    public static Color MUTED_TEXT = new Color(0x6B7280);
    public static Color BORDER = new Color(0xE5E7EB);
    public static Color TABLE_ALTERNATE = new Color(0xF8FAFC);
    public static Color TABLE_SELECTION = new Color(0xCCFBF1);
    public static Color SUCCESS = new Color(0x15803D);
    public static Color ERROR = new Color(0xB91C1C);
    public static Color ACCENT_TEXT = PRIMARY;

    public static final int SPACE_SMALL = 8;
    public static final int SPACE_MEDIUM = 16;
    public static final int SPACE_LARGE = 24;

    private Theme() {
    }

    /** Dashboard and shared workspace design tokens. */
    public static final class Desk {
        public static final int WINDOW_WIDTH = 1280, WINDOW_HEIGHT = 820, MIN_WIDTH = 1100, MIN_HEIGHT = 700;
        public static final int SIDEBAR = 248, PAD_X = 40, PAD_Y = 32, SECTION = 24, GAP = 16, SMALL = 8;
        public static final int CARD = 20, PREVIEW = 16, CONTROL = 14, CONTROL_HEIGHT = 46, NAV = 44;
        public static final int LOGO = 44, AVATAR = 40, ICON = 20, ROW = 56, TABLE_HEADER = 36;
        public static final int TITLE = 26, HEADING = 18, WORKSPACE_PAGE_TITLE = 20;
        public static final int STAT = 30, STAT_LABEL = 13, BODY = 14;
        public static final int SMALL_TEXT = 12, NAV_TEXT = 14, PET = 20, CLIENT = 14;
        public static final int USER_NAME = 13, USER_ROLE = 12;
        public static final int BADGE_TEXT = 12, TABLE_TEXT = 13, TABLE_DESCRIPTION = 12, TABLE_HEADER_TEXT = 11;
        public static final int FILTER = 36, CIRCLE = 32, CONNECTOR = 4, STROKE = 2;
        public static final int SEARCH = 300, SEARCH_PADDING = 12, PAGE_ROWS = 4, TABLE_MIN_ROWS = 5;
        public static final int TABLE_BASE_WIDTH = 500;
        public static final int TABLE_MIN_HEIGHT = TABLE_HEADER + TABLE_MIN_ROWS * ROW, TABLE_RATIO_SCALE = 100;
        public static final int[] TABLE_WIDTH_RATIOS = {34, 22, 12, 14, 18};
        public static final int TABLE_CELL_PADDING = 12;
        public static final int NAV_ITEM_GAP = 4, NAV_ICON_GAP = 12;
        public static final int HEADER_CONTROL_GAP = 12, BUTTON_TEXT = 14, BUTTON_MIN_WIDTH = 190;
        public static final int BUTTON_PADDING = 12, PRIMARY_BUTTON_PADDING = 24, FILTER_PADDING = 4;
        public static final int DASHBOARD_STACK_BREAKPOINT = 925;
        public static final int DETAILS_LEFT_RATIO = 62, DETAILS_RATIO_SCALE = 100;
        public static final int SHADOW_LAYERS = 4, SHADOW_STEP = 2;
        public static final int SHADOW_EXTENT = SHADOW_LAYERS * SHADOW_STEP;
        public static final int CARD_BORDER_WIDTH = 1;
        public static final float LINE_ICON_STROKE = 1.5f;
        public static final Color GREEN = new Color(0x3A7A70), WHITE = Color.WHITE;
        public static final Color SHADOW_INK = new Color(30, 70, 65);
        public static final Color NAV_ICON = new Color(0x2F403D), CARD_BORDER = new Color(0xE6EEEC);
        public static final Color AVATAR_FILL = new Color(0xD3E6E2), DASH = new Color(0xB5CCC8);
        public static final Color PENDING = new Color(0x8DAAA5);
        public static final Color SUCCESS_BG = new Color(0xD9EEE9), SUCCESS_TEXT = new Color(0x1F4F47);
        public static final Color WARNING_BG = new Color(0xFDF0D5), WARNING_TEXT = new Color(0x6A4A10);
        public static final Color DANGER_BG = new Color(0xFBE3DC), DANGER_TEXT = new Color(0x8A2F1A);
        private static final Color PAGE_END = new Color(0xEEF5F4), SIDE_END = new Color(0xE9F2F0);
        private static final Color INK = new Color(0x1F2D2B), MUTED = new Color(0x5A6B68);
        private static final Color LINE = new Color(0xDCE7E5), STRIPE = new Color(0xF5F9F8);
        private static final Color DIVIDER = new Color(0xE6EEEC), PREVIEW_FILL = new Color(0xEEF5F3);
        private static final Color SELECT = new Color(0xE5F2EE);
        public static final float[] DASH_PATTERN = {4, 4};
        /** Alpha byte equivalents of 6%, 5%, 3%, and 2% shadow opacity. */
        public static final int[] SHADOW_ALPHA = {15, 13, 8, 5};
        public enum Weight { REGULAR, MEDIUM, SEMIBOLD, BOLD }
        private static final Font[] FONTS = {
                load("Regular", Font.PLAIN), load("Medium", Font.PLAIN),
                load("SemiBold", Font.BOLD), load("Bold", Font.BOLD)
        };

        private Desk() {}

        private static Font load(String weight, int fallback) {
            try (var input = Theme.class.getResourceAsStream("/fonts/Poppins-" + weight + ".ttf")) {
                if (input != null) {
                    Font font = Font.createFont(Font.TRUETYPE_FONT, input);
                    java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
                    return font;
                }
            } catch (java.io.IOException | java.awt.FontFormatException failure) {
                AppLogger.log(Level.WARNING, "Could not load Poppins " + weight, failure);
            }
            return new Font(Font.SANS_SERIF, fallback, BODY);
        }

        public static Font font(Weight weight, int size) { return FONTS[weight.ordinal()].deriveFont((float) size); }
        private static boolean dark() { return !WHITE.equals(SURFACE); }
        public static Color top() { return dark() ? SURFACE : WHITE; }
        public static Color pageEnd() { return dark() ? PAGE_BACKGROUND : PAGE_END; }
        public static Color sideEnd() { return dark() ? PAGE_BACKGROUND : SIDE_END; }
        public static Color ink() { return dark() ? PRIMARY_TEXT : INK; }
        public static Color muted() { return dark() ? MUTED_TEXT : MUTED; }
        public static Color line() { return dark() ? BORDER : LINE; }
        public static Color stripe() { return dark() ? TABLE_ALTERNATE : STRIPE; }
        public static Color divider() { return dark() ? BORDER : DIVIDER; }
        public static Color previewFill() { return dark() ? TABLE_ALTERNATE : PREVIEW_FILL; }
        public static Color selection() { return dark() ? TABLE_SELECTION : SELECT; }
    }

    /** Splash and sign-in screen design tokens. */
    public static final class Startup {
        public static final int SPLASH_WIDTH = 560, SPLASH_HEIGHT = 380, SPLASH_RADIUS = 20;
        public static final int SPLASH_LOGO = 96, SPLASH_TITLE = 28, SPLASH_SUBTITLE = 13;
        public static final int SPLASH_PROGRESS_WIDTH = 180, SPLASH_PROGRESS_HEIGHT = 4;
        public static final int SPLASH_STATUS = 12, SPLASH_VERSION = 11, SPLASH_MINIMUM_MS = 1200;
        public static final int SPLASH_LOGO_GAP = 14, SPLASH_TITLE_GAP = 4, SPLASH_PROGRESS_GAP = 30;
        public static final int SPLASH_STATUS_GAP = 8, SPLASH_VERSION_BOTTOM = 28;
        public static final float SPLASH_SUBTITLE_TRACKING = 0.12f;

        public static final int LOGIN_WINDOW_WIDTH=520, LOGIN_WINDOW_HEIGHT=680, LOGIN_MIN_WIDTH=380, LOGIN_MIN_HEIGHT=560;
        public static final double APP_SCREEN_FRACTION = 0.90;
        public static final int APP_MIN_WIDTH=1000, APP_MIN_HEIGHT=650, COMPACT_WIDTH=900, WIDE_WIDTH=1280, COLLAPSED_SIDEBAR=72;
        public static final int LOGIN_WINDOW_MARGIN=48, LOGIN_BRAND_ICON=36, LOGIN_RULE_GAP=24, LOGIN_HELPER_GAP=22;
        public static final int LOGIN_CARD_WIDTH = 400, LOGIN_RADIUS = 28;
        public static final int LOGIN_PAD_TOP = 32, LOGIN_PAD_SIDE = 32, LOGIN_PAD_BOTTOM = 32;
        public static final int LOGIN_CONTENT_WIDTH = LOGIN_CARD_WIDTH - 2 * LOGIN_PAD_SIDE;
        public static final int LOGIN_LOGO = 64, LOGIN_TITLE = 24, LOGIN_SUBTITLE = 14;
        public static final int LOGIN_INTRO_GAP = 30, LOGIN_FIELD_GAP = 16, LOGIN_LABEL_GAP = 6;
        public static final int LOGIN_LOGO_TITLE_GAP = 14, LOGIN_TITLE_SUBTITLE_GAP = 6;
        public static final int LOGIN_CHECKBOX_TOP_GAP = 4;
        public static final int LOGIN_FIELD_HEIGHT = 44, LOGIN_FIELD_RADIUS = 14, LOGIN_FIELD_PADDING = 16;
        public static final int LOGIN_LABEL = 13, LOGIN_FIELD_TEXT = 14, LOGIN_CHECKBOX_TEXT = 13;
        public static final int LOGIN_VALIDATION_TEXT = 12, LOGIN_VALIDATION_HEIGHT = 16;
        public static final int LOGIN_CHECKBOX_HEIGHT = 20, LOGIN_CHECKBOX_ICON = 16, LOGIN_CHECKBOX_GAP = 8;
        public static final int LOGIN_BUTTON_HEIGHT = 50, LOGIN_BUTTON_TEXT = 15, LOGIN_BUTTON_GAP = 24;
        public static final int LOGIN_STATUS_GAP = 22, LOGIN_STATUS_TEXT = 12, LOGIN_STATUS_DOT = 8;
        public static final int LOGIN_STATUS_DOT_GAP = 8, LOGIN_FIELD_BORDER_WIDTH = 1;
        public static final int LOGIN_FOCUS_BORDER_WIDTH = 2, LOGIN_CARD_BORDER_WIDTH = 1;

        public static final float LOGIN_FIELD_STROKE = 1f, LOGIN_FOCUS_STROKE = 2f;
        public static final float LOGIN_SUBTITLE_TRACKING = 0f;
        public static final Color GRADIENT_START = Color.WHITE, GRADIENT_END = new Color(0xEEF5F4);
        public static final Color SPLASH_TRANSPARENT = new Color(0, 0, 0, 0);
        public static final Color LOGIN_TEXT = new Color(0x1F2D2B), LOGIN_MUTED = new Color(0x5A6B68);
        public static final Color LOGIN_LABEL_COLOR = new Color(0x2F403D), LOGIN_FIELD_BACKGROUND = new Color(0xF8FBFA);
        public static final Color LOGIN_FIELD_BORDER = new Color(0xBFD3CF), LOGIN_ERROR = new Color(0x8A2F1A);
        public static final Color LOGIN_FOCUS = new Color(0x3A7A70), LOGIN_CARD_BORDER = new Color(0xE6EEEC);
        public static final Color SPLASH_TRACK = new Color(0xDCE7E5);

        private Startup() {}
    }

    /** Applies FlatLaf light styling, falling back to Nimbus if FlatLaf is unavailable. */
    public static void applyLookAndFeel() {
        boolean dark = ClinicPreferences.load().dark();
        PAGE_BACKGROUND = new Color(dark ? 0x181C20 : 0xF3F4F6);
        SURFACE = dark ? new Color(0x22272E) : Color.WHITE;
        PRIMARY_TEXT = new Color(dark ? 0xEDF2F7 : 0x1F2937);
        MUTED_TEXT = new Color(dark ? 0xB4BFCC : 0x6B7280);
        BORDER = new Color(dark ? 0x46515D : 0xE5E7EB);
        TABLE_ALTERNATE = new Color(dark ? 0x29313A : 0xF8FAFC);
        TABLE_SELECTION = new Color(dark ? 0x19554E : 0xCCFBF1);
        SUCCESS = new Color(dark ? 0x86EFAC : 0x15803D);
        ERROR = new Color(dark ? 0xFCA5A5 : 0xB91C1C);
        ACCENT_TEXT = dark ? PALE_TEAL : PRIMARY;
        try {
            UIManager.setLookAndFeel(dark ? new FlatDarkLaf() : new FlatLightLaf());
        } catch (Exception | LinkageError exception) {
            AppLogger.log(Level.WARNING, "FlatLaf could not be loaded; falling back to Nimbus.", exception);
            applyNimbusFallback();
        }

        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", Desk.GREEN);
        UIManager.put("Button.focusedBorderColor", Desk.GREEN);
        UIManager.put("TextField.focusedBorderColor", Desk.GREEN);
        UIManager.put("PasswordField.focusedBorderColor", Desk.GREEN);
        UIManager.put("CheckBox.focusedBorderColor", Desk.GREEN);
        UIManager.put("swing.aatext", Boolean.TRUE);
        UIManager.put(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        UIManager.put("defaultFont", bodyFont(14));
    }

    /** Returns a body font using Segoe UI where available. */
    public static Font bodyFont(int size) {
        return new Font("Segoe UI", Font.PLAIN, size);
    }

    /** Returns a heading font using Segoe UI where available. */
    public static Font headingFont(int size) {
        return new Font("Segoe UI", Font.BOLD, size);
    }

    private static void applyNimbusFallback() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception | LinkageError exception) {
            AppLogger.log(Level.SEVERE, "Nimbus and system look-and-feel setup failed.", exception);
        }
    }
}
