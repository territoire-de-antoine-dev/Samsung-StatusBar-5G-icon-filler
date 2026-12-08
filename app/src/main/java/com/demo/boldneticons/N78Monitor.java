package com.demo.boldneticons;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.telephony.*;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import de.robv.android.xposed.XposedBridge;

/** API 31+: event-only observer of the one active data SIM. No modem writes or refresh requests. */
final class N78Monitor {
    private static final String TAG="[SexyN78] ";
    private final Context context;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final WeakHashMap<Drawable,Boolean> views=new WeakHashMap<>();
    private final Runnable expiry=()->evaluate("expiration");
    private volatile boolean active;
    private boolean stopped,eligible,connected;
    private int sub=-1,physical=N78Policy.UNKNOWN,cell=N78Policy.UNKNOWN;
    private long physicalAt=-1,cellAt=-1;
    private String lastLog="";
    private TelephonyManager base,pinned;
    private SubscriptionManager subscriptions;
    private SubscriptionManager.OnSubscriptionsChangedListener subscriptionListener;
    private ActiveData activeData;
    private State state;
    private Physical channels;
    private Cells cells;
    private boolean stateRegistered,physicalRegistered,cellRegistered;
    N78Monitor(Context c){context=c;}
    boolean isN78Active(){return active;}
    void track(Drawable d){synchronized(views){views.put(d,Boolean.TRUE);}}
    void start(){main.post(()->guard("start",()->{
        base=context.getSystemService(TelephonyManager.class);
        subscriptions=context.getSystemService(SubscriptionManager.class);
        if(base==null||subscriptions==null){stop("service indisponible");return;}
        subscriptionListener=new SubscriptionManager.OnSubscriptionsChangedListener(){
            @Override public void onSubscriptionsChanged(){guard("subscriptions",()->bind());}
        };
        subscriptions.addOnSubscriptionsChangedListener(context.getMainExecutor(),subscriptionListener);
        activeData=new ActiveData();
        base.registerTelephonyCallback(context.getMainExecutor(),activeData);
        bind();
    }));}
    private final class ActiveData extends TelephonyCallback implements TelephonyCallback.ActiveDataSubscriptionIdListener{
        @Override public void onActiveDataSubscriptionIdChanged(int ignored){guard("active data",()->bind());}
    }
    private void bind(){
        List<SubscriptionInfo> list=subscriptions.getActiveSubscriptionInfoList();
        int id=SubscriptionManager.getActiveDataSubscriptionId();
        // Resources are shared by all SIMs; never apply a global radio state to dual-SIM icons.
        boolean ok=list!=null&&list.size()==1&&id>=0&&list.get(0).getSubscriptionId()==id;
        if(ok&&eligible&&id==sub)return;
        if(!ok&&!eligible&&sub==-1){evaluate("SIM non unique / données indisponibles");return;}
        clearRadio();
        if(!ok){evaluate("SIM non unique / données indisponibles");return;}
        eligible=true;sub=id;pinned=base.createForSubscriptionId(id);
        state=new State();channels=new Physical();cells=new Cells();
        // Separate registrations: denial of precise phone state must not discard CellInfo.
        stateRegistered=register(state,"état data");
        physicalRegistered=register(channels,"PhysicalChannelConfig");
        cellRegistered=register(cells,"CellInfo");
        if(!stateRegistered||(!physicalRegistered&&!cellRegistered)){
            stop("permissions radio insuffisantes");return;
        }
        log("Observateur actif : SIM data unique ; PCC="+physicalRegistered+" CellInfo="+cellRegistered);
        evaluate("attente mesure");
    }
    private boolean register(TelephonyCallback cb,String label){
        try{pinned.registerTelephonyCallback(context.getMainExecutor(),cb);return true;}
        catch(Throwable t){log(label+" indisponible : "+t.getClass().getSimpleName());return false;}
    }
    private void unregister(TelephonyManager tm,TelephonyCallback cb){
        if(tm!=null&&cb!=null)try{tm.unregisterTelephonyCallback(cb);}catch(Throwable ignored){}
    }
    private void clearEvidence(){physical=cell=N78Policy.UNKNOWN;physicalAt=cellAt=-1;main.removeCallbacks(expiry);}
    private void clearRadio(){
        eligible=false;connected=false;sub=-1;clearEvidence();
        State s=state;Physical p=channels;Cells c=cells;
        state=null;channels=null;cells=null;
        if(stateRegistered)unregister(pinned,s);
        if(physicalRegistered)unregister(pinned,p);
        if(cellRegistered)unregister(pinned,c);
        stateRegistered=physicalRegistered=cellRegistered=false;pinned=null;
        setActive(false);
    }
    private final class State extends TelephonyCallback implements TelephonyCallback.DataConnectionStateListener,TelephonyCallback.ServiceStateListener{
        @Override public void onDataConnectionStateChanged(int connection,int networkType){
            guard("data",()->{
                if(state!=this)return;
                connected=connection==TelephonyManager.DATA_CONNECTED;
                if(!connected)clearEvidence();
                // Do not require NR as the data RAT: LTE is valid for NSA.
                if(networkType!=TelephonyManager.NETWORK_TYPE_LTE&&networkType!=TelephonyManager.NETWORK_TYPE_NR&&networkType!=TelephonyManager.NETWORK_TYPE_UNKNOWN)clearEvidence();
                evaluate("data");
            });
        }
        @Override public void onServiceStateChanged(ServiceState service){
            guard("service",()->{
                if(state!=this||service==null)return;
                if(service.getState()==ServiceState.STATE_POWER_OFF||service.getState()==ServiceState.STATE_EMERGENCY_ONLY){
                    connected=false;clearEvidence();evaluate("service indisponible");
                }
            });
        }
    }
    private final class Physical extends TelephonyCallback implements TelephonyCallback.PhysicalChannelConfigListener{
        @Override public void onPhysicalChannelConfigChanged(List<PhysicalChannelConfig> list){
            guard("PCC",()->{
                if(channels!=this)return;
                boolean nr=false,unknown=false,ambiguous=false,match=false;
                if(list==null||list.isEmpty()){physical=N78Policy.UNKNOWN;physicalAt=-1;cell=N78Policy.UNKNOWN;cellAt=-1;evaluate("PCC vide");return;}
                for(PhysicalChannelConfig p:list){
                    if(p==null||p.getNetworkType()!=TelephonyManager.NETWORK_TYPE_NR||!N78Policy.serving(p.getConnectionStatus()))continue;
                    nr=true;
                    int result=N78Policy.band(new int[]{p.getBand()},p.getDownlinkChannelNumber(),p.getDownlinkFrequencyKhz());
                    match|=result==N78Policy.MATCH;unknown|=result==N78Policy.UNKNOWN;ambiguous|=result==N78Policy.AMBIGUOUS;
                }
                physical=match?N78Policy.MATCH:!nr?N78Policy.ABSENT:unknown?N78Policy.UNKNOWN:ambiguous?N78Policy.AMBIGUOUS:N78Policy.OTHER;
                physicalAt=SystemClock.elapsedRealtime();
                if(physical==N78Policy.ABSENT||physical==N78Policy.OTHER){cell=N78Policy.UNKNOWN;cellAt=-1;}
                evaluate("PCC");
            });
        }
    }
    private final class Cells extends TelephonyCallback implements TelephonyCallback.CellInfoListener{
        @Override public void onCellInfoChanged(List<CellInfo> list){
            guard("CellInfo",()->{
                if(cells!=this)return;
                long now=SystemClock.elapsedRealtime(),stamp=-1,matchStamp=-1;
                boolean nr=false,ambiguous=false,unknown=false,match=false;
                if(list!=null)for(CellInfo raw:list){
                    if(!(raw instanceof CellInfoNr)||!N78Policy.serving(raw.getCellConnectionStatus()))continue;
                    long at=raw.getTimestampMillis();
                    if(!N78Policy.fresh(now,at,N78Policy.CELL_MAX_AGE_MS))continue;
                    nr=true;stamp=Math.max(stamp,at);
                    CellIdentityNr identity=(CellIdentityNr)((CellInfoNr)raw).getCellIdentity();
                    int result=N78Policy.band(identity.getBands(),identity.getNrarfcn(),0);
                    if(result==N78Policy.MATCH){match=true;matchStamp=Math.max(matchStamp,at);}
                    ambiguous|=result==N78Policy.AMBIGUOUS;unknown|=result==N78Policy.UNKNOWN;
                }
                cell=match?N78Policy.MATCH:!nr?N78Policy.ABSENT:unknown?N78Policy.UNKNOWN:ambiguous?N78Policy.AMBIGUOUS:N78Policy.OTHER;
                cellAt=match?matchStamp:stamp;
                evaluate("CellInfo");
            });
        }
    }
    private void evaluate(String why){
        long now=SystemClock.elapsedRealtime();
        if(!N78Policy.fresh(now,physicalAt,N78Policy.PHYSICAL_MAX_AGE_MS)){physical=N78Policy.UNKNOWN;physicalAt=-1;}
        if(!N78Policy.fresh(now,cellAt,N78Policy.CELL_MAX_AGE_MS)){cell=N78Policy.UNKNOWN;cellAt=-1;}
        boolean next=!stopped&&N78Policy.active(eligible,connected,now,physical,physicalAt,cell,cellAt);
        setActive(next);
        String msg="n78="+next+" ; data="+connected+" ; SIM unique="+eligible+" ; PCC="+N78Policy.label(physical)+" ; CellInfo="+N78Policy.label(cell);
        if(!msg.equals(lastLog)){lastLog=msg;log(msg+" ; "+why);}
        // One expiration at a time; no polling and no modem refresh.
        main.removeCallbacks(expiry);
        long deadline=Long.MAX_VALUE;
        if(physicalAt>=0)deadline=Math.min(deadline,physicalAt+N78Policy.PHYSICAL_MAX_AGE_MS);
        if(cellAt>=0)deadline=Math.min(deadline,cellAt+N78Policy.CELL_MAX_AGE_MS);
        if(deadline!=Long.MAX_VALUE&&!stopped)main.postDelayed(expiry,Math.max(1,deadline-now));
    }
    private void setActive(boolean next){
        if(active==next)return;active=next;
        ArrayList<Drawable> targets;
        synchronized(views){targets=new ArrayList<>(views.keySet());}
        for(Drawable d:targets)if(d!=null)try{d.invalidateSelf();}catch(Throwable ignored){}
        log("Rendu : "+(next?"avancé":"normal")+" ; "+targets.size()+" drawables vivants");
    }
    void renderFailure(){main.post(()->stop("drawable incompatible"));}
    private void guard(String source,Runnable work){
        if(stopped)return;
        try{work.run();}catch(Throwable t){stop(source+" : "+t.getClass().getSimpleName());}
    }
    private void stop(String why){
        if(stopped)return;stopped=true;
        clearRadio();
        unregister(base,activeData);activeData=null;
        if(subscriptions!=null&&subscriptionListener!=null)try{subscriptions.removeOnSubscriptionsChangedListener(subscriptionListener);}catch(Throwable ignored){}
        subscriptionListener=null;main.removeCallbacks(expiry);
        log("Mode n78 désactivé pour ce processus : "+why);
    }
    private static void log(String s){try{XposedBridge.log(TAG+s);}catch(Throwable ignored){}}
}
