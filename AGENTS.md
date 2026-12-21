# AGENTS.md

## Project boundaries

- Maintain the ten-game offline Android arcade. Canonical Sketchware source lives in `sketchware/`; `readable_metadata/` is for inspection, not the source of truth.
- Keep Java/XML UI, gameplay rules, persistence and native engine integration separate. Prefer Java 7-compatible anonymous listeners and retain Sketchware IDs and AIDE compatibility.
- Keep existing saves, records, achievements and .rab backups compatible. Test pause/resume, stale callbacks, process recreation and corrupted imports when touching persistence.
- Prefer KISSBNTM; avoid unnecessary dependencies and speculative abstractions.

## Appearance

- Use Renzy UI/UX Pro Max when available. Maintain responsive phone/tablet layouts, accessible touch targets, shared semantic tokens and readable contrast.
- App theme and board theme are independent preferences. Board themes follow the app by default, with a compact horizontal selector for each. True OLED has a pure #000000 app background. Preserve intentional Chess and 2048 overrides and gameplay-significant colors.
- Do not hardcode a new board palette where shared `ArcadeTheme` / `GamePalette` tokens suffice. Verify light and dark palettes, review boards, dialogs and large text.

## Engines

- Connect Four AI uses the separate Rust RenzyConnectFourEngine through the pinned matching JNI wrapper; do not reintroduce Pons or a separate Java Connect Four AI.
- Keep Easy, Normal, Hard, Expert and Impossible. Easy and Normal must be genuinely accessible to casual players; preserve their reduced node budgets unless tuning with evidence. Impossible is bounded exact search, not a guaranteed win.
- Native Android builds target arm64-v8a; do not add ARMv7. Keep the native-free compact build functional, including local multiplayer/replay without the Rust library.
- Verify engine pin, ABI, JNI lifecycle, cancellation, ELF alignment, license and source provenance before publishing combined binaries. Do not alter or publish a release without separate authorization.

## Validation and delivery

- Read `docs/BUILD.md` and current CI workflows before changing packaging or engine integration. Use `tools/repack_swb.py` for SWB packaging.
- Run relevant JVM, persistence, palette, packaging and native integration regressions before delivery. Do not remove tests to obtain a passing CI result.
- Use established direct-to-main workflow when authorized; inspect current head, preserve unrelated changes, commit descriptively and inspect GitHub Actions after pushing.
- Link verified commits, runs and artifacts. Distinguish host/native tests and SWB packaging from actual Android installation, visual QA and signed APK release.
