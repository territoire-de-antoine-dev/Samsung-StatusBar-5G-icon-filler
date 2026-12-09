package com.demo.boldneticons;

import java.util.ArrayList;
import java.util.Locale;

/** One selected native glyph and its source profile, independent of the base preset. */
final class IconSelection {
    static final String CUSTOM="custom";
    final String carrier, name, label;
    IconSelection(String carrier,String name,String label){this.carrier=carrier;this.name=name;this.label=label;}
    static IconSelection stock(){return new IconSelection("original","","Conserver l’icône d’origine");}
    static boolean knownSource(String carrier){
        if("original".equals(carrier)||CUSTOM.equals(carrier)||RegionalProfiles.singapore(carrier))return false;
        for(String c:IconCatalog.CARRIERS)if(c.equals(carrier))return true;
        return false;
    }
    static String label(String carrier){
        for(int i=0;i<IconCatalog.CARRIERS.length;i++)if(IconCatalog.CARRIERS[i].equals(carrier))return IconCatalog.LABELS[i];
        return carrier;
    }
    // Roaming remains a separate category; do not offer signal, activity or emergency glyphs.
    static ArrayList<String> allowed(IconCatalog.ChoiceIndex index,String source,String group){
        if("roaming".equals(group))return new ArrayList<>();
        java.util.LinkedHashSet<String> out=new java.util.LinkedHashSet<>(index.get(source,group));
        if(!"roaming".equals(group))for(String other:IconCatalog.GROUPS)if(!"roaming".equals(other))out.addAll(index.get(source,other));
        return new ArrayList<>(out);
    }
    static ArrayList<IconSelection> options(IconCatalog.ChoiceIndex index,String group){
        ArrayList<IconSelection> out=new ArrayList<>();out.add(stock());
        for(String carrier:IconCatalog.CARRIERS){
            if(!knownSource(carrier))continue;
            for(String n:allowed(index,carrier,group))out.add(new IconSelection(carrier,n,label(carrier)));
        }
        return out;
    }
    static boolean valid(IconCatalog.ChoiceIndex index,String group,String carrier,String name){
        return name!=null&&!name.isEmpty()&&knownSource(carrier)&&allowed(index,carrier,group).contains(name);
    }
    boolean matches(String query){
        String hay=(label+" "+carrier+" "+name+" "+shortName()).toLowerCase(Locale.ROOT);
        for(String word:query.trim().toLowerCase(Locale.ROOT).split("\\s+"))if(!hay.contains(word))return false;
        return true;
    }
    String shortName(){if(FreePack.owns(name))return FreePack.label(name);if(TmoPack.owns(name))return TmoPack.label(name);if(VzwEnhancedPack.owns(name))return VzwEnhancedPack.label(name);return name.replace("stat_sys_data_connected_","").replace("stat_sys_data_fully_connected_","");}
}
