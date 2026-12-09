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
    private IconCatalog.ChoiceIndex index;
    private String catalogKey="";
    private boolean loading;
    private final Map<String,LinearLayout> rows=new LinkedHashMap<>();
    private final Map<String,RadioButton> radios=new LinkedHashMap<>();
    private final java.util.concurrent.ThreadPoolExecutor previews=createPreviewExecutor();
    private volatile boolean previewActive;
    private static java.util.concurrent.ThreadPoolExecutor createPreviewExecutor(){
        java.util.concurrent.ThreadPoolExecutor ex=new java.util.concurrent.ThreadPoolExecutor(1,1,5,java.util.concurrent.TimeUnit.SECONDS,new java.util.concurrent.LinkedBlockingQueue<>());
        ex.allowCoreThreadTimeOut(true);return ex;
    }
    private final android.util.LruCache<String,Bitmap> previewCache=new android.util.LruCache<String,Bitmap>(4*1024*1024){@Override protected int sizeOf(String key,Bitmap value){return value.getByteCount();}};
    private CheckBox reserve, hideArrows, forceAdvanced, smartN78, freePccRange, autoRestart, ecoMode;
    private final Map<String,IconSelection> selections=new LinkedHashMap<>();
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
        carrier=canonical(prefs.getString("carrier","original"));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        root=column();root.setPadding(dp(20),dp(24),dp(20),dp(28));scroll.addView(root);setContentView(scroll);
        TextView title=text("Sexy Data Icons",30);title.setTypeface(null,android.graphics.Typeface.BOLD);add(root,title,0);
        add(root,text("Choisissez les icônes réseau natives : 2G, 3G, 4G, LTE, 5G et itinérance. Le réseau réel ne change pas.",16),8);
        status=text("Recherche des ressources Samsung SystemUI…",14);add(root,status,20);
        options=column();add(root,options,12);
        details=column();add(root,details,16);
        reserve=new CheckBox(this);reserve.setText("Réserver de l’espace pour les flèches de trafic");reserve.setChecked(prefs.getBoolean("reserve",true));add(root,reserve,12);
        hideArrows=new CheckBox(this);hideArrows.setText("Masquer les flèches de trafic mobile (coché = masquées)");hideArrows.setChecked(prefs.getBoolean("hideArrows",false));add(root,hideArrows,8);
        reserve.setEnabled(!hideArrows.isChecked());hideArrows.setOnCheckedChangeListener((v,checked)->reserve.setEnabled(!checked));
        ecoMode=new CheckBox(this);ecoMode.setText("Mode ultra-éco strict (recommandé)");ecoMode.setChecked(!prefs.getBoolean("compatibility46",false));add(root,ecoMode,8);
        add(root,text("Mode strict : sigles réseau recentrés lorsque les flèches sont masquées ; itinérance Samsung conservée. Aucun hook global de dessin ni de redimensionnement. La compatibilité facultative ajoute uniquement un contrôle de visibilité des flèches. Après une mise à jour du firmware, actualisez le catalogue puis appliquez le style.",13),4);
        forceAdvanced=new CheckBox(this);forceAdvanced.setText("Style 5G avancée sur toute connexion 5G (cosmétique)");forceAdvanced.setChecked(prefs.getBoolean("forceAdvanced",false));add(root,forceAdvanced,8);
        smartN78=new CheckBox(this);smartN78.setText("5G avancée automatique sur n78 (expérimental)");
        smartN78.setChecked(android.os.Build.VERSION.SDK_INT>=31&&prefs.getBoolean("smartN78",false));add(root,smartN78,8);
        add(root,text("Mode strict : bande n78 explicitement confirmée. Repli facultatif ci-dessous uniquement pour une porteuse NR servante sur Free France.",13),4);
        freePccRange=new CheckBox(this);
        freePccRange.setText("Free France : déduction n78 par porteuse NR haute (PCC)");
        freePccRange.setChecked(prefs.getBoolean("freePccRange",false));add(root,freePccRange,4);
        freePccRange.setEnabled(smartN78.isChecked());
        add(root,text("Exige une porteuse NR servante HIGH et un état NR connecté sur Free France, hors itinérance. Une plage globale haute ne suffit jamais. Déduction, pas identification certaine. Le dernier état PCC est conservé jusqu’à un événement radio contraire.",13),4);
        smartN78.setOnCheckedChangeListener((v,checked)->{freePccRange.setEnabled(checked&&smartN78.isEnabled());if(checked)forceAdvanced.setChecked(false);});
        forceAdvanced.setOnCheckedChangeListener((v,checked)->{if(checked)smartN78.setChecked(false);});
        if(smartN78.isChecked())forceAdvanced.setChecked(false);
        add(root,text("Choisissez un glyphe 5G et un glyphe 5G avancée. Détection radio événementielle, y compris NSA, pour une seule SIM active. Si la bande est inconnue, les sigles normaux sont conservés. Les états PCC sont remplacés sur événement ; les mesures CellInfo anciennes expirent. Aucun accès forcé aux données radio.",13),4);
        add(root,text("Affichage uniquement : aucune modification du modem ou de la bande de fréquence.",13),4);
        autoRestart=new CheckBox(this);autoRestart.setText("Redémarrer SystemUI après application (root)");autoRestart.setChecked(prefs.getBoolean("autoRestart",false));add(root,autoRestart,8);
        apply=new Button(this);apply.setText("Appliquer le style");apply.setEnabled(false);add(root,apply,16);
        apply.setOnClickListener(v->save());
        Button restore=new Button(this);restore.setText("Restaurer entièrement le style système");add(root,restore,4);restore.setOnClickListener(v->restore());
        export=new Button(this);export.setText("Exporter les icônes natives (ZIP)");export.setEnabled(false);add(root,export,4);
        export.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/zip");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"Samsung-carrier-icons.zip");startActivityForResult(i,EXPORT);});
        Button refresh=new Button(this);refresh.setText("Actualiser le catalogue");add(root,refresh,4);refresh.setOnClickListener(v->loadCatalog(true));
        add(root,text("Catalogue 4.9.9 · État PCC persistant : pack Free Mobile non officiel, typographie harmonisée. Profils CSC issus des firmwares S23 extraits. Singtel, StarHub et M1 : aucun style distinct établi ; KDDI et SoftBank : CSC non extraits. Les profils vérifiés utilisent les ressources natives locales, sans substitution générique. Activez le module pour SystemUI dans LSPosed. Après application, redémarrez normalement l’appareil pour charger le style.",14),16);
        loadCatalog(false);
    }
    private static String canonical(String c){return RegionalProfiles.supported(c);}
    private void loadCatalog(boolean force){
        if(loading)return;
        loading=true;ready=false;apply.setEnabled(false);export.setEnabled(false);
        status.setText(force?"Actualisation des ressources…":"Chargement du catalogue…");
        new Thread(()->{
            try{
                Resources r=getPackageManager().getResourcesForApplication(IconCatalog.SYSTEMUI);
                CatalogStore store=new CatalogStore(this);
                ArrayList<String> found=store.load(this,r,force);
                IconCatalog.ChoiceIndex prepared=new IconCatalog.ChoiceIndex(found);
                runOnUiThread(()->{
                    if(isDestroyed())return;
                    system=r;names=found;index=prepared;catalogKey=store.key;
                    previewCache.evictAll();loading=false;ready=true;
                    if(!carrier.equals("original")&&!IconSelection.CUSTOM.equals(carrier)&&countStyles(carrier)==0)carrier="original";
                    status.setText(names.size()+" ressources réseau locales");
                    export.setEnabled(!names.isEmpty());drawOptions();showDetails();
                });
            }catch(Throwable e){runOnUiThread(()->{
                if(isDestroyed())return;
                loading=false;ready=false;status.setText("Lecture de SystemUI impossible : "+e.getClass().getSimpleName());apply.setEnabled(false);
            });}
        },"network-catalog").start();
    }
    private ArrayList<String> choices(String c,boolean high){return choices(c,high?"5g_adv":"5g");}
    private ArrayList<String> choices(String c,String group){return index==null?new ArrayList<>():index.get(c,group);}
    private void highlight(){
        for(Map.Entry<String,LinearLayout> e:rows.entrySet()){
            boolean selected=e.getKey().equals(carrier);
            GradientDrawable shape=bg(selected?0x223f73eb:0x12888888,20);if(selected)shape.setStroke(dp(2),BLUE);
            e.getValue().setBackground(shape);radios.get(e.getKey()).setChecked(selected);
        }
    }
    private void drawOptions(){
        options.removeAllViews();rows.clear();radios.clear();
        for(int i=0;i<IconCatalog.CARRIERS.length;i++){
            final String c=IconCatalog.CARRIERS[i]; if(!canonical(c).equals(c))continue; boolean selected=c.equals(carrier);
            if(!c.equals("original")&&!IconSelection.CUSTOM.equals(c)&&countStyles(c)==0)continue;
            ArrayList<String> a=choices(c,false);
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(12),dp(14),dp(12));
            GradientDrawable shape=bg(selected?0x223f73eb:0x12888888,20);if(selected)shape.setStroke(dp(2),BLUE);row.setBackground(shape);
            RadioButton radio=new RadioButton(this);radio.setChecked(selected);radio.setClickable(false);radio.setFocusable(false);row.addView(radio);
            LinearLayout body=column();TextView name=text(IconCatalog.LABELS[i],19);name.setTypeface(null,android.graphics.Typeface.BOLD);body.addView(name);
            body.addView(text(c.equals("original")?"Restaurer le style système":IconSelection.CUSTOM.equals(c)?"Choisir chaque icône indépendamment":countStyles(c)+" familles réseau disponibles"+(RegionalProfiles.canada(c)?" · style partagé Canada":RegionalProfiles.japan(c)?" · One Shaped":""),13));
            row.addView(body,new LinearLayout.LayoutParams(0,-2,1));
            if(!a.isEmpty()&&system!=null){ImageView image=new ImageView(this);image.setBackground(bg(0xff263342,9));image.setPadding(dp(8),dp(6),dp(8),dp(6));row.addView(image,new LinearLayout.LayoutParams(dp(64),dp(42)));preview(image,a.get(0));}
            if((RegionalProfiles.documented(c)||FreePack.CARRIER.equals(c)||TmoPack.carrier(c)||VzwEnhancedPack.carrier(c))&&system!=null){ArrayList<String> plus=choices(c,true);if(!plus.isEmpty()){ImageView image=new ImageView(this);image.setBackground(bg(0xff263342,9));image.setPadding(dp(6),dp(6),dp(6),dp(6));row.addView(image,new LinearLayout.LayoutParams(dp(54),dp(42)));preview(image,plus.get(0));}}
            rows.put(c,row);radios.put(c,radio);
            row.setOnClickListener(v->{if(loading||c.equals(carrier))return;carrier=c;highlight();showDetails();});add(options,row,8);
        }
    }
    private int countStyles(String c){return index==null?0:index.count(c);}
    private void showDetails(){
        details.removeAllViews();selections.clear();
        forceAdvanced.setEnabled(!"original".equals(carrier)&&!RegionalProfiles.singapore(carrier));
        smartN78.setEnabled(android.os.Build.VERSION.SDK_INT>=31&&forceAdvanced.isEnabled());
        freePccRange.setEnabled(smartN78.isEnabled()&&smartN78.isChecked());

        if(RegionalProfiles.singapore(carrier))forceAdvanced.setChecked(false);
        if("original".equals(carrier)){add(details,text("Icônes système d’origine. Le masquage des flèches reste indépendant.",15),4);apply.setEnabled(ready);return;}
        if(RegionalProfiles.documented(carrier))add(details,text(RegionalProfiles.description(carrier),14),6);
        if(TmoPack.carrier(carrier))add(details,text("Pack harmonisé : 14 glyphes (dont 5Ge), 5G natif conservé, autres caractères adaptés au style. Choisissez le profil UC magenta, rouge Free ou monochrome. Itinérance Samsung conservée.",14),6);
        if(VzwEnhancedPack.carrier(carrier))add(details,text("5G et 5G UW Verizon natifs ; 4G et 4G LTE AT&T natifs ; 3G T-Mobile natif. Autres glyphes : tracés vectoriels harmonisés. R disponible comme choix cosmétique ; itinérance système conservée.",14),6);
        if(FreePack.CARRIER.equals(carrier))add(details,text("Édition fan non officielle : 5G+ compact avec traits de vitesse séparés, 4G, 4Ge et 4Ge+, typographie d’origine du pack restaurée (v4.1). Aucun partenariat Free ni changement du réseau réel.",14),6);
        add(details,text("Itinérance et indicateurs associés : toujours Samsung d’origine pour éviter les superpositions.",14),6);
        add(details,text("Personnaliser chaque réseau",20),8);
        add(details,text("Touchez une ligne pour choisir une icône de n’importe quel opérateur et type de données (par exemple 5GE sur 4G). Affichage cosmétique : le réseau réel ne change pas.",14),4);
        int unavailable=0;
        for(int i=0;i<IconCatalog.GROUPS.length;i++){
            String group=IconCatalog.GROUPS[i];
            if("roaming".equals(group))continue;
            ArrayList<IconSelection> all=IconSelection.options(index,group);
            if(all.size()<=1){unavailable++;continue;}
            makePicker(IconCatalog.GROUP_LABELS[i],group,all);
        }
        if(unavailable>0)add(details,text(unavailable+" familles sans variante locale : icônes système conservées.",13),8);
        int signalCount=0;for(String n:names)if(IconCatalog.signalKey(n)!=null&&carrier.equals(IconCatalog.carrier(n)))signalCount++;
        if("chn".equals(carrier)){int complete=0;for(int l=0;l<=5;l++)if(names.contains("stat_sys_signal_5level_"+l)&&names.contains("stat_sys_signal_w16_chn_"+l))complete++;add(details,text("Barres CHN natives : "+complete+"/6 niveaux correspondants. Remplacement seulement si la série est complète.",14),8);}
        add(details,text(signalCount==0?"Barres de réception : aucune variante opérateur native détectée, style Samsung conservé.":"Barres de réception : "+signalCount+" ressources opérateur détectées. Seules les séries de niveaux compatibles sont utilisées.",14),12);
        updateApply();
    }
    private void makePicker(String label,String group,ArrayList<IconSelection> all){
        add(details,text(label,18),12);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView image=new ImageView(this);image.setBackground(bg(0xff263342,12));image.setPadding(dp(10),dp(8),dp(10),dp(8));
        row.addView(image,new LinearLayout.LayoutParams(dp(82),dp(54)));
        Button choose=new Button(this);choose.setAllCaps(false);choose.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        row.addView(choose,new LinearLayout.LayoutParams(0,-2,1));add(details,row,5);
        IconSelection initial=IconSelection.stock();
        boolean same=carrier.equals(canonical(prefs.getString("carrier","")));
        boolean hasStored=same&&prefs.getInt("schema",0)>=(RegionalProfiles.documented(carrier)?5:4)&&prefs.contains("style_"+group);
        String saved=same?prefs.getString("style_"+group,""):"";
        String source=same?prefs.getString("source_"+group,carrier):carrier;
        if(FreePack.CARRIER.equals(source))saved=FreePack.migrate(saved);
        if(!hasStored){
            ArrayList<String> defaults=choices(carrier,group);
            if(!defaults.isEmpty()){saved=defaults.get(0);source=carrier;}
        }
        for(IconSelection option:all)if(option.name.equals(saved)&&option.carrier.equals(source)){initial=option;break;}
        updateChoice(group,initial,choose,image);
        choose.setOnClickListener(v->openPicker(label,group,all,choose,image));
    }
    private void updateChoice(String group,IconSelection choice,Button button,ImageView image){
        selections.put(group,choice);
        button.setText(choice.name.isEmpty()?choice.label:choice.label+"\n"+choice.shortName());
        preview(image,choice.name);updateApply();
    }
    private void openPicker(String label,String group,ArrayList<IconSelection> all,Button button,ImageView image){
        LinearLayout panel=column();panel.setPadding(dp(16),dp(4),dp(16),dp(8));
        EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Ex. AT&T, 5GE, Docomo, LTE");
        add(panel,search,4);
        ListView list=new ListView(this);list.setDividerHeight(dp(1));
        panel.addView(list,new LinearLayout.LayoutParams(-1,dp(360)));
        ArrayList<IconSelection> filtered=new ArrayList<>(all);
        BaseAdapter adapter=new BaseAdapter(){
            @Override public int getCount(){return filtered.size();}
            @Override public Object getItem(int position){return filtered.get(position);}
            @Override public long getItemId(int position){return position;}
            @Override public View getView(int position,View convertView,android.view.ViewGroup parent){
                LinearLayout line;
                if(convertView instanceof LinearLayout)line=(LinearLayout)convertView;
                else{
                    line=new LinearLayout(MainActivity.this);line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(dp(4),dp(8),dp(4),dp(8));
                    ImageView thumb=new ImageView(MainActivity.this);thumb.setBackground(bg(0xff263342,8));thumb.setPadding(dp(6),dp(6),dp(6),dp(6));
                    line.addView(thumb,new LinearLayout.LayoutParams(dp(64),dp(42)));
                    TextView caption=text("",15);caption.setPadding(dp(12),0,0,0);line.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
                }
                IconSelection opt=filtered.get(position);
                ((TextView)line.getChildAt(1)).setText(opt.name.isEmpty()?opt.label:opt.label+"\n"+opt.shortName());
                preview((ImageView)line.getChildAt(0),opt.name);
                return line;
            }
        };
        list.setAdapter(adapter);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle(label+" — choisir une icône").setView(panel).setNegativeButton("Annuler",null).create();
        search.addTextChangedListener(new android.text.TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){filtered.clear();for(IconSelection opt:all)if(opt.matches(s.toString()))filtered.add(opt);adapter.notifyDataSetChanged();}
            @Override public void afterTextChanged(android.text.Editable e){}
        });
        list.setOnItemClickListener((parent,view,position,id)->{updateChoice(group,filtered.get(position),button,image);dialog.dismiss();});
        dialog.show();
    }
    private void preview(ImageView image,String name){
        if(isDestroyed())return;
        final Resources r=system;final String key=catalogKey+"|"+name;
        if(key.equals(image.getTag())&&image.getDrawable()!=null)return;
        image.setTag(key);image.setImageDrawable(null);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if(name.isEmpty()||r==null||isDestroyed())return;
        Bitmap cached=previewCache.get(key);
        if(cached!=null){image.setImageBitmap(cached);return;}
        final java.lang.ref.WeakReference<ImageView> target=new java.lang.ref.WeakReference<>(image);
        previews.execute(()->{
            if(Thread.currentThread().isInterrupted()||!previewActive)return;
            try{
                Bitmap bitmap=previewCache.get(key);
                if(bitmap==null){
                    Drawable d=FreeGlyph.create(r,name);
                    if(d==null)d=TmoGlyph.create(r,name);
                    if(d==null)d=VzwEnhancedGlyph.create(r,name);
                    if(d==null){int id=IconCatalog.id(r,name);if(id==0)return;d=r.getDrawable(id,null).mutate();d.setTint(Color.WHITE);}
                    int w=d.getIntrinsicWidth(),h=d.getIntrinsicHeight();
                    if(w<=0||h<=0||w>512||h>512)return;
                    float scale=Math.min(2f,128f/Math.max(w,h));
                    bitmap=IconCatalog.render(d,Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
                    if(!previewActive)return;
                    previewCache.put(key,bitmap);
                }
                final Bitmap result=bitmap;
                runOnUiThread(()->{ImageView v=target.get();if(previewActive&&!isDestroyed()&&v!=null&&key.equals(v.getTag()))v.setImageBitmap(result);});
            }catch(Exception ignored){}
        });
    }
    @Override protected void onStart(){super.onStart();previewActive=true;if(ready)restoreMissingPreviews(root);}
    @Override protected void onStop(){previewActive=false;previews.getQueue().clear();super.onStop();}
    private void restoreMissingPreviews(View view){
        if(view instanceof ImageView){
            ImageView image=(ImageView)view;Object tag=image.getTag();
            String prefix=catalogKey+"|";
            if(image.getDrawable()==null&&tag instanceof String&&((String)tag).startsWith(prefix))preview(image,((String)tag).substring(prefix.length()));
        }else if(view instanceof android.view.ViewGroup){
            android.view.ViewGroup group=(android.view.ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)restoreMissingPreviews(group.getChildAt(i));
        }
    }
    @Override protected void onDestroy(){previewActive=false;previews.shutdownNow();previewCache.evictAll();super.onDestroy();}
    private void updateApply(){if(apply!=null)apply.setEnabled(ready);}
    private void save(){
        if(!ready||loading)return;
        if(smartN78.isEnabled()&&smartN78.isChecked()){
            IconSelection low=selections.get("5g"),high=selections.get("5g_adv");
            if(low==null||high==null||low.name.isEmpty()||high.name.isEmpty()){
                status.setText("Mode n78 : choisissez les deux glyphes 5G et 5G avancée.");return;
            }
        }
        SharedPreferences.Editor edit=prefs.edit().putInt("schema",7).putString("carrier",carrier)
            .putString("catalogKey",catalogKey).putString("sources",android.text.TextUtils.join(",",names))
            .putBoolean("reserve",reserve.isChecked()).putBoolean("hideArrows",hideArrows.isChecked()).putBoolean("compatibility46",!ecoMode.isChecked())
            .putBoolean("smartN78",smartN78.isEnabled()&&smartN78.isChecked())
            .remove("freeRangeFallback")
            .putBoolean("freePccRange",smartN78.isEnabled()&&smartN78.isChecked()&&freePccRange.isChecked())
            .putBoolean("forceAdvanced",forceAdvanced.isEnabled()&&forceAdvanced.isChecked()&&!smartN78.isChecked())
            .putBoolean("autoRestart",autoRestart.isChecked());
        for(String group:IconCatalog.GROUPS){IconSelection sel=selections.get(group);if(sel==null)sel=IconSelection.stock();edit.putString("style_"+group,sel.name).putString("source_"+group,sel.carrier); }
        if(edit.commit()){status.setText("Style enregistré.");refreshSystem(autoRestart.isChecked());}
        else status.setText("Impossible d’enregistrer le style.");
    }
    private void restore(){
        new android.app.AlertDialog.Builder(this).setTitle("Restaurer les icônes d’origine ?")
            .setMessage("Les styles, le masquage des flèches et la simulation 5G avancée seront désactivés.")
            .setNegativeButton("Annuler",null).setPositiveButton("Restaurer",(d,w)->{
                boolean restart=autoRestart.isChecked();
                if(!prefs.edit().clear().commit()){status.setText("Restauration impossible.");return;}
                carrier="original";hideArrows.setChecked(false);smartN78.setChecked(false);freePccRange.setChecked(false);forceAdvanced.setChecked(false);reserve.setChecked(true);autoRestart.setChecked(false);ecoMode.setChecked(true);
                highlight();showDetails();refreshSystem(restart);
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
