package com.demo.boldneticons;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.TreeSet;

final class IconCatalog {
    static final String SYSTEMUI = "com.android.systemui";
    static final String[] CARRIERS = {"original", "att", "vzw", "tmo"};
    static final String[] LABELS = {"Samsung (origine)", "AT&T", "Verizon", "T-Mobile"};
    static final String[] ANCHORS = {"stat_sys_data_connected_5g", "stat_sys_data_connected_5g_vzw",
        "stat_sys_data_connected_5g_att", "stat_sys_data_connected_5g_tmo",
        "stat_sys_data_connected_4g", "stat_sys_data_connected_lte", "ic_5g_mobiledata",
        "stat_sys_signal_4", "stat_sys_wifi_signal_4"};
    static int id(Resources r, String name) {
        return name == null || name.isEmpty() ? 0 : r.getIdentifier(name, "drawable", SYSTEMUI);
    }
    static String carrier(String n) {
        n = n.toLowerCase(Locale.ROOT);
        if (n.matches(".*(?:^|_)(?:att|at_t)(?:_|$).*") || n.contains("att5g")) return "att";
        if (n.contains("verizon") || n.matches(".*(?:^|_)(?:vzw|vzn)(?:_|$).*")) return "vzw";
        if (n.contains("tmobile") || n.contains("t_mobile") || n.matches(".*(?:^|_)(?:tmo|tmb)(?:_|$).*")) return "tmo";
        return "original";
    }
    static boolean network(String n) {
        n = n.toLowerCase(Locale.ROOT);
        return (n.startsWith("stat_sys_data") || n.startsWith("ic_5g") || n.startsWith("ic_4g") || n.startsWith("ic_lte"))
            && (n.contains("5g") || n.contains("4g") || n.contains("lte"));
    }
    static boolean connected5g(String n) {
        n = n.toLowerCase(Locale.ROOT);
        return network(n) && n.contains("5g") && !n.contains("5ge") && !n.contains("5g_e")
            && !n.contains("disabled") && !n.contains("disconnected") && !n.contains("cross")
            && !n.contains("available") && !n.contains("activity") && !n.contains("arrow")
            && (n.contains("connected") || n.startsWith("ic_5g"));
    }
    static boolean enhanced(String n) {
        return n.contains("plus") || n.contains("uw") || n.contains("uc") || n.contains("5g+")
            || n.contains("mmwave");
    }
    static ArrayList<String> discover(Resources r) {
        TreeSet<String> names = new TreeSet<>();
        TreeSet<Integer> types = new TreeSet<>();
        for (String anchor : ANCHORS) {
            int id = id(r, anchor);
            if (id != 0) types.add(id & 0xffff0000);
        }
        for (int type : types) {
            // Resource entry IDs are usually dense. Scan the full type, including sparse entries.
            for (int entry = 0; entry <= 0xffff; entry++) {
                try {
                    String n = r.getResourceEntryName(type | entry);
                    if (network(n)) names.add(n);
                } catch (Resources.NotFoundException ignored) {}
            }
        }
        // Explicit aliases are a fallback for firmware with different resource tables.
        for (String suffix : Arrays.asList("", "_att", "_vzw", "_tmo", "_tmb", "_tmobile", "_verizon")) {
            for (String base : Arrays.asList("5g", "5g_plus", "5g_uw", "5g_uwb", "5g_uc",
                    "5g_plus_enlarged", "4g", "lte")) {
                String n = "stat_sys_data_connected_" + base + suffix;
                if (id(r,n) != 0) names.add(n);
            }
        }
        return new ArrayList<>(names);
    }
    static ArrayList<String> choices(ArrayList<String> names, String carrier, boolean enhanced) {
        ArrayList<String> out = new ArrayList<>();
        for (String n : names) if (carrier(n).equals(carrier) && connected5g(n)
                && enhanced(n) == enhanced) out.add(n);
        out.sort((a,b) -> {
            int x = score(a), y = score(b);
            return x == y ? a.compareTo(b) : Integer.compare(x,y);
        });
        return out;
    }
    static int score(String n) {
        return (n.contains("enlarged") ? 10 : 0) + (n.contains("fully") ? 3 : 0)
            + (n.startsWith("stat_sys_data_connected_") ? 0 : 5);
    }
    static Bitmap render(Drawable d, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Rect old = new Rect(d.getBounds());
        d.setBounds(0,0,w,h);
        d.draw(new Canvas(b));
        d.setBounds(old);
        return b;
    }
}
