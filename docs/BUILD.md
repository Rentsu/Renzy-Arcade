# Build from source

Requires Sketchware Pro with the configured JBox2D dependency.

```bash
python3 tools/repack_swb.py
```

Import the resulting `RenzyArcade_v1.0_compact.swb` into Sketchware Pro, then build and sign your APK.

The compact project excludes the Stockfish executable. The `readable_metadata/` directory is for inspection; the canonical project is in `sketchware/`.


Check the final APK version and verify its signing certificate before distribution. The project version code is 29. See [licensing and distribution requirements](LICENSING.md).
