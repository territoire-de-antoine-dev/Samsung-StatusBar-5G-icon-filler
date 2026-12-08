package com.demo.boldneticons;

/** Pure decision policy. A frequency match is not a unique NR band identification. */
final class N78Policy {
    static final int UNKNOWN=0, OTHER=1, MATCH=2, AMBIGUOUS=3, ABSENT=4;
    // Decision values encode provenance, not a radio technology or display override.
    static final int NORMAL=0, PCC_CONFIRMED=1, CELL_CONFIRMED=2, SERVICE_INFERRED=3, PCC_RANGE_INFERRED=4, REG_CONFIRMED=5;
    static final int NR_UNKNOWN=-1, NR_DOWN=0, NR_UP=1;
    static final long RANGE_MAX_AGE_MS=60000L;
    static final long CELL_MAX_AGE_MS=30000L;
    static final long PHYSICAL_MAX_AGE_MS=120000L;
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
    static boolean rangeHigh(boolean optedIn,boolean homeFree,int range){
        return optedIn&&homeFree&&range==3;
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
        if(!single||!connected)return NORMAL;
        boolean p=fresh(now,physicalAt,PHYSICAL_MAX_AGE_MS)&&physicalAt>lossAt;
        boolean c=fresh(now,cellAt,CELL_MAX_AGE_MS)&&cellAt>lossAt;
        boolean r=fresh(now,regAt,RANGE_MAX_AGE_MS)&&regAt>lossAt;
        boolean s=fresh(now,serviceAt,RANGE_MAX_AGE_MS)&&serviceAt>lossAt;
        // A later explicit loss invalidates older positives. A later direct positive
        // can recover without waiting for the asynchronously delivered ServiceState.
        if(p&&physical==MATCH)return PCC_CONFIRMED;
        if(p&&physical==OTHER)return NORMAL;
        if(r&&regBand==OTHER)return NORMAL;
        // PCC omission is not proof of disconnection in Samsung NSA. However,
        // after an omission, an older cell sample cannot revive NR by itself.
        boolean linkUp=s&&nrLink==NR_UP;
        boolean pServing=p&&physicalNr&&physical!=ABSENT;
        if(r&&regBand==MATCH)return REG_CONFIRMED;
        if(c&&cell==MATCH&&(!(p&&physical==ABSENT)||linkUp||cellAt>physicalAt))
            return CELL_CONFIRMED;
        if(c&&cell==OTHER)return NORMAL;
        if(!s||!highAllowed||nrRange!=3)return NORMAL;
        if(linkUp)return SERVICE_INFERRED;
        // A real serving NR PCC, even without band number, can corroborate
        // the HIGH range if the NR-state getter is unavailable.
        if(nrLink==NR_UNKNOWN&&pServing)return PCC_RANGE_INFERRED;
        return NORMAL;
    }
    static String source(int decision){
        switch(decision){
            case PCC_CONFIRMED:return "PCC_BAND";
            case CELL_CONFIRMED:return "CELLINFO_BAND";
            case REG_CONFIRMED:return "PS_NR_IDENTITY";
            case SERVICE_INFERRED:return "FREE_SERVICE_HIGH";
            case PCC_RANGE_INFERRED:return "FREE_PCC_NR_HIGH";
            default:return "NONE";
        }
    }
    static boolean inferred(int d){return d==SERVICE_INFERRED||d==PCC_RANGE_INFERRED;}
    static String label(int state){
        switch(state){case MATCH:return "n78";case OTHER:return "autre bande";case AMBIGUOUS:return "plage compatible mais ambiguë";case ABSENT:return "NR non rapportée (liste incomplète possible)";default:return "inconnu";}
    }
    static boolean targetGroup(String group){return "5g".equals(group)||"5g_adv".equals(group)||"5g_available".equals(group)||"lte".equals(group)||"lte_plus".equals(group)||"4g".equals(group)||"4g_plus".equals(group);}
}
