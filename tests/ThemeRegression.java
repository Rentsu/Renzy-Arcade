package com.renzy.arcade;

/** Java-only tests for the shared semantic theme contract. */
public final class ThemeRegression {
    private static int checks;

    private static void check(boolean valid, String message) {
        checks++;
        if (!valid) throw new AssertionError(message);
    }

    private static double linear(int channel) {
        double s = channel / 255.0;
        return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    private static double luminance(int color) {
        return 0.2126 * linear((color >> 16) & 255)
            + 0.7152 * linear((color >> 8) & 255)
            + 0.0722 * linear(color & 255);
    }

    private static void contrast(ArcadeTheme theme, int ink, int surface) {
        double a = luminance(ink), b = luminance(surface);
        double ratio = (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
        check(ratio >= 4.5, theme.id + " contrast ratio " + ratio);
    }

    public static void main(String[] args) {
        check(ArcadeTheme.values().length == 4, "Exactly four themes");
        check(ArcadeTheme.fromId(null) == ArcadeTheme.ARCADE, "Null preference fallback");
        check(ArcadeTheme.fromId("") == ArcadeTheme.ARCADE, "Empty preference fallback");
        check(ArcadeTheme.fromId("invalid") == ArcadeTheme.ARCADE, "Unknown preference fallback");
        for (ArcadeTheme theme : ArcadeTheme.values()) {
            check(ArcadeTheme.fromId(theme.id) == theme, "Preference round trip");
            check(theme.light == (theme == ArcadeTheme.DAYLIGHT), "System bar appearance");
            for (int surface : new int[]{theme.bg, theme.panel, theme.raised, theme.selected}) {
                for (int ink : new int[]{theme.text, theme.muted, theme.accent, theme.success,
                        theme.warning, theme.error}) {
                    contrast(theme, ink, surface);
                }
            }
            contrast(theme, theme.ink, theme.fill);
        }
        System.out.println("PASS " + checks + " theme assertions");
    }
}
