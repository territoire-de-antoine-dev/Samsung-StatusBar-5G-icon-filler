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
    static ArrayList<IconSelection> options(IconCatalog.ChoiceIndex index,String group){
        ArrayList<IconSelection> out=new ArrayList<>();out.add(stock());
        for(String carrier:IconCatalog.CARRIERS){
            if(!knownSource(carrier))continue;
            for(String n:index.get(carrier,group))out.add(new IconSelection(carrier,n,label(carrier)));
        }
        return out;
    }
    static boolean valid(IconCatalog.ChoiceIndex index,String group,String carrier,String name){
        return name!=null&&!name.isEmpty()&&knownSource(carrier)&&index.get(carrier,group).contains(name);
    }
    boolean matches(String query){
        String hay=(label+" "+carrier+" "+name).toLowerCase(Locale.ROOT);
        for(String word:query.trim().toLowerCase(Locale.ROOT).split("\\s+"))if(!hay.contains(word))return false;
        return true;
    }
    String shortName(){return name.replace("stat_sys_data_connected_","").replace("stat_sys_data_fully_connected_","");}
}
