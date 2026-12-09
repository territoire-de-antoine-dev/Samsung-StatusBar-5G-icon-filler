package com.demo.boldneticons;

import android.app.Activity;
import android.os.Message;
import android.os.SystemClock;
import android.widget.ArrayAdapter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/** Optional read-only diagnostic, scoped exclusively to the supplied Samsung UI APK.
 * Never starts ServiceMode, sends a RIL message or changes the radio.
 * Experimental foreground-only bridge supplies short-lived, filtered screen evidence.
 */
final class SamsungBandProbe {
    static final String PACKAGE="com.sec.android.RilServiceModeApp";
    private static final String TAG="[SexyN78][SamsungProbe] ";
    private static boolean installed;
    static synchronized void install(ClassLoader loader){
        if(installed)return;installed=true;
        try{
            Class<?> activity=Class.forName(PACKAGE+".ServiceModeApp",false,loader);
            Class<?> handler=Class.forName("o2.r",false,loader);
            if(!Activity.class.isAssignableFrom(activity)||!android.os.Handler.class.isAssignableFrom(handler))throw new IllegalStateException("types");
            Method method=handler.getDeclaredMethod("handleMessage",Message.class);
            Field owner=XposedHelpers.findField(handler,"a");
            Field adapter=XposedHelpers.findField(activity,"q");
            if(method.getReturnType()!=void.class||owner.getType()!=activity||!ArrayAdapter.class.isAssignableFrom(adapter.getType()))throw new IllegalStateException("signature");
            XposedBridge.hookMethod(method,new XC_MethodHook(){
                private long lastRead=-1000L;
                private String last="";
                private boolean failed;
                @Override protected void afterHookedMethod(MethodHookParam param){
                    if(failed||param.hasThrowable())return;
                    try{
                        long now=SystemClock.elapsedRealtime();
                        if(now-lastRead<1000L)return;
                        Activity a=(Activity)owner.get(param.thisObject);
                        if(a==null||a.isFinishing()||a.isDestroyed()||!a.hasWindowFocus())return;
                        lastRead=now;
                        Object value=adapter.get(a);
                        if(!(value instanceof ArrayAdapter))return;
                        ArrayAdapter<?> rows=(ArrayAdapter<?>)value;
                        int count=rows.getCount();
                        if(count<=0||count>256)return;
                        SamsungBandSample sample=new SamsungBandSample();
                        for(int i=0;i<count;i++){
                            Object row=rows.getItem(i);
                            if(row instanceof CharSequence)sample.accept((CharSequence)row);
                        }
                        SamsungRadioBridge.publish(a,sample.activeBand(),sample.activeChannel(),now);
                        String report=sample.report();
                        if(!report.equals(last)){last=report;log(report+" ; écran ServiceMode uniquement");}
                    }catch(Throwable failure){failed=true;log("lecture arrêtée : "+failure.getClass().getSimpleName());}
                }
            });
            log("hook de diagnostic installé : o2.r.handleMessage / ArrayAdapter q");
        }catch(Throwable failure){log("signature non compatible : "+failure.getClass().getSimpleName());}
    }
    private static void log(String s){try{XposedBridge.log(TAG+s);}catch(Throwable ignored){}}
}
