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
    private static final java.util.Set<Integer> arrowViewIds=new java.util.HashSet<>();
    private static final java.util.Set<Integer> typeViewIds=new java.util.HashSet<>();
    @Override public void handleInitPackageResources(XC_InitPackageResources.InitPackageResourcesParam p) {
        if (!IconCatalog.SYSTEMUI.equals(p.packageName)) return;
        synchronized (Hook.class) { if(applied)return; systemResources = p.res; applyIfReady(); }
    }
    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if(SamsungBandProbe.PACKAGE.equals(p.packageName)&&SamsungBandProbe.PACKAGE.equals(p.processName)){
            SamsungBandProbe.install(p.classLoader);return;
        }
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
            boolean smartRequested=config.getBoolean("smartN78",false);
            boolean forceAdvanced=!smartRequested&&config.getBoolean("forceAdvanced",false);
            boolean reserve=!hideArrows&&config.getBoolean("reserve",true);
            if("original".equals(carrier)&&!hideArrows)return;
            XResources r = systemResources;
            // Discovery is an explicit app-side operation, never a SystemUI startup scan.
            LinkedHashSet<String> sources = new LinkedHashSet<>();
            boolean catalogValid=false;
            try{CatalogStore store=new CatalogStore(context);catalogValid=store.key.equals(config.getString("catalogKey",""));}
            catch(Exception ignored){}
            if(catalogValid)sources.addAll(CatalogStore.validate(r,config.getString("sources","")));
            if(!catalogValid||sources.isEmpty()){
                XposedBridge.log(TAG+"Catalogue obsolète ou vide ; actualiser et appliquer. Icônes système conservées, flèches traitées séparément.");
                carrier="original";
                if(!hideArrows)return;
            }
            for (String n : new String[]{"stat_sys_data_connected_5g","stat_sys_data_connected_5g_plus",
                    "stat_sys_data_connected_5g_plus_enlarged","ic_5g_mobiledata","ic_5g_plus_mobiledata"})
                sources.add(n);
            if(hideArrows){
                for(String prefix:new String[]{"stat_sys_data_","stat_sys_mobile_","ic_mobile_","ic_mobile_data_","ic_data_","ic_cellular_","ic_mobiledata_"})
                    for(String activity:new String[]{"activity","traffic","arrow","arrows","activity_in","activity_out","activity_inout","activity_in_out","activity_out_in","activity_up","activity_down","activity_updown","in","out","inout","in_out","out_in","up","down","updown","up_down","down_up","rx","tx","rx_tx","upload","download"})
                        sources.add(prefix+activity);
            }
            ArrayList<String> catalog=new ArrayList<>(sources);
            java.util.Map<String,String> selectedByGroup=new java.util.HashMap<>();
            java.util.Map<String,String> sourceByGroup=new java.util.HashMap<>();
            // Only index sources actually selected, rather than every installed operator.
            java.util.Map<String,java.util.LinkedHashSet<String>> mixedChoices=new java.util.HashMap<>();
            int schema=config.getInt("schema",0);
            boolean mixed=schema>=7;
            boolean migrated=schema<(RegionalProfiles.documented(carrier)?5:4);
            if(!"original".equals(carrier))for(String group:IconCatalog.GROUPS){
                if("roaming".equals(group))continue;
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
            // The chosen advanced glyph is snapshotted before replacing any resources.
            // No vendor controller or hidden method is guessed.
            Bitmap advancedRaw=null, evolutionRaw=null;
            boolean advancedColor=false;
            N78Monitor radio=null;
            if(smartRequested&&android.os.Build.VERSION.SDK_INT>=31&&! "original".equals(carrier)){
                String high=selectedByGroup.get("5g_adv"),normal=selectedByGroup.get("5g");
                if(high!=null&&normal!=null)try{
                    Drawable art=TmoPack.owns(high)?TmoGlyph.create(r,high):FreePack.owns(high)?FreeGlyph.create(r,high,reserve):r.getDrawable(IconCatalog.id(r,high),null);
                    int aw=art.getIntrinsicWidth(),ah=art.getIntrinsicHeight();
                    if(aw>0&&ah>0&&aw<=512&&ah<=512){
                        advancedRaw=IconCatalog.render(art,aw*2,ah*2);
                        if(visibleBounds(advancedRaw).isEmpty())advancedRaw=null;
                    }
                    if(advancedRaw!=null){
                        Drawable e=TmoGlyph.create(r,"sexy_tmo_5ge");
                        if(e!=null&&e.getIntrinsicWidth()>0&&e.getIntrinsicHeight()>0){evolutionRaw=IconCatalog.render(e,e.getIntrinsicWidth()*2,e.getIntrinsicHeight()*2);if(visibleBounds(evolutionRaw).isEmpty())evolutionRaw=null;}
                        if(evolutionRaw!=null){radio=new N78Monitor(context,false);advancedColor=TmoPack.colored(high);}
                    }
                }catch(Throwable failure){advancedRaw=null;XposedBridge.log("[SexyN78] Préparation indisponible : "+failure.getClass().getSimpleName());}
                if(radio==null)XposedBridge.log("[SexyN78] Mode inactif : deux glyphes valides requis");
            }
            final N78Monitor monitor=radio;
            final boolean smart=monitor!=null;
            final Rect advancedInk=advancedRaw==null?null:visibleBounds(advancedRaw);
            final Rect evolutionInk=evolutionRaw==null?null:visibleBounds(evolutionRaw);
            java.util.Map<Integer,Bitmap> advancedById=new java.util.HashMap<>(), evolutionById=new java.util.HashMap<>();
            java.util.Map<String,Bitmap> advancedFits=new java.util.HashMap<>(), evolutionFits=new java.util.HashMap<>();
            ArrayList<Integer> ids = new ArrayList<>();
            ArrayList<Bitmap> images = new ArrayList<>();
            java.util.Set<Bitmap> coloredImages=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Bitmap,Boolean>());
            java.util.HashSet<Integer> replaced=new java.util.HashSet<>();
            java.util.Map<String,Bitmap> rendered=new java.util.HashMap<>(), fittedCache=new java.util.HashMap<>();
            java.util.IdentityHashMap<Bitmap,Rect> inkBounds=new java.util.IdentityHashMap<>();
            java.util.IdentityHashMap<Bitmap,Bitmap> deviceBitmaps=new java.util.IdentityHashMap<>();
            java.util.Map<String,Integer> resourceIds=new java.util.HashMap<>();
            final int densityDpi=r.getDisplayMetrics().densityDpi, ss=2;
            int skipped=0, arrows=0, centered=0;
            final int labelHeight=Math.max(1,Math.round(12*r.getDisplayMetrics().density));
            final int labelPadding=Math.max(1,Math.round(.7f*r.getDisplayMetrics().density));
            final int labelMaxWidth=Math.max(1,Math.round(42*r.getDisplayMetrics().density));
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
                    if(StatusIconPolicy.protectedIcon(src))continue;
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
                            replaced.add(from);ids.add(from);images.add(transparent);arrows++;
                        }
                        continue;
                    }
                    if("original".equals(carrier)||IconCatalog.activity(src))continue;
                    if(IconCatalog.signalKey(src)!=null){
                        if(RegionalProfiles.documented(carrier)||IconSelection.CUSTOM.equals(carrier)||FreePack.CARRIER.equals(carrier)||TmoPack.carrier(carrier))continue;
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
                    if(!StatusIconPolicy.standaloneData(src)||!IconCatalog.usable(src))continue;
                    String group=IconCatalog.group(src);
                    boolean dynamic=smart&&N78Policy.targetGroup(group);
                    String targetGroup=dynamic&&"5g_adv".equals(group)?"5g":forceAdvanced&&!RegionalProfiles.singapore(carrier)&&group.equals("5g")?"5g_adv":group;
                    String dst=selectedByGroup.get(targetGroup);
                    boolean stock=dst==null;
                    if(stock&&!dynamic)continue;
                    if(stock)dst=src;
                    String source=stock?"original":sourceByGroup.get(targetGroup);
                    boolean tmo=TmoPack.carrier(source);
                    boolean fan=FreePack.CARRIER.equals(source)||tmo;
                    // Keep stock signal/roaming separate. Recenter data labels when arrows are hidden.
                    // Reuse a single rendered bitmap per selected drawing and geometry.
                    int targetId=fan?0:resourceId(r,resourceIds,dst);
                    if(!fan&&targetId==0)continue;
                    if(!fan&&targetId==from&&!hideArrows&&!dynamic)continue;
                    String renderKey=fan?"fan:"+dst:"native:"+targetId;
                    Bitmap nativeImage=rendered.get(renderKey);
                    if(nativeImage==null){
                        Drawable target;
                        if(fan){target=tmo?TmoGlyph.create(r,dst):FreeGlyph.create(r,dst,reserve);if(target==null)continue;}
                        else target=r.getDrawable(targetId,null);
                        int tw=target.getIntrinsicWidth(),th=target.getIntrinsicHeight();
                        if(tw<=0||th<=0||tw>512||th>512)continue;
                        nativeImage=IconCatalog.render(target,tw*ss,th*ss);
                        nativeImage.setDensity(densityDpi*ss);rendered.put(renderKey,nativeImage);
                    }
                    Drawable original=r.getDrawable(from,null);
                    int w=original.getIntrinsicWidth(),h=original.getIntrinsicHeight();
                    if(w<=0||h<=0||w>512||h>512)continue;
                    Rect ink=inkBounds.get(nativeImage);
                    if(ink==null){ink=visibleBounds(nativeImage);inkBounds.put(nativeImage,ink);}
                    if(ink.isEmpty())continue;
                    Bitmap image;
                    if(stock){
                        // A missing user selection must preserve native fallback geometry.
                        image=deviceBitmap(nativeImage,ss,densityDpi,deviceBitmaps);
                    }else if(hideArrows){
                        // Do not shrink into the original tiny, top-aligned RAT ink rectangle.
                        // Preserve the canvas height and center the glyph in it. Intrinsic width
                        // may grow only for this standalone data label; never for roaming/signal.
                        DataIconGeometry geometry=DataIconGeometry.centered(w,h,ink.width(),ink.height(),labelHeight,labelPadding,labelMaxWidth);
                        String fitKey=renderKey+":center:"+geometry.width+":"+geometry.height+":"+geometry.inkWidth+":"+geometry.inkHeight;
                        image=fittedCache.get(fitKey);
                        if(image==null){
                            image=Bitmap.createBitmap(geometry.width,geometry.height,Bitmap.Config.ARGB_8888);
                            new Canvas(image).drawBitmap(nativeImage,ink,new Rect(geometry.left,geometry.top,geometry.left+geometry.inkWidth,geometry.top+geometry.inkHeight),new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));
                            image.setDensity(densityDpi);fittedCache.put(fitKey,image);
                        }
                        centered++;
                    }else{
                        // With traffic arrows visible, keep their original slot unmodified.
                        Bitmap stockSlotBitmap=IconCatalog.render(original,w,h);
                        Rect slot=visibleBounds(stockSlotBitmap);stockSlotBitmap.recycle();
                        if(slot.isEmpty())continue;
                        String fitKey=renderKey+":stock:"+w+":"+h+":"+slot.flattenToString()+":"+reserve;
                        image=fittedCache.get(fitKey);
                        if(image==null){
                            image=fitStock(nativeImage,ink,w,h,slot,reserve);
                            image.setDensity(densityDpi);fittedCache.put(fitKey,image);
                        }
                    }
                    if(tmo&&TmoPack.colored(dst))coloredImages.add(image);
                    if(dynamic&&advancedRaw!=null&&!advancedInk.isEmpty()){
                        // Use the exact 4.8.1 sizing independently for the second artwork.
                        // Never expand or compress the ordinary glyph to fit its alternative.
                        Bitmap alt=null;
                        if(hideArrows){
                            DataIconGeometry geo=DataIconGeometry.centered(w,h,advancedInk.width(),advancedInk.height(),labelHeight,labelPadding,labelMaxWidth);
                            String key="center:"+geo.width+":"+geo.height+":"+geo.inkWidth+":"+geo.inkHeight;
                            alt=advancedFits.get(key);
                            if(alt==null){
                                alt=Bitmap.createBitmap(geo.width,geo.height,Bitmap.Config.ARGB_8888);
                                new Canvas(alt).drawBitmap(advancedRaw,advancedInk,new Rect(geo.left,geo.top,geo.left+geo.inkWidth,geo.top+geo.inkHeight),new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));
                                alt.setDensity(densityDpi);advancedFits.put(key,alt);
                            }
                        }else{
                            Bitmap stockBitmap=IconCatalog.render(original,w,h);
                            Rect slot=visibleBounds(stockBitmap);stockBitmap.recycle();
                            if(!slot.isEmpty()){
                                String key="stock:"+w+":"+h+":"+slot.flattenToString()+":"+reserve;
                                alt=advancedFits.get(key);
                                if(alt==null){
                                    alt=fitStock(advancedRaw,advancedInk,w,h,slot,reserve);
                                    alt.setDensity(densityDpi);advancedFits.put(key,alt);
                                }
                            }
                        }
                        if(alt!=null)advancedById.put(from,alt);
                    }
                    if(dynamic&&evolutionRaw!=null&&!evolutionInk.isEmpty()){
                        // Use the exact 4.8.1 sizing independently for the second artwork.
                        // Never expand or compress the ordinary glyph to fit its alternative.
                        Bitmap alt=null;
                        if(hideArrows){
                            DataIconGeometry geo=DataIconGeometry.centered(w,h,evolutionInk.width(),evolutionInk.height(),labelHeight,labelPadding,labelMaxWidth);
                            String key="center:"+geo.width+":"+geo.height+":"+geo.inkWidth+":"+geo.inkHeight;
                            alt=evolutionFits.get(key);
                            if(alt==null){
                                alt=Bitmap.createBitmap(geo.width,geo.height,Bitmap.Config.ARGB_8888);
                                new Canvas(alt).drawBitmap(evolutionRaw,evolutionInk,new Rect(geo.left,geo.top,geo.left+geo.inkWidth,geo.top+geo.inkHeight),new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));
                                alt.setDensity(densityDpi);evolutionFits.put(key,alt);
                            }
                        }else{
                            Bitmap stockBitmap=IconCatalog.render(original,w,h);
                            Rect slot=visibleBounds(stockBitmap);stockBitmap.recycle();
                            if(!slot.isEmpty()){
                                String key="stock:"+w+":"+h+":"+slot.flattenToString()+":"+reserve;
                                alt=evolutionFits.get(key);
                                if(alt==null){
                                    alt=fitStock(evolutionRaw,evolutionInk,w,h,slot,reserve);
                                    alt.setDensity(densityDpi);evolutionFits.put(key,alt);
                                }
                            }
                        }
                        if(alt!=null)evolutionById.put(from,alt);
                    }
                    replaced.add(from);ids.add(from);images.add(image);
                } catch(Throwable t) {skipped++;if(skipped<=3)XposedBridge.log(TAG+"Skipped "+src+": "+t);}
            }
            // One loader and one configured ConstantState per unique final bitmap.
            // Fresh mutated drawable instances preserve independent tint/alpha per view.
            java.util.IdentityHashMap<Bitmap,XResources.DrawableLoader> loaders=new java.util.IdentityHashMap<>();
            java.util.IdentityHashMap<Bitmap,Drawable.ConstantState> alternateStates=new java.util.IdentityHashMap<>();
            int dynamicCount=0;
            for(int i=0;i<ids.size();i++){
                Bitmap image=images.get(i);
                XResources.DrawableLoader loader=loaders.get(image);
                if(loader==null){
                    BitmapDrawable prototype=new BitmapDrawable(r,image);
                    prototype.setFilterBitmap(true);prototype.setAntiAlias(true);
                    final Drawable.ConstantState state=coloredImages.contains(image)?TmoGlyph.colorState(r,image):prototype.getConstantState();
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
                Bitmap alternate=advancedById.get(ids.get(i)), evolution=evolutionById.get(ids.get(i));
                if(alternate!=null&&evolution!=null&&monitor!=null)try{
                    Drawable.ConstantState high=alternateStates.get(alternate);
                    if(high==null){high=bitmapState(r,alternate,advancedColor);alternateStates.put(alternate,high);}
                    Drawable.ConstantState low=bitmapState(r,image,coloredImages.contains(image));
                    Drawable.ConstantState mid=alternateStates.get(evolution);
                    if(mid==null){mid=bitmapState(r,evolution,false);alternateStates.put(evolution,mid);}
                    if(high!=null&&low!=null&&mid!=null){
                        final N78Drawable.State state=new N78Drawable.State(r,low,high,mid,monitor);
                        r.setReplacement(ids.get(i),new XResources.DrawableLoader(){
                            @Override public Drawable newDrawable(XResources res,int id){return state.newDrawable(res).mutate();}
                        });
                        dynamicCount++;continue;
                    }
                }catch(Throwable t){XposedBridge.log("[SexyN78] Ressource non compatible ; état normal conservé");}
                r.setReplacement(ids.get(i),loader);
            }
            for(java.util.Map.Entry<Integer,Drawable.ConstantState> e:nativeSignals.entrySet()){
                final Drawable.ConstantState state=e.getValue();
                r.setReplacement(e.getKey(),new XResources.DrawableLoader(){@Override public Drawable newDrawable(XResources res,int id){return state.newDrawable(res).mutate();}});
            }
            if(dynamicCount>0){XposedBridge.log("[SexyN78] "+dynamicCount+" ressources RAT à trois états");monitor.start();}
            int layouts=hideArrows?installArrowLayouts(r,centered>0):0;
            boolean visibilityHook=!ecoMode&&hideArrows&&!arrowViewIds.isEmpty()&&installActivityViewHook();
            long retained=0;
            for(Bitmap image:loaders.keySet())retained+=image.getAllocationByteCount();
            XposedBridge.log(TAG+"4.9.7 "+(ecoMode?"eco":"compat")+"; replacements="+ids.size()+"; arrow resources="+arrows+"; arrow view ids="+arrowViewIds.size()+"; unique final bitmaps="+loaders.size()+"; bitmap bytes="+retained+"; layouts="+layouts+"; skipped="+skipped+"; CHN signals="+nativeSignals.size()+"; global view hooks="+(visibilityHook?"visibility only":"disabled")+"; centered labels="+centered+"; protected roaming=true; geometry=4.8.1");
        } catch(Throwable t) {XposedBridge.log(TAG+"Stock fallback: "+t);}
        finally{context=null;systemResources=null;}
    }
    private static Drawable.ConstantState bitmapState(Resources r,Bitmap image,boolean color){
        if(color)return TmoGlyph.colorState(r,image);
        BitmapDrawable d=new BitmapDrawable(r,image);d.setFilterBitmap(true);d.setAntiAlias(true);return d.getConstantState();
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
    // Only dedicated RAT and traffic ImageViews are touched at inflation.
    // No signal/roaming view, parent dimensions, margins or constraints are rewritten.
    private static int installArrowLayouts(XResources r,final boolean centerLabels){
        if(centerLabels)resolveIds(r,typeViewIds,"mobile_type","mobile_type_image","mobile_type_icon","mobile_data_type","mobile_data_type_icon");
        resolveIds(r,arrowViewIds,"mobile_in","mobile_out","mobile_inout","mobile_in_out","mobile_out_in",
            "mobile_activity","mobile_activity_in","mobile_activity_out","mobile_activity_inout",
            "mobile_data_activity","mobile_data_activity_in","mobile_data_activity_out","mobile_data_activity_inout",
            "mobile_in_image","mobile_out_image","mobile_inout_image","mobile_activity_image",
            "mobile_activity_left","mobile_activity_right","mobile_activity_up","mobile_activity_down",
            "mobile_data_in","mobile_data_out","mobile_data_inout","mobile_data_activity_image",
            "mobile_traffic_in","mobile_traffic_out","mobile_traffic_inout","mobile_traffic");
        if(arrowViewIds.isEmpty()&&typeViewIds.isEmpty())return 0;
        int count=0;
        java.util.Set<Integer> layouts=new java.util.HashSet<>();
        for(String name:new String[]{"status_bar_mobile_signal_group","status_bar_mobile_signal_group_new",
                "status_bar_mobile_signal_group_dual","status_bar_mobile_signal_group_modern","mobile_signal_group","mobile_signal_group_new",
                "status_bar_mobile_signal_group_single","status_bar_mobile_signal_group_subscreen",
                "status_bar_mobile_signal_group_dual_sim","status_bar_mobile_signal_group_multi",
                "mobile_signal_group_modern","mobile_signal_group_subscreen","status_bar_mobile_icon","mobile_icon"}){
            int id=r.getIdentifier(name,"layout",IconCatalog.SYSTEMUI);
            if(id==0||!layouts.add(id))continue;
            try{
                r.hookLayout(id,new XC_LayoutInflated(){
                    @Override public void handleLayoutInflated(LayoutInflatedParam p){
                        try{
                            android.view.View root=p.view;if(root==null)return;
                            if(centerLabels)for(int typeId:typeViewIds){
                                android.view.View v=root.findViewById(typeId);
                                if(!(v instanceof android.widget.ImageView))continue;
                                // A horizontal LinearLayout allocates siblings distinct slots.
                                // Never widen inside FrameLayout, ConstraintLayout, weighted
                                // layouts or arbitrary parents where overlays could collide.
                                if(!(v.getParent() instanceof android.widget.LinearLayout))continue;
                                android.widget.LinearLayout parent=(android.widget.LinearLayout)v.getParent();
                                if(parent.getOrientation()!=android.widget.LinearLayout.HORIZONTAL)continue;
                                if(!(v.getLayoutParams() instanceof android.widget.LinearLayout.LayoutParams))continue;
                                android.widget.LinearLayout.LayoutParams lp=(android.widget.LinearLayout.LayoutParams)v.getLayoutParams();
                                if(lp.weight!=0f||lp.width<=0)continue;
                                if(lp.leftMargin<0||lp.rightMargin<0||lp.getMarginStart()<0||lp.getMarginEnd()<0)continue;
                                // One-time inflation only, only the explicitly named RAT view.
                                lp.width=android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
                                v.setLayoutParams(lp);
                            }
                            for(int arrowId:arrowViewIds){
                                android.view.View v=root.findViewById(arrowId);
                                if(v instanceof android.widget.ImageView){
                                    // Zero scale prevents a later visibility-only update from
                                    // showing the arrow, without changing its layout footprint.
                                    v.setScaleX(0f);v.setScaleY(0f);
                                    v.setVisibility(android.view.View.INVISIBLE);
                                }
                            }
                        }catch(Throwable ignored){}
                    }
                });count++;
            }catch(Throwable ignored){}
        }
        return count;
    }
    // Explicit compatibility opt-in: one hook, exact IDs, ImageView only.
    private static boolean installActivityViewHook(){
        try{
            XposedHelpers.findAndHookMethod(android.view.View.class,"setVisibility",int.class,new XC_MethodHook(){
                @Override protected void beforeHookedMethod(MethodHookParam p){
                    if((Integer)p.args[0]==android.view.View.VISIBLE&&p.thisObject instanceof android.widget.ImageView
                        &&arrowViewIds.contains(((android.view.View)p.thisObject).getId()))
                        p.args[0]=android.view.View.INVISIBLE;
                }
            });
            return true;
        }catch(Throwable t){XposedBridge.log(TAG+"Compatibility visibility hook unavailable: "+t);return false;}
    }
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
    static Bitmap fitStock(Bitmap input,Rect ink,int w,int h,Rect slot,boolean reserve){
        // Fit proportionally into the existing ink rectangle, not a new widened slot.
        int maxH=slot.height();
        if(reserve)maxH=Math.min(maxH,Math.max(1,Math.round(h*.70f)));
        float scale=Math.min((float)slot.width()/ink.width(),(float)maxH/ink.height());
        int dw=Math.max(1,Math.round(ink.width()*scale)),dh=Math.max(1,Math.round(ink.height()*scale));
        int x=slot.left+(slot.width()-dw)/2,y=slot.top+(maxH-dh)/2;
        Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        new Canvas(result).drawBitmap(input,ink,new Rect(x,y,x+dw,y+dh),new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));
        return result;
    }
}
