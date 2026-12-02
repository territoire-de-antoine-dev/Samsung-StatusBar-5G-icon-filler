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
import java.util.LinkedHashMap;
import java.util.Map;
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
    private CheckBox reserve, hideArrows, forceAdvanced, autoRestart;
    private final Map<String,Spinner> pickers=new LinkedHashMap<>();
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
        add(root,text("Choisissez les icônes réseau natives : 2G, 3G, 4G, LTE, 5G et itinérance. Le réseau réel ne change pas.",16),8);
        status=text("Recherche des ressources Samsung SystemUI…",14);add(root,status,20);
        options=column();add(root,options,12);
        details=column();add(root,details,16);
        reserve=new CheckBox(this);reserve.setText("Réserver de l’espace pour les flèches de trafic");reserve.setChecked(prefs.getBoolean("reserve",true));add(root,reserve,12);
        hideArrows=new CheckBox(this);hideArrows.setText("Masquer les flèches de trafic mobile");hideArrows.setChecked(prefs.getBoolean("hideArrows",false));add(root,hideArrows,8);
        reserve.setEnabled(!hideArrows.isChecked());hideArrows.setOnCheckedChangeListener((v,checked)->reserve.setEnabled(!checked));
        forceAdvanced=new CheckBox(this);forceAdvanced.setText("Style 5G avancée sur toute connexion 5G (cosmétique)");forceAdvanced.setChecked(prefs.getBoolean("forceAdvanced",false));add(root,forceAdvanced,8);
        add(root,text("Affichage uniquement : aucune modification du modem ou de la bande de fréquence.",13),4);
        autoRestart=new CheckBox(this);autoRestart.setText("Redémarrer SystemUI après application (root)");autoRestart.setChecked(prefs.getBoolean("autoRestart",false));add(root,autoRestart,8);
        apply=new Button(this);apply.setText("Appliquer le style");apply.setEnabled(false);add(root,apply,16);
        apply.setOnClickListener(v->save());
        Button restore=new Button(this);restore.setText("Restaurer entièrement le style système");add(root,restore,4);restore.setOnClickListener(v->restore());
        export=new Button(this);export.setText("Exporter les icônes natives (ZIP)");export.setEnabled(false);add(root,export,4);
        export.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/zip");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"Samsung-carrier-icons.zip");startActivityForResult(i,EXPORT);});
        add(root,text("Catalogue 3.6 : Japon, Canada et Singapour comparés. Les profils CSC utilisent uniquement des ressources natives locales. Les configurations de référence viennent de modèles Android 17 plus récents ; les profils non documentés ne sont pas simulés. Activez le module pour SystemUI dans LSPosed. Après application, redémarrez normalement l’appareil pour charger le style.",14),16);
        new Thread(()->{
            try {
                system=getPackageManager().getResourcesForApplication(IconCatalog.SYSTEMUI);
                names=IconCatalog.discover(system);
                runOnUiThread(()->{ready=true;if(!carrier.equals("original")&&countStyles(carrier)==0)carrier="original";int verified=0;for(String n:IconCatalog.DCM_INVENTORY)if(names.contains(n))verified++;status.setText(names.size()+" ressources réseau locales · "+verified+"/"+IconCatalog.DCM_INVENTORY.length+" noms de l’inventaire DCM retrouvés");export.setEnabled(!names.isEmpty());drawOptions();showDetails();});
            }catch(Throwable e){runOnUiThread(()->{status.setText("Lecture de SystemUI impossible : "+e.getClass().getSimpleName());ready=true;drawOptions();showDetails();});}
        }).start();
    }
    private ArrayList<String> choices(String c,boolean high){return IconCatalog.choices(names,c,high);}
    private void drawOptions(){
        options.removeAllViews();
        for(int i=0;i<IconCatalog.CARRIERS.length;i++){
            final String c=IconCatalog.CARRIERS[i]; boolean selected=c.equals(carrier);
            if(!c.equals("original")&&countStyles(c)==0)continue;
            ArrayList<String> a=choices(c,false),b=choices(c,true);
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(12),dp(14),dp(12));
            GradientDrawable shape=bg(selected?0x223f73eb:0x12888888,20);if(selected)shape.setStroke(dp(2),BLUE);row.setBackground(shape);
            RadioButton radio=new RadioButton(this);radio.setChecked(selected);radio.setClickable(false);radio.setFocusable(false);row.addView(radio);
            LinearLayout body=column();TextView name=text(IconCatalog.LABELS[i],19);name.setTypeface(null,android.graphics.Typeface.BOLD);body.addView(name);
            body.addView(text(c.equals("original")?"Restaurer le style système":countStyles(c)+" familles réseau disponibles",13));
            row.addView(body,new LinearLayout.LayoutParams(0,-2,1));
            if(!a.isEmpty()&&system!=null){ImageView image=new ImageView(this);image.setBackground(bg(0xff263342,9));image.setPadding(dp(8),dp(6),dp(8),dp(6));row.addView(image,new LinearLayout.LayoutParams(dp(64),dp(42)));preview(image,a.get(0));}
            row.setOnClickListener(v->{carrier=c;drawOptions();showDetails();});add(options,row,8);
        }
    }
    private int countStyles(String c){int n=0;for(String g:IconCatalog.GROUPS)if(!IconCatalog.choices(names,c,g).isEmpty())n++;return n;}
    private void showDetails(){
        details.removeAllViews();pickers.clear();
        forceAdvanced.setEnabled(!"original".equals(carrier)&&!RegionalProfiles.singapore(carrier));
        if(RegionalProfiles.singapore(carrier))forceAdvanced.setChecked(false);
        if("original".equals(carrier)){add(details,text("Icônes système d’origine. Le masquage des flèches reste indépendant.",15),4);apply.setEnabled(ready);return;}
        if(RegionalProfiles.documented(carrier))add(details,text(RegionalProfiles.description(carrier),14),6);
        for(int i=0;i<IconCatalog.GROUPS.length;i++){
            String group=IconCatalog.GROUPS[i];
            pickers.put(group,makePicker(IconCatalog.GROUP_LABELS[i],group));
        }
        int signalCount=0;for(String n:names)if(IconCatalog.signalKey(n)!=null&&carrier.equals(IconCatalog.carrier(n)))signalCount++;
        if("chn".equals(carrier)){int complete=0;for(int l=0;l<=5;l++)if(names.contains("stat_sys_signal_5level_"+l)&&names.contains("stat_sys_signal_w16_chn_"+l))complete++;add(details,text("Barres CHN natives : "+complete+"/6 niveaux correspondants. Remplacement seulement si la série est complète.",14),8);}
        add(details,text(signalCount==0?"Barres de réception : aucune variante opérateur native détectée, style Samsung conservé.":"Barres de réception : "+signalCount+" ressources opérateur détectées. Seules les séries de niveaux compatibles sont utilisées.",14),12);
        updateApply();
    }
    private Spinner makePicker(String label,String group){
        add(details,text(label,18),12);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView image=new ImageView(this);image.setBackground(bg(0xff263342,12));image.setPadding(dp(12),dp(10),dp(12),dp(10));row.addView(image,new LinearLayout.LayoutParams(dp(100),dp(62)));
        Spinner spinner=new Spinner(this);ArrayList<String> entries=new ArrayList<>();entries.add("Conserver l’icône d’origine");entries.addAll(IconCatalog.choices(names,carrier,group));
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,entries);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);
        row.addView(spinner,new LinearLayout.LayoutParams(0,-2,1));add(details,row,5);
        if(entries.size()==1)add(details,text(RegionalProfiles.documented(carrier)?"Aucun changement documenté ou ressource locale absente.":"Aucune ressource native correspondante trouvée.",13),4);
        String stored=carrier.equals(prefs.getString("carrier",""))?prefs.getString("style_"+group,group.equals("5g")?prefs.getString("normal",""):group.equals("5g_adv")?prefs.getString("enhanced",""):""):"";
        boolean hasStored=carrier.equals(prefs.getString("carrier",""))&&prefs.getInt("schema",0)>=4&&prefs.contains("style_"+group);
        spinner.setSelection(hasStored?Math.max(0,entries.indexOf(stored)):(entries.contains(stored)&&!stored.isEmpty()?entries.indexOf(stored):entries.size()>1?1:0));
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> p,View v,int pos,long id){preview(image,pos==0?"":entries.get(pos));updateApply();}
            @Override public void onNothingSelected(AdapterView<?> p){preview(image,"");}
        });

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
    private void updateApply(){if(apply!=null)apply.setEnabled(ready);}
    private void save(){
        ArrayList<String> sources=new ArrayList<>();for(String n:names)if(IconCatalog.network(n))sources.add(n);
        SharedPreferences.Editor edit=prefs.edit().putInt("schema",4).putString("carrier",carrier)
            .putString("sources",android.text.TextUtils.join(",",sources))
            .putBoolean("reserve",reserve.isChecked()).putBoolean("hideArrows",hideArrows.isChecked())
            .putBoolean("forceAdvanced",forceAdvanced.isEnabled()&&forceAdvanced.isChecked())
            .putBoolean("autoRestart",autoRestart.isChecked());
        for(String group:IconCatalog.GROUPS)edit.putString("style_"+group,selected(pickers.get(group)));
        if(edit.commit()){status.setText("Style enregistré.");refreshSystem(autoRestart.isChecked());}
        else status.setText("Impossible d’enregistrer le style.");
    }
    private void restore(){
        new android.app.AlertDialog.Builder(this).setTitle("Restaurer les icônes d’origine ?")
            .setMessage("Les styles, le masquage des flèches et la simulation 5G avancée seront désactivés.")
            .setNegativeButton("Annuler",null).setPositiveButton("Restaurer",(d,w)->{
                boolean restart=autoRestart.isChecked();
                if(!prefs.edit().clear().commit()){status.setText("Restauration impossible.");return;}
                carrier="original";hideArrows.setChecked(false);forceAdvanced.setChecked(false);reserve.setChecked(true);autoRestart.setChecked(false);
                drawOptions();showDetails();refreshSystem(restart);
            }).show();
    }
    private void refreshSystem(boolean restart){
        if(!restart){status.setText("Configuration enregistrée. Redémarrage de SystemUI nécessaire.");return;}
        status.setText("Demande de redémarrage de SystemUI…");apply.setEnabled(false);
        new Thread(()->{
            String result;
            try{
                Process process=new ProcessBuilder("su","-c","pkill -TERM -x com.android.systemui").redirectErrorStream(true).start();
                boolean finished=process.waitFor(15,java.util.concurrent.TimeUnit.SECONDS);
                if(!finished){process.destroy();result="Autorisation root non obtenue à temps. Redémarrez manuellement.";}
                else if(process.exitValue()==0)result="Signal de redémarrage envoyé à SystemUI.";
                else result="Root refusé ou SystemUI introuvable. Redémarrez manuellement.";
            }catch(Throwable t){result="Redémarrage automatique indisponible. Redémarrez manuellement.";}
            final String message=result;runOnUiThread(()->{status.setText(message);updateApply();});
        }).start();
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
