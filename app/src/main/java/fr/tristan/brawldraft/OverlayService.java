package fr.tristan.brawldraft;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/**
 * V5 : interface lecture d'écran uniquement. Aucun sélecteur manuel dans
 * l'interface principale : « Read screen » détecte mode, map, bans, picks
 * et siège, puis les recommandations s'affichent. Un élément détecté faux
 * se corrige en appuyant dessus (petit choix de remplacement). Hors draft :
 * Overlay = draft uniquement (v6) : pool, historique, maj et données sont
 * dans l'appli (MainActivity/PoolUi). Ici, au plus une alerte maj discrète.
 */
public class OverlayService extends Service {
    WindowManager wm; View bubble, panel;
    WindowManager.LayoutParams bubbleLp, panelLp;
    Engine.State st=new Engine.State();
    // V56 : pré-picks affichés (sans tick vert), jamais reproposés.
    java.util.Set<String> preAllies=new java.util.HashSet<>(),
        preEnemies=new java.util.HashSet<>();
    Set<String> pool=new HashSet<>();
    LinearLayout detectedBox, corrBox, recoBox, mainBox, rootBox, headBox;
    ScrollView mainScroll;
    TextView headLabel; Button reduceBtn;
    boolean collapsed=false;
    // Positions séparées (v30) : panneau ouvert ancré bas-droite,
    // bande réduite ancrée haut-droite pour ne jamais couvrir le
    // bouton Play du lobby (bas-droite). Les deux sont déplaçables
    // au doigt par le bandeau et mémorisées.
    int openX=-1,openY=-1;
    // V57 : positions réduites séparées draft / partie (cadres
    // rouges de Tristan, 28 déc. 2026), chacune mémorisable au drag.
    int collDraftX=-1,collDraftY=-1,collGameX=-1,collGameY=-1;
    SharedPreferences prefs;
    ScreenReader reader; String detectStatus="",prevTop=null,lastVerdict="";
    boolean pendingRead=false,reading=false,detectOk=false,hasRead=false,banPhaseNow=true;
    // V56 (demande Tristan : lecture continue pendant la draft,
    // sans recliquer) : un appui lance la boucle, un appui l'arrête.
    // Cycle ~2,2 s après chaque lecture réussie, 4,5 s après un
    // échec, arrêt en partie, après 6 échecs ou 12 minutes.
    boolean autoRead=false; int autoFails=0; long autoStartedAt=0;
    final Handler autoHandler=new Handler(Looper.getMainLooper());
    Runnable autoTick=null;
    // V47 (demandes Tristan) : préparation des builds = pourcentage
    // de win + build seulement, plus de suggestions de pick ;
    // en partie, overlay réduit beaucoup moins visible.
    boolean prepNow=false,inGame=false; String myPick=null;
    // V60 (retours Tristan 28 dec. soir) : siege de Tristan lu a son
    // tour, slots remplis, signature affichee pour ne reconstruire
    // le panneau que si quelque chose change vraiment.
    int mySeat=-1,filledA=0,filledE=0,prepReads=0;
    String lastSig=null; boolean hiddenForCapture=false;
    Button closeBtn;
    int scanMode=0; // 0 draft, 1 collection, 2 détail brawler (v13)
    int readToken=0;
    Bitmap lastFrame; // miniature de la dernière capture, montrée si échec
    // Correction d'un élément détecté : kind = mode/map/seat/ban/ally/enemy
    String corrKind=null,corrName=null,corrQuery="";

    public IBinder onBind(Intent i){return null;}

