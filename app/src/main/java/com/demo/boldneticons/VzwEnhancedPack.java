package com.demo.boldneticons;

import java.util.ArrayList;
import java.util.Collection;

/** Hybrid preset: exact local Samsung resources plus original outline artwork. */
final class VzwEnhancedPack {
    static final String CARRIER="vzw_enhanced_embed";
    private static final String PREFIX="sexy_vzw_embed_";
    private static final String NATIVE="stat_sys_data_connected_";
    static boolean carrier(String id){return CARRIER.equals(id);}
    static boolean owns(String name){return !key(name).isEmpty();}
    static String key(String name){
        if(name==null||!name.startsWith(PREFIX))return "";
        String k=name.substring(PREFIX.length());
        switch(k){case "1x":case "2g":case "r":case "g":case "e":case "h":case "h_plus":case "3g_plus":case "lte_plus":case "4g_plus":return k;default:return "";}
    }
    static String label(String name){
        switch(key(name)){
            case "1x":return "1X";case "2g":return "2G";case "r":return "R";case "g":return "G";case "e":return "E";
            case "h":return "H";case "h_plus":return "H+";case "3g_plus":return "3G+";case "lte_plus":return "LTE+";case "4g_plus":return "4G+";
            default:return name;
        }
    }
    static String threeGPlus(){return PREFIX+"3g_plus";}
    static ArrayList<String> choices(Collection<String> local,String group){
        ArrayList<String> out=new ArrayList<>();String nativeName=null,synthetic=null;
        switch(group){
            case "5g":nativeName="5g_vzw";break;
            case "5g_adv":nativeName="5g_uwb_vzw";break;
            case "4g":nativeName="4g_att";break;
            case "lte":nativeName="lte_att";break;
            case "3g":nativeName="3g_tmo";break;
            case "lte_plus":synthetic="lte_plus";break;
            case "4g_plus":synthetic="4g_plus";break;
            case "hplus":synthetic="h_plus";break;
            case "h":case "2g":case "1x":case "e":case "g":synthetic=group;break;
            default:break;
        }
        // Never substitute invented artwork for a missing native reference.
        if(nativeName!=null&&local.contains(NATIVE+nativeName))out.add(NATIVE+nativeName);
        if(synthetic!=null)out.add(PREFIX+synthetic);
        if("hplus".equals(group))out.add(PREFIX+"3g_plus");
        if("lte_plus".equals(group)&&local.contains(NATIVE+"lte_att"))out.add(NATIVE+"lte_att");
        if("4g_plus".equals(group)&&local.contains(NATIVE+"4g_att"))out.add(NATIVE+"4g_att");
        // R is offered as a cosmetic glyph. Native roaming/composite status assets stay protected.
        if("1x".equals(group))out.add(PREFIX+"r");
        return out;
    }
}
