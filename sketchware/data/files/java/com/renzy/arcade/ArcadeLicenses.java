package com.renzy.arcade;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.util.Linkify;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

/** Offline third-party notices, accessible from Profile and Chess. */
final class ArcadeLicenses {
    private static final String[] TITLES = {
        "Stockfish 17.1 - GPLv3 or later",
        "JBox2D 2.2.1.1 - BSD",
        "Chessnut - Apache 2.0",
        "Font Awesome Free icons - CC BY 4.0",
        "Kenney assets - CC0",
        "OpenGameArt 2048 assets - CC0",
        "Phosphor Icons - MIT", "Board game source adaptations - MIT", "Pascal Pons Connect4 - AGPLv3 or later",
                "Orbit SudokuSolver - MIT", "Ashley Allen Solitaire - MIT", "Satie / Mutopia piano excerpt - CC0"
    };

    private static final String[][] FILES = {
        {"stockfish/NOTICE.txt", "stockfish/Copying.txt", "stockfish/AUTHORS"},
        {"jbox2d/NOTICE.txt"},
        {"chessnut/NOTICE.txt", "chessnut/COPYRIGHT.txt", "chessnut/LICENSE.txt"},
        {"fontawesome/NOTICE.txt", "fontawesome/LICENSE.txt"},
        {"kenney/NOTICE.txt", "kenney/ui.txt", "kenney/tower.txt", "kenney/audio.txt",
            "kenney/space.txt", "kenney/ui54.txt", "kenney/adventure54.txt"},
        {"opengameart/NOTICE.txt"},
        {"phosphor/LICENSE.txt"}, {"boardgames/NOTICE.txt", "boardgames/tictactoe.txt", "boardgames/connect4.txt"},
        {
            "pons/NOTICE.txt", "pons/LICENSE.txt"
        }, {"sudoku/NOTICE.txt", "sudoku/LICENSE.txt"}, {"solitaire/NOTICE.txt", "solitaire/LICENSE.txt"},
                {"music/NOTICE.txt"}
    };

    private static final String[] FALLBACK = {
        "Stockfish developers. GPLv3 or later. Source and release:\n"
            + "https://github.com/official-stockfish/Stockfish/releases/tag/sf_17.1\n"
            + "https://www.gnu.org/licenses/gpl-3.0.html",
        "JBox2D, Daniel Murphy. Simplified BSD license.\nhttps://github.com/jbox2d/jbox2d",
        "Chessnut, Alexis Luengas. Apache 2.0.\nhttps://github.com/LexLuengas/chessnut-pieces",
        "Fonticons, Inc. CC BY 4.0. Icons rasterized and recolored.\n"
            + "https://fontawesome.com/license/free",
        "Kenney game graphics and sounds. CC0.\nhttps://kenney.nl/",
        "2048 Tiles by nazywam; 2048 2D game design by narnacs. CC0.\n"
            + "https://opengameart.org/content/2048-tiles\n"
            + "https://opengameart.org/content/2048-2d-game-design",
        "Phosphor Icons (c) 2023, MIT. https://github.com/phosphor-icons/core",
        "Board game source adaptations: ak811 and Danuka Rangith kavinda (MIT).",
        "Pascal Pons, Connect4 Game Solver, AGPLv3 or later. Java adaptation.\n"
            + "https://github.com/PascalPons/connect4",
        "Orbit SudokuSolver (c) 2026, MIT. Java 8 adaptation. https://github.com/orbit-software-java/SudokuSolver",
        "Ashley Allen (c) 2017, MIT. Klondike rule adaptation. https://github.com/atjallen/solitaire",
        "Erik Satie, Gymnopédie No. 1. Public-domain composition; Mutopia CC0 score. Synthesized excerpt. https://www.mutopiaproject.org/cgibin/piece-info.cgi?id=37"
    };

    static void show(final Activity activity) {
        ArcadeDialogs.choices(activity, "Open-source licenses",
            "Third-party engines, artwork and audio used by Renzy Arcade.",
            TITLES, new ArcadeDialogs.Pick() {
                public void selected(int index) {
                    showDetails(activity, index);
                }
            });
    }

    static void showStockfish(Activity activity) {
        showDetails(activity, 0);
    }

    private static void showDetails(Activity activity, int index) {
        StringBuilder body = new StringBuilder();
        for (String path : FILES[index]) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    activity.getAssets().open("licenses/" + path), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line).append('\n');
                }
                body.append("\n--------------------\n\n");
            } catch (IOException error) {
                body.append(FALLBACK[index]).append("\n\nMissing packaged notice: ")
                    .append(path).append("\nCheck the distribution license files.\n\n");
            }
        }
        ScrollView scroll = new ScrollView(activity);
        TextView text = new TextView(activity);
        int padding = ArcadeStyle.dp(activity, 20);
        text.setPadding(padding, padding, padding, padding);
        text.setTextSize(14);
        text.setTextColor(ArcadeStyle.FG);
        text.setLinkTextColor(ArcadeStyle.ACCENT);
        scroll.setBackgroundColor(ArcadeStyle.PANEL);
        text.setTextIsSelectable(true);
        text.setAutoLinkMask(Linkify.WEB_URLS);
        text.setText(body.toString());
        scroll.addView(text);
        new AlertDialog.Builder(activity, ArcadeStyle.dialogTheme())
            .setTitle(TITLES[index])
            .setView(scroll)
            .setPositiveButton("Close", null)
            .show();
    }

    private ArcadeLicenses() {
    }
}
