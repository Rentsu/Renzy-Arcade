package com.renzy.arcade;

/** Presentation policy only. Unknown titles use a neutral treatment. */
final class ResultTone {
    enum Tone { SUCCESS, NEUTRAL, LOSS }
    static Tone of(String title) {
        if (title == null) return Tone.NEUTRAL;
        switch (title) {
            case "Victory": case "White wins": case "Black wins":
            case "Player 1 wins": case "Player 2 wins":
            case "Level complete": case "Chart cleared": case "Relay secured":
            case "Board cleared": case "Deal complete": case "Puzzle solved":
                return Tone.SUCCESS;
            case "Defeat": case "Game Over": case "Core depleted":
                return Tone.LOSS;
            default: return Tone.NEUTRAL;
        }
    }
    static String sound(Tone tone, String artwork) {
        // Real-time games own their result audio; avoid playing over it.
        if ("arcade_tower".equals(artwork) || "arcade_rush".equals(artwork)
            || "arcade_rhythm".equals(artwork)) return null;
        return tone == Tone.SUCCESS ? "pu53_record" : "pu53_slide";
    }
    private ResultTone() { }
}
