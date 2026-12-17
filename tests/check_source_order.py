"""Source-level checks only; not a substitute for Android lifecycle tests."""
from pathlib import Path
import sys
root = Path(sys.argv[1])
def read(name):
    return (root / name).read_text()
def require(test, message):
    if not test:
        raise AssertionError(message)
    print("PASS", message)
rush=read("GeometryScreen.java")
rhythm=read("RhythmScreen.java")
tower=read("TowerScreen.java")
hub=read("ArcadeScreen.java")
terminal = (
    rush.split(
        "if (g.state() == GeometryGame.State.CLEARED || g.state() == GeometryGame.State.CRASHED)", 1
    )[1].split("private void recordResult()", 1)[0]
)
require(
    terminal.index("recordResult();") < terminal.index("track.postDelayed("),
    "Geometry writes before delayed presentation",
)
rr=rush.split("private void recordResult()",1)[1].split("private void finish()",1)[0]
require(
    "if (historyRecorded) return;" in rr
    and "if (!practice) profile.rushFlags" in rr
    and "e.apply();" in rr,
    "Geometry idempotent save and normal-only flag",
)
require("AchievementRecords.rush(before, g.percent(), next)" in rr, "Geometry terminal threshold considered")
require("resultShown = false;" in rush and "historyRecorded = false;" in rush, "Geometry retry resets guards")
rf=rhythm.split("private void frame()",1)[1].split("private void hit(",1)[0]
require(rf.index("recordResult();") < rf.index("track.post("), "Rhythm writes before posted presentation")
rs=rhythm.split("private void recordResult()",1)[1].split("private void finish()",1)[0]
require(
    "if (saved) return;" in rs
    and "if (!practice)" in rs
    and "AchievementRecords.rhythm(old, g.bestCombo" in rs,
    "Rhythm idempotent save and normal-only combo recovery",
)
require("resultShown = false;" in rhythm and "saved = false;" in rhythm, "Rhythm retry resets guards")
require(
    "if (g.finished) {\n                    if (!historyRecorded) storeWave();" in tower,
    "Tower terminal saves before UI callback",
)
require(
    "restoreAchievements();" in hub.split("private boolean prepareTab",1)[1]
    and "restoreAchievements();" in hub.split("private void load()", 1)[1]
    .split("private void loadPuzzle", 1)[0],
    "Hub restores on load and tab change",
)
