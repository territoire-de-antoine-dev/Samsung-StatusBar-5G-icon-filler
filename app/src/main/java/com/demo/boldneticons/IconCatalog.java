package com.demo.boldneticons;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.TreeSet;

final class IconCatalog {
    static final String SYSTEMUI = "com.android.systemui";
    static final String[] CARRIERS = {"original", "custom", "free_fan", "att", "vzw", "tmo", "kt", "chn", "dcm", "sjp", "kdi", "sbm", "skc", "luc", "tgy", "bri", "sin", "sth", "m1", "rwc", "bmc", "tls", "uscc", "ltn", "native_alt"};
    static final String[] LABELS = {"Samsung (origine)", "Personnalisé — mix opérateurs", "Free Mobile — édition fan", "AT&T", "Verizon", "T-Mobile", "KT — Corée", "CHN — Chine", "DCM — NTT Docomo (CSC)", "SJP — Samsung Japon (XJP)", "KDI — KDDI", "SBM — SoftBank", "SKC — SK Telecom", "LUC — LG U+", "TGY — Hong Kong", "BRI — Taïwan", "SIN — Singtel (CSC)", "STH — StarHub (CSC)", "MM1 — M1 (CSC)", "RWC — Rogers (CSC)", "BMC — Bell (CSC)", "TLS — Telus (CSC)", "US Cellular — États-Unis", "LTN — Amérique latine", "Samsung — variantes natives"};
    static final String[] ANCHORS = {"stat_sys_data_connected_5g", "stat_sys_data_connected_5g_vzw",
        "stat_sys_data_connected_5g_att", "stat_sys_data_connected_5g_tmo",
        "stat_sys_data_connected_4g", "stat_sys_data_connected_lte", "ic_5g_mobiledata",
        "stat_sys_signal_4", "stat_sys_wifi_signal_4"};
    // Resource-name inventory observed in SC51DOMU1FZIF / DCM SystemUI (no copied graphics).
    static final String[] DCM_INVENTORY = {
        "stat_sys_data_connected_1x",
        "stat_sys_data_connected_1x_chn",
        "stat_sys_data_connected_1x_vzw",
        "stat_sys_data_connected_2g",
        "stat_sys_data_connected_2g_chn",
        "stat_sys_data_connected_2g_kt",
        "stat_sys_data_connected_3g",
        "stat_sys_data_connected_3g_chn",
        "stat_sys_data_connected_3g_kt",
        "stat_sys_data_connected_3g_plus",
        "stat_sys_data_connected_3g_plus_chn",
        "stat_sys_data_connected_3g_tmo",
        "stat_sys_data_connected_3g_vzw",
        "stat_sys_data_connected_4_half_g",
        "stat_sys_data_connected_4g",
        "stat_sys_data_connected_4g_att",
        "stat_sys_data_connected_4g_chn",
        "stat_sys_data_connected_4g_lte_ltn",
        "stat_sys_data_connected_4g_lte_plus_ltn",
        "stat_sys_data_connected_4g_plus",
        "stat_sys_data_connected_4g_plus_chn",
        "stat_sys_data_connected_4g_tmo",
        "stat_sys_data_connected_4g_uscc",
        "stat_sys_data_connected_4g_vzw",
        "stat_sys_data_connected_5g",
        "stat_sys_data_connected_5g_att",
        "stat_sys_data_connected_5g_available",
        "stat_sys_data_connected_5g_available_kt",
        "stat_sys_data_connected_5g_connected_kt",
        "stat_sys_data_connected_5g_one_shaped",
        "stat_sys_data_connected_5g_one_shaped_chn",
        "stat_sys_data_connected_5g_plus",
        "stat_sys_data_connected_5g_plus_att",
        "stat_sys_data_connected_5g_plus_enlarged",
        "stat_sys_data_connected_5g_plus_one_shaped",
        "stat_sys_data_connected_5g_plus_uscc",
        "stat_sys_data_connected_5g_tmo",
        "stat_sys_data_connected_5g_uc_tmo",
        "stat_sys_data_connected_5g_uscc",
        "stat_sys_data_connected_5g_uwb_vzw",
        "stat_sys_data_connected_5g_vzw",
        "stat_sys_data_connected_5ga_chn",
        "stat_sys_data_connected_5ge_att",
        "stat_sys_data_connected_e",
        "stat_sys_data_connected_e_chn",
        "stat_sys_data_connected_e_vzw",
        "stat_sys_data_connected_g",
        "stat_sys_data_connected_g_chn",
        "stat_sys_data_connected_g_vzw",
        "stat_sys_data_connected_h",
        "stat_sys_data_connected_h_chn",
        "stat_sys_data_connected_h_plus",
        "stat_sys_data_connected_h_plus_chn",
        "stat_sys_data_connected_h_plus_vzw",
        "stat_sys_data_connected_h_vzw",
        "stat_sys_data_connected_lte",
        "stat_sys_data_connected_lte_att",
        "stat_sys_data_connected_lte_kt",
        "stat_sys_data_connected_lte_plus",
        "stat_sys_data_connected_lte_plus_kt",
        "stat_sys_data_connected_lte_tmo",
        "stat_sys_roaming",
        "stat_sys_roaming_large",
        "stat_sys_roaming_updated",
        "stat_sys_signal_roam_cdma",
        "stat_sys_signal_roam_sprint",
        "stat_sys_signal_roam_sw",
        "stat_sys_signal_roaming"
    };
    static int id(Resources r, String name) {
        return name == null || name.isEmpty() ? 0 : r.getIdentifier(name, "drawable", SYSTEMUI);
    }
    private static final java.util.concurrent.ConcurrentHashMap<String,String> CACHE_Carrier=new java.util.concurrent.ConcurrentHashMap<>();
    static String carrier(String n){return CACHE_Carrier.computeIfAbsent(n,IconCatalog::classifyCarrier);}
    private static String classifyCarrier(String n) {
        n = n.toLowerCase(Locale.ROOT);
        if (n.matches(".*(?:^|_)(?:att|at_t)(?:_|$).*") || n.contains("att5g")) return "att";
        if (n.contains("verizon") || n.matches(".*(?:^|_)(?:vzw|vzn)(?:_|$).*")) return "vzw";
        if (n.contains("tmobile") || n.contains("t_mobile") || n.matches(".*(?:^|_)(?:tmo|tmb)(?:_|$).*")) return "tmo";
        if(token(n,"kt|ktt|ktc"))return "kt";
        if(token(n,"chn"))return "chn";
        if(token(n,"uscc"))return "uscc";
        if(token(n,"ltn"))return "ltn";
        if(token(n,"m1|mm1"))return "m1";
        for(String code:new String[]{"dcm","kdi","sbm","skc","luc","tgy","bri","sin","sth","m1","rwc","bmc","tls"})if(token(n,code))return code;
        return "original";
    }
    static final String[] GROUPS={"5g","5g_adv","5g_available","lte","lte_plus","4g","4g_plus","hplus","h","3g","2g","1x","e","g","roaming"};
    static final String[] GROUP_LABELS={"5G","5G avancée (UW / UC / + / A)","5G disponible (contour natif)","LTE","LTE+","4G","4G+","H+","H","3G","2G","1x / 1xRTT","E (EDGE)","G (GPRS)","Itinérance"};
    private static final java.util.concurrent.ConcurrentHashMap<String,java.util.regex.Pattern> TOKENS=new java.util.concurrent.ConcurrentHashMap<>();
    static boolean token(String n,String regex) {
        return TOKENS.computeIfAbsent(regex,k->java.util.regex.Pattern.compile("(?:^|_)(?:"+k+")(?:_|$)")).matcher(n).find();
    }
    static boolean enhanced(String n) {
        return token(n,"plus|uw|uwb|uc|ultra|mmwave|advanced") || n.contains("5guw") || n.contains("5guc") || n.contains("5gplus");
    }
    private static final java.util.concurrent.ConcurrentHashMap<String,String> CACHE_Group=new java.util.concurrent.ConcurrentHashMap<>();
    static String group(String name){return CACHE_Group.computeIfAbsent(name,IconCatalog::classifyGroup);}
    private static String classifyGroup(String name) {
        String n=name.toLowerCase(Locale.ROOT);
        if(n.contains("wifi")||n.contains("wlan")||n.contains("satellite")||n.contains("sos")||n.contains("emergency")||n.contains("airplane")) return "";
        if (!(n.startsWith("stat_sys_data") || n.startsWith("stat_sys_roam") || n.startsWith("stat_sys_mobile") || n.startsWith("stat_sys_signal_roam") || (n.startsWith("ic_")&&(n.contains("mobiledata")||n.contains("mobile_data")||n.contains("roaming")||n.contains("data_type"))))) return "";
        if(n.contains("activity")||n.contains("traffic")||n.contains("arrow")) return "";
        if(token(n,"roaming|roam") && !token(n,"5g|4g|lte|3g|2g|h|hplus|e|g|1x")) return "roaming";
        if(token(n,"5ge|5g_e|5g_evolution")) return "lte";
        if(token(n,"5ga|5g_advanced|5g_a"))return "5g_adv";
        if(token(n,"5g")&&token(n,"available"))return "5g_available";
        if(token(n,"5g|5guw|5guwb|5guc|5gplus|5gmmwave|5gadvanced")) return enhanced(n)?"5g_adv":"5g";
        if(token(n,"4_half_g"))return "4g_plus";
        if(token(n,"3g_plus"))return "hplus";
        if(token(n,"lte|lteplus|lteca|lte_a")) return token(n,"plus|ca|advanced|lteplus|lteca|lte_a")?"lte_plus":"lte";
        if(token(n,"4g|4gplus|4gca")) return token(n,"plus|ca|4gplus|4gca")?"4g_plus":"4g";
        if(token(n,"hplus|hspa_plus|hspap|h_plus")) return "hplus";
        if(token(n,"h|hspa|hsdpa|hsupa")) return "h";
        if(token(n,"3g|umts|evdo|ehrpd")) return "3g";
        if(token(n,"2g|gsm")) return "2g";
        if(token(n,"1x|1xrtt|1xg|1gx|cdma1x")) return "1x";
        if(token(n,"e|edge")) return "e";
        if(token(n,"g|gprs")) return "g";
        return "";
    }
    static boolean activity(String n) {
        n=n.toLowerCase(Locale.ROOT);
        if(n.contains("wifi")||n.contains("wlan")||n.contains("ethernet")||n.contains("satellite")||n.contains("sos")||n.contains("roam")) return false;
        return (n.startsWith("stat_sys_data")||n.startsWith("stat_sys_mobile")||n.startsWith("ic_mobile")||n.startsWith("ic_data")||n.startsWith("ic_cell"))
            && token(n,"activity|traffic|arrow|arrows|in|out|inout|in_out|out_in|updown") && group(n).isEmpty()
            && !token(n,"disabled|disconnected|cross|blocked|off|no|none");
    }
    static boolean network(String n){
        if(!(n.startsWith("stat_sys_data")||n.startsWith("stat_sys_roam")||n.startsWith("stat_sys_mobile")||n.startsWith("stat_sys_signal")||n.startsWith("ic_")))return false;
        return !group(n).isEmpty()||activity(n)||signalKey(n)!=null||n.matches("stat_sys_signal_(?:5level|w16_chn)_[0-5]");
    }
    // Only explicit numbered cellular strength assets, never emergency or no-service indicators.
    static String signalKey(String name){
        String n=name.toLowerCase(Locale.ROOT).replaceAll("_(?:att|at_t|vzw|vzn|verizon|tmo|tmb|tmobile|t_mobile|kt|ktt|ktc|chn|dcm|kdi|sbm|skc|luc|tgy|bri|sin|sth|m1|rwc|bmc|tls|uscc|ltn|mm1)(?=_|$)","");
        return n.matches("(?:stat_sys_signal|stat_sys_mobile_signal|ic_mobile_signal)_[1-5](?:_fully)?")?n:null;
    }
    static String signalFamily(String key){return key.replaceFirst("_[1-5](?=_|$)","_LEVEL");}
    static String signalTarget(java.util.Collection<String> names,String src,String carrier){
        String key=signalKey(src);if(key==null)return null;
        String family=signalFamily(key);java.util.Set<String> levels=new java.util.HashSet<>(),targets=new java.util.HashSet<>();String result=null;
        for(String n:names){String k=signalKey(n);if(k==null||!family.equals(signalFamily(k)))continue;
            if(carrier(n).equals(carrier(src)))levels.add(k);
            if(carrier(n).equals(carrier)){targets.add(k);if(k.equals(key))result=n;}
        }
        return levels.size()>=3&&levels.equals(targets)?result:null;
    }
    private static final java.util.concurrent.ConcurrentHashMap<String,Boolean> CACHE_Usable=new java.util.concurrent.ConcurrentHashMap<>();
    static boolean usable(String n){return CACHE_Usable.computeIfAbsent(n,IconCatalog::classifyUsable);}
    private static boolean classifyUsable(String n) {
        String g=group(n);
        if(g.isEmpty()||(!g.equals("5g_available")&&token(n,"available"))||token(n,"disabled|disconnected|cross|blocked|off|no|none|activity|traffic|arrow|arrows|in|out|inout"))return false;
        if(!g.equals("roaming")&&token(n,"roam|roaming"))return false;
        return g.equals("roaming")||n.startsWith("stat_sys_data_connected_")||n.startsWith("stat_sys_data_fully_connected_")||n.startsWith("stat_sys_data_type_")||n.startsWith("ic_")||n.startsWith("stat_sys_mobile_type_");
    }
    static boolean connected5g(String n){return usable(n)&&(group(n).equals("5g")||group(n).equals("5g_adv"));}
    static ArrayList<String> discover(Resources r){return discover(r,java.util.Collections.emptyMap());}
    static ArrayList<String> discover(Resources r,java.util.Map<Integer,Integer> limits){
        TreeSet<String> names = new TreeSet<>();
        TreeSet<Integer> types = new TreeSet<>();
        for (String anchor : ANCHORS) {
            int id = id(r, anchor);
            if (id != 0) types.add(id & 0xffff0000);
        }
        for (int type : types) {
            // Resource entry IDs are usually dense. Scan the full type, including sparse entries.
            for (int entry = 0, limit=limits.getOrDefault(type,65536); entry < limit; entry++) {
                try {
                    String n = r.getResourceEntryName(type | entry);
                    if (network(n)) names.add(n);
                } catch (Resources.NotFoundException ignored) {}
            }
        }
        // Confirm every name against the installed firmware; never import graphics from another APK.
        for(String n:DCM_INVENTORY) if(network(n)&&id(r,n)!=0)names.add(n);
        // Explicit aliases are a fallback for firmware with different resource tables.
        for (String suffix : Arrays.asList("", "_att", "_vzw", "_tmo", "_tmb", "_tmobile", "_verizon")) {
            for (String base : Arrays.asList("5g", "5g_plus", "5g_uw", "5g_uwb", "5g_uc",
                    "5g_plus_enlarged", "4g", "4g_plus", "lte", "lte_plus", "h", "hplus", "h_plus", "3g", "2g", "1x", "1xrtt", "1gx", "e", "g", "roaming")) {
                String n = "stat_sys_data_connected_" + base + suffix;
                if (id(r,n) != 0) names.add(n);
            }
        }
        for(String prefix:Arrays.asList("stat_sys_signal_","stat_sys_mobile_signal_","ic_mobile_signal_"))for(int level=1;level<=5;level++)for(String suffix:Arrays.asList("","_att","_vzw","_tmo","_tmb","_verizon","_tmobile"))for(String state:Arrays.asList("","_fully")){
            for(String n:Arrays.asList(prefix+level+state+suffix,prefix+level+suffix+state))if(id(r,n)!=0)names.add(n);
        }
        for(int level=0;level<=5;level++)for(String family:Arrays.asList("5level","w16_chn")){String n="stat_sys_signal_"+family+"_"+level;if(id(r,n)!=0)names.add(n);}
        return new ArrayList<>(names);
    }
    static ArrayList<String> choices(ArrayList<String> names,String carrier,String group){
        if(FreePack.CARRIER.equals(carrier))return FreePack.choices(group);
        if("custom".equals(carrier))return new ArrayList<>();
        if(RegionalProfiles.documented(carrier)||RegionalProfiles.singapore(carrier))return RegionalProfiles.choices(names,carrier,group);
        ArrayList<String> out=new ArrayList<>();
        String family=carrier.equals("native_alt")?"original":carrier;
        for(String n:names)if(carrier(n).equals(family)&&usable(n)&&group(n).equals(group))out.add(n);
        // US Cellular uses a 4G label; LTN resources include literal 4G LTE labels.
        if(out.isEmpty()&&((carrier.equals("uscc")&&(group.equals("lte")||group.equals("lte_plus")||group.equals("4g_plus")))||(carrier.equals("ltn")&&(group.equals("4g")||group.equals("4g_plus"))))){
            String target=carrier.equals("uscc")?"4g":group.equals("4g")?"lte":"lte_plus";
            for(String n:names)if(carrier(n).equals(carrier)&&usable(n)&&group(n).equals(target))out.add(n);
        }
        // Native Samsung carrier mappings: Verizon LTE uses its 4G LTE glyph; AT&T LTE+ uses LTE.
        if(out.isEmpty()&&((carrier.equals("vzw")&&(group.equals("lte")||group.equals("lte_plus")||group.equals("4g_plus")))||((carrier.equals("att")||carrier.equals("tmo"))&&group.equals("lte_plus")))){
            String target=carrier.equals("vzw")?"4g":"lte";
            for(String n:names)if(carrier(n).equals(carrier)&&usable(n)&&group(n).equals(target))out.add(n);
        }
        out.sort((a,b)->{int x=score(a),y=score(b);if(carrier.equals("native_alt")){x-=a.contains("one_shaped")?20:0;y-=b.contains("one_shaped")?20:0;}return x==y?a.compareTo(b):Integer.compare(x,y);});
        return out;
    }
    static ArrayList<String> choices(ArrayList<String> names,String carrier,boolean high){return choices(names,carrier,high?"5g_adv":"5g");}
    static final class ChoiceIndex {
        private final java.util.Map<String,ArrayList<String>> entries=new java.util.HashMap<>();
        private final java.util.Map<String,Integer> counts=new java.util.HashMap<>();
        ChoiceIndex(ArrayList<String> names){for(String carrier:CARRIERS){int count=0;for(String group:GROUPS){ArrayList<String> a=choices(names,carrier,group);entries.put(carrier+":"+group,a);if(!a.isEmpty())count++;}counts.put(carrier,count);}}
        ArrayList<String> get(String carrier,String group){ArrayList<String> a=entries.get(carrier+":"+group);return a==null?new ArrayList<>():new ArrayList<>(a);}
        int count(String carrier){return counts.getOrDefault(carrier,0);}
    }
    static int score(String n) {
        return (n.contains("enlarged") ? 10 : 0) + (n.contains("fully") ? 3 : 0)
            + (n.startsWith("stat_sys_data_connected_") ? 0 : 5);
    }
    static Bitmap render(Drawable d, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Rect old = new Rect(d.getBounds());
        d.setBounds(0,0,w,h);
        d.draw(new Canvas(b));
        d.setBounds(old);
        return b;
    }
}
