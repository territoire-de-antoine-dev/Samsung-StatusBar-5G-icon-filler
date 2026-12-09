package com.demo.boldneticons;

/** Pure decision policy. A frequency match is not a unique NR band identification. */
final class N78Policy {
    static final int UNKNOWN=0, OTHER=1, MATCH=2, AMBIGUOUS=3, ABSENT=4;
    // Decision values encode provenance, not a radio technology or display override.
    static final int NORMAL=0, PCC_CONFIRMED=1, CELL_CONFIRMED=2, SERVICE_INFERRED=3, PCC_RANGE_INFERRED=4, REG_CONFIRMED=5, SAMSUNG_SCREEN_CONFIRMED=6;
    static final int NR_UNKNOWN=-1, NR_DOWN=0, NR_UP=1;
    static final long RANGE_MAX_AGE_MS=15000L;
    static final long CELL_MAX_AGE_MS=10000L;
    // Coarse HIGH is an inference, not an explicit band observation.
    static final long INFERRED_MAX_AGE_MS=30000L;
    // PCC is a replace-on-change snapshot, not a periodic measurement.
    static final long UNTIL_NEXT_EVENT=Long.MAX_VALUE;
    static boolean serving(int status){return status==1||status==2;}
    // Android network types: UNKNOWN=0, LTE=13, LTE_CA=19, NR=20.
    static boolean dataRatEligible(int rat){return rat==0||rat==13||rat==19||rat==20;}
    static boolean validChannel(int n){return n>0&&n<=3279165;}
    static boolean inN78(int n){return n>=620000&&n<=653333;}
    static boolean inN78Frequency(int khz){return khz>=3300000&&khz<=3800000;}
    static int band(int[] bands,int arfcn,int khz){
        boolean has78=false, other=false;
        if(bands!=null)for(int b:bands){if(b==78)has78=true;else if(b>0&&b<=1024)other=true;}
        boolean hasChannel=validChannel(arfcn), hasFrequency=khz>0&&khz<Integer.MAX_VALUE;
        if(has78){
            if((hasChannel&&!inN78(arfcn))||(hasFrequency&&!inN78Frequency(khz)))return UNKNOWN;
            return other?AMBIGUOUS:MATCH;
        }
        if(other)return OTHER;
        if((hasChannel&&!inN78(arfcn))||(hasFrequency&&!inN78Frequency(khz)))return OTHER;
        return (hasChannel||hasFrequency)?AMBIGUOUS:UNKNOWN;
    }
    static boolean fresh(long now,long stamp,long max){return stamp>=0&&stamp<=now&&now-stamp<max;}
    static boolean current(long now,long stamp,long lossAt){return stamp>=0&&stamp<=now&&stamp>lossAt;}
    static long deadline(int decision,long physicalAt,long cellAt,long regAt,long serviceAt){
        switch(decision){
            case PCC_CONFIRMED:return UNTIL_NEXT_EVENT;
            case CELL_CONFIRMED:return cellAt+CELL_MAX_AGE_MS;
            case REG_CONFIRMED:return regAt+RANGE_MAX_AGE_MS;
            case PCC_RANGE_INFERRED:return physicalAt+INFERRED_MAX_AGE_MS;
            default:return -1;
        }
    }
    static boolean displayActive(boolean active,long now,long deadline){
        return active&&deadline>=0&&now<deadline;
    }
    // A changed known PCI is a handover hint, never a band identifier.
    static boolean changedCell(int before,int after){
        return before>=0&&before<=1007&&after>=0&&after<=1007&&before!=after;
    }
    // Narrow bandwidth veto applies only to the optional Free inference, not
    // a confirmed n78. A zero/unknown bandwidth supplies no information.
    static boolean narrowFreeCarrier(int khz){return khz>0&&khz<=10000;}

