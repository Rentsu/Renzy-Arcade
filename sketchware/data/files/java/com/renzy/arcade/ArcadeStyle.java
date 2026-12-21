package com.renzy.arcade;
import android.content.Context;
import android.content.SharedPreferences;
import android.app.Activity;
import android.os.Build;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.graphics.Insets;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.ViewGroup;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.util.TypedValue;
import android.text.TextUtils;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.widget.TextView;

final class ArcadeStyle {
    private static ArcadeTheme current = ArcadeTheme.ARCADE;
    private static String boardId = ArcadeTheme.FOLLOW;
    static int BG, PANEL, FG, MUTED, ACCENT, FILL, INK, BORDER, RAISED;
    static int SELECTED, TRACK, SUCCESS, WARNING, ERROR, RIPPLE;

    static {
        apply(ArcadeTheme.ARCADE);
    }

    static ArcadeTheme theme() {
        return current;
    }

    static void loadTheme(SharedPreferences prefs) {
        String id = null;
        try {
            id = prefs.getString(ArcadeTheme.KEY, null);
        } catch (ClassCastException ignored) {
            // Invalid legacy values fall back to the default palette.
        }
        apply(ArcadeTheme.fromId(id));
        boardId = ArcadeTheme.FOLLOW;
        try {
            String saved = prefs.getString(ArcadeTheme.BOARD_KEY, ArcadeTheme.FOLLOW);
            for (ArcadeTheme theme : ArcadeTheme.values()) {
                if (theme.id.equals(saved)) boardId = saved;
            }
        } catch (ClassCastException ignored) {
            // Invalid board preferences follow the app.
        }
    }

    static ArcadeTheme boardTheme() {
        return ArcadeTheme.resolveBoard(boardId, current);
    }

    static boolean boardFollowsApp() {
        return ArcadeTheme.FOLLOW.equals(boardId);
    }

    static void saveBoardTheme(SharedPreferences prefs, ArcadeTheme theme) {
        boardId = theme == null ? ArcadeTheme.FOLLOW : theme.id;
        prefs.edit().putString(ArcadeTheme.BOARD_KEY, boardId).apply();
    }

    static void saveTheme(SharedPreferences prefs, ArcadeTheme theme) {
        apply(theme);
        prefs.edit().putString(ArcadeTheme.KEY, theme.id).apply();
    }

    private static void apply(ArcadeTheme theme) {
        current = theme;
        BG = theme.bg;
        PANEL = theme.panel;
        FG = theme.text;
        MUTED = theme.muted;
        ACCENT = theme.accent;
        FILL = theme.fill;
        INK = theme.ink;
        BORDER = theme.border;
        RAISED = theme.raised;
        SELECTED = theme.selected;
        TRACK = theme.track;
        SUCCESS = theme.success;
        WARNING = theme.warning;
        ERROR = theme.error;
        RIPPLE = theme.light ? 0x240d0f12 : 0x36ffffff;
    }

    // Map legacy UI resources, not game-board or illustration colors.
    private static int surfaceColor(int color) {
        switch (color) {
            case 0xff101318:
            case 0xfff8f0e1:
            case 0xff151d29:
                return BG;
            case 0xff20242d:
            case 0xff212b39:
                return PANEL;
            case 0xff293849:
            case 0xff30313a:
            case 0xff1b2220:
                return RAISED;
            case 0xff26362a:
            case 0xff243226:
            case 0xff243b4e:
                return SELECTED;
            case 0xff43454d:
            case 0xff313a34:
                return TRACK;
            case 0xffb9f66c:
            case 0xff78c6e6:
                return FILL;
            default:
                return color;
        }
    }

    private static int textColor(int color) {
        switch (color) {
            case 0xfff5f4f2:
            case 0xffe8edf5:
            case 0xffe9f2f8:
            case 0xfff0eee9:
                return FG;
            case 0xffafb1bc:
            case 0xffa5b8c8:
            case 0xffc1d6e5:
            case 0xff8492a6:
                return MUTED;
            case 0xffb9f66c:
            case 0xff78c6e6:
                return ACCENT;
            case 0xff101318:
                return INK;
            default:
                return color;
        }
    }

