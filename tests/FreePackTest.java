package com.demo.boldneticons;
import java.util.*;
public final class FreePackTest {
  public static void main(String[] args){
    Map<String,String> expected=new LinkedHashMap<>();
    expected.put("5g_adv","5g_speed");expected.put("5g","5g");
    expected.put("lte","4ge");expected.put("4g","4g");
    expected.put("lte_plus","4ge_plus");expected.put("4g_plus","4ge_plus");
    expected.put("hplus","h_plus");
    for(String k:Arrays.asList("h","3g","1x","2g","e","g"))expected.put(k,k);
    Set<String> names=new HashSet<>();
    for(Map.Entry<String,String> e:expected.entrySet()){
      List<String> options=FreePack.choices(e.getKey());
      if(options.size()!=1||!FreePack.owns(options.get(0))||!FreePack.key(options.get(0)).equals(e.getValue()))throw new AssertionError(e);
      names.add(options.get(0));
    }
    if(names.size()!=12)throw new AssertionError("Expected 12 glyphs, got "+names.size());
    if(!"4G".equals(FreePack.text("4g"))||!"4Ge".equals(FreePack.text("4ge"))||!"4Ge+".equals(FreePack.text("4ge_plus")))throw new AssertionError("Incorrect LTE labels");
    if(!"sexy_free_4ge".equals(FreePack.migrate("sexy_free_4ge")))throw new AssertionError("Saved 4Ge should be preserved");
    for(String k:Arrays.asList("roaming","5g_available","signal","emergency","satellite","wifi","unknown"))
      if(!FreePack.choices(k).isEmpty())throw new AssertionError(k);
    if(FreePack.owns("stat_sys_data_connected_5g")||FreePack.owns("sexy_free_sos")||FreePack.owns(null))throw new AssertionError("Invalid resource accepted");
    if(FreePack.owns("sexy_free_internet")||FreePack.owns("sexy_free_internet_plus"))throw new AssertionError("Old artwork still exposed");
    if(!"sexy_free_4ge".equals(FreePack.migrate("sexy_free_internet"))||!"sexy_free_4ge_plus".equals(FreePack.migrate("sexy_free_internet_plus")))throw new AssertionError("Migration failed");
    if(FreePack.owns("sexy_free_5g_cd")||!"sexy_free_5g_speed".equals(FreePack.migrate("sexy_free_5g_cd")))throw new AssertionError("5G CD migration failed");
    if(!"sexy_free_5g_speed".equals(FreePack.migrate("sexy_free_5g_speed"))||!FreePack.label("sexy_free_5g_speed").startsWith("5G+"))throw new AssertionError("New glyph unavailable");
    System.out.println("Free fan pack 4.5 mapping and migration tests passed");
  }
}
