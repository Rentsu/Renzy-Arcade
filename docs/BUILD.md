# Build from source

Requires Sketchware Pro with the configured JBox2D dependency.

## Compatibility build (no native engine)

```bash
python3 tools/repack_swb.py
```

Import `RenzyArcade_v1.0-alpha.1_compact.swb` into Sketchware Pro. Build and sign the
APK. This native-free variant contains all ten games, including Chess with
local multiplayer and Classic AI. Connect Four supports local multiplayer and replay only without the Rust library. It avoids an ARM64-only native dependency.

## Rust Connect Four AI (ARM64 only)

Use the ARM64 artifact from [Renzy Connect Four Engine Build 030 RC 1](https://github.com/Rentsu/RenzyConnectFourEngine/actions).
Verify its `SHA256SUMS.txt` and check `BUILD_INFO.txt` for the pinned source
commit before importing.
Extract `librenzy_connect_four.so` and package it with the canonical source:

```bash
python3 tools/repack_swb.py RenzyArcade_connect4_arm64.swb \
  --connect-four /path/to/librenzy_connect_four.so
```

The packer validates ARM64 ELF headers and 16 KiB LOAD alignment. The source
already contains the matching Java JNI wrapper. Connect Four AI loads the Rust
engine on its background worker for all five AI levels and post-game analysis.
No Java Connect Four solver is used. If the library is unavailable, local
multiplayer and replay still work.

| Difficulty | Depth | Nodes | Time (ms) | Exact endgame threshold |
|---|---:|---:|---:|---:|
| Easy | 2 | 32 | 100 | 0 |
| Normal | 8 | 1,000 | 350 | 0 |
| Hard | 10 | 1,500,000 | 1,800 | 14 |
| Expert | 10 | 5,000,000 | 2,500 | 20 |
| Impossible | 10 | 20,000,000 | 5,000 | 42 |

All difficulty presets use live search; the embedded opening book does not bypass Easy or Normal's reduced node budgets. Impossible requests
exact search subject to the node and time budgets; it is not guaranteed unbeatable.

This optional build can be combined with `--stockfish arm64-v8a=...`. On
devices without the Rust binary, use the compact build. Ensure the Android
APK includes the ARM64 library, preserves JNI names if minified, and satisfies
APK alignment requirements independently of the ELF checks. Test AI turns,
pause/resume, screen exit during search, and saved-session restoration on a
physical ARM64 device, including a device with 16 KiB pages if available.
The GitHub workflow validates desktop JVM JNI with and without the opening
book, missing-library behavior and SWB packaging, not an installed Android APK. The previously published APK remains unchanged.

The exact Rust engine source is pinned to
[e8e1e20](https://github.com/Rentsu/RenzyConnectFourEngine/tree/e8e1e206fa33e73048888198b27c740a435e3cfa).
Confirm its redistribution terms and include applicable source and notices
before publishing a new combined release.

## Optional Renzy Chess pilot

See [Renzy Chess integration](RENZY_CHESS_INTEGRATION.md) for pinned source,
ARM64 packaging, provisional presets and validation limits.

## Optional Stockfish build

The previous full build bundled Stockfish 17.1 for `arm64-v8a` only. Other
architectures require their own correctly built engine executable. For example:

```bash
python3 tools/repack_swb.py RenzyArcade_v1.0-alpha.1_multiabi.swb \
  --stockfish arm64-v8a=/path/to/arm64-stockfish \
  --stockfish armeabi-v7a=/path/to/armv7-stockfish \
  --stockfish x86_64=/path/to/x86_64-stockfish \
  --stockfish x86=/path/to/x86-stockfish
```

Supply only ABIs for which you have Android-compatible Stockfish binaries.
The tool checks each ELF header and packages the executable in its own ABI
directory. It does not compile Stockfish or certify engine execution.
Before distribution, obtain and provide each binary's exact corresponding
source, build inputs, license and updated notices; see [licensing](LICENSING.md).
Otherwise use the native-free variant.

## Release metadata

Package: `com.renzy.arcade` · Version: `1.0-alpha.1` · Version code: `33`.

Import the updated project before generating the APK; an older exported
APK will not acquire a new version name by re-signing. The existing
alpha.1 release APK still reports `1.0`, code 33. Use the same
release key for updates. Test installation and game execution on each
target ABI. The published Stockfish-enabled APK targets ARM64 only.

The canonical project is in `sketchware/`; `readable_metadata/` is for inspection.
