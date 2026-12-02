package com.demo.boldneticons;

import java.util.ArrayList;
import java.util.Collection;

/** Cosmetic presets based on published Android 17 CSC/OMC packs, not a CSC change. */
final class RegionalProfiles {
    private static final String PREFIX = "stat_sys_data_connected_";
    static boolean canada(String id) { return "rwc".equals(id)||"bmc".equals(id)||"tls".equals(id); }
    static boolean singapore(String id) { return "sin".equals(id)||"sth".equals(id)||"m1".equals(id); }
    static boolean documented(String id) { return canada(id)||singapore(id); }
    static String description(String id) {
        if (canada(id)) {
            String brand = "rwc".equals(id)?"OYA":"bmc".equals(id)?"OYC":"OYB";
            return "Profil CSC documenté "+brand+" : LTE et 5G+ agrandie. Référence Android 17, modèle plus récent. La réception réelle reste inchangée.";
        }
        if (singapore(id)) return "Profil CSC documenté : 5G standard par défaut. 5G+ existe dans certaines variantes de configuration SIM ; choix manuel facultatif. Réception réelle inchangée.";
        return "";
    }
    static ArrayList<String> choices(Collection<String> local,String id,String rat) {
        ArrayList<String> out=new ArrayList<>();
        if(!documented(id))return out;
        String[] preferred;
        if(canada(id)) {
            switch(rat) {
                case "4g": case "lte": preferred=new String[]{"lte"};break;
                case "4g_plus": case "lte_plus": preferred=new String[]{"lte_plus","lte"};break;
                case "5g": preferred=new String[]{"5g"};break;
                case "5g_adv": preferred=new String[]{"5g_plus_enlarged","5g_plus"};break;
                default: return out;
            }
        } else {
            switch(rat) {
                case "5g": preferred=new String[]{"5g"};break;
                case "5g_adv": preferred=new String[]{"5g","5g_plus"};break;
                default: return out;
            }
        }
        for(String suffix:preferred)if(local.contains(PREFIX+suffix))out.add(PREFIX+suffix);
        return out;
    }
}
