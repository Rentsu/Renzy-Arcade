package com.renzy.arcade;

/** Semantic colors for puzzle and strategy canvases; game rules stay independent. */
final class GamePalette {
    private static final int[] DARK_NUMBERS = {
        0, 0xff89b8ff, 0xffb9f66c, 0xffffa97d, 0xffc9a4ff,
        0xffffcf75, 0xff80ddd8, 0xffff8ca1, 0xffe9eaf0
    };
    private static final int[] LIGHT_NUMBERS = {
        0, 0xff2057a3, 0xff35651e, 0xffa0371e, 0xff684099,
        0xff805000, 0xff11665f, 0xffa41f30, 0xff1c1c1c
    };

    final ArcadeTheme theme;
    final int frame, cell, last, win, line;
    final int mineOpen, mineClosed, mineHit, mineMark, mineError;

    GamePalette(ArcadeTheme theme) {
        this.theme = theme;
        frame = theme.panel;
        cell = theme.raised;
        last = theme.selected;
        win = theme.selected;
        line = theme.muted;
        mineOpen = theme.panel;
        mineClosed = mix(theme.raised, theme.text, 0.18);
        mineHit = theme.selected;
        mineMark = readable(theme.warning, mineClosed);
        mineError = readable(theme.error, mineHit);
    }

    int mineNumber(int number) {
        int preferred = (theme.light ? LIGHT_NUMBERS : DARK_NUMBERS)[number];
        return readable(preferred, mineOpen);
    }

    private int readable(int preferred, int background) {
        if (contrast(preferred, background) >= 4.5) return preferred;
        if (contrast(theme.text, background) >= 4.5) return theme.text;
        return theme.light ? 0xff000000 : 0xffffffff;
    }

    static int inkFor(int background) {
        return contrast(0xff000000, background) >= contrast(0xffffffff, background)
            ? 0xff000000 : 0xffffffff;
    }

    int chessSquare(int style, boolean light) {
        if (style >= 0 && style < 3) {
            return (light ? new int[]{0xffe7edf0, 0xffeeeed2, 0xfff2d9b5}
                : new int[]{0xff7896ac, 0xff769656, 0xffa67857})[style];
        }
        return light ? mix(theme.panel, theme.text, theme.light ? .06 : .58)
            : mix(theme.panel, theme.accent, theme.light ? .65 : .22);
    }

    int tileColor(int value) {
        int level = Math.min(12, Math.max(1, Integer.numberOfTrailingZeros(value)));
        return mix(theme.raised, level > 8 ? theme.secondary : theme.accent,
            .15 + level * .065);
    }

    static int mix(int from, int to, double amount) {
        int result = 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = (from >> shift) & 255;
            int b = (to >> shift) & 255;
            result |= ((int) Math.round(a + (b - a) * amount)) << shift;
        }
        return result;
    }

    static double contrast(int first, int second) {
        double a = luminance(first);
        double b = luminance(second);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double luminance(int color) {
        return 0.2126 * channel((color >> 16) & 255)
            + 0.7152 * channel((color >> 8) & 255)
            + 0.0722 * channel(color & 255);
    }

    private static double channel(int value) {
        double v = value / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
