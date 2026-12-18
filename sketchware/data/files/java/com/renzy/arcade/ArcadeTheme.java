package com.renzy.arcade;

/** Shared semantic appearance palette. Game canvas colors remain independent. */
enum ArcadeTheme {
    ARCADE("arcade", "Arcade", "Charcoal & lime",
        0xff0d0f12, 0xff20242d, 0xfff3f4f0, 0xffaeb6bf, 0xffb8ff5c,
        0xffb8ff5c, 0xff10150d, 0xffffc44d, 0xff35404a, 0xff2b3139,
        0xff26362a, 0xff3d464b, 0xffb8ff5c, 0xffffc44d, 0xffff9292,
        false),
    DAYLIGHT("daylight", "Daylight", "Paper & green",
        0xfff7f9f5, 0xffffffff, 0xff17221a, 0xff536259, 0xff35651e,
        0xffb8ef65, 0xff16280d, 0xffb8ef65, 0xffd5e0d1, 0xffedf2e9,
        0xffe2f0d8, 0xffd1dbcb, 0xff35651e, 0xff8a5100, 0xffa52b32,
        true),
    DAPITHAYA("dapithaya", "Dapithaya", "Twilight & amber",
        0xff201924, 0xff332536, 0xfffff4e9, 0xffccb9c9, 0xffffb477,
        0xffffb477, 0xff201924, 0xffd3a7ff, 0xff64475e, 0xff422f44,
        0xff513848, 0xff62465e, 0xffa6e8ab, 0xffffc479, 0xffff9ead,
        false),
    LUNAR("lunar", "Lunar", "Midnight & sky",
        0xff101c33, 0xff20304d, 0xfff0f5fc, 0xffb5c9e4, 0xffa8d8ff,
        0xffa8d8ff, 0xff101c33, 0xfffff4d6, 0xff3b5275, 0xff283b59,
        0xff324d70, 0xff405676, 0xffa6e8ab, 0xffffd18a, 0xffffb0b9,
        false);

    static final String KEY = "appearance_theme";
    final String id, label, description;
    final int bg;
    final int panel;
    final int text;
    final int muted;
    final int accent;
    final int fill;
    final int ink;
    final int secondary;
    final int border;
    final int raised;
    final int selected;
    final int track;
    final int success;
    final int warning;
    final int error;
    final boolean light;

    ArcadeTheme(String id, String label, String description,
        int bg, int panel, int text, int muted, int accent,
        int fill, int ink, int secondary, int border, int raised,
        int selected, int track, int success, int warning, int error,
        boolean light) {
        this.id = id;
        this.label = label;
        this.description = description;
        this.bg = bg;
        this.panel = panel;
        this.text = text;
        this.muted = muted;
        this.accent = accent;
        this.fill = fill;
        this.ink = ink;
        this.secondary = secondary;
        this.border = border;
        this.raised = raised;
        this.selected = selected;
        this.track = track;
        this.success = success;
        this.warning = warning;
        this.error = error;
        this.light = light;
    }

    static ArcadeTheme fromId(String id) {
        for (ArcadeTheme theme : values()) {
            if (theme.id.equals(id)) return theme;
        }
        return ARCADE;
    }
}
