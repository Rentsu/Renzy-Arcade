# Appearance system

The native Android UI uses eleven semantic palettes. The original nine are
shared with the portfolio and Renzy Arcade websites; OLED and Sahur are
Android palettes.

| Palette | Background | Surface | Text | Accent |
| --- | --- | --- | --- | --- |
| Arcade | #0D0F12 | #20242D | #F3F4F0 | #B8FF5C |
| Daylight | #F7F9F5 | #FFFFFF | #17221A | #35651E |
| Dapithaya | #201924 | #332536 | #FFF4E9 | #FFB477 |
| Lunar | #101C33 | #20304D | #F0F5FC | #A8D8FF |
| Cyber | #0D0A1F | #1B1535 | #F6F0FF | #C084FC |
| Horizon | #0B1220 | #17243A | #FFF4E7 | #FF9B52 |
| Crimson | #FAF4E8 | #FFFBF3 | #1C1C1C | #A41F30 |
| Volt | #080F1F | #15233B | #E0F2FE | #85B7FF |
| Pulse | #141218 | #26212C | #FFF2F7 | #FF80AB |
| Sahur | #21170F | #342418 | #FFF1DC | #FFC77D |
| True OLED | #000000 | #0C0C0C | #F5F5F5 | #B8FF5C |

The Android palette source is `ArcadeTheme.java`. The website counterpart is
`themes.css` in the Rentsu Pages repository. Both use semantic color roles.
Primary fills retain the exact brand colors. Text accents and button ink use
contrast-safe shades. Dark themes use the secondary color for progress bars.

| Palette | Primary fill | Secondary |
| --- | --- | --- |
| Cyber | #A855F7 | #22D3EE |
| Horizon | #FF7A1A | #FFD166 |
| Crimson | #E63946 | #1C1C1C |
| Volt | #3B82F6 | #E0F2FE |
| Pulse | #FF3D81 | #FFE14D |

- Settings → Appearance previews all eleven themes and applies immediately.
- Sahur can use an optional local wallpaper; see [resource setup](SAHUR_THEME.md).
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
non-Geometry regression suite. The owner built and installed the ARM64 release APK and supplied screenshots.
Full independent Android runtime testing remains outside this harness.