    private static void recolor(Context context, Drawable drawable) {
        if (drawable instanceof GradientDrawable) {
            GradientDrawable shape = (GradientDrawable) drawable;
            ColorStateList colors = shape.getColor();
            if (colors == null) return;
            int old = colors.getDefaultColor(), next = surfaceColor(old);
            if (old != next || old == 0xff20242d) {
                shape.setColor(next);
                if (old != 0xff101318 && old != 0xff151d29) {
                    int border = next == FILL ? FILL : next == TRACK ? TRACK : BORDER;
                    shape.setStroke(dp(context, 1), border);
                }
            }
        } else if (drawable instanceof ColorDrawable) {
            ColorDrawable solid = (ColorDrawable) drawable;
            solid.setColor(surfaceColor(solid.getColor()));
        } else if (drawable instanceof LayerDrawable) {
            LayerDrawable layers = (LayerDrawable) drawable;
            if (drawable instanceof RippleDrawable) {
                ((RippleDrawable) drawable).setColor(ColorStateList.valueOf(RIPPLE));
            }
            for (int i = 0; i < layers.getNumberOfLayers(); i++) {
                recolor(context, layers.getDrawable(i));
            }
        }
    }

    static void background(View view, String resource) {
        Context c = view.getContext();
        view.setBackgroundResource(ArcadeLayouts.id(c, "drawable", resource));
        recolor(c, view.getBackground().mutate());
    }

