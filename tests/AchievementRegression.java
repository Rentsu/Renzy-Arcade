package com.renzy.arcade;

import java.util.*;
import java.io.*;

public final class AchievementRegression {
    private static int passed;
    private static void check(boolean v, String name) {
        if (!v) throw new AssertionError(name);
        passed++;
    }
    private static ArcadeProfile restore(Map<String,Object> prefs) {
        ArcadeProfile p = new ArcadeProfile();
        p.xp = 423;
        p.bestTile = 2048;
        p.totalMoves = 100;
        AchievementRecords.restore(p, prefs);
        check(p.xp == 423 && p.bestTile == 2048 && p.totalMoves == 100,
                "repair never awards XP or alters puzzle records");
        return p;
    }
    public static void main(String[] args) throws Exception {
        int half = ArcadeMilestones.RUSH_HALF, clear = ArcadeMilestones.RUSH_CLEAR, all = ArcadeMilestones.RUSH_ALL;
        for (int i=0;i<8;i++) for (int mask=0;mask<8;mask++) for (int percent=0;percent<=100;percent++) {
            int old = i<<8;
            int expected = old | (percent>=50 || mask!=0 ? half:0) | (mask!=0 ? clear:0) | (mask==7 ? all:0);
            int actual = AchievementRecords.rush(old,percent,mask);
            check(actual==expected,"Geometry flags, including crash at threshold");
            check(AchievementRecords.rush(actual,0,0)==actual,"retry cannot erase unlock");
        }
        int combo = ArcadeMilestones.RHYTHM_COMBO, rc = ArcadeMilestones.RHYTHM_CLEAR,
                perfect = ArcadeMilestones.RHYTHM_PERFECT;
        for (int i=0;i<8;i++) for(int c=0;c<=50;c++) for(int b=0;b<4;b++) {
            int old = i<<11;
            boolean cleared = (b&1) != 0, isPerfect = (b&2) != 0;
            int expected=old | (c>=20?combo:0) | (cleared?rc:0) | (isPerfect?perfect:0);
            int actual=AchievementRecords.rhythm(old,c,cleared,isPerfect);
            check(actual==expected,"Rhythm terminal combo recovery");
            check(AchievementRecords.rhythm(actual,0,false,false)==actual,"retry preserves rhythm flags");
        }
        Map<String,Object> p=new HashMap<String,Object>();
        check(restore(p).achievementFlags()==15,"fresh state adds no non-puzzle achievements");
        int[] expected={ArcadeMilestones.AI_WIN,ArcadeMilestones.TIC_WIN,ArcadeMilestones.CONNECT_WIN,
                ArcadeMilestones.MINE_WIN,ArcadeMilestones.SUDOKU_WIN,ArcadeMilestones.SOLITAIRE_WIN};
        String[] keys={"chess_wins","tictactoe_wins","connect4_wins","mine_wins","sudoku_wins","solitaire_wins"};
        for(int i=0;i<keys.length;i++) {
            p.clear();
            p.put(keys[i], 1L);
            check(restore(p).achievementFlags()==(15|expected[i]),keys[i]+" recovered in correct game only");
            p.put(keys[i], 0L);
            check(restore(p).achievementFlags() == 15, "zero win not earned");
            p.put(keys[i], -1L);
            check(restore(p).achievementFlags() == 15, "negative win not earned");
        }
        for(int level=0;level<3;level++) {
            for(int percent=0;percent<=100;percent++) {
                p.clear();
                p.put("rush_best_"+level, percent);
                check(restore(p).rushFlags==(percent==100?half|clear:percent>=50?half:0),"legacy Geometry best "+level);
                p.clear();
                p.put("rhythm_acc_"+level, percent);
                check(restore(p).rhythmFlags==(percent==100?rc|perfect:percent>=60?rc:0),
                        "legacy Rhythm accuracy "+level);
            }
            for(int wave=0;wave<=12;wave++) {
                p.clear();
                p.put("tower_wave_"+level, wave);
                int f=(wave>=1?ArcadeMilestones.TOWER_FIRST:0)|(wave>=6?ArcadeMilestones.TOWER_HALF:0)|(wave==12
                        ?ArcadeMilestones.TOWER_CLEAR:0);
                check(restore(p).towerFlags==f,"legacy Tower record");
            }
        }
        p.clear();
        p.put("rush_best_0", 100);
        p.put("rush_best_1", 100);
        p.put("rush_best_2", 100);
        check(restore(p).rushFlags==(half|clear|all),"three valid clear records");
        p.clear();
        p.put("rush_best_0", 101);
        p.put("rush_clears", 8);
        p.put("rhythm_acc_0", 101);
        p.put("rhythm_clears", -1);
        p.put("tower_wave_0", 13);
        p.put("tower_clears", 8);
        p.put("rhythm_combo", "1000");
        check(restore(p).achievementFlags()==15,"invalid evidence ignored");
        p.clear();
        String[] flagKeys={"chess_achievements","rush_flags","rhythm_flags","tower_flags","board_flags"};
        int[] masks={ArcadeMilestones.CHESS_MASK,ArcadeMilestones.RUSH_MASK,ArcadeMilestones.RHYTHM_MASK,
                ArcadeMilestones.TOWER_MASK,
                ArcadeMilestones.ALL & ~(15|ArcadeMilestones.CHESS_MASK|ArcadeMilestones.RUSH_MASK|ArcadeMilestones.RHYTHM_MASK|ArcadeMilestones.TOWER_MASK)};
        for (int i=0;i<flagKeys.length;i++) p.put(flagKeys[i],masks[i]);
        check(restore(p).achievementFlags()==ArcadeMilestones.ALL,
                "every existing achievement preserved (all ten games)");
        byte[] rab=ProgressBackup.encode(p,123,null);
        ProgressBackup.Data decoded=ProgressBackup.decode(new ByteArrayInputStream(rab),null);
        check(restore(new HashMap<String,Object>(decoded.values)).achievementFlags()==ArcadeMilestones.ALL,
                "RAB typed payload roundtrip flags");
        // Explicit zero remains zero if no retained evidence; missing flags recover from records.
        p.clear();
        p.put("rush_flags", 0);
        p.put("rush_best_2", 75);
        p.put("rhythm_combo", 20);
        ArcadeProfile restored=restore(p);
        check(restored.rushFlags==half && restored.rhythmFlags==combo,"partial restore records repair missing flags");
        p.put("rush_flags", restored.rushFlags);
        p.put("rhythm_flags", restored.rhythmFlags);
        check(restore(p).achievementFlags()==restored.achievementFlags(),"repair idempotent on relaunch");
        p.clear();
        p.put("rush_flags", 0);
        p.put("rush_best_2", 0);
        check(restore(p).rushFlags==0,"explicit zero with no evidence stays zero");
        System.out.println("PASS "+passed+" achievement assertions");
    }
}
