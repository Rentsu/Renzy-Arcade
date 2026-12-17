package com.renzy.arcade;
import android.content.Context;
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
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.widget.TextView;

final class ArcadeStyle {
    static final int BG = 0xff101318, PANEL = 0xff20242d, FG = 0xfff5f4f2, MUTED = 0xffafb1bc, ACCENT = 0xffb9f66c;
    static int dp(Context c, float n) {
        return Math.round(n*c.getResources().getDisplayMetrics().density);
    }
    static GradientDrawable panel(Context c, int start, int end, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] {
            start, end
        });
        d.setCornerRadius(dp(c, radius));
        d.setStroke(dp(c, 1), 0x20ffffff);
        return d;
    }
    static void clickable(View v, int start, int end, int radius) {
        Context c = v.getContext();
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x36ffffff), panel(c, start, end,
            radius), null));
        v.setClickable(true);
        v.setFocusable(true);
    }
    /** Restyle existing XML chrome without altering board canvas palettes or Sketchware IDs. */
    private static void colors(View page,int color,String... ids) {
        for(String id:ids) ((TextView)ArcadeLayouts.view(page,id)).setTextColor(color);
    }
    private static void surface(View page,String resource,String... ids) {
        int drawable=ArcadeLayouts.id(page.getContext(),"drawable",resource);
        for(String id:ids) ArcadeLayouts.view(page,id).setBackgroundResource(drawable);
    }
    private static void touchHeader(View page,String... ids) {
        for(String id:ids) {
            View v=ArcadeLayouts.view(page,id);
            v.getLayoutParams().height=dp(v.getContext(),48);
            v.requestLayout();
        }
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
        touchHeader(page,"puzzle_back","puzzle_new");
    }
    static void chessChrome(View page) {
        page.setBackgroundColor(BG);
        colors(page,FG,"chess_back","chess_title","chess_new","chess_black_player","chess_white_player",
                "chess_black_clock","chess_white_clock");
        surface(page,"gameui_button","chess_back","chess_new","chess_black_clock","chess_white_clock");
        surface(page,"gameui_panel","chess_black_row","chess_white_row");
        touchHeader(page,"chess_back","chess_new");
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
        w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS|WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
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
