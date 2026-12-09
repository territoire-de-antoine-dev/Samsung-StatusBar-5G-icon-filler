package com.demo.boldneticons;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/** Harmonized fan-made glyph pack, with native 5G alpha mask from the supplied export. */
final class TmoPack {
    static final String MONO="t-mobile", COLOR="t-mobile_colored", RED="t-mobile_free_red";
    static final int MAGENTA=0xE20074, FREE_RED=0xE1000F;
    private static final String MP="sexy_tmo_", CP="sexy_tmo_color_", RP="sexy_tmo_free_red_";
    private static final String[] KEYS={"1x","2g","3g","4g","4g_plus","lte","lte_plus","e","g","h","h_plus","5g","5g_uc","5ge"};
    private static final String[] LABELS={"1X","2G","3G","4G","4G+","LTE","LTE+","E","G","H","H+","5G","5GUC","5Ge"};
    static boolean carrier(String c){return MONO.equals(c)||COLOR.equals(c)||RED.equals(c);}
    static String key(String n){
        if(n==null)return "";
        String k=n.startsWith(RP)?n.substring(RP.length()):n.startsWith(CP)?n.substring(CP.length()):n.startsWith(MP)?n.substring(MP.length()):"";
        for(String x:KEYS)if(x.equals(k))return k;
        return "";
    }
    static boolean owns(String n){return !key(n).isEmpty();}
    static boolean colored(String n){return n!=null&&(n.startsWith(CP)||n.startsWith(RP))&&"5g_uc".equals(key(n));}
    static String label(String n){String k=key(n);for(int i=0;i<KEYS.length;i++)if(KEYS[i].equals(k))return LABELS[i]+(colored(n)?(n.startsWith(RP)?" · UC rouge Free":" · UC magenta"):"");return n;}
    static ArrayList<String> choices(String carrier,String group){
        ArrayList<String> out=new ArrayList<>();if(!carrier(carrier))return out;
        String k="5g_adv".equals(group)?"5g_uc":"hplus".equals(group)?"h_plus":group;
        for(String v:KEYS)if(v.equals(k)){out.add((RED.equals(carrier)?RP:COLOR.equals(carrier)?CP:MP)+k);break;}
        // Optional cosmetic alternative, never the default for any RAT.
        if("5g".equals(group))out.add((RED.equals(carrier)?RP:COLOR.equals(carrier)?CP:MP)+"5ge");
        return out;
    }
    static final class Mask {
        final int w,h;final byte[] alpha;
        Mask(int w,int h,String encoded){
            this.w=w;this.h=h;alpha=new byte[w*h];
            java.util.zip.Inflater in=new java.util.zip.Inflater();
            try{
                in.setInput(java.util.Base64.getDecoder().decode(encoded));
                int pos=0;while(pos<alpha.length){int n=in.inflate(alpha,pos,alpha.length-pos);if(n==0)break;pos+=n;}
                if(pos!=alpha.length||!in.finished())throw new IllegalArgumentException("Invalid alpha mask");
            }catch(java.util.zip.DataFormatException e){throw new IllegalArgumentException("Invalid mask",e);}
            finally{in.end();}
        }
    }
    private static final class Artwork {
        static final Map<String,Mask> GLYPHS=create();
        static Map<String,Mask> create(){
            Map<String,Mask> m=new LinkedHashMap<>();
            m.put("1",new Mask(12,30,"eNpjYACC0DN3gWA3kCU48z8YvAMK3oUw/9+FCYLYZ/4j2O/wsd8h2GkdMPZuY4ZyqDlpQNugbEEGBJth+LDfgdlp70BgNwCmIOIN"));
            m.put("2",new Mask(19,30,"eNqNkFsVBCEIQK1gBStYwQpTwQpWsMJUsIIVrEAFKrCu4GOY/dj7g+cekIcxHRsrINTszSQBCcWxKbTBkXjTCfa8i54UY5pS5D1HSFeUJjmx+Xay7GodIY3WebxbbJ3KM0ZW5oDHqYdxyN9vY2Wc8DK7zs/VV1JAMeunNLe5n91Psw6WtcGoq2BdPoppTm1xbjbL+gmFAPrOBG/V/lP4Iws15QNn1WNn"));
            m.put("3",new Mask(19,30,"eNpdUUEBgCAMXIVVoAIVqEAFKliBClSgAhVWgQpUwMk2Qe8jnt5tdwAwMNU+essBDLFPRXXC5Lkx/MNc80RHADe/yADFJPZEEOvi0enHIDpac2idk6PBSMdoPiNDthFlhA1ctsPZK7ogVkWZwn571YVqizaTbep6ndubh0yYiUjN6rmDlhQOTh3LSUVxC5Gh/wahpJtVr/ZLbY+RjLNq8zX4JBm5r/HrnovOP4ojIX2Y9ri6fjAaEct7YdlCg898Kb1dUtYN3FRDhw=="));
            m.put("4",new Mask(21,30,"eNqtkUERxSAMBWMBC1jAQi1goRZqoRa+BSzUQixgAQt8Oo+S1ymHHrrHnewAQeTC7XpyeCFSBYHcWp/Sl4k86lOOmKTFJC02iVgzyx4HZYl4F55EnIVlj5ebRPwTlj12LHschWUa8SXbPjG4xhPILQZ69CDPpL6frLNJLQZUKckZHldaHH/8bXVfyS03UjvnDzw+Zx8="));
            m.put("G",new Mask(24,30,"eNpjYIAA/8nbbnx/c2GGLQMysL/+HwYu+iCEu/4jg5kw4eX/UcFaiHDGf3RQChKW/gbhXK72KtgAlZACii+DMHPBeuMhnAkMDIoQVhPUriow7ykDQwOY8YoDKs4DMVWT4RSYboC7eR+YH80BMUYLLq5mqq0gys1gDRZ+z4AOksDiJzDEi8DiGyAcBzgwagaLL4OII3x8EhJkKzDEq8HUVgzxbDB1CkM8EEx9gYg3gMBbsLgcRF4J4UJwQJxkeAUWz4YLa0LMYVgAps/Dxeug4g4Qg0KhwoLvoeIMkKTw2R8ivvE/LGCcoU47UujpkHb5P1ycYcV/TAAS576EIrT7FMyjMg+RhA9yHoHYC9IxAS68hYEBIc7AIJW369an///vgFKLISj8AcBWleA="));
            m.put("X",new Mask(24,30,"eNptUlEVwCAIpIIVrGAFK6zCKqyCFaywClagghWs4J4KCL7xM7h3B+zQYR2RgSLNsgYofUZYcFgVSlYW/m4WpXHAUZG0wDTNIiA6LeEbz8KZNM+7kYDoiXd2JCC6YxyeruIRGFzdcN10gHvjN+gQARoYLsajxVlw0NmM3oLFC/cp/+2PAbhx/F+/9wsOf9r61NOeO9k/dszjhBzKQkv6AH7vwYO8ehqXmpTNS1KH8OJANKtldqAcl4tvG4FenJp1ez9HFXWI"));
            m.put("L",new Mask(17,30,"eNo78w4I7rowwMF/MEhDCLwbFaCRQLmgkiAYKAlCBP6/g4EzUAE4IEcAjf//7pm7qGAmANyRA1A="));
            m.put("T",new Mask(20,30,"eNrb/Q4d3J35HxOceUeBGBbz7s5cBQQzd0N4u0GcVeUMYOACERNkQAKhYKF3SqNiqGIuRIqRZsd/stQZ3wWB3dB4AwBPAxUc"));
            m.put("E",new Mask(21,30,"eNor333mLjI4c2b3TOO7/zHBqjNYBHdTJggz864LAhgLQgV3MyAD6gi+2w0Dq1YZM2BxUjk2wTSiVRIQvPsOHsxw288ICgoyMAgKgikGWvr9DBKYiS06ztBCcNVdTDATAAYh0Nc="));
            m.put("H",new Mask(24,30,"eNrr2A0C5QxwELoKJDDz7n8wcIEJK0H476DioTBxYwj/Lg71d89QSfwuieLo5hgTZ++Z3VBwBlUcHQy0eLkxFISiihtTKRwGjTiudLj73bt3d++uEoSn25l3QSKrAC344HI="));
            m.put("+",new Mask(17,20,"eNpjYAACpTMgEMoABy7/QaCcIgFjsEAaRDIUCDrAAjNBTJcz/9EAusA7aggYuwBBOcRaENMYw2FU8y0wCO/ePeMCZgMAfjS3wA=="));
            m.put("U",new Mask(20,30,"eNq9klENwzAMRE1hFEwhFELBFEphFEKhFEIhFEzBFEwha32utk6TNqnS7se+J8U5K+m+SZlCbLvrPndVsBLGLEr5wOpX5j8yu8D8Qj77Q74Tq2AaRcAkzBhRVrAVpkXxWK4g2IIR04RZMHtbPpvpno0S3eebFqKbnZE+Qx3CbST+gjI9cT9Qz48T59swHS2f4AHB1XWI"));
            m.put("C",new Mask(20,30,"eNptklEVBCEIRalgBStsBStYgQpTwQpUsIIVrEAFK7gzAqvO+n70XIGHIsBQSKWWFGAq1i6q0VDqU/SPFMa+6053/GIMgLq7AlYLLIL8XcXJPvs21s9w83IuqUW7uigRIQ12wapi/ot4Kbczv7Fh2w7sFXfKrQePfOglrS8JxJW5BHuf6chOjHEg1CQp2J6KsWnxYCMjuXpvzrqZSs+4d/SEvWeprdKC8Pc3bJ51+TEOMzfOmvcFwqc3+Q=="));
            m.put("native5g",new Mask(48,42,"eNpjYBgFBEHXAWTgjZDwn7ztxvc3F2bYoqq/8h8ZpMCE7a/DxS76IKv/hlV9F4roTIRykf/Y1C9HFf2/Fq7eFJv6jP/ooBSmPgTEu+AAA5IgMWmoGy9XexVsgGqQgqovAXHmowbBMoiSXDAnHsKZAJWbAuJUoihXhKhognKrwLynUN4WECcYRX0DWMErDiiXB+I6TaTg12PQcjCAqz8Flm+A8/eB+dEQzhcQ2+0qiLw5SQYkwgFxjhZcvZqptoIoN7bgfway1BrMfI899ZigBvMnQwaGJDDrBHb1IWjxco6BoQjM2ACRh0eMgxEi+P8/8WIQXAXRYMvQDKaXQdQjTDqJCP7PYH/uBAtPhya1FdjVhzUAgQeY6QYWvsdQDaa3YlePmbIZssHUKcLqb4DFBQLB1BdoXIPAW+zqD4MVystBzFNCsxhTPSRn8jC8AtPZcHFNHO75DhL+yMCwACx/Hi5eh1CfAGZmgoUtYOHiAHFQKFS54HuEejukuF8KZhcBWZCi4bM/RP3G/0iKPoLZqy14XSCZ6oMAUNAZGoRHCj0d0i7/R1bfi5Z+8sCiK/5jAoh6njsogtsgTuC+hCK6+xQiAlVeIkmcEoD6UeYhkuhBziNI4SmxDVGMccDDkHsCXHQLA8MRlPCXzt4ELGm3FEqjxIZU3q5bn/7/vwMqVQzh6X8U4AEA58zOug=="));
            m.put("e",new Mask(22,23,"eJxlUb9Lw0AUfpe0oYMWB9sibaHqrqu/KHRRoYMoXYujdFJXp2IpOLqIg5MiFKQ4CArWKoqtQ1AHISCif0Kt1VYxudzz5dKA4gfJ5X333fty3wMApgBMFY70+8pmOgCMgQN6L1zb6OJhURL0aLtUcpvABeJhkCimaMdoceRcCM7RtrDWqzAV9tBE7Hag5RtLoMK8S97kJsezFRQCLZwG/52gc7gujWGZPrmoQpJ2OR5AF1skFeZokThbpMOR/lA4Eo0mLTLFtTPHQTQbjcZrs9lqvVHFsfzo2Xsgrbh9QoH/YBiO1m576Hx2Oh/t2gl54ftILB5zEE8MDg8l4qE8Nec4A38xxp3/rQFofp/mg+JpITsRUVVd3m0nKDUr0qzuhzk3h+f8bGrpnDKzvjBH8exTTNTEy8zEKlOYErhEyyYRhU69TDTCNDIGPaXfs7gaAMWdW6buXfBl1SdJd8apjYquX2xn+kCSP/1bNGI="));
            return m;
        }
    }
    static final class Image {
        final int width,height=42;final int[] pixels;
        Image(int w){width=w;pixels=new int[w*height];}
        void paste(Mask m,int x,int y,int rgb){
            for(int j=0;j<m.h;j++)for(int i=0;i<m.w;i++){
                int a=m.alpha[j*m.w+i]&255;
                if(a!=0)pixels[(y+j)*width+x+i]=(a<<24)|rgb;
            }
        }
    }
    static Image render(String name){
        String k=key(name);if(k.isEmpty())return null;
        Map<String,Mask> m=Artwork.GLYPHS;Mask native5g=m.get("native5g");
        if("5g".equals(k)){Image out=new Image(48);out.paste(native5g,0,0,0xFFFFFF);return out;}
        if("5ge".equals(k)){
            Mask e=m.get("e");
            Image out=new Image(49+e.w+2);
            out.paste(native5g,0,0,0xFFFFFF);
            out.paste(e,49,36-e.h,0xFFFFFF);
            return out;
        }
        if("5g_uc".equals(k)){
            // iPhone-style UC: U above C, with four transparent rows between them.
            Mask uc=new Mask(14,30,"eNqdj7tLgmEUxp/3+75E7TIUQRBIF4KGlnALivagsSWof6CcGiIqaakQi4LGIESytpocigYH6eJQQhJdyMEizcEwIW/f+/R+GjS0dabzO5fnPMebTt84IAzMZt6eXZtkptGiBbLY45cy5bRoXpqf3X7ypU6Uhb/0+ksbqmepiBr5JLNOw7BjkTLvmmGF4wC0KymTjr5SxfxYHpuMsMhdYJ2SVlSY6xKa8H3ViNduaBAYXDuNxw6m7Qr+HTraPOG7h+j2ECB0TCTrF6qBFmBKJaVYNMcyT/TeQpXnA0BnSFXntmi+t0PT0LB/fLR0KxmADT8+0uSqZlgv6Zounsg92IRQPQFxKM1shzXUeplIhIZZYny0yeGOKE0P/Na3KeWgzLDy4s3XvZjBZrWJ/pWz+8eLnRGl8w0ZJbi8");
            Image out=new Image(49+uc.w+2);out.paste(native5g,0,0,0xFFFFFF);
            int rgb=colored(name)?(name.startsWith(RP)?FREE_RED:MAGENTA):0xFFFFFF;
            out.paste(uc,49,6,rgb);return out;
        }
        String label=null;for(int i=0;i<KEYS.length;i++)if(KEYS[i].equals(k))label=LABELS[i];
        int width=4+2*(label.length()-1);
        for(int i=0;i<label.length();i++)width+=m.get(label.substring(i,i+1)).w;
        Image out=new Image(width);int x=2;
        for(int i=0;i<label.length();i++){
            String ch=label.substring(i,i+1);Mask a=m.get(ch);
            out.paste(a,x,"+".equals(ch)?6+(30-a.h)/2:36-a.h,0xFFFFFF);x+=a.w+2;
        }
        return out;
    }
}
