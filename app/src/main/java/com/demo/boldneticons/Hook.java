package com.demo.boldneticons;

import android.app.Application;
import android.content.Context;
import android.graphics.Canvas;
import android.os.Bundle;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.HashMap;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Hook implements IXposedHookLoadPackage {
    static final String TAG="[VzwIcons] ";
    private static boolean applied,hideArrows;
    private static String branding="";
    private static boolean forceAdvanced;
    private static final ThreadLocal<Integer> depth=new ThreadLocal<>();
    private static final String CARRIER="com.android.systemui.statusbar.pipeline.carrier.";
    private static final String MOBILE="com.android.systemui.statusbar.pipeline.mobile.domain.interactor.";
    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if(!IconCatalog.SYSTEMUI.equals(p.packageName)||!IconCatalog.SYSTEMUI.equals(p.processName))return;
        XposedHelpers.findAndHookMethod(Application.class,"attach",Context.class,new XC_MethodHook(){
            @Override protected void afterHookedMethod(MethodHookParam param){
                Context c=(Context)param.args[0];
                if(!IconCatalog.SYSTEMUI.equals(c.getPackageName()))return;
                synchronized(Hook.class){
                    if(applied)return;applied=true;
                    try{
                        Bundle b=c.getContentResolver().call(ConfigProvider.URI,"readStyle",null,null);
                        if(b==null)return;
                        String selected=b.getString("carrier","original");
                        branding="att".equals(selected)?"ATT":"vzw".equals(selected)?"VZW":"tmo".equals(selected)?"TMB":"";
                        hideArrows=b.getBoolean("hideArrows",false);
                        forceAdvanced=b.getBoolean("forceAdvanced",false);
                        if(!branding.isEmpty())installNative(p.classLoader);
                        if(hideArrows)installActivityViewHook();
                    }catch(Throwable t){XposedBridge.log(TAG+"Stock fallback: "+t);}
                }
            }
        });
    }
    private static boolean scoped(){Integer d=depth.get();return d!=null&&d>0;}
    private static void enter(){Integer d=depth.get();depth.set(d==null?1:d+1);}
    private static void leave(){Integer d=depth.get();if(d==null||d<=1)depth.remove();else depth.set(d-1);}
    private static boolean hookScope(ClassLoader cl,String className,String method,boolean typeLambda){
        try{
            Class<?> cls=XposedHelpers.findClass(className,cl);
            int count=0;
            for(Method f:cls.getDeclaredMethods()){
                if(!f.getName().equals(method))continue;
                if(typeLambda&&f.getParameterTypes().length!=1)continue;
                XposedBridge.hookMethod(f,new XC_MethodHook(){
                    @Override protected void beforeHookedMethod(MethodHookParam p){
                        enter();
                        if(!typeLambda)return;
                        try{
                            Object group=XposedHelpers.getObjectField(p.thisObject,"L$0");
                            if(group==null)return;
                            String name=String.valueOf(XposedHelpers.getObjectField(group,"name"));
                            String normalized=name.toLowerCase(java.util.Locale.ROOT);
                            if(normalized.contains("unknown")||normalized.contains("disabled")||normalized.contains("not_default")||normalized.contains("carrier_network_change")||normalized.contains("emergency")||normalized.contains("satellite"))return;
                            // Ask Samsung to consult its actual carrier override table for this group.
                            Object interactor=XposedHelpers.getObjectField(p.thisObject,"this$0");
                            Object resource=XposedHelpers.getObjectField(interactor,"dataIconResource");
                            Object tables=XposedHelpers.getObjectField(resource,"carrierIconOverrides");
                            if(!(tables instanceof Map))return;
                            Object table=((Map<?,?>)tables).get(branding);
                            if(!(table instanceof Map))return;
                            Map<?,?> icons=(Map<?,?>)table;
                            if(forceAdvanced){
                                Class<?> telephony=XposedHelpers.findClass("com.android.settingslib.mobile.TelephonyIcons",cl);
                                Object connected=XposedHelpers.getStaticObjectField(telephony,"NR_5G_CONNECTED");
                                Object advanced=XposedHelpers.getStaticObjectField(telephony,"NR_5G_CONNECTED_PLUS");
                                if(group==connected&&advanced!=null){
                                    String key=String.valueOf(XposedHelpers.getObjectField(advanced,"name"));
                                    if(icons.containsKey(key)){group=advanced;name=key;XposedHelpers.setObjectField(p.thisObject,"L$0",group);}
                                }
                            }
                            if(icons.containsKey(name))XposedHelpers.setBooleanField(p.thisObject,"Z$0",true);
                        }catch(Throwable ignored){}
                    }
                    @Override protected void afterHookedMethod(MethodHookParam p){leave();}
                });
                count++;
            }
            if(count>0)XposedBridge.log(TAG+"Native scope "+className+"."+method+" ("+count+")");
            return count>0;
        }catch(Throwable t){XposedBridge.log(TAG+"Native method unavailable: "+className+"."+method+": "+t);return false;}
    }
    private static void installNative(ClassLoader cl){
        // No global CSC/CarrierFeature changes: overrides exist only inside native RAT icon mapping.
        try{
            Class<?> common=XposedHelpers.findClass(CARRIER+"CommonUtil",cl);
            XposedHelpers.findAndHookMethod(common,"getIconBranding",int.class,new XC_MethodHook(){
                @Override protected void beforeHookedMethod(MethodHookParam p){if(scoped())p.setResult(branding);}
            });
            Class<?> mediator=XposedHelpers.findClass(CARRIER+"CarrierInfraMediatorImpl",cl);
            Class<?> values=XposedHelpers.findClass(CARRIER+"CarrierInfraMediator$Values",cl);
            XposedHelpers.findAndHookMethod(mediator,"get",values,int.class,Object[].class,new XC_MethodHook(){
                @Override protected void beforeHookedMethod(MethodHookParam p){
                    if(scoped()&&p.args[0] instanceof Enum&&"ICON_BRANDING".equals(((Enum<?>)p.args[0]).name()))p.setResult(branding);
                }
            });
        }catch(Throwable t){XposedBridge.log(TAG+"Native branding unavailable; stock retained: "+t);return;}
        boolean group=hookScope(cl,MOBILE+"MobileIconInteractorImpl$networkTypeIconGroup$1","invokeSuspend",true);
        if(group){
            hookScope(cl,MOBILE+"MobileDataIconResource","mapIconSets",false);
            hookScope(cl,MOBILE+"MobileIconInteractorImpl$updatedMobileIconMapping$1","invokeSuspend",false);
            XposedBridge.log(TAG+"Native carrier tables enabled: "+branding+"; no bitmap or layout scaling");
        }else XposedBridge.log(TAG+"Native pipeline incompatible; stock icons retained");
        // Preserve the actual maximum and current signal level. Samsung selects its original
        // four/five-level resource family itself, including native no-service and emergency states.
        try{
            Class<?> signal=XposedHelpers.findClass("com.android.systemui.statusbar.pipeline.mobile.ui.util.MobileSignalIconResource",cl);
            XposedHelpers.findAndHookMethod(signal,"getMobileSignalIconGroup",int.class,int.class,boolean.class,new XC_MethodHook(){
                private boolean logged;
                @Override protected void afterHookedMethod(MethodHookParam p){
                    if(!logged&&p.getResult() instanceof int[]){logged=true;XposedBridge.log(TAG+"Native signal family: "+((int[])p.getResult()).length+" states; actual levels unchanged");}
                }
            });
        }catch(Throwable t){XposedBridge.log(TAG+"Signal pipeline diagnostic unavailable; stock signal retained");}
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
}
