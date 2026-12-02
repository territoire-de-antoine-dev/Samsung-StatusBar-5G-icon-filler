package com.demo.boldneticons;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
public final class RegionalProfilesTest {
  private static void equal(Object expected,Object actual) {
    if(!expected.equals(actual))throw new AssertionError(expected+" != "+actual);
  }
  public static void main(String[] args) {
    String p="stat_sys_data_connected_";
    List<String> all=Arrays.asList(p+"lte",p+"lte_plus",p+"5g",p+"5g_plus",p+"5g_plus_enlarged");
    for(String id:Arrays.asList("rwc","bmc","tls")) {
      equal(Arrays.asList(p+"lte"),RegionalProfiles.choices(all,id,"4g"));
      equal(Arrays.asList(p+"5g_plus_enlarged",p+"5g_plus"),RegionalProfiles.choices(all,id,"5g_adv"));
      equal(Collections.emptyList(),RegionalProfiles.choices(all,id,"roaming"));
      equal(Collections.emptyList(),RegionalProfiles.choices(all,id,"3g"));
    }
    for(String id:Arrays.asList("sin","sth","m1")) {
      equal(Arrays.asList(p+"5g"),RegionalProfiles.choices(all,id,"5g"));
      equal(Arrays.asList(p+"5g",p+"5g_plus"),RegionalProfiles.choices(all,id,"5g_adv"));
      equal(Collections.emptyList(),RegionalProfiles.choices(all,id,"lte"));
      equal(Collections.emptyList(),RegionalProfiles.choices(Collections.emptyList(),id,"5g"));
    }
    equal(Collections.emptyList(),RegionalProfiles.choices(all,"dcm","5g"));
    System.out.println("Regional profile tests passed");
  }
}
