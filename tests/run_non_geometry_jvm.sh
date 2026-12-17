#!/usr/bin/env bash
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
J="$(cd "$1" && pwd)/data/files/java/com/renzy/arcade"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
if command -v javac >/dev/null; then C=(javac); else C=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
"${C[@]}" -source 8 -target 8 -d "$OUT" \
  "$J"/{AchievementRecords,ArcadeProfile,ArcadeMilestones,Game2048,DapithayaMilestone,ProgressBackup,GameHistory,ArcadeCatalog,DailyChallenges,PortableBackup,PortableSessions,CompletePortableStates,SessionSnapshot,BoardGame,PonsSolver,ChessGame,ChessMatchDisplay,ChessMotion,StockfishEngine,MinesweeperGame,SudokuGame,SudokuDlx,SolitaireGame,TowerGame,RhythmGame,ArcadeModes}.java \
  "$HERE/non_geometry_shim/GeometryGame.java" "$HERE"/{AchievementRegression,BackupRegression,BackupEdgeRegression,CatalogRegression}.java
for test in AchievementRegression BackupRegression BackupEdgeRegression CatalogRegression; do java -cp "$OUT" "com.renzy.arcade.$test"; done
python3 "$HERE/check_source_order.py" "$J"
