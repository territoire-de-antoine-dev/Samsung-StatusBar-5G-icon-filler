package com.demo.boldneticons;

import android.app.Application;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.XResources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import de.robv.android.xposed.IXposedHookInitPackageResources;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_InitPackageResources;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Hook implements IXposedHookInitPackageResources, IXposedHookLoadPackage {
    static final String TAG = "[VzwIcons] ";
    private static XResources systemResources;
    private static Context context;
    private static boolean applied;
    @Override public void handleInitPackageResources(XC_InitPackageResources.InitPackageResourcesParam p) {
        if (!IconCatalog.SYSTEMUI.equals(p.packageName)) return;
        synchronized (Hook.class) { systemResources = p.res; applyIfReady(); }
    }
    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!IconCatalog.SYSTEMUI.equals(p.packageName) || !IconCatalog.SYSTEMUI.equals(p.processName)) return;
        XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam param) {
                Context c = (Context) param.args[0];
                if (!IconCatalog.SYSTEMUI.equals(c.getPackageName())) return;
                synchronized (Hook.class) {
                    context = c;
                    Resources r = c.getResources();
                    if (r instanceof XResources) systemResources = (XResources)r;
                    applyIfReady();
                }
            }
        });
    }
    private static void applyIfReady() {
        if (applied || context == null || systemResources == null) return;
        applied = true;
        try {
            Bundle config = context.getContentResolver().call(ConfigProvider.URI,"readStyle",null,null);
            if (config == null) { XposedBridge.log(TAG+"No configuration; stock icons retained"); return; }
            String carrier = config.getString("carrier","original");
            if ("original".equals(carrier)) return;
            String normal = config.getString("normal","");
            String enhanced = config.getString("enhanced","");
            boolean reserve = config.getBoolean("reserve",true);
            XResources r = systemResources;
            LinkedHashSet<String> sources = new LinkedHashSet<>();
            for (String n : config.getString("sources","").split(",")) if (IconCatalog.connected5g(n)) sources.add(n);
            for (String n : new String[]{"stat_sys_data_connected_5g","stat_sys_data_connected_5g_plus",
                    "stat_sys_data_connected_5g_plus_enlarged","ic_5g_mobiledata","ic_5g_plus_mobiledata"})
                sources.add(n);
            ArrayList<Integer> ids = new ArrayList<>();
            ArrayList<Bitmap> images = new ArrayList<>();
            // Snapshot all native drawables before installing any replacement; avoid forwarding loops.
            for (String src : sources) {
                try {
                    boolean high = IconCatalog.enhanced(src);
                    String dst = high ? enhanced : normal;
                    if (!IconCatalog.connected5g(dst) || !carrier.equals(IconCatalog.carrier(dst))
                            || high != IconCatalog.enhanced(dst)) continue;
                    int from=IconCatalog.id(r,src), to=IconCatalog.id(r,dst);
                    if (from==0 || to==0 || from==to || ids.contains(from)) continue;
                    Drawable original=r.getDrawable(from,null), target=r.getDrawable(to,null);
                    int w=original.getIntrinsicWidth(), h=original.getIntrinsicHeight();
                    if (w<=0 || h<=0 || w>512 || h>512) continue;
                    int tw=target.getIntrinsicWidth(), th=target.getIntrinsicHeight();
                    if (tw<=0 || th<=0 || tw>512 || th>512) continue;
                    Bitmap nativeImage=IconCatalog.render(target,tw,th);
                    Bitmap fitted=fit(nativeImage,w,h,reserve);
                    fitted.setDensity(r.getDisplayMetrics().densityDpi);
                    ids.add(from); images.add(fitted);
                    XposedBridge.log(TAG+src+" -> "+dst+" ("+w+"x"+h+")");
                } catch(Throwable t) {XposedBridge.log(TAG+"Skipped "+src+": "+t);}
            }
            for (int i=0;i<ids.size();i++) {
                final Bitmap image=images.get(i);
                r.setReplacement(ids.get(i),new XResources.DrawableLoader() {
                    @Override public Drawable newDrawable(XResources res,int id) {
                        return new BitmapDrawable(res,image).mutate();
                    }
                });
            }
            XposedBridge.log(TAG+"Applied "+ids.size()+" drawable replacements");
        } catch(Throwable t) {XposedBridge.log(TAG+"Stock fallback: "+t);}
    }
    // Fit only visible pixels. Keep the lower portion free for Samsung's separate traffic arrows.
    static Bitmap fit(Bitmap input,int w,int h,boolean reserve) {
        int l=input.getWidth(),t=input.getHeight(),r=0,b=0;
        for(int y=0;y<input.getHeight();y++) for(int x=0;x<input.getWidth();x++) {
            if ((input.getPixel(x,y)>>>24)>12) {l=Math.min(l,x);t=Math.min(t,y);r=Math.max(r,x+1);b=Math.max(b,y+1);}
        }
        if(r<=l || b<=t) return Bitmap.createScaledBitmap(input,w,h,true);
        int area=reserve ? Math.max(1,Math.round(h*.70f)) : h;
        float scale=Math.min((float)w/(r-l),(float)area/(b-t));
        int dw=Math.max(1,Math.round((r-l)*scale)), dh=Math.max(1,Math.round((b-t)*scale));
        int x=(w-dw)/2,y=(area-dh)/2;
        Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        new Canvas(result).drawBitmap(input,new Rect(l,t,r,b),new Rect(x,y,x+dw,y+dh),new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));
        return result;
    }
}
