package com.renzy.arcade;
import java.util.*;

/** Deterministic, Android-independent arcade defense simulation. */
public final class TowerGame implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final int COLS = 8, ROWS = 10, WAVES = 12;
    public static final String[] MAPS = {
        "Verdant Loop", "Amber Circuit", "Frozen Relay"
    };
    public static final String[] TYPES = {
        "Pulse", "Frost", "Prism"
    };
    public static final int[] COST = {
        65, 90, 120
    };
    private static final int[][][] ROUTES = {
        {
            {
                0, 1
            }, {
                5, 1
            }, {
                5, 4
            }, {
                1, 4
            }, {
                1, 7
            }, {
                7, 7
            }
        }, {
            {
                0, 2
            }, {
                3, 2
            }, {
                3, 0
            }, {
                6, 0
            }, {
                6, 5
            }, {
                2, 5
            }, {
                2, 8
            }, {
                7, 8
            }
        }, {
            {
                0, 0
            }, {
                6, 0
            }, {
                6, 3
            }, {
                1, 3
            }, {
                1, 6
            }, {
                5, 6
            }, {
                5, 9
            }, {
                7, 9
            }
        }
    };
    public static final class Tower implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public final int x, y, type;
        public int level = 1, invested;
        float cooldown;
        Tower(int x, int y, int t) {
            this.x = x;
            this.y = y;
            type = t;
            invested = COST[t];
        }
        public int upgradeCost() {
            return 35+level*35+type*15;
        }
        public int sellValue() {
            return invested*70/100;
        }
        public float range() {
            return (type == 1 ? 2.0f:type == 2 ? 2.65f:2.25f)+.2f*(level-1);
        }
    }
    public static final class Orb implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public final int type;
        public final float max;
        public float hp, dist, slow;
        Orb(int type, float hp) {
            this.type = type;
            this.hp = max = hp;
        }
    }
    public static final class Link implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public final float x, y, tx, ty;
        public final int type;
        public float life =.16f;
        Link(Tower t, float a, float b) {
            x = t.x+.5f;
            y = t.y+.5f;
            tx = a;
            ty = b;
            type = t.type;
        }
    }
    public final int map;
    public final int[][] path;
    public final List<Tower> towers = new ArrayList<Tower>();
    public final List<Orb> orbs = new ArrayList<Orb>();
    public final List<Link> links = new ArrayList<Link>();
    public int energy = 220, integrity = 20, wave = 0, cleared = 0, score = 0, converted = 0;
    public boolean active, finished, won;
    int spawned, quota;
    float until;
    public final float length;
    public static int waveReward(int previous, int current) {
        return 5*Math.max(0, Math.min(WAVES, current)-Math.max(0, previous));
    }
    public TowerGame(int map) {
        this.map = map;
        path = ROUTES[map];
        float l = 0;
        for (int i = 1; i<path.length; i++) l += segment(i);
        length = l;
    }
    private float segment(int i) {
        return Math.abs(path[i][0]-path[i-1][0])+Math.abs(path[i][1]-path[i-1][1]);
    }
    public float[] position(float dist) {
        float[] out = new float[2];
        position(dist, out);
        return out;
    }
    void position(float dist, float[] out) {
        float d = Math.max(0, dist);
        for (int i = 1; i<path.length; i++) {
            float l = segment(i);
            if (d <= l) {
                float t = d/l;
                out[0] = path[i-1][0]+.5f+(path[i][0]-path[i-1][0])*t;
                out[1] = path[i-1][1]+.5f+(path[i][1]-path[i-1][1])*t;
                return;
            }
            d -= l;
        }
        out[0] = path[path.length-1][0]+.5f;
        out[1] = path[path.length-1][1]+.5f;
    }
    public boolean route(int x, int y) {
        for (int i = 1; i<path.length; i++) {
            int[] a = path[i-1], b = path[i];
            if (x >= Math.min(a[0], b[0]) && x <= Math.max(a[0], b[0]) && y >= Math.min(a[1],
                    b[1]) && y <= Math.max(a[1],
                b[1])) return true;
        }
        return false;
    }
    public Tower at(int x, int y) {
        for (Tower t:towers) if (t.x == x && t.y == y) return t;
        return null;
    }
    public boolean place(int x, int y, int type) {
        if (finished || type<0 || type >= COST.length || x<0 || x >= COLS || y<0 || y >= ROWS || route(x,
            y) || at(x, y) != null || energy<COST[type]) return false;
        towers.add(new Tower(x, y, type));
        energy -= COST[type];
        return true;
    }
    public boolean upgrade(Tower t) {
        if (finished || !towers.contains(t) || t.level >= 3 || energy<t.upgradeCost()) return false;
        int cost = t.upgradeCost();
        energy -= cost;
        t.invested += cost;
        t.level++;
        return true;
    }
    public boolean sell(Tower t) {
        if (finished || !towers.remove(t)) return false;
        energy += t.sellValue();
        return true;
    }
    public boolean start() {
        if (active || finished) return false;
        wave++;
        spawned = 0;
        quota = 7+wave*2;
        until = 0;
        active = true;
        return true;
    }
    private void spawn() {
        int type = wave%4 == 0 && spawned == quota-1 ? 3:wave >= 3 && spawned%5 == 4 ? 2:wave >= 2 && spawned%3 == 2
            ? 1:0;
        float hp =(26+wave*9+wave*wave*.65f)*(1+map*.10f)*(type == 3 ? 5:type == 2 ? 2.15f:type == 1 ?.75f:1);
        orbs.add(new Orb(type, hp));
        spawned++;
    }
    public void tick(float dt) {
        if (!active || finished || dt <= 0) return;
        dt = Math.min(dt, .1f);
        until -= dt;
        if (spawned<quota && until <= 0) {
            spawn();
            until += Math.max(.34f, .85f-wave*.032f);
        }
        for (int i = links.size()-1; i >= 0; i--) {
            Link l = links.get(i);
            l.life -= dt;
            if (l.life <= 0) links.remove(i);
        }
        for (Orb o:orbs) {
            o.slow = Math.max(0, o.slow-dt);
            float speed =(o.type == 1 ? 2.25f:o.type == 2 ? 1.03f:o.type == 3 ?.83f:1.45f)+wave*.025f;
            o.dist += dt*speed*(o.slow>0 ?.48f:1);
        }
        float[] point = new float[2];
        for (Tower t:towers) {
            t.cooldown = Math.max(0, t.cooldown-dt);
            if (t.cooldown>0) continue;
            Orb best = null;
            float bestX = 0, bestY = 0;
            for (Orb o:orbs) {
                if (o.hp <= 0) continue;
                position(o.dist, point);
                float dx = point[0]-t.x-.5f, dy = point[1]-t.y-.5f;
                if (dx*dx+dy*dy <= t.range()*t.range() &&(best == null || o.dist>best.dist)) {
                    best = o;
                    bestX = point[0];
                    bestY = point[1];
                }
            }
            if (best != null) {
                float damage =(t.type == 0 ? 18:t.type == 1 ? 10:37)*(1+.82f*(t.level-1));
                best.hp -= damage;
                if (t.type == 1) best.slow = 1.65f;
                links.add(new Link(t, bestX, bestY));
                t.cooldown = t.type == 0 ?.43f:t.type == 1 ?.66f:1.05f;
            }
        }
        for (int i = orbs.size()-1; i >= 0; i--) {
            Orb o = orbs.get(i);
            if (o.hp <= 0) {
                converted++;
                energy += o.type == 3 ? 55:o.type == 2 ? 20:12;
                score += o.type == 3 ? 500:o.type == 2 ? 170:100;
                orbs.remove(i);
            } else if (o.dist >= length) {
                integrity = Math.max(0, integrity-(o.type == 3 ? 4:1));
                orbs.remove(i);
            }
        }
        if (integrity == 0) {
            finished = true;
            active = false;
            return;
        }
        if (spawned == quota && orbs.isEmpty()) {
            cleared = wave;
            energy += 45+wave*5;
            score += wave*150;
            active = false;
            if (wave == WAVES) {
                won = true;
                finished = true;
            }
        }
    }
}
