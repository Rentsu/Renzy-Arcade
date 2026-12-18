package com.renzy.arcade;
import android.content.Context;
import android.view.*;

/** Native XML resource binding; no views are rebuilt from layout strings. */
final class ArcadeLayouts {
    static int id(Context c, String kind, String name) {
        int n = c.getResources().getIdentifier(name, kind, c.getPackageName());
        if (n == 0) throw new IllegalStateException("Missing "+kind+": "+name);
        return n;
    }
    @SuppressWarnings("unchecked") static <T extends View> T view(View parent, String name) {
        View v = parent.findViewById(id(parent.getContext(), "id", name));
        if (v == null) throw new IllegalStateException("Missing view: "+name);
        return (T) v;
    }
    static View inflate(Context c, String name, ViewGroup parent) {
        View page = LayoutInflater.from(c).inflate(id(c, "layout", name), parent, false);
        // The poem's own presentation is intentionally independent of appearance.
        if (!"arcade_dapithaya".equals(name)) ArcadeStyle.themeInflated(page);
        return page;
    }
    private ArcadeLayouts() {
    }
}
