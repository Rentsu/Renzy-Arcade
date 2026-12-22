package com.renzy.arcade;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.Editable;

/** Native rendering of the MagicPath shell. Generated Sketchware IDs and listeners remain intact. */
final class ArcadeHubUi {
    interface Select {
        void choose(int item);
    }
    private static final String[] TABS={"Home","Games","Records","Profile"};
    private static final String[] NAV={"home","games","records","profile"};
    private final Activity activity;
    final ScrollView scroll;
    final LinearLayout body;
    private final LinearLayout header, nav;
    private final View[] oldNav=new View[4];
    private final LinearLayout[] tabViews=new LinearLayout[4];
    private final ImageView[] tabImages=new ImageView[4];
    private final TextView[] tabLabels=new TextView[4];
    private final TextView title, headerButton, backButton;
    private final ImageView logo;
    private View.OnClickListener rightAction;
    private LinearLayout catalogResults;
    private TextView catalogCount;
    private String category="All";

    private final LinearLayout shell;

    ArcadeHubUi(Activity a, LinearLayout shell, View.OnClickListener settingsAction) {
        activity=a;
        this.shell = shell;
        scroll=ArcadeLayouts.view(shell,"home_scroll");
        LinearLayout original=ArcadeLayouts.view(shell,"home_body");
        // Keep all generated views attached under a non-visible parent. Existing
        // MainActivity blocks still update their named views and callbacks.
        LinearLayout legacy=column();
        while (original.getChildCount()>0) {
            View child=original.getChildAt(0);
            original.removeViewAt(0);
            legacy.addView(child);
        }
        original.addView(legacy,new LinearLayout.LayoutParams(-1,-2));
        legacy.setVisibility(View.GONE);
        body=column();
        body.setFocusableInTouchMode(true);
        original.addView(body,new LinearLayout.LayoutParams(-1,-2));
        body.setPadding(0,dp(3),0,dp(12));
        scroll.setFillViewport(true);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setVerticalScrollBarEnabled(false);
        View oldBar=ArcadeLayouts.view(shell,"home_nav");
        oldBar.setVisibility(View.GONE);
        for(int i=0;i<4;i++)oldNav[i]=ArcadeLayouts.view(shell,"nav_"+NAV[i]);

        header=row();
        header.setMinimumHeight(dp(64));
        backButton = text("‹", 28, ArcadeStyle.FG, true);
        backButton.setGravity(Gravity.CENTER);
        styleClick(backButton, ArcadeStyle.PANEL, ArcadeStyle.BORDER, 14);
        backButton.setContentDescription("Back");
        backButton.setVisibility(View.GONE);
        backButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (rightAction != null)rightAction.onClick(v);
            }
        });
        header.addView(backButton,new LinearLayout.LayoutParams(dp(48),dp(48)));
        logo=new ImageView(a);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int icon=a.getApplicationInfo().icon;
        if(icon!=0)logo.setImageResource(icon);
        header.addView(logo,new LinearLayout.LayoutParams(dp(40),dp(40)));
        title=text("Renzy Arcade",23,ArcadeStyle.FG,true);
        LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1);
        tp.leftMargin = dp(10);
        tp.rightMargin = dp(8);
        header.addView(title, tp);
        headerButton=text("⚙",24,ArcadeStyle.FG,true);
        headerButton.setGravity(Gravity.CENTER);
        styleClick(headerButton,ArcadeStyle.PANEL,ArcadeStyle.BORDER,14);
        header.addView(headerButton,new LinearLayout.LayoutParams(dp(48),dp(48)));
        rightAction=settingsAction;
        headerButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (rightAction != null)rightAction.onClick(v);
            }
        });
        shell.addView(header,0,new LinearLayout.LayoutParams(-1,-2));

        nav=row();
        nav.setPadding(0,dp(6),0,dp(4));
        nav.setBackground(shape(ArcadeStyle.BG,ArcadeStyle.BORDER,16));
        for(int i=0;i<4;i++){
            final int tab=i;
            LinearLayout item = column();
            item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(dp(58));
            item.setPadding(dp(2), dp(5), dp(2), dp(5));
            ImageView image=new ImageView(a);
            image.setImageResource(ArcadeLayouts.id(a,"drawable","arcade_nav_"+NAV[i]));
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            item.addView(image,new LinearLayout.LayoutParams(dp(23),dp(23)));
            TextView label = text(TABS[i], 11, ArcadeStyle.MUTED, true);
            label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.topMargin = dp(3);
            item.addView(label, lp);
            item.setContentDescription(TABS[i]);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            item.setFocusable(true);
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    oldNav[tab].performClick();
                }
            });
            LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(0,-2,1);
            ip.setMargins(dp(2), 0, dp(2), 0);
            nav.addView(item, ip);
            tabViews[i] = item;
            tabImages[i] = image;
            tabLabels[i] = label;
        }
        shell.addView(nav,new LinearLayout.LayoutParams(-1,-2));
        refreshTheme();
    }

    void refreshTheme() {
        boolean wallpaper = SahurWallpaper.apply(shell);
        header.setBackgroundColor(ArcadeStyle.BG);
        scroll.setBackgroundColor(wallpaper ? Color.TRANSPARENT : ArcadeStyle.BG);
        title.setTextColor(ArcadeStyle.FG);
        backButton.setTextColor(ArcadeStyle.FG);
        headerButton.setTextColor(ArcadeStyle.FG);
        styleClick(backButton, ArcadeStyle.PANEL, ArcadeStyle.BORDER, 14);
        styleClick(headerButton, ArcadeStyle.PANEL, ArcadeStyle.BORDER, 14);
        nav.setBackground(shape(ArcadeStyle.BG, ArcadeStyle.BORDER, 16));
        for (int i = 0; i < 4; i++) {
            boolean active = tabViews[i].isSelected();
            int color = active ? ArcadeStyle.ACCENT : ArcadeStyle.MUTED;
            styleClick(tabViews[i], active ? ArcadeStyle.SELECTED : ArcadeStyle.BG,
                Color.TRANSPARENT, 14);
            tabLabels[i].setTextColor(color);
            tabImages[i].setColorFilter(color);
        }
    }

    void themeStrip(LinearLayout body, final boolean boards, final Select select) {
        body.addView(text(boards ? "Board theme" : "App theme", 18, ArcadeStyle.FG, true));
        gap(body, 6);
        final HorizontalScrollView strip = new HorizontalScrollView(activity);
        strip.setHorizontalScrollBarEnabled(true);
        strip.setFillViewport(false);
        LinearLayout items = row();
        strip.addView(items, new HorizontalScrollView.LayoutParams(-2, -2));
        ArcadeTheme[] themes = ArcadeTheme.values();
        View selected = null;
        for (int i = 0; i < themes.length + (boards ? 1 : 0); i++) {
            final int index = i;
            boolean follow = boards && i == 0;
            ArcadeTheme theme = follow ? ArcadeStyle.theme() : themes[boards ? i - 1 : i];
            boolean active = boards
                ? (follow ? ArcadeStyle.boardFollowsApp()
                    : !ArcadeStyle.boardFollowsApp() && theme == ArcadeStyle.boardTheme())
                : theme == ArcadeStyle.theme();
            LinearLayout card = column();
            card.setPadding(dp(10), dp(10), dp(10), dp(10));
            card.setMinimumHeight(dp(80));
            card.setSelected(active);
            styleClick(card, active ? ArcadeStyle.SELECTED : ArcadeStyle.PANEL,
                active ? ArcadeStyle.ACCENT : ArcadeStyle.BORDER, 12);
            LinearLayout samples = row();
            for (int color : new int[]{theme.bg, theme.raised, theme.accent}) {
                View sample = new View(activity);
                sample.setBackground(shape(color, ArcadeStyle.BORDER, 5));
                LinearLayout.LayoutParams swatch = new LinearLayout.LayoutParams(0, dp(22), 1);
                swatch.rightMargin = dp(3);
                samples.addView(sample, swatch);
            }
            card.addView(samples);
            gap(card, 6);
            String label = follow ? "Follow app" : theme.label;
            card.addView(text((active ? "✓ " : "") + label, 13, ArcadeStyle.FG, true));
            card.setContentDescription(label + (follow ? "" : ", " + theme.description)
                + (active ? ", selected" : ""));
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { select.choose(index); }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(122), -2);
            params.rightMargin = dp(8);
            items.addView(card, params);
            if (active) selected = card;
        }
        add(body, strip, 14);
        final View activeCard = selected;
        if (activeCard != null) strip.post(new Runnable() {
            public void run() { strip.scrollTo(activeCard.getLeft(), 0); }
        });
    }

    int dp(float n) {
        return ArcadeStyle.dp(activity, n);
    }
    int widthDp(){
        int measured=scroll.getWidth();
        return measured>0?Math.round(measured/activity.getResources().getDisplayMetrics().density)
            : Math.max(0,activity.getResources().getConfiguration().screenWidthDp-32);
    }
    LinearLayout column() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    LinearLayout row() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    TextView text(String value,int size,int color,boolean bold){
        TextView t = new TextView(activity);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        ArcadeStyle.text(t, bold);
        t.setIncludeFontPadding(false);
        return t;
    }
    GradientDrawable shape(int fill,int border,int radius){
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        if (border != Color.TRANSPARENT)d.setStroke(dp(1), border);
        return d;
    }
    void styleClick(View v,int fill,int border,int radius){
        v.setBackground(ArcadeStyle.interactiveBackground(activity, fill, fill, border, radius));
        v.setFocusable(true);
        v.setClickable(true);
    }
    void gap(LinearLayout parent, int height) {
        parent.addView(new View(activity), new LinearLayout.LayoutParams(1, dp(height)));
    }
    void add(LinearLayout parent,View child,int bottom){
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(bottom);
        parent.addView(child, lp);
    }
    LinearLayout card() {
        LinearLayout l = column();
        l.setBackground(shape(ArcadeStyle.PANEL, ArcadeStyle.BORDER, 16));
        l.setPadding(dp(14), dp(14), dp(14), dp(14));
        return l;
    }
    void tab(int index,View.OnClickListener settings){
        hideKeyboard();
        title.setText(index==0?"Renzy Arcade":TABS[index]);
        backButton.setVisibility(View.GONE);
        headerButton.setVisibility(View.VISIBLE);
        logo.setVisibility(index==0?View.VISIBLE:View.GONE);
        headerButton.setText("⚙");
        headerButton.setContentDescription("Settings");
        rightAction = settings;
        nav.setVisibility(View.VISIBLE);
        for(int i=0;i<4;i++){
            boolean active=i==index;
            tabViews[i].setSelected(active);
            styleClick(tabViews[i],active?ArcadeStyle.SELECTED:ArcadeStyle.BG,Color.TRANSPARENT,14);
            tabLabels[i].setTextColor(active?ArcadeStyle.ACCENT:ArcadeStyle.MUTED);
            tabImages[i].setColorFilter(active?ArcadeStyle.ACCENT:ArcadeStyle.MUTED);
        }
        scroll.scrollTo(0,0);
    }
    void subpage(String name,View.OnClickListener back){
        hideKeyboard();
        title.setText(name);
        logo.setVisibility(View.GONE);
        backButton.setVisibility(View.VISIBLE);
        headerButton.setVisibility(View.GONE);
        rightAction = back;
        nav.setVisibility(View.GONE);
        scroll.scrollTo(0, 0);
    }
    void hideKeyboard(){
        View focus=activity.getCurrentFocus();
        if(focus instanceof EditText){
            android.view.inputmethod.InputMethodManager manager=
                    (android.view.inputmethod.InputMethodManager)
                        activity.getSystemService(Context.INPUT_METHOD_SERVICE);
            if(manager!=null)manager.hideSoftInputFromWindow(focus.getWindowToken(),0);
            focus.clearFocus();
        }
        body.requestFocus();
    }
    void section(LinearLayout parent,String name,String action,View.OnClickListener listener){
        LinearLayout line = row();
        line.setMinimumHeight(dp(36));
        TextView t = text(name, widthDp() >= 600?22:19, ArcadeStyle.FG, true);
        line.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if(listener!=null){
            TextView more = text(action+"  ›", 13, ArcadeStyle.ACCENT, true);
            more.setGravity(Gravity.CENTER);
            more.setMinHeight(dp(48));
            more.setPadding(dp(6), 0, dp(4), 0);
            more.setOnClickListener(listener);
            more.setFocusable(true);
            line.addView(more,new LinearLayout.LayoutParams(-2,-2));
        }
        add(parent,line,6);
    }
    void progress(LinearLayout parent,int value,int max){
        LinearLayout bar = row();
        bar.setBackground(shape(ArcadeStyle.TRACK, Color.TRANSPARENT, 20));
        bar.setClipToOutline(true);
        View fill = new View(activity);
        int progressColor = ArcadeStyle.theme().light ? ArcadeStyle.ACCENT
            : ArcadeStyle.theme().secondary;
        fill.setBackground(shape(progressColor, Color.TRANSPARENT, 20));
        float pct=max<=0?0f:Math.max(0f,Math.min(1f,(float)value/max));
        View rest=new View(activity);
        bar.addView(fill,new LinearLayout.LayoutParams(0,-1,pct));
        bar.addView(rest,new LinearLayout.LayoutParams(0,-1,1-pct));
        bar.setContentDescription(value+" of "+max);
        parent.addView(bar,new LinearLayout.LayoutParams(-1,dp(8)));
    }
    void xp(LinearLayout parent,ArcadeProfile profile){
        LinearLayout c = card();
        LinearLayout head = row();
        TextView badge = text(String.valueOf(profile.level()), 22, ArcadeStyle.ACCENT, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(shape(ArcadeStyle.SELECTED, ArcadeStyle.ACCENT, 13));
        head.addView(badge, new LinearLayout.LayoutParams(dp(50), dp(50)));
        LinearLayout labels = column();
        labels.addView(text("Your progress", 12, ArcadeStyle.MUTED, false));
        gap(labels, 4);
        labels.addView(text("Level "+profile.level(),18,ArcadeStyle.FG,true));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(10);
        head.addView(labels, lp);
        TextView xp = text((profile.xp%100)+" / 100 XP", 12, ArcadeStyle.ACCENT, true);
        xp.setGravity(Gravity.END);
        head.addView(xp, new LinearLayout.LayoutParams(-2, -2));
        c.addView(head);
        gap(c, 12);
        progress(c, (int)(profile.xp%100), 100);
        gap(c, 9);
        LinearLayout foot = row();
        TextView total = text(java.text.NumberFormat.getIntegerInstance().format(profile.xp)+" total XP", 11,
            ArcadeStyle.MUTED,
                false);
        foot.addView(total, new LinearLayout.LayoutParams(0, -2, 1));
        TextView next = text((100-profile.xp%100)+" XP to next level", 11, ArcadeStyle.MUTED, false);
        next.setGravity(Gravity.END);
        foot.addView(next, new LinearLayout.LayoutParams(-2, -2));
        c.addView(foot);
        add(parent,c,12);
    }
    void statPair(LinearLayout parent,String l1,String v1,String l2,String v2){
        LinearLayout r = row();
        r.setGravity(Gravity.TOP);
        String[] labels={l1,l2},values={v1,v2};
        for (int i = 0; i<2; i++) {
            LinearLayout c = card();
            c.addView(text(labels[i], 12, ArcadeStyle.MUTED, false));
            gap(c, 5);
            c.addView(text(values[i], 21, ArcadeStyle.FG, true));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i == 1)lp.leftMargin = dp(8);
            r.addView(c, lp);
            }
        add(parent,r,12);
    }
    void rowCard(LinearLayout parent,String name,String detail,String action,View.OnClickListener click){
        LinearLayout r = row();
        r.setMinimumHeight(dp(64));
        r.setPadding(dp(13), dp(12), dp(13), dp(12));
        styleClick(r,ArcadeStyle.PANEL,ArcadeStyle.BORDER,14);
        LinearLayout label = column();
        label.addView(text(name, 15, ArcadeStyle.FG, true));
        if (detail != null && !detail.isEmpty()) {
            gap(label, 4);
            label.addView(text(detail, 12, ArcadeStyle.MUTED, false));
        }
        r.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        TextView more = text(action+"  ›", 13, ArcadeStyle.ACCENT, true);
        more.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        more.setMaxWidth(dp(104));
        more.setPadding(dp(8), 0, 0, 0);
        r.addView(more, new LinearLayout.LayoutParams(-2, -2));
        r.setOnClickListener(click);
        r.setContentDescription(name+". "+(detail == null?"":detail));
        add(parent, r, 8);
    }
    private ImageView art(int game){
        ImageView im = new ImageView(activity);
        im.setScaleType(ImageView.ScaleType.FIT_CENTER);
        im.setImageResource(ArcadeLayouts.id(activity,"drawable",ArcadeCatalog.ART[game]));
        im.setBackgroundColor(0xff15191f);
        im.setAdjustViewBounds(true);
        return im;
    }
    void hero(LinearLayout parent, final int game, String description, String action, final Select open) {
        boolean wide=widthDp()>=600;
        LinearLayout card = wide?row():column();
        styleClick(card, ArcadeStyle.PANEL, ArcadeStyle.BORDER, 18);
        card.setClipToOutline(true);
        ImageView im=art(game);
        if (wide) {
            im.setAdjustViewBounds(false);
            card.addView(im, new LinearLayout.LayoutParams(0, dp(widthDp()*0.29f), 1.3f));
        }
        else card.addView(im,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout footer = wide?column():row();
        footer.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout labels = column();
        labels.addView(text(GameHistory.NAMES[game], 20, ArcadeStyle.FG, true));
        gap(labels, 3);
        labels.addView(text(description, 12, ArcadeStyle.MUTED, false));
        footer.addView(labels, wide?new LinearLayout.LayoutParams(-1, -2):new LinearLayout.LayoutParams(0, -2, 1));
        if(wide)gap(footer,12);
        TextView button = text(action+"  ›", 14, ArcadeStyle.INK, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(14), dp(12), dp(14), dp(12));
        styleClick(button, ArcadeStyle.FILL, ArcadeStyle.FILL, 22);
        button.setMinHeight(dp(48));
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                open.choose(game);
            }
        });
        footer.addView(button,new LinearLayout.LayoutParams(wide?-1:-2,-2));
        card.addView(footer,wide?new LinearLayout.LayoutParams(0,-2,1f):new LinearLayout.LayoutParams(-1,-2));
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                open.choose(game);
            }
        });
        add(parent,card,12);
    }
    void challenge(LinearLayout parent,int done,View.OnClickListener click){
        LinearLayout c = column();
        c.setPadding(dp(13), dp(12), dp(13), dp(12));
        styleClick(c, ArcadeStyle.SELECTED, ArcadeStyle.BORDER, 16);
        LinearLayout r = row();
        TextView check = text("✓", 23, ArcadeStyle.ACCENT, true);
        check.setGravity(Gravity.CENTER);
        check.setBackground(shape(ArcadeStyle.RAISED, Color.TRANSPARENT, 11));
        r.addView(check, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout labels = column();
        labels.addView(text("Daily challenges", 15, ArcadeStyle.FG, true));
        gap(labels, 4);
        labels.addView(text(done+" of 3 completed", 12, ArcadeStyle.MUTED, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(11);
        r.addView(labels, lp);
        r.addView(text("›", 22, ArcadeStyle.ACCENT, true));
        c.addView(r);
        gap(c, 8);
        progress(c, done, 3);
        c.setOnClickListener(click);
        add(parent, c, 12);
    }
    private final class Banner extends ImageView {
        Banner(int game) {
            super(ArcadeHubUi.this.activity);
            setImageResource(ArcadeLayouts.id(activity,"drawable",ArcadeCatalog.ART[game]));
            setScaleType(ScaleType.FIT_CENTER);
            setBackgroundColor(0xff15191f);
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec) {
            int width=View.MeasureSpec.getSize(widthSpec);
            super.onMeasure(widthSpec,View.MeasureSpec.makeMeasureSpec(Math.max(1,width/2),View.MeasureSpec.EXACTLY));
        }
    }
    void tiles(LinearLayout parent,int[] games,final Select open){
        int cols=ArcadeCatalog.columns(widthDp());
        for(int i=0;i<games.length;i+=cols){
            LinearLayout r = row();
            r.setGravity(Gravity.TOP);
            for(int col=0;col<cols;col++){
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
                if(col>0)p.leftMargin=dp(9);
                if (i+col >= games.length) {
                    r.addView(new View(activity), p);
                    continue;
                }
                final int game = games[i+col];
                LinearLayout tile = column();
                styleClick(tile, ArcadeStyle.PANEL, ArcadeStyle.BORDER, 14);
                tile.setClipToOutline(true);
                // A fixed 2:1 banner box keeps aligned grid cards; FIT_CENTER preserves
                // original artwork (including Tower Defense's wider 20:9 title).
                ImageView im=new Banner(game);
                tile.addView(im,new LinearLayout.LayoutParams(-1,-2));
                LinearLayout info = row();
                info.setMinimumHeight(dp(64));
                info.setPadding(dp(10), dp(9), dp(9), dp(9));
                LinearLayout names = column();
                names.addView(text(GameHistory.NAMES[game], 14, ArcadeStyle.FG, true));
                gap(names, 4);
                names.addView(text(ArcadeCatalog.CATEGORY[game], 11, ArcadeStyle.MUTED, false));
                info.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
                TextView arrow = text("›", 22, ArcadeStyle.ACCENT, true);
                info.addView(arrow);
                tile.addView(info);
                tile.setContentDescription(GameHistory.NAMES[game]+", "+ArcadeCatalog.CATEGORY[game]);
                tile.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        open.choose(game);
                    }
                });
                r.addView(tile, p);
            }
            add(parent,r,10);
        }
    }
    void library(LinearLayout parent,final Select open){
        final EditText search = new EditText(activity);
        search.setSingleLine(true);
        search.setHint("Search games");
        search.setHintTextColor(ArcadeStyle.MUTED);
        search.setTextColor(ArcadeStyle.FG);
        search.setTextSize(14);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        search.setMinHeight(dp(48));
        search.setBackground(shape(ArcadeStyle.PANEL, ArcadeStyle.BORDER, 14));
        search.setContentDescription("Search games");
        add(parent, search, 10);
        HorizontalScrollView strip = new HorizontalScrollView(activity);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = row();
        strip.addView(chips, new ViewGroup.LayoutParams(-2, -2));
        category = "All";
        final TextView[] buttons=new TextView[ArcadeCatalog.FILTERS.length];
        for(int i=0;i<buttons.length;i++){
            final String filter=ArcadeCatalog.FILTERS[i];
            TextView chip = text(filter, 13, i == 0?ArcadeStyle.ACCENT:ArcadeStyle.MUTED, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(13), dp(10), dp(13), dp(10));
            chip.setMinHeight(dp(48));
            styleClick(chip,i==0?ArcadeStyle.SELECTED:ArcadeStyle.PANEL,i==0?ArcadeStyle.ACCENT:ArcadeStyle.BORDER,20);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(6);
            chips.addView(chip, lp);
            buttons[i] = chip;
            chip.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
                category=filter;
                for (TextView item:buttons) {
                    boolean selected = item.getText().toString().equals(category);
                    styleClick(item, selected?ArcadeStyle.SELECTED:ArcadeStyle.PANEL,
                        selected?ArcadeStyle.ACCENT:ArcadeStyle.BORDER, 20);
                    item.setTextColor(selected?ArcadeStyle.ACCENT:ArcadeStyle.MUTED);
                    item.setSelected(selected);
                }
                updateQuery(search.getText().toString(),open);
            }});
        }
        add(parent,strip,8);
        catalogCount = text("", 12, ArcadeStyle.MUTED, false);
        add(parent, catalogCount, 9);
        catalogResults = column();
        add(parent, catalogResults, 0);
        search.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int st, int count, int after) {
            }
            public void onTextChanged(CharSequence s, int st, int before, int count) {
                updateQuery(s.toString(), open);
            }
                public void afterTextChanged(Editable e) {
            }
        });
        updateQuery("",open);
    }
    private void updateQuery(String query,Select open){
        int[] games = ArcadeCatalog.filter(query,category);
        catalogCount.setText(games.length+(games.length == 1?" GAME":" GAMES"));
        catalogResults.removeAllViews();
        if (games.length == 0) {
            LinearLayout empty = card();
            TextView msg = text("No games found", 16, ArcadeStyle.FG, true);
            empty.addView(msg);
            gap(empty, 5);
            empty.addView(text("Try another search or category.", 13, ArcadeStyle.MUTED, false));
            add(catalogResults, empty, 8);
        }
        else tiles(catalogResults,games,open);
    }
    void history(LinearLayout parent,GameHistory.Entry entry,String date){
        LinearLayout r = row();
        r.setGravity(Gravity.TOP);
        r.setBackground(shape(ArcadeStyle.PANEL, ArcadeStyle.BORDER, 15));
        r.setPadding(dp(11), dp(11), dp(11), dp(11));
        ImageView im = art(entry.game);
        im.setScaleType(ImageView.ScaleType.CENTER_CROP);
        im.setAdjustViewBounds(false);
        im.setBackground(shape(0xff15191f, ArcadeStyle.BORDER, 8));
        im.setClipToOutline(true);
        r.addView(im,new LinearLayout.LayoutParams(dp(54),dp(54)));
        LinearLayout info = column();
        info.addView(text(GameHistory.NAMES[entry.game], 15, ArcadeStyle.FG, true));
        if (!entry.mode.isEmpty()) {
            gap(info, 4);
            info.addView(text(entry.mode, 12, ArcadeStyle.MUTED, false));
        }
        if (!entry.metric.isEmpty()) {
            gap(info, 4);
            info.addView(text(entry.metric, 13, ArcadeStyle.FG, false));
        }
        gap(info, 4);
        info.addView(text(date, 11, ArcadeStyle.MUTED, false));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, -2, 1);
        ip.leftMargin = dp(10);
        ip.rightMargin = dp(6);
        r.addView(info, ip);
        boolean good=entry.outcome==GameHistory.Outcome.WIN||entry.outcome==GameHistory.Outcome.COMPLETED;
        // Long results get wrapped, never consume the full row.
        TextView result = text(entry.result, 11, good?ArcadeStyle.ACCENT:ArcadeStyle.MUTED, true);
        result.setGravity(Gravity.CENTER);
        result.setMaxWidth(dp(88));
        result.setPadding(dp(5), dp(6), dp(5), dp(6));
        result.setBackground(shape(good?ArcadeStyle.SELECTED:ArcadeStyle.RAISED, Color.TRANSPARENT, 8));
        r.addView(result, new LinearLayout.LayoutParams(-2, -2));
        add(parent, r, 8);
    }
}
