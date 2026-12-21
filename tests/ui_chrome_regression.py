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
hub = (java / "ArcadeHubUi.java").read_text()
lobby = (java / "ArcadeScreen.java").read_text()
review = (java / "ConnectReviewDialog.java").read_text()
board = (java / "BoardGameScreen.java").read_text()
tower = (java / "TowerScreen.java").read_text()
dialogs = (java / "ArcadeDialogs.java").read_text()
check("state_focused" in style and "dp(c, 2)" in style, "Shared focused outline missing.")
check("ArcadeStyle.interactiveBackground" in hub and "chip.setMinHeight(dp(48))" in hub,
      "Hub focus or category touch targets regressed.")
check("Math.min(available, dp(680))" in lobby and "cover.setMaxHeight(dp(220))" in lobby,
      "Lobby must cap width and cover size.")
block = lobby[lobby.index("private void boardLobby"):lobby.index("private void openTower")]
check(block.index("if (difficulty > 0 && !rustAvailable)") < block.index("sessionCard(content"),
      "Unavailable AI must be handled before any saved-session dialog.")
check('modeCard(content, labels[i], "Requires the ARM64 Rust engine", "Unavailable", null)' in block
      and "mode.setEnabled(false)" in lobby, "Unavailable modes must be non-interactive.")
check("screenWidthDp" in review and "dialog.setContentView(scroll)" in review
      and "t.setMinHeight(dp(48))" in review, "Connect review must reflow and keep reachable controls.")
check("KEYCODE_DPAD_LEFT" in board and "KEYCODE_ENTER" in board
      and "ACCESSIBILITY_LIVE_REGION_POLITE" in board, "Board keyboard/status accessibility missing.")
check("control.setMinHeight(dp(48))" in tower, "Tower action minimum height missing.")
check("choice.setMinimumHeight" in dialogs and "ArcadeStyle.clickable(choice" in dialogs,
      "Choice actions must have focus and feedback.")
if failures:
    for error in failures:
        print("FAIL", error)
    sys.exit(1)
print("PASS", checks, "gameplay UI source checks")
