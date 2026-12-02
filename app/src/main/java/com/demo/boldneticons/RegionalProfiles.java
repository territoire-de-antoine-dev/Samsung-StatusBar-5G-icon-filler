package com.demo.boldneticons;

import java.util.ArrayList;
import java.util.Collection;

/** Visual mapping from actual S23 CSC reports and Samsung reference mapping code. */
final class RegionalProfiles {
    private static final String PREFIX = "stat_sys_data_connected_";
    static boolean canada(String id) { return "rwc".equals(id)||"bmc".equals(id)||"tls".equals(id); }
    static boolean japan(String id) { return "dcm".equals(id)||"sjp".equals(id); }
    static boolean singapore(String id) { return "sin".equals(id)||"sth".equals(id)||"m1".equals(id); }
    static boolean documented(String id) { return canada(id)||japan(id); }
    static String supported(String id) { return singapore(id)?"original":id; }
    static String description(String id) {
        if (canada(id)) {
            String brand = "rwc".equals(id)?"OYA":"bmc".equals(id)?"OYC":"OYB";
            return "CSC S23 vérifié : "+brand+" · UseEnlargedIcon · LTE. Les trois opérateurs partagent les mêmes choix graphiques vérifiés. Autres états et réception conservés.";
        }
        if (japan(id)) return "CSC S23 vérifié : "+("dcm".equals(id)?"DCM":"XJP")+" · UseOneShapedIcon. "+("dcm".equals(id)?"Le manuel SC-51D confirme le libellé 4G+ en LTE.":"Pas de règle LTE supplémentaire confirmée.")+" Réception conservée.";
        return "";
    }
    static ArrayList<String> choices(Collection<String> local,String id,String rat) {
        ArrayList<String> out=new ArrayList<>();
        String suffix=null;
        if(canada(id)) {
            switch(rat) {
                case "4g": case "lte": suffix="lte";break;
                case "5g": case "5g_available": suffix="5g_vzw";break;
                case "5g_adv": suffix="5g_plus_enlarged";break;
                default: break;
            }
        } else if(japan(id)) {
            switch(rat) {
                case "5g": case "5g_available": suffix="5g_one_shaped";break;
                case "5g_adv": suffix="5g_plus_one_shaped";break;
                case "4g": case "4g_plus": case "lte": case "lte_plus":
                    if("dcm".equals(id))suffix="4g_plus";break;
                default: break;
            }
        }
        if(suffix!=null&&local.contains(PREFIX+suffix))out.add(PREFIX+suffix);
        return out;
    }
}
