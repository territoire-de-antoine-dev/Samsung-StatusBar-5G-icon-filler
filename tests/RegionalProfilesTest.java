package com.demo.boldneticons;
import java.util.*;
public final class RegionalProfilesTest {
  private static void equal(Object expected,Object actual){if(!expected.equals(actual))throw new AssertionError(expected+" != "+actual);}
  public static void main(String[] args) {
    String p="stat_sys_data_connected_";
    List<String> all=Arrays.asList(p+"lte",p+"4g_plus",p+"5g",p+"5g_plus",p+"5g_vzw",p+"5g_plus_enlarged",p+"5g_one_shaped",p+"5g_plus_one_shaped");
    for(String id:Arrays.asList("rwc","bmc","tls")){
      equal(Arrays.asList(p+"lte"),RegionalProfiles.choices(all,id,"4g"));
      equal(Arrays.asList(p+"5g_vzw"),RegionalProfiles.choices(all,id,"5g"));
      equal(Arrays.asList(p+"5g_vzw"),RegionalProfiles.choices(all,id,"5g_available"));
      equal(Arrays.asList(p+"5g_plus_enlarged"),RegionalProfiles.choices(all,id,"5g_adv"));
      equal(Collections.emptyList(),RegionalProfiles.choices(all,id,"lte_plus"));
      equal(Collections.emptyList(),RegionalProfiles.choices(all,id,"roaming"));
      equal(Collections.emptyList(),RegionalProfiles.choices(Arrays.asList(p+"5g"),id,"5g"));
    }
    for(String id:Arrays.asList("dcm","sjp")){
      equal(Arrays.asList(p+"5g_one_shaped"),RegionalProfiles.choices(all,id,"5g"));
      equal(Arrays.asList(p+"5g_one_shaped"),RegionalProfiles.choices(all,id,"5g_available"));
      equal(Arrays.asList(p+"5g_plus_one_shaped"),RegionalProfiles.choices(all,id,"5g_adv"));
      equal(Collections.emptyList(),RegionalProfiles.choices(Arrays.asList(p+"5g"),id,"5g"));
    }
    equal(Arrays.asList(p+"4g_plus"),RegionalProfiles.choices(all,"dcm","lte"));
    equal(Collections.emptyList(),RegionalProfiles.choices(all,"sjp","lte"));
    for(String id:Arrays.asList("sin","sth","m1")){
      equal(Collections.emptyList(),RegionalProfiles.choices(all,id,"5g"));
      equal("original",RegionalProfiles.supported(id));
    }
    System.out.println("Verified CSC mapping tests passed");
  }
}
