package com.demo.boldneticons;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import java.util.Locale;

/**
 * Masque les flèches de trafic mobile en parcourant directement les vues de la barre d'état
 * (en plus du hook de layout d'origine, qui ne trouve que 2 identifiants sur One UI 9).
 * Une vue « flèche » est réduite à 1 px, à l'échelle 0 et cachée : elle ne laisse plus de place
 * (l'icône réseau récupère toute la hauteur) et reste invisible même si Samsung la ré-affiche.
 * Lancé seulement au démarrage et au changement de SIM, jamais en boucle.
 * Avec « Journal radio » coché, l'arborescence des vues mobiles est écrite dans le journal LSPosed.
 */
final class ArrowScan {
    private static final Uri CONFIG = Uri.parse("content://com.demo.boldneticons.style");
    private static final int MAX_DEPTH = 40;
    private static final int MAX_LINES = 260;

    private final Context context;
    private final Handler main;
    private final boolean diagnostics;
    private boolean hide;
    private int lines;
    private boolean dumping;
    private int hidden;
    private int passes;
    private boolean dumped;
    private final Runnable pass = this::run;

    ArrowScan(Context context, Handler main, boolean diagnostics) {
        this.context = context;
        this.main = main;
        this.diagnostics = diagnostics;
    }

    /** Programme trois passages (les vues de la barre d'état apparaissent après le démarrage). */
    void request() {
        main.removeCallbacks(pass);
        passes = 0;
        main.postDelayed(pass, 5_000);
        main.postDelayed(pass, 30_000);
    }

    private boolean readHide() {
        try {
            Bundle b = context.getContentResolver().call(CONFIG, "readStyle", null, null);
            return b != null && b.getBoolean("hideArrows", false);
        } catch (Throwable t) {
            return false;
        }
    }

    private void run() {
        try {
            hide = readHide();
            passes++;
            if (!hide && !diagnostics) { main.removeCallbacks(pass); return; }   // rien à faire : on annule les passages suivants
            boolean dump = diagnostics && !dumped;
            lines = 0;
            hidden = 0;
            dumping = dump;
            Class<?> wmg = Class.forName("android.view.WindowManagerGlobal");
            Object inst = wmg.getMethod("getInstance").invoke(null);
            String[] names = (String[]) wmg.getMethod("getViewRootNames").invoke(inst);
            if (names == null) return;
            for (String name : names) {
                View root = (View) wmg.getMethod("getRootView", String.class).invoke(inst, name);
                if (root != null) walk(root, "", 0);
            }
            if (dump) { dumped = true; N78Monitor.log("[arrowscan] vues parcourues, flèches masquées : " + hidden); }
            if (passes >= 2 || (hidden == 0 && !diagnostics)) main.removeCallbacks(pass);
        } catch (Throwable t) {
            N78Monitor.log("[arrowscan] erreur : " + t);
        }
    }

    private static String idName(View v) {
        try {
            int id = v.getId();
            if (id != View.NO_ID && id != 0) return v.getResources().getResourceEntryName(id);
        } catch (Throwable ignored) { }
        return "";
    }

    static boolean isArrow(String id) {
        String s = id.toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return false;
        if (s.contains("type") || s.contains("roam") || s.contains("slot") || s.contains("sim")
                || s.contains("strength") || s.contains("volte") || s.contains("wifi") || s.contains("hd")) return false;
        if (s.contains("activity") || s.contains("arrow") || s.contains("traffic") || s.contains("updown")) return true;
        for (String t : s.split("_")) {
            if (t.equals("in") || t.equals("out") || t.equals("inout") || t.equals("up") || t.equals("down")) return true;
        }
        return false;
    }

    private void walk(View v, String path, int depth) {
        if (depth > MAX_DEPTH) return;
        String id = idName(v);
        String p = id.isEmpty() ? path : (path.isEmpty() ? id : path + "/" + id);
        String lp = p.toLowerCase(Locale.ROOT);
        if (lp.contains("mobile") || lp.contains("signal")) {
            if (dumping && lines < MAX_LINES) {
                lines++;
                ViewGroup.LayoutParams l = v.getLayoutParams();
                String drawable = v instanceof ImageView && ((ImageView) v).getDrawable() != null
                        ? ((ImageView) v).getDrawable().getClass().getSimpleName() : "-";
                N78Monitor.log("[arrowscan] " + p + " | " + v.getClass().getSimpleName()
                        + " | vis=" + v.getVisibility() + " scale=" + v.getScaleX()
                        + " | " + v.getWidth() + "x" + v.getHeight()
                        + " lp=" + (l == null ? "?" : l.width + "x" + l.height) + " | " + drawable);
            }
            if (hide && v instanceof ImageView && isArrow(id)) squash(v, p);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), p, depth + 1);
        }
    }

    private void squash(View v, String path) {
        try {
            if (v.getScaleX() == 0f && v.getVisibility() != View.VISIBLE) return;
            v.setScaleX(0f);
            v.setScaleY(0f);
            ViewGroup.LayoutParams l = v.getLayoutParams();
            if (l != null) {
                l.width = 1;
                l.height = 1;
                if (l instanceof ViewGroup.MarginLayoutParams) {
                    ((ViewGroup.MarginLayoutParams) l).setMargins(0, 0, 0, 0);
                }
                v.setLayoutParams(l);
            }
            v.setVisibility(View.INVISIBLE);
            hidden++;
            N78Monitor.log("[arrowscan] flèche masquée : " + path);
        } catch (Throwable ignored) { }
    }
}
