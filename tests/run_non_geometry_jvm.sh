#!/usr/bin/env bash
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
J="$(cd "$1" && pwd)/data/files/java/com/renzy/arcade"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
if command -v javac >/dev/null; then
  C=(javac)
else
  C=(java -m jdk.compiler/com.sun.tools.javac.Main)
fi
"${C[@]}" -source 8 -target 8 -d "$OUT" \
  "$J"/"AlmostPolicy.java" \
  "$J"/"AchievementRecords.java" \
  "$J"/"ArcadeProfile.java" \
  "$J"/"ArcadeTheme.java" \
  "$J"/"GamePalette.java" \
  "$J"/"ArcadeMilestones.java" \
  "$J"/"Game2048.java" \
  "$J"/"DapithayaMilestone.java" \
  "$J"/"ProgressBackup.java" \
  "$J"/"GameHistory.java" \
  "$J"/"ArcadeCatalog.java" \
  "$J"/"DailyChallenges.java" \
  "$J"/"PortableBackup.java" \
  "$J"/"PortableSessions.java" \
  "$J"/"CompletePortableStates.java" \
  "$J"/"SessionSnapshot.java" \
  "$J"/"BoardGame.java" \
  "$J"/"ChessGame.java" \
  "$J"/"ChessMatchDisplay.java" \
  "$J"/"ChessMotion.java" \
  "$J"/"StockfishEngine.java" \
  "$J"/"RenzyChessPlayer.java" \
  "$J"/"MinesweeperGame.java" \
  "$J"/"SudokuGame.java" \
  "$J"/"SudokuDlx.java" \
  "$J"/"SolitaireGame.java" \
  "$J"/"TowerGame.java" \
  "$J"/"RhythmGame.java" \
  "$J"/"ArcadeModes.java" \
  "$HERE/non_geometry_shim/GeometryGame.java" "$HERE"/"AchievementRegression.java" \
  "$HERE"/"BackupRegression.java" \
  "$HERE"/"BackupEdgeRegression.java" \
  "$HERE"/"CatalogRegression.java" "$HERE"/"ThemeRegression.java" "$HERE"/"GamePaletteRegression.java" "$HERE"/"RenzyChessRegression.java" "$HERE"/"AlmostRegression.java"
for test in AchievementRegression BackupRegression BackupEdgeRegression CatalogRegression ThemeRegression GamePaletteRegression AlmostRegression; do
  java -cp "$OUT" "com.renzy.arcade.$test"
done
java -cp "$OUT" com.renzy.arcade.RenzyChessRegression "${@:2}"
python3 "$HERE/check_source_order.py" "$J"
python3 "$HERE/ui_chrome_regression.py" "$(cd "$1" && pwd)"
