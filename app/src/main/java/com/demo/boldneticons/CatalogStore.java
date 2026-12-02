package com.demo.boldneticons;
import android.content.*;
import android.content.pm.*;
import android.content.res.Resources;
import android.os.Build;
import java.util.*;
import java.io.File;
final class CatalogStore {
    final String key;
    final String[] paths;
    CatalogStore(Context c)throws Exception{
        PackageInfo info=c.getPackageManager().getPackageInfo(IconCatalog.SYSTEMUI,0);
        ApplicationInfo a=info.applicationInfo;
        ArrayList<String> files=new ArrayList<>();files.add(a.sourceDir);
        if(a.splitSourceDirs!=null)files.addAll(Arrays.asList(a.splitSourceDirs));
        paths=files.toArray(new String[0]);
        StringBuilder k=new StringBuilder("v37|").append(Build.FINGERPRINT).append('|').append(info.lastUpdateTime).append('|').append(info.versionName);
        for(String path:paths){File f=new File(path);k.append('|').append(path).append(':').append(f.length()).append(':').append(f.lastModified());}
        key=k.toString();
    }
    static ArrayList<String> validate(Resources r,String csv){
        TreeSet<String> out=new TreeSet<>();
        if(csv!=null&&!csv.isEmpty())for(String n:csv.split(","))if(IconCatalog.network(n)&&IconCatalog.id(r,n)!=0)out.add(n);
        return new ArrayList<>(out);
    }
    ArrayList<String> discover(Resources r){return IconCatalog.discover(r,ResourceBounds.read(paths));}
    ArrayList<String> load(Context c,Resources r,boolean force){
        SharedPreferences cache=c.getSharedPreferences("catalog_v37",Context.MODE_PRIVATE);
        if(!force&&key.equals(cache.getString("key",""))){
            ArrayList<String> found=validate(r,cache.getString("names",""));
            if(!found.isEmpty())return found;
        }
        ArrayList<String> found=discover(r);
        if(!found.isEmpty())cache.edit().putString("key",key).putString("names",android.text.TextUtils.join(",",found)).apply();
        return found;
    }
}
