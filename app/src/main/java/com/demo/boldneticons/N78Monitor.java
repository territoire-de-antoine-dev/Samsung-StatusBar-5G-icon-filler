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
    private final boolean allowFreeRange;
    private boolean highAllowed,physicalNr,physicalHigh;
    private long serviceAt=-1,lossAt=-1,regAt=-1;
    private int nrState=-1,nrRange=-1,nrLink=N78Policy.NR_UNKNOWN,regBand=N78Policy.UNKNOWN;
    private int psRat=-1,displayRat=-1,displayOverride=-1;
    private boolean homeFree;
    private java.lang.reflect.Method rangeGetter,stateGetter,nriGetter,pccRangeGetter;
    private boolean gettersChecked;
    private String lastService="";
    private final Handler main=new Handler(Looper.getMainLooper());
    private final WeakHashMap<Drawable,Boolean> views=new WeakHashMap<>();
    private final Runnable expiry=()->guard("expiration",()->evaluate("expiration"));
    private volatile int mode;
    private int nrCountForLabel, n28CountForLabel, lteBandsForLabel, lteChannelsForLabel, wideForLabel, lowForLabel;
    private long labelAt=-1;
    private volatile long activeUntil=-1;
    private int lastNrPci=-1;
    private boolean lastNrPresent;
    private boolean stopped,eligible,connected;
    private int sub=-1,physical=N78Policy.UNKNOWN,cell=N78Policy.UNKNOWN;
    private long physicalAt=-1,cellAt=-1;
    private String lastLog="",lastPccDetails="";
    private TelephonyManager base,pinned;
    private SubscriptionManager subscriptions;
    private SubscriptionManager.OnSubscriptionsChangedListener subscriptionListener;
    private ActiveData activeData;
    private State state;
    private Physical channels;
    private Cells cells;
    private Display display;
    private boolean stateRegistered,physicalRegistered,cellRegistered,displayRegistered;
    N78Monitor(Context c,boolean allowFreeRange){context=c;this.allowFreeRange=allowFreeRange;}
    int currentMode(){return N78Policy.displayActive(mode!=RadioLabelPolicy.NORMAL,SystemClock.elapsedRealtime(),activeUntil)?mode:RadioLabelPolicy.NORMAL;}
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
        state=new State();channels=new Physical();cells=new Cells();display=new Display();
        // Separate registrations: denial of precise phone state must not discard CellInfo.
        stateRegistered=register(state,"état data");
        physicalRegistered=register(channels,"PhysicalChannelConfig");
        cellRegistered=register(cells,"CellInfo");
        displayRegistered=register(display,"DisplayInfo");
        if(!stateRegistered){
            stop("permissions radio insuffisantes");return;
        }
        log("Observateur actif : SIM data unique ; PCC="+physicalRegistered+" CellInfo="+cellRegistered+" DisplayInfo="+displayRegistered);
        evaluate("attente mesure");
    }
    private boolean register(TelephonyCallback cb,String label){
        try{pinned.registerTelephonyCallback(context.getMainExecutor(),cb);return true;}
        catch(Throwable t){log(label+" indisponible : "+t.getClass().getSimpleName());return false;}
    }
    private void unregister(TelephonyManager tm,TelephonyCallback cb){
        if(tm!=null&&cb!=null)try{tm.unregisterTelephonyCallback(cb);}catch(Throwable ignored){}
    }
    private void clearService(){
        highAllowed=false;homeFree=false;serviceAt=regAt=-1;
        nrState=nrRange=psRat=-1;nrLink=N78Policy.NR_UNKNOWN;regBand=N78Policy.UNKNOWN;
    }
    private void clearEvidence(){
        physical=cell=N78Policy.UNKNOWN;physicalNr=false;physicalHigh=false;physicalAt=cellAt=-1;
        lastNrPci=-1;lastNrPresent=false;
        nrCountForLabel=n28CountForLabel=lteBandsForLabel=lteChannelsForLabel=wideForLabel=lowForLabel=0;labelAt=-1;
        clearService();main.removeCallbacks(expiry);
    }
    /** Invalidate older positives permanently. Their expiry must not revive UC. */
    private void invalidateOlder(long at){
        // Clear all existing samples through this event. Permit the new sample
        // itself at this timestamp; never move a previous true disconnect backwards.
        lossAt=Math.max(lossAt,at-1);
        if(physicalAt<=at){physical=N78Policy.UNKNOWN;physicalNr=false;physicalHigh=false;physicalAt=-1;}
        if(cellAt<=at){cell=N78Policy.UNKNOWN;cellAt=-1;}
        if(regAt<=at){regBand=N78Policy.UNKNOWN;regAt=-1;}
        // ServiceState is change-based connection context, not band evidence.
        // Keep it across PCC changes; only an actual service/data loss clears it.
    }
    private void recordLoss(){
        lossAt=SystemClock.elapsedRealtime();
        physical=cell=N78Policy.UNKNOWN;physicalNr=false;physicalHigh=false;physicalAt=cellAt=regAt=-1;
        regBand=N78Policy.UNKNOWN;highAllowed=false;
    }
    private void clearRadio(){
        eligible=false;connected=false;sub=-1;clearEvidence();lossAt=-1;displayRat=displayOverride=-1;lastService="";lastPccDetails="";
        State s=state;Physical p=channels;Cells c=cells;
        Display d=display;
        state=null;channels=null;cells=null;display=null;
        if(displayRegistered)unregister(pinned,d);
        if(stateRegistered)unregister(pinned,s);
        if(physicalRegistered)unregister(pinned,p);
        if(cellRegistered)unregister(pinned,c);
        stateRegistered=physicalRegistered=cellRegistered=displayRegistered=false;pinned=null;
        setMode(RadioLabelPolicy.NORMAL);
    }
    private final class State extends TelephonyCallback implements TelephonyCallback.DataConnectionStateListener,TelephonyCallback.ServiceStateListener{
        @Override public void onDataConnectionStateChanged(int connection,int networkType){
            guard("data",()->{
                if(state!=this)return;
                // Do not require NR as the data RAT: LTE is valid for NSA.
                // Keep the connection gate closed for legacy RATs even if an old NR callback follows.
                connected=connection==TelephonyManager.DATA_CONNECTED&&N78Policy.dataRatEligible(networkType);
                if(!connected){clearEvidence();lossAt=SystemClock.elapsedRealtime();}
                evaluate("data");
            });
        }
        @Override public void onServiceStateChanged(ServiceState service){
            guard("service",()->{
                if(state!=this||service==null)return;
                if(service.getState()==ServiceState.STATE_POWER_OFF||service.getState()==ServiceState.STATE_EMERGENCY_ONLY){
                    connected=false;clearEvidence();lossAt=SystemClock.elapsedRealtime();evaluate("service indisponible");return;
                }
                readService(service);
                evaluate("ServiceState");
            });
        }
    }
    // The display callback is corroboration / diagnostics only. NSA availability
    // and carrier-controlled advanced icons cannot identify a band or prove an NR leg.
    private final class Display extends TelephonyCallback implements TelephonyCallback.DisplayInfoListener{
        @Override public void onDisplayInfoChanged(TelephonyDisplayInfo info){
            guard("DisplayInfo",()->{
                if(display!=this||info==null)return;
                int rat=info.getNetworkType(),override=info.getOverrideNetworkType();
                if(rat==displayRat&&override==displayOverride)return;
                boolean downgraded=N78Policy.indicates5g(displayRat,displayOverride)&&!N78Policy.indicates5g(rat,override);
                displayRat=rat;displayOverride=override;
                if(downgraded&&physicalHigh&&physical!=N78Policy.MATCH){
                    invalidateOlder(SystemClock.elapsedRealtime());
                    log("Repli normal : disparition de l'indication 5G, PCC déduit révoqué");
                }
                evaluate("DisplayInfo (indication seulement)");
            });
        }
    }
    // Public method lookup only; no accessibility override or hidden-API exemption.
    private static java.lang.reflect.Method getter(Class<?> owner,String name){
        try{
            java.lang.reflect.Method method=owner.getMethod(name);
            return method.getReturnType()==int.class?method:null;
        }catch(Throwable ignored){return null;}
    }
    private void resolveGetters(){
        if(gettersChecked)return;gettersChecked=true;
        rangeGetter=getter(ServiceState.class,"getNrFrequencyRange");
        stateGetter=getter(ServiceState.class,"getNrState");
        nriGetter=getter(NetworkRegistrationInfo.class,"getNrState");
        pccRangeGetter=getter(PhysicalChannelConfig.class,"getFrequencyRange");
        log("Getters : SS_RANGE="+(rangeGetter!=null)+" SS_NR="+(stateGetter!=null)+" NRI_NR="+(nriGetter!=null)+" PCC_RANGE="+(pccRangeGetter!=null));
    }
    private int readGetter(java.lang.reflect.Method method,Object target){
        if(method==null||target==null)return -1;
        try{Object value=method.invoke(target);return value instanceof Integer?(Integer)value:-1;}
        catch(Throwable ignored){return -1;}
    }
    private static int nrValue(int n){return n>=0&&n<=3?n:-1;}
    private void readService(ServiceState service){
        resolveGetters();
        long now=SystemClock.elapsedRealtime();
        int ssNr=nrValue(readGetter(stateGetter,service)),nriNr=-1;
        nrRange=readGetter(rangeGetter,service);
        psRat=-1;regBand=N78Policy.UNKNOWN;regAt=-1;
        NetworkRegistrationInfo ps=null;
        try{
            // API 30+: only packet-switched cellular registration, not voice or IWLAN.
            for(NetworkRegistrationInfo info:service.getNetworkRegistrationInfoList()){
                if(info!=null&&(info.getDomain()&NetworkRegistrationInfo.DOMAIN_PS)!=0
                    &&info.getTransportType()==AccessNetworkConstants.TRANSPORT_TYPE_WWAN){
                    ps=info;break;
                }
            }
        }catch(Throwable ignored){}
        boolean psKnown=false,psRegistered=false,psRoaming=false;
        String plmn=null;
        if(ps!=null)try{
            psRegistered=ps.isRegistered();psKnown=true;psRat=ps.getAccessNetworkTechnology();
            nriNr=nrValue(readGetter(nriGetter,ps));psRoaming=ps.isRoaming();
            if(psRegistered&&psRat==TelephonyManager.NETWORK_TYPE_NR){
                CellIdentity identity=ps.getCellIdentity();
                if(identity instanceof CellIdentityNr){
                    CellIdentityNr nr=(CellIdentityNr)identity;
                    regBand=N78Policy.band(nr.getBands(),nr.getNrarfcn(),0);regAt=now;
                }
            }
            plmn=ps.getRegisteredPlmn();
        }catch(Throwable ignored){}
        // If two explicit reports disagree, refuse the connected inference.
        nrState=nriNr>=0?nriNr:ssNr;
        if(nriNr>=0&&ssNr>=0&&nriNr!=ssNr)nrState=0;
        int previousLink=nrLink;
        nrLink=N78Policy.link(psKnown,psRegistered,psRat,nrState);
        serviceAt=now;
        if(nrLink==N78Policy.NR_DOWN){
            // Repeated LTE-only service notifications must not erase a valid LTE CA snapshot.
            if(previousLink!=N78Policy.NR_DOWN||physicalNr){
                boolean lteOnly=labelAt>lossAt&&nrCountForLabel==0&&N78Policy.lte(psRat);
                recordLoss();if(lteOnly)labelAt=now;
            }
        }
        else if(nrRange==1||nrRange==2||nrRange==4||regBand==N78Policy.OTHER){
            invalidateOlder(now);
            // Keep the new negative service observation for the veto/logs.
            serviceAt=now;
        }
        homeFree=false;
        try{
            if(plmn==null||plmn.isEmpty())plmn=service.getOperatorNumeric();
            boolean inService=psKnown?psRegistered:service.getState()==ServiceState.STATE_IN_SERVICE;
            homeFree=pinned!=null&&!psRoaming&&!service.getRoaming()&&inService
                &&"20815".equals(pinned.getSimOperator())&&"20815".equals(plmn)
                &&"fr".equalsIgnoreCase(pinned.getNetworkCountryIso());
        }catch(Throwable ignored){}
        highAllowed=allowFreeRange&&homeFree&&nrLink==N78Policy.NR_UP&&nrRange==3;
        String snapshot="ServiceState : SS_NR="+ssNr+" NRI_NR="+nriNr+" PS_RAT="+psRat+
            " NR_RANGE="+nrRange+" NR_LINK="+nrLink+" Free France="+homeFree+" ; repli="+allowFreeRange;
        if(!snapshot.equals(lastService)){lastService=snapshot;log(snapshot);}
    }
    private final class Physical extends TelephonyCallback implements TelephonyCallback.PhysicalChannelConfigListener{
        @Override public void onPhysicalChannelConfigChanged(List<PhysicalChannelConfig> list){
            guard("PCC",()->{
                if(channels!=this)return;
                resolveGetters();
                boolean nr=false,unknown=false,ambiguous=false,match=false,other=false,allHigh=true;
                int nrCount=0,pci=-1;
                boolean narrow=false;
                StringBuilder details=new StringBuilder();
                long now=SystemClock.elapsedRealtime();
                if(list==null||list.isEmpty()){
                    nrCountForLabel=n28CountForLabel=lteBandsForLabel=lteChannelsForLabel=wideForLabel=lowForLabel=0;labelAt=now;
                    if(lastNrPresent)invalidateOlder(now);
                    lastNrPresent=false;lastNrPci=-1;
                    physical=N78Policy.ABSENT;physicalNr=false;physicalHigh=false;physicalAt=now;
                    evaluate("PCC vide : ancienne preuve révoquée");return;
                }
                java.util.HashSet<Integer> lteBands=new java.util.HashSet<>(),lteChannels=new java.util.HashSet<>();
                int n28=0,wide=0,low=0;
                for(PhysicalChannelConfig p:list){
                    if(p==null||!N78Policy.serving(p.getConnectionStatus()))continue;
                    if(p.getNetworkType()==TelephonyManager.NETWORK_TYPE_LTE){int b=p.getBand(),c=p.getDownlinkChannelNumber();if(b>0&&b<=256)lteBands.add(b);if(c>=0&&c<=262143)lteChannels.add(c);continue;}
                    if(p.getNetworkType()!=TelephonyManager.NETWORK_TYPE_NR)continue;
                    nr=true;nrCount++;
                    int band=p.getBand(),channel=p.getDownlinkChannelNumber(),frequency=p.getDownlinkFrequencyKhz();
                    if(RadioLabelPolicy.isN28(band,channel,frequency))n28++;
                    int range=readGetter(pccRangeGetter,p);
                    int bw=p.getCellBandwidthDownlinkKhz();
                    if(RadioLabelPolicy.wideHigh(band,channel,frequency,range,bw))wide++;
                    if(RadioLabelPolicy.lowNarrow(band,channel,frequency,range,bw))low++;
                    narrow|=N78Policy.narrowFreeCarrier(bw);
                    // PCI may be redacted by Android; it is only a local handover hint.
                    int value=p.getPhysicalCellId();
                    if(nrCount==1&&value>=0&&value<=1007)pci=value;else pci=-1;
                    if(details.length()<256)details.append("band=").append(band).append(" arfcn=").append(channel).append(" kHz=").append(frequency).append(" PCC_RANGE=").append(range).append(" BW_KHZ=").append(bw).append(" ; ");
                    int result=N78Policy.physicalBand(band,channel,frequency,range);
                    allHigh&=range==3;other|=result==N78Policy.OTHER;
                    match|=result==N78Policy.MATCH;unknown|=result==N78Policy.UNKNOWN;ambiguous|=result==N78Policy.AMBIGUOUS;
                }
                boolean changed=N78Policy.changedCell(lastNrPci,pci);
                boolean lost=lastNrPresent&&!nr;
                boolean nextHigh=nr&&allHigh&&!other&&!narrow;
                // A narrow or incompatible new NR carrier revokes all old positive
                // band samples, even if its own precise band is hidden.
                boolean revoke=lost||N78Policy.revokePcc(physicalHigh,nr,nextHigh,!match&&narrow,!match&&other,changed);
                if(revoke){
                    invalidateOlder(now);
                    log("PCC : ancienne preuve révoquée ("+(changed?"changement de cellule":lost?"NR omise":other?"autre bande":narrow?"NR étroite":"HIGH disparu")+")");
                }
                lastNrPci=pci;lastNrPresent=nr;
                // A narrow serving carrier with no explicit n78 proof is a veto for the Free inference.
                physical=match?N78Policy.MATCH:!nr?N78Policy.ABSENT:(other||narrow)?N78Policy.OTHER:unknown?N78Policy.UNKNOWN:ambiguous?N78Policy.AMBIGUOUS:N78Policy.OTHER;
                physicalHigh=nextHigh;
                String summary=nr?details.toString():"aucune NR servante rapportée";
                if(!summary.equals(lastPccDetails)){lastPccDetails=summary;log("PCC brut (sans identifiant) : "+summary);}
                physicalNr=nr;physicalAt=now;
                nrCountForLabel=nrCount;n28CountForLabel=n28;lteBandsForLabel=lteBands.size();lteChannelsForLabel=lteChannels.size();wideForLabel=wide;lowForLabel=low;labelAt=now;
                // Latest serving PCC can use unchanged connected/home-network context.
                // No prior band observation is carried into a new PCC.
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
                if(cell==N78Policy.OTHER&&cellAt>=0){
                    long negativeAt=cellAt;
                    invalidateOlder(negativeAt);
                    cell=N78Policy.OTHER;cellAt=negativeAt;
                }
                evaluate("CellInfo");
            });
        }
    }
    private void evaluate(String why){
        long now=SystemClock.elapsedRealtime();
        // PCC describes the last delivered carrier configuration. No age-based
        // removal: the next PCC, handover, disconnection or contradictory report
        // replaces/revokes it. CellInfo and registration identity still expire.
        if(!N78Policy.fresh(now,cellAt,N78Policy.CELL_MAX_AGE_MS)){cell=N78Policy.UNKNOWN;cellAt=-1;}
        // Expire only the registered NR identity, not stable registration context.
        if(!N78Policy.fresh(now,regAt,N78Policy.RANGE_MAX_AGE_MS)){regBand=N78Policy.UNKNOWN;regAt=-1;}
        int decision=stopped?N78Policy.NORMAL:N78Policy.decision(eligible,connected,now,
            physical,physicalAt,physicalNr,cell,cellAt,regBand,regAt,nrLink,nrRange,highAllowed,serviceAt,lossAt,physicalHigh);
        boolean exact=decision!=N78Policy.NORMAL&&!N78Policy.inferred(decision);
        boolean labelCurrent=labelAt>=0&&labelAt<=now&&labelAt>lossAt;
        boolean wide=physicalNr&&RadioLabelPolicy.freeWide(homeFree,labelCurrent,nrCountForLabel,wideForLabel,nrLink,nrRange);
        boolean low=RadioLabelPolicy.freeLow(homeFree,labelCurrent,nrCountForLabel,lowForLabel,nrLink,nrRange);
        boolean next=exact||wide;
        int chosen=RadioLabelPolicy.choose(!stopped&&eligible&&connected,next,
            labelCurrent?nrCountForLabel:0,labelCurrent?(low?1:n28CountForLabel):0,
            labelCurrent?lteBandsForLabel:0,labelCurrent?lteChannelsForLabel:0,
            nrLink,psRat,labelCurrent&&labelAt>lossAt);
        activeUntil=chosen==RadioLabelPolicy.ADVANCED?(exact?N78Policy.deadline(decision,physicalAt,cellAt,regAt,serviceAt):N78Policy.UNTIL_NEXT_EVENT):chosen==RadioLabelPolicy.EVOLUTION?N78Policy.UNTIL_NEXT_EVENT:-1;
        setMode(chosen);
        String proof=exact?"confirmée":wide||low?"déduite (Free, plage et largeur)":"non confirmée";
        String msg="label="+chosen+" ; n78="+next+" ; source="+(wide&&!exact?"FREE_WIDE_HIGH":low?"FREE_LOW_10MHZ":N78Policy.source(decision))+" ; preuve="+proof+
            " ; PCC_NR_COUNT="+nrCountForLabel+" ; WIDE_HIGH="+wideForLabel+" ; LOW_10="+lowForLabel+
            " ; data="+connected+" ; SIM unique="+eligible+" ; PCC="+N78Policy.label(physical)+
            " ; CellInfo="+N78Policy.label(cell)+" ; NR_STATE="+nrState+" ; NR_RANGE="+nrRange+
            " ; NR_LINK="+nrLink+" ; PCC_HIGH="+physicalHigh+" ; DISPLAY="+displayRat+"/"+displayOverride;
        if(!msg.equals(lastLog)){lastLog=msg;log(msg+" ; "+why+" ; PCC_AGE_MS="+(physicalAt<0?-1:now-physicalAt)+" ; SS_AGE_MS="+(serviceAt<0?-1:now-serviceAt)+" ; VALIDITE="+(activeUntil==N78Policy.UNTIL_NEXT_EVENT?"jusqu’au prochain événement":activeUntil<0?"aucune":Math.max(0,activeUntil-now)+" ms"));}
        // A single expiration runnable, no periodic calls. Display events never renew evidence.
        main.removeCallbacks(expiry);
        long deadline=Long.MAX_VALUE;
        // Explicit PCC has no timer; coarse inferred HIGH has a finite lease.
        if(decision==N78Policy.PCC_RANGE_INFERRED)deadline=Math.min(deadline,activeUntil);
        if(cellAt>=0)deadline=Math.min(deadline,cellAt+N78Policy.CELL_MAX_AGE_MS);
        if(regAt>=0)deadline=Math.min(deadline,regAt+N78Policy.RANGE_MAX_AGE_MS);
        if(deadline!=Long.MAX_VALUE&&!stopped)main.postDelayed(expiry,Math.max(1,deadline-now));
    }
    private void setMode(int next){
        if(next==RadioLabelPolicy.NORMAL)activeUntil=-1;
        if(mode==next)return;mode=next;
        ArrayList<Drawable> targets;
        synchronized(views){targets=new ArrayList<>(views.keySet());}
        int swapped=0;
        for(Drawable d:targets)if(d instanceof N78Drawable)try{
            if(((N78Drawable)d).refresh(next))swapped++;
            // Keep weak references even after swaps: One UI may reuse old instances.
            // No strong retention and no drawing-time registration.
        }catch(Throwable ignored){}
        log("Rendu : "+(next==RadioLabelPolicy.ADVANCED?"avancé":next==RadioLabelPolicy.EVOLUTION?"5Ge":"normal")+" ; "+targets.size()+" drawables vivants ; "+swapped+" vues actualisées (géométrie 4.8.1)");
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
