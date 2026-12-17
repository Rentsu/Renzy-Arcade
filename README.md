# Renzy Arcade v1.0 — Source distribution

Version: 1.0 | Version code: 29 | Package: com.renzy.arcade
Source baseline: RenzyArcade_v1.0_compact.swb (first stable package, published privately
for beta-accepted development).

This archive contains the complete **compact Sketchware Pro project**:
Java game source, Sketchware block logic and layout metadata, XML resources,
images, audio, third-party notices, branding and regression harness. Both
ZIP and TAR.GZ distributions have identical file contents.

## Structure
- `sketchware/`: exact compact project payload. These are canonical project files.
- `readable_metadata/`: decoded copies of Sketchware's encrypted project, block logic,
  view and resource records for source review. These are inspection copies,
  not standalone Android Studio files; editing copies does not update the project.
- `tests/`: existing JVM regression suites and runner.
- `branding/`: approved launcher master and flat vector logo.
- `docs/`: release notes, QA report, and license-review notes.
- `tools/repack_swb.py`: reconstruct an importable compact SWB locally.
- `SHA256SUMS.txt`: SHA-256 for every other file in this source tree.

## Build from source (Sketchware Pro)
1. Extract either archive.
2. From this directory run:
   `python3 tools/repack_swb.py`
3. Import the resulting `RenzyArcade_v1.0_compact.swb` in Sketchware Pro.
4. Retain the configured JBox2D dependency. Build the project for Android.
5. Sign locally with a secure personal release key and verify the final APK.
   No APK, AAB, private signing key or password is in this source archive.

This is a Sketchware project, not a standalone Gradle project. The main activity
and app manifest are generated from the original project records by Sketchware.
The source metadata specifies code 29. One previously exported APK reported
code 28; check your final compiled manifest and certificate on every release.

## Stockfish
The compact source distribution intentionally does not include the ~80 MB ARM64
Stockfish executable. The engine bridge and code are retained. Existing
engine-unavailable behavior needs device verification. To make the full
variant, obtain the matching engine and corresponding source/build inputs
through the project's documented upstream sources (see the preserved Stockfish
notice) and review redistribution requirements before distribution.
No complete external Stockfish source tree or external JBox2D artifact is
bundled here. This is the arcade application's source, not all transitive
dependency sources.

## Tests and status
Run `bash tests/run_non_geometry_jvm.sh sketchware` on Java 8+ with Python 3.
The JVM harness uses a compile-only Geometry shim that fails if invoked
and must not be put into the production project. Android compilation and
installation are separate from source verification.
Build 032 beta acceptance was reported by the owner.

## Licensing
Renzy Arcade's original application code is licensed under
**AGPL-3.0-or-later**. See `LICENSE` and `NOTICE.md`.
Preserve the original third-party license and attribution records in
`sketchware/data/files/assets/licenses/`. Third-party components and brand
assets retain their applicable terms; the code license does not relicense
them. Review `docs/LICENSING.md` before public binary redistribution.

KISSBNTM — Keep the code simple, not the capabilities.
