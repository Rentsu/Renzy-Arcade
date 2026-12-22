# Device QA checklist — v1.0-alpha.1 smoke-test record

Build 032 beta acceptance was reported by the owner on 2026-12-17. Individual
results were not provided, so boxes remain unmarked rather than inventing
results. Reuse the checklist for the final version-only update.

Record app version, device, Android version, launcher, orientation, expected
and observed behavior, and PASS/FAIL for each check. Preserve a pre-test RAB
and use test progress where possible.

## Install and upgrade
- [ ] Build the full SWB in Sketchware Pro with its existing JBox2D dependency.
- [ ] Fresh install; launch and navigate Home/Games/Records/Profile/Settings.
- [ ] Upgrade from 031f or 031g with matching signer; verify saves, XP, achievements,
  settings, history, daily challenges and profile totals without clearing data.
- [ ] Inspect launcher icon in device launcher/search/app info and small-size view.
- [ ] Build and test compact variant separately; exercise missing-engine fallback.
- [ ] Full variant: verify Stockfish process and ELO selection on supported ARM64 device.

## Responsive screens
- [ ] Run all ten games on phone and tablet; test narrow portrait, landscape where supported,
  font scaling, cutouts and navigation insets. Boards should use available space without
  clipping controls. Avoid accidental pause/background issues.
- [ ] Home/Games cards: all titles visible, Tower Defense art not clipped, tablet spacing reasonable.
- [ ] Records: long strings wrap without overflow, scrolling reaches first and last record.
- [ ] Profile: achievements grouped, daily challenges open without crash, text readable.
- [ ] Verify consistent theme and Settings-only auxiliary content where implemented.
  The MagicPath prototype is independent; this build does not imply a native layout redesign.

## Each game: start, save, leave, return, win/lose, restart, check history/XP
- [ ] 2048 (classic and attack)
- [ ] Chess (local, AI, Stockfish; background during search, return, no stale result)
- [ ] Tic Tac Toe
- [ ] Connect 4 (AI cancellation and review)
- [ ] Minesweeper
- [ ] Sudoku
- [ ] Solitaire
- [ ] Geometry Rush (all levels; normal and practice)
- [ ] Rhythm Rush (all tracks; normal and practice)
- [ ] Tower Defense (all maps and result transitions)

## Achievement persistence
- [ ] Geometry: fail below/at/above 50%; clear one and all three levels; retry;
  exit during result transition then relaunch and verify flags, XP and records once.
- [ ] Rhythm: combo 20, clear, perfect accuracy; interrupt result screen; no duplicate XP.
- [ ] Tower: waves 1 and 6, full clear, defeat, exit during result; verify history and flags.
- [ ] Practice modes do not grant normal-mode milestones.
- [ ] Upgrade with eligible legacy records and missing flags; eligible flags recover,
  without extra history or XP; older state lacking evidence must be earned again.
- [ ] Back/rotation/background/force-stop/process death at checkpoints; assess actual
  SharedPreferences apply() durability after both normal and abrupt termination.

## Backup safety (.rab)
- [ ] Verified export to local storage and compatible document provider; reopen and restore.
- [ ] Read-only provider, full storage, mid-stream error, delayed cloud read and truncated
  file show failure rather than false success. Failed output can be incomplete.
- [ ] Import blank, default-only, truncated, wrong type, invalid-metadata, and corrupt backups;
  verify current data is preserved.
- [ ] Partial export omits isolated bad slot; all other valid data exported.
- [ ] Complete valid backup values win (including zero/false); missing independent values
  retained. Chess/2048 grouped fields can reconstruct/default metadata for coherence.
- [ ] Real-device disk-full/commit failure and recovery, not inferred from JVM simulation.

## Release promotion
- [ ] Full Android compilation and clean install.
- [ ] All release-blocking beta issues fixed and retested.
- [ ] Signing and version upgrade verified; third-party source and license obligations reviewed.
- [ ] App owner approves own-code license and intended distribution.
- [ ] If store publishing is intended, separately verify current store SDK and distribution rules.

## Release compatibility
- [ ] Confirm Playroom and Games show 10 games and all ten cards open.
- [ ] Confirm existing release APK reports version 1.0, code 33.
- [ ] Confirm new source builds report version 1.0-alpha.1, code 33.
- [ ] Install native-free build on 32-bit and 64-bit devices.
- [ ] Verify Classic AI works without Stockfish; a saved Stockfish match is preserved.
- [ ] For engine builds, test execution on each packaged ABI and verify corresponding source.

## Current-source additions (not yet device-tested)
- [ ] Records: new personal best updates; worse or equal result retains prior best.
- [ ] Time-based records use the correct comparison; zero/unset values are handled.
- [ ] Records persist after relaunch and .rab round trip; unrelated games remain unchanged.
- [ ] Verify history and record values agree with completed games; duplicate result callbacks
  and practice sessions do not award unintended progression.
- [ ] Renzy Chess and Rust Connect Four: run on physical ARM64; cancel/resume AI and
  confirm saved matches survive missing-engine and restart scenarios.
- [ ] Sahur: confirm media import, wallpaper contrast, near-miss cue at the intended
  threshold and no cue in practice mode or without the resource.

Use [QA evidence](QA_RECORD.md) for verified host checks. Do not mark a device
checkbox from a host CI result. Attach device/build identifiers and observations
when completing any manual item.
