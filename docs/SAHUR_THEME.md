# Sahur theme and near-miss cue

Unreleased source update — 2026-12-22. No version bump or APK publication.

## Changes
- Add an eleventh palette (Sahur) to the existing theme selector. App wallpaper is
  independent of board appearance; cards and gameplay colors stay readable.
- Load the optional portrait wallpaper only when Sahur is selected, preserving
  aspect ratio, sampling large images and using a 75% black overlay.
- Add a general-audio-dependent Almost toggle. A loss must be within the final
  10% of a valid, unmet numeric target. Equality is not a new near miss.
- Use the existing result dialog and media player; no new dependencies.
- Support 2048 score/move goals, Geometry Rush progress, Rhythm Rush
  score/combo/clear accuracy, Tower Defense score/waves, and unfinished
  Minesweeper achievement progress. Practice runs are excluded.
- Chess and other board-game losses have no reliable percentage; no cue.
- No Tol sound yet. No achievement, engine, or save format changes.

## Private asset setup
This source update deliberately does not redistribute third-party media.
Use your own or appropriately licensed image and audio:
1. Import a portrait PNG as a drawable named `arcade_sahur` in Sketchware Pro
   (Android Studio equivalent: `res/drawable-nodpi/arcade_sahur.png`).
2. Import an MP3 as a raw sound named `arcade_almost`
   (Android Studio equivalent: `res/raw/arcade_almost.mp3`).
3. Rebuild the existing project. The resources are looked up by name;
   without them, Sahur uses the solid palette and ordinary result audio.
4. Choose Settings > Appearance > Sahur. Toggle Almost in Settings > Audio.
5. Verify portrait and landscape on a phone and tablet before publishing.
   Do not redistribute the media without appropriate permission.

## Checks
- Local JVM regression suite passed, with the pre-existing Geometry test shim.
- 28 new near-miss assertions and 338 theme assertions passed, including
  worst-case wallpaper scrim contrast.
- Static Java 7 UI audit scanned 70 files and reported no findings.
- No Android SDK or installed APK verification in this environment;
  device rendering, audio timing, and resource import remain to be tested.

## Maturity
Needs Improvement (device QA pending). No further features until visual and
audio behavior are verified. Source update only; not a new signed APK release.