    static void themeInflated(View view) {
        Drawable background = view.getBackground();
        if (background != null) recolor(view.getContext(), background.mutate());
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            text.setTextColor(textColor(text.getCurrentTextColor()));
            text.setHintTextColor(textColor(text.getCurrentHintTextColor()));
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                themeInflated(group.getChildAt(i));
            }
        }
    }

    static int dialogTheme() {
        return current.light ? android.R.style.Theme_Material_Light_Dialog_Alert
            : android.R.style.Theme_Material_Dialog_Alert;
    }

    static void applyBars(Activity activity) {
        View decor = activity.getWindow().getDecorView();
        int light = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        int flags = decor.getSystemUiVisibility() & ~light;
        decor.setSystemUiVisibility(current.light ? flags | light : flags);
    }
    static int dp(Context c, float n) {
        return Math.round(n*c.getResources().getDisplayMetrics().density);
    }
    static GradientDrawable panel(Context c, int start, int end, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] {
            start, end
        });
        d.setCornerRadius(dp(c, radius));
        d.setStroke(dp(c, 1), BORDER);
        return d;
    }
    static void clickable(View v, int start, int end, int radius) {
        Context c = v.getContext();
        v.setBackground(interactiveBackground(c, start, end, BORDER, radius));
        v.setClickable(true);
        v.setFocusable(true);
    }
    /** Explicit keyboard focus outline; touch feedback remains a ripple. */
    static Drawable interactiveBackground(Context c, int start, int end, int border, int radius) {
        GradientDrawable normal = panel(c, start, end, radius);
        normal.setStroke(dp(c, 1), border);
        GradientDrawable focused = panel(c, start, end, radius);
        int outline = start == FILL || start == ACCENT ? INK : ACCENT;
        focused.setStroke(dp(c, 2), outline);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{}, normal);
        return new RippleDrawable(ColorStateList.valueOf(RIPPLE), states, null);
    }

    /** Icons occupy a 48dp touch target, independent of text font metrics. */
    static void headerIcon(TextView view, int kind, String label) {
        int size = dp(view.getContext(), 24);
        Drawable old = view.getForeground();
        if (old instanceof GameHeaderIcon
                && ((GameHeaderIcon) old).matches(kind, FG, size)) return;
        view.setText("");
        view.setCompoundDrawables(null, null, null, null);
        view.setPadding(0, 0, 0, 0);
        view.setGravity(Gravity.CENTER);
        view.setForegroundGravity(Gravity.CENTER);
        view.setForeground(new GameHeaderIcon(kind, FG, size));
        view.setContentDescription(label);
        ViewGroup.LayoutParams params = view.getLayoutParams();
        params.width = dp(view.getContext(), 48);
        params.height = dp(view.getContext(), 48);
        view.setLayoutParams(params);
        clickable(view, PANEL, PANEL, 12);
        balanceHeader(view);
    }

    /** Equalize the free space around the weighted title without adding views. */
    private static void balanceHeader(TextView control) {
        if (!(control.getParent() instanceof LinearLayout)) return;
        LinearLayout header = (LinearLayout) control.getParent();
        if (header.getOrientation() != LinearLayout.HORIZONTAL) return;
        TextView title = null;
        int left = 0, right = 0;
        for (int i = 0; i < header.getChildCount(); i++) {
            View child = header.getChildAt(i);
            if (child.getVisibility() == View.GONE) continue;
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) child.getLayoutParams();
            if (params.width == 0 && params.weight > 0 && child instanceof TextView) {
                title = (TextView) child;
                continue;
            }
            if (params.width < 0) return;
            int width = params.width + params.leftMargin + params.rightMargin;
            if (title == null) left += width;
            else right += width;
        }
        if (title == null) return;
        title.setGravity(Gravity.CENTER);
        title.setPadding(Math.max(0, right - left), title.getPaddingTop(),
            Math.max(0, left - right), title.getPaddingBottom());
        if (Build.VERSION.SDK_INT >= 26) {
            int maxSp = Math.max(18, Math.round(title.getTextSize()
                / title.getResources().getDisplayMetrics().scaledDensity));
            title.setMaxLines(1);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setAutoSizeTextTypeUniformWithConfiguration(12, maxSp, 1,
                TypedValue.COMPLEX_UNIT_SP);
        }
    }

    static void boardHost(View host) {
        // Only the canvas paints the board. Extra space is plain screen background.
        host.setBackgroundColor(Color.TRANSPARENT);
        host.setPadding(0, 0, 0, 0);
    }

    /** Restyle existing XML chrome without changing Sketchware IDs. */
    private static void colors(View page,int color,String... ids) {
        for(String id:ids) ((TextView)ArcadeLayouts.view(page,id)).setTextColor(color);
    }
    private static void surface(View page,String resource,String... ids) {
        for (String id : ids) background(ArcadeLayouts.view(page, id), resource);
    }
    static void puzzleChrome(View page) {
        page.setBackgroundColor(BG);
        colors(page,FG,"puzzle_back","puzzle_title","puzzle_new","puzzle_best_value","puzzle_left","puzzle_up",
                "puzzle_down","puzzle_right","puzzle_theme","puzzle_rules");
        colors(page,MUTED,"puzzle_score_label","puzzle_best_label","puzzle_status");
        colors(page,ACCENT,"puzzle_score_value","puzzle_gain","puzzle_mode","puzzle_goal");
        surface(page,"gameui_button","puzzle_back","puzzle_new","puzzle_left","puzzle_up","puzzle_down","puzzle_right",
                "puzzle_theme","puzzle_rules");
        surface(page,"gameui_panel","puzzle_score","puzzle_best");
        surface(page,"gameui_active","puzzle_mode");
        headerIcon((TextView) ArcadeLayouts.view(page, "puzzle_back"),
            GameHeaderIcon.BACK, "Back");
        headerIcon((TextView) ArcadeLayouts.view(page, "puzzle_new"),
            GameHeaderIcon.SETTINGS, "Settings");
    }
    static void chessChrome(View page) {
        page.setBackgroundColor(BG);
        ArcadeLayouts.view(page, "chess_root").setBackgroundColor(BG);
        colors(page,FG,"chess_back","chess_title","chess_new","chess_black_player","chess_white_player",
                "chess_black_clock","chess_white_clock");
        surface(page,"gameui_button","chess_back","chess_new","chess_black_clock","chess_white_clock");
        surface(page,"gameui_panel","chess_black_row","chess_white_row");
        headerIcon((TextView) ArcadeLayouts.view(page, "chess_back"),
            GameHeaderIcon.BACK, "Back");
        headerIcon((TextView) ArcadeLayouts.view(page, "chess_new"),
            GameHeaderIcon.SETTINGS, "Settings");
        ArcadeLayouts.view(page, "chess_black_avatar").setBackgroundColor(RAISED);
        ArcadeLayouts.view(page, "chess_white_avatar").setBackgroundColor(RAISED);
    }
    static void chessSettingsChrome(View page) {
        page.setBackgroundColor(BG);
        colors(page,FG,"chess_settings_title","chess_settings_new","chess_status","chess_last_move","chess_material",
                "chess_history_title","chess_history","chess_appearance_title","chess_theme","chess_piece_theme",
                "chess_rules","chess_settings_close");
        colors(page,MUTED,"chess_history_hint");
        colors(page,ACCENT,"chess_mode");
        surface(page,"gameui_button","chess_settings_new","chess_theme","chess_piece_theme","chess_rules",
                "chess_settings_close");
        surface(page,"gameui_panel","chess_state","chess_last_move","chess_material","chess_history_panel");
    }
    static void enter(View v) {
        v.animate().cancel();
        if (!android.animation.ValueAnimator.areAnimatorsEnabled()) {
            v.setAlpha(1f);
            v.setTranslationY(0f);
            return;
        }
        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 8));
        v.animate().alpha(1f).translationY(0f).setStartDelay(0).setDuration(160).start();
    }
    static void pulse(View v) {
        v.animate().cancel();
        v.setScaleX(1f);
        v.setScaleY(1f);
        if (!android.animation.ValueAnimator.areAnimatorsEnabled()) return;
        v.setScaleX(1.04f);
        v.setScaleY(1.04f);
        v.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(160).start();
    }
    static void text(TextView t, boolean bold) {
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD:Typeface.NORMAL));
    }
    /** Draw the screen behind transparent system bars; interactive content stays inset. */
    static void installEdgeToEdge(Activity a, final View root) {
        if (a.getActionBar() != null) a.getActionBar().hide();
        Window w = a.getWindow();
        w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
            | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            |View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        if (Build.VERSION.SDK_INT >= 29) {
            w.setStatusBarContrastEnforced(false);
            w.setNavigationBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams p = w.getAttributes();
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(p);
        }
        applyBars(a);
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(false);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                applyPadding(v, in);
                return in;
            }
        });
        screenPadding(root);
        root.requestApplyInsets();
    }
    static void screenPadding(View root) {
        applyPadding(root, root.getRootWindowInsets());
    }
    private static void applyPadding(View root, WindowInsets in) {
        int l = 0, t = 0, r = 0, b = 0;
        if (in != null) {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets s = in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                l = s.left;
                t = s.top;
                r = s.right;
                b = s.bottom;
            } else {
                l = in.getSystemWindowInsetLeft();
                t = in.getSystemWindowInsetTop();
                r = in.getSystemWindowInsetRight();
                b = in.getSystemWindowInsetBottom();
            }
        }
        Context c = root.getContext();
        int chessId = c.getResources().getIdentifier("chess_root", "id", c.getPackageName());
        boolean chess = chessId != 0 && root.findViewById(chessId) != null;
        boolean gameplay = chess;
        for (String name : new String[]{"puzzle_root", "line_root", "sudoku_root", "solitaire_root", "rush_root",
                "rhythm_root", "tower_root"}) {
            int id = c.getResources().getIdentifier(name, "id", c.getPackageName());
            if (id != 0 && root.findViewById(id) != null) {
                gameplay = true;
                break;
            }
        }
        int horizontal = chess ? 0 : dp(c, gameplay ? 4 : 16);
        int vertical = dp(c, gameplay ? 4 : 8);
        root.setPadding(l+horizontal, t+vertical, r+horizontal, b+vertical);
    }
    private ArcadeStyle() {
    }
}
