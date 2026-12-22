package com.renzy.arcade;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;

/** XML HUD and Canvas lanes. Audio and notes share the same active-play clock. */
final class RhythmScreen {
    private final Activity a;
    private final LinearLayout root;
    private final SharedPreferences prefs;
    private final ArcadeProfile profile;
    private final Runnable modes, home;
    private final int level;
    private final boolean practice;
    private RhythmGame g;
    private View page;
    private Track track;
    private TextView progress, status, start, pause;
    private final ArcadeBeatAudio audio;
    private long lastHud, lastCheckpoint;
    private String slot() {
        return ArcadeSessions.key("rhythm", ArcadeSessions.runMode(level, practice));
    }
    private void checkpoint() {
        if (!g.finished) ArcadeSessions.save(prefs, slot(), new SessionSnapshot(g, g.time, runFlags));
    }
    private long anchor, base;
    private int lastBeat = Integer.MIN_VALUE, runFlags;
    private boolean running, modal, saved, muted, resultShown;
    private int resultBest, resultXp;
    private boolean resultRecord;
    RhythmScreen(final Activity a, LinearLayout root, final SharedPreferences prefs, ArcadeProfile profile,
            final int level, final boolean practice, Runnable modes, Runnable home) {
        this.a = a;
        this.root = root;
        this.prefs = prefs;
        this.profile = profile;
        this.level = level;
        this.practice = practice;
        this.modes = modes;
        this.home = home;
        audio = new ArcadeBeatAudio(a);
        g = new RhythmGame(level, practice);
        SessionSnapshot s=ArcadeSessions.read(prefs,slot(),RhythmGame.class);
        if (s != null) {
            RhythmGame prior = (RhythmGame)s.game;
            if (prior.level == level && prior.practice == practice && !prior.finished) {
                g = prior;
                base = g.time;
                runFlags = s.extra(0);
            }
        }
        page = ArcadeLayouts.inflate(a, "arcade_rhythm_game", root);
        root.addView(page, new LinearLayout.LayoutParams(-1, -1));
        ArcadeStyle.screenPadding(root);
        progress = v("rhythm_progress");
        status = v("rhythm_status");
        start = v("rhythm_start");
        pause = v("rhythm_pause");
        muted = prefs.getBoolean("rhythm_muted", false);
        ((TextView) v("rhythm_title")).setText(RhythmGame.LEVELS[level]);
        ((TextView) v("rhythm_mode")).setText((practice ? "PRACTICE":"NORMAL")+"  /  "+RhythmGame.BPM[level]
            +" BPM");
        track = new Track();
        ((LinearLayout) v("rhythm_board")).addView(track, new LinearLayout.LayoutParams(-1, -1));
        bind("rhythm_back", new Runnable() {
            public void run() {
                leave();
            }
        });
        bind("rhythm_pause", new Runnable() {
            public void run() {
                if (!modal && !g.finished) {
                    if (running) freeze();
                    else resume();
                    refresh();
                }
            }
        });
        bind("rhythm_start", new Runnable() {
            public void run() {
                if (!modal && !g.finished) {
                    if (running) {
                        freeze();
                    } else resume();
                    refresh();
                }
            }
        });
        v("rhythm_mode").setVisibility(View.GONE);
        ArcadeStyle.headerIcon((TextView) v("rhythm_back"),
            GameHeaderIcon.BACK, "Back");
        ArcadeStyle.headerIcon((TextView) v("rhythm_rules"),
            GameHeaderIcon.SETTINGS, "Settings");
        bind("rhythm_rules", new Runnable() {
            public void run() {
                if (modal) return;
                freeze();
                refresh();
                ArcadeDialogs.choices(a, "Settings",
                        (practice ? "Practice" : "Normal") + " · " + RhythmGame.BPM[level] + " BPM",
                        new String[]{muted ? "Sound: OFF (toggle)" : "Sound: ON (toggle)", "How to play"},
                        new ArcadeDialogs.Pick() {
                    public void selected(int n) {
                        if (n == 0) {
                            muted = !muted;
                            prefs.edit().putBoolean("rhythm_muted", muted).apply();
                            if (muted) audio.stop();
                            refresh();
                        }
                        else ArcadeDialogs.info(a, "How to play",
                                "Tap a lane when its note reaches the lime line.\nPerfect: ±65 ms. Good: ±140 ms.\nMisses reset combo. Get 60% accuracy to clear. Practice does not save records or earn XP.");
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
            public void onClick(View x) {
                r.run();
            }
        });
    }
    private long now() {
        return running ? base+SystemClock.uptimeMillis()-anchor:base;
    }
    private void resume() {
        if (running || modal || g.finished) return;
        anchor = SystemClock.uptimeMillis();
        running = true;
        track.invalidate();
    }
    private void leave() {
        if (modal) return;
        final boolean started = running || base > 0;
        freeze();
        modal = true;
        refresh();
        ArcadeDialogs.pauseGame(a,
            "Your notes, score and combo are saved.",
            new Runnable() {
                public void run() {
                    modal = false;
                    if (started) resume();
                    refresh();
                }
            }, new Runnable() {
                public void run() {
                    modes.run();
                }
            });
    }
    private void freeze() {
        if (running) {
            base = g.time;
            running = false;
        }
        audio.stop();
        checkpoint();
    }
    private void sound(int beat) {
        if (!muted) audio.play(beat%4 == 0 ? 0:1, .8f);
    }
    private void refresh() {
        progress.setText(g.score+" PTS  /  "+g.combo+" COMBO");
        status.setText(g.finished ? "Run complete":!running ?(base == 0 ? "Ready":"Paused"):g.time<RhythmGame.COUNT_IN
            ? "Get ready…":g.feedback+"  ·  "+g.percent()+"%");
        start.setText(running ? "PAUSE" :(base == 0
            ? "START":"RESUME"));
        ArcadeStyle.headerIcon(pause, running ? GameHeaderIcon.PAUSE : GameHeaderIcon.PLAY,
            running ? "Pause" : "Resume");
        track.invalidate();
    }
    private void frame() {
        if (!running || modal) return;
        long ms = now();
        g.advance(ms);
        int beat =(int) Math.floor((ms-RhythmGame.COUNT_IN)*RhythmGame.BPM[level]/60000.0);
        if (beat != lastBeat) {
            lastBeat = beat;
            sound(beat);
        }
        if (g.finished) {
            freeze();
            modal = true;
            recordResult();
            track.post(new Runnable() {
                public void run() {
                    finish();
                }
            });
            return;
        }
        long wall = SystemClock.uptimeMillis();
        if (wall-lastCheckpoint >= 1000) {
            lastCheckpoint = wall;
            checkpoint();
        }
        if (wall-lastHud >= 100) {
            lastHud = wall;
            refresh();
        }
    }
    private void hit(int lane) {
        if (!running || modal) return;
        boolean hit = g.tap(lane, now());
        track.flash[lane] = SystemClock.uptimeMillis();
        track.hitFlash[lane] = hit;
        track.judgementAt = SystemClock.uptimeMillis();
        if (hit && !muted) audio.play(2, .55f);
        if (!g.finished && !practice && g.bestCombo >= 20 &&(profile.rhythmFlags&ArcadeMilestones.RHYTHM_COMBO) == 0) {
            profile.rhythmFlags|=ArcadeMilestones.RHYTHM_COMBO;
            runFlags|=ArcadeMilestones.RHYTHM_COMBO;
            prefs.edit().putInt("rhythm_flags", profile.rhythmFlags).putInt("rhythm_combo",
                Math.max(g.bestCombo, prefs.getInt("rhythm_combo", 0))).apply();
            freeze();
            modal = true;
            ArcadeDialogs.milestone(a, 0, ArcadeMilestones.RHYTHM_COMBO, false, new Runnable() {
                public void run() {
                    modal = false;
                    refresh();
                }
            });
        }
        if (g.finished) {
            freeze();
            modal = true;
            recordResult();
            finish();
            return;
        }
        checkpoint();
        refresh();
    }
    private void recordResult() {
        if (saved) return;
        saved = true;
        int best = prefs.getInt("rhythm_best_"+level, 0);
        boolean record = !practice && g.score>best;
        int xp = 0;
        SharedPreferences.Editor e = prefs.edit().remove(slot());
        if (!practice) {
            int old = profile.rhythmFlags;
            int mask = prefs.getInt("rhythm_clears", 0)&7;
            if (g.cleared()) {
                int bit = 1<<level;
                if ((mask&bit) == 0) xp = 30+20*level;
                mask|=bit;
            }
            profile.rhythmFlags = AchievementRecords.rhythm(old, g.bestCombo, g.cleared(), g.accuracy() == 100);
            runFlags|=ArcadeMilestones.newFlags(old, profile.rhythmFlags);
            profile.xp = Math.min(Long.MAX_VALUE-xp, profile.xp)+xp;
            best = Math.max(best, g.score);
            e.putInt("rhythm_best_"+level, best).putInt("rhythm_acc_"+level, Math.max(g.accuracy(),
                prefs.getInt("rhythm_acc_"+level, 0))).putInt("rhythm_combo", Math.max(g.bestCombo,
                prefs.getInt("rhythm_combo", 0))).putInt("rhythm_clears", mask).putInt("rhythm_flags",
                profile.rhythmFlags).putLong("xp", profile.xp);
        }
        ArcadeHistory.record(prefs, e, profile, "rhythm", GameHistory.run(g.cleared(), practice),
                RhythmGame.LEVELS[level]+(practice ? " · Practice" : " · Normal"),
            g.cleared() ? "Chart cleared" : "Game over",
                    g.score+" pts · "+g.accuracy()+"% accuracy · Grade "+g.grade());
        e.apply();
        resultBest = best;
        resultXp = xp;
        resultRecord = record;
    }
    private void finish() {
        if (resultShown || !track.isAttachedToWindow() || a.isFinishing() || a.isDestroyed()) return;
        recordResult();
        resultShown = true;
        boolean near = AlmostPolicy.rhythm(g.score, resultBest, g.bestCombo, g.accuracy(),
            profile.achievementFlags(), practice, resultRecord);
        ArcadeDialogs.result(a, ArcadeResults.rhythm(g, resultBest, runFlags, resultRecord, resultXp)
            .withAlmost(near), "arcade_rhythm",
            "▶  Play Again", new Runnable() {
            public void run() {
                g = new RhythmGame(level, practice);
                base = 0;
                lastBeat = Integer.MIN_VALUE;
                runFlags = 0;
                modal = false;
                saved = false;
                resultShown = false;
                refresh();
            }
        }, home, modes);
    }
    private final class Track extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final long[] flash = new long[4];
        final boolean[] hitFlash = new boolean[4];
        long judgementAt;
        final int[] laneColors = {
            0xff63d5e8, 0xffa5e86c, 0xffefbc65, 0xffc49af2
        };
        Track() {
            super(a);
            setFocusable(true);
            setContentDescription("Four rhythm lanes. Tap notes at the lime hit line.");
        }
        @Override protected void onDetachedFromWindow() {
            freeze();
            audio.release();
            super.onDetachedFromWindow();
        }
        @Override public void onWindowFocusChanged(boolean f) {
            super.onWindowFocusChanged(f);
            if (!f && running) {
                freeze();
                refresh();
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                int i = e.getActionIndex(), lane = Math.max(0, Math.min(3, (int)(e.getX(i)*4/Math.max(1,
                    getWidth()))));
                if (running) {
                    hit(lane);
                }
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_UP) performClick();
            return true;
        }
        @Override public boolean performClick() {
            super.performClick();
            return true;
        }
        private final ArcadeTheme boardTheme = ArcadeStyle.boardTheme();
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            frame();
            float w = getWidth(), h = getHeight(), lane = w/4f, line = h*.80f, nh = Math.max(8, h*.035f);
            if (w <= 0 || h <= 0) return;
            c.drawColor(boardTheme.bg);
            long clock = g.time, real = SystemClock.uptimeMillis();
            for (int i = 0; i<4; i++) {
                float x = i*lane;
                p.setColor(i%2 == 0 ? boardTheme.raised:boardTheme.panel);
                c.drawRect(x, 0, x+lane, h, p);
                p.setColor(real-flash[i]<150 ?(hitFlash[i] ? laneColors[i]:boardTheme.error):boardTheme.track);
                c.drawRect(x+3, line+nh, x+lane-3, h-3, p);
                p.setColor(GamePalette.inkFor(real-flash[i]<150 ? (hitFlash[i] ? laneColors[i] : boardTheme.error) : boardTheme.track));
                p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.DEFAULT_BOLD);
                p.setTextSize(Math.min(lane*.34f, h*.07f));
                c.drawText(String.valueOf(i+1), x+lane/2, (line+nh+h)/2-(p.ascent()+p.descent())/2,
                    p);
                p.setColor(boardTheme.track);
                c.drawRect(x, 0, x+1, h, p);
            }
            for (int i = 0; i<g.total(); i++) {
                if (g.states[i] != RhythmGame.PENDING) continue;
                long dt = g.times[i]-clock;
                if (dt>1700) break;
                if (dt< -RhythmGame.GOOD) continue;
                float y = line-dt*line/1700f, x = g.lanes[i]*lane;
                p.setColor(laneColors[g.lanes[i]]);
                c.drawRoundRect(x+lane*.10f, y-nh/2, x+lane*.90f, y+nh/2, 5, 5, p);
            }
            p.setColor(boardTheme.accent);
            c.drawRect(0, line-2, w, line+2, p);
            p.setColor(boardTheme.track);
            c.drawRect(0, 0, w, 5, p);
            p.setColor(boardTheme.accent);
            c.drawRect(0, 0, w*g.percent()/100f, 5, p);
            if (running && clock<RhythmGame.COUNT_IN) {
                p.setColor(boardTheme.text);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(w*.12f);
                c.drawText(String.valueOf(Math.max(1, (RhythmGame.COUNT_IN-clock+799)/800)), w/2,
                    line*.45f, p);
            } else if (running && real-judgementAt<650) {
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(w*.065f);
                p.setColor(g.feedback.equals("PERFECT") ? boardTheme.accent:g.feedback.equals("GOOD") ? boardTheme.warning:boardTheme.error);
                c.drawText(g.feedback, w/2, line*.26f, p);
                p.setTextSize(w*.045f);
                p.setColor(boardTheme.text);
                c.drawText(g.combo+" COMBO", w/2, line*.35f, p);
            }
            if (!running && !g.finished) {
                p.setColor((boardTheme.bg & 0xffffff) | 0xb0000000);
                c.drawRect(0, 0, w, line-3, p);
                p.setColor(boardTheme.text);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(Math.min(w*.075f, 32*a.getResources().getDisplayMetrics().scaledDensity));
                c.drawText(base == 0 ? "READY?":"PAUSED", w/2, line*.48f, p);
            }
            if (running && !modal && !g.finished) postInvalidateOnAnimation();
        }
    }
}
