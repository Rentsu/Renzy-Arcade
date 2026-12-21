package com.renzy.arcade;

public final class GamePaletteRegression {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        for (ArcadeTheme theme : ArcadeTheme.values()) {
            GamePalette palette = new GamePalette(theme);
            int light = palette.chessSquare(3, true), dark = palette.chessSquare(3, false);
            check(GamePalette.contrast(light, dark) >= 1.5, theme.id + " chess square distinction");
            for (int square : new int[]{light, dark}) {
                check(GamePalette.contrast(GamePalette.inkFor(square), square) >= 4.5, "Chess coordinates");
            }
            for (int level = 1; level <= 13; level++) {
                int tile = palette.tileColor(1 << level);
                check(GamePalette.contrast(GamePalette.inkFor(tile), tile) >= 4.5, "2048 tile text");
            }
            check(palette.frame == theme.panel, theme.id + " board theme");
            check(palette.cell == theme.raised, theme.id + " cell theme");
            check(palette.mineClosed != palette.mineOpen, theme.id + " open/closed distinction");
            check(GamePalette.contrast(palette.mineClosed, palette.mineOpen) >= 1.3,
                theme.id + " open/closed visibility");
            for (int n = 1; n <= 8; n++) {
                check(GamePalette.contrast(palette.mineNumber(n), palette.mineOpen) >= 4.5,
                    theme.id + " mine number " + n);
            }
            for (int surface : new int[] { palette.cell, palette.last, palette.win }) {
                for (int ink : new int[] { theme.accent, theme.warning, theme.text }) {
                    check(GamePalette.contrast(ink, surface) >= 4.5, theme.id + " token contrast");
                }
            }
            check(GamePalette.contrast(palette.mineMark, palette.mineClosed) >= 4.5,
                theme.id + " flag contrast");
            check(GamePalette.contrast(palette.mineError, palette.mineHit) >= 4.5,
                theme.id + " mine error contrast");
        }
        System.out.println("PASS " + checks + " gameplay palette assertions");
    }
}
