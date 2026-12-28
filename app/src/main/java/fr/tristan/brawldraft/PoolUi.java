package fr.tristan.brawldraft;

import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.widget.*;
import java.util.*;

/**
 * Hors draft, dans l'appli uniquement (v6, retour Tristan : l'overlay ne
 * contient que ce qui sert à draft). Choix du pool maxés + historique,
 * mêmes SharedPreferences "draft" que l'overlay lit pour recommander.
 */
public class PoolUi {
    private final Context ctx; private final SharedPreferences prefs;
    private final Set<String> pool;
    private LinearLayout grid; private TextView counter, historyView, memoryView;
    private int sort=0; private String query="";

    public PoolUi(Context ctx){
        this.ctx=ctx;
        prefs=ctx.getSharedPreferences("draft",Context.MODE_PRIVATE);
        pool=Collection.loadPool(prefs);
    }
    private int dp(int v){return (int)(v*ctx.getResources().getDisplayMetrics().density);}
    private GradientDrawable round(int color){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color);g.setCornerRadius(dp(16));return g;
    }
    private TextView text(String s,int size){
        return BsStyle.text(ctx,s,size);
    }
    private Button chip(String txt,boolean sel,android.view.View.OnClickListener cb){
        Button b=new Button(ctx);b.setText(txt);b.setAllCaps(false);
        BsStyle.title(ctx,b,13,Color.WHITE);
        b.setBackground(sel?BsStyle.buttonBg(ctx,BsStyle.YELLOW,0xFFB88600)
            :BsStyle.chunky(ctx,0xFF0D214F,12,BsStyle.LINE,1));
        if(sel)b.setTextColor(BsStyle.INK);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(44));
        lp.setMargins(dp(2),dp(2),dp(2),dp(2));b.setLayoutParams(lp);
        b.setOnClickListener(cb);return b;
    }
    private void save(){prefs.edit().putStringSet("pool",new HashSet<>(pool)).apply();}

    /** Section pool + historique à ajouter à l'écran principal. */
    public void addTo(LinearLayout root){
        // v20 : import par tag (API officielle via proxy RoyaleAPI,
        // clé personnelle saisie ici, stockée sur le téléphone seul).
        LinearLayout sec=BsStyle.card(ctx,root,"Importer mes brawlers avec mon tag",BsStyle.CYAN);
        sec.addView(text("Récupère niveau, gadgets, star powers et gears de "
            +"tous tes brawlers débloqués. L'API ne donne ni hypercharge ni "
            +"buffies : celles déjà connues (scan, appui long) sont gardées.",14));
        EditText tagIn=new EditText(ctx);
        tagIn.setHint("Ton tag joueur, ex. #ABC123");
        tagIn.setText(prefs.getString("apiTag",""));
        tagIn.setTextSize(15); BsStyle.styleInput(ctx,tagIn); sec.addView(tagIn);
        EditText keyIn=new EditText(ctx);
        keyIn.setHint("Ta clé API Supercell (reste sur ton téléphone)");
        keyIn.setInputType(android.text.InputType.TYPE_CLASS_TEXT
            |android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyIn.setText(prefs.getString("apiToken",""));
        keyIn.setTextSize(15); BsStyle.styleInput(ctx,keyIn); sec.addView(keyIn);
        TextView importStatus=text("",14); sec.addView(importStatus);
        Button importBtn=BsStyle.button(ctx,"Importer depuis mon tag",
            BsStyle.GREEN,0xFF1B7A12,16);
        importBtn.setOnClickListener(v->{
            String tag=ApiImport.normalizeTag(tagIn.getText().toString());
            String token=keyIn.getText().toString().trim();
            if(tag==null){importStatus.setText("Tag invalide : copie-le depuis "
                +"ton profil en jeu (il commence par #).");return;}
            if(token.isEmpty()){importStatus.setText("Il manque ta clé API : "
                +"crée-la sur developer.brawlstars.com (bouton ci-dessous) "
                +"avec l'IP "+ApiImport.PROXY_IP+", puis colle-la ici.");return;}
            prefs.edit().putString("apiTag","#"+tag).putString("apiToken",token).apply();
            importBtn.setEnabled(false);
            importStatus.setText("Import en cours…");
            new Thread(()->{
                try{
                    ApiImport.Result r=ApiImport.fetch(tag,token);
                    Map<String,Collection.Info> coll=Collection.load(prefs);
                    List<String> changes=ApiImport.mergeApi(coll,r.found,
                        System.currentTimeMillis()/1000);
                    Collection.save(prefs,coll);
                    int added=0;
                    for(Map.Entry<String,Collection.Info> e:r.found.entrySet())
                        if(e.getValue().power==11&&pool.add(e.getKey()))added++;
                    save();
                    Collection.recordChanges(prefs,changes,true);
                    String msg="✅ "+r.name+" : "+r.found.size()+" brawlers importés, "
                        +r.power11+" niveau 11 ("+added+" ajoutés au pool), "
                        +changes.size()+" changement(s) retenu(s)."
                        +(r.unknown.isEmpty()?"":" Non reconnus : "+r.unknown);
                    ((android.app.Activity)ctx).runOnUiThread(()->{
                        importBtn.setEnabled(true);
                        importStatus.setText(msg); fill();});
                }catch(Exception e){
                    ((android.app.Activity)ctx).runOnUiThread(()->{
                        importBtn.setEnabled(true);
                        importStatus.setText("❌ "+e.getMessage());});
                }
            }).start();
        });
        sec.addView(importBtn);
        Button devBtn=BsStyle.button(ctx,
            "Créer ma clé API (developer.brawlstars.com)",
            BsStyle.BLUE,0xFF003399,14);
        devBtn.setOnClickListener(v->ctx.startActivity(new android.content.Intent(
            android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("https://developer.brawlstars.com"))));
        sec.addView(devBtn);
        sec.addView(text("Pour la clé : crée un compte développeur, puis "
            +"« Create New Key », et mets l'IP "+ApiImport.PROXY_IP+" dans "
            +"« Allowed IP Addresses » (c'est l'IP du proxy public RoyaleAPI, "
            +"pas la tienne : ton téléphone change d'IP). Copie ensuite le "
            +"token affiché et colle-le ci-dessus. Il ne quitte pas ton "
            +"téléphone, sauf vers l'API officielle via ce proxy.",14));
        sec=BsStyle.card(ctx,root,"Mon pool maxés (niveau 11)");
        sec.addView(text("Astuce : dans le jeu, ouvre ta collection, appuie sur la bulle Draft puis « Scanner ma collection ». L'appli retient ce qu'elle a déjà vu : pas besoin de tout remontrer, montre seulement les écrans où quelque chose a changé (nouveau maxé, nouveau buffie…). Hypercharge, buffies, gears et star powers sont des icônes : appui long sur un brawler ici pour les régler, ils sont retenus aussi.",14));
        memoryView=text("",14);sec.addView(memoryView);
        counter=text("",15);BsStyle.title(ctx,counter,17,Color.WHITE);sec.addView(counter);
        sec.addView(text("Appuie sur chaque brawler que tu as niveau 11 : vert + ✓ = maxé. "
            +"Tes picks conseillés dans l'overlay ne viendront que de cette liste.",14));
        EditText search=new EditText(ctx);search.setHint("🔍 Chercher un brawler…");
        search.setTextSize(15);BsStyle.styleInput(ctx,search);sec.addView(search);
        LinearLayout tools=new LinearLayout(ctx);
        tools.addView(chip("Par classe",sort==0,v->{sort=0;fill();}));
        tools.addView(chip("A → Z",sort==1,v->{sort=1;fill();}));
        tools.addView(chip("Tout cocher",false,v->{
            for(Data.B b:Data.ALL)pool.add(b.name);save();fill();}));
        tools.addView(chip("Tout décocher",false,v->{pool.clear();save();fill();}));
        HorizontalScrollView hsv=new HorizontalScrollView(ctx);hsv.addView(tools);
        sec.addView(hsv);
        grid=new LinearLayout(ctx);grid.setOrientation(LinearLayout.VERTICAL);
        sec.addView(grid);
        search.addTextChangedListener(new TextWatcher(){
            public void afterTextChanged(Editable e){query=e.toString();fill();}
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}});
        sec=BsStyle.card(ctx,root,"Historique des drafts",BsStyle.CYAN);
        // v38 : parties ranked récupérées automatiquement via l'API
        // (même tag et clé que l'import), plus besoin d'indiquer
        // l'issue à la main. Le manuel reste en secours.
        sec.addView(text("Tes parties ranked sont récupérées "
            +"automatiquement via l'API (même tag et clé que l'import "
            +"ci-dessus) : issue, map, mode et brawlers des deux "
            +"équipes. L'API ne donne que les 25 dernières batailles, "
            +"sans les bans. Si elle ne répond pas, Victoire/Défaite "
            +"dans l'overlay reste le secours.",14));
        TextView syncStatus=text("",14);sec.addView(syncStatus);
        Button syncBtn=BsStyle.button(ctx,
            "Récupérer mes parties ranked (API)",
            BsStyle.GREEN,0xFF1B7A12,15);
        syncBtn.setOnClickListener(v->{
            syncBtn.setEnabled(false);
            syncStatus.setText("Récupération en cours…");
            new Thread(()->{
                try{
                    RankedSync.Summary s=RankedSync.sync(prefs);
                    String msg=s==null
                        ?"Il manque ton tag ou ta clé API dans la section import ci-dessus."
                        :"✅ "+s.message();
                    ((android.app.Activity)ctx).runOnUiThread(()->{
                        syncBtn.setEnabled(true);
                        syncStatus.setText(msg);fill();});
                }catch(Exception e){
                    ((android.app.Activity)ctx).runOnUiThread(()->{
                        syncBtn.setEnabled(true);
                        syncStatus.setText("❌ "+e.getMessage()
                            +" Le manuel reste possible dans l'overlay.");});
                }
            }).start();
        });
        sec.addView(syncBtn);
        historyView=text("",14);sec.addView(historyView);
        fill();
        // Synchro auto à l'ouverture si tag et clé sont déjà là.
        if(!prefs.getString("apiTag","").isEmpty()
                &&!prefs.getString("apiToken","").isEmpty()){
            syncStatus.setText("Récupération automatique des parties ranked…");
            new Thread(()->{
                try{
                    RankedSync.Summary s=RankedSync.sync(prefs);
                    if(s!=null)((android.app.Activity)ctx).runOnUiThread(()->{
                        syncStatus.setText("✅ "+s.message());fill();});
                }catch(Exception e){
                    ((android.app.Activity)ctx).runOnUiThread(()->
                        syncStatus.setText("❌ "+e.getMessage()
                            +" Le manuel reste possible dans l'overlay."));
                }
            }).start();
        }
    }
    /** À rappeler quand les données distantes arrivent (roster à jour). */
    public void refresh(){fill();}

    private void fill(){
        if(grid==null)return;
        grid.removeAllViews();
        counter.setText(pool.size()+" brawler(s) maxé(s) sélectionné(s)");
        int cols=ctx.getResources().getDisplayMetrics().widthPixels
            >ctx.getResources().getDisplayMetrics().heightPixels?4:3;
        String q=query.toLowerCase(Locale.ROOT);
        List<Data.B> list=new ArrayList<>();
        for(Data.B b:Data.ALL)
            if(q.isEmpty()||b.name.toLowerCase(Locale.ROOT).contains(q))list.add(b);
        if(sort==1)list.sort((a,b)->a.name.compareToIgnoreCase(b.name));
        else list.sort((a,b)->a.cls!=b.cls?Integer.compare(a.cls,b.cls)
            :Integer.compare(b.meta,a.meta));
        Map<String,Collection.Info> coll=Collection.load(prefs);
        int knownP11=0;
        for(Collection.Info i:coll.values())if(i.power==11)knownP11++;
        StringBuilder mem=new StringBuilder("🧠 Collection mémorisée : "
            +coll.size()+" brawler(s) connus, "+knownP11+" niveau 11, "
            +Collection.lastScanText(prefs)+".");
        List<String> log=Collection.changeLog(prefs);
        if(!log.isEmpty()){
            mem.append("\nDerniers changements retenus :");
            for(int i=0;i<Math.min(8,log.size());i++)
                mem.append("\n• ").append(log.get(i));
        }
        memoryView.setText(mem.toString());
        int lastCls=-1;LinearLayout row=null;int col=0;
        for(Data.B b:list){
            if(sort==0&&q.isEmpty()&&b.cls!=lastCls){
                lastCls=b.cls;row=null;col=0;
                TextView lab=text(Data.CLASS_EN[b.cls].toUpperCase(Locale.ROOT),13);
                BsStyle.title(ctx,lab,12,BsStyle.MUTED);lab.setLetterSpacing(.1f);
                lab.setPadding(dp(2),dp(14),0,dp(4));grid.addView(lab);
            }
            if(row==null||col>=cols){row=new LinearLayout(ctx);grid.addView(row);col=0;}
            boolean sel=pool.contains(b.name);
            Button btn=new Button(ctx);
            btn.setAllCaps(false);
            BsStyle.title(ctx,btn,13,Color.WHITE);
            String badge=Collection.badge(coll.get(b.name)).trim();
            android.text.SpannableString label=new android.text.SpannableString(
                (sel?"\u2713 ":"")+b.name+(badge.isEmpty()?"":"\n"+badge));
            if(!badge.isEmpty()){
                int at=label.length()-badge.length();
                label.setSpan(new android.text.style.RelativeSizeSpan(.78f),
                    at,label.length(),0);
                label.setSpan(new android.text.style.ForegroundColorSpan(
                    sel?0xFFD8F5D2:BsStyle.MUTED),at,label.length(),0);
            }
            btn.setText(label);
            btn.setBackground(sel?BsStyle.buttonBg(ctx,BsStyle.GREEN,0xFF1B7A12)
                :BsStyle.chunky(ctx,0xFF0D214F,12,BsStyle.LINE,1));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(62),1);
            lp.setMargins(dp(3),dp(3),dp(3),dp(3));btn.setLayoutParams(lp);
            btn.setOnClickListener(v->{
                if(pool.contains(b.name))pool.remove(b.name);else pool.add(b.name);
                save();fill();});
            btn.setOnLongClickListener(v->{editInfo(b.name);return true;});
            row.addView(btn);col++;
        }
        if(list.isEmpty())grid.addView(text("Aucun brawler avec ce nom.",14));
        String stats=historyStats();
        historyView.setText(stats.isEmpty()
            ?"Aucune partie enregistrée pour l'instant. Joue une ranked, "
             +"puis appuie sur « Récupérer mes parties ranked » ci-dessus.":stats);
    }
    /** Appui long : hyper, buffies, gears, stars (icônes non lisibles en OCR). */
    private void editInfo(String name){
        Map<String,Collection.Info> coll=Collection.load(prefs);
        Collection.Info info=coll.getOrDefault(name,new Collection.Info());
        Collection.Info before=info.copy();
        String[] items={
            "Hypercharge : "+(info.hyper==1?"oui":info.hyper==0?"non":"inconnu"),
            "Buffies : "+(info.buffies>=0?info.buffies+"/3":"inconnu"),
            "Gears : "+(info.gears>=0?info.gears+"/2":"inconnu")
                +(info.gearNames.isEmpty()?"":" — "+info.gearNames),
            "Star powers : "+(info.stars>=0?info.stars+"/2":"inconnu"),
            "Gadgets : "+(info.gadgets>=0?info.gadgets+"/2":"inconnu"),
            "Niveau : "+(info.power>0?"p"+info.power:"inconnu")};
        new android.app.AlertDialog.Builder(ctx)
            .setTitle(name+" — appuie pour changer")
            .setItems(items,(d,which)->{
                if(which==0)info.hyper=info.hyper==1?0:info.hyper==0?-1:1;
                else if(which==1)info.buffies=info.buffies>=3?-1:info.buffies+1;
                else if(which==2)info.gears=info.gears>=2?-1:info.gears+1;
                else if(which==3)info.stars=info.stars>=2?-1:info.stars+1;
                else if(which==4)info.gadgets=info.gadgets>=2?-1:info.gadgets+1;
                else info.power=info.power==11?-1:11;
                coll.put(name,info);Collection.save(prefs,coll);
                Collection.recordChanges(prefs,
                    Collection.diff(name,before,info),false);
                if(info.power==11)pool.add(name);
                else if(info.power>0)pool.remove(name);
                save();fill();editInfo(name);
            })
            .setNegativeButton("Fermer",null).show();
    }
    private String historyStats(){
        Set<String> hist=prefs.getStringSet("history",new HashSet<>());
        if(hist.isEmpty())return "";
        Map<String,int[]> byPick=new HashMap<>(),byMode=new HashMap<>();
        for(String h:hist){String[] f=h.split("\\|");if(f.length<5)continue;
            String pick=Data.englishName(f[3]);
            int[] a=byPick.getOrDefault(pick,new int[2]);a[f[4].equals("W")?0:1]++;byPick.put(pick,a);
            int[] b=byMode.getOrDefault(f[1],new int[2]);b[f[4].equals("W")?0:1]++;byMode.put(f[1],b);}
        StringBuilder sb=new StringBuilder(hist.size()+" partie(s) enregistrée(s). Par pick : ");
        List<Map.Entry<String,int[]>> l=new ArrayList<>(byPick.entrySet());
        l.sort((x,y)->Integer.compare(y.getValue()[0]+y.getValue()[1],x.getValue()[0]+x.getValue()[1]));
        for(int i=0;i<Math.min(6,l.size());i++){Map.Entry<String,int[]> e=l.get(i);
            sb.append(e.getKey()).append(" ").append(e.getValue()[0]).append("V/")
              .append(e.getValue()[1]).append("D  ");}
        sb.append("\nPar mode : ");
        for(Map.Entry<String,int[]> e:byMode.entrySet())
            sb.append(e.getKey()).append(" ").append(e.getValue()[0]).append("V/")
              .append(e.getValue()[1]).append("D  ");
        return sb.toString();
    }
}
