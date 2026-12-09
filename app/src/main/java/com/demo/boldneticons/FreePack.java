package com.demo.boldneticons;

import java.util.ArrayList;

/** Original fan-made artwork; never presented as official Free Mobile resources. */
final class FreePack {
    static final String CARRIER="free_fan";
    private static final String PREFIX="sexy_free_";
    private static final String[] KEYS={"5g_speed","5g","4g","4ge","4ge_plus","h_plus","h","3g","1x","2g","e","g","5g_speed_left"};
    private static final String[] LABELS={"5G+ · traits de vitesse","5G","4G","4Ge","4Ge+","H+","H","3G","1X","2G","E","G","5G+ · quatre traits à gauche"};
    // Convert persisted v4.0 selections; old artwork is no longer available.
    static String migrate(String name){
        if((PREFIX+"5g_cd").equals(name))return PREFIX+"5g_speed";
        if((PREFIX+"internet").equals(name))return PREFIX+"4ge";
        if((PREFIX+"internet_plus").equals(name))return PREFIX+"4ge_plus";
        return name;
    }
    static boolean owns(String name){
        if(name==null)return false;
        for(String k:KEYS)if((PREFIX+k).equals(name))return true;
        return false;
    }
    static String label(String name){
        for(int i=0;i<KEYS.length;i++)if((PREFIX+KEYS[i]).equals(name))return LABELS[i];
        return name;
    }
    static String key(String name){return owns(name)?name.substring(PREFIX.length()):"";}
    static String text(String key){
        switch(key){
            case "4ge":return "4Ge";
            case "4ge_plus":return "4Ge+";
            case "h_plus":return "H+";
            default:return key.toUpperCase(java.util.Locale.ROOT);
        }
    }
    static ArrayList<String> choices(String group){
        ArrayList<String> out=new ArrayList<>();String key;
        switch(group){
            case "5g":key="5g";break;
            case "5g_adv":key="5g_speed";break;
            case "lte":key="4ge";break;
            case "4g":key="4g";break;
            case "lte_plus":case "4g_plus":key="4ge_plus";break;
            case "hplus":key="h_plus";break;
            case "h":case "3g":case "1x":case "2g":case "e":case "g":key=group;break;
            default:return out;
        }
        out.add(PREFIX+key);
        if("5g_adv".equals(group))out.add(PREFIX+"5g_speed_left");
        return out;
    }
}
