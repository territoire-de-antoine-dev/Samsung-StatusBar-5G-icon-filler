package com.demo.boldneticons;

import android.content.res.XResources;
import android.content.res.XResForwarder;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;
import de.robv.android.xposed.IXposedHookInitPackageResources;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_InitPackageResources;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Hook implements IXposedHookInitPackageResources, IXposedHookLoadPackage {
    private static final String TAG = "[VzwIcons] ";
    private static final String SYSTEMUI = "com.android.systemui";
    private static final boolean DRY_RUN = false;
    private static final String[][] MAP = {
        {"stat_sys_data_connected_5g", "stat_sys_data_connected_5g_vzw"},
        {"stat_sys_data_connected_5g_plus", "stat_sys_data_connected_5g_uwb_vzw"},
        {"stat_sys_data_connected_5g_plus_enlarged", "stat_sys_data_connected_5g_uwb_vzw"},
        {"stat_sys_data_disabled_5g", "stat_sys_data_disabled_5g_vzw"},
        {"stat_sys_data_disabled_5g_connected", "stat_sys_data_disabled_5g_vzw"},
        {"stat_sys_data_disabled_cross_5g_connected", "stat_sys_data_disabled_cross_5g_vzw"}
    };
    private static XResources resources;
    private static ClassLoader loader;
    private static boolean scanned;
    private static final Set<String> applied = new HashSet<>();

    @Override
    public void handleInitPackageResources(XC_InitPackageResources.InitPackageResourcesParam p) {
        if (!SYSTEMUI.equals(p.packageName)) return;
        synchronized (Hook.class) {
            resources = p.res;
            applied.clear();
            scanned = false;
            for (String[] pair : MAP) redirect(pair[0], pair[1], true);
            scan();
        }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!SYSTEMUI.equals(p.packageName)) return;
        synchronized (Hook.class) {
            loader = p.classLoader;
            scan();
        }
    }

    private static void redirect(String src, String dst, boolean reportMissing) {
        if (applied.contains(src)) return;
        try {
            int from = resources.getIdentifier(src, "drawable", SYSTEMUI);
            int to = resources.getIdentifier(dst, "drawable", SYSTEMUI);
            if (from == 0 || to == 0 || from == to) {
                if (reportMissing) XposedBridge.log(TAG + "Missing or identical: " + src + " -> " + dst);
                return;
            }
            if (!DRY_RUN) resources.setReplacement(from, new XResForwarder(resources, to));
            applied.add(src);
            XposedBridge.log(TAG + (DRY_RUN ? "Would replace " : "Replaced ") + src + " -> " + dst);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Skipped " + src + ": " + t);
        }
    }

    private static void scan() {
        if (scanned || resources == null || loader == null) return;
        scanned = true;
        try {
            Class<?> drawables = loader.loadClass(SYSTEMUI + ".R$drawable");
            for (Field field : drawables.getDeclaredFields()) {
                String name = field.getName();
                if (field.getType() != int.class || !name.startsWith("stat_sys_data")
                        || name.endsWith("_vzw")) continue;
                boolean explicit = false;
                for (String[] pair : MAP) {
                    if (pair[0].equals(name)) { explicit = true; break; }
                }
                if (!explicit) redirect(name, name + "_vzw", false);
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Automatic scan unavailable: " + t);
        }
        XposedBridge.log(TAG + "Total replacements: " + applied.size());
    }
}
