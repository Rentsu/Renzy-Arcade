<p align="center">
  <img src="branding/launcher_512.png" alt="Renzy Arcade" width="120">
</p>

<h1 align="center">Renzy Arcade</h1>

<p align="center">
  Ten offline games. One arcade.
</p>

<p align="center">
  <strong>v1.0</strong> · Java 8+ · Android 8.0+ · <a href="LICENSE">AGPL-3.0-or-later</a>
</p>

## Games

| Strategy | Puzzle & Cards | Arcade |
| --- | --- | --- |
| Chess | 2048 | Geometry Rush |
| Tic Tac Toe | Minesweeper | Rhythm Rush |
| Connect 4 | Sudoku | Tower Defense |
| | Solitaire | |

## Features

- Offline gameplay, local saves, and session history
- XP, achievements, and daily challenges
- Portable progress backups using `.rab`
- Unified dark theme and responsive Android layouts

## Build

Requires Sketchware Pro with the configured JBox2D dependency.

```bash
python3 tools/repack_swb.py
```

Import the resulting `RenzyArcade_v1.0_compact.swb` into Sketchware Pro, then build and sign your APK.

The compact project excludes the Stockfish executable. The `readable_metadata/` directory is for inspection; the canonical project is in `sketchware/`.

## Verification

```bash
bash tests/run_non_geometry_jvm.sh sketchware
```

18,099 JVM assertions passed. See the [test report](docs/TEST_REPORT.md) and [release notes](docs/RELEASE_NOTES.md) for scope and device-testing status.

## License

[AGPL-3.0-or-later](LICENSE) · [Third-party notices](NOTICE.md) · [Distribution requirements](docs/LICENSING.md)

**KISSBNTM** — Keep the code simple, not the capabilities.
