package com.demo.boldneticons;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import java.util.Arrays;

public final class ConfigProvider extends ContentProvider {
    static final String PREFS = "style";
    static final Uri URI = Uri.parse("content://com.demo.boldneticons.style");
    @Override public boolean onCreate() { return true; }
    @Override public Bundle call(String method, String arg, Bundle extras) {
        Context c = getContext();
        if (c == null || !"readStyle".equals(method)) return null;
        int uid = Binder.getCallingUid();
        String[] pkgs = c.getPackageManager().getPackagesForUid(uid);
        if (uid != android.os.Process.myUid() && (pkgs == null || !Arrays.asList(pkgs).contains(IconCatalog.SYSTEMUI)))
            throw new SecurityException("Only SystemUI may read the style");
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Bundle b = new Bundle();
        b.putInt("schema",p.getInt("schema",0));
        b.putString("carrier",p.getString("carrier","original"));
        b.putString("normal",p.getString("normal",""));
        b.putString("enhanced",p.getString("enhanced",""));
        b.putString("sources",p.getString("sources",""));
        b.putString("catalogKey",p.getString("catalogKey",""));
        b.putBoolean("reserve",p.getBoolean("reserve",true));
        b.putBoolean("hideArrows",p.getBoolean("hideArrows",false));
        b.putBoolean("ecoMode",!p.getBoolean("compatibility46",false));
        b.putBoolean("forceAdvanced",p.getBoolean("forceAdvanced",false));
        b.putBoolean("smartN78",p.getBoolean("smartN78",false));
        b.putBoolean("freeRangeFallback",false);
        b.putBoolean("freePccRange",p.getBoolean("freePccRange",false));
        for(String group:IconCatalog.GROUPS) b.putString("style_"+group,p.getString("style_"+group,group.equals("5g")?p.getString("normal",""):group.equals("5g_adv")?p.getString("enhanced",""):""));
        for(String group:IconCatalog.GROUPS)b.putString("source_"+group,p.getString("source_"+group,p.getString("carrier","original")));
        return b;
    }
    @Override public Cursor query(Uri u,String[] p,String s,String[] a,String o) {return null;}
    @Override public String getType(Uri u) {return null;}
    @Override public Uri insert(Uri u,ContentValues v) {throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a) {throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a) {throw new UnsupportedOperationException();}
}
