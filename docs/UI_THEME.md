# MagicPath UI candidate

Native Android adaptation of the Renzy Arcade interactive mobile prototype
(selected design revision 484158396354928640). This is a separate UI candidate,
not a published release. The original Sketchware tab event blocks remain
functional; the native hub renders the replacement screens and routes all game
actions through the existing lobbies.

| Token | Value |
| --- | --- |
| Background | #101318 |
| Surface | #20242D |
| Text | #F5F4F2 |
| Muted | #AFB1BC |
| Accent | #B9F66C |
| Border | #35404A |
| Selected | #26362A |

- Fixed native header and labeled bottom navigation.
- Live XP, saved-session entry, daily challenges and adaptive catalogue Home.
- Searchable ten-game grid with category chips; two phone columns, three/four
  wider-screen columns. FIT_CENTER retains banner artwork and title edges.
- Session summary, real history cards, expandable lifetime records.
- Profile, grouped achievements, daily challenges, settings and real backup actions.
- 2048 and Chess surrounding controls match the shared charcoal/lime theme;
  game-specific boards, art, piece/tile themes and rule/state classes are preserved.
- Settings expose actual existing preferences rather than the prototype's
  simulated toggles. Per-session XP and the prototype's sample history values
  are not invented because the production history model does not store them.

## Device QA before release

- Build in Sketchware Pro; install using the existing signing key.
- Test navigation and Back from each tab, subpage, and every game lobby.
- Test portrait/landscape, keyboard search, narrow phone and tablet grids.
- Verify all ten lobby titles and uncropped artwork, including Tower Defense.
- Compare XP, achievements, old records, and .rab import/export before/after.
- Verify light/dark tile themes and Chess boards still work, including native-free
  Classic AI and the saved Stockfish match safeguards.
- Check actual game board sizing, rotation, lifecycle, accessibility text scale,
  and contrast on a physical device before merging.

The candidate does not change version metadata, storage formats, game rules
or dependencies. Full Android compilation/device testing remains pending.
