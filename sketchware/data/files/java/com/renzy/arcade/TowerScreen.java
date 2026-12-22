package com.renzy.arcade;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;

/** Android presentation for Tower Defense; core simulation is in TowerGame. */
final class TowerScreen {
    private static final int BG = 0xff101318, PANEL = 0xff20242d, FG = 0xfff5f4f2, MUTED = 0xffafb1bc,
        LIME = 0xffb9f66c;
    private static final int[] COLORS = {
        LIME, 0xff69cce9, 0xffe8aa63
    };
    private final TowerArt art;
    private final Activity a;
    private final LinearLayout root;
    private final SharedPreferences prefs;
    private final ArcadeProfile profile;
    private final Runnable modes, home;
    private final TowerGame g;
    private final View page;
    private final Board board;
    private final TextView title, progress, status, mode, start, pause;
    private final TextView[] cards = new TextView[3];
    private final TextView upgrade, sell, speed, sound;
    private int type = 0, rate = 1, sx = -1, sy = -1, rewardedWaves;
    private boolean paused, modal, recorded, historyRecorded;
    private long last, lastCheckpoint;
    private String slot() {
        return ArcadeSessions.key("tower", g.map);
    }
    private void checkpoint(SharedPreferences.Editor e) {
        if (g.finished) e.remove(slot());
        else ArcadeSessions.put(e, slot(), new SessionSnapshot(g, 0, rewardedWaves, type, rate, sx, sy));
    }
    private void checkpoint() {
        SharedPreferences.Editor e = prefs.edit();
        checkpoint(e);
        e.apply();
    }
    private float debt;
    private String notice = "Select a node";
    TowerScreen(final Activity a, LinearLayout root, SharedPreferences prefs, ArcadeProfile profile, int map,
            Runnable modes, Runnable home) {
        this.a = a;
        this.root = root;
        this.prefs = prefs;
        this.profile = profile;
        this.modes = modes;
        this.home = home;
        SessionSnapshot s=ArcadeSessions.read(prefs,ArcadeSessions.key("tower",map),TowerGame.class);
        TowerGame old=s==null?null:(TowerGame)s.game;
        g=old!=null && old.map==map && !old.finished?old:new TowerGame(map);
        if (g == old) {
            rewardedWaves = s.extra(0);
            type = s.extra(1);
            rate = Math.max(1, s.extra(2));
            sx = s.extra(3);
            sy = s.extra(4);
            paused = g.active;
            notice = "Saved run restored.";
        }
        art = new TowerArt(a, prefs.getBoolean("tower_sound_enabled", true));
        page = ArcadeLayouts.inflate(a, "arcade_tower_game", root);
        root.addView(page, new LinearLayout.LayoutParams(-1, -1));
        ArcadeStyle.screenPadding(root);
        title = v("tower_title");
        progress = v("tower_progress");
        status = v("tower_status");
        mode = v("tower_mode");
        start = v("tower_start");
        pause = v("tower_pause");
        title.setText(TowerGame.MAPS[map]);
        board = new Board();
        ((LinearLayout) v("tower_board")).addView(board, new LinearLayout.LayoutParams(-1, -1));
        String[] cardIds = {
            "tower_pulse", "tower_frost", "tower_prism"
        };
        for (int i = 0; i<3; i++) {
            final int k = i;
            cards[i] = v(cardIds[i]);
            cards[i].setText(TowerGame.TYPES[i]+"  "+TowerGame.COST[i]+" E");
            art.icon(cards[i], "td_tower_"+i, dp(28));
            bind(cardIds[i], new Runnable() {
                public void run() {
                    if (modal || g.finished) return;
                    art.play("select");
                    type = k;
                    sx = sy = -1;
                    notice = "Place "+TowerGame.TYPES[type];
                    refresh();
                }
            });
        }
        upgrade = v("tower_upgrade");
        sell = v("tower_sell");
        speed = v("tower_speed");
        sound = v("tower_sound");
        for (TextView control : new TextView[]{upgrade, sell, speed, sound, start}) {
            control.setMinHeight(dp(48));
            ViewGroup.LayoutParams params = control.getLayoutParams();
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            control.setLayoutParams(params);
        }
        bind("tower_sound", new Runnable() {
            public void run() {
                art.enabled = !art.enabled;
                TowerScreen.this.prefs.edit().putBoolean("tower_sound_enabled", art.enabled).apply();
                art.play("toggle");
                refresh();
            }
        });
        bind("tower_upgrade", new Runnable() {
            public void run() {
                if (modal || g.finished) return;
                TowerGame.Tower t = g.at(sx, sy);
                boolean ok = t != null && g.upgrade(t);
                art.play(ok ? "upgrade":"error");
                notice = ok ? "Node upgraded.":"Select a node / check energy";
                if(ok) checkpoint();
                refresh();
            }
        });
        bind("tower_sell", new Runnable() {
            public void run() {
                if (modal || g.finished) return;
                TowerGame.Tower t = g.at(sx, sy);
                if (t != null && g.sell(t)) {
                    art.play("sell");
                    sx = sy = -1;
                    notice = "Node recycled.";
                    checkpoint();
                }
                refresh();
            }
        });
        bind("tower_speed", new Runnable() {
            public void run() {
                if (modal || g.finished) return;
                art.play("toggle");
                rate = rate == 1 ? 2:rate == 2 ? 3:1;
                refresh();
            }
        });
        bind("tower_back", new Runnable() {
            public void run() {
                leave();
            }
        });
        bind("tower_pause", new Runnable() {
            public void run() {
                if (g.active && !modal && !g.finished) {
                    art.play("toggle");
                    paused = !paused;
                    last = 0;
                    refresh();
                }
            }
        });
        bind("tower_start", new Runnable() {
            public void run() {
                if (!modal && !g.finished && !g.active && g.start()) {
                    art.play("wave");
                    paused = false;
                    last = 0;
                    notice = "Wave active";
                    checkpoint();
                    refresh();
                }
            }
        });
        sound.setVisibility(View.GONE);
        ArcadeStyle.headerIcon((TextView) v("tower_back"),
            GameHeaderIcon.BACK, "Back");
        ArcadeStyle.headerIcon((TextView) v("tower_rules"),
            GameHeaderIcon.SETTINGS, "Settings");
        bind("tower_rules", new Runnable() {
            public void run() {
                if (modal || g.finished) return;
                paused = g.active;
                refresh();
                ArcadeDialogs.choices(a, "Settings", TowerGame.MAPS[g.map],
                        new String[]{art.enabled ? "Sound: ON (toggle)" : "Sound: OFF (toggle)", "How to play"},
                        new ArcadeDialogs.Pick() {
                    public void selected(int n) {
                        if (n == 0) sound.performClick();
                        else ArcadeDialogs.info(a, "How to play",
                                "Protect the relay for 12 waves.\nPulse: fast. "
                                    + "Frost: slows. Prism: high power.\nTap an empty tile to place a node. "
                                    + "Tap an existing node to upgrade or recycle it. "
                                    + "Recycled nodes return 70% of invested energy. "
                                    + "Start each wave when ready. Resume after reading this guide.");
                    }
                });
            }
        });
        refresh();
        ArcadeStyle.enter(page);
    }
    private <T extends View>T v(String id) {
        return ArcadeLayouts.view(page, id);
    }
    private int dp(float n) {
        return ArcadeStyle.dp(a, n);
    }
    private void bind(String id, final Runnable r) {
        v(id).setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                r.run();
            }
        });
    }
    private void style(TextView t, int color, boolean active) {
        String name = active ?(color == COLORS[1] ? "td_panel_blue":color == COLORS[2] ? "td_panel_yellow"
                :"td_panel_green"):"td_panel_grey";
        if (!name.equals(t.getTag())) {
            android.graphics.drawable.Drawable d = art.drawable(name);
            if (d == null) {
                GradientDrawable fallback = new GradientDrawable();
                fallback.setColor(ArcadeStyle.PANEL);
                fallback.setCornerRadius(dp(8));
                fallback.setStroke(dp(1), active ? ArcadeStyle.ACCENT : ArcadeStyle.BORDER);
                d = fallback;
            }
            t.setBackground(d);
            t.setTag(name);
        }
        t.setTextColor(t.getBackground() instanceof GradientDrawable ? ArcadeStyle.FG : FG);
    }
    private void refresh() {
        mode.setText("WAVE "+g.wave+" / "+TowerGame.WAVES+"    •    "+g.score+" PTS");
        progress.setText("⚡ "+g.energy+" E     /     CORE "+g.integrity+" / 20");
        status.setText(paused ? "Paused · tap Resume":notice);
        start.setText(g.active ? "WAVE "+g.wave+" ACTIVE":g.finished ? "RUN COMPLETE":"START WAVE "+(g.wave
            +1));
        start.setEnabled(!g.active && !g.finished);
        start.setAlpha(start.isEnabled() ? 1f:.48f);
        ArcadeStyle.headerIcon(pause, !paused ? GameHeaderIcon.PAUSE : GameHeaderIcon.PLAY,
            !paused ? "Pause" : "Resume");
        pause.setEnabled(g.active);
        for (int i = 0; i<3; i++) {
            style(cards[i], COLORS[i], i == type && g.at(sx, sy) == null);
            cards[i].setAlpha(g.energy >= TowerGame.COST[i] ? 1:.55f);
        }
        TowerGame.Tower t = g.at(sx, sy);
        upgrade.setText(t == null ? "Upgrade":t.level >= 3 ? "MAX LEVEL":"Upgrade\n"+t.upgradeCost()+" E");
        sell.setText(t == null ? "Recycle":"Recycle\n+"+t.sellValue()+" E");
        upgrade.setEnabled(t != null && t.level<3 && g.energy >= t.upgradeCost());
        sell.setEnabled(t != null);
        style(upgrade, LIME, upgrade.isEnabled());
        style(sell, LIME, sell.isEnabled());
        style(speed, LIME, rate>1);
        upgrade.setAlpha(upgrade.isEnabled() ? 1f:.48f);
        sell.setAlpha(sell.isEnabled() ? 1f:.48f);
        speed.setText(rate+"× speed");
        sound.setText(art.enabled ? "Sound ON":"Sound OFF");
        style(sound, LIME, art.enabled);
        board.invalidate();
        if(!g.finished && (!g.active || paused)) checkpoint();
    }
    private void leave() {
        if (modal) return;
        paused = true;
        modal = true;
        last = 0;
        debt = 0;
        art.stop();
        checkpoint();
        refresh();
        ArcadeDialogs.pauseGame(a,
            "Your tower layout and wave progress are saved.",
            new Runnable() {
                public void run() {
                    modal = false;
                    paused = false;
                    last = 0;
                    debt = 0;
                    refresh();
                }
            }, new Runnable() {
                public void run() {
                    modes.run();
                }
            });
    }
    private void pick(int x, int y) {
        if (g.finished || modal || paused) return;
        TowerGame.Tower t = g.at(x, y);
        if (t != null) {
            art.play("select");
            sx = x;
            sy = y;
            notice = TowerGame.TYPES[t.type]+" · Level "+t.level;
        } else if (g.place(x, y, type)) {
            art.play("place");
            sx = x;
            sy = y;
            notice = TowerGame.TYPES[type]+" placed.";
            checkpoint();
        } else {
            art.play("error");
            sx = sy = -1;
            notice = g.route(x, y) ? "Keep the route clear.":"Not enough energy or invalid tile.";
        }
        refresh();
    }
    private void storeWave() {
        int old = profile.achievementFlags();
        if (g.cleared >= 1) profile.towerFlags|=ArcadeMilestones.TOWER_FIRST;
        if (g.cleared >= 6) profile.towerFlags|=ArcadeMilestones.TOWER_HALF;
        if (g.won) profile.towerFlags|=ArcadeMilestones.TOWER_CLEAR;
        int flags = ArcadeMilestones.newFlags(old, profile.achievementFlags());
        int earned = TowerGame.waveReward(rewardedWaves, g.cleared);
        rewardedWaves = Math.max(rewardedWaves, g.cleared);
        profile.xp = Math.min(Long.MAX_VALUE-earned, profile.xp)+earned;
        int best = Math.max(g.score, prefs.getInt("tower_best_"+g.map, 0));
        SharedPreferences.Editor e = prefs.edit().putLong("xp", profile.xp).putInt("tower_flags",
            profile.towerFlags).putInt("tower_best_"+g.map, best).putInt("tower_wave_"+g.map, Math.max(g.cleared,
            prefs.getInt("tower_wave_"+g.map, 0)));
        if (g.won) e.putInt("tower_clears", prefs.getInt("tower_clears", 0)|(1<<g.map));
        if (g.finished && !historyRecorded) {
            historyRecorded = true;
            ArcadeHistory.record(prefs, e, profile, "tower", GameHistory.run(g.won, false), TowerGame.MAPS[g.map],
                g.won ? "Relay secured" : "Core depleted", g.score+" pts · "+g.cleared+" / "+TowerGame.WAVES+" waves");
        }
        checkpoint(e);
        e.apply();
        if (!g.finished && (flags != 0 || DapithayaDialog.pending(a))) {
            modal = true;
            if (flags == 0) {
                if (!DapithayaDialog.reveal(a, new Runnable() {
                    public void run() {
                        modal = false;
                        refresh();
                    }
                })) modal = false;
                return;
            }
            ArcadeDialogs.milestone(a, 0, flags, false, new Runnable() {
                public void run() {
                    modal = false;
                    refresh();
                }
            });
        }
    }
    private void result() {
        if (recorded) return;
        recorded = true;
        modal = true;
        int best = Math.max(g.score, prefs.getInt("tower_best_"+g.map, 0));
        if (!historyRecorded) storeWave();
        boolean near = AlmostPolicy.tower(g.score, best, g.cleared, profile.achievementFlags());
        ArcadeResults result = ArcadeResults.tower(g, best).withAlmost(near);
        if (result.almost && GamePolish.almostEnabled(a, prefs)) art.stop();
        else art.play(g.won ? "result":"error");
        ArcadeDialogs.result(a, result, "arcade_tower", "Play again", new Runnable() {
            public void run() {
                root.removeAllViews();
                new TowerScreen(a, root, prefs, profile, g.map, modes, home);
            }
        }, home, modes);
    }
    private final class Board extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF fillRect = new RectF();
        private final float[] z = new float[2], next = new float[2];
        private final Typeface labelFont = Typeface.create("sans-serif", Typeface.BOLD);
        private float cell, left, top;
        private int update = 0;
        Board() {
            super(a);
            setContentDescription("Tower Defense board. Tap a free tile to place a node.");
            setFocusable(true);
        }
        private void fill(Canvas c, float x, float y, float w, float h, float r, int color) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            fillRect.set(x, y, x+w, y+h);
            c.drawRoundRect(fillRect, r, r, p);
        }
        private void circle(Canvas c, float x, float y, float r, int color) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            c.drawCircle(x, y, r, p);
        }
        private void line(Canvas c, float x, float y, float X, float Y, int color, float width) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(width);
            p.setColor(color);
            c.drawLine(x, y, X, Y, p);
            p.setStyle(Paint.Style.FILL);
        }
        private void text(Canvas c, String s, float x, float y, float size, int color) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            p.setTypeface(labelFont);
            p.setTextSize(size);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(s, x, y, p);
        }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            long now = SystemClock.uptimeMillis();
            if (!hasWindowFocus() || !isShown()) {
                last = 0;
                debt = 0;
            } else if (g.active && !paused && !modal && !g.finished) {
                float dt = last == 0 ? 0:Math.min(.12f, (now-last)/1000f);
                last = now;
                debt += dt*rate;
                int prev = g.cleared;
                while (debt >= 1f/60 && g.active) {
                    g.tick(1f/60);
                    debt -= 1f/60;
                }
                if (g.cleared>prev) {
                    art.play("clear");
                    notice = "Wave "+g.cleared+" cleared! Build before the next wave.";
                    storeWave();
                    refresh();
                }
                if (g.finished) {
                    if (!historyRecorded) storeWave();
                    refresh();
                    post(new Runnable() {
                        public void run() {
                            if (isAttachedToWindow()) result();
                        }
                    });
                } else {
                    if (now-lastCheckpoint >= 1000) {
                        lastCheckpoint = now;
                        checkpoint();
                    }
                    if (++update%8 == 0) refresh();
                }
            } else {
                last = 0;
                debt = 0;
            }
            cell = Math.min((getWidth()-dp(4))/(float) TowerGame.COLS, (getHeight()-dp(4))/(float) TowerGame.ROWS);
            if (cell <= 0) return;
            left =(getWidth()-cell*TowerGame.COLS)/2;
            top =(getHeight()-cell*TowerGame.ROWS)/2;
            c.save();
            c.translate(left, top);
            c.scale(cell, cell);
            ArcadeTheme boardTheme = ArcadeStyle.boardTheme();
            fill(c, -.11f, -.11f, TowerGame.COLS+.22f, TowerGame.ROWS+.22f, .22f, boardTheme.panel);
            for (int y = 0; y<TowerGame.ROWS; y++) for (int x = 0; x<TowerGame.COLS; x++) fill(c,
                x+.035f, y+.035f, .93f, .93f, .08f,
                g.route(x, y) ? GamePalette.mix(boardTheme.raised, boardTheme.accent, .40) : boardTheme.raised);
            int[] entry = g.path[0], exit = g.path[g.path.length-1];
            if (!art.draw(c, "td_entry", entry[0]+.12f, entry[1]+.12f, .76f, .76f, p)) circle(c,
                entry[0]+.5f, entry[1]+.5f, .30f, 0xff69cce9);
            if (!art.draw(c, "td_core", exit[0]+.06f, exit[1]+.22f, .88f, .56f, p)) circle(c, exit[0]
                +.5f, exit[1]+.5f, .30f, LIME);
            TowerGame.Tower selected = g.at(sx, sy);
            if (selected != null) {
                circle(c, sx+.5f, sy+.5f, selected.range(), 0x26b9f66c);
                p.setColor(0x80b9f66c);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(.035f);
                c.drawCircle(sx+.5f, sy+.5f, selected.range(), p);
                p.setStyle(Paint.Style.FILL);
            }
            for (TowerGame.Tower t:g.towers) {
                float x = t.x+.5f, y = t.y+.5f;
                circle(c, x, y+.10f, .42f, 0x660b151d);
                if (!art.draw(c, "td_tower_"+t.type, x-.48f, y-.48f, .96f, .96f, p)) circle(c, x,
                    y, .30f, COLORS[t.type]);
                for (int i = 0; i<t.level; i++) fill(c, x-.20f+i*.15f, y+.39f, .11f, .065f, .02f,
                    FG);
            }
            for (TowerGame.Link l:g.links) {
                line(c, l.x, l.y, l.tx, l.ty, COLORS[l.type], .055f);
                art.draw(c, "td_flash", l.tx-.18f, l.ty-.18f, .36f, .36f, p);
            }
            for (TowerGame.Orb o:g.orbs) {
                g.position(o.dist, z);
                g.position(o.dist+.08f, next);
                float r = o.type == 3 ?.43f:o.type == 2 ?.35f:.27f;
                circle(c, z[0], z[1]+.08f, r, 0x660b151d);
                if (o.slow>0) circle(c, z[0], z[1], r+.04f, 0x7069cce9);
                c.save();
                c.rotate((float) Math.toDegrees(Math.atan2(next[1]-z[1], next[0]-z[0]))+90, z[0],
                    z[1]);
                if (!art.draw(c, "td_enemy_"+o.type, z[0]-r, z[1]-r, r*2, r*2, p)) circle(c, z[0],
                    z[1], r, 0xfff08291);
                c.restore();
                fill(c, z[0]-.32f, z[1]-r-.13f, .64f, .075f, .03f, BG);
                fill(c, z[0]-.32f, z[1]-r-.13f, .64f*Math.max(0, o.hp/o.max), .075f, .03f, LIME);
            }
            c.restore();
            if (hasWindowFocus() && g.active && !paused && !modal && !g.finished) postInvalidateOnAnimation();
        }
        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            art.release();
        }
        @Override public void onWindowFocusChanged(boolean f) {
            super.onWindowFocusChanged(f);
            last = 0;
            debt = 0;
            if (!f && g.active && !modal && !g.finished) {
                paused = true;
                checkpoint();
                refresh();
            }
            if (f) invalidate();
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) return true;
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                if (cell>0) {
                    int x =(int) Math.floor((e.getX()-left)/cell), y =(int) Math.floor((e.getY()-top)/cell);
                    if (x >= 0 && x<TowerGame.COLS && y >= 0 && y<TowerGame.ROWS) pick(x, y);
                }
                performClick();
                return true;
            }
            return true;
        }
        @Override public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}
