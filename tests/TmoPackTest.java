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
        // 5Ge is an additional choice, not a replacement for the default 5G.
        ArrayList<String> mono5g=TmoPack.choices(TmoPack.MONO,"5g");
        ArrayList<String> color5g=TmoPack.choices(TmoPack.COLOR,"5g");
        if(mono5g.size()!=2||color5g.size()!=2||!"5g".equals(TmoPack.key(mono5g.get(0)))||!"5g_uc".equals(TmoPack.key(TmoPack.choices(TmoPack.COLOR,"5g_adv").get(0))))throw new AssertionError("defaults changed");
        String extra=mono5g.get(1),extraColor=color5g.get(1);
        if(!"5Ge".equals(TmoPack.label(extra))||!TmoPack.owns(extraColor)||TmoPack.colored(extraColor))throw new AssertionError("5Ge mapping");
        TmoPack.Image em=TmoPack.render(extra),ec=TmoPack.render(extraColor);
        if(em.width!=73||em.height!=42||!Arrays.equals(em.pixels,ec.pixels))throw new AssertionError("5Ge variants");
        int count=0;
        for(int y=0;y<42;y++)for(int x=0;x<em.width;x++){
            int pix=em.pixels[y*em.width+x];
            if(x<48&&pix!=native5g.pixels[y*48+x])throw new AssertionError("5Ge native prefix changed");
            if(x>=49&&(pix>>>24)!=0){
                count++;
                if(y<13||y>=36||(pix&0xFFFFFF)!=0xFFFFFF)throw new AssertionError("suffix bounds/color");
            }
        }
        if(count==0)throw new AssertionError("empty e");
        names.add(extra);
        if(names.size()!=14)throw new AssertionError("14 glyphs");
        // The red pack has the same 14 glyphs, identical geometry and alpha.
        Set<String> redNames=new HashSet<>();
        for(String group:groups){
            String redName=TmoPack.choices(TmoPack.RED,group).get(0);
            String magentaName=TmoPack.choices(TmoPack.COLOR,group).get(0);
            redNames.add(redName);
            TmoPack.Image red=TmoPack.render(redName),mag=TmoPack.render(magentaName);
            if(red.width!=mag.width||red.height!=mag.height)throw new AssertionError("red geometry "+group);
            int changed=0;
            for(int i=0;i<red.pixels.length;i++){
                int old=mag.pixels[i],expected=old;
                if((old>>>24)!=0&&(old&0xffffff)==TmoPack.MAGENTA){expected=(old&0xff000000)|0xE1000F;changed++;}
                if(red.pixels[i]!=expected)throw new AssertionError("red changed other pixels "+group);
            }
            if((changed>0)!=group.equals("5g_adv")||TmoPack.colored(redName)!=group.equals("5g_adv"))throw new AssertionError("accent "+group);
        }
        String redExtra=TmoPack.choices(TmoPack.RED,"5g").get(1);redNames.add(redExtra);
        if(redNames.size()!=14||!Arrays.equals(TmoPack.render(redExtra).pixels,em.pixels))throw new AssertionError("red 5Ge");
        if(!TmoPack.carrier(TmoPack.RED)||!TmoPack.choices(TmoPack.RED,"roaming").isEmpty())throw new AssertionError("red pack mapping");
        System.out.println("All 14 monochrome, magenta and Free red glyphs verified; only UC accent differs");
    }
}