    static boolean rangeHigh(boolean optedIn,boolean homeFree,int range){return false;} // global range alone never promotes
    static int physicalBand(int band,int channel,int khz,int range){
        int direct=band(new int[]{band},channel,khz);
        if(range==1||range==2||range==4)return OTHER;
        // A contradictory known channel/frequency cannot become an inferred HIGH.
        if((validChannel(channel)&&!inN78(channel))||(khz>0&&khz<Integer.MAX_VALUE&&!inN78Frequency(khz)))return OTHER;
        return direct;
    }
    static boolean lte(int rat){return rat==13||rat==19;}
    // SA is registered NR; NR_STATE_CONNECTED=3 describes NSA.
    // Unknown or missing registration is not equivalent to explicit loss.
    static int link(boolean psKnown,boolean psRegistered,int rat,int nrState){
        if(psKnown&&!psRegistered)return NR_DOWN;
        if(psKnown&&psRegistered&&rat==20)return NR_UP;
        if(psKnown&&psRegistered&&rat!=0&&!lte(rat))return NR_DOWN;
        if(nrState==3)return NR_UP;
        if(nrState>=0&&nrState<=2)return NR_DOWN;
        return NR_UNKNOWN;
    }
    static int decision(boolean single,boolean connected,long now,
                        int physical,long physicalAt,boolean physicalNr,
                        int cell,long cellAt,int regBand,long regAt,
                        int nrLink,int nrRange,boolean highAllowed,long serviceAt,long lossAt){
        return decision(single,connected,now,physical,physicalAt,physicalNr,cell,cellAt,regBand,regAt,nrLink,nrRange,highAllowed,serviceAt,lossAt,false);
    }
    static int decision(boolean single,boolean connected,long now,
                        int physical,long physicalAt,boolean physicalNr,
                        int cell,long cellAt,int regBand,long regAt,
                        int nrLink,int nrRange,boolean highAllowed,long serviceAt,long lossAt,boolean pccHigh){
        if(!single||!connected)return NORMAL;
        boolean p=current(now,physicalAt,lossAt);
        boolean c=fresh(now,cellAt,CELL_MAX_AGE_MS)&&cellAt>lossAt;
        boolean r=fresh(now,regAt,RANGE_MAX_AGE_MS)&&regAt>lossAt;
        boolean s=current(now,serviceAt,lossAt);
        // Strict band evidence only. Coarse ranges and icon overrides cannot
        // distinguish n28 from n78 during a handover with stale framework state.
        if(s&&(nrLink==NR_DOWN||nrRange==1||nrRange==2||nrRange==4))return NORMAL;
        if((p&&physical==OTHER)||(c&&cell==OTHER)||(r&&regBand==OTHER))return NORMAL;
        if(p&&physical==MATCH&&physicalNr)return PCC_CONFIRMED;
        // A newer incomplete PCC invalidates an older independent sample.
        if(r&&regBand==MATCH&&(!p||regAt>physicalAt))return REG_CONFIRMED;
        if(c&&cell==MATCH&&(!p||cellAt>physicalAt))return CELL_CONFIRMED;
        // Require a serving NR PCC that itself reports HIGH, not just global ServiceState.
        // An explicit PCC band persists across quiet callbacks. Coarse HIGH
        // expires unless a new PCC arrives; no other callback renews it.
        // CellInfo timestamps and registration identity retain their age limits.
        // Neither the display override nor a global HIGH range can promote UC.
        if(p&&fresh(now,physicalAt,INFERRED_MAX_AGE_MS)&&physicalNr&&pccHigh&&nrLink==NR_UP&&nrRange==3&&highAllowed
            &&(physical==UNKNOWN||physical==AMBIGUOUS))return PCC_RANGE_INFERRED;
        return NORMAL;
    }
    static String source(int decision){
        switch(decision){
            case PCC_CONFIRMED:return "PCC_BAND";
            case CELL_CONFIRMED:return "CELLINFO_BAND";
            case REG_CONFIRMED:return "PS_NR_IDENTITY";
            case SAMSUNG_SCREEN_CONFIRMED:return "SAMSUNG_SCREEN";
            case SERVICE_INFERRED:return "FREE_SERVICE_HIGH";
            case PCC_RANGE_INFERRED:return "FREE_SERVING_PCC_HIGH";
            default:return "NONE";
        }
    }
    static boolean inferred(int d){return d==SERVICE_INFERRED||d==PCC_RANGE_INFERRED;}
    static boolean indicates5g(int rat,int override){return rat==20||override==3||override==4||override==5;}
    static boolean revokePcc(boolean wasHigh,boolean nr,boolean nextHigh,boolean narrow,boolean other,boolean changed){
        return changed||other||narrow||(wasHigh&&(!nr||!nextHigh));
    }
    static String label(int state){
        switch(state){case MATCH:return "n78";case OTHER:return "autre bande";case AMBIGUOUS:return "plage compatible mais ambiguë";case ABSENT:return "NR non rapportée (liste incomplète possible)";default:return "inconnu";}
    }
    static boolean targetGroup(String group){return "5g".equals(group)||"5g_adv".equals(group)||"5g_available".equals(group)||"lte".equals(group)||"lte_plus".equals(group)||"4g".equals(group)||"4g_plus".equals(group);}
}
