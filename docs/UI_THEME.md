# Appearance system

The MagicPath-inspired native UI uses four semantic palettes, shared with the
portfolio and Renzy Arcade websites.

| Palette | Background | Surface | Text | Accent |
| --- | --- | --- | --- | --- |
| Arcade | #0D0F12 | #20242D | #F3F4F0 | #B8FF5C |
| Daylight | #F7F9F5 | #FFFFFF | #17221A | #35651E |
| Dapithaya | #201924 | #332536 | #FFF4E9 | #FFB477 |
| Lunar | #101C33 | #20304D | #F0F5FC | #A8D8FF |

The Android palette source is `ArcadeTheme.java`. The website counterpart is
`themes.css` in the Rentsu Pages repository. Both define the same 15 color roles.
Light mode uses separate primary button fill and text colors for contrast.

- Settings → Appearance previews all four themes and applies immediately.
- A local preference survives restart. Progress backups remain unchanged.
- The hub, navigation, records, lobbies, game controls and custom dialogs use
  shared UI colors. Platform alerts use appropriate native light/dark styling.
- Artwork, game boards, tile and piece themes, tower-class button artwork,
  and the Dapithaya milestone presentation retain their individual designs.
- No changes to version metadata, rules, dependencies, native libraries or
  the progress backup format.

## Device QA

- Switch through each theme, restart, and verify the saved selection.
- Test all tabs, grouped achievements, ten game lobbies, dialogs and Back.
- Check the progress backup and legacy password dialog in light and dark.
- Verify gameplay controls, fixed board colors, banners, keyboard and system bars.
- Check portrait, landscape and tablet layouts, with large system text.

Java-only theme contrast and preference tests run alongside the existing
non-Geometry regression suite. Full Android compilation and device testing
are required before merging this development branch.
