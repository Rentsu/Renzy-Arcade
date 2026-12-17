package com.renzy.arcade;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Native, fixed-screen Klondike board with editable surrounding controls. */
final class SolitaireScreen {
    private final Activity a;
    private final LinearLayout root;
    private final SharedPreferences prefs;
    private final ArcadeProfile profile;
    private final Runnable lobby, home;
    private final int draw;
    private final View page;
    private final TextView progress, status;
    private final Board board;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private SolitaireGame g;
    private int source = -1, index = -1, target = -1;
    private boolean paused, closed, done;
    private long accumulated, since, lastCheckpoint;
    private String message = "Select a card";
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!ready()) return;
            if (SystemClock.elapsedRealtime()-lastCheckpoint >= 5000) {
                lastCheckpoint = SystemClock.elapsedRealtime();
                checkpoint();
            }
            refresh();
            handler.postDelayed(this, 500);
        }
    };

    SolitaireScreen(Activity a, LinearLayout root, SharedPreferences prefs, ArcadeProfile profile,
                    int draw, Runnable lobby, Runnable home) {
        this.a = a;
        this.root = root;
        this.prefs = prefs;
        this.profile = profile;
        this.draw = draw;
        this.lobby = lobby;
        this.home = home;
        page = ArcadeLayouts.inflate(a, "arcade_solitaire_game", root);
        root.addView(page, new LinearLayout.LayoutParams(-1, -1));
        ArcadeStyle.screenPadding(root);
        ((TextView) v("solitaire_title")).setText("Solitaire");
        final TextView settings = v("solitaire_mode");
        settings.setText("⚙");
        settings.setContentDescription("Settings");
        settings.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                ArcadeDialogs.info(SolitaireScreen.this.a, "Settings",
                        "Klondike · Draw " + draw
                        +
                        "\n\nHow to play\nTap a card then its destination. Build descending alternating-color runs and complete all four foundations in suit order from ace to king.");
            }
        });
        progress = v("solitaire_progress");
        status = v("solitaire_status");
        board = new Board();
        ((LinearLayout) v("solitaire_board")).addView(board, new LinearLayout.LayoutParams(-1,-1));
        icon("solitaire_back", "bg_arrow_left", "Back");
        icon("solitaire_pause", "bg_pause", "Pause");
        bind("solitaire_undo", new Runnable() { public void run() {
            if (ready() && g.undo()) {
                clear();
                message = "Move undone";
                checkpoint();
                refresh();
            }
        }});
        bind("solitaire_hint", new Runnable() { public void run() {
            if (!ready()) return;
            int[] h = g.hint();
            clear();
            if (h == null) message = g.stock.isEmpty() ? "Recycle the stock or undo" : "Try drawing a card";
            else {
                source = h[0];
                index = h[1];
                target = h[2];
                message = "Suggested move highlighted";
            }
            refresh();
        }});
        bind("solitaire_restart", new Runnable() { public void run() {
            if (!ready()) return;
            paused = true;
            freeze();
            refresh();
            ArcadeDialogs.pauseGame(SolitaireScreen.this.a, "Start a new deal? Your current deal will be lost.",
                    "New deal", new Runnable() {
                public void run() {
                    resume();
                }
            }, new Runnable() {
                public void run() {
                    if (attached()) start();
                }
            });
        }});
        if (!restore()) start();
        ArcadeStyle.enter(page);
    }
    private <T extends View> T v(String id) {
        return ArcadeLayouts.view(page, id);
    }
    private int dp(float n) {
        return ArcadeStyle.dp(a, n);
    }
    private boolean attached() {
        return !closed && page.getParent() == root && !a.isFinishing() && !a.isDestroyed();
    }
    private boolean ready() {
        return attached() && !paused && !done && g != null;
    }
    private void bind(String id, final Runnable action) {
        TextView t = v(id);
        ArcadeStyle.clickable(t, ArcadeStyle.PANEL, ArcadeStyle.PANEL, 8);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                action.run();
            }
        });
    }
    private void icon(String id, String asset, String description) {
        bind(id, new Runnable() {
            public void run() {
                pause();
            }
        });
        TextView t = v(id);
        t.setText("");
        Drawable d = a.getDrawable(ArcadeLayouts.id(a,"drawable",asset));
        d.setBounds(0, 0, dp(24), dp(24));
        t.setCompoundDrawables(null, d, null, null);
        t.setPadding(0, dp(10), 0, 0);
        t.setContentDescription(description);
    }
    private void clear() {
        source = index = target = -1;
    }
    private String slot() {
        return ArcadeSessions.key("solitaire", draw);
    }
    private void checkpoint(SharedPreferences.Editor e) {
        if(g!=null && !(g.won())) ArcadeSessions.put(e,slot(),new SessionSnapshot(g,elapsed(),0));
    }
    private void checkpoint() {
        SharedPreferences.Editor e = prefs.edit();
        checkpoint(e);
        e.apply();
    }
    private boolean restore() {
        SessionSnapshot s=ArcadeSessions.read(prefs,slot(),SolitaireGame.class);
        if(s==null) return false;
        g=(SolitaireGame)s.game;
        if(g.draw != draw || g.won()) return false;
        accumulated = s.elapsed;
        since = SystemClock.elapsedRealtime();
        refresh();
        handler.removeCallbacks(tick);
        handler.post(tick);
        return true;
    }
    private void start() {
        freeze();
        g = new SolitaireGame(draw, new Random());
        paused = done = false;
        clear();
        accumulated = 0;
        since = SystemClock.elapsedRealtime();
        message = "Select a card";
        profile.gamesStarted = ArcadeProfile.add(profile.gamesStarted, 1);
        SharedPreferences.Editor e = prefs.edit().putLong("started", profile.gamesStarted);
        checkpoint(e);
        e.apply();
        handler.removeCallbacks(tick);
        handler.post(tick);
        refresh();
    }
    private long elapsed() {
        return accumulated + (since == 0 ? 0 : SystemClock.elapsedRealtime()-since);
    }
    private void freeze() {
        accumulated = elapsed();
        since = 0;
        handler.removeCallbacks(tick);
    }
    private String time() {
        long s = elapsed()/1000;
        return String.format(Locale.US, "%02d:%02d", s/60, s%60);
    }
    private void refresh() {
        progress.setText(g.completed() + "/52 · " + time() + " · " + g.moves + " moves");
        status.setText(paused ? "Paused" : done ? "Deal complete" : message);
        v("solitaire_undo").setEnabled(ready() && g.canUndo());
        v("solitaire_hint").setEnabled(ready());
        v("solitaire_restart").setEnabled(ready());
        board.invalidate();
    }
    private void resume() {
        if (!attached()) return;
        paused = false;
        since = SystemClock.elapsedRealtime();
        handler.removeCallbacks(tick);
        handler.post(tick);
        refresh();
    }
    private void pause() {
        if (!attached() || paused) return;
        if (done) {
            leave(lobby);
            return;
        }
        paused = true;
        freeze();
        checkpoint();
        refresh();
        ArcadeDialogs.pauseGame(a,"Return to the lobby? Your unfinished deal is saved.",new Runnable() {
            public void run() {
                resume();
            }
        }, new Runnable() {
            public void run() {
                leave(lobby);
            }
        });
    }
    private void leave(Runnable r) {
        freeze();
        checkpoint();
        closed = true;
        r.run();
    }
    private void changed() {
        clear();
        profile.totalMoves = ArcadeProfile.add(profile.totalMoves, 1);
        SharedPreferences.Editor e = prefs.edit().putLong("moves", profile.totalMoves);
        if (!g.won()) {
            checkpoint(e);
            e.apply();
        }
        message = "Select a card";
        refresh();
        if (g.won()) finish();
        else GamePolish.sound(a, prefs, "pu53_slide");
    }
    private void finish() {
        if (done) return;
        done = true;
        freeze();
        int xp = draw == 1 ? 40 : 60;
        int flags = ArcadeMilestones.SOLITAIRE_WIN & ~profile.boardFlags;
        profile.boardFlags |= ArcadeMilestones.SOLITAIRE_WIN;
        profile.xp = ArcadeProfile.add(profile.xp, xp);
        SharedPreferences.Editor e = prefs.edit().remove(slot()).putLong("moves",
                profile.totalMoves).putLong("solitaire_wins",prefs.getLong("solitaire_wins",0)+1)
            .putInt("board_flags",profile.boardFlags).putLong("xp",profile.xp);
        if (elapsed() < prefs.getLong("solitaire_best_"+draw,Long.MAX_VALUE)) e.putLong("solitaire_best_"+draw,
                elapsed());
        ArcadeHistory.record(prefs, e, profile, "solitaire", GameHistory.Outcome.WIN, "Draw "+draw,
            "Deal complete", time()+" · "+g.moves+" moves");
        e.apply();
        refresh();
        ArcadeDialogs.result(a,ArcadeResults.solitaire(draw,time(),g.moves,xp,flags),"arcade_solitaire","Play again",
            new Runnable() {
                public void run() {
                    if (attached()) start();
                }
            },
            new Runnable() {
                public void run() {
                    leave(home);
                }
            }, new Runnable() {
                public void run() {
                    leave(lobby);
                }
            });
    }
    private final class Board extends View {
        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            if (!attached() || g==null || done || paused) return;
            if (!focused) {
                freeze();
                checkpoint();
            }
            else {
                if (true && since == 0) since = SystemClock.elapsedRealtime();
                handler.removeCallbacks(tick);
                handler.post(tick);
            }
            refresh();
        }
        @Override protected void onDetachedFromWindow() {
            freeze();
            if (!closed) checkpoint();
            closed = true;
            super.onDetachedFromWindow();
        }

        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Bitmap[] suits = new Bitmap[4];
        private final ArrayList<Hit> hits = new ArrayList<Hit>();
        private Hit down;
        private float dx,dy;
        Board() {
            super(SolitaireScreen.this.a);
            String[] names = {"club","diamond","heart","spade"};
            for (int i=0;i<4;i++) suits[i] = ArcadeBitmapCache.get(getResources(),ArcadeLayouts.id(a,"drawable",
                    "solitaire_"+names[i]), true);
            setContentDescription("Solitaire board. Tap or drag a card to a destination.");
        }
        private void card(Canvas c,RectF r,int value,boolean back,boolean selected) {
            p.setColor(back ? 0xff415740 : value < 0 ? 0xff29313c : 0xfff1efe6);
            c.drawRoundRect(r,dp(4),dp(4),p);
            if (back) {
                p.setColor(0xffb9d98b);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(1));
                RectF in = new RectF(r);
                in.inset(dp(4), dp(4));
                c.drawRoundRect(in, dp(3), dp(3), p);
                p.setStyle(Paint.Style.FILL);
            } else if (value >= 0) {
                p.setColor(SolitaireGame.red(value) ? 0xffb73d46 : 0xff20242b);
                p.setTypeface(Typeface.DEFAULT_BOLD);
                p.setTextAlign(Paint.Align.LEFT);
                p.setTextSize(r.width()*.30f);
                String rank = new String[]{"A","2","3","4","5","6","7","8","9","10","J","Q",
                        "K"}[SolitaireGame.rank(value)-1];
                c.drawText(rank,r.left+r.width()*.09f,r.top+r.width()*.34f,p);
                Bitmap b = suits[SolitaireGame.suit(value)];
                float s = r.width()*.36f;
                if (b != null) {
                    c.drawBitmap(b,null,new RectF(r.right-s-r.width()*.08f,r.top+r.width()*.08f,r.right-r.width()*.08f,
                            r.top+s+r.width()*.08f),p);
                    c.drawBitmap(b,null,new RectF(r.centerX()-s/2,r.centerY()-s/2,r.centerX()+s/2,r.centerY()+s/2),p);
                }
            }
            if (selected) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(2));
                p.setColor(0xffb9f66c);
                c.drawRoundRect(r, dp(4), dp(4), p);
                p.setStyle(Paint.Style.FILL);
            }
        }
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            hits.clear();
            if (g == null) return;
            float gap = dp(4), w = (getWidth()-gap*8)/7f;
            float h = Math.min(w*1.38f,getHeight()*.20f);
            if (w <= 0 || h <= 0) return;
            float y = gap;
            for(int col=0;col<7;col++) {
                int id = col==0 ? SolitaireGame.STOCK : col==1 ? SolitaireGame.WASTE : col>=3 ? col+4 : -1;
                if (id < 0) continue;
                RectF r = new RectF(gap+col*(w+gap),y,gap+col*(w+gap)+w,y+h);
                ArrayList<Integer> list = g.pile(id);
                card(c,r,SolitaireGame.top(list),id==SolitaireGame.STOCK && !list.isEmpty(),source==id||target==id);
                hits.add(new Hit(id,list.size()-1,r));
                if(id==SolitaireGame.STOCK || (id>=7&&id<11&&list.isEmpty())) {
                    p.setColor(0xff9da9b8);
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setTextSize(w*.26f);
                    c.drawText(id==SolitaireGame.STOCK?(list.isEmpty()?"↻":""+list.size()):"A",r.centerX(),
                            r.bottom-dp(5),p);
                }
            }
            float top = y+h+dp(14);
            for(int col=0;col<7;col++) {
                ArrayList<Integer> list = g.pile(col);
                float step = Math.min(h*.32f,Math.max(dp(2),(getHeight()-top-h-gap)/Math.max(1,list.size()-1)));
                float x = gap+col*(w+gap);
                if (list.isEmpty()) {
                    RectF r = new RectF(x, top, x+w, top+h);
                    card(c, r, -1, false, target == col);
                    hits.add(new Hit(col, -1, r));
                }
                for(int i=0;i<list.size();i++) {
                    RectF r = new RectF(x,top+i*step,x+w,top+i*step+h);
                    card(c,r,list.get(i),i<g.hidden[col],(source==col&&i>=index)||(target==col&&i==list.size()-1));
                    hits.add(new Hit(col,i,r));
                }
            }
        }
        private Hit hit(float x,float y) {
            for (int i=hits.size()-1;i>=0;i--) if (hits.get(i).r.contains(x,y)) return hits.get(i);
            return null;
        }
        public boolean onTouchEvent(android.view.MotionEvent e) {
            if (!ready()) return true;
            if (e.getActionMasked()==MotionEvent.ACTION_DOWN) {
                dx = e.getX();
                dy = e.getY();
                down = hit(dx, dy);
                return true;
            }
            if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                down = null;
                return true;
            }
            if(e.getActionMasked()==MotionEvent.ACTION_UP) {
                Hit end = hit(e.getX(), e.getY()), start = down;
                down = null;
                if (start==null || end==null) return true;
                if (Math.abs(e.getX()-dx)+Math.abs(e.getY()-dy)>dp(12)) {
                    if(g.move(start.id,start.index,end.id)) changed();
                    else {
                        message = "That move is not legal";
                        refresh();
                    }
                    return true;
                }
                performClick();
                if (end.id == SolitaireGame.STOCK) {
                    if (g.drawCards())changed();
                    return true;
                }
                if (source >= 0 && g.move(source, index, end.id)) {
                    changed();
                    return true;
                }
                if (g.validSource(end.id, end.index)) {
                    source = end.id;
                    index = end.index;
                    target = -1;
                    message = "Choose a destination";
                }
                else {
                    clear();
                    message = "Select a face-up card";
                }
                refresh();
                return true;
            }
            return true;
        }
        public boolean performClick() {
            super.performClick();
            return true;
        }
    }
    private static final class Hit {
        final int id, index;
        final RectF r;
        Hit(int id, int index, RectF r) {
            this.id = id;
            this.index = index;
            this.r = r;
        }
    }
}
