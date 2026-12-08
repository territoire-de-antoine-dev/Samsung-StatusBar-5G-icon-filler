package com.demo.boldneticons;
import static com.demo.boldneticons.N78Policy.*;
public final class N78PolicyTest {
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){
        long now=1000000L;
        check(band(new int[]{78},643392,3650880)==MATCH,"n78");
        check(band(new int[]{78},0,0)==MATCH,"explicit band");
        check(band(new int[]{28},155000,0)==OTHER,"n28");
        check(band(new int[]{77},643392,0)==OTHER,"n77 overlap");
        check(band(new int[]{78,77},643392,0)==AMBIGUOUS,"multiband identity");
        check(band(new int[]{0},643392,0)==AMBIGUOUS,"ARFCN not unique");
        check(band(new int[]{0},0,3500000)==AMBIGUOUS,"frequency not unique");
        check(band(new int[]{78},155000,0)==UNKNOWN,"contradiction");
        check(band(new int[]{0},0,0)==UNKNOWN,"Samsung zeros");
        check(serving(1)&&serving(2)&&!serving(0)&&!serving(2147483647),"NSA secondary only");
        check(dataRatEligible(13)&&dataRatEligible(19)&&dataRatEligible(20)&&dataRatEligible(0)&&!dataRatEligible(15),"eligible data RATs");
        check(active(true,true,now,MATCH,now,UNKNOWN,-1),"physical NSA/SA");
        check(active(true,true,now,UNKNOWN,now,MATCH,now-1000),"fresh secondary fallback");
        check(!active(true,true,now,ABSENT,now,MATCH,now-1000),"explicit loss");
        check(!active(true,true,now,OTHER,now,MATCH,now-1000),"other band veto");
        check(!active(true,true,now,UNKNOWN,now,MATCH,now-CELL_MAX_AGE_MS),"stale cell");
        check(!active(true,true,now,MATCH,now-PHYSICAL_MAX_AGE_MS,UNKNOWN,-1),"stale PCC");
        check(!active(true,true,now,UNKNOWN,now,MATCH,now+1),"future cell");
        check(!active(false,true,now,MATCH,now,MATCH,now),"dual SIM");
        check(!active(true,false,now,MATCH,now,MATCH,now),"data off");
        check(!active(true,true,now,AMBIGUOUS,now,AMBIGUOUS,now),"ambiguous");
        check(targetGroup("lte")&&targetGroup("5g")&&!targetGroup("roaming")&&!targetGroup("hplus"),"RAT-only");
        check(freeHigh(true,true,3,3),"Free NSA high");
        check(!freeHigh(false,true,3,3)&&!freeHigh(true,false,3,3),"opt-in and home network");
        check(!freeHigh(true,true,2,3)&&!freeHigh(true,true,3,1)&&!freeHigh(true,true,3,0),"not connected / low / unknown");
        check(decision(true,true,now,UNKNOWN,now,UNKNOWN,-1,true,now)==INFERRED,"Free high fallback");
        check(decision(true,true,now,MATCH,now,UNKNOWN,-1,true,now)==CONFIRMED,"exact evidence first");
        check(decision(true,true,now,ABSENT,now,UNKNOWN,-1,true,now)==NORMAL,"no NR veto");
        check(decision(true,true,now,OTHER,now,UNKNOWN,-1,true,now)==NORMAL,"other band veto");
        check(decision(true,true,now,UNKNOWN,now,OTHER,now,true,now)==NORMAL,"other cell veto");
        check(decision(true,true,now,UNKNOWN,now,UNKNOWN,-1,true,now-RANGE_MAX_AGE_MS)==NORMAL,"expired range");
        check(decision(false,true,now,UNKNOWN,now,UNKNOWN,-1,true,now)==NORMAL,"multiple SIM");
        check(decision(true,false,now,UNKNOWN,now,UNKNOWN,-1,true,now)==NORMAL,"disconnected");
        System.out.println("N78 policy and Free range fallback tests: passed");
    }
}
