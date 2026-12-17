package com.renzy.arcade;
import java.util.List;
/** Test-only compile shim: any attempt to construct or run Geometry fails. */
final class GeometryGame {
    static final int SIZE=28, CEILING=240, PORTAL=5;
    static final float UNIT=32f;
    enum Mode {CUBE, SHIP, WAVE}
    static final class Item {
        int kind;
        float x;
        Mode target;
    }
    static final class Snapshot implements java.io.Serializable {
        int level,mode,state,attempts,jumps,beatNumber,checkpointMode;
        boolean practice;
        float x,y,vx,vy,checkpoint,rotation;
        boolean[] used;
    }
    GeometryGame(int level, boolean practice) {
        throw new AssertionError("Geometry runtime not available in non-Geometry JVM tests");
    }
    int length() {
        throw new AssertionError("Geometry runtime unavailable");
    }
    List<Item> items() {
        throw new AssertionError("Geometry runtime unavailable");
    }
}
