package com.demo.boldneticons;

import android.app.BroadcastOptions;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.SystemClock;

/** Foreground ServiceMode experiment only. No modem messages, no phone process hook,
 * no persistent data, no network transmission and no background screen observation. */
final class SamsungRadioBridge {
    static final long MAX_AGE_MS=2500L;
    private static final String ACTION="com.demo.boldneticons.SAMSUNG_SCREEN_SAMPLE_V1";
    interface Listener {void onSample(int band,int channel,long elapsed);}
    static void publish(Context context,int band,int channel,long at){
        if(Build.VERSION.SDK_INT<34||!SamsungBandProbe.PACKAGE.equals(context.getPackageName()))return;
        try{
            Intent i=new Intent(ACTION).setPackage(IconCatalog.SYSTEMUI);
            i.putExtra("band",band).putExtra("channel",channel).putExtra("elapsed",at);
            BroadcastOptions options=BroadcastOptions.makeBasic().setShareIdentityEnabled(true);
            context.sendBroadcast(i,null,options.toBundle());
        }catch(Throwable ignored){} // The diagnostic must never affect ServiceMode.
    }
    static BroadcastReceiver listen(Context context,Handler handler,Listener listener){
        if(Build.VERSION.SDK_INT<34)return null;
        BroadcastReceiver receiver=new BroadcastReceiver(){
            @Override public void onReceive(Context c,Intent i){
                try{
                    if(i==null||!ACTION.equals(i.getAction())||!SamsungBandProbe.PACKAGE.equals(getSentFromPackage()))return;
                    int uid=c.getPackageManager().getPackageUid(SamsungBandProbe.PACKAGE,0);
                    if(uid<0||uid!=getSentFromUid())return;
                    long at=i.getLongExtra("elapsed",-1);
                    if(!N78Policy.fresh(SystemClock.elapsedRealtime(),at,MAX_AGE_MS))return;
                    listener.onSample(i.getIntExtra("band",0),i.getIntExtra("channel",-1),at);
                }catch(Throwable ignored){}
            }
        };
        context.registerReceiver(receiver,new IntentFilter(ACTION),null,handler,Context.RECEIVER_EXPORTED);
        return receiver;
    }
}
