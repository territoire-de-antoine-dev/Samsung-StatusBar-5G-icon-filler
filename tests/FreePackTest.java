package com.demo.boldneticons;
import java.util.*;
public final class FreePackTest {
  public static void main(String[] args){
    Map<String,String> expected=new LinkedHashMap<>();
    expected.put("5g_adv","5g_cd");expected.put("5g","5g");
    expected.put("lte","internet");expected.put("4g","internet");
    expected.put("lte_plus","internet_plus");expected.put("4g_plus","internet_plus");
    expected.put("hplus","h_plus");
    for(String k:Arrays.asList("h","3g","1x","2g","e","g"))expected.put(k,k);
    Set<String> names=new HashSet<>();
    for(Map.Entry<String,String> e:expected.entrySet()){
      List<String> options=FreePack.choices(e.getKey());
      if(options.size()!=1||!FreePack.owns(options.get(0))||!FreePack.key(options.get(0)).equals(e.getValue()))throw new AssertionError(e);
      names.add(options.get(0));
    }
    if(names.size()!=11)throw new AssertionError("Expected 11 glyphs, got "+names.size());
    for(String k:Arrays.asList("roaming","5g_available","signal","emergency","satellite","wifi","unknown"))
      if(!FreePack.choices(k).isEmpty())throw new AssertionError(k);
    if(FreePack.owns("stat_sys_data_connected_5g")||FreePack.owns("sexy_free_sos")||FreePack.owns(null))throw new AssertionError("Invalid resource accepted");
    System.out.println("Free fan pack mapping tests passed");
  }
}
