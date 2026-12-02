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
    private static boolean hideArrows;
    private static final java.util.Set<Bitmap> wideIcons=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Bitmap,Boolean>());
    private static final java.util.WeakHashMap<android.widget.ImageView,Integer> originalWidths=new java.util.WeakHashMap<>();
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
            String carrier = RegionalProfiles.supported(config.getString("carrier","original"));
            hideArrows=config.getBoolean("hideArrows",false);
            boolean forceAdvanced=config.getBoolean("forceAdvanced",false);
            boolean reserve=!hideArrows&&config.getBoolean("reserve",true);
            if("original".equals(carrier)&&!hideArrows)return;
            if(hideArrows) installActivityViewHook();
            if(!"original".equals(carrier)) installSizeHook();
            XResources r = systemResources;
            LinkedHashSet<String> sources = new LinkedHashSet<>();
            for (String n : config.getString("sources","").split(",")) if (IconCatalog.network(n)) sources.add(n);
            for (String n : new String[]{"stat_sys_data_connected_5g","stat_sys_data_connected_5g_plus",
                    "stat_sys_data_connected_5g_plus_enlarged","ic_5g_mobiledata","ic_5g_plus_mobiledata"})
                sources.add(n);
            if(hideArrows)for(String n:new String[]{"stat_sys_data_activity_in","stat_sys_data_activity_out","stat_sys_data_activity_inout","stat_sys_data_in","stat_sys_data_out","stat_sys_data_inout","ic_mobile_activity_in","ic_mobile_activity_out","ic_mobile_activity_inout"})sources.add(n);
            try{
                CatalogStore store=new CatalogStore(context);
                ArrayList<String> validated=CatalogStore.validate(r,config.getString("sources",""));
                if(store.key.equals(config.getString("catalogKey",""))&&!validated.isEmpty())sources.addAll(validated);
                else sources.addAll(store.discover(r));
            }catch(Exception e){sources.addAll(IconCatalog.discover(r));}
            ArrayList<String> catalog=new ArrayList<>(sources);
            java.util.Map<String,ArrayList<String>> allowedByGroup=new java.util.HashMap<>();
            java.util.Map<String,String> sourceByGroup=new java.util.HashMap<>();
            IconCatalog.ChoiceIndex mixIndex=config.getInt("schema",0)>=7?new IconCatalog.ChoiceIndex(catalog):null;
            if(!"original".equals(carrier))for(String group:IconCatalog.GROUPS){
                String source=config.getInt("schema",0)>=6?config.getString("source_"+group,carrier):carrier;
                if(!IconSelection.knownSource(source))continue;
                sourceByGroup.put(group,source);allowedByGroup.put(group,mixIndex==null?IconCatalog.choices(catalog,source,group):IconSelection.allowed(mixIndex,source,group));
            }
            boolean migrated=config.getInt("schema",0)<(RegionalProfiles.documented(carrier)?5:4);
            ArrayList<Integer> ids = new ArrayList<>();
            ArrayList<Bitmap> images = new ArrayList<>();
            java.util.Map<Integer,Drawable.ConstantState> nativeSignals=new java.util.LinkedHashMap<>();
            if("chn".equals(carrier)){
                boolean complete=true;for(int level=0;level<=5;level++)if(IconCatalog.id(r,"stat_sys_signal_5level_"+level)==0||IconCatalog.id(r,"stat_sys_signal_w16_chn_"+level)==0)complete=false;
                if(complete)try{
                    for(int level=0;level<=5;level++){
                        int from=IconCatalog.id(r,"stat_sys_signal_5level_"+level),to=IconCatalog.id(r,"stat_sys_signal_w16_chn_"+level);
                        Drawable.ConstantState state=r.getDrawable(to,null).getConstantState();if(state==null)throw new IllegalStateException("missing constant state");nativeSignals.put(from,state);
                    }
                }catch(Throwable t){nativeSignals.clear();}
            }
            // Snapshot all native drawables before installing any replacement; avoid forwarding loops.
            for (String src : sources) {
                try {
                    int from=IconCatalog.id(r,src);
                    if(from==0||ids.contains(from))continue;
                    if(hideArrows&&IconCatalog.activity(src)){
                        Drawable d=r.getDrawable(from,null);
                        int w=d.getIntrinsicWidth(),h=d.getIntrinsicHeight();
                        if(w>0&&h>0&&w<=512&&h<=512){
                            Bitmap transparent=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                            transparent.setDensity(r.getDisplayMetrics().densityDpi);
                            ids.add(from);images.add(transparent);
                            XposedBridge.log(TAG+"Hidden activity drawable "+src);
                        }
                        continue;
                    }
                    if("original".equals(carrier))continue;
                    if(IconCatalog.signalKey(src)!=null){
                        if(RegionalProfiles.documented(carrier)||IconSelection.CUSTOM.equals(carrier)||FreePack.CARRIER.equals(carrier))continue;
                        String match=IconCatalog.signalTarget(sources,src,carrier);
                        int to=IconCatalog.id(r,match);
                        if(to==0||from==to)continue;
                        Drawable d=r.getDrawable(to,null), old=r.getDrawable(from,null);
                        int sw=old.getIntrinsicWidth(),sh=old.getIntrinsicHeight();
                        if(sw<=0||sh<=0||sw>256||sh>256)continue;
                        Bitmap signal=IconCatalog.render(d,sw*3,sh*3);
                        signal.setDensity(r.getDisplayMetrics().densityDpi*3);
                        ids.add(from);images.add(signal);XposedBridge.log(TAG+"Strength "+src+" -> "+match);continue;
                    }
                    if(!IconCatalog.usable(src))continue;
                    String group=IconCatalog.group(src);
                    String targetGroup=forceAdvanced&&!RegionalProfiles.singapore(carrier)&&group.equals("5g")?"5g_adv":group;
                    ArrayList<String> allowed=allowedByGroup.get(targetGroup);if(allowed==null)continue;
                    String dst=config.getString("style_"+targetGroup,"");
                    if(FreePack.CARRIER.equals(sourceByGroup.get(targetGroup)))dst=FreePack.migrate(dst);
                    if(migrated&&!allowed.contains(dst)&&!allowed.isEmpty())dst=allowed.get(0);
                    if(!allowed.contains(dst))continue;
                    boolean fan=FreePack.CARRIER.equals(sourceByGroup.get(targetGroup));
                    Drawable target;
                    if(fan){target=FreeGlyph.create(r,dst,reserve);if(target==null)continue;}
                    else{int to=IconCatalog.id(r,dst);if(to==0)continue;target=r.getDrawable(to,null);}
                    Drawable original=r.getDrawable(from,null);
                    int w=original.getIntrinsicWidth(), h=original.getIntrinsicHeight();
                    if (w<=0 || h<=0 || w>512 || h>512) continue;
                    int tw=target.getIntrinsicWidth(), th=target.getIntrinsicHeight();
                    if (tw<=0 || th<=0 || tw>512 || th>512) continue;
                    final int ss=3;
                    Bitmap nativeImage=IconCatalog.render(target,tw*ss,th*ss);
                    boolean enlarge=!reserve&&!group.equals("roaming");
                    int desiredHeight=Math.round(12*r.getDisplayMetrics().density*ss);
                    // Verified regional glyphs retain native geometry and transparent padding.
                    Bitmap fitted=(fan||RegionalProfiles.documented(sourceByGroup.get(targetGroup)))?nativeImage:fit(nativeImage,w*ss,h*ss,reserve&&!group.equals("roaming"),enlarge,desiredHeight);
                    if(enlarge||fan)wideIcons.add(fitted);
                    fitted.setDensity(r.getDisplayMetrics().densityDpi*ss);
                    ids.add(from); images.add(fitted);
                    XposedBridge.log(TAG+src+" -> "+dst+" ("+w+"x"+h+")");
                } catch(Throwable t) {XposedBridge.log(TAG+"Skipped "+src+": "+t);}
            }
            for (int i=0;i<ids.size();i++) {
                final Bitmap image=images.get(i);
                r.setReplacement(ids.get(i),new XResources.DrawableLoader() {
                    @Override public Drawable newDrawable(XResources res,int id) {
                        BitmapDrawable d=new BitmapDrawable(res,image);d.setFilterBitmap(true);d.setAntiAlias(true);return d.mutate();
                    }
                });
            }
            for(java.util.Map.Entry<Integer,Drawable.ConstantState> e:nativeSignals.entrySet()){
                final Drawable.ConstantState state=e.getValue();
                r.setReplacement(e.getKey(),new XResources.DrawableLoader(){@Override public Drawable newDrawable(XResources res,int id){return state.newDrawable(res).mutate();}});
            }
            XposedBridge.log(TAG+"Applied "+ids.size()+" drawable replacements; native CHN signal levels="+nativeSignals.size());
        } catch(Throwable t) {XposedBridge.log(TAG+"Stock fallback: "+t);}
    }
    private static String viewName(android.view.View v){
        try{return v.getResources().getResourceEntryName(v.getId()).toLowerCase(java.util.Locale.ROOT);}
        catch(Throwable ignored){return "";}
    }
    private static boolean mobileTree(android.view.View v){
        for(int i=0;v!=null&&i<12;i++){
            String n=viewName(v), cl=v.getClass().getName().toLowerCase(java.util.Locale.ROOT);
            if(n.contains("wifi")||cl.contains("wifi"))return false;
            if(n.startsWith("mobile_")||n.equals("mobile")||cl.contains("mobileicon")||cl.contains("mobilesignal"))return true;
            android.view.ViewParent p=v.getParent();
            v=p instanceof android.view.View?(android.view.View)p:null;
        }
        return false;
    }
    private static boolean isActivityView(android.view.View v){
        String n=viewName(v);
        if(n.startsWith("mobile_")&&(n.contains("activity")||n.contains("traffic")||n.contains("arrow")||n.matches("mobile_(?:data_)?(?:in|out|inout|in_out|out_in)(?:_container|_image|_icon)?")))return true;
        return mobileTree(v)&&(n.matches("(?:data_)?(?:activity|traffic|inout|in_out|out_in|in|out)(?:_(?:container|in|out|inout|icon|image|view))?")||n.matches("(?:data_)?(?:activity|traffic)_(?:in|out|inout)_(?:icon|image|view)"));
    }
    private static void hideActivity(android.view.View v){
        if(hideArrows&&isActivityView(v)&&v.getVisibility()!=android.view.View.GONE){
            v.setVisibility(android.view.View.GONE);
            XposedBridge.log(TAG+"Hidden activity view "+viewName(v));
        }
    }
    private static void installActivityViewHook(){
        try{
            XposedHelpers.findAndHookMethod(android.view.View.class,"setVisibility",int.class,new XC_MethodHook(){
                @Override protected void beforeHookedMethod(MethodHookParam p){
                    if(hideArrows&&isActivityView((android.view.View)p.thisObject))p.args[0]=android.view.View.GONE;
                }
            });
        }catch(Throwable t){XposedBridge.log(TAG+"Visibility hook unavailable: "+t);}
        try{
            XposedHelpers.findAndHookMethod(android.view.View.class,"layout",int.class,int.class,int.class,int.class,new XC_MethodHook(){
                @Override protected void afterHookedMethod(MethodHookParam p){hideActivity((android.view.View)p.thisObject);}
            });
        }catch(Throwable t){XposedBridge.log(TAG+"Layout hook unavailable: "+t);}
        try{
            XposedHelpers.findAndHookMethod(android.widget.ImageView.class,"onDraw",Canvas.class,new XC_MethodHook(){
                @Override protected void beforeHookedMethod(MethodHookParam p){
                    if(hideArrows&&isActivityView((android.view.View)p.thisObject))p.setResult(null);
                }
            });
        }catch(Throwable t){XposedBridge.log(TAG+"Draw hook unavailable: "+t);}
        try{
            XposedHelpers.findAndHookMethod(android.widget.ImageView.class,"setImageResource",int.class,new XC_MethodHook(){
                @Override protected void beforeHookedMethod(MethodHookParam p){
                    if(!hideArrows)return;
                    android.widget.ImageView v=(android.widget.ImageView)p.thisObject;
                    if(!mobileTree(v)||!isActivityView(v))return;
                    try{
                        String n=v.getResources().getResourceEntryName((Integer)p.args[0]);
                        if(IconCatalog.activity(n)||n.matches("stat_sys_signal_(?:in|out|inout|in_out|out_in)(?:_.*)?"))p.args[0]=0;
                    }catch(Throwable ignored){}
                }
            });
        }catch(Throwable t){XposedBridge.log(TAG+"Activity resource hook unavailable: "+t);}
    }
    private static void resizeIcon(android.widget.ImageView v){
        Drawable d=v.getDrawable();
        android.view.ViewGroup.LayoutParams lp=v.getLayoutParams();
        if(lp==null)return;
        boolean wide=d instanceof BitmapDrawable&&wideIcons.contains(((BitmapDrawable)d).getBitmap());
        if(wide){
            int gap=Math.round(v.getResources().getDisplayMetrics().density);
            if(v.getPaddingEnd()>gap)v.setPaddingRelative(v.getPaddingStart(),v.getPaddingTop(),gap,v.getPaddingBottom());
            if(lp instanceof android.view.ViewGroup.MarginLayoutParams){
                android.view.ViewGroup.MarginLayoutParams ml=(android.view.ViewGroup.MarginLayoutParams)lp;
                if(ml.getMarginEnd()>gap){ml.setMarginEnd(gap);v.setLayoutParams(ml);}
            }
            int desired=d.getIntrinsicWidth()+v.getPaddingLeft()+v.getPaddingRight();
            if(desired<=0)return;
            if(!originalWidths.containsKey(v))originalWidths.put(v,lp.width);
            if(lp.width!=desired){lp.width=desired;v.setLayoutParams(lp);}
            if(v.getScaleType()!=android.widget.ImageView.ScaleType.FIT_CENTER)v.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        }else if(originalWidths.containsKey(v)){
            int old=originalWidths.remove(v);
            if(lp.width!=old){lp.width=old;v.setLayoutParams(lp);}
        }
    }
    private static void installSizeHook(){
        XC_MethodHook change=new XC_MethodHook(){
            @Override protected void afterHookedMethod(MethodHookParam p){
                try{resizeIcon((android.widget.ImageView)p.thisObject);}catch(Throwable ignored){}
            }
        };
        try{XposedHelpers.findAndHookMethod(android.widget.ImageView.class,"setImageDrawable",Drawable.class,change);}catch(Throwable t){XposedBridge.log(TAG+"Drawable size hook: "+t);}
        try{XposedHelpers.findAndHookMethod(android.widget.ImageView.class,"setImageResource",int.class,change);}catch(Throwable t){XposedBridge.log(TAG+"Resource size hook: "+t);}
        try{XposedHelpers.findAndHookMethod(android.widget.ImageView.class,"onAttachedToWindow",change);}catch(Throwable t){XposedBridge.log(TAG+"Attach size hook: "+t);}
    }
    // Fit only visible pixels. Keep the lower portion free for Samsung's separate traffic arrows.
    static Bitmap fit(Bitmap input,int w,int h,boolean reserve,boolean enlarge,int desiredHeight) {
        int l=input.getWidth(),t=input.getHeight(),r=0,b=0;
        for(int y=0;y<input.getHeight();y++) for(int x=0;x<input.getWidth();x++) {
            if ((input.getPixel(x,y)>>>24)>12) {l=Math.min(l,x);t=Math.min(t,y);r=Math.max(r,x+1);b=Math.max(b,y+1);}
        }
        if(r<=l || b<=t) return Bitmap.createScaledBitmap(input,w,h,true);
        int area=reserve ? Math.max(1,Math.round(h*.70f)) : h;
        int glyphHeight=enlarge?Math.max(1,Math.min(desiredHeight,area)):area;
        if(enlarge)w=Math.max(1,Math.round((float)(r-l)*glyphHeight/(b-t)));
        float scale=Math.min((float)w/(r-l),(float)glyphHeight/(b-t));
        int dw=Math.max(1,Math.round((r-l)*scale)), dh=Math.max(1,Math.round((b-t)*scale));
        int x=(w-dw)/2,y=(area-dh)/2;
        Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        new Canvas(result).drawBitmap(input,new Rect(l,t,r,b),new Rect(x,y,x+dw,y+dh),new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));
        return result;
    }
}
