package com.demo.boldneticons;

import java.util.Locale;
import java.util.regex.Pattern;

/** Fail closed: never treat a composite roaming/status icon as a data label or a traffic arrow. */
final class StatusIconPolicy {
    private static final Pattern PROTECTED=Pattern.compile("roam|emergency|sos|satellite|wifi|wlan|ethernet|airplane|airplane_mode|no_service|noservice|no_sim|nosim|disabled|disconnected|blocked|cross|exclamation|(?:^|_)(?:off|none|no)(?:_|$)");
    private static final Pattern RAT=Pattern.compile("(?:^|_)(?:[2345]g[a-z0-9]*|lte[a-z0-9]*|h|hplus|hspa[a-z]*|hsdpa|hsupa|umts|evdo|ehrpd|edge|gprs|gsm|cdma[a-z0-9]*|1x[a-z0-9]*|e|g)(?:_|$)");
    private static final Pattern ARROW=Pattern.compile("(?:^|_)(?:activity|traffic|arrow|arrows|in|out|inout|in_out|out_in|updown|up_down|down_up|up|down|upload|download|rx|tx|rxtx|rx_tx|tx_rx)(?:_|$)");
    private static final Pattern DATA_PREFIX=Pattern.compile("^(?:stat_sys_data_(?:connected|fully_connected|type)_|stat_sys_mobile_type_|ic_(?:[a-z0-9_]*mobiledata|[a-z0-9_]*mobile_data|[a-z0-9_]*data_type)(?:_|$))");
    private static final Pattern TRAFFIC_PREFIX=Pattern.compile("^(?:stat_sys_(?:data|mobile|cellular)(?:_|$)|ic_(?:mobile|data|cell|cellular)(?:_|$)|ic_(?:mobiledata|dataactivity)(?:_|$))");
    static boolean protectedIcon(String name){
        return name==null||PROTECTED.matcher(name.toLowerCase(Locale.ROOT)).find();
    }
    static boolean standaloneData(String name){
        if(protectedIcon(name))return false;
        String n=name.toLowerCase(Locale.ROOT);
        return DATA_PREFIX.matcher(n).find()&&!ARROW.matcher(n).find()&&!n.contains("signal");
    }
    static boolean standaloneTraffic(String name){
        if(protectedIcon(name))return false;
        String n=name.toLowerCase(Locale.ROOT);
        return TRAFFIC_PREFIX.matcher(n).find()&&ARROW.matcher(n).find()&&!RAT.matcher(n).find()
            &&!n.contains("signal")&&!n.contains("type")&&!n.contains("connected");
    }
}
