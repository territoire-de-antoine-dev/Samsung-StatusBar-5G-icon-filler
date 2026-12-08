package com.demo.boldneticons;

/** Pure decision policy. A frequency match is not a unique NR band identification. */
final class N78Policy {
    static final int UNKNOWN=0, OTHER=1, MATCH=2, AMBIGUOUS=3, ABSENT=4;
    static final int CONFIRMED=1, INFERRED=2, NORMAL=0;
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
    static boolean active(boolean singleSim,boolean connected,long now,int physical,long physicalAt,int cell,long cellAt){
        if(!singleSim||!connected)return false;
        if(fresh(now,physicalAt,PHYSICAL_MAX_AGE_MS)){
            if(physical==MATCH)return true;
            if(physical==OTHER||physical==ABSENT)return false;
        }
        return cell==MATCH&&fresh(now,cellAt,CELL_MAX_AGE_MS);
    }
    // Only the French Free home network: NR connected, high frequency range, and
    // no conflicting explicit band. This is inference, never exact band confirmation.
    static boolean freeHigh(boolean optedIn,boolean homeFree,int nrState,int range){
        return optedIn&&homeFree&&nrState==3&&range==3;
    }
    static int decision(boolean single,boolean connected,long now,int physical,long physicalAt,int cell,long cellAt,
                        boolean freeHigh,long rangeAt){
        if(!single||!connected)return NORMAL;
        if(active(single,connected,now,physical,physicalAt,cell,cellAt))return CONFIRMED;
        if(fresh(now,physicalAt,PHYSICAL_MAX_AGE_MS)&&(physical==OTHER||physical==ABSENT))return NORMAL;
        if(fresh(now,cellAt,CELL_MAX_AGE_MS)&&cell==OTHER)return NORMAL;
        return freeHigh&&fresh(now,rangeAt,RANGE_MAX_AGE_MS)?INFERRED:NORMAL;
    }
    static String label(int state){
        switch(state){case MATCH:return "n78";case OTHER:return "autre bande";case AMBIGUOUS:return "plage compatible mais ambiguë";case ABSENT:return "aucune NR servante";default:return "inconnu";}
    }
    static boolean targetGroup(String group){return "5g".equals(group)||"5g_adv".equals(group)||"5g_available".equals(group)||"lte".equals(group)||"lte_plus".equals(group)||"4g".equals(group)||"4g_plus".equals(group);}
}
