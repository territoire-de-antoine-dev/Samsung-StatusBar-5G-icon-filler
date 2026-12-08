package com.demo.boldneticons;
import java.util.*;
public final class TmoPackTest {
    public static void main(String[] args){
        String[] groups={"1x","2g","3g","4g","4g_plus","lte","lte_plus","e","g","h","hplus","5g","5g_adv"};
        Set<String> names=new HashSet<>();
        for(String group:groups){
            String a=TmoPack.choices(TmoPack.MONO,group).get(0),b=TmoPack.choices(TmoPack.COLOR,group).get(0);
            names.add(a);TmoPack.Image mono=TmoPack.render(a),color=TmoPack.render(b);
            if(mono.width!=color.width||mono.height!=42)throw new AssertionError(group);
            int magenta=0,ink=0;
            for(int i=0;i<mono.pixels.length;i++){
                int x=mono.pixels[i],y=color.pixels[i];
                if((x>>>24)!=(y>>>24))throw new AssertionError("alpha mismatch "+group);
                if((x>>>24)!=0){ink++;if((x&0xFFFFFF)!=0xFFFFFF)throw new AssertionError("mono");}
                if((y>>>24)!=0&&(y&0xFFFFFF)==TmoPack.MAGENTA)magenta++;
            }
            if(ink==0||(magenta>0)!=group.equals("5g_adv"))throw new AssertionError("color "+group);
        }
        if(names.size()!=13||!TmoPack.choices(TmoPack.COLOR,"roaming").isEmpty()||!TmoPack.choices(TmoPack.COLOR,"5g_available").isEmpty())throw new AssertionError("pack mapping");
        TmoPack.Image native5g=TmoPack.render(TmoPack.choices(TmoPack.MONO,"5g").get(0));
        TmoPack.Image advanced=TmoPack.render(TmoPack.choices(TmoPack.COLOR,"5g_adv").get(0));
        if(native5g.width!=48)throw new AssertionError("native size");
        for(int y=0;y<42;y++)for(int x=0;x<48;x++)
            if(native5g.pixels[y*48+x]!=advanced.pixels[y*advanced.width+x])throw new AssertionError("native 5G changed");
        System.out.println("13 T-Mobile pairs, mask decoding, geometry, native 5G preservation and UC tint tests passed");
    }
}
