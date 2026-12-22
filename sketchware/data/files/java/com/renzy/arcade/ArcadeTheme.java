package com.renzy.arcade;

/** Shared semantic palette for app chrome and customizable game boards. */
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
        false),
    CYBER("cyber", "Cyber", "Neon purple & cyan",
        0xff0d0a1f, 0xff1b1535, 0xfff6f0ff, 0xffc4b8e4, 0xffc084fc,
        0xffa855f7, 0xff0d0a1f, 0xff22d3ee, 0xff423760, 0xff251d43,
        0xff342653, 0xff514269, 0xffa7f3d0, 0xffffd166, 0xffffb1c5,
        false),
    HORIZON("horizon", "Horizon", "Sunset orange & navy",
        0xff0b1220, 0xff17243a, 0xfffff4e7, 0xffb9c6d8, 0xffff9b52,
        0xffff7a1a, 0xff0b1220, 0xffffd166, 0xff34465f, 0xff20304a,
        0xff392e35, 0xff455771, 0xffa7f3d0, 0xffffd166, 0xffffb0b9,
        false),
    CRIMSON("crimson", "Crimson", "Cream & red",
        0xfffaf4e8, 0xfffffbf3, 0xff1c1c1c, 0xff62554f, 0xffa41f30,
        0xffe63946, 0xff000000, 0xff1c1c1c, 0xffe4cfc4, 0xfff2e7d9,
        0xfff5dfd7, 0xffe0c9bb, 0xff28643f, 0xff875300, 0xffa41f30,
        true),
    VOLT("volt", "Volt", "Electric blue & white",
        0xff080f1f, 0xff15233b, 0xffe0f2fe, 0xffb4c7dd, 0xff85b7ff,
        0xff3b82f6, 0xff080f1f, 0xffe0f2fe, 0xff354968, 0xff1d304b,
        0xff263d60, 0xff3d5577, 0xffa7f3d0, 0xffffd166, 0xffffb0b9,
        false),
    PULSE("pulse", "Pulse", "Hot pink & dark gray",
        0xff141218, 0xff26212c, 0xfffff2f7, 0xffd1c0cb, 0xffff80ab,
        0xffff3d81, 0xff141218, 0xffffe14d, 0xff4f3c4b, 0xff332b38,
        0xff472c42, 0xff61445a, 0xffa7f3d0, 0xffffe14d, 0xffffb8bf,
        false),
    SAHUR("sahur", "Sahur", "Wood & amber",
        0xff21170f, 0xff342418, 0xfffff1dc, 0xffe4cdb6, 0xffffc77d,
        0xffffc77d, 0xff21170f, 0xffffdb9c, 0xff725038, 0xff402c1d,
        0xff4c321f, 0xff725038, 0xffb6efb0, 0xffffd18a, 0xffffb7b7,
        false),
    OLED("oled", "True OLED", "Pure black & lime",
        0xff000000, 0xff0c0c0c, 0xfff5f5f5, 0xffb8b8b8, 0xffb8ff5c,
        0xffb8ff5c, 0xff10150d, 0xffe3e3e3, 0xff383838, 0xff181818,
        0xff242d19, 0xff383838, 0xffb8ff5c, 0xffffc44d, 0xffff9292,
        false);

    static final String BOARD_KEY = "appearance_board_theme";
    static final String FOLLOW = "follow";

    static ArcadeTheme resolveBoard(String id, ArcadeTheme app) {
        for (ArcadeTheme theme : values()) {
            if (theme.id.equals(id)) return theme;
        }
        return app;
    }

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
