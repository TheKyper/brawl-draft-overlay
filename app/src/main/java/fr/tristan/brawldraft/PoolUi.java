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
        LinearLayout sec=BsStyle.card(ctx,root,"Import my brawlers with my tag",BsStyle.CYAN);
        sec.addView(text("Fetches level, gadgets, Star Powers, and gears for "
            +"all your unlocked brawlers. The API doesn\'t provide Hypercharges or "
            +"Buffies: ones already known (scan, long press) are kept.",14));
        EditText tagIn=new EditText(ctx);
        tagIn.setHint("Your player tag, e.g. #ABC123");
        tagIn.setText(prefs.getString("apiTag",""));
        tagIn.setTextSize(15); BsStyle.styleInput(ctx,tagIn); sec.addView(tagIn);
        EditText keyIn=new EditText(ctx);
        keyIn.setHint("Your Supercell API key (stays on your phone)");
        keyIn.setInputType(android.text.InputType.TYPE_CLASS_TEXT
            |android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyIn.setText(prefs.getString("apiToken",""));
        keyIn.setTextSize(15); BsStyle.styleInput(ctx,keyIn); sec.addView(keyIn);
        TextView importStatus=text("",14); sec.addView(importStatus);
        Button importBtn=BsStyle.button(ctx,"Import from my tag",
            BsStyle.GREEN,0xFF1B7A12,16);
        importBtn.setOnClickListener(v->{
            String tag=ApiImport.normalizeTag(tagIn.getText().toString());
            String token=keyIn.getText().toString().trim();
            if(tag==null){importStatus.setText("Invalid tag: copy it from "
                +"your in-game profile (it starts with #).");return;}
            if(token.isEmpty()){importStatus.setText("Missing API key: "
                +"create one at developer.brawlstars.com (button below) "
                +"with IP "+ApiImport.PROXY_IP+", then paste it here.");return;}
            prefs.edit().putString("apiTag","#"+tag).putString("apiToken",token).apply();
            importBtn.setEnabled(false);
            importStatus.setText("Importing…");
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
                    String msg="✅ "+r.name+": "+r.found.size()+" brawlers imported, "
                        +r.power11+" at level 11 ("+added+" added to pool), "
                        +changes.size()+" change(s) saved."
                        +(r.unknown.isEmpty()?"":" Not recognized: "+r.unknown);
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
        // v52 : import sans clé depuis Brawl Time Ninja (tag seul,
        // hypercharges et buffies inclus, absents de l'API officielle).
        Button siteBtn=BsStyle.button(ctx,
            "Import from Brawl Time Ninja (no key needed)",
            BsStyle.GREEN,0xFF1B7A12,16);
        siteBtn.setOnClickListener(v->{
            String tag=ApiImport.normalizeTag(tagIn.getText().toString());
            if(tag==null){importStatus.setText("Invalid tag: copy it from "
                +"your in-game profile (it starts with #).");return;}
            prefs.edit().putString("apiTag","#"+tag).apply();
            siteBtn.setEnabled(false);
            importStatus.setText("Importing from Brawl Time Ninja…");
            new Thread(()->{
                try{
                    ApiImport.Result r=ApiImport.fetchSite(tag);
                    Map<String,Collection.Info> coll=Collection.load(prefs);
                    List<String> changes=ApiImport.mergeApi(coll,r.found,
                        System.currentTimeMillis()/1000);
                    Collection.save(prefs,coll);
                    int added=0;
                    for(Map.Entry<String,Collection.Info> e:r.found.entrySet())
                        if(e.getValue().power==11&&pool.add(e.getKey()))added++;
                    save();
                    Collection.recordChanges(prefs,changes,true);
                    String msg="✅ "+r.name+": "+r.found.size()+" brawlers imported, "
                        +r.power11+" at level 11 ("+added+" added to pool), "
                        +changes.size()+" change(s) saved."
                        +(r.unknown.isEmpty()?"":" Not recognized: "+r.unknown);
                    ((android.app.Activity)ctx).runOnUiThread(()->{
                        siteBtn.setEnabled(true);
                        importStatus.setText(msg); fill();});
                }catch(Exception e){
                    ((android.app.Activity)ctx).runOnUiThread(()->{
                        siteBtn.setEnabled(true);
                        importStatus.setText("❌ "+e.getMessage());});
                }
            }).start();
        });
        sec.addView(siteBtn);
        sec.addView(text("No key route: your public Brawl Time Ninja "
            +"profile is read with your tag only. It also brings "
            +"Hypercharges and Buffies, which the official API hides.",14));
        Button devBtn=BsStyle.button(ctx,
            "Create my API key (developer.brawlstars.com)",
            BsStyle.BLUE,0xFF003399,14);
        devBtn.setOnClickListener(v->ctx.startActivity(new android.content.Intent(
            android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("https://developer.brawlstars.com"))));
        sec.addView(devBtn);
        sec.addView(text("For the key: create a developer account, then "
            +"\u201cCreate New Key\u201d, and put IP "+ApiImport.PROXY_IP+" in "
            +"\u201cAllowed IP Addresses\u201d (that\'s the public RoyaleAPI proxy IP, "
            +"not yours: your phone\'s IP changes). Then copy the "
            +"token shown and paste it above. It never leaves your "
            +"phone, except to the official API through this proxy.",14));
        sec=BsStyle.card(ctx,root,"My maxed pool (level 11)");
        sec.addView(text("Tip: in game, open your collection, tap the Draft bubble, then \u201cScan my collection\u201d. The app remembers what it has already seen: no need to show everything again, just show screens where something changed (new maxed brawler, new Buffie\u2026). Hypercharge, Buffies, gears, and Star Powers are icons: long-press a brawler here to set them; they\'re remembered too.",14));
        memoryView=text("",14);sec.addView(memoryView);
        counter=text("",15);BsStyle.title(ctx,counter,17,Color.WHITE);sec.addView(counter);
        sec.addView(text("Tap each brawler you have at level 11: green + \u2713 = maxed. "
            +"Your recommended picks in the overlay will only come from this list.",14));
        EditText search=new EditText(ctx);search.setHint("🔍 Search for a brawler…");
        search.setTextSize(15);BsStyle.styleInput(ctx,search);sec.addView(search);
        LinearLayout tools=new LinearLayout(ctx);
        tools.addView(chip("By class",sort==0,v->{sort=0;fill();}));
        tools.addView(chip("A → Z",sort==1,v->{sort=1;fill();}));
        tools.addView(chip("Select all",false,v->{
            for(Data.B b:Data.ALL)pool.add(b.name);save();fill();}));
        tools.addView(chip("Clear all",false,v->{pool.clear();save();fill();}));
        HorizontalScrollView hsv=new HorizontalScrollView(ctx);hsv.addView(tools);
        sec.addView(hsv);
        grid=new LinearLayout(ctx);grid.setOrientation(LinearLayout.VERTICAL);
        sec.addView(grid);
        search.addTextChangedListener(new TextWatcher(){
            public void afterTextChanged(Editable e){query=e.toString();fill();}
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}});
        sec=BsStyle.card(ctx,root,"Draft history",BsStyle.CYAN);
        // v38 : parties ranked récupérées automatiquement via l'API
        // (même tag et clé que l'import), plus besoin d'indiquer
        // l'issue à la main. Le manuel reste en secours.
        sec.addView(text("Your ranked games are fetched "
            +"automatically via the API (same tag and key as the import "
            +"above): result, map, mode, and brawlers on both "
            +"teams. The API only gives the last 25 battles, "
            +"without bans. If it doesn\'t respond, Win/Loss "
            +"in the overlay is the backup.",14));
        TextView syncStatus=text("",14);sec.addView(syncStatus);
        Button syncBtn=BsStyle.button(ctx,
            "Fetch my ranked games (API)",
            BsStyle.GREEN,0xFF1B7A12,15);
        syncBtn.setOnClickListener(v->{
            syncBtn.setEnabled(false);
            syncStatus.setText("Fetching…");
            new Thread(()->{
                try{
                    RankedSync.Summary s=RankedSync.sync(prefs);
                    String msg=s==null
                        ?"Your tag or API key is missing in the import section above."
                        :"✅ "+s.message();
                    ((android.app.Activity)ctx).runOnUiThread(()->{
                        syncBtn.setEnabled(true);
                        syncStatus.setText(msg);fill();});
                }catch(Exception e){
                    ((android.app.Activity)ctx).runOnUiThread(()->{
                        syncBtn.setEnabled(true);
                        syncStatus.setText("❌ "+e.getMessage()
                            +" You can still enter results manually in the overlay.");});
                }
            }).start();
        });
        sec.addView(syncBtn);
        historyView=text("",14);sec.addView(historyView);
        fill();
        // Synchro auto à l'ouverture si tag et clé sont déjà là.
        if(!prefs.getString("apiTag","").isEmpty()
                &&!prefs.getString("apiToken","").isEmpty()){
            syncStatus.setText("Automatically fetching ranked games…");
            new Thread(()->{
                try{
                    RankedSync.Summary s=RankedSync.sync(prefs);
                    if(s!=null)((android.app.Activity)ctx).runOnUiThread(()->{
                        syncStatus.setText("✅ "+s.message());fill();});
                }catch(Exception e){
                    ((android.app.Activity)ctx).runOnUiThread(()->
                        syncStatus.setText("❌ "+e.getMessage()
                            +" You can still enter results manually in the overlay."));
                }
            }).start();
        }
    }
    /** À rappeler quand les données distantes arrivent (roster à jour). */
    public void refresh(){fill();}

    private void fill(){
        if(grid==null)return;
        grid.removeAllViews();
        counter.setText(pool.size()+" maxed brawler(s) selected");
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
        StringBuilder mem=new StringBuilder("🧠 Saved collection: "
            +coll.size()+" known brawler(s), "+knownP11+" at level 11, "
            +Collection.lastScanText(prefs)+".");
        List<String> log=Collection.changeLog(prefs);
        if(!log.isEmpty()){
            mem.append("\nLatest saved changes:");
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
        if(list.isEmpty())grid.addView(text("No brawler with that name.",14));
        String stats=historyStats();
        historyView.setText(stats.isEmpty()
            ?"No games saved yet. Play a ranked game, "
             +"then tap \u201cFetch my ranked games\u201d above.":stats);
    }
    /** Appui long : hyper, buffies, gears, stars (icônes non lisibles en OCR). */
    private void editInfo(String name){
        Map<String,Collection.Info> coll=Collection.load(prefs);
        Collection.Info info=coll.getOrDefault(name,new Collection.Info());
        Collection.Info before=info.copy();
        String[] items={
            "Hypercharge: "+(info.hyper==1?"yes":info.hyper==0?"no":"unknown"),
            "Buffies: "+(info.buffies>=0?info.buffies+"/3":"unknown"),
            "Gears: "+(info.gears>=0?info.gears+"/2":"unknown")
                +(info.gearNames.isEmpty()?"":" - "+info.gearNames),
            "Star Powers: "+(info.stars>=0?info.stars+"/2":"unknown"),
            "Gadgets: "+(info.gadgets>=0?info.gadgets+"/2":"unknown"),
            "Level: "+(info.power>0?"p"+info.power:"unknown")};
        new android.app.AlertDialog.Builder(ctx)
            .setTitle(name+": tap to change")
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
            .setNegativeButton("Close",null).show();
    }
    private String historyStats(){
        Set<String> hist=prefs.getStringSet("history",new HashSet<>());
        if(hist.isEmpty())return "";
        Map<String,int[]> byPick=new HashMap<>(),byMode=new HashMap<>();
        for(String h:hist){String[] f=h.split("\\|");if(f.length<5)continue;
            String pick=Data.englishName(f[3]);
            int[] a=byPick.getOrDefault(pick,new int[2]);a[f[4].equals("W")?0:1]++;byPick.put(pick,a);
            int[] b=byMode.getOrDefault(f[1],new int[2]);b[f[4].equals("W")?0:1]++;byMode.put(f[1],b);}
        StringBuilder sb=new StringBuilder(hist.size()+" game(s) saved. By pick: ");
        List<Map.Entry<String,int[]>> l=new ArrayList<>(byPick.entrySet());
        l.sort((x,y)->Integer.compare(y.getValue()[0]+y.getValue()[1],x.getValue()[0]+x.getValue()[1]));
        for(int i=0;i<Math.min(6,l.size());i++){Map.Entry<String,int[]> e=l.get(i);
            sb.append(e.getKey()).append(" ").append(e.getValue()[0]).append("W/")
              .append(e.getValue()[1]).append("L  ");}
        sb.append("\nBy mode: ");
        for(Map.Entry<String,int[]> e:byMode.entrySet())
            sb.append(e.getKey()).append(" ").append(e.getValue()[0]).append("W/")
              .append(e.getValue()[1]).append("L  ");
        return sb.toString();
    }
}
