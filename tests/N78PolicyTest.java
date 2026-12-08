package com.demo.boldneticons;
import static com.demo.boldneticons.N78Policy.*;
public final class N78PolicyTest {
    private static final long NOW=1000000L;
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    private static int d(int p,long pt,boolean pn,int c,long ct,int r,long rt,int link,int range,boolean allow,long st,long lost){
        return decision(true,true,NOW,p,pt,pn,c,ct,r,rt,link,range,allow,st,lost);
    }
    public static void main(String[] args){
        long t=NOW-10;
        check(band(new int[]{78},643392,3650880)==MATCH,"n78");
        check(band(new int[]{78},0,0)==MATCH,"explicit band");
        check(band(new int[]{28},155000,0)==OTHER,"n28");
        check(band(new int[]{77},643392,0)==OTHER,"n77 overlap");
        check(band(new int[]{78,77},643392,0)==AMBIGUOUS,"multiband");
        check(band(new int[]{0},643392,0)==AMBIGUOUS,"ARFCN not unique");
        check(band(new int[]{0},0,3500000)==AMBIGUOUS,"frequency not unique");
        check(band(new int[]{78},155000,0)==UNKNOWN,"contradiction");
        check(band(new int[]{0},0,0)==UNKNOWN,"Samsung zeros");
        check(serving(1)&&serving(2)&&!serving(0)&&!serving(Integer.MAX_VALUE),"secondary");
        check(dataRatEligible(13)&&dataRatEligible(19)&&dataRatEligible(20)&&!dataRatEligible(15),"RAT");
        check(link(true,true,13,3)==NR_UP&&link(true,true,20,0)==NR_UP,"NSA and SA");
        check(link(true,true,13,2)==NR_DOWN&&link(true,false,13,3)==NR_DOWN,"availability not connection");
        check(link(false,false,-1,-1)==NR_UNKNOWN,"unknown");
        check(!rangeHigh(true,true,3)&&!rangeHigh(false,true,3)&&!rangeHigh(true,false,3)&&!rangeHigh(true,true,1),"range opt-in");
        check(d(ABSENT,t,false,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,-1)==NORMAL,"stale HIGH range must not enable UC on n28");
        check(d(UNKNOWN,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UNKNOWN,3,true,t,-1)==NORMAL,"NR without explicit band not enough");
        check(d(ABSENT,t,false,UNKNOWN,-1,UNKNOWN,-1,NR_UNKNOWN,3,true,t,-1)==NORMAL,"high without serving NR");
        check(d(ABSENT,t,false,UNKNOWN,-1,UNKNOWN,-1,NR_UP,1,false,t,-1)==NORMAL,"n28/low");
        check(d(ABSENT,t,false,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,false,t,-1)==NORMAL,"opt-in off/roaming");
        check(d(OTHER,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,-1)==NORMAL,"explicit PCC other veto");
        check(d(ABSENT,t,false,OTHER,t,UNKNOWN,-1,NR_UP,3,true,t,-1)==NORMAL,"cell other veto");
        check(d(MATCH,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UNKNOWN,-1,false,-1,-1)==PCC_CONFIRMED,"exact PCC");
        check(d(ABSENT,t,false,MATCH,t-1,UNKNOWN,-1,NR_UP,3,true,t,-1)==NORMAL,"older cell after PCC omission");
        check(d(ABSENT,t,false,MATCH,t-1,UNKNOWN,-1,NR_UNKNOWN,-1,false,-1,-1)==NORMAL,"old cell after omission");
        check(d(ABSENT,t,false,MATCH,t+1,UNKNOWN,-1,NR_UNKNOWN,-1,false,-1,-1)==CELL_CONFIRMED,"new direct cell");
        check(d(ABSENT,t,false,UNKNOWN,-1,MATCH,t,NR_UP,3,true,t,-1)==NORMAL,"equal-time PCC omission blocks old registration");
        check(d(MATCH,t,true,MATCH,t,UNKNOWN,-1,NR_DOWN,3,true,t,t)==NORMAL,"loss revokes old evidence");
        check(d(MATCH,t+1,true,UNKNOWN,-1,UNKNOWN,-1,NR_DOWN,3,false,t,t)==PCC_CONFIRMED,"fresh direct recovery");
        check(d(ABSENT,t,false,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,NOW-RANGE_MAX_AGE_MS,-1)==NORMAL,"expired high");
        check(d(MATCH,NOW-PHYSICAL_MAX_AGE_MS,true,UNKNOWN,-1,UNKNOWN,-1,NR_UNKNOWN,-1,false,-1,-1)==NORMAL,"expired PCC");
        check(d(UNKNOWN,-1,false,MATCH,NOW+1,UNKNOWN,-1,NR_UNKNOWN,-1,false,-1,-1)==NORMAL,"future cell");
        check(decision(false,true,NOW,MATCH,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,-1)==NORMAL,"dual SIM");
        check(decision(true,false,NOW,MATCH,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,-1)==NORMAL,"data off");
        check(targetGroup("lte")&&targetGroup("5g")&&!targetGroup("roaming")&&!targetGroup("hplus"),"RAT-only");
        check(d(MATCH,t,true,OTHER,t+1,UNKNOWN,-1,NR_UP,3,true,t,-1)==NORMAL,"n28 contradiction veto");
        check(d(MATCH,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,1,false,t+1,-1)==NORMAL,"low range clears stale n78");
        check(d(ABSENT,t,false,UNKNOWN,-1,MATCH,t+1,NR_UP,3,false,t+1,-1)==REG_CONFIRMED,"new direct registration");
        check(d(UNKNOWN,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,-1)==NORMAL,"unknown band cannot promote");
        check(physicalBand(0,0,0,3)==UNKNOWN,"reported Samsung PCC");
        check(physicalBand(0,0,0,1)==OTHER,"NR LOW veto");
        check(physicalBand(78,643392,0,1)==OTHER,"contradiction veto");
        check(decision(true,true,NOW,UNKNOWN,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,-1,true)==PCC_RANGE_INFERRED,"live serving NR HIGH Free");
        check(decision(true,true,NOW,UNKNOWN,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,-1,false)==NORMAL,"no per-carrier HIGH");
        check(decision(true,true,NOW,OTHER,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,-1,true)==NORMAL,"low / other band veto");
        check(decision(true,true,NOW,ABSENT,t,false,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,-1,true)==NORMAL,"LTE-only list");
        check(decision(true,true,NOW,UNKNOWN,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,false,t,-1,true)==NORMAL,"not Free / disabled");
        check(decision(true,true,NOW,UNKNOWN,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_DOWN,3,true,t,-1,true)==NORMAL,"NR loss");
        check(decision(true,true,NOW,UNKNOWN,NOW-PHYSICAL_MAX_AGE_MS,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,-1,true)==NORMAL,"stale PCC");
        check(decision(true,true,NOW,UNKNOWN,t,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,NOW-RANGE_MAX_AGE_MS,-1,true)==NORMAL,"stale service");
        check(physicalBand(78,156510,0,3)==OTHER,"contradictory low channel must veto");
        check(physicalBand(0,156510,0,3)==OTHER,"n28 ARFCN overrides HIGH");
        check(changedCell(553,49)&&!changedCell(553,553)&&!changedCell(553,-1),"handover hint");
        check(narrowFreeCarrier(10000)&&!narrowFreeCarrier(0)&&!narrowFreeCarrier(70000),"optional narrow carrier veto");
        check(decision(true,true,NOW,UNKNOWN,t+1,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t,t,true)==NORMAL,"old service after handover");
        check(decision(true,true,NOW,UNKNOWN,t+1,true,UNKNOWN,-1,UNKNOWN,-1,NR_UP,3,true,t+2,t,true)==PCC_RANGE_INFERRED,"new coherent reports");
        long expiry=deadline(PCC_RANGE_INFERRED,t,-1,-1,t+100);
        check(expiry==t+PHYSICAL_MAX_AGE_MS&&displayActive(true,t,expiry)&&!displayActive(true,expiry,expiry)&&!displayActive(false,t,expiry),"cached drawing expires");
        check(deadline(PCC_CONFIRMED,t,-1,-1,-1)==t+PHYSICAL_MAX_AGE_MS,"direct deadline");
        System.out.println("N78 fusion tests: partial PCC, NSA/SA, exact evidence, Free fallback, loss, expiration and SIM guards passed");
    }
}
