package com.demo.boldneticons;
public final class StatusIconPolicyTest {
    public static void main(String[] args){
        for(String s:new String[]{"stat_sys_roaming","stat_sys_roaming_large","stat_sys_signal_roam_cdma","stat_sys_signal_roam_sprint","stat_sys_signal_roam_sw","stat_sys_signal_roaming","stat_sys_data_connected_5g_roaming","ic_mobile_roaming","ic_mobile_signal_roam","stat_sys_data_connected_5g_sos","stat_sys_data_connected_lte_no_service","ic_mobile_activity_wifi","ic_mobile_activity_satellite"})
            if(!StatusIconPolicy.protectedIcon(s)||StatusIconPolicy.standaloneData(s)||StatusIconPolicy.standaloneTraffic(s))throw new AssertionError(s);
        for(String s:new String[]{"stat_sys_data_connected_5g","stat_sys_data_connected_5g_plus","stat_sys_data_fully_connected_lte","stat_sys_mobile_type_4g","ic_5g_mobiledata","ic_mobile_data_lte"})
            if(!StatusIconPolicy.standaloneData(s)||StatusIconPolicy.standaloneTraffic(s))throw new AssertionError(s);
        for(String s:new String[]{"stat_sys_data_activity_inout","stat_sys_data_in","ic_mobile_activity_out","ic_mobile_data_activity","ic_data_rx_tx","stat_sys_mobile_traffic_up","ic_mobiledata_down"})
            if(!StatusIconPolicy.standaloneTraffic(s)||StatusIconPolicy.standaloneData(s))throw new AssertionError(s);
        for(String s:new String[]{"stat_sys_signal_4","stat_sys_data_connected_5g_inout","stat_sys_data_activity_4g","stat_sys_data_connected_lte_activity","ic_mobile_signal_in","ic_mobile_type_5g","ic_wifi_inout"})
            if(StatusIconPolicy.standaloneTraffic(s))throw new AssertionError(s);
        System.out.println("Status icon policy tests passed");
    }
}
