package com.renzy.arcade;
import android.app.*;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;

/** Custom dialog layouts are editable Sketchware custom views. */
final class ArcadeDialogs {
    interface Pick {
        void selected(int n);
    }
    private static Dialog make(Activity a, View page) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(page);
        d.setCancelable(true);
        d.setCanceledOnTouchOutside(true);
        return d;
    }
    private static void show(Activity a, Dialog d) {
        if (a.isFinishing() || a.isDestroyed()) return;
        d.show();
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(.65f);
            int available = a.getResources().getDisplayMetrics().widthPixels;
            // Use the activity's current window rather than the physical display in split screen.
            int measured = a.getWindow().getDecorView().getWidth();
            if (measured > 0) available = Math.min(available, measured);
            int width = Math.max(1, Math.min(ArcadeStyle.dp(a, 420), available - ArcadeStyle.dp(a, 32)));
            w.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }
    private static void text(View page, String id, String value) {
        TextView t = ArcadeLayouts.view(page, id);
        t.setText(value);
        t.setLineSpacing(ArcadeStyle.dp(t.getContext(), 2), 1f);
        if ("dialog_ok".equals(id) || "dialog_cancel".equals(id) || "choices_cancel".equals(id)) {
            boolean primary = "dialog_ok".equals(id);
            int fill = primary ? ArcadeStyle.FILL : ArcadeStyle.PANEL;
            t.setMinHeight(ArcadeStyle.dp(t.getContext(), 48));
            t.setTextColor(primary ? ArcadeStyle.INK : ArcadeStyle.FG);
            ArcadeStyle.clickable(t, fill, fill, 12);
        }
    }
    private static Dialog scrollableChoices(Activity a, View page) {
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(false);
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        return make(a, scroll);
    }
    static void achievementGroup(final Activity a, String game, int mask, int flags, final Runnable back) {
        View page = ArcadeLayouts.inflate(a, "arcade_choices", null);
        final Dialog d = scrollableChoices(a, page);
        text(page, "choices_title", game);
        text(page, "choices_message", Integer.bitCount(mask & flags) + " / " + Integer.bitCount(mask) + " unlocked");
        LinearLayout list = ArcadeLayouts.view(page, "choices_list");
        for (int i = 0; i < ArcadeMilestones.LABELS.length; i++) {
            int bit = 1 << i;
            if ((mask & bit) == 0) continue;
            boolean unlocked = (flags & bit) != 0;
            View row = ArcadeLayouts.inflate(a, "arcade_choice", list);
            text(row, "choice_label", ArcadeMilestones.LABELS[i] + "\n" + (unlocked ? "Unlocked" : "Locked"));
            TextView mark = ArcadeLayouts.view(row, "choice_arrow");
            mark.setText(unlocked ? "✓" : "○");
            mark.setTextColor(unlocked ? ArcadeStyle.ACCENT : ArcadeStyle.MUTED);
            list.addView(row);
        }
        text(page, "choices_cancel", "Back to games");
        ArcadeLayouts.view(page, "choices_cancel").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
                back.run();
            }
        });
        d.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
            public void onCancel(android.content.DialogInterface dialog) {
                // Let the old dialog finish before showing the game picker again.
                a.getWindow().getDecorView().post(new Runnable() {
                    public void run() {
                        if (!a.isFinishing() && !a.isDestroyed()) back.run();
                    }
                });
            }
        });
        d.setCanceledOnTouchOutside(false);
        show(a, d);
    }
    static void info(Activity a, String title, String message) {
        confirm(a, title, message, "Close", null);
    }
    static void confirm(Activity a, String title, String message, String action, final Runnable run) {
        View page = ArcadeLayouts.inflate(a, "arcade_dialog", null);
        final Dialog d = make(a, page);
        text(page, "dialog_title", title);
        text(page, "dialog_message", message);
        text(page, "dialog_ok", action);
        text(page, "dialog_cancel", "Cancel");
        View cancel = ArcadeLayouts.view(page, "dialog_cancel");
        cancel.setVisibility(run == null ? View.GONE:View.VISIBLE);
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        ArcadeLayouts.view(page, "dialog_ok").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
                if (run != null) run.run();
            }
        });
        show(a, d);
    }
    /** Shared Back dialog. System Back dismisses it just like Resume. */
    static void pauseGame(Activity a, String message, final Runnable resume,
        final Runnable leave) {
        pauseGame(a, message, "Leave game", resume, leave);
    }
    static void pauseGame(Activity a, String message, String action, final Runnable resume, final Runnable leave) {
        View page = ArcadeLayouts.inflate(a, "arcade_dialog", null);
        final Dialog d = make(a, page);
        d.setCanceledOnTouchOutside(false);
        text(page, "dialog_title", "Game paused");
        text(page, "dialog_message", message);
        text(page, "dialog_cancel", "Resume");
        text(page, "dialog_ok", action);
        final boolean[] leaving = {false};
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface dialog) {
                if (!leaving[0]) resume.run();
            }
        });
        ArcadeLayouts.view(page, "dialog_cancel").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        ArcadeLayouts.view(page, "dialog_ok").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                leaving[0] = true;
                d.dismiss();
                leave.run();
            }
        });
        if (!a.isFinishing() && !a.isDestroyed()) show(a, d);
    }
    static void choices(Activity a, String title, String message, String[] options, final Pick pick) {
        View page = ArcadeLayouts.inflate(a, "arcade_choices", null);
        final Dialog d = scrollableChoices(a, page);
        text(page, "choices_title", title);
        text(page, "choices_message", message);
        LinearLayout list = ArcadeLayouts.view(page, "choices_list");
        for (int i = 0; i<options.length; i++) {
            final int n = i;
            View row = ArcadeLayouts.inflate(a, "arcade_choice", list);
            text(row, "choice_label", options[i]);
            View choice = ArcadeLayouts.view(row, "choice_root");
            ArcadeStyle.clickable(choice, ArcadeStyle.PANEL, ArcadeStyle.PANEL, 12);
            choice.setMinimumHeight(ArcadeStyle.dp(a, 52));
            choice.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    pick.selected(n);
                }
            });
            list.addView(row);
        }
        ArcadeLayouts.view(page, "choices_cancel").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        show(a, d);
    }
    static void elo(final Activity a, final int initial, final Pick pick) {
        View page = ArcadeLayouts.inflate(a, "arcade_choices", null);
        final Dialog d = scrollableChoices(a, page);
        text(page, "choices_title", "Choose Stockfish Elo");
        text(page, "choices_message", "Choose a target rating or play at full strength.");
        LinearLayout list = ArcadeLayouts.view(page, "choices_list");
        eloPanel(a, list, initial, new Pick() {
            public void selected(int rating) {
                d.dismiss();
                pick.selected(rating);
            }
        });
        ArcadeLayouts.view(page, "choices_cancel").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        show(a, d);
    }
    private static TextView eloText(Activity a, String s, int size, int color, boolean bold) {
        TextView v = new TextView(a);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        ArcadeStyle.text(v, bold);
        return v;
    }
    static void eloPanel(final Activity a, LinearLayout list, int initial, final Pick pick) {
        final java.io.File engine = new java.io.File(a.getApplicationInfo().nativeLibraryDir, "libstockfish.so");
        if (!StockfishEngine.available(engine)) {
            TextView note = eloText(a, "Stockfish is not included in this build. Classic AI is available offline.",
                14, ArcadeStyle.MUTED, false);
            note.setPadding(0, ArcadeStyle.dp(a, 8), 0, ArcadeStyle.dp(a, 8));
            list.addView(note);
            return;
        }
        final SharedPreferencesHolder holder = new SharedPreferencesHolder(a, initial);
        LinearLayout panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        int pad = ArcadeStyle.dp(a, 16);
        panel.setPadding(pad, pad, pad, pad);
        ArcadeStyle.background(panel, "ch53_panel");
        panel.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams panelParams = new LinearLayout.LayoutParams(-1, -2);
        panelParams.bottomMargin = ArcadeStyle.dp(a, 12);
        list.addView(panel, panelParams);
        panel.addView(eloText(a, "STOCKFISH 17.1", 13, ArcadeStyle.ACCENT, true));
        final TextView value = eloText(a, holder.rating+" ELO", 36, ArcadeStyle.FG, true);
        value.setGravity(Gravity.CENTER);
        panel.addView(value, new LinearLayout.LayoutParams(-1, -2));
        final SeekBar seek = new SeekBar(a);
        seek.setContentDescription("Stockfish target Elo");
        seek.setMax((StockfishEngine.MAX-StockfishEngine.MIN)/10);
        seek.setProgress((holder.rating-StockfishEngine.MIN)/10);
        seek.setProgressTintList(android.content.res.ColorStateList.valueOf(ArcadeStyle.ACCENT));
        seek.setThumbTintList(android.content.res.ColorStateList.valueOf(ArcadeStyle.ACCENT));
        seek.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(ArcadeStyle.TRACK));
        panel.addView(seek, new LinearLayout.LayoutParams(-1, ArcadeStyle.dp(a, 52)));
        LinearLayout limits = new LinearLayout(a);
        TextView lo = eloText(a, "1320", 12, ArcadeStyle.MUTED, false), hi = eloText(a, "3190", 12,
            ArcadeStyle.MUTED, false);
        hi.setGravity(Gravity.RIGHT);
        limits.addView(lo, new LinearLayout.LayoutParams(0, -2, 1));
        limits.addView(hi, new LinearLayout.LayoutParams(0, -2, 1));
        panel.addView(limits, new LinearLayout.LayoutParams(-1, -2));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar bar) {
            }
            public void onStopTrackingTouch(SeekBar bar) {
                holder.save();
            }
            public void onProgressChanged(SeekBar bar, int progress, boolean user) {
                holder.rating = StockfishEngine.MIN+10*progress;
                value.setText(holder.rating+" ELO");
                if (user) holder.save();
            }
        });
        TextView note = eloText(a,
                StockfishEngine.available(engine) ? "Engine file detected | Offline | Approximate rating"
                :"Engine unavailable | You can still select a rating",
            12, StockfishEngine.available(engine) ? ArcadeStyle.MUTED:ArcadeStyle.WARNING, false);
        note.setPadding(0, ArcadeStyle.dp(a, 10), 0, ArcadeStyle.dp(a, 8));
        panel.addView(note, new LinearLayout.LayoutParams(-1, -2));
        String[] names = {
            "Play selected Elo", "Full engine strength"
        };
        for (int i = 0; i<names.length; i++) {
            final int n = i;
            TextView button = eloText(a, names[i], 14, i == 0 ? ArcadeStyle.BG:ArcadeStyle.FG, true);
            button.setGravity(Gravity.CENTER);
            int color = i == 0 ? ArcadeStyle.ACCENT:ArcadeStyle.PANEL;
            ArcadeStyle.clickable(button, color, color, 10);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, ArcadeStyle.dp(a,
                48));
            params.topMargin = ArcadeStyle.dp(a, 8);
            panel.addView(button, params);
            button.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    holder.save();
                    if (!StockfishEngine.available(engine)) {
                        info(a, "Stockfish unavailable",
                                "The engine file is "+(!engine.isFile() ? "missing":"not executable")
                            +".\nExpected: "+engine.getAbsolutePath()+"\nDevice ABIs: "
                                    +java.util.Arrays.toString(android.os.Build.SUPPORTED_ABIS)
                            +"\nCheck native library packaging and extraction. Classic AI remains available.");
                        return;
                    }
                    pick.selected(n == 0 ? holder.rating:StockfishEngine.FULL);
                }
            });
        }
    }
    private static final class SharedPreferencesHolder {
        final android.content.SharedPreferences prefs;
        int rating;
        SharedPreferencesHolder(Activity a, int initial) {
            prefs = a.getSharedPreferences("arcade_elo_selector", 0);
            int v = prefs.getInt("rating", initial);
            rating = v >= StockfishEngine.MIN && v <= StockfishEngine.MAX ? StockfishEngine.MIN+10*((v
                -StockfishEngine.MIN)/10):2000;
        }
        void save() {
            prefs.edit().putInt("rating", rating).apply();
        }
    }
    static void promotion(Activity a, int side, int pieceTheme, final Pick pick) {
        View page = ArcadeLayouts.inflate(a, "arcade_promotion", null);
        final Dialog d = make(a, page);
        String[] ids = {
            "promote_queen", "promote_rook", "promote_bishop", "promote_knight"
        };
        String[] icons = side == 1 ? new String[] {
            "♕", "♖", "♗", "♘"
        }:new String[] {
            "♛", "♜", "♝", "♞"
        };
        for (int i = 0; i<ids.length; i++) {
            final int n = i;
            TextView icon = ArcadeLayouts.view(page, ids[i]+"_icon");
            int piece = new int[] {
                5, 4, 3, 2
            }
            [i];
            int res = a.getResources().getIdentifier((pieceTheme == 0 ? "ch54_":"arc_piece_")+(side == 1
                ? "w":"b")+piece, "drawable", a.getPackageName());
            if (res != 0) {
                Drawable img = a.getDrawable(res);
                int size = ArcadeStyle.dp(a, 44);
                img.setBounds(0, 0, size, size);
                icon.setText("");
                icon.setCompoundDrawables(null, img, null, null);
            } else icon.setText(icons[i]);
            ArcadeLayouts.view(page, ids[i]).setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    pick.selected(n);
                }
            });
        }
        ArcadeLayouts.view(page, "promotion_cancel").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        show(a, d);
    }
    /** One modal per move; dismissing by Back also resumes the game. */
    static void milestone(Activity a, int tile, int flags, boolean lifetimeBest, final Runnable resume) {
        milestone(a, tile, flags, lifetimeBest, -1, resume);
    }
    static void puzzleMilestone(Activity a, int tile, int flags, boolean lifetimeBest, int tileTheme,
        final Runnable resume) {
        milestone(a, tile, flags, lifetimeBest, tileTheme, resume);
    }
    private static void milestone(Activity a, int tile, int flags, boolean lifetimeBest, int tileTheme,
        final Runnable resume) {
        if (a.isFinishing() || a.isDestroyed()) {
            resume.run();
            return;
        }
        View page = ArcadeLayouts.inflate(a, "arcade_milestone", null);
        final Dialog d = make(a, page);
        text(page, "milestone_kicker", tile>0 ? "NEW HIGHEST TILE":"ACHIEVEMENT UNLOCKED");
        text(page, "milestone_value", tile>0 ? String.valueOf(tile):"★");
        if (tile>0 && tileTheme != 5) {
            ArcadeLayouts.view(page, "milestone_root").setBackgroundResource(ArcadeLayouts.id(a,
                "drawable", "pu53_milestone"));
            ArcadeLayouts.view(page, "milestone_value").setBackgroundResource(ArcadeLayouts.id(a,
                "drawable", "pu53_tile"));
            ArcadeLayouts.view(page, "milestone_continue").setBackgroundResource(ArcadeLayouts.id(a,
                "drawable", "pu53_primary"));
            ((TextView) ArcadeLayouts.view(page, "milestone_kicker")).setTextColor(0xff89553a);
            ((TextView) ArcadeLayouts.view(page, "milestone_title")).setTextColor(0xff503c2e);
            ((TextView) ArcadeLayouts.view(page, "milestone_message")).setTextColor(0xff503c2e);
            ((TextView) ArcadeLayouts.view(page, "milestone_value")).setTextColor(0xff503c2e);
        }
        if (tileTheme >= 0 && tileTheme < 5) {
            ArcadeLayouts.view(page, "milestone_root").setBackgroundResource(ArcadeLayouts.id(a,
                "drawable", "pu53_milestone"));
            for (String id:new String[] {
                "milestone_kicker", "milestone_title", "milestone_message", "milestone_value"
            })((TextView) ArcadeLayouts.view(page, id)).setTextColor(0xff503c2e);
            TextView btn = ArcadeLayouts.view(page, "milestone_continue");
            btn.setBackgroundResource(ArcadeLayouts.id(a, "drawable", "pu54_button"));
            btn.setTextColor(0xff503c2e);
            if (tile>0) {
                TextView number = ArcadeLayouts.view(page, "milestone_value");
                number.setBackgroundResource(ArcadeLayouts.id(a, "drawable", "pu53_tile"));
                if (tileTheme >= 3) {
                    int img = a.getResources().getIdentifier((tileTheme == 3 ? "pu54_flat_":"pu54_art_")
                        +tile, "drawable", a.getPackageName());
                    if (img == 0) img = a.getResources().getIdentifier("pu54_flat_"+tile, "drawable",
                        a.getPackageName());
                    if (img != 0) {
                        Drawable art = a.getDrawable(img);
                        if (art != null) {
                            int size = ArcadeStyle.dp(a, 100);
                            art.setBounds(0, 0, size, size);
                            number.setText("");
                            number.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                            number.setCompoundDrawables(null, art, null, null);
                            number.setGravity(android.view.Gravity.CENTER);
                        }
                    }
                }
            }
        }
        if (tileTheme == 5 && tile > 0) {
            GamePalette palette = new GamePalette(ArcadeStyle.boardTheme());
            TextView number = ArcadeLayouts.view(page, "milestone_value");
            int color = palette.tileColor(tile);
            number.setBackground(ArcadeStyle.panel(a, color, color, 12));
            number.setTextColor(GamePalette.inkFor(color));
        }
        if (tile>0 && String.valueOf(tile).length()>6)((TextView) ArcadeLayouts.view(page, "milestone_value"))
            .setTextSize(28);
        text(page, "milestone_title",
                tile>0 ?(lifetimeBest ? "New personal best!":"New tile reached!"):(Integer.bitCount(flags)>1
            ? "Achievements unlocked!":"Achievement unlocked!"));
        String message = ArcadeMilestones.message(flags);
        text(page, "milestone_message", flags == 0 ? "Keep going!":(tile>0 ? "Achievement unlocked\n\n":"")
            +message);
        d.setCanceledOnTouchOutside(false);
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface dialog) {
                resume.run();
            }
        });
        ArcadeLayouts.view(page, "milestone_continue").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        show(a, d);
        ArcadeStyle.enter(page);
        ArcadeStyle.pulse(ArcadeLayouts.view(page, "milestone_value"));
        if (d.isShowing()) DapithayaDialog.reveal(a, null);
    }
    /** Terminal screen: one primary action, with two navigation choices. */
    static void result(Activity a, ArcadeResults result, final Runnable replay, final Runnable home,
        final Runnable mode) {
        result(a, result, result.chess ? "arcade_chess":"arcade_2048", "▶  Play Again", replay, home,
            mode);
    }
    static void result(Activity a, ArcadeResults result, String artwork, String replayText, final Runnable replay,
        final Runnable home, final Runnable mode) {
        result(a, result, artwork, replayText, replay, home, mode, null);
    }
    static void result(Activity a, ArcadeResults result, final Runnable replay, final Runnable home,
        final Runnable mode, final Runnable review) {
        result(a, result, "arcade_chess", "▶  Play Again", replay, home, mode, review);
    }
    static void result(Activity a, ArcadeResults result, String artwork, String replayText,
        final Runnable replay, final Runnable home, final Runnable mode, final Runnable review) {
        if (a.isFinishing() || a.isDestroyed()) return;
        View page = ArcadeLayouts.inflate(a, "arcade_result", null);
        // The editable result layout already has a ScrollView root.
        final Dialog d = make(a, page);
        ImageView art = ArcadeLayouts.view(page, "result_art");
        art.setImageResource(ArcadeLayouts.id(a, "drawable", artwork));
        art.setClipToOutline(true);
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        // Apply one flat visual language across every result screen.
        ArcadeStyle.background(ArcadeLayouts.view(page, "result_root"), "gameui_dialog");
        ArcadeStyle.background(ArcadeLayouts.view(page, "result_stats"), "gameui_panel");
        styleResultAction(page, "result_replay", true);
        styleResultAction(page, "result_home", false);
        styleResultAction(page, "result_mode", false);
        ResultTone.Tone tone = ResultTone.of(result.title);
        TextView heading = ArcadeLayouts.view(page, "result_title");
        heading.setText(result.title);
        heading.setTextColor(tone == ResultTone.Tone.SUCCESS ? ArcadeStyle.SUCCESS :
            tone == ResultTone.Tone.LOSS ? ArcadeStyle.WARNING : ArcadeStyle.FG);
        if (android.os.Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        text(page, "result_detail", result.detail.length() > 36 ? result.detail.replace(" · ", "\n").replace(" | ",
                "\n") : result.detail);
        String[] labels = {
            result.label1, result.label2, result.label3
        }, values = {
            result.value1, result.value2, result.value3
        };
        boolean stackStats = a.getResources().getConfiguration().fontScale >= 1.3f
            || a.getResources().getConfiguration().screenWidthDp < 340;
        for (String value : values) if (value.length() > 10) stackStats = true;
        LinearLayout stats = ArcadeLayouts.view(page, "result_stats");
        if (stackStats) stats.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i<3; i++) {
            text(page, "result_label"+(i+1), labels[i]);
            TextView v = ArcadeLayouts.view(page, "result_value"+(i+1));
            v.setText(values[i]);
            if (stackStats) {
                LinearLayout item = ArcadeLayouts.view(page, "result_stat"+(i+1));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
                if (i > 0) params.topMargin = ArcadeStyle.dp(a, 8);
                item.setLayoutParams(params);
                v.setTextSize(20);
            } else {
                v.setAutoSizeTextTypeUniformWithConfiguration(11, 23, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            }
        }
        text(page, "result_banner", result.banner.length() > 36 ? result.banner.replace(" · ", "\n").replace(" | ",
                "\n") : result.banner);
        ArcadeLayouts.view(page, "result_banner").setVisibility(result.banner.isEmpty() ? View.GONE:View.VISIBLE);
        // Back from a completed match means return to its mode selection.
        // Never simply dismiss: the underlying game is locked at its result.
        d.setCancelable(true);
        d.setCanceledOnTouchOutside(false);
        d.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
            public void onCancel(android.content.DialogInterface dialog) {
                mode.run();
            }
        });
        text(page, "result_replay", replayText);
        if (review != null) {
            LinearLayout panel = ArcadeLayouts.view(page, "result_root");
            TextView action = eloText(a, "Game Review", 16, ArcadeStyle.FG, true);
            action.setGravity(Gravity.CENTER);
            ArcadeStyle.background(action, "result29_secondary");
            action.setClickable(true);
            action.setFocusable(true);
            action.setSoundEffectsEnabled(false);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, ArcadeStyle.dp(a, 48));
            params.topMargin = ArcadeStyle.dp(a, 8);
            params.bottomMargin = ArcadeStyle.dp(a, 8);
            View anchor = ArcadeLayouts.view(page, "result_replay");
            while (anchor.getParent() != panel && anchor.getParent() instanceof View) {
                anchor = (View) anchor.getParent();
            }
            int index = panel.indexOfChild(anchor);
            panel.addView(action, index < 0 ? panel.getChildCount() : index, params);
            action.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (d.isShowing()) review.run();
                }
            });
        }
        resultAction(page, "result_replay", d, replay);
        resultAction(page, "result_home", d, home);
        resultAction(page, "result_mode", d, mode);
        show(a, d);
        if (d.isShowing()) {
            ArcadeStyle.enter(page);
            android.content.SharedPreferences audioPrefs = a.getSharedPreferences("renzy_arcade_v1", 0);
            String sound = result.almost && GamePolish.almostEnabled(a, audioPrefs)
                ? GamePolish.ALMOST_SOUND : ResultTone.sound(tone, artwork);
            if (sound != null) GamePolish.sound(a, audioPrefs, sound);
            DapithayaDialog.reveal(a, null);
        }
    }
    private static void styleResultAction(View page, String id, boolean primary) {
        TextView v = ArcadeLayouts.view(page, id);
        int l = v.getPaddingLeft(), t = v.getPaddingTop(), r = v.getPaddingRight(), b = v.getPaddingBottom();
        ArcadeStyle.background(v, primary ? "result29_primary" : "result29_secondary");
        v.setPadding(l, t, r, b);
        v.setTextColor(primary ? ArcadeStyle.INK : ArcadeStyle.FG);
        v.setMinimumHeight(ArcadeStyle.dp(page.getContext(), 48));
        v.setSoundEffectsEnabled(false);
    }
    private static void resultAction(View page, String id, final Dialog d, final Runnable action) {
        View v = ArcadeLayouts.view(page, id);
        v.setFocusable(true);
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (!d.isShowing()) return;
                d.dismiss();
                action.run();
            }
        });
    }
    private ArcadeDialogs() {
    }
}
