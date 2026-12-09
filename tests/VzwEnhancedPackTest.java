package com.demo.boldneticons;
import java.util.*;
public final class VzwEnhancedPackTest {
    public static void main(String[] args){
        String[] groups={"5g","5g_adv","4g","lte","3g"};
        String[] refs={"5g_vzw","5g_uwb_vzw","4g_att","lte_att","3g_tmo"};
        List<String> local=new ArrayList<>();
        for(String ref:refs)local.add("stat_sys_data_connected_"+ref);
        for(int i=0;i<groups.length;i++){
            ArrayList<String> actual=VzwEnhancedPack.choices(local,groups[i]);
            if(actual.size()!=1||!actual.get(0).equals(local.get(i))||VzwEnhancedPack.owns(actual.get(0)))throw new AssertionError(groups[i]);
            if(!VzwEnhancedPack.choices(Collections.emptyList(),groups[i]).isEmpty())throw new AssertionError("no fake native glyph");
        }
        Set<String> labels=new HashSet<>();
        for(String group:new String[]{"1x","2g","e","g","h","hplus","4g_plus","lte_plus"})for(String n:VzwEnhancedPack.choices(local,group))if(VzwEnhancedPack.owns(n))labels.add(VzwEnhancedPack.label(n));
        if(!labels.equals(new HashSet<>(Arrays.asList("1X","2G","R","E","G","H","H+","3G+","4G+","LTE+"))))throw new AssertionError(labels);
        if(!VzwEnhancedPack.choices(local,"roaming").isEmpty()||!VzwEnhancedPack.choices(local,"5g_available").isEmpty())throw new AssertionError("protected status");
        System.out.println("VZW Enhanced: five exact native mappings and ten independent outline glyphs passed");
    }
}
