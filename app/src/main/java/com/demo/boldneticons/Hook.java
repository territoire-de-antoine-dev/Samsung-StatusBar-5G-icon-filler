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
import de.robv.android.xposed.callbacks.XC_LayoutInflated;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Hook implements IXposedHookInitPackageResources, IXposedHookLoadPackage {
    static final String TAG = "[VzwIcons] ";
    private static XResources systemResources;
    private static Context context;
    private static boolean applied;
    private static boolean hideArrows;
    private static boolean ecoMode;
    private static XC_MethodHook.Unhook attachHook;
    private static final java.util.Set<Integer> typeViewIds=new java.util.HashSet<>();
    private static final java.util.Set<Integer> arrowViewIds=new java.util.HashSet<>();
    private static final java.util.Set<Bitmap> wideIcons=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Bitmap,Boolean>());
    private static final java.util.WeakHashMap<android.widget.ImageView,Integer> originalWidths=new java.util.WeakHashMap<>();
    @Override public void handleInitPackageResources(XC_InitPackageResources.InitPackageResourcesParam p) {
        if (!IconCatalog.SYSTEMUI.equals(p.packageName)) return;
        synchronized (Hook.class) { if(applied)return; systemResources = p.res; applyIfReady(); }
    }
    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!IconCatalog.SYSTEMUI.equals(p.packageName) || !IconCatalog.SYSTEMUI.equals(p.processName)) return;
        attachHook=XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam param) {
                Context c = (Context) param.args[0];
                if (!IconCatalog.SYSTEMUI.equals(c.getPackageName())) return;
                synchronized (Hook.class) {
                    if(attachHook!=null){attachHook.unhook();attachHook=null;}
                    if(applied)return;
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
            ecoMode=config.getBoolean("ecoMode",true);
            boolean forceAdvanced=config.getBoolean("forceAdvanced",false);
            boolean reserve=!hideArrows&&config.getBoolean("reserve",true);
            if("original".equals(carrier)&&!hideArrows)return;
            XResources r = systemResources;
            // Discovery is an explicit app-side operation, never a SystemUI startup scan.
            LinkedHashSet<String> sources = new LinkedHashSet<>();
            try{
                CatalogStore store=new CatalogStore(context);
                if(!store.key.equals(config.getString("catalogKey",""))){
                    XposedBridge.log(TAG+"Catalogue obsolète : actualiser dans l’application et appliquer ; style système conservé");
                    return;
                }
            }catch(Exception e){XposedBridge.log(TAG+"Catalogue non vérifiable ; style système conservé");return;}
            sources.addAll(CatalogStore.validate(r,config.getString("sources","")));
            if(sources.isEmpty()&&!"original".equals(carrier)){
                XposedBridge.log(TAG+"Catalogue vide ; actualiser dans l’application");return;
            }
            for (String n : new String[]{"stat_sys_data_connected_5g","stat_sys_data_connected_5g_plus",
                    "stat_sys_data_connected_5g_plus_enlarged","ic_5g_mobiledata","ic_5g_plus_mobiledata"})
                sources.add(n);
            if(hideArrows)for(String n:new String[]{"stat_sys_data_activity_in","stat_sys_data_activity_out","stat_sys_data_activity_inout","stat_sys_data_in","stat_sys_data_out","stat_sys_data_inout","ic_mobile_activity_in","ic_mobile_activity_out","ic_mobile_activity_inout"})sources.add(n);
            ArrayList<String> catalog=new ArrayList<>(sources);
            java.util.Map<String,String> selectedByGroup=new java.util.HashMap<>();
            java.util.Map<String,String> sourceByGroup=new java.util.HashMap<>();
            // Only index sources actually selected, rather than every installed operator.
            java.util.Map<String,java.util.LinkedHashSet<String>> mixedChoices=new java.util.HashMap<>();
            int schema=config.getInt("schema",0);
            boolean mixed=schema>=7;
            boolean migrated=schema<(RegionalProfiles.documented(carrier)?5:4);
            if(!"original".equals(carrier))for(String group:IconCatalog.GROUPS){
                String source=schema>=6?config.getString("source_"+group,carrier):carrier;
                if(!IconSelection.knownSource(source))continue;
                String dst=config.getString("style_"+group,"");
                if(FreePack.CARRIER.equals(source))dst=FreePack.migrate(dst);
                if(dst.isEmpty()&&!migrated)continue;
                java.util.LinkedHashSet<String> choices;
                if(mixed&&!"roaming".equals(group)){
                    java.util.LinkedHashSet<String> union=mixedChoices.get(source);
                    if(union==null){
                        union=new java.util.LinkedHashSet<>();
                        for(String other:IconCatalog.GROUPS)if(!"roaming".equals(other))union.addAll(IconCatalog.choices(catalog,source,other));
                        mixedChoices.put(source,union);
                    }
                    choices=union;
                }else choices=new java.util.LinkedHashSet<>(IconCatalog.choices(catalog,source,group));
                if(migrated&&!choices.contains(dst)&&!choices.isEmpty())dst=choices.iterator().next();
                if(!choices.contains(dst))continue;
                sourceByGroup.put(group,source);
                selectedByGroup.put(group,dst);
            }
            ArrayList<Integer> ids = new ArrayList<>();
            ArrayList<Bitmap> images = new ArrayList<>();
            java.util.HashSet<Integer> replaced=new java.util.HashSet<>();
            java.util.Map<String,Bitmap> rendered=new java.util.HashMap<>(), fittedCache=new java.util.HashMap<>();
            java.util.IdentityHashMap<Bitmap,Rect> inkBounds=new java.util.IdentityHashMap<>();
            java.util.IdentityHashMap<Bitmap,Bitmap> deviceBitmaps=new java.util.IdentityHashMap<>();
            java.util.Map<String,Integer> resourceIds=new java.util.HashMap<>();
            final int densityDpi=r.getDisplayMetrics().densityDpi, ss=2;
            final int desiredHeight=Math.round(12*r.getDisplayMetrics().density*ss);
            boolean needsWideLayout=false;
            int skipped=0;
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
                    int from=resourceId(r,resourceIds,src);
                    if(from==0||replaced.contains(from))continue;
                    if(hideArrows&&IconCatalog.activity(src)){
                        Drawable d=r.getDrawable(from,null);
                        int w=d.getIntrinsicWidth(),h=d.getIntrinsicHeight();
                        if(w>0&&h>0&&w<=512&&h<=512){
                            String key="transparent:"+w+":"+h;
                            Bitmap transparent=fittedCache.get(key);
                            if(transparent==null){
                                transparent=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                                transparent.setDensity(densityDpi);fittedCache.put(key,transparent);
                            }
                            replaced.add(from);ids.add(from);images.add(transparent);
                        }
                        continue;
                    }
                    if("original".equals(carrier))continue;
                    if(IconCatalog.signalKey(src)!=null){
                        if(RegionalProfiles.documented(carrier)||IconSelection.CUSTOM.equals(carrier)||FreePack.CARRIER.equals(carrier))continue;
                        String match=IconCatalog.signalTarget(sources,src,carrier);
                        int to=resourceId(r,resourceIds,match);
                        if(to==0||from==to)continue;
                        Drawable old=r.getDrawable(from,null);
                        int sw=old.getIntrinsicWidth(),sh=old.getIntrinsicHeight();
                        if(sw<=0||sh<=0||sw>256||sh>256)continue;
                        String key="signal:"+to+":"+sw+":"+sh;
                        Bitmap signal=fittedCache.get(key);
                        if(signal==null){signal=IconCatalog.render(r.getDrawable(to,null),sw*ss,sh*ss);signal.setDensity(densityDpi*ss);fittedCache.put(key,signal);}
                        replaced.add(from);ids.add(from);images.add(deviceBitmap(signal,ss,densityDpi,deviceBitmaps));continue;
                    }
                    if(!IconCatalog.usable(src))continue;
                    String group=IconCatalog.group(src);
                    String targetGroup=forceAdvanced&&!RegionalProfiles.singapore(carrier)&&group.equals("5g")?"5g_adv":group;
                    String dst=selectedByGroup.get(targetGroup);if(dst==null)continue;
                    String source=sourceByGroup.get(targetGroup);
                    boolean fan=FreePack.CARRIER.equals(source);
                    boolean nativeGeometry=fan||RegionalProfiles.documented(source);
                    boolean enlarge=!reserve&&!group.equals("roaming");
                    // Reuse a single rendered bitmap per selected drawing and geometry.
                    int targetId=fan?0:resourceId(r,resourceIds,dst);
                    if(!fan&&targetId==0)continue;
                    // Identical native geometry: let the framework use its stock drawable.
                    if(!fan&&nativeGeometry&&targetId==from){
                        if(enlarge)needsWideLayout=true;
                        // Compatibility mode still uses a replacement bitmap for width tracking.
                        if(ecoMode||!enlarge)continue;
                    }
                    String renderKey=fan?"fan:"+dst:"native:"+targetId;
                    Bitmap nativeImage=rendered.get(renderKey);
                    if(nativeImage==null){
                        Drawable target;
                        if(fan){target=FreeGlyph.create(r,dst,reserve);if(target==null)continue;}
                        else target=r.getDrawable(targetId,null);
                        int tw=target.getIntrinsicWidth(),th=target.getIntrinsicHeight();
                        if(tw<=0||th<=0||tw>512||th>512)continue;
                        nativeImage=IconCatalog.render(target,tw*ss,th*ss);
                        nativeImage.setDensity(densityDpi*ss);rendered.put(renderKey,nativeImage);
                    }
                    Bitmap fitted=nativeImage;
                    if(!nativeGeometry){
                        Drawable original=r.getDrawable(from,null);
                        int w=original.getIntrinsicWidth(),h=original.getIntrinsicHeight();
                        if(w<=0||h<=0||w>512||h>512)continue;
                        boolean keepSpace=reserve&&!group.equals("roaming");
                        String fitKey=renderKey+":"+w+":"+h+":"+keepSpace+":"+enlarge;
                        fitted=fittedCache.get(fitKey);
                        if(fitted==null){
                            Rect ink=inkBounds.get(nativeImage);
                            if(ink==null){ink=visibleBounds(nativeImage);inkBounds.put(nativeImage,ink);}
                            fitted=fit(nativeImage,ink,w*ss,h*ss,keepSpace,enlarge,desiredHeight);
                            fitted.setDensity(densityDpi*ss);fittedCache.put(fitKey,fitted);
                        }
                    }
                    Bitmap image=deviceBitmap(fitted,ss,densityDpi,deviceBitmaps);
                    if(enlarge||fan){needsWideLayout=true;if(!ecoMode)wideIcons.add(image);}
                    replaced.add(from);ids.add(from);images.add(image);
                } catch(Throwable t) {skipped++;if(skipped<=3)XposedBridge.log(TAG+"Skipped "+src+": "+t);}
            }
            // One loader and one configured ConstantState per unique final bitmap.
            // Fresh mutated drawable instances preserve independent tint/alpha per view.
            java.util.IdentityHashMap<Bitmap,XResources.DrawableLoader> loaders=new java.util.IdentityHashMap<>();
            for(int i=0;i<ids.size();i++){
                Bitmap image=images.get(i);
                XResources.DrawableLoader loader=loaders.get(image);
                if(loader==null){
                    BitmapDrawable prototype=new BitmapDrawable(r,image);
                    prototype.setFilterBitmap(true);prototype.setAntiAlias(true);
                    final Drawable.ConstantState state=prototype.getConstantState();
                    final Bitmap pixels=image;
                    loader=new XResources.DrawableLoader(){
                        @Override public Drawable newDrawable(XResources res,int id){
                            if(state!=null)return state.newDrawable(res).mutate();
                            BitmapDrawable d=new BitmapDrawable(res,pixels);
                            d.setFilterBitmap(true);d.setAntiAlias(true);return d.mutate();
                        }
                    };
                    loaders.put(image,loader);
                }
                r.setReplacement(ids.get(i),loader);
            }
            for(java.util.Map.Entry<Integer,Drawable.ConstantState> e:nativeSignals.entrySet()){
                final Drawable.ConstantState state=e.getValue();
                r.setReplacement(e.getKey(),new XResources.DrawableLoader(){@Override public Drawable newDrawable(XResources res,int id){return state.newDrawable(res).mutate();}});
            }
            int layouts=installMobileLayouts(r,needsWideLayout);
            if(!ecoMode){
                if(hideArrows&&!arrowViewIds.isEmpty())installActivityViewHook();
                if(!wideIcons.isEmpty()&&!typeViewIds.isEmpty())installSizeHook();
            }
            long retained=0;
            for(Bitmap image:loaders.keySet())retained+=image.getAllocationByteCount();
            XposedBridge.log(TAG+"4.6 "+(ecoMode?"eco":"compat")+"; replacements="+ids.size()+"; unique final bitmaps="+loaders.size()+"; bitmap bytes="+retained+"; layouts="+layouts+"; skipped="+skipped+"; CHN signals="+nativeSignals.size()+"; global view hooks="+(!ecoMode&&((hideArrows&&!arrowViewIds.isEmpty())||(!wideIcons.isEmpty()&&!typeViewIds.isEmpty()))?"requested":"disabled"));
        } catch(Throwable t) {XposedBridge.log(TAG+"Stock fallback: "+t);}
        finally{context=null;systemResources=null;}
    }
    private static int resourceId(Resources r,java.util.Map<String,Integer> cache,String name){
        if(name==null||name.isEmpty())return 0;
        Integer id=cache.get(name);
        if(id==null){id=IconCatalog.id(r,name);cache.put(name,id);}
        return id;
    }
    private static Bitmap deviceBitmap(Bitmap image,int ss,int dpi,java.util.IdentityHashMap<Bitmap,Bitmap> cache){
        Bitmap existing=cache.get(image);if(existing!=null)return existing;
        int w=Math.max(1,Math.round((float)image.getWidth()/ss));
        int h=Math.max(1,Math.round((float)image.getHeight()/ss));
        Bitmap result=Bitmap.createScaledBitmap(image,w,h,true);
        result.setDensity(dpi);cache.put(image,result);return result;
    }
    // Only explicit cellular resource IDs; no ancestor traversal, regex or frame hooks.
    private static void resolveIds(Resources r,java.util.Set<Integer> out,String... names){
        for(String name:names){int id=r.getIdentifier(name,"id",IconCatalog.SYSTEMUI);if(id!=0)out.add(id);}
    }
    private static int installMobileLayouts(XResources r,final boolean needsWideLayout){
        if(!needsWideLayout&&!hideArrows)return 0;
        if(needsWideLayout)resolveIds(r,typeViewIds,"mobile_type","mobile_type_image","mobile_type_icon","mobile_data_type","mobile_data_type_icon");
        if(hideArrows)resolveIds(r,arrowViewIds,"mobile_in","mobile_out","mobile_inout","mobile_in_out","mobile_out_in",
            "mobile_activity","mobile_activity_in","mobile_activity_out","mobile_activity_inout",
            "mobile_data_activity","mobile_data_activity_in","mobile_data_activity_out","mobile_data_activity_inout",
            "mobile_in_image","mobile_out_image","mobile_inout_image","mobile_activity_container","mobile_data_activity_container");
        int count=0;
        java.util.Set<Integer> layouts=new java.util.HashSet<>();
        for(String name:new String[]{"status_bar_mobile_signal_group","status_bar_mobile_signal_group_new",
                "status_bar_mobile_signal_group_dual","status_bar_mobile_signal_group_modern","mobile_signal_group","mobile_signal_group_new",
                "status_bar_mobile_signal_group_single","status_bar_mobile_signal_group_subscreen"}){
            int id=r.getIdentifier(name,"layout",IconCatalog.SYSTEMUI);
            if(id==0||!layouts.add(id))continue;
            try{
                r.hookLayout(id,new XC_LayoutInflated(){
                    @Override public void handleLayoutInflated(LayoutInflatedParam p){
                        try{
                            android.view.View root=p.view;if(root==null)return;
                            if(needsWideLayout)for(int typeId:typeViewIds){
                                android.view.View v=root.findViewById(typeId);
                                if(!(v instanceof android.widget.ImageView))continue;
                                android.view.ViewGroup.LayoutParams lp=v.getLayoutParams();
                                if(lp!=null&&lp.width!=android.view.ViewGroup.LayoutParams.WRAP_CONTENT){
                                    lp.width=android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
                                    v.setLayoutParams(lp);
                                }
                            }
                            if(hideArrows)for(int arrowId:arrowViewIds){
                                android.view.View v=root.findViewById(arrowId);
                                if(v!=null&&v.getVisibility()!=android.view.View.GONE)v.setVisibility(android.view.View.GONE);
                            }
                        }catch(Throwable ignored){}
                    }
                });count++;
            }catch(Throwable ignored){}
        }
        return count;
    }
    // Optional compatibility mode only. No drawing or layout-frame hooks.
    private static void installActivityViewHook(){
        try{
            XposedHelpers.findAndHookMethod(android.view.View.class,"setVisibility",int.class,new XC_MethodHook(){
                @Override protected void beforeHookedMethod(MethodHookParam p){
                    if((Integer)p.args[0]!=android.view.View.GONE&&arrowViewIds.contains(((android.view.View)p.thisObject).getId()))
                        p.args[0]=android.view.View.GONE;
                }
            });
        }catch(Throwable t){XposedBridge.log(TAG+"Compatibility visibility hook unavailable: "+t);}
    }
    private static void resizeIcon(android.widget.ImageView v){
        if(!typeViewIds.contains(v.getId()))return;
        Drawable d=v.getDrawable();
        boolean wide=d instanceof BitmapDrawable&&wideIcons.contains(((BitmapDrawable)d).getBitmap());
        if(!wide&&!originalWidths.containsKey(v))return;
        android.view.ViewGroup.LayoutParams lp=v.getLayoutParams();if(lp==null)return;
        if(wide){
            int desired=d.getIntrinsicWidth()+v.getPaddingLeft()+v.getPaddingRight();
            if(desired<=0)return;
            if(lp.width!=desired){
                if(!originalWidths.containsKey(v))originalWidths.put(v,lp.width);
                lp.width=desired;v.setLayoutParams(lp);
            }
        }else{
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
        try{XposedHelpers.findAndHookMethod(android.widget.ImageView.class,"setImageDrawable",Drawable.class,change);}catch(Throwable t){XposedBridge.log(TAG+"Compatibility drawable hook: "+t);}
        try{XposedHelpers.findAndHookMethod(android.widget.ImageView.class,"setImageResource",int.class,change);}catch(Throwable t){XposedBridge.log(TAG+"Compatibility resource hook: "+t);}
    }
    // Fit only visible pixels. Keep the lower portion free for Samsung's separate traffic arrows.
    private static Rect visibleBounds(Bitmap input){
        int l=input.getWidth(),t=input.getHeight(),r=0,b=0;
        int iw=input.getWidth(),ih=input.getHeight();
        int[] row=new int[iw];
        for(int y=0;y<ih;y++){
            input.getPixels(row,0,iw,0,y,iw,1);
            for(int x=0;x<iw;x++)if((row[x]>>>24)>12){l=Math.min(l,x);t=Math.min(t,y);r=Math.max(r,x+1);b=Math.max(b,y+1);}
        }
        return new Rect(l,t,r,b);
    }
    static Bitmap fit(Bitmap input,Rect ink,int w,int h,boolean reserve,boolean enlarge,int desiredHeight){
        int l=ink.left,t=ink.top,r=ink.right,b=ink.bottom;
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
