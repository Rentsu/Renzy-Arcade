# Native UI audit — December 21, 2026

Scope: current Sketchware Pro Java screens and decoded view metadata, nine existing themes,
game lobbies, shared controls, game reviews and canvas gameplay. Original artwork, saved
sessions, AI engines, game rules, and appearance palettes are retained.

## Method
- Renzy UI/UX Pro Max 1.0.0: real Python BM25 searches for touch targets, keyboard focus,
  responsive native layouts and text scaling. Android extension prioritized 48dp touch
  targets, descriptive names, flexible text, and current-window breakpoints.
- Ran the plugin's static Android audit on 25 checked-in drawable XML files and the
  Java source. No issues were returned; this is not a layout or accessibility pass.
  The Sketchware project stores editable layouts as view metadata, not generated XML.
  Reviewed decoded view metadata separately.
- Preserved the existing semantic theme contract in ArcadeTheme.java rather than
  creating a competing token palette or importing a new UI stack.

## Changes
| Area | Finding | Change |
|---|---|---|
| Shared controls and hub | Touch ripple without explicit keyboard focus outline; 44dp chips and section actions | Theme-based 2dp focus stroke; 48dp minimums |
| All lobbies | Unbounded cover/body on wide screens | 680dp body cap, 220dp cover cap, centered on current measured scroll width |
| Connect Four | Unavailable engine could still enter saved-session discard flow | Non-interactive unavailable mode cards before any resume/start-over path |
| Connect Four review | Orientation-only split, fixed-height controls, unlabeled arrow buttons | Width-aware split, scrollable content, flexible 48dp controls, named actions |
| Chess review | 44dp comparison buttons and 30dp timeline | 48dp touch areas |
| Board games | Canvas lacks keyboard move path; status not a live region | Arrow-key selection, Enter/Space to play, visible selection, polite status |
| Tower Defense | Fixed 44dp action rows and 46dp start action | Flexible minimum 48dp controls |
| Common modal choices | Focus/feedback inconsistent for generated controls | Shared focus/ripple style and explicit minimum size |

## Remaining runtime QA
- Build/import the SWB in Sketchware Pro; check the actual generated layout and
  Android compiler. Test 320–375dp phones, landscape, 600dp+ tablets, split screen,
  200% text size, display zoom, TalkBack, keyboard and all nine themes.
- Canvas games (especially Chess, Sudoku, Minesweeper, Solitaire, Rhythm, Geometry
  and Tower) still need per-cell/gesture accessibility and device verification.
  Keyboard support for Connect Four and Tic Tac Toe is not full TalkBack support.
- Static source assertions do not measure rendered contrast, target rectangles,
  app-frame latency or accessibility traversal. Existing Java theme contrast tests
  check semantic color pairs, not actual rendered screens.
