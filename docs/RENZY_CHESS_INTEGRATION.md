# Renzy Chess integration pilot 001 — 2026-12-22

Base Arcade commit: ad2217f3a6a067f06e464a9be57814d017dae0bf.
Engine source: Rentsu/Renzy-Chess-Engine Build 013, commit
6d0524ade5df563bb6676f6e8c2944f3d71685f0.

## Changes

- Optional Renzy Chess opponent in the lobby and new-match picker, reusing
  the existing cards/dialogs, theme and Android listeners.
- Three provisional search budgets (not Elo ratings).
- Reuse the existing process-based UCI transport; Renzy receives only
  supported Hash, position, depth, node and movetime commands.
- Complete, legal matching move history is sent for repetition-aware engine
  search; incomplete older history falls back to FEN. Arcade itself still
  does not adjudicate threefold repetition.
- Keep the RAB schema and existing mode IDs. The legacy chess_elo integer
  now also has reserved IDs 4001–4003 for Renzy presets. New imports retain
  them; older app versions do not understand new engine modes.
- Keep Classic AI, local multiplayer, Stockfish and Stockfish-only review.
  A missing engine does not silently substitute a different opponent or
  overwrite the saved match. Explicit new-match confirmation is unchanged.
- Add optional ARM64 PIE packaging, with ELF and 16 KiB alignment checks.

| Preset | Depth cap | Node cap | Search movetime |
| --- | ---: | ---: | ---: |
| Easy | 1 | 64 | 100 ms |
| Normal | 4 | 2,000 | 350 ms |
| Hard | 12 | 200,000 | 1,200 ms |

These are limits, not guaranteed achieved depth or exact elapsed latency.
Not calibrated for casual players yet.

## Build and package after acquiring Android NDK

Check out the exact engine commit above. From its root:

```sh
cmake -S . -B build/android-arm64 \
  -DCMAKE_BUILD_TYPE=Release \
  -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 \
  -DANDROID_STL=c++_static \
  '-DCMAKE_EXE_LINKER_FLAGS=-Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384'
cmake --build build/android-arm64 --target rce --parallel
```

Use the canonical Arcade checkout containing the integration.
Then run:

```sh
python3 tools/repack_swb.py RenzyArcade_renzy_chess_pilot.swb \
    --renzy-chess /path/to/engine/build/android-arm64/rce
```

Optional `--connect-four` and legacy `--stockfish` arguments remain supported.
The compact build omits native executables. The packer checks structure, not
execution, APK alignment, extraction settings or licensing. Import into
Sketchware Pro, build, and test on an actual ARM64 Android device, including
a 16 KiB-page device if possible. Verify nativeLibraryDir extraction and
permission to execute the PIE. The CI workflow builds a combined test SWB with pinned Chess and Connect Four engines.
It is not a release APK or a device validation. Before public release verify
source provenance, redistribution terms and notices. No binary is committed.

## Verification

- Engine sources retrieved and Git blob hashes matched the pinned repository.
  C++17 host executable compiled; upstream UCI suite 29 assertions passed.
- Arcade existing JVM assertions: 21,152 passed; 45 source checks passed.
  Geometry uses the fail-fast shim (not physical simulation).
- New integration suite: 36 assertions, including actual engine calls,
  legal moves, mate-in-one, interrupted-before-start, missing engine,
  verified history, and actual RAB round trips of all old/new mode IDs.
- Four targeted packaging regressions passed (synthetic ELF fixtures).
- Changed Android Java parsed successfully; no SDK semantic compile or APK
  install attempted. No physical-phone latency, background/resume,
  native ARM64 packaging, UI screenshot, or calibrated strength verified.
- Three illustrative host call times: 25.1, 7.3, 280.4 ms for Easy/Normal/Hard.
  Single observations include process startup; not a mobile benchmark or
  proof of monotonically increasing difficulty.

To reproduce host integration:

```sh
bash tests/run_non_geometry_jvm.sh sketchware /absolute/path/to/host/rce
```

## Evaluation

Needs Improvement: optional gameplay integration validated on the host; device
execution and post-game Renzy analysis are not verified or implemented.
Retain Stockfish review and legacy match handling until the replacement is
validated. Do not add a second engine or strength labels beyond these presets.
No release, version bump or APK publication. The workflow preserves the prior
Connect Four artifact and adds a seven-day combined SWB test artifact.
