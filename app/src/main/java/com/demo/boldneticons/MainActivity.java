package com.demo.boldneticons;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class MainActivity extends Activity {
    private static final int EXPORT=41;
    private final int BLUE=Color.rgb(63,115,235);
    private LinearLayout root, options, details;
    private TextView status;
    private Button apply, export;
    private Spinner normal, enhanced;
    private ImageView normalPreview, enhancedPreview;
    private CheckBox reserve;
    private SharedPreferences prefs;
    private Resources system;
    private ArrayList<String> names=new ArrayList<>();
    private String carrier="original";
    private boolean ready;
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);return v;}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private void add(LinearLayout parent,View view,int margin){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(margin);parent.addView(view,p);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if (getActionBar()!=null) getActionBar().hide();
        prefs=getSharedPreferences(ConfigProvider.PREFS,MODE_PRIVATE);
        carrier=prefs.getString("carrier","original");
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        root=column();root.setPadding(dp(20),dp(24),dp(20),dp(28));scroll.addView(root);setContentView(scroll);
        TextView title=text("Style réseau mobile",30);title.setTypeface(null,android.graphics.Typeface.BOLD);add(root,title,0);
        add(root,text("Choisissez les icônes 5G natives de votre opérateur. Le réseau réel ne change pas.",16),8);
        status=text("Recherche des ressources Samsung SystemUI…",14);add(root,status,20);
        options=column();add(root,options,12);
        details=column();add(root,details,16);
        reserve=new CheckBox(this);reserve.setText("Réserver de l’espace pour les flèches de trafic");reserve.setChecked(prefs.getBoolean("reserve",true));add(root,reserve,12);
        apply=new Button(this);apply.setText("Appliquer le style");apply.setEnabled(false);add(root,apply,16);
        apply.setOnClickListener(v->save());
        export=new Button(this);export.setText("Exporter les icônes natives (ZIP)");export.setEnabled(false);add(root,export,4);
        export.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/zip");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"Samsung-carrier-icons.zip");startActivityForResult(i,EXPORT);});
        add(root,text("Les styles disponibles dépendent du firmware. Activez le module pour SystemUI dans LSPosed. Après application, redémarrez normalement l’appareil pour charger le style.",14),16);
        new Thread(()->{
            try {
                system=getPackageManager().getResourcesForApplication(IconCatalog.SYSTEMUI);
                names=IconCatalog.discover(system);
                runOnUiThread(()->{ready=true;status.setText(names.size()+" ressources réseau trouvées dans SystemUI");export.setEnabled(!names.isEmpty());drawOptions();showDetails();});
            }catch(Throwable e){runOnUiThread(()->{status.setText("Lecture de SystemUI impossible : "+e.getClass().getSimpleName());ready=true;drawOptions();showDetails();});}
        }).start();
    }
    private ArrayList<String> choices(String c,boolean high){return IconCatalog.choices(names,c,high);}
    private void drawOptions(){
        options.removeAllViews();
        for(int i=0;i<IconCatalog.CARRIERS.length;i++){
            final String c=IconCatalog.CARRIERS[i]; boolean selected=c.equals(carrier);
            ArrayList<String> a=choices(c,false),b=choices(c,true);
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(12),dp(14),dp(12));
            GradientDrawable shape=bg(selected?0x223f73eb:0x12888888,20);if(selected)shape.setStroke(dp(2),BLUE);row.setBackground(shape);
            RadioButton radio=new RadioButton(this);radio.setChecked(selected);radio.setClickable(false);radio.setFocusable(false);row.addView(radio);
            LinearLayout body=column();TextView name=text(IconCatalog.LABELS[i],19);name.setTypeface(null,android.graphics.Typeface.BOLD);body.addView(name);
            body.addView(text(c.equals("original")?"Restaurer le style système":a.size()+" variante(s) 5G · "+b.size()+" 5G avancée",13));
            row.addView(body,new LinearLayout.LayoutParams(0,-2,1));
            if(!a.isEmpty()&&system!=null){ImageView image=new ImageView(this);image.setBackground(bg(0xff263342,9));image.setPadding(dp(8),dp(6),dp(8),dp(6));row.addView(image,new LinearLayout.LayoutParams(dp(64),dp(42)));preview(image,a.get(0));}
            row.setOnClickListener(v->{carrier=c;drawOptions();showDetails();});add(options,row,8);
        }
    }
    private void showDetails(){
        details.removeAllViews();
        if("original".equals(carrier)){add(details,text("Aucun remplacement des icônes système.",15),4);apply.setEnabled(ready);return;}
        normal=makePicker("5G standard",false);enhanced=makePicker("5G avancée (UC / UW / +)",true);
        updateApply();
    }
    private Spinner makePicker(String label,boolean high){
        add(details,text(label,18),12);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView image=new ImageView(this);image.setBackground(bg(0xff263342,12));image.setPadding(dp(12),dp(10),dp(12),dp(10));row.addView(image,new LinearLayout.LayoutParams(dp(100),dp(62)));
        Spinner spinner=new Spinner(this);ArrayList<String> entries=new ArrayList<>();entries.add("Conserver l’icône d’origine");entries.addAll(choices(carrier,high));
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,entries);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);
        row.addView(spinner,new LinearLayout.LayoutParams(0,-2,1));add(details,row,5);
        if(entries.size()==1)add(details,text("Aucune ressource native correspondante trouvée.",13),4);
        String stored=carrier.equals(prefs.getString("carrier",""))?prefs.getString(high?"enhanced":"normal",""):"";
        spinner.setSelection(stored.isEmpty()?(entries.size()>1?1:0):Math.max(0,entries.indexOf(stored)));
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> p,View v,int pos,long id){preview(image,pos==0?"":entries.get(pos));updateApply();}
            @Override public void onNothingSelected(AdapterView<?> p){preview(image,"");}
        });
        if(high)enhancedPreview=image;else normalPreview=image;
        return spinner;
    }
    private void preview(ImageView image,String name){
        try{
            int id=IconCatalog.id(system,name);
            if(id==0){image.setImageDrawable(null);return;}
            Drawable d=system.getDrawable(id,null).mutate();d.setTint(Color.WHITE);image.setImageDrawable(d);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        }catch(Throwable e){image.setImageDrawable(null);}
    }
    private String selected(Spinner s){return s==null||s.getSelectedItemPosition()<=0?"":String.valueOf(s.getSelectedItem());}
    private void updateApply(){if(apply!=null)apply.setEnabled(ready&&("original".equals(carrier)||!selected(normal).isEmpty()||!selected(enhanced).isEmpty()));}
    private void save(){
        ArrayList<String> sources=new ArrayList<>();for(String n:names)if(IconCatalog.connected5g(n))sources.add(n);
        boolean ok=prefs.edit().putString("carrier",carrier)
            .putString("normal","original".equals(carrier)?"":selected(normal))
            .putString("enhanced","original".equals(carrier)?"":selected(enhanced))
            .putString("sources",android.text.TextUtils.join(",",sources))
            .putBoolean("reserve",reserve.isChecked()).commit();
        status.setText(ok?"Style enregistré : redémarrage normal nécessaire.":"Impossible d’enregistrer le style.");
        Toast.makeText(this,ok?"Style enregistré":"Échec de l’enregistrement",Toast.LENGTH_LONG).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=EXPORT||result!=RESULT_OK||data==null||data.getData()==null)return;
        final android.net.Uri dest=data.getData();export.setEnabled(false);
        new Thread(()->{
            int count=0;
            try(OutputStream output=getContentResolver().openOutputStream(dest);ZipOutputStream zip=new ZipOutputStream(output)){
                StringBuilder list=new StringBuilder("carrier,resource,width,height\n");
                for(String n:names){
                    String c=IconCatalog.carrier(n);if("original".equals(c))continue;
                    try{
                        Drawable d=system.getDrawable(IconCatalog.id(system,n),null);
                        int w=d.getIntrinsicWidth(),h=d.getIntrinsicHeight();if(w<=0||h<=0||w>512||h>512)continue;
                        Bitmap bitmap=IconCatalog.render(d,w,h);
                        zip.putNextEntry(new ZipEntry(c+"/"+n+".png"));bitmap.compress(Bitmap.CompressFormat.PNG,100,zip);zip.closeEntry();
                        list.append(c).append(',').append(n).append(',').append(w).append(',').append(h).append('\n');count++;
                    }catch(Resources.NotFoundException ignored){}
                }
                zip.putNextEntry(new ZipEntry("resources.csv"));zip.write(list.toString().getBytes(StandardCharsets.UTF_8));zip.closeEntry();
                final int total=count;runOnUiThread(()->{export.setEnabled(true);status.setText(total+" icônes exportées en PNG depuis le firmware.");});
            }catch(Throwable e){runOnUiThread(()->{export.setEnabled(true);status.setText("Export impossible : "+e.getClass().getSimpleName());});}
        }).start();
    }
}
