"""Check gameplay header wiring and removal of legacy full-height surfaces."""
from pathlib import Path
import sys

root = Path(sys.argv[1])
java = root / "data/files/java/com/renzy/arcade"
failures = []
checks = 0

def check(condition, message):
    global checks
    checks += 1
    if not condition:
        failures.append(message)

style = (java / "ArcadeStyle.java").read_text()
check("balanceHeader(view)" in style and "title.setAutoSizeTextTypeUniformWithConfiguration" in style,
      "Titles must remain centered between unequal control groups and fit narrow displays.")
check('setForegroundGravity(Gravity.CENTER)' in style, "Icons must be centered independently of font size.")
check('new GameHeaderIcon' in style and 'FG' in style, "Header icons must use theme foreground.")
check('ArcadeLayouts.view(page, "chess_root").setBackgroundColor(BG)' in style,
      "Chess's actual root must be recolored, not just the inflater wrapper.")
for screen, prefix, host in [
    ("BoardGameScreen", "line", True),
    ("MinesweeperScreen", "line", True),
    ("SudokuScreen", "sudoku", True),
    ("SolitaireScreen", "solitaire", True),
]:
    source = (java / (screen + ".java")).read_text()
    check('ArcadeStyle.headerIcon(' in source, screen + " must use shared icons.")
    check('setCompoundDrawables(null, d, null, null)' not in source, screen + " legacy compound icons.")
    check('setText("⚙")' not in source, screen + " legacy gear text.")
    if host:
        check('ArcadeStyle.boardHost(v("' + prefix + '_board"))' in source,
              screen + " board host must not paint a full-height frame.")
for name in ("BoardGameScreen", "MinesweeperScreen", "SudokuScreen"):
    check('GamePalette' in (java / (name + ".java")).read_text(),
          name + " canvas must use the active appearance.")
for name in ("GeometryScreen", "RhythmScreen", "TowerScreen"):
    source = (java / (name + ".java")).read_text()
    check("ArcadeStyle.headerIcon" in source and "GameHeaderIcon.PLAY" in source,
          name + " back/settings and changing pause state need icons.")
chess = (java / "ChessScreen.java").read_text()
check('active ? ArcadeStyle.SELECTED : ArcadeStyle.RAISED' in chess,
      "Chess clocks must follow the chosen palette.")
if failures:
    for error in failures:
        print("FAIL", error)
    sys.exit(1)
print("PASS", checks, "gameplay UI source checks")
