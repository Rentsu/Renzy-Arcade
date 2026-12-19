# Build from source

Requires Sketchware Pro with the configured JBox2D dependency.

## Compatibility build (no native engine)

```bash
python3 tools/repack_swb.py
```

Import `RenzyArcade_v1.0-alpha.1_compact.swb` into Sketchware Pro. Build and sign the
APK. This native-free variant contains all ten games, including Chess with
local multiplayer and Classic AI. It avoids an ARM64-only native dependency.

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
