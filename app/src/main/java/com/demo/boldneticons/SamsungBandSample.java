package com.demo.boldneticons;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only the two radio fields needed for comparison; never retain raw screen content. */
final class SamsungBandSample {
    private static final Pattern BAND=Pattern.compile("^NR_BAND\\s*:\\s*n([0-9]{1,3})\\s*$",Pattern.CASE_INSENSITIVE);
    private static final Pattern ARFCN=Pattern.compile("^NR_ARFCN\\s*:\\s*([0-9]{1,7})\\s*$",Pattern.CASE_INSENSITIVE);
    private static final Pattern STATUS=Pattern.compile("^NR_SB Status\\s*:\\s*(LTE\\+NR|NR|LTE)\\s*$",Pattern.CASE_INSENSITIVE);
    private int band=-1,channel=-1;
    private String status;
    private boolean conflict;
    void accept(CharSequence text){
        if(text==null||text.length()>512)return;
        for(String line:text.toString().split("\\r?\\n")){
            Matcher b=BAND.matcher(line.trim()),a=ARFCN.matcher(line.trim()),s=STATUS.matcher(line.trim());
            if(s.matches()){
                String next=s.group(1).toUpperCase(java.util.Locale.ROOT);
                if(status!=null&&!status.equals(next))conflict=true;
                status=next;continue;
            }
            if(b.matches()){
                int v=Integer.parseInt(b.group(1));
                if(v<=0)continue;
                if(band!=-1&&band!=v)conflict=true;
                band=v;
            }else if(a.matches()){
                int v=Integer.parseInt(a.group(1));
                if(!N78Policy.validChannel(v))continue;
                if(channel!=-1&&channel!=v)conflict=true;
                channel=v;
            }
        }
    }
    int activeBand(){
        if(conflict||band<=0||!N78Policy.validChannel(channel)||!("LTE+NR".equals(status)||"NR".equals(status)))return 0;
        int result=N78Policy.band(new int[]{band},channel,0);
        return result==N78Policy.MATCH||result==N78Policy.OTHER?band:0;
    }
    int activeChannel(){return activeBand()>0?channel:-1;}
    String report(){
        if(conflict||band<0||channel<0)return "incomplet ou contradictoire";
        int decision=N78Policy.band(new int[]{band},channel,0);
        if(band==78&&decision!=N78Policy.MATCH)return "incomplet ou contradictoire";
        return "NR_BAND=n"+band+" NR_ARFCN="+channel;
    }
}
