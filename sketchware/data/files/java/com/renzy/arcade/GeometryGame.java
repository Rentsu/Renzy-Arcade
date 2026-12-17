package com.renzy.arcade;
import java.util.ArrayList;
import java.util.List;
import org.jbox2d.callbacks.ContactListener;
import org.jbox2d.callbacks.ContactImpulse;
import org.jbox2d.collision.Manifold;
import org.jbox2d.collision.shapes.PolygonShape;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.*;
import org.jbox2d.dynamics.contacts.Contact;

/** Fixed 120 Hz JBox2D simulation; all stage coordinates are logical pixels. */
public final class GeometryGame {
    public enum State {
        READY, RUNNING, CRASHED, CLEARED
    }
    public enum Mode {
        CUBE, SHIP, WAVE
    }
    public static final int SIZE = 28, CEILING = 240;
    public static final String[] LEVELS = {
        "First Flight", "Neon Circuit", "Final Stretch"
    };
    public static final int[] BPM = {
        120, 132, 144
    };
    public static final int SPIKE = 0, BLOCK = 1, ROOF = 2, PAD = 3, ORB = 4, PORTAL = 5;
    static final float UNIT = 32f, HALF = 10f;
    public static final class Item {
        public final int kind;
        public final float x, y, w, h;
        public final Mode target;
        Item(int k, float x, float y, float w, float h, Mode m) {
            kind = k;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            target = m;
        }
    }
    public final int level;
    public final boolean practice;
    private final ArrayList<Item> items = new ArrayList<Item>();
    private final List<Item> publicItems = java.util.Collections.unmodifiableList(items);
    private final float speed, beat;
    private final int end;
    private World world;
    private Body player;
    private State state = State.READY;
    private Mode mode = Mode.CUBE;
    private boolean held, dead, pressed;
    private int attempts = 1, jumps, beatNumber = -1;
    private float checkpoint, rotation;
    private Mode checkpointMode = Mode.CUBE;
    private boolean[] used;
    public GeometryGame(int level, boolean practice) {
        if (level<0 || level >= LEVELS.length) throw new IllegalArgumentException("Invalid level");
        this.level = level;
        this.practice = practice;
        speed = new float[] {
            210, 242, 270
        }
        [level];
        beat = speed*60/BPM[level];
        end = Math.round(beat*(level == 0 ? 40:level == 1 ? 48:56));
        buildLevel();
        reset(0, Mode.CUBE);
    }
    private void add(int k, float x, float y, float w, float h) {
        items.add(new Item(k, x, y, w, h, null));
    }
    private void spike(int b, int count) {
        for (int i = 0; i<count; i++) add(SPIKE, b*beat+25*i, 0, 25, 30);
    }
    private void portal(int b, Mode m) {
        items.add(new Item(PORTAL, b*beat, 0, 18, CEILING, m));
    }
    private void gate(int b, int bottom, int top) {
        float x = b*beat;
        if (bottom>0) add(BLOCK, x, 0, 34, bottom);
        if (top>0) add(ROOF, x, CEILING-top, 34, top);
    }
    // Beat-authored courses. Leave a recovery gap after each portal.
    private void buildLevel() {
        if (level == 0) {
            spike(4, 1);
            spike(7, 2);
            spike(10, 1);
            add(BLOCK, 13*beat, 0, 48, 28);
            spike(16, 2);
            spike(19, 1);
            add(PAD, 21*beat+30, 0, 24, 7);
            spike(22, 2);
            spike(25, 1);
            add(BLOCK, 28*beat, 0, 48, 34);
            spike(31, 2);
            spike(34, 3);
            spike(37, 1);
        } else if (level == 1) {
            spike(4, 2);
            spike(7, 3);
            add(BLOCK, 10*beat, 0, 48, 32);
            spike(13, 2);
            add(PAD, 15*beat+30, 0, 24, 7);
            spike(16, 2);
            spike(19, 2);
            portal(22, Mode.SHIP);
            gate(25, 70, 38);
            gate(27, 100, 25);
            gate(29, 45, 82);
            gate(31, 24, 105);
            gate(33, 65, 60);
            gate(35, 90, 32);
            portal(38, Mode.CUBE);
            spike(41, 3);
            spike(44, 2);
            spike(46, 1);
        } else {
            spike(4, 3);
            spike(7, 2);
            add(BLOCK, 10*beat, 0, 52, 38);
            spike(13, 3);
            add(ORB, 13*beat+30, 70, 16, 16);
            spike(16, 2);
            portal(19, Mode.WAVE);
            gate(22, 70, 45);
            gate(24, 95, 25);
            gate(26, 35, 95);
            gate(28, 75, 50);
            gate(30, 100, 25);
            gate(32, 30, 100);
            gate(34, 75, 55);
            portal(37, Mode.SHIP);
            gate(40, 75, 45);
            gate(42, 35, 95);
            gate(44, 90, 30);
            portal(47, Mode.CUBE);
            spike(50, 3);
            spike(53, 2);
        }
    }
    private Body staticBody(float x, float y) {
        BodyDef b = new BodyDef();
        b.position.set(x/UNIT, y/UNIT);
        return world.createBody(b);
    }
    private void rect(float x, float y, float w, float h, Object tag) {
        Body b = staticBody(x+w/2, y+h/2);
        PolygonShape p = new PolygonShape();
        p.setAsBox(w/2/UNIT, h/2/UNIT);
        Fixture f = b.createFixture(p, 0);
        f.setFriction(0);
        f.setUserData(tag);
    }
    private void reset(float x, Mode m) {
        world = new World(new Vec2(0, -1000/UNIT));
        world.setAllowSleep(false);
        world.setContinuousPhysics(true);
        mode = m;
        held = pressed = dead = false;
        used = new boolean[items.size()];
        rotation = 0;
        beatNumber =(int)(x/beat)-1;
        rect(-100, -35, end+200, 35, "floor");
        rect(-100, CEILING, end+200, 25, "roof");
        for (Item i:items) {
            if (i.kind == SPIKE) {
                Body b = staticBody(i.x, i.y);
                PolygonShape p = new PolygonShape();
                p.set(new Vec2[] {
                    new Vec2(2/UNIT, 0), new Vec2((i.w-2)/UNIT, 0), new Vec2(i.w/2/UNIT, (i.h-2)/UNIT)
                }, 3);
                Fixture f = b.createFixture(p, 0);
                f.setUserData(i);
                f.setFriction(0);
            } else if (i.kind == BLOCK || i.kind == ROOF) rect(i.x, i.y, i.w, i.h, i);
        }
        BodyDef d = new BodyDef();
        d.type = BodyType.DYNAMIC;
        d.position.set((x+SIZE/2f)/UNIT, (m == Mode.CUBE ? HALF+0.5f:CEILING/2f)/UNIT);
        d.fixedRotation = true;
        d.bullet = true;
        d.allowSleep = false;
        player = world.createBody(d);
        PolygonShape p = new PolygonShape();
        p.setAsBox(HALF/UNIT, HALF/UNIT);
        Fixture f = player.createFixture(p, 1);
        f.setFriction(0);
        f.setRestitution(0);
        world.setContactListener(new ContactListener() {
            public void beginContact(Contact c) {
                hit(c);
            }
            public void endContact(Contact c) {
            }
            public void preSolve(Contact c, Manifold old) {
                hit(c);
            }
            public void postSolve(Contact c, ContactImpulse impulse) {
            }
        });
        player.setGravityScale(m == Mode.CUBE ? 1:0);
        state = State.READY;
    }
    static final class Snapshot implements java.io.Serializable {
        private static final long serialVersionUID=1L;
        int level, mode, state, attempts, jumps, beatNumber, checkpointMode;
        boolean practice;
        boolean[] used;
        float x,y,vx,vy,checkpoint,rotation;
    }
    Snapshot snapshot() {
        Snapshot s = new Snapshot();
        s.level = level;
        s.practice = practice;
        s.mode = mode.ordinal();
        s.state = state.ordinal();
        s.attempts = attempts;
        s.jumps = jumps;
        s.beatNumber = beatNumber;
        s.checkpointMode = checkpointMode.ordinal();
        s.x = player.getPosition().x;
        s.y = player.getPosition().y;
        s.vx = player.getLinearVelocity().x;
        s.vy = player.getLinearVelocity().y;
        s.checkpoint = checkpoint;
        s.rotation = rotation;
        s.used = used.clone();
        return s;
    }
    static GeometryGame restore(Snapshot s) {
        GeometryGame g=new GeometryGame(s.level,s.practice);
        if(s.state<0 || s.state>1 || s.used.length!=g.items.size() || s.mode<0 || s.mode>=Mode.values().length
            || s.checkpointMode<0 || s.checkpointMode>=Mode.values().length || Float.isNaN(s.x) || Float.isNaN(s.y)
            || Float.isInfinite(s.x)
                    || Float.isInfinite(s.y)) throw new IllegalArgumentException("Invalid geometry save");
        g.reset(s.x*UNIT-SIZE/2f,Mode.values()[s.mode]);
        g.player.setTransform(new Vec2(s.x, s.y), 0);
        g.player.setLinearVelocity(new Vec2(s.vx, s.vy));
        g.state = State.values()[s.state];
        g.used = s.used.clone();
        g.checkpoint = s.checkpoint;
        g.checkpointMode = Mode.values()[s.checkpointMode];
        g.rotation = s.rotation;
        g.attempts = s.attempts;
        g.jumps = s.jumps;
        g.beatNumber = s.beatNumber;
        return g;
    }
    private void hit(Contact c) {
        Fixture a = c.getFixtureA(), b = c.getFixtureB();
        Fixture f = a.getBody() == player ? b:b.getBody() == player ? a:null;
        if (f == null) return;
        Object tag = f.getUserData();
        if (tag instanceof Item) {
            Item i =(Item) tag;
            if (i.kind == SPIKE || mode != Mode.CUBE || i.kind == ROOF) {
                dead = true;
                return;
            }
            // Blocks can be landed on, but not run into.
            if (i.kind == BLOCK && player.getPosition().y*UNIT-HALF<i.y+i.h-4) dead = true;
        } else if (mode != Mode.CUBE) dead = true;
    }
    public State state() {
        return state;
    }
    public Mode mode() {
        return mode;
    }
    public double x() {
        return player.getPosition().x*UNIT-SIZE/2f;
    }
    public double y() {
        return Math.max(0, player.getPosition().y*UNIT-HALF);
    }
    public float centerY() {
        return player.getPosition().y*UNIT;
    }
    public float rotation() {
        return rotation;
    }
    public double checkpoint() {
        return checkpoint;
    }
    public int attempts() {
        return attempts;
    }
    public int jumps() {
        return jumps;
    }
    public int length() {
        return end;
    }
    public float beatDistance() {
        return beat;
    }
    public int eighthNote() {
        return Math.max(0, (int)(2*x()/beat));
    }
    public int beatNumber() {
        return beatNumber;
    }
    public double speed() {
        return speed;
    }
    public List<Item> items() {
        return publicItems;
    }
    public int percent() {
        return state == State.CLEARED ? 100:Math.max(0, Math.min(99, (int)(100*x()/end)));
    }
    public boolean grounded() {
        float px =(float) x()+SIZE/2f, py = centerY()-HALF;
        if (Math.abs(player.getLinearVelocity().y)>0.2f) return false;
        if (py<2) return true;
        for (Item i:items) if (i.kind == BLOCK && px+HALF>i.x && px-HALF<i.x+i.w && Math.abs(py-i.y-i.h)<2) return true;
        return false;
    }
    public void start() {
        if (state == State.READY) state = State.RUNNING;
    }
    public void jump() {
        press(true);
        press(false);
    }
    public void press(boolean down) {
        if (down && !held) {
            if (state == State.READY) {
                start();
            } else if (state == State.RUNNING) pressed = true;
        }
        held = down;
    }
    private void boost(float v) {
        player.setLinearVelocity(new Vec2(speed/UNIT, v/UNIT));
        jumps++;
    }
    private void changeMode(Mode m) {
        mode = m;
        float px = player.getPosition().x;
        player.setTransform(new Vec2(px, (m == Mode.CUBE ? HALF+0.5f:CEILING/2f)/UNIT), 0);
        player.setLinearVelocity(new Vec2(speed/UNIT, 0));
        player.setGravityScale(m == Mode.CUBE ? 1:0);
        rotation = 0;
    }
    public void tick() {
        if (state != State.RUNNING) return;
        for (int step = 0; step<2 && state == State.RUNNING; step++) substep();
    }
    private void substep() {
        float px =(float) x()+SIZE/2f;
        float vy = player.getLinearVelocity().y*UNIT;
        for (int n = 0; n<items.size(); n++) {
            Item i = items.get(n);
            if (used[n]) continue;
            if (i.kind == PORTAL && px >= i.x) {
                used[n] = true;
                changeMode(i.target);
                vy = 0;
                if (practice) {
                    checkpoint = Math.max(0, px-SIZE/2f);
                    checkpointMode = mode;
                }
            } else if (i.kind == PAD && mode == Mode.CUBE && px+HALF >= i.x && px-HALF <= i.x+i.w && grounded()) {
                used[n] = true;
                boost(430);
                vy = 430;
            } else if (i.kind == ORB && mode == Mode.CUBE && pressed && Math.abs(px-(i.x+i.w/2))<32
                    && Math.abs(centerY()
                -(i.y+i.h/2))<42) {
                used[n] = true;
                boost(370);
                vy = 370;
                pressed = false;
            }
        }
        if (mode == Mode.CUBE) {
            if ((pressed || held) && grounded()) {
                boost(370);
                vy = 370;
            }
            if (!grounded()) rotation =(rotation+2.0f)%360;
            else rotation = Math.round(rotation/90)*90;
        } else if (mode == Mode.SHIP) {
            vy = Math.max(-130, Math.min(130, vy+(held ? 440:-440)/120f));
            rotation = -vy/6;
        } else {
            vy = held ? speed*.62f:-speed*.62f;
            rotation = held ? -35:35;
        }
        pressed = false;
        player.setLinearVelocity(new Vec2(speed/UNIT, vy/UNIT));
        world.step(1/120f, 8, 3);
        beatNumber =(int)(x()/beat);
        if (dead) {
            state = State.CRASHED;
            return;
        }
        if (practice && mode == Mode.CUBE && grounded() && y()<2 && x()>checkpoint+beat*2) {
            boolean safe = true;
            float p =(float) x();
            for (Item i:items) if (i.kind != ORB && i.kind != PORTAL && i.x+i.w>p-18 && i.x<p+70) {
                safe = false;
                break;
            }
            if (safe) {
                checkpoint = p;
                checkpointMode = mode;
            }
        }
        if (x() >= end) {
            state = State.CLEARED;
        }
    }
    public void retry() {
        if (state != State.CRASHED) throw new IllegalStateException("Run not crashed");
        attempts++;
        reset(practice ? checkpoint:0, practice ? checkpointMode:Mode.CUBE);
        for (int n = 0; n<items.size(); n++) {
            Item i = items.get(n);
            if (i.x<=(practice ? checkpoint:0)+SIZE/2f+0.1f && i.kind == PORTAL) used[n] = true;
        }
    }
    public static int clearMask(int old, int level, boolean practice, State state) {
        if (level<0 || level >= LEVELS.length) throw new IllegalArgumentException("Invalid level");
        return !practice && state == State.CLEARED ? old|(1<<level):old;
    }
    public static int reward(int old, int next) {
        return Integer.bitCount(next&~old&7)*30;
    }
}
