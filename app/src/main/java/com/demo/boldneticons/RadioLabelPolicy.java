package com.demo.boldneticons;
final class RadioLabelPolicy {
    static final int NORMAL=0,ADVANCED=1,EVOLUTION=2;
    static boolean isN28(int band,int channel,int khz){
        if(band!=28)return false;
        if(N78Policy.validChannel(channel)&&(channel<151600||channel>160600))return false;
        if(khz>0&&khz<Integer.MAX_VALUE&&(khz<758000||khz>803000))return false;
        return true;
    }
    static int choose(boolean connected,boolean n78,int nrCount,int n28Count,int lteBands,int lteChannels,int nrLink,int psRat,boolean recent){
        if(!connected)return NORMAL;
        if(n78)return ADVANCED;
        if(recent&&nrCount==1&&n28Count==1&&nrLink!=N78Policy.NR_DOWN)return EVOLUTION;
        if(nrCount==0&&nrLink==N78Policy.NR_DOWN&&N78Policy.lte(psRat)&&(lteBands>=2||lteChannels>=2))return EVOLUTION;
        return NORMAL;
    }
}