    public void onCreate(){
        super.onCreate();
        prefs=getSharedPreferences("draft",MODE_PRIVATE);
        openX=prefs.getInt("panelOpenX",-1);openY=prefs.getInt("panelOpenY",-1);
        collDraftX=prefs.getInt("panelCollDraftX",-1);
        collDraftY=prefs.getInt("panelCollDraftY",-1);
        collGameX=prefs.getInt("panelCollGameX",-1);
        collGameY=prefs.getInt("panelCollGameY",-1);
        // V53 (demande Tristan : réduit plus à gauche que le coin,
        // entre le timer et les gemmes/% pour voir l'avancement) :
        // l'ancienne position haut-droite mémorisée écraserait le
        // nouveau défaut, on l'efface une seule fois. Un drag après
        // la mise à jour sera de nouveau mémorisé et conservé.
        // V56 (retour Tristan : réduit plus du tout au bon endroit,
        // le remonter) : position réduite effacée une fois, la bande
        // repart tout en haut, entre gemmes/% et timer.
        // V57 (cadres rouges Tristan : réduit en draft à droite du
        // bandeau mode/map, à gauche de Class/Search ; en partie en
        // haut à droite, entre timer central et % rouge) : anciennes
        // positions effacées une fois, les deux défauts s'appliquent.
        if(prefs.getInt("panelCollPosVer",0)<6){
            collDraftX=-1;collDraftY=-1;collGameX=-1;collGameY=-1;
            prefs.edit().remove("panelCollX").remove("panelCollY")
                .remove("panelCollDraftX").remove("panelCollDraftY")
                .remove("panelCollGameX").remove("panelCollGameY")
                .putInt("panelCollPosVer",6).apply();
        }
        Updater.loadCache(this);
        Updater.check(this,true,null);
        pool=Collection.loadPool(prefs);
        st.mode=-1;st.map=-1;
        if(Build.VERSION.SDK_INT>=29)
            startForeground(1,notif(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1,notif());
        reader=new ScreenReader(this);
        reader.warmUp(); // v63 : OCR + portraits prets avant la draft
        // Pack portraits : sans lui, picks et bans en portraits ne
        // sont jamais lus. Téléchargement auto en arrière-plan si
        // absent (v34 : Tristan ne l'avait peut-être pas).
        Portraits.ensureAsync(this);
        // V38 : parties ranked récupérées via l'API au démarrage de
        // l'overlay (silencieux, au plus toutes les 5 minutes), pour
        // alimenter l'historique sans indiquer l'issue à la main.
        RankedSync.syncQuietly(prefs);
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        showBubble();
    }
    public int onStartCommand(Intent i,int flags,int startId){
        if(i!=null&&"capture-grant".equals(i.getAction())){
            try{
                if(Build.VERSION.SDK_INT>=29)
                    startForeground(1,notif(),
                        android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                        |android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
                android.media.projection.MediaProjectionManager m=
                    (android.media.projection.MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
                Intent data=i.getParcelableExtra("data");
                android.media.projection.MediaProjection proj=
                    m.getMediaProjection(i.getIntExtra("resultCode",0),data);
                if(proj==null)throw new IllegalStateException("capture token refused by Android");
                reader.start(proj);
                if(!reader.ready())throw new IllegalStateException("capture did not start");
                detectStatus="Capture allowed, reading now…";
                if(pendingRead){pendingRead=false;
                    new Handler(Looper.getMainLooper()).postDelayed(()->readScreen(scanMode),150);} // v63 : phase ban courte
                else openPanel();
            }catch(Exception e){
                pendingRead=false;detectOk=false;
                detectStatus="⚠ Capture did not start ("+e.getMessage()+"). "
                    +"Press \"Read screen\" again and accept the system prompt. "
                    +"If it happens again: restart the overlay from the app.";
                openPanel();
            }
        }
        if(i!=null&&"capture-denied".equals(i.getAction())){
            pendingRead=false;detectOk=false;
            detectStatus="⚠ Capture refused: without it, no automatic reading. "
                +"Press \"Read screen\" again and accept the system prompt "
                +"(\"Start now\").";
            openPanel();
        }
        return START_STICKY;
    }
    void readScreen(){readScreen(0);}
    /** V56 : bouton lecture = démarrer/arrêter la lecture continue. */
    void toggleAutoRead(){
        if(autoRead){stopAutoRead();refresh();return;}
        autoRead=true;autoFails=0;autoStartedAt=System.currentTimeMillis();
        readScreen(0);
    }
    void stopAutoRead(){
        autoRead=false;
        if(autoTick!=null)autoHandler.removeCallbacks(autoTick);
        autoTick=null;
    }
    void scheduleAutoRead(boolean success){
        if(!autoRead)return;
        if(inGame||System.currentTimeMillis()-autoStartedAt>12*60*1000){
            stopAutoRead();return;}
        autoFails=success?0:autoFails+1;
        if(autoFails>=6){stopAutoRead();return;}
        if(autoTick!=null)autoHandler.removeCallbacks(autoTick);
        autoTick=()->{if(autoRead&&!reading)readScreen(0);};
        autoHandler.postDelayed(autoTick,success?3000:4500); // v60 : 3 s, moins de clignotement
    }
    /** V56 : panneau masqué le temps de la capture seulement, pas
     *  détruit : moins de clignotement en lecture continue. */
    void hideForCapture(){
        // V63 (Tristan : « clignote toujours », capture Bounty
        // Layer Cake) : en draft, le panneau ouvert couvre la
        // grille de droite, jamais les zones lues (bandeau centre,
        // allies a gauche, ennemis en bas a gauche, pins de ban
        // pres des slots). Le masquer a chaque capture ne servait
        // qu'a le faire clignoter toutes les 3 s en lecture
        // continue. Masquage seulement pour les scans collection
        // et detail, ou le panneau couvre les noms a lire.
        hiddenForCapture=scanMode!=0&&!collapsed;
        if(hiddenForCapture&&panel!=null)panel.setVisibility(View.INVISIBLE);
        if(bubble!=null)bubble.setVisibility(View.INVISIBLE);
    }
    void showAfterCapture(){
        if(panel!=null)panel.setVisibility(View.VISIBLE);
        if(bubble!=null)bubble.setVisibility(View.VISIBLE);
        hiddenForCapture=false;
    }
    void readScreen(int mode){
        scanMode=mode;
        if(reading)return;
        // V16 : service d'accessibilité activé = capture sans redemander
        // l'autorisation système. Sinon, capture classique en secours.
        if(A11yService.active()){
            reading=true;
            if(!hasRead)detectStatus="Reading the screen…"; // v60 : recos gardees, pas de message
            hideForCapture(); // notre panneau ne doit pas être dans la capture
            final int token=++readToken;
            armReadTimeout(token);
            new Handler(Looper.getMainLooper()).postDelayed(
                ()->shootA11y(token,0),hiddenForCapture?160:0);
            return;
        }
        if(!reader.ready()){
            pendingRead=true;
            detectStatus="Accept the system capture prompt: reading "
                +"will start on its own right after, go back to the game.";
            closePanel(true);
            Intent i=new Intent(this,CaptureActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return;
        }
        reading=true;
        if(!hasRead)detectStatus="Reading the screen…";
        // V61 (video Tristan : panneau qui disparait et reapparait) :
        // la capture classique detruisait le panneau jusqu'a la fin
        // de l'OCR. Maintenant masquage bref comme l'accessibilite,
        // reaffichage des la frame prise (processFrame).
        hideForCapture();
        final int token=++readToken;
        armReadTimeout(token);
        final boolean waitHide=hiddenForCapture;
        new Thread(()->{
            try{Thread.sleep(waitHide?160:0);}catch(Exception ignored){}
            Bitmap bmp=null;
            for(int n=0;n<5&&bmp==null;n++){
                bmp=reader.grab();
                if(bmp==null)try{Thread.sleep(120);}catch(Exception ignored){}
            }
            processFrame(bmp,scanMode,token);
        }).start();
    }
    void armReadTimeout(final int token){
        new Handler(Looper.getMainLooper()).postDelayed(()->{
            if(reading&&token==readToken){reading=false;readToken++;detectOk=false; // v54 : résultat tardif invalidé, bouton relançable
                showAfterCapture();
                if(hasRead){detectStatus="";} // v60 : dernieres recos gardees, reessai auto
                else detectStatus="⚠ Reading took too long, gave up. "
                    +"Go to the draft screen and press \"Try reading again\".";
                openPanel();scheduleAutoRead(false);}
        },scanMode==0?12000:60000); // v53 : draft, réponse ou échec vite, la phase ban n'attend pas
    }
    /** Capture via accessibilité ; un réessai auto si Android limite le rythme. */
    void shootA11y(final int token,final int attempt){
        if(token!=readToken||!reading)return;
        boolean started=A11yService.shoot(new A11yService.ShotCallback(){
            public void ok(Bitmap bmp){processFrame(bmp,scanMode,token);}
            public void fail(String reason,boolean retryable){
                if(token!=readToken)return;
                if(retryable&&attempt<1){
                    showAfterCapture(); // v61 : pas de panneau absent 1,2 s
                    new Handler(Looper.getMainLooper()).postDelayed(
                        ()->{hideForCapture();shootA11y(token,attempt+1);},1200);
                    return;
                }
                reading=false;detectOk=false;showAfterCapture();
                if(hasRead){detectStatus="";openPanel();scheduleAutoRead(false);return;}
                detectStatus="⚠ Accessibility reading failed: "+reason+". "
                    +"Press \"Try reading again\". If it keeps happening, check that the "
                    +"\"Brawl Draft Overlay\" service is still on in "
                    +"Settings > Accessibility, or turn it off to go back "
                    +"to regular capture.";
                stopAutoRead();openPanel();
            }
        });
        if(!started){ // service coupé entre-temps : secours capture classique
            reading=false;
            readScreen(scanMode);
        }
    }
    /** OCR + application du résultat, commun aux deux modes de capture. */
    void processFrame(final Bitmap frame,final int coll,final int token){
        // V56 : capture prise, le panneau revient tout de suite,
        // l'OCR tourne sur l'image déjà capturée.
        new Handler(Looper.getMainLooper()).post(()->showAfterCapture());
        if(frame!=null){
            int tw=Math.min(640,frame.getWidth());
            lastFrame=Bitmap.createScaledBitmap(frame,tw,
                Math.max(1,frame.getHeight()*tw/frame.getWidth()),true);
        }
        new Thread(()->{
            final List<Matcher.Word> words=(frame==null||coll==0)?null:reader.readWordsCollection(frame);
            // V63 : proposition des le bandeau lu (phase ban),
            // la lecture complete affine ensuite.
            Matcher.Detected d=(frame==null||coll!=0)?null
                :reader.read(frame,part->new Handler(Looper.getMainLooper())
                    .post(()->{if(token==readToken&&reading)
                        applyDetected(part,true);}));
            new Handler(Looper.getMainLooper()).post(()->{
                if(token!=readToken)return;
                reading=false;
                if(frame==null){
                    detectOk=false;
                    if(hasRead){detectStatus="";openPanel();scheduleAutoRead(false);return;}
                    detectStatus="⚠ No image received from capture. "
                        +"Likely cause: permission expired or capture stopped by the system. "
                        +"Press \"Try reading again\" to allow it again.";
                    reader.stop();
                    stopAutoRead();openPanel();return;
                }
                if(coll==1)applyCollection(words); else if(coll==2)applyDetail(words);
                else{applyDetected(d);scheduleAutoRead(detectOk);}
            });
        }).start();
    }
    /** Scan collection (v9) : accumule les écrans de collection scannés. */
    void applyCollection(List<Matcher.Word> words){
        if(words==null){
            detectOk=false;
            detectStatus="⚠ OCR unavailable ("+reader.lastError+"). Press \"Scan my collection\" again.";
            openPanel();return;
        }
        Map<String,Integer> found=Matcher.detectCollection(words);
        // Retour visible (v12) : ce que l'OCR a réellement lu, pour que
        // l'échec soit explicable au lieu d'un simple « ça marche pas ».
        StringBuilder raw=new StringBuilder();
        int shown=0;
        for(Matcher.Word w:words){
            if(shown>=24)break;
            if(raw.length()>0)raw.append(", ");
            raw.append(w.text);shown++;
        }
        String lu="Text read on screen ("+words.size()+" words): "
            +(words.isEmpty()?"nothing at all":raw.toString())+". "
            +"Diagnostic: "+reader.lastDiag+". ";
        if(found.isEmpty()){
            detectOk=false;
            List<String> near=Matcher.nearMisses(words);
            detectStatus="⚠ No brawler recognized. "+lu
                +(near.isEmpty()?"":"Almost recognized: "+String.join(", ",near)+". ")
                +(words.isEmpty()
                  ?"Likely cause: black capture or no game image. "
                   +"Look at the thumbnail below: it is what the app "
                   +"captured. If it is black or does not show the game, "
                   +"try again or restart the overlay."
                  :"Look at the thumbnail below: it is what the app "
                   +"captured. If that is your brawler grid, send me "
                   +"a screenshot of this panel with the text read, I will calibrate "
                   +"from it.");
            openPanel();return;
        }
        // Scan incrémental (v11) : on retient les scans précédents, on ne
        // met à jour que les changements, on affiche ce qui a changé.
        Map<String,Collection.Info> coll=Collection.load(prefs);
        List<String> changes=Collection.mergeScan(coll,found,
            System.currentTimeMillis()/1000);
        Collection.save(prefs,coll);
        Collection.recordChanges(prefs,changes,true);
        // Pool = niveau 11 connus (scan + coches manuelles conservées si niveau inconnu)
        Set<String> newPool=new HashSet<>(pool);
        int p11=0;
        for(Map.Entry<String,Collection.Info> e:coll.entrySet()){
            if(e.getValue().power==11){newPool.add(e.getKey());p11++;}
            else if(e.getValue().power>0)newPool.remove(e.getKey());
        }
        pool=newPool;
        prefs.edit().putStringSet("pool",new HashSet<>(pool)).apply();
        detectOk=true;
        StringBuilder sb=new StringBuilder("✓ Screen scanned: "+found.size()
            +" brawler(s) read, "+coll.size()+" saved in total ("+p11
            +" at power 11). ");
        if(changes.isEmpty())
            sb.append("No changes, everything was already up to date: no need "
                +"to reshow screens already scanned, only show "
                +"what changed since then (newly maxed, new screen). ");
        else{
            sb.append("Changes since the last scan: ");
            for(int i=0;i<changes.size();i++){
                if(i>0)sb.append("; ");
                sb.append(changes.get(i));
            }
            sb.append(". The rest is kept as is. ");
        }
        List<String> missing=Matcher.missingNames(coll.keySet());
        if(!missing.isEmpty()){
            sb.append("Still missing ").append(missing.size())
                .append(" brawler(s) out of ").append(Data.ALL.size())
                .append(": ");
            int show=Math.min(missing.size(),18);
            sb.append(String.join(", ",missing.subList(0,show)));
            if(missing.size()>show)sb.append(", …");
            sb.append(". Scroll to them and scan again, the rest is kept. ");
        }else sb.append("Collection complete: all ")
            .append(Data.ALL.size()).append(" brawlers are saved. ");
        sb.append("Hypercharge, buffies, gears and star powers are "
            +"icons: fix them in the app by long-pressing a brawler, "
            +"they will be kept too.");
        detectStatus=sb.toString()+" "+lu;
        openPanel();
    }

    /** Scan détail (v13) : l'écran collection montre la possession des
     *  gadget/star/hyper mais pas lesquels. Sur l'écran de détail d'un
     *  brawler, on lit son nom et les noms d'objets affichés en texte,
     *  on retient la possession, le reste se corrige dans l'appli. */
    void applyDetail(List<Matcher.Word> words){
        if(words==null){
            detectOk=false;
            detectStatus="⚠ OCR unavailable ("+reader.lastError+"). Press \"Scan this brawler\" again.";
            openPanel();return;
        }
        Map<String,Integer> found=Matcher.detectCollection(words);
        String detailName=Matcher.detectDetail(words);
        StringBuilder raw=new StringBuilder();int shown=0;
        for(Matcher.Word w:words){if(shown>=14)break;
            if(raw.length()>0)raw.append(", ");raw.append(w.text);shown++;}
        String lu="Text read ("+words.size()+" words): "
            +(words.isEmpty()?"nothing at all":raw.toString())+". ";
        if(detailName==null){
            detectOk=false;
            detectStatus="⚠ Brawler not identified with certainty on this "
                +"screen, nothing was saved. "+lu
                +"Open a brawler's detail screen in game (its name big "
                +"at the top), then press \"Scan this brawler\" again.";
            openPanel();return;
        }
        String name=detailName;
        String all="";
        for(Matcher.Word w:words)all+=Matcher.norm(w.text)+" ";
        Map<String,Collection.Info> coll=Collection.load(prefs);
        Collection.Info info=coll.get(name);
        if(info==null){info=new Collection.Info();coll.put(name,info);}
        Collection.Info before=info.copy();
        Integer lvlBox=found.get(name);
        int lvl=lvlBox==null?-1:lvlBox;if(lvl>info.power)info.power=lvl;
        // Possession lue en texte sur l'écran de détail (mots-clés FR/EN)
        if(all.contains("hypercharge")||all.contains("hyper"))info.hyper=1;
        if(all.contains("starpower")||all.contains("pouvoirstar")||all.contains("star"))info.stars=Math.max(info.stars,1);
        if(all.contains("gadget"))info.gadgets=Math.max(info.gadgets,1);
        if(all.contains("gear"))info.gears=Math.max(info.gears,1);
        info.lastSeen=System.currentTimeMillis()/1000;
        Collection.save(prefs,coll);
        List<String> changes=Collection.diff(name,before,info);
        Collection.recordChanges(prefs,changes,true);
        detectOk=true;
        detectStatus="✓ "+name+" scanned on its detail screen. "+lu
            +(changes.isEmpty()?"Nothing new, already up to date. "
                :"Updated: "+String.join("; ",changes)+". ")
            +"Which gadget/star exactly: the collection screen does not say, "
            +"fix it by long-pressing in the app if needed, it is kept.";
        openPanel();
    }
    /** V60 : fusion monotone dans une meme draft. Bans et picks ne
     *  font que croitre ; une lecture qui en voit moins est un rate,
     *  pas un retour en arriere. Empeche recos, build et conseils de
     *  disparaitre entre deux lectures. */
    static java.util.LinkedHashSet<String> mergeKeep(
            java.util.Set<String> old,java.util.Set<String> neu,int max){
        java.util.LinkedHashSet<String> out=new java.util.LinkedHashSet<>(neu);
        if(old!=null)for(String s:old)if(out.size()<max)out.add(s);
        return out.size()<=max?out:new java.util.LinkedHashSet<>(neu);
    }
    void applyDetected(Matcher.Detected d){applyDetected(d,false);}
    void applyDetected(Matcher.Detected d,boolean partial){
        // V64 (video Tristan, Bounty Shooting Star : SEAT 1/2/4 en
        // alternance, tweak pick/ban) : le resultat partiel rapide
        // (bandeau + badges, sans portraits) ne doit jamais ecraser
        // un etat complet deja lu. Il ne sert qu'au tout debut,
        // phase ban, avant la premiere lecture complete.
        if(partial&&hasRead&&(!banPhaseNow||filledA+filledE>0))return;
        corrKind=null;corrName=null;
        if(d==null){
            detectOk=false;
            if(hasRead)detectStatus=""; // v60 : recos gardees
            else detectStatus="\u26a0 OCR unavailable ("+reader.lastError+"). "
                +"Press \"Try reading again\"; if it keeps happening, restart the overlay.";
        }else if(d.mode<0&&d.bans.isEmpty()&&d.allies.isEmpty()&&d.enemies.isEmpty()&&d.preAllies.isEmpty()&&d.preEnemies.isEmpty()){
            if(prepNow){ // draft finie puis écran de partie : discret
                inGame=true;detectStatus="";stopAutoRead();openPanel();setCollapsed(true);return;
            }
            detectOk=false;
            if(hasRead){detectStatus="";openPanel();return;} // v60 : pas de gros message d'erreur, recos gardees
            StringBuilder raw=new StringBuilder();
            for(int i=0;i<d.raw.size()&&i<24;i++){
                if(i>0)raw.append(", ");
                raw.append(d.raw.get(i));
            }
            detectStatus="\u26a0 Nothing detected on this screen. Text read ("
                +d.raw.size()+" words): "
                +(d.raw.isEmpty()?"nothing at all":raw.toString())
                +". Diagnostic: "+reader.lastDiag+". "
                +(Portraits.installed(this)?""
                    :"Portraits not downloaded: picks and bans as "
                     +"portraits cannot be read, download in progress. ")
                +"Look at the thumbnail below: if that is your draft, "
                +"send me a screenshot of this panel, I will calibrate from it. "
                +"Otherwise go back to the draft screen and press \"Try reading again\".";
        }else{
            boolean newDraft=!d.finalPrep&&Matcher.banPhase(d)
                &&Matcher.filledCount(d)==0&&(prepNow||inGame);
            if(newDraft){prepNow=false;inGame=false;myPick=null;mySeat=-1;prepReads=0;
                st.allies.clear();st.enemies.clear();st.bans.clear();}
            hasRead=true;detectOk=d.mode>=0;
            boolean sameDraft=st.mode==d.mode&&!newDraft;
            if(d.mode>=0){st.mode=d.mode;if(d.map>=0)st.map=d.map;}
            if(sameDraft){
                st.bans=mergeKeep(st.bans,d.bans,6);
                st.allies=mergeKeep(st.allies,d.allies,3);
                st.enemies=mergeKeep(st.enemies,d.enemies,3);
            }else{
                st.bans=new java.util.LinkedHashSet<>(d.bans);
                st.allies=new java.util.LinkedHashSet<>(d.allies);
                st.enemies=new java.util.LinkedHashSet<>(d.enemies);
            }
            preAllies.clear();preAllies.addAll(d.preAllies);
            preEnemies.clear();preEnemies.addAll(d.preEnemies);
            // V64 : le siege ne recule jamais dans une meme draft.
            if(d.nextSeat>0)st.pickPos=sameDraft
                ?Math.max(st.pickPos,d.nextSeat):d.nextSeat;
            if(d.teamFirst!=null)st.teamFirst=d.teamFirst;
            if(d.yourTurn&&d.nextSeat>0)mySeat=d.nextSeat;
            filledA=0;filledE=0;
            for(boolean f:d.allyLocked)if(f)filledA++;
            for(boolean f:d.enemyLocked)if(f)filledE++;
            filledA=Math.max(filledA,st.allies.size());
            filledE=Math.max(filledE,st.enemies.size());
            // V60 : son brawler identifie par son siege, build auto.
            for(int i=0;i<3;i++)
                if(d.allySeats[i]==mySeat&&d.allyBySlot[i]!=null
                        &&st.allies.contains(d.allyBySlot[i]))
                    myPick=d.allyBySlot[i];
            banPhaseNow=!d.finalPrep&&Matcher.banPhase(d)&&filledA+filledE==0;
            // Preparation verrouillee : une mauvaise lecture ne la defait pas.
            // V61 : FINAL PREPARATION lu = preparation, meme si les
            // picks de l'ecran de prep (skins) ne sont pas relus.
            if(Matcher.prepPhase(d)||(filledA>=3&&filledE>=3))prepNow=true;
            if(d.finalPrep){prepNow=true;filledA=3;filledE=3;}
            if(banPhaseNow){prepNow=false;inGame=false;myPick=null;mySeat=-1;prepReads=0;}
            if(prepNow)inGame=false;
            prevTop=null;
            int filled=Matcher.filledCount(d);
            int named=d.allies.size()+d.enemies.size();
            detectStatus=d.mode<0?""
                :filled>named&&!prepNow
                ?"\u26a0 "+(filled-named)+" locked pick(s) with no recognized name"
                :(!d.preAllies.isEmpty()||!d.preEnemies.isEmpty())&&!prepNow
                ?"Pre-pick without green tick, not counted as a pick: "
                 +String.join(", ",d.preAllies)
                 +(d.preEnemies.isEmpty()?"":" / "+String.join(", ",d.preEnemies))
                :"";
        }
        openPanel();
        // V61 : ecran de preparation statique. Deux lectures suffisent
        // (build et conseils affiches), on arrete la boucle : plus de
        // masquage/reapparition pendant les 15 s de preparation.
        if(!partial&&prepNow&&autoRead&&++prepReads>=2){stopAutoRead();lastSig=null;openPanel();}
    }
    Notification notif(){
        String ch="overlay";
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel c=new NotificationChannel(ch,"Draft overlay",NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        return new Notification.Builder(this,ch)
            .setContentTitle("Brawl Draft Overlay").setContentText("Bubble active over the game")
            .setSmallIcon(android.R.drawable.ic_dialog_info).build();
    }
    int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
    int type(){return Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        :WindowManager.LayoutParams.TYPE_PHONE;}

    void showBubble(){
        if(bubble!=null)return;
        TextView t=new TextView(this); t.setText("★\nDRAFT");
        t.setGravity(Gravity.CENTER);t.setLineSpacing(0,0.9f);
        bsTitle(t,13,0xFF1A1200);t.setShadowLayer(0,0,0,0);
        t.setBackground(grad(0xFFFFD94D,BS_YELLOW,20,0xFF000000,3));
        bubble=t;
        bubbleLp=new WindowManager.LayoutParams(dp(62),dp(62),type(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        bubbleLp.gravity=Gravity.TOP|Gravity.START; bubbleLp.x=dp(8); bubbleLp.y=dp(120);
        bubbleLp.alpha=inGame?0.15f:1f; // v47 : discrète en partie
        final int[] down=new int[4]; final boolean[] moved={false};
        t.setOnTouchListener((v,ev)->{
            switch(ev.getAction()){
                case MotionEvent.ACTION_DOWN:
                    down[0]=(int)ev.getRawX();down[1]=(int)ev.getRawY();
                    down[2]=bubbleLp.x;down[3]=bubbleLp.y;moved[0]=false;return true;
                case MotionEvent.ACTION_MOVE:
                    int dx=(int)ev.getRawX()-down[0],dy=(int)ev.getRawY()-down[1];
                    if(Math.abs(dx)+Math.abs(dy)>12)moved[0]=true;
                    bubbleLp.x=down[2]+dx;bubbleLp.y=down[3]+dy;
                    wm.updateViewLayout(bubble,bubbleLp);return true;
                case MotionEvent.ACTION_UP:
                    if(!moved[0])openPanel();return true;
            }return false;});
        wm.addView(bubble,bubbleLp);
    }
    // ---------- Style Brawl Stars (v25) ----------
    // Inspiré du jeu, sans ses assets : bleu allié, rouge ennemi, jaune
    // étoile, cyan des bandeaux, contours noirs épais, coins très arrondis,
    // texte gras condensé majuscules avec ombre portée noire.
    static final int BS_NAVY=0xFF0A1E4A, BS_BLUE=0xFF0057FF, BS_RED=0xFFE01B22,
        BS_YELLOW=0xFFFFC400, BS_CYAN=0xFF00CFFF, BS_GREEN=0xFF37C928,
        BS_DARK=0xFF071233, BS_CARD=0xFF12275E;
    android.graphics.drawable.GradientDrawable round(int color){
        return chunky(color,16,0xFF000000,2);
    }
    android.graphics.drawable.GradientDrawable chunky(int color,int radius,int stroke,int sw){
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
        g.setColor(color);g.setCornerRadius(dp(radius));
        if(sw>0)g.setStroke(dp(sw),stroke);
        return g;
    }
    android.graphics.drawable.GradientDrawable grad(int top,int bottom,int radius,int stroke,int sw){
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{top,bottom});
        g.setCornerRadius(dp(radius));
        if(sw>0)g.setStroke(dp(sw),stroke);
        return g;
    }
    /** Bouton façon jeu : face colorée + tranche sombre en dessous. */
    android.graphics.drawable.LayerDrawable bsButton(int face,int edge){
        android.graphics.drawable.GradientDrawable back=chunky(edge,14,0xFF000000,2);
        android.graphics.drawable.GradientDrawable front=grad(face,face,14,0xFF000000,2);
        android.graphics.drawable.LayerDrawable ld=
            new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{back,front});
        ld.setLayerInset(1,0,0,0,dp(4));
        return ld;
    }
    void bsTitle(TextView t,int size,int color){
        t.setTextColor(color);t.setTextSize(size);
        t.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        t.setLetterSpacing(0.02f);
        t.setShadowLayer(dp(2),0,dp(2),0xCC000000);
    }
    void bsText(TextView t,int size,int color){
        t.setTextColor(color);t.setTextSize(size);
        t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
        t.setShadowLayer(dp(1),0,dp(1),0x99000000);
    }
    Button chip(String txt,boolean sel,View.OnClickListener cb){
        return chip(txt,sel,BS_CYAN,cb);
    }
    Button chip(String txt,boolean sel,int accent,View.OnClickListener cb){
        Button b=new Button(this);b.setText(txt);
        b.setAllCaps(false);b.setPadding(dp(10),dp(2),dp(10),dp(2));
        bsText(b,12,Color.WHITE);
        b.setBackground(sel?bsButton(accent,0xFF000000)
            :chunky(BS_CARD,12,accent,2));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(32));
        lp.setMargins(dp(2),dp(2),dp(2),dp(2));b.setLayoutParams(lp);
        b.setOnClickListener(cb);return b;
    }
    TextView label(String s){TextView t=new TextView(this);
        t.setText("★ "+s.toUpperCase(Locale.ROOT));
        bsTitle(t,11,BS_YELLOW);t.setPadding(0,dp(6),0,dp(2));return t;}
    TextView text(String s,int color,int size){TextView t=new TextView(this);t.setText(s);
        bsText(t,size,color);t.setPadding(0,dp(2),0,dp(2));return t;}

    String shownSig(){
        return st.mode+"|"+st.map+"|"+st.bans+"|"+st.allies+"|"+st.enemies
            +"|"+preAllies+"|"+preEnemies+"|"+banPhaseNow+"|"+prepNow
            +"|"+inGame+"|"+myPick+"|"+collapsed+"|"+hasRead+"|"+autoRead
            +"|"+st.pickPos+"|"+st.teamFirst+"|"+corrKind
            +"|"+(hasRead?"":detectStatus);
    }
    void openPanel(){
        // V60 (Tristan : crise d'epilepsie) : panneau deja ouvert =
        // mise a jour en place, jamais detruit/recree. Etat identique
        // = rien ne bouge a l'ecran.
        if(panel!=null&&mainBox!=null){
            String sig=shownSig();
            panel.setVisibility(View.VISIBLE);
            if(sig.equals(lastSig))return;
            lastSig=sig;
            pool=Collection.loadPool(prefs);
            mainBox.removeAllViews();
            buildMain(mainBox);
            if(mainScroll!=null)
                mainScroll.setVisibility(collapsed?View.GONE:View.VISIBLE);
            styleCollapsed();
            if(collapsed)applyCollLayout();
            updateAll();
            return;
        }
        lastSig=shownSig();
        pool=Collection.loadPool(prefs);
        if(bubble!=null){wm.removeView(bubble);bubble=null;}
        // V34 (retour Tristan : réduit, « je peux scroll et je peux
        // bouger l'overlay mais mal ») : le bandeau était DANS le
        // ScrollView, le défilement interceptait le glisser de
        // déplacement et les deux gestes se battaient. Maintenant
        // racine fixe : bandeau en haut, seul le contenu dessous
        // défile. Réduit, le contenu disparaît, aucun défilement.
        LinearLayout root=new LinearLayout(this);rootBox=root;root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(7),dp(6),dp(7),dp(7));
        root.setBackground(grad(0xF20E2A66,0xF2071233,18,0xFF000000,3));
        // Bandeau fin, toujours visible : glisser pour déplacer,
        // réduire/agrandir à tout moment pour libérer la grille.
        LinearLayout head=new LinearLayout(this);headBox=head;
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(8),dp(2),dp(4),dp(2));
        head.setBackground(grad(0xFF4DDBFF,BS_CYAN,10,0xFF000000,2));
        headLabel=new TextView(this);
        headLabel.setText("★");
        headLabel.setSingleLine(true);
        headLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bsTitle(headLabel,14,Color.WHITE);
        head.addView(headLabel,new LinearLayout.LayoutParams(0,-2,1));
        reduceBtn=chip(collapsed?"▴ Expand":"▾ Collapse",false,BS_BLUE,
            v->setCollapsed(!collapsed));
        head.addView(reduceBtn);
        closeBtn=chip("✕",false,BS_RED,v->{stopAutoRead();closePanel(false);stopSelf();});
        head.addView(closeBtn);
        final int[] hd=new int[4];final boolean[] dragging={false};
        head.setOnTouchListener((v,ev)->{
            switch(ev.getAction()){
                case MotionEvent.ACTION_DOWN:
                    hd[0]=(int)ev.getRawX();hd[1]=(int)ev.getRawY();
                    hd[2]=panelLp.x;hd[3]=panelLp.y;dragging[0]=false;
                    return true;
                case MotionEvent.ACTION_MOVE:{
                    int dx=(int)ev.getRawX()-hd[0],dy=(int)ev.getRawY()-hd[1];
                    if(!dragging[0]&&Math.abs(dx)+Math.abs(dy)<dp(6))return true;
                    dragging[0]=true;
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    // Gravité END : x = écart au bord droit. Ouvert ancré
                    // BOTTOM, réduit ancré TOP : signe de y inversé.
                    // Borné à l'écran pour ne jamais perdre le panneau.
                    int sw=getResources().getDisplayMetrics().widthPixels;
                    int sh=getResources().getDisplayMetrics().heightPixels;
                    int pw=panel.getWidth()>0?panel.getWidth():panelLp.width;
                    int ph=panel.getHeight()>0?panel.getHeight():dp(52);
                    panelLp.x=Math.max(0,Math.min(Math.max(0,sw-pw),hd[2]-dx));
                    int ny=collapsed?hd[3]+dy:hd[3]-dy;
                    panelLp.y=Math.max(0,Math.min(Math.max(0,sh-ph),ny));
                    wm.updateViewLayout(panel,panelLp);return true;}
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if(dragging[0])savePanelPos();
                    dragging[0]=false;return true;
            }return false;});
        root.addView(head);
        mainBox=new LinearLayout(this);mainBox.setOrientation(LinearLayout.VERTICAL);
        buildMain(mainBox);
        ScrollView sv=new ScrollView(this);
        sv.setClipToPadding(false);
        sv.addView(mainBox);
        sv.setVisibility(collapsed?View.GONE:View.VISIBLE);
        mainScroll=sv;
        root.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
        panel=root;
        // Paysage (draft) : carte ancrée bas-droite sur la zone sombre sous
        // la grille, les picks à gauche, le timer et le mode en haut restent
        // visibles. Portrait : feuille du bas.
        int sw=getResources().getDisplayMetrics().widthPixels;
        int sh=getResources().getDisplayMetrics().heightPixels;
        boolean land=sw>sh;
        int w=collapsed?collWidth(sw,sh):land?Math.min(dp(330),Math.max(dp(262),(int)(sw*0.30)))
            :(int)(sw*0.92);
        int h=collapsed?-2:land?(int)(sh*0.72):(int)(sh*0.58);
        // V51 (signalement Tristan : overlay ouvert et réduit, impossible
        // de taper dans aucune appli, le clavier ne s'ouvre pas) : la
        // fenêtre du panneau prenait le focus clavier (pas de
        // FLAG_NOT_FOCUSABLE), donc l'IME ne pouvait s'ouvrir pour
        // aucune autre appli. Maintenant non focusable par défaut,
        // ouvert comme réduit ; le focus n'est pris que le temps de
        // taper dans la recherche de correction (panelFocusable).
        panelLp=new WindowManager.LayoutParams(w,h,type(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            |WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        panelLp.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN;
        // Réduit (v57) : cadre rouge de Tristan, draft à droite du
        // bandeau mode/map, partie entre timer et % rouge.
        panelLp.gravity=(collapsed?Gravity.TOP:Gravity.BOTTOM)|Gravity.END;
        panelLp.x=collapsed?collXFor(sw):(openX>=0?openX:dp(6));
        panelLp.y=collapsed?collYFor(sh):(openY>=0?openY:dp(6));
        wm.addView(panel,panelLp);
        styleCollapsed();
        updateAll();
    }
    /** V51 : focus clavier du panneau, uniquement pour taper dans la
     *  recherche de correction. Sinon la fenêtre reste non focusable
     *  et ne bloque ni le clavier ni les touches des autres applis. */
    void panelFocusable(boolean on,View focusView){
        if(panel==null||panelLp==null)return;
        int before=panelLp.flags;
        if(on){
            panelLp.flags&=~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
            panelLp.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                |WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        }else{
            panelLp.flags|=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
            panelLp.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN;
            android.view.inputmethod.InputMethodManager imm=
                (android.view.inputmethod.InputMethodManager)
                getSystemService(INPUT_METHOD_SERVICE);
            if(imm!=null&&panel.getWindowToken()!=null)
                imm.hideSoftInputFromWindow(panel.getWindowToken(),0);
        }
        if(panelLp.flags!=before)wm.updateViewLayout(panel,panelLp);
        if(on&&focusView!=null){
            focusView.requestFocus();
            focusView.postDelayed(()->{
                android.view.inputmethod.InputMethodManager imm=
                    (android.view.inputmethod.InputMethodManager)
                    getSystemService(INPUT_METHOD_SERVICE);
                if(imm!=null)imm.showSoftInput(focusView,
                    android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
            },80);
        }
    }
    void closePanel(boolean bubbleBack){
        panelFocusable(false,null);
        if(panel!=null){wm.removeView(panel);panel=null;}
        if(bubbleBack)showBubble();
    }
    void refresh(){closePanel(false);openPanel();}
    /** V57 : emplacements réduits entourés en rouge par Tristan
     *  (captures du 28 déc. 2026, mesurés en fractions d'écran).
     *  Draft : cadre x 54 % -> 70 %, y ~1,5 % -> 11 %, à droite du
     *  bandeau mode/map, à gauche des filtres Class et Search.
     *  Partie : cadre x 66,6 % -> 87 %, y ~2,5 % -> 13 %, entre le
     *  timer central et le pourcentage rouge de droite.
     *  La bande prend la largeur du cadre (plafond 168 dp), bord
     *  gauche et haut calés sur le cadre. Portrait : coin, la
     *  demande vise le paysage. Gravité END : x = écart au bord
     *  droit, donc x = largeur - bord gauche - largeur bande. */
    public static int collWidthPx(int sw,int sh,float density,boolean game){
        // V60 : largeur exacte du cadre rouge (draft 54->70 %,
        // partie 66,6->87 %). L'ancien plafond 168 dp elargissait la
        // bande au-dela du cadre sur son ecran, format bizarre.
        if(sw<=sh)return (int)(150*density);
        return (int)(sw*(game?0.204f:0.16f));
    }
    int collWidth(int sw,int sh){
        return collWidthPx(sw,sh,
            getResources().getDisplayMetrics().density,inGame);
    }
    public static int defaultCollXPx(int sw,int sh,float density,boolean game){
        if(sw<=sh)return (int)(6*density);
        int left=(int)(sw*(game?0.686f:0.56f)); // v64 : decale un peu a droite
        return sw-left-collWidthPx(sw,sh,density,game);
    }
    public static int defaultCollYPx(int sw,int sh,float density,boolean game){
        if(sw<=sh)return (int)(2*density);
        return (int)(sh*(game?0.025f:0.015f));
    }
    int collXFor(int sw){
        int sh=getResources().getDisplayMetrics().heightPixels;
        int saved=inGame?collGameX:collDraftX;
        int v=saved>=0?saved:defaultCollXPx(sw,sh,
            getResources().getDisplayMetrics().density,inGame);
        return Math.max(0,Math.min(Math.max(0,sw-collWidth(sw,sh)),v));
    }
    int collYFor(int sh){
        int sw=getResources().getDisplayMetrics().widthPixels;
        int saved=inGame?collGameY:collDraftY;
        int v=saved>=0?saved:defaultCollYPx(sw,sh,
            getResources().getDisplayMetrics().density,inGame);
        return Math.max(0,Math.min(Math.max(0,sh-dp(52)),v));
    }
    void applyCollLayout(){
        if(panel==null||panelLp==null||!collapsed)return;
        int sw=getResources().getDisplayMetrics().widthPixels;
        int sh=getResources().getDisplayMetrics().heightPixels;
        panelLp.width=collWidth(sw,sh);panelLp.height=-2;
        panelLp.gravity=Gravity.TOP|Gravity.END;
        panelLp.x=collXFor(sw);panelLp.y=collYFor(sh);
        wm.updateViewLayout(panel,panelLp);
    }
    /** Mémorise la position courante dans l'état courant (v30). */
    void savePanelPos(){
        if(panelLp==null)return;
        if(collapsed){
            if(inGame){collGameX=panelLp.x;collGameY=panelLp.y;}
            else{collDraftX=panelLp.x;collDraftY=panelLp.y;}
        }
        else{openX=panelLp.x;openY=panelLp.y;}
        prefs.edit().putInt("panelOpenX",openX).putInt("panelOpenY",openY)
            .putInt("panelCollDraftX",collDraftX)
            .putInt("panelCollDraftY",collDraftY)
            .putInt("panelCollGameX",collGameX)
            .putInt("panelCollGameY",collGameY).apply();
    }
    /** Réduit le panneau en fine bande (la grille redevient libre pour
     *  picker) ou le rouvre. Le bouton reste toujours visible.
     *  Réduit (v30) : la bande part en haut-droite, déplaçable au
     *  doigt, position mémorisée, pour ne jamais couvrir Play. */
    void setCollapsed(boolean c){
        if(c)panelFocusable(false,null); // réduit : jamais le clavier
        if(panel!=null&&mainBox!=null)savePanelPos(); // état sortant
        collapsed=c;lastSig=null;
        if(panel==null||mainBox==null)return;
        if(mainScroll!=null)mainScroll.setVisibility(c?View.GONE:View.VISIBLE);
        if(reduceBtn!=null)reduceBtn.setText(c?"▴ Expand":"▾ Collapse");
        if(headLabel!=null)headLabel.setText(c&&prevTop!=null?"★ "+prevTop:"★");
        int sw=getResources().getDisplayMetrics().widthPixels;
        int sh=getResources().getDisplayMetrics().heightPixels;
        boolean land=sw>sh;
        panelLp.width=c?collWidth(sw,sh):land?Math.min(dp(330),Math.max(dp(262),(int)(sw*0.30)))
            :(int)(sw*0.92);
        panelLp.height=c?-2:land?(int)(sh*0.72):(int)(sh*0.58);
        panelLp.gravity=(c?Gravity.TOP:Gravity.BOTTOM)|Gravity.END;
        panelLp.x=c?collXFor(sw):(openX>=0?openX:dp(6));
        panelLp.y=c?collYFor(sh):(openY>=0?openY:dp(6));
        styleCollapsed();
        wm.updateViewLayout(panel,panelLp);
    }
    /** Réduit (v36, Tristan : forme réduite plus minimaliste et
     *  transparente pour jouer sans fermer l'overlay) : fond et
     *  bandeau transparents, fenêtre à 55 % d'opacité en draft,
     *  35 % en préparation, 15 % en partie (v47, demande Tristan :
     *  pendant les games, même réduit, beaucoup moins visible). */
    /** V63 : fond du reduit, alpha selon la phase. */
    public static int collBgColor(boolean game,boolean prep){
        int a=game?0x1A:prep?0x26:0x33; // v64 : presque invisible, 10 % / 15 % / 20 %
        return (a<<24)|0x071233;
    }
    void styleCollapsed(){
        if(panelLp==null)return;
        // V60 (Tristan : reduit format bizarre, pas pratique et moche) :
        // pilule navy lisible, un seul bouton, pas de croix, texte en
        // une ligne. Discret en partie, lisible en draft.
        // V63 (Tristan : « le reduit est trop opaque ») : fenetre a
        // 100 %, fond translucide, texte opaque et lisible. Draft
        // 55 % de fond, preparation 40 %, partie 30 %.
        panelLp.alpha=1f;
        if(rootBox!=null){
            rootBox.setBackground(collapsed
                ?chunky(0x00000000,18,0x00000000,0)
                :grad(0xF20E2A66,0xF2071233,18,0xFF000000,3));
            if(collapsed)rootBox.setPadding(0,0,0,0);
            else rootBox.setPadding(dp(7),dp(6),dp(7),dp(7));
        }
        if(headBox!=null){
            headBox.setBackground(collapsed
                ?chunky(collBgColor(inGame,prepNow),18,BS_CYAN,1)
                :grad(0xFF4DDBFF,BS_CYAN,10,0xFF000000,2));
            if(collapsed)headBox.setPadding(dp(10),dp(3),dp(4),dp(3));
            else headBox.setPadding(dp(8),dp(2),dp(4),dp(2));
        }
        if(closeBtn!=null)
            closeBtn.setVisibility(collapsed?View.GONE:View.VISIBLE);
        if(headLabel!=null)headLabel.setTextSize(collapsed?12:14);
        if(reduceBtn!=null){reduceBtn.setText(collapsed?"▴":"▾ Collapse");
            reduceBtn.setAlpha(collapsed?0.45f:1f);}
    }

    // ---------- Écran principal : lecture d'écran uniquement ----------
    void buildMain(LinearLayout root){
        Button readBtn=new Button(this);
        readBtn.setAllCaps(true);bsTitle(readBtn,16,Color.WHITE);
        readBtn.setBackground(reading?bsButton(0xFF546E7A,0xFF263238)
            :bsButton(BS_GREEN,0xFF1B7A12));
        boolean failed=!detectStatus.isEmpty()&&!detectOk&&!reading;
        readBtn.setText(autoRead?"Auto-reading · stop"
            :reading?"Reading…"
            :failed?"Try reading again"
            :hasRead?"Read screen again"
            :(reader.ready()||A11yService.active())?"Read screen (auto)"
            :"Read screen (allow capture)");
        readBtn.setEnabled(true);
        readBtn.setOnClickListener(v->toggleAutoRead());
        LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,dp(46));
        rlp.setMargins(0,dp(6),0,dp(4));readBtn.setLayoutParams(rlp);
        root.addView(readBtn);
        if(!detectStatus.isEmpty()&&!hasRead)
            root.addView(text(detectStatus,0xFFFF8A80,12));
        else if(!detectStatus.isEmpty()&&detectStatus.startsWith("\u26a0"))
            root.addView(text(detectStatus,0xFFFFD54F,11));
        // Échec de lecture : montrer ce qui a été capturé, pour distinguer
        // capture noire / mauvais écran / OCR qui rate les noms.
        if(lastFrame!=null&&!hasRead&&!detectStatus.isEmpty()&&!reading){
            root.addView(text("What the app captured:",0xFFB0BEC5,12));
            ImageView iv=new ImageView(this);
            iv.setImageBitmap(lastFrame);
            iv.setAdjustViewBounds(true);
            iv.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(180)));
            root.addView(iv);
        }
        detectedBox=new LinearLayout(this);detectedBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(detectedBox);
        corrBox=new LinearLayout(this);corrBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(corrBox);
        recoBox=new LinearLayout(this);recoBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(recoBox);
    }

    void updateAll(){
        if(corrKind==null)panelFocusable(false,null);
        if(detectedBox==null)return;
        detectedBox.removeAllViews();corrBox.removeAllViews();recoBox.removeAllViews();
        if(!hasRead||st.mode<0)return;
        if(st.map<0)st.map=0;
        st.pool=pool.isEmpty()?null:pool; st.collection=Collection.load(prefs);
        // V56 (retour Tristan) : jamais proposer un brawler déjà
        // pick (allié, ennemi, pré-pick affiché) ou déjà ban.
        st.unavailable.clear();st.unavailable.addAll(st.bans);
        st.unavailable.addAll(st.allies);st.unavailable.addAll(st.enemies);
        st.unavailable.addAll(preAllies);st.unavailable.addAll(preEnemies);
        st.personal=History.bonus(prefs.getStringSet("history",new HashSet<>()),
            Data.MODES[st.mode],Data.MAPS[st.mode][st.map]);
        // V47/V60 : draft finie, preparation. Build et conseils
        // toujours affiches, sans appui manuel : son brawler est
        // identifie par son siege ; si le siege est inconnu, les
        // builds des 3 allies sont affiches, le sien est dedans.
        if(prepNow||(st.allies.size()>=3&&st.enemies.size()>=3)
                ||(filledA>=3&&filledE>=3)){
            double wp=SeasonStats.winProb(st.mode,st.map,st.allies,st.enemies);
            recoBox.addView(label("Draft done \u00b7 prep"));
            if(wp>=0){
                int pct=(int)Math.round(wp*100);
                recoBox.addView(compactCard("Win chance: "+pct+"%",
                    String.join(", ",st.allies)+" vs "
                    +String.join(", ",st.enemies)+".",
                    0xFF1B5E20,0xFFE8F5E9));
                prevTop=pct+"% win";
                if(collapsed&&headLabel!=null)
                    headLabel.setText("\u2605 "+pct+"%");
            }
            boolean mine=myPick!=null&&st.allies.contains(myPick);
            if(mine){
                String load=Loadouts.advice(st,myPick);
                recoBox.addView(compactCard("Build "+myPick,
                    (load!=null?load:"unknown data")+" \u2022 Gears: "
                        +Loadouts.gearsAdvice(st,myPick),
                    0xFF4A148C,0xFFF3E5F5));
            }else{
                StringBuilder sb=new StringBuilder();
                for(String n:st.allies){
                    String load=Loadouts.advice(st,n);
                    if(sb.length()>0)sb.append("\n");
                    sb.append(n).append(": ")
                      .append(load!=null?load:"unknown data")
                      .append(" \u2022 Gears: ")
                      .append(Loadouts.gearsAdvice(st,n));
                }
                recoBox.addView(compactCard("Builds (press yours)",
                    sb.length()>0?sb.toString():"allies not read yet",
                    0xFF4A148C,0xFFF3E5F5));
                LinearLayout row=new LinearLayout(this);
                for(String n:new ArrayList<>(st.allies))
                    row.addView(chip(n,false,BS_BLUE,
                        v->{myPick=n;lastSig=null;openPanel();}));
                recoBox.addView(row);
            }
            List<String> advice=Engine.gameAdvice(st,mine?myPick:null);
            if(advice.isEmpty())
                advice=java.util.Collections.singletonList(
                    "Play: hold your lane, play the "+Data.MODES[st.mode]
                    +" objective, do not feed their counter-pick.");
            recoBox.addView(compactCard("In-game tips",
                String.join("\n",advice),0xFF263238,0xFFECEFF1));
            LinearLayout row2=new LinearLayout(this);
            if(mine)row2.addView(chip("Change brawler",false,
                v->{myPick=null;lastSig=null;openPanel();}));
            row2.addView(chip("Game started: collapse",false,BS_GREEN,
                v->{inGame=true;lastSig=null;setCollapsed(true);openPanel();}));
            recoBox.addView(row2);
            return;
        }
        // V36 (Tristan : trop d'infos dans l'overlay) : phase de ban
        // = quoi ban, phase de picks = top 3. V47 : le build ne
        // s'affiche plus pendant les picks, seulement en préparation.
        if(banPhaseNow){
            // V37 (demande Tristan) : les 3 meilleurs bans classés du
            // meilleur au moins bon, numérotés, le n°1 à privilégier.
            // La liste change selon l'ordre de pick de l'équipe.
            recoBox.addView(label("What to ban \u00b7 best to worst"));
            recoBox.addView(text(st.teamFirst
                ?"We have first pick: our first pick is kept, ban what counters it and strong enemy picks."
                :"Enemy first pick, we're last: remove their strongest threats on this map.",
                0xFFB0BEC5,11));
            List<Engine.Rec> banRecs=Engine.bans(st,3);
            for(int i=0;i<banRecs.size();i++)
                recoBox.addView(recLine(banRecs.get(i),false,i+1));
            if(!banRecs.isEmpty()){
                prevTop=banRecs.get(0).b.name;
                if(collapsed&&headLabel!=null)
                    headLabel.setText("\u2715 Ban 1 \u00b7 "+prevTop);
            }
            return;
        }
        recoBox.addView(label("Your 3 picks \u00b7 seat "+st.pickPos));
        if(pool.isEmpty()){
            recoBox.addView(text("Check your power 11 pool in the app.",
                0xFFFFD54F,13));
            return;
        }
        List<Engine.Rec> recs=Engine.recommend(st,3);
        if(recs.isEmpty()){
            recoBox.addView(text("None of your maxed brawlers is available.",Color.WHITE,13));
            return;
        }
        for(int i=0;i<recs.size();i++)recoBox.addView(recLine(recs.get(i),true,i+1));
        String top=recs.get(0).b.name;
        prevTop=top;
        if(collapsed&&headLabel!=null)headLabel.setText("\u2605 "+top);
    }
    void detectedRow(String title,Set<String> set,String kind){
        LinearLayout row=new LinearLayout(this);
        row.addView(text(title+" ",0xFFB0BEC5,13));
        if(set.isEmpty())row.addView(text("none",0xFF78909C,13));
        int accent="ally".equals(kind)?BS_BLUE:BS_RED;
        for(String n:new ArrayList<>(set))
            row.addView(chip(("ban".equals(kind)?"✕ ":"")+n,false,accent,
                v->{corrKind=kind;corrName=n;corrQuery="";updateAll();}));
        HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.addView(row);
        detectedBox.addView(hsv);
    }
    // Petit choix de remplacement pour l'élément sélectionné, rien d'autre.
    void buildCorrection(){
        if(corrKind==null)return;
        corrBox.addView(label("Fix: "+("mode".equals(corrKind)?"the mode"
            :"map".equals(corrKind)?"the map":"seat".equals(corrKind)?"seat / first pick"
            :corrName)));
        LinearLayout opts=new LinearLayout(this);opts.setOrientation(LinearLayout.VERTICAL);
        corrBox.addView(opts);
        if("mode".equals(corrKind)){
            LinearLayout row=new LinearLayout(this);
            for(int i=0;i<Data.MODES.length;i++){final int m=i;
                row.addView(chip(Data.MODES[i],st.mode==i,v->{
                    st.mode=m;if(st.map<0||st.map>=Data.MAPS[m].length)st.map=0;
                    corrKind=null;updateAll();}));}
            HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.addView(row);opts.addView(hsv);
        }else if("map".equals(corrKind)&&st.mode>=0){
            LinearLayout row=new LinearLayout(this);
            for(int i=0;i<Data.MAPS[st.mode].length;i++){final int m=i;
                row.addView(chip(Data.MAPS[st.mode][i],st.map==i,v->{
                    st.map=m;corrKind=null;updateAll();}));}
            HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.addView(row);opts.addView(hsv);
        }else if("seat".equals(corrKind)){
            LinearLayout row=new LinearLayout(this);
            for(int i=1;i<=6;i++){final int p=i;
                row.addView(chip("Seat "+i,st.pickPos==i,v->{st.pickPos=p;updateAll();}));}
            row.addView(chip(st.teamFirst?"We have first pick":"Enemy first pick",true,
                v->{st.teamFirst=!st.teamFirst;updateAll();}));
            HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.addView(row);opts.addView(hsv);
        }else{
            EditText search=new EditText(this);search.setHint("Replace with… (type the start of the name)");
            search.setText(corrQuery);search.setTextColor(Color.WHITE);
            search.setHintTextColor(0xFF888888);search.setTextSize(13);
            search.setSelection(corrQuery.length());
            // V51 : appui sur la recherche = seul moment où le panneau
            // prend le focus clavier ; relâché dès la correction finie.
            search.setOnClickListener(v->panelFocusable(true,search));
            opts.addView(search);
            LinearLayout grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);
            opts.addView(grid);
            Runnable fill=()->{
                grid.removeAllViews();
                String q=corrQuery.toLowerCase(Locale.ROOT);
                List<Data.B> list=new ArrayList<>(Data.ALL);
                list.sort((a,b)->Integer.compare(b.meta,a.meta));
                LinearLayout row=null;int col=0,shown=0;
                for(Data.B b:list){
                    if(!q.isEmpty()&&!b.name.toLowerCase(Locale.ROOT).contains(q))continue;
                    if(q.isEmpty()&&shown>=12)break;
                    if(row==null||col>=4){row=new LinearLayout(this);grid.addView(row);col=0;}
                    Button btn=chip(b.name,false,v->{
                        Set<String> set="ban".equals(corrKind)?st.bans
                            :"ally".equals(corrKind)?st.allies:st.enemies;
                        set.remove(corrName);set.add(b.name);
                        corrKind=null;corrName=null;updateAll();});
                    btn.setLayoutParams(new LinearLayout.LayoutParams(0,dp(40),1));
                    row.addView(btn);col++;shown++;
                }
            };
            fill.run();
            search.addTextChangedListener(new TextWatcher(){
                public void afterTextChanged(Editable e){corrQuery=e.toString();fill.run();}
                public void beforeTextChanged(CharSequence s,int a,int b,int c){}
                public void onTextChanged(CharSequence s,int a,int b,int c){}});
            LinearLayout row=new LinearLayout(this);
            row.addView(chip("Remove "+corrName,false,v->{
                Set<String> set="ban".equals(corrKind)?st.bans
                    :"ally".equals(corrKind)?st.allies:st.enemies;
                set.remove(corrName);corrKind=null;corrName=null;updateAll();}));
            opts.addView(row);
        }
        corrBox.addView(chip("Cancel fix",false,v->{corrKind=null;corrName=null;updateAll();}));
    }

    void recordResult(boolean win){
        if(st.mode<0)return;
        String pick=prevTop!=null?prevTop:"?";
        Engine.Grade gr=Engine.grade(st,prevTop);
        Set<String> hist=new HashSet<>(prefs.getStringSet("history",new HashSet<>()));
        hist.add(System.currentTimeMillis()+"|"+Data.MODES[st.mode]+"|"
            +(st.map>=0?Data.MAPS[st.mode][st.map]:"?")
            +"|"+pick+"|"+(win?"W":"L")+"|"+join(st.allies)+"|"+join(st.enemies));
        prefs.edit().putStringSet("history",hist).apply();
        lastVerdict=(win?"Win. ":"Loss. ")+"Draft: "+gr.verdict.toLowerCase()
            +(gr.gaps.isEmpty()?"":" ("+String.join(", ",gr.gaps)+")")
            +". The engine picked "+pick+" at seat "+st.pickPos+".";
        updateAll();
    }
    /** Petite carte build/plan : titre court + texte 11sp. */
    View compactCard(String title,String body,int bg,int fg){
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.TOP);
        card.setPadding(dp(8),dp(5),dp(8),dp(6));
        card.setBackground(chunky(bg,12,0xFF000000,2));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(3),0,dp(1));card.setLayoutParams(lp);
        TextView t=new TextView(this);
        t.setText(title.toUpperCase(Locale.ROOT));
        t.setIncludeFontPadding(false);t.setGravity(Gravity.TOP);
        bsTitle(t,12,BS_YELLOW);card.addView(t);
        TextView b=new TextView(this);b.setText(body);
        // Retour Tristan 28 déc. 2026 : le dernier texte semblait trop
        // bas dans le cadre. Texte calé en haut, sans le padding de
        // police par défaut qui le poussait vers le bas.
        b.setIncludeFontPadding(false);b.setGravity(Gravity.TOP);
        b.setPadding(0,dp(2),0,0);
        bsText(b,11,fg);card.addView(b);
        return card;
    }
    /** Carte de reco façon jeu : rang, nom en gros, classe, raisons.
     *  Le premier pick est la carte dorée, lisible en un coup d'œil. */
    View recLine(Engine.Rec r,boolean pick,int rank){
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        boolean hero=rank==1;
        card.setPadding(dp(7),dp(4),dp(7),dp(4));
        // V37 : le n°1 ressort dans les deux cas, doré en pick,
        // rouge vif en ban ; 2 et 3 en retrait. Badge = rang.
        card.setBackground(hero&&pick?grad(0xFFFFD94D,0xFFFFAA00,14,0xFF000000,3)
            :hero?grad(0xFFFF3B30,0xFFB30F16,14,0xFF000000,3)
            :pick?grad(0xFF1D4FD7,BS_BLUE,14,0xFF000000,2)
            :grad(0xFF7A0A10,0xFFB30F16,14,0xFF000000,2));
        LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,-2);
        clp.setMargins(0,dp(2),0,dp(2));card.setLayoutParams(clp);
        TextView badge=new TextView(this);
        badge.setText(String.valueOf(rank));
        badge.setGravity(Gravity.CENTER);
        bsTitle(badge,hero?17:14,hero&&pick?0xFF1A1200:Color.WHITE);
        badge.setBackground(chunky(hero?0xFFFFFFFF:BS_DARK,10,0xFF000000,2));
        card.addView(badge,new LinearLayout.LayoutParams(dp(hero?34:28),dp(hero?34:28)));
        LinearLayout col=new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(8),0,0,0);
        TextView name=new TextView(this);
        name.setText(r.b.name.toUpperCase(Locale.ROOT)
            +"  ·  "+Data.CLASS_EN[r.b.cls]);
        bsTitle(name,hero?18:15,hero&&pick?0xFF1A1200:Color.WHITE);
        if(hero&&pick)name.setShadowLayer(0,0,0,0);
        col.addView(name);
        if(!r.why.isEmpty()){
            TextView why=new TextView(this);
            why.setText(String.join("; ",r.why));
            bsText(why,hero?12:11,hero&&pick?0xFF3A2A00:0xFFFFE3E3);
            if(hero&&pick)why.setShadowLayer(0,0,0,0);
            col.addView(why);
        }
        card.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        return card;
    }
    String join(Set<String> s){return s.isEmpty()?"—":String.join(", ",s);}
    public void onDestroy(){
        stopAutoRead();
        if(reader!=null)reader.stop();
        if(bubble!=null)wm.removeView(bubble);
        if(panel!=null)wm.removeView(panel);
        super.onDestroy();
    }
}
