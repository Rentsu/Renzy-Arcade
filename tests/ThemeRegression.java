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
        check(ArcadeTheme.values().length == 11, "Exactly eleven themes");
        check(ArcadeTheme.fromId(null) == ArcadeTheme.ARCADE, "Null preference fallback");
        check(ArcadeTheme.fromId("") == ArcadeTheme.ARCADE, "Empty preference fallback");
        check(ArcadeTheme.fromId("invalid") == ArcadeTheme.ARCADE, "Unknown preference fallback");
        check(ArcadeTheme.CYBER.bg == 0xff0d0a1f, "Cyber background");
        check(ArcadeTheme.CYBER.fill == 0xffa855f7, "Cyber primary fill");
        check(ArcadeTheme.CYBER.secondary == 0xff22d3ee, "Cyber secondary");
        check(ArcadeTheme.HORIZON.bg == 0xff0b1220, "Horizon background");
        check(ArcadeTheme.HORIZON.fill == 0xffff7a1a, "Horizon primary fill");
        check(ArcadeTheme.HORIZON.secondary == 0xffffd166, "Horizon secondary");
        check(ArcadeTheme.CRIMSON.bg == 0xfffaf4e8, "Crimson background");
        check(ArcadeTheme.CRIMSON.fill == 0xffe63946, "Crimson primary fill");
        check(ArcadeTheme.CRIMSON.secondary == 0xff1c1c1c, "Crimson secondary");
        check(ArcadeTheme.VOLT.bg == 0xff080f1f, "Volt background");
        check(ArcadeTheme.VOLT.fill == 0xff3b82f6, "Volt primary fill");
        check(ArcadeTheme.VOLT.secondary == 0xffe0f2fe, "Volt secondary");
        check(ArcadeTheme.PULSE.bg == 0xff141218, "Pulse background");
        check(ArcadeTheme.PULSE.fill == 0xffff3d81, "Pulse primary fill");
        check(ArcadeTheme.PULSE.secondary == 0xffffe14d, "Pulse secondary");
        check(ArcadeTheme.OLED.bg == 0xff000000, "True OLED background");
        check(ArcadeTheme.resolveBoard("follow", ArcadeTheme.OLED) == ArcadeTheme.OLED, "Follow app");
        check(ArcadeTheme.resolveBoard("invalid", ArcadeTheme.CYBER) == ArcadeTheme.CYBER, "Invalid follows app");
        check(ArcadeTheme.resolveBoard("oled", ArcadeTheme.DAYLIGHT) == ArcadeTheme.OLED, "Independent board");
        check(ArcadeTheme.fromId("sahur") == ArcadeTheme.SAHUR, "Sahur preference");
        // Worst-case white background after the 75% black scrim.
        for (int ink : new int[]{ArcadeTheme.SAHUR.text, ArcadeTheme.SAHUR.muted,
                ArcadeTheme.SAHUR.accent, ArcadeTheme.SAHUR.success, ArcadeTheme.SAHUR.warning,
                ArcadeTheme.SAHUR.error}) {
            contrast(ArcadeTheme.SAHUR, ink, 0xff3f3f3f);
        }
        for (ArcadeTheme theme : ArcadeTheme.values()) {
            check(ArcadeTheme.fromId(theme.id) == theme, "Preference round trip");
            check(theme.light == (theme == ArcadeTheme.DAYLIGHT || theme == ArcadeTheme.CRIMSON),
                "System bar appearance");
            for (int surface : new int[]{theme.bg, theme.panel, theme.raised, theme.selected}) {
                for (int ink : new int[]{theme.text, theme.muted, theme.accent, theme.success,
                        theme.warning, theme.error}) {
                    contrast(theme, ink, surface);
                }
            }
            contrast(theme, theme.ink, theme.fill);
            int progress = theme.light ? theme.accent : theme.secondary;
            double a = luminance(progress), b = luminance(theme.track);
            double ratio = (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
            check(ratio >= 3.0, theme.id + " progress contrast ratio " + ratio);
        }
        System.out.println("PASS " + checks + " theme assertions");
    }
}
