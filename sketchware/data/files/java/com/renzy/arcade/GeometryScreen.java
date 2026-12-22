package com.renzy.arcade;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;

/** Android adapter; named XML controls, isolated fixed-step game logic. */
final class GeometryScreen {
    private final Activity a;
    private final LinearLayout root;
    private final SharedPreferences prefs;
    private final ArcadeProfile profile;
    private final Runnable modes, home;
    private final int level;
    private final boolean practice;
    private GeometryGame g;
    private View page;
    private Track track;
    private TextView progress, status, pause;
    private boolean paused, modal, record, historyRecorded, resultShown;
    private int resultBest;
    private long last;
    private double accumulator;
    private int pendingFlags;
    private long countdown, pausedCountdown;
    private int lastBeat = -1;
    private long crashAt;
    private final RushAudio audio;
    private long lastHud, lastCheckpoint;
    private String slot() {
        return ArcadeSessions.key("rush", ArcadeSessions.runMode(level, practice));
    }
    private void checkpoint() {
        if(g.state()==GeometryGame.State.READY || g.state()==GeometryGame.State.RUNNING) {
            SharedPreferences.Editor e = prefs.edit();
            storeProgress(e);
            ArcadeSessions.put(e,slot(),new SessionSnapshot(g.snapshot(), countdown>0?Math.max(1,
                    countdown-SystemClock.uptimeMillis()):pausedCountdown,record?1:0));
            e.apply();
        }
    }
    private boolean sound;
    GeometryScreen(final Activity a, LinearLayout root, final SharedPreferences prefs, ArcadeProfile profile,
            final int level, final boolean practice, Runnable modes, Runnable home) {
        this.a = a;
        this.root = root;
        this.prefs = prefs;
        this.profile = profile;
        this.level = level;
        this.practice = practice;
        this.modes = modes;
        this.home = home;
        audio = new RushAudio(a);
        g = new GeometryGame(level, practice);
        SessionSnapshot snapshot=ArcadeSessions.read(prefs,slot(),GeometryGame.Snapshot.class);
        if(snapshot!=null) try {
            GeometryGame.Snapshot state=(GeometryGame.Snapshot)snapshot.game;
            if(state.level!=level || state.practice!=practice) throw new IllegalArgumentException("Wrong mode");
            g = GeometryGame.restore(state);
            paused = true;
            pausedCountdown = snapshot.elapsed;
            record = snapshot.extra(0) != 0;
        } catch (RuntimeException ex) {
            prefs.edit().remove(slot()).apply();
        }
        sound = prefs.getBoolean("rush_sound", true);
        page = ArcadeLayouts.inflate(a, "arcade_rush_game", root);
        root.addView(page, new LinearLayout.LayoutParams(-1, -1));
        ArcadeStyle.screenPadding(root);
        progress = v("rush_progress");
        status = v("rush_status");
        pause = v("rush_pause");
        ((TextView) v("rush_title")).setText(GeometryGame.LEVELS[level]);
        ((TextView) v("rush_mode")).setText(practice ? "PRACTICE":"NORMAL");
        track = new Track();
        ((LinearLayout) v("rush_board")).addView(track, new LinearLayout.LayoutParams(-1, -1));
        bind("rush_back", new Runnable() {
            public void run() {
                leave();
            }
        });
        bind("rush_pause", new Runnable() {
            public void run() {
                if (!modal && (paused || g.state() == GeometryGame.State.RUNNING || countdown>0)) {
                    paused = !paused;
                    g.press(false);
                    if (paused) {
                        freezeCountdown();
                        stopSound();
                        checkpoint();
                    }
                    else resumeCountdown();
                    resetClock();
                    refresh();
                }
            }
        });
        v("rush_jump").setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View view, MotionEvent e) {
                int action = e.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    input(true);
                    return true;
                }
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    input(false);
                    if (action == MotionEvent.ACTION_UP) view.performClick();
                    return true;
                }
                return true;
            }
        });
        v("rush_mode").setVisibility(View.GONE);
        ArcadeStyle.headerIcon((TextView) v("rush_back"),
            GameHeaderIcon.BACK, "Back");
        ArcadeStyle.headerIcon((TextView) v("rush_rules"),
            GameHeaderIcon.SETTINGS, "Settings");
        bind("rush_rules", new Runnable() {
            public void run() {
                paused = true;
                freezeCountdown();
                g.press(false);
                stopSound();
                resetClock();
                checkpoint();
                refresh();
                ArcadeDialogs.choices(a, "Settings",
                        (practice ? "Practice" : "Normal") + " · " + GeometryGame.BPM[level] + " BPM",
                        new String[]{sound ? "Sound: ON (toggle)" : "Sound: OFF (toggle)", "How to play"},
                        new ArcadeDialogs.Pick() {
                    public void selected(int n) {
                        if (n == 0) {
                            sound = !sound;
                            prefs.edit().putBoolean("rush_sound", sound).apply();
                            if (!sound) stopSound();
                            refresh();
                        }
                        else ArcadeDialogs.info(a, "How to play",
                                "Cube: tap or hold to jump.\nShip: hold to climb, release to descend.\nWave: hold to angle up, release to angle down.\nYellow pads boost automatically; tap near a yellow orb to boost again. Portals switch forms. Practice checkpoints are saved and do not earn XP.");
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
    private void bind(String id, final Runnable r) {
        v(id).setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                r.run();
            }
        });
    }
    private void leave() {
        if (modal) return;
        final long remaining = countdown > 0
            ? Math.max(1, countdown - SystemClock.uptimeMillis()) : pausedCountdown;
        paused = true;
        modal = true;
        countdown = 0;
        pausedCountdown=remaining;
        g.press(false);
        stopSound();
        checkpoint();
        resetClock();
        refresh();
        ArcadeDialogs.pauseGame(a,
            "Your run and checkpoints are saved. Resume from this mode in the lobby.",
            new Runnable() {
                public void run() {
                    modal = false;
                    paused = false;
                    pausedCountdown = remaining;
                    resumeCountdown();
                    resetClock();
                    refresh();
                }
            }, new Runnable() {
                public void run() {
                    modes.run();
                }
            });
    }
    private void freezeCountdown() {
        if (countdown>0) pausedCountdown=Math.max(1,countdown-SystemClock.uptimeMillis());
        countdown=0;
    }
    private void resumeCountdown() {
        if(pausedCountdown>0) countdown=SystemClock.uptimeMillis()+pausedCountdown;
        pausedCountdown=0;
    }
    private void resetClock() {
        last = 0;
        accumulator = 0;
    }
    private void stopSound() {
        lastBeat=-1;
        audio.stop();
    }
    private void beat() {
        int b = g.eighthNote();
        if (b == lastBeat) return;
        lastBeat = b;
        if (!sound || b<0) return;
        audio.step(level, b);
    }
    private void input(boolean down) {
        if (!down) {
            g.press(false);
            return;
        }
        if (modal) return;
        if (paused) {
            paused = false;
            resumeCountdown();
            resetClock();
            refresh();
            return;
        }
        if (g.state() == GeometryGame.State.READY) {
            if (countdown == 0) {
                countdown = SystemClock.uptimeMillis()+2000;
                checkpoint();
                refresh();
            }
            return;
        }
        g.press(true);
        refresh();
    }
    private void refresh() {
        progress.setText(g.percent()+"%  ·  Attempt "+g.attempts());
        ArcadeStyle.headerIcon(pause, !paused ? GameHeaderIcon.PAUSE : GameHeaderIcon.PLAY,
            !paused ? "Pause" : "Resume");
        ((TextView) v("rush_mode")).setText((practice ? "PRACTICE":"NORMAL")+(sound ? " · SOUND ON":" · SOUND OFF"));
        ((TextView) v("rush_jump")).setText(g.mode() == GeometryGame.Mode.CUBE ? "JUMP":"HOLD ↑  /  RELEASE ↓");
        status.setText(paused ? "Paused · Tap to resume":g.state() == GeometryGame.State.READY ?(countdown>0
            ? "Get ready":"Tap to start"):g.mode().name()+" · "+(practice ? "Checkpoint "
                    +(int)(100*g.checkpoint()/g.length())
            +"%":GeometryGame.BPM[level]+" BPM"));
        track.invalidate();
    }
    private int storeProgress(SharedPreferences.Editor e) {
        int before = prefs.getInt("rush_best_"+level, 0);
        if (!practice && g.percent()>before) {
            e.putInt("rush_best_"+level, g.percent());
            record = true;
        }
        return practice ? 0:Math.max(before, g.percent());
    }
    private void advance() {
        if (!modal && !paused && countdown>0 && SystemClock.uptimeMillis() >= countdown) {
            countdown = 0;
            g.start();
            resetClock();
            refresh();
        }
        if (modal || paused || g.state() != GeometryGame.State.RUNNING) {
            resetClock();
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (last == 0) {
            last = now;
            return;
        }
        accumulator += Math.min(100, now-last);
        last = now;
        while (accumulator >= 1000.0/60 && g.state() == GeometryGame.State.RUNNING) {
            accumulator -= 1000.0/60;
            g.tick();
            beat();
        }
        if (now-lastHud >= 100) {
            lastHud = now;
            progress.setText(g.percent()+"%  ·  Attempt "+g.attempts());
            status.setText(g.mode().name()+" · "+(practice ? "Checkpoint "+(int)(100*g.checkpoint()/g.length())
                +"%":GeometryGame.BPM[level]+" BPM"));
            ((TextView) v("rush_jump")).setText(g.mode() == GeometryGame.Mode.CUBE ? "JUMP":"HOLD ↑  /  RELEASE ↓");
        }
        if (g.state() == GeometryGame.State.CLEARED || g.state() == GeometryGame.State.CRASHED) {
            modal = true;
            // Persist completion before the cosmetic result delay, even if the window detaches.
            recordResult();
            stopSound();
            crashAt=SystemClock.uptimeMillis();
            if (sound) {
                if (g.state() == GeometryGame.State.CRASHED) audio.crash();
                else audio.clear();
            }
            track.invalidate();
            track.postDelayed(new Runnable() {
                public void run() {
                    finish();
                }
            }, g.state() == GeometryGame.State.CRASHED ? 350:180);
            return;
        }
        if (!practice && g.percent() >= 50 &&(profile.rushFlags&ArcadeMilestones.RUSH_HALF) == 0) {
            profile.rushFlags = AchievementRecords.rush(profile.rushFlags, g.percent(), 0);
            SharedPreferences.Editor e = prefs.edit().putInt("rush_flags", profile.rushFlags);
            storeProgress(e);
            ArcadeSessions.put(e,slot(),new SessionSnapshot(g.snapshot(),0,record?1:0));
            e.apply();
            modal = true;
            g.press(false);
            stopSound();
            track.post(new Runnable() {
                public void run() {
                    if (!track.isAttachedToWindow()) return;
                    ArcadeDialogs.milestone(a, 0, ArcadeMilestones.RUSH_HALF, false, new Runnable() {
                        public void run() {
                            modal = false;
                            resetClock();
                            refresh();
                        }
                    });
                }
            });
        } else if (now-lastCheckpoint >= 1000) {
            lastCheckpoint = now;
            checkpoint();
        }
    }
    private void recordResult() {
        if (historyRecorded) return;
        historyRecorded = true;
        SharedPreferences.Editor e = prefs.edit().remove(slot());
        resultBest = storeProgress(e);
        int old = prefs.getInt("rush_clears", 0)&7, next = GeometryGame.clearMask(old, level, practice,
            g.state());
        int before = profile.rushFlags;
        if (!practice) profile.rushFlags = AchievementRecords.rush(before, g.percent(), next);
        pendingFlags = ArcadeMilestones.newFlags(before, profile.rushFlags);
        int xp = GeometryGame.reward(old, next);
        profile.xp = Math.min(Long.MAX_VALUE-xp, profile.xp)+xp;
        e.putInt("rush_clears", next).putInt("rush_flags", profile.rushFlags).putLong("xp", profile.xp);
        boolean clear = g.state() == GeometryGame.State.CLEARED;
        ArcadeHistory.record(prefs, e, profile, "rush", GameHistory.run(clear, practice),
                GeometryGame.LEVELS[level]+(practice ? " · Practice" : " · Normal"),
            clear ? "Level complete" : "Crash", g.percent()+"% · Attempt "+g.attempts());
        e.apply();
    }
    private void finish() {
        if (resultShown || !track.isAttachedToWindow() || a.isFinishing() || a.isDestroyed()) return;
        recordResult();
        resultShown = true;
        boolean retry = g.state() == GeometryGame.State.CRASHED;
        boolean near = AlmostPolicy.rush(g.percent(), resultBest, profile.achievementFlags(),
            practice, record);
        ArcadeResults result = ArcadeResults.rush(g, resultBest, pendingFlags, record).withAlmost(near);
        if (result.almost && GamePolish.almostEnabled(a, prefs)) stopSound();
        ArcadeDialogs.result(a, result, "arcade_rush",
            practice && retry ? "Retry checkpoint":"▶  Play Again", new Runnable() {
            public void run() {
                if (g.state() == GeometryGame.State.CRASHED) g.retry();
                else g = new GeometryGame(level, practice);
                modal = false;
                paused = false;
                record = false;
                historyRecorded = false;
                resultShown = false;
                pendingFlags = 0;
                countdown = 0;
                pausedCountdown=0;
                crashAt=0;
                lastBeat = -1;
                resetClock();
                refresh();
            }
        }, home, modes);
    }
    private final class Track extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path shape = new Path();
        final Typeface labelFont = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        final float[] trailX = new float[20], trailY = new float[20];
        int head = 0, filled = 0;
        double lastX = -1000;
        int lastAttempt = -1;
        Track() {
            super(a);
            setContentDescription("Geometry Rush. Tap or hold to control.");
            setFocusable(true);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                input(true);
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                input(false);
                if (action == MotionEvent.ACTION_UP) performClick();
                return true;
            }
            return true;
        }
        @Override public boolean performClick() {
            super.performClick();
            return true;
        }
        @Override protected void onDetachedFromWindow() {
            if (!historyRecorded) checkpoint();
            audio.release();
            super.onDetachedFromWindow();
        }
        @Override public void onWindowFocusChanged(boolean f) {
            super.onWindowFocusChanged(f);
            if (!f && !modal &&(g.state() == GeometryGame.State.RUNNING || countdown>0)) {
                paused = true;
                freezeCountdown();
                g.press(false);
                stopSound();
                resetClock();
                checkpoint();
                refresh();
            }
        }
        private void color(int v) {
            p.setColor(v);
            p.setStyle(Paint.Style.FILL);
        }
        private void rect(Canvas c, float l, float t, float r, float b, int col) {
            color(col);
            c.drawRect(l, t, r, b, p);
        }
        private void line(Canvas c, float x, float y, float xx, float yy, int col, float width) {
            color(col);
            p.setStrokeWidth(width);
            c.drawLine(x, y, xx, yy, p);
        }
        private void text(Canvas c, String s, float x, float y, int col, float size) {
            color(col);
            p.setTextSize(size);
            p.setTypeface(labelFont);
            c.drawText(s, x, y, p);
        }
        private void triangle(Canvas c, float x, float base, float w, float h, int col) {
            color(col);
            shape.reset();
            shape.moveTo(x, base);
            shape.lineTo(x+w/2, base-h);
            shape.lineTo(x+w, base);
            shape.close();
            c.drawPath(shape, p);
        }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (!isAttachedToWindow()) return;
            advance();
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float scale = Math.min(w/450f, h/330f), vw = w/scale, vh = h/scale, ground = vh*.5f+120,
                roof = ground-GeometryGame.CEILING, anchor = Math.min(100, Math.max(52, vw*.17f));
            float px =(float) g.x(), cx = anchor+GeometryGame.SIZE/2f,
                    cy = ground-g.centerY()-(g.mode() == GeometryGame.Mode.CUBE
                ? 3.5f:0);
            ArcadeTheme boardTheme = ArcadeStyle.boardTheme();
            int accent = boardTheme.accent;
            int modeColor = g.mode()==GeometryGame.Mode.SHIP ? (boardTheme.light ? 0xff176681 : 0xff70dfe7) : g.mode()==GeometryGame.Mode.WAVE
                    ? (boardTheme.light ? 0xff694199 : 0xffc9a3ff) : accent;
            c.drawColor(boardTheme.bg);
            c.save();
            c.scale(scale, scale);
            rect(c, 0, roof, vw, ground, boardTheme.panel);
            c.save();
            c.clipRect(0, roof, vw, ground);
            // Flat layered geometry and beat markers; keep hazards the brightest objects.
            for(float i=-(px*.18f%150);i<vw;i+=150) {
                color(boardTheme.raised);
                shape.reset();
                shape.moveTo(i, ground);
                shape.lineTo(i+52, roof+76);
                shape.lineTo(i+116, ground);
                shape.close();
                c.drawPath(shape, p);
            }
            for(float i=anchor-(px%g.beatDistance());i<vw;i+=g.beatDistance()) {
                if(i>=0) line(c,i,roof,i,ground,boardTheme.border,1);
            }
            for(float i=anchor-(px%32);i<vw;i+=32) {
                if(i>=0) line(c,i,ground-5,i,ground,boardTheme.muted,1);
            }
            for (GeometryGame.Item item:g.items()) {
                float x = anchor+item.x-px, top = ground-item.y-item.h, b = ground-item.y;
                if (x+item.w<0 || x>vw) continue;
                if (item.kind == GeometryGame.SPIKE) {
                    triangle(c, x, b, item.w, item.h, boardTheme.text);
                    triangle(c, x+4, b-2, item.w-8, item.h-9, 0xff59645e);
                } else if (item.kind == GeometryGame.BLOCK || item.kind == GeometryGame.ROOF) {
                    rect(c, x, top, x+item.w, b, 0xff3a4654);
                    rect(c, x+3, top+3, x+item.w-3, b-3, 0xff202833);
                    line(c, x, top, x+item.w, top, accent, 2);
                    for (float q = top+10; q<b-3; q += 12) line(c, x+4, q, x+item.w-4, q, 0xff3a4654,
                        1);
                } else if (item.kind == GeometryGame.PAD) {
                    rect(c, x, top, x+item.w, b, boardTheme.warning);
                    rect(c, x+4, top-3, x+item.w-4, top, boardTheme.warning);
                } else if (item.kind == GeometryGame.ORB) {
                    color(boardTheme.warning);
                    c.drawCircle(x+item.w/2, top+item.h/2, 12, p);
                    color(0xff202833);
                    c.drawCircle(x+item.w/2, top+item.h/2, 7, p);
                } else {
                    color(item.target == GeometryGame.Mode.SHIP ? (boardTheme.light ? 0xff176681 : 0xff70dfe7):item.target == GeometryGame.Mode.WAVE
                        ? (boardTheme.light ? 0xff694199 : 0xffc9a3ff):boardTheme.accent);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(3);
                    c.drawOval(x, roof+15, x+item.w+15, ground-15, p);
                    p.setStyle(Paint.Style.FILL);
                    text(c, item.target.name(), x-6, roof+12, boardTheme.text, 10);
                }
            }
            if (lastAttempt != g.attempts() || px<lastX) {
                filled = 0;
                head = 0;
                lastAttempt = g.attempts();
                lastX = -1000;
            }
            if (px-lastX>5) {
                trailX[head] = px;
                trailY[head] = g.centerY();
                head =(head+1)%trailX.length;
                filled = Math.min(filled+1, trailX.length);
                lastX = px;
            }
            for (int j = 0; j<filled; j++) {
                int k =(head-1-j+trailX.length)%trailX.length;
                color(modeColor);
                p.setAlpha(Math.max(15, 170-j*8));
                float r = Math.max(1, 4-j*.2f);
                c.drawCircle(cx+trailX[k]-px, ground-trailY[k], r, p);
                p.setAlpha(255);
            }
            if (g.state() == GeometryGame.State.CRASHED) {
                for (int j = 0; j<12; j++) {
                    float angle = j*6.283185f/12;
                    float elapsed=Math.min(1f,(SystemClock.uptimeMillis()-crashAt)/350f);
                    float r = 10+elapsed*(24+(j%3)*12);
                    rect(c, cx+(float) Math.cos(angle)*r-2, cy+(float) Math.sin(angle)*r-2, cx+(float) Math.cos(angle)*r
                        +2, cy+(float) Math.sin(angle)*r+2, accent);
                }
            } else {
                c.save();
                c.rotate(g.rotation(), cx, cy);
                if (g.mode() == GeometryGame.Mode.CUBE) {
                    rect(c, cx-14, cy-14, cx+14, cy+14, accent);
                    rect(c, cx-10, cy-10, cx+10, cy+10, 0xff101318);
                    rect(c, cx-7, cy-5, cx-2, cy+1, accent);
                    rect(c, cx+2, cy-5, cx+7, cy+1, accent);
                    rect(c, cx-5, cy+5, cx+5, cy+7, accent);
                } else if(g.mode()==GeometryGame.Mode.WAVE) {
                    color(modeColor);
                    shape.reset();
                    shape.moveTo(cx+15, cy);
                    shape.lineTo(cx-10, cy-10);
                    shape.lineTo(cx-4, cy);
                    shape.lineTo(cx-10, cy+10);
                    shape.close();
                    c.drawPath(shape, p);
                    color(0xff101318);
                    c.drawCircle(cx+3, cy, 3, p);
                } else {
                    color(modeColor);
                    shape.reset();
                    shape.moveTo(cx+16, cy);
                    shape.lineTo(cx-12, cy-10);
                    shape.lineTo(cx-7, cy);
                    shape.lineTo(cx-12, cy+10);
                    shape.close();
                    c.drawPath(shape, p);
                    rect(c, cx-16, cy-2, cx-10, cy+2, boardTheme.warning);
                }
                c.restore();
            }
            float finish = anchor+g.length()-px;
            if (finish >= 0 && finish<vw) {
                rect(c, finish, roof, finish+3, ground, accent);
                for (int j = 0; j<12; j++) rect(c, finish+(j%2)*8, roof+j*10, finish+(j%2)*8+8, roof+j*10
                    +10, boardTheme.text);
            }
            c.restore();
            rect(c, 0, ground, vw, ground+18, boardTheme.raised);
            line(c, 0, ground, vw, ground, accent, 2);
            line(c, 0, roof, vw, roof, boardTheme.border, 1);
            text(c, g.mode().name(), 12, roof-10, modeColor, 12);
            text(c, GeometryGame.BPM[level]+" BPM", vw-75, roof-10, boardTheme.muted, 12);
            float barLeft=84, barRight=vw-87;
            rect(c,barLeft,roof-18,barRight,roof-11,boardTheme.track);
            rect(c,barLeft,roof-18,barLeft+(barRight-barLeft)*g.percent()/100f,roof-11,accent);
            if(practice && g.checkpoint()>0) {
                float mark=barLeft+(barRight-barLeft)*(float)(g.checkpoint()/g.length());
                rect(c,mark-1,roof-20,mark+1,roof-9,boardTheme.warning);
            }
            float phase=(px%g.beatDistance())/g.beatDistance();
            rect(c,0,ground+19,vw*(1-phase),ground+22,accent);
            text(c,"BEAT  "+(g.beatNumber()+1),12,ground+36,boardTheme.muted,10);
            text(c,practice?"PRACTICE":"NORMAL",vw-70,ground+36,boardTheme.muted,10);
            if (g.state() == GeometryGame.State.READY || paused) {
                String label = paused ? "PAUSED":countdown>0 ? ""+Math.max(1, (countdown-SystemClock.uptimeMillis()
                    +999)/1000):"TAP TO START";
                rect(c, vw/2-94, roof+78, vw/2+94, roof+158, boardTheme.bg);
                rect(c,vw/2-94,roof+78,vw/2+94,roof+81,accent);
                color(accent);
                p.setTypeface(labelFont);
                p.setTextSize(countdown>0 ? 38:18);
                p.setTextAlign(Paint.Align.CENTER);
                c.drawText(label, vw/2, roof+120, p);
                p.setTextSize(10);
                p.setColor(boardTheme.muted);
                c.drawText(paused ? "TAP TO RESUME" : "FOLLOW THE BEAT",vw/2,roof+144,p);
                p.setTextAlign(Paint.Align.LEFT);
            }
            c.restore();
            if ((!paused && !modal &&(g.state() == GeometryGame.State.RUNNING || countdown>0))
                    || (g.state()==GeometryGame.State.CRASHED
                    && SystemClock.uptimeMillis()-crashAt<350)) postInvalidateOnAnimation();
        }
    }
}
