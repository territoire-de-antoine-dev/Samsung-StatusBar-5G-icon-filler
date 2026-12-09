package com.demo.boldneticons;
final class RadioLabelPolicy {
    static final int NORMAL=0,ADVANCED=1,EVOLUTION=2;
    static boolean isN28(int band,int channel,int khz){
        if(band!=28)return false;
        if(N78Policy.validChannel(channel)&&(channel<151600||channel>160600))return false;
        if(khz>0&&khz<Integer.MAX_VALUE&&(khz<758000||khz>803000))return false;
        return true;
    }
    // Home Free only: corroborated clues, not an exact band report.
    static boolean wideHigh(int band,int channel,int khz,int range,int bw){
        if(band!=0||range!=3||bw<60000||bw>100000)return false;
        if(N78Policy.validChannel(channel)&&!N78Policy.inN78(channel))return false;
        if(khz>0&&khz<Integer.MAX_VALUE&&!N78Policy.inN78Frequency(khz))return false;
        return true;
    }
    static boolean lowNarrow(int band,int channel,int khz,int range,int bw){
        if(band!=0||range!=1||bw!=10000)return false;
        if(N78Policy.validChannel(channel)&&(channel<151600||channel>160600))return false;
        if(khz>0&&khz<Integer.MAX_VALUE&&(khz<758000||khz>803000))return false;
        return true;
    }
    static boolean freeWide(boolean home,boolean current,int count,int wide,int link,int range){
        return home&&current&&count>0&&wide>0&&link==N78Policy.NR_UP&&range==3;
    }
    static boolean freeLow(boolean home,boolean current,int count,int low,int link,int range){
        return home&&current&&count==1&&low==1&&link==N78Policy.NR_UP&&range==1;
    }
    static int choose(boolean connected,boolean n78,int nrCount,int n28Count,int lteBands,int lteChannels,int nrLink,int psRat,boolean recent){
        if(!connected)return NORMAL;
        if(n78)return ADVANCED;
        if(recent&&nrCount==1&&n28Count==1&&nrLink!=N78Policy.NR_DOWN)return EVOLUTION;
        if(recent&&nrCount==0&&nrLink==N78Policy.NR_DOWN&&N78Policy.lte(psRat)&&(lteBands>=2||lteChannels>=2))return EVOLUTION;
        return NORMAL;
    }
}
