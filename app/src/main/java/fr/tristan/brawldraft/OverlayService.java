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
 * l'interface principale : « Lire l'écran » détecte mode, map, bans, picks
 * et siège, puis les recommandations s'affichent. Un élément détecté faux
 * se corrige en le tapotant (petit choix de remplacement). Hors draft :
 * Overlay = draft uniquement (v6) : pool, historique, maj et données sont
 * dans l'appli (MainActivity/PoolUi). Ici, au plus une alerte maj discrète.
 */
public class OverlayService extends Service {
    WindowManager wm; View bubble, panel;
    WindowManager.LayoutParams bubbleLp, panelLp;
    Engine.State st=new Engine.State();
    Set<String> pool=new HashSet<>();
    LinearLayout detectedBox, corrBox, recoBox, mainBox;
    TextView headLabel; Button reduceBtn;
    boolean collapsed=false;
    SharedPreferences prefs;
    ScreenReader reader; String detectStatus="",prevTop=null,lastVerdict="";
    boolean pendingRead=false,reading=false,detectOk=false,hasRead=false;
    int scanMode=0; // 0 draft, 1 collection, 2 détail brawler (v13)
    int readToken=0;
    Bitmap lastFrame; // miniature de la dernière capture, montrée si échec
    // Correction d'un élément détecté : kind = mode/map/seat/ban/ally/enemy
    String corrKind=null,corrName=null,corrQuery="";

    public IBinder onBind(Intent i){return null;}

    public void onCreate(){
        super.onCreate();
        prefs=getSharedPreferences("draft",MODE_PRIVATE);
        Updater.loadCache(this);
        Updater.check(this,true,null);
        pool=Collection.loadPool(prefs);
        st.mode=-1;st.map=-1;
        if(Build.VERSION.SDK_INT>=29)
            startForeground(1,notif(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1,notif());
        reader=new ScreenReader(this);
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
                if(proj==null)throw new IllegalStateException("jeton de capture refusé par Android");
                reader.start(proj);
                if(!reader.ready())throw new IllegalStateException("capture non démarrée");
                detectStatus="Capture autorisée, lecture en cours…";
                if(pendingRead){pendingRead=false;
                    new Handler(Looper.getMainLooper()).postDelayed(()->readScreen(scanMode),700);}
                else openPanel();
            }catch(Exception e){
                pendingRead=false;detectOk=false;
                detectStatus="⚠ La capture n'a pas démarré ("+e.getMessage()+"). "
                    +"Retapote « Lire l'écran » et accepte la demande système. "
                    +"Si ça recommence : redémarre l'overlay depuis l'appli.";
                openPanel();
            }
        }
        if(i!=null&&"capture-denied".equals(i.getAction())){
            pendingRead=false;detectOk=false;
            detectStatus="⚠ Capture refusée : sans elle, pas de lecture automatique. "
                +"Retapote « Lire l'écran » et accepte la demande système "
                +"(« Commencer maintenant »).";
            openPanel();
        }
        return START_STICKY;
    }
    void readScreen(){readScreen(0);}
    void readScreen(int mode){
        scanMode=mode;
        if(reading)return;
        // V16 : service d'accessibilité activé = capture sans redemander
        // l'autorisation système. Sinon, capture classique en secours.
        if(A11yService.active()){
            reading=true;
            detectStatus="Lecture de l'écran en cours…";
            closePanel(false); // notre panneau ne doit pas être dans la capture
            final int token=++readToken;
            armReadTimeout(token);
            new Handler(Looper.getMainLooper()).postDelayed(
                ()->shootA11y(token,0),400);
            return;
        }
        if(!reader.ready()){
            pendingRead=true;
            detectStatus="Accepte la demande de capture système : la lecture "
                +"se lancera toute seule juste après, reviens dans le jeu.";
            closePanel(true);
            Intent i=new Intent(this,CaptureActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return;
        }
        reading=true;
        detectStatus="Lecture de l'écran en cours…";
        closePanel(false); // notre panneau ne doit pas être dans la capture
        final int token=++readToken;
        armReadTimeout(token);
        new Thread(()->{
            try{Thread.sleep(400);}catch(Exception ignored){}
            Bitmap bmp=null;
            for(int n=0;n<15&&bmp==null;n++){
                bmp=reader.grab();
                if(bmp==null)try{Thread.sleep(200);}catch(Exception ignored){}
            }
            processFrame(bmp,scanMode,token);
        }).start();
    }
    void armReadTimeout(final int token){
        new Handler(Looper.getMainLooper()).postDelayed(()->{
            if(reading&&token==readToken){reading=false;detectOk=false;
                detectStatus="⚠ Lecture trop longue, abandonnée. "
                    +"Mets-toi sur l'écran de draft et retapote « Réessayer ».";
                openPanel();}
        },scanMode==0?20000:60000); // scan collection : plusieurs passes OCR
    }
    /** Capture via accessibilité ; un réessai auto si Android limite le rythme. */
    void shootA11y(final int token,final int attempt){
        if(token!=readToken||!reading)return;
        boolean started=A11yService.shoot(new A11yService.ShotCallback(){
            public void ok(Bitmap bmp){processFrame(bmp,scanMode,token);}
            public void fail(String reason,boolean retryable){
                if(token!=readToken)return;
                if(retryable&&attempt<1){
                    new Handler(Looper.getMainLooper()).postDelayed(
                        ()->shootA11y(token,attempt+1),1200);
                    return;
                }
                reading=false;detectOk=false;
                detectStatus="⚠ Lecture par accessibilité échouée : "+reason+". "
                    +"Retapote « Réessayer ». Si ça persiste, vérifie que le "
                    +"service « Brawl Draft Overlay » est toujours activé dans "
                    +"Paramètres > Accessibilité, ou désactive-le pour repasser "
                    +"en capture classique.";
                openPanel();
            }
        });
        if(!started){ // service coupé entre-temps : secours capture classique
            reading=false;
            readScreen(scanMode);
        }
    }
    /** OCR + application du résultat, commun aux deux modes de capture. */
    void processFrame(final Bitmap frame,final int coll,final int token){
        if(frame!=null){
            int tw=Math.min(640,frame.getWidth());
            lastFrame=Bitmap.createScaledBitmap(frame,tw,
                Math.max(1,frame.getHeight()*tw/frame.getWidth()),true);
        }
        new Thread(()->{
            final List<Matcher.Word> words=(frame==null||coll==0)?null:reader.readWordsCollection(frame);
            Matcher.Detected d=(frame==null||coll!=0)?null:reader.read(frame);
            new Handler(Looper.getMainLooper()).post(()->{
                if(token!=readToken)return;
                reading=false;
                if(frame==null){
                    detectOk=false;
                    detectStatus="⚠ Aucune image reçue de la capture. "
                        +"Cause probable : autorisation expirée ou capture arrêtée par le système. "
                        +"Retapote « Réessayer » pour réautoriser.";
                    reader.stop();
                    openPanel();return;
                }
                if(coll==1)applyCollection(words); else if(coll==2)applyDetail(words); else applyDetected(d);
            });
        }).start();
    }
    /** Scan collection (v9) : accumule les écrans de collection scannés. */
    void applyCollection(List<Matcher.Word> words){
        if(words==null){
            detectOk=false;
            detectStatus="⚠ OCR indisponible ("+reader.lastError+"). Retapote « Scanner ma collection ».";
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
        String lu="Texte lu à l'écran ("+words.size()+" mots) : "
            +(words.isEmpty()?"rien du tout":raw.toString())+". "
            +"Diagnostic : "+reader.lastDiag+". ";
        if(found.isEmpty()){
            detectOk=false;
            List<String> near=Matcher.nearMisses(words);
            detectStatus="⚠ Aucun brawler reconnu. "+lu
                +(near.isEmpty()?"":"Presque reconnus : "+String.join(", ",near)+". ")
                +(words.isEmpty()
                  ?"Cause probable : capture noire ou pas d'image du jeu. "
                   +"Regarde la miniature ci-dessous : c'est ce que l'appli a "
                   +"capturé. Si elle est noire ou ne montre pas le jeu, "
                   +"réessaie ou redémarre l'overlay."
                  :"Regarde la miniature ci-dessous : c'est ce que l'appli a "
                   +"capturé. Si c'est bien ta grille de brawlers, envoie-moi "
                   +"une capture de ce panneau avec le texte lu, je calibrerai "
                   +"dessus.");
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
        StringBuilder sb=new StringBuilder("✓ Écran scanné : "+found.size()
            +" brawler(s) lus, "+coll.size()+" mémorisés au total ("+p11
            +" niveau 11). ");
        if(changes.isEmpty())
            sb.append("Aucun changement, tout était déjà à jour : pas besoin "
                +"de remontrer les écrans déjà scannés, montre seulement "
                +"ce qui a changé depuis (nouveau maxé, nouvel écran). ");
        else{
            sb.append("Changements depuis le dernier scan : ");
            for(int i=0;i<changes.size();i++){
                if(i>0)sb.append(" ; ");
                sb.append(changes.get(i));
            }
            sb.append(". Le reste est conservé tel quel. ");
        }
        List<String> missing=Matcher.missingNames(coll.keySet());
        if(!missing.isEmpty()){
            sb.append("Il manque encore ").append(missing.size())
                .append(" brawler(s) sur ").append(Data.ALL.size())
                .append(" : ");
            int show=Math.min(missing.size(),18);
            sb.append(String.join(", ",missing.subList(0,show)));
            if(missing.size()>show)sb.append(", …");
            sb.append(". Scrolle jusqu'à eux et rescanne, le reste est retenu. ");
        }else sb.append("Collection complète : les ")
            .append(Data.ALL.size()).append(" brawlers sont enregistrés. ");
        sb.append("Hypercharge, buffies, gears et star powers sont des "
            +"icônes : corrige-les dans l'appli par appui long sur un brawler, "
            +"ils seront retenus aussi.");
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
            detectStatus="⚠ OCR indisponible ("+reader.lastError+"). Retapote « Scanner ce brawler ».";
            openPanel();return;
        }
        Map<String,Integer> found=Matcher.detectCollection(words);
        String detailName=Matcher.detectDetail(words);
        StringBuilder raw=new StringBuilder();int shown=0;
        for(Matcher.Word w:words){if(shown>=14)break;
            if(raw.length()>0)raw.append(", ");raw.append(w.text);shown++;}
        String lu="Texte lu ("+words.size()+" mots) : "
            +(words.isEmpty()?"rien du tout":raw.toString())+". ";
        if(detailName==null){
            detectOk=false;
            detectStatus="⚠ Brawler non identifié avec certitude sur cet "
                +"écran, rien n'a été enregistré. "+lu
                +"Ouvre le détail d'un brawler dans le jeu (son nom en gros "
                +"en haut), puis retapote « Scanner ce brawler ».";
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
        detectStatus="✓ "+name+" scanné sur son écran de détail. "+lu
            +(changes.isEmpty()?"Rien de nouveau, déjà à jour. "
                :"Mis à jour : "+String.join(" ; ",changes)+". ")
            +"Quels gadget/star précisément : l'écran collection ne le dit pas, "
            +"corrige par appui long dans l'appli si besoin, c'est retenu.";
        openPanel();
    }
    void applyDetected(Matcher.Detected d){
        corrKind=null;corrName=null;
        if(d==null){
            detectOk=false;
            detectStatus="⚠ OCR indisponible ("+reader.lastError+"). "
                +"Retapote « Réessayer » ; si ça persiste, redémarre l'overlay.";
        }else if(d.mode<0&&d.bans.isEmpty()&&d.allies.isEmpty()&&d.enemies.isEmpty()){
            detectOk=false;
            detectStatus="⚠ Rien détecté sur cet écran. Tu es bien sur l'écran de draft "
                +"(mode, bans et picks visibles en texte) ? Reviens dessus et "
                +"retapote « Réessayer ». La lecture lit les noms affichés, pas les portraits.";
        }else{
            hasRead=true;detectOk=d.mode>=0;
            st.mode=d.mode;st.map=d.map;
            st.bans.clear();st.bans.addAll(d.bans);
            st.allies.clear();st.allies.addAll(d.allies);
            st.enemies.clear();st.enemies.addAll(d.enemies);
            if(d.nextSeat>0)st.pickPos=d.nextSeat;
            if(d.teamFirst!=null)st.teamFirst=d.teamFirst;
            prevTop=null;
            detectStatus=d.mode>=0
                ?"✓ Lu sur l'écran. Un élément faux ? Tapote-le pour le corriger."
                :"⚠ Picks/bans lus, mais mode non lu : tapote « Mode : non lu » "
                 +"ci-dessous pour le corriger, ou retapote « Réessayer » sur l'écran de draft.";
        }
        openPanel();
    }
    Notification notif(){
        String ch="overlay";
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel c=new NotificationChannel(ch,"Overlay draft",NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        return new Notification.Builder(this,ch)
            .setContentTitle("Brawl Draft Overlay").setContentText("Bulle active par-dessus le jeu")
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

    void openPanel(){
        if(panel!=null)return;
        pool=Collection.loadPool(prefs);
        if(bubble!=null){wm.removeView(bubble);bubble=null;}
        ScrollView sv=new ScrollView(this);
        sv.setBackground(grad(0xF20E2A66,0xF2071233,18,0xFF000000,3));
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(7),dp(6),dp(7),dp(7));
        sv.addView(root);
        // Bandeau fin, toujours visible : glisser pour déplacer,
        // réduire/agrandir à tout moment pour libérer la grille.
        LinearLayout head=new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(8),dp(2),dp(4),dp(2));
        head.setBackground(grad(0xFF4DDBFF,BS_CYAN,10,0xFF000000,2));
        headLabel=new TextView(this);
        headLabel.setText("★");
        bsTitle(headLabel,14,Color.WHITE);
        head.addView(headLabel,new LinearLayout.LayoutParams(0,-2,1));
        reduceBtn=chip(collapsed?"▴ Agrandir":"▾ Réduire",false,BS_BLUE,
            v->setCollapsed(!collapsed));
        head.addView(reduceBtn);
        head.addView(chip("✕",false,BS_RED,v->{closePanel(false);stopSelf();}));
        final int[] hd=new int[4];
        head.setOnTouchListener((v,ev)->{
            switch(ev.getAction()){
                case MotionEvent.ACTION_DOWN:
                    hd[0]=(int)ev.getRawX();hd[1]=(int)ev.getRawY();
                    hd[2]=panelLp.x;hd[3]=panelLp.y;return true;
                case MotionEvent.ACTION_MOVE:
                    panelLp.x=hd[2]-((int)ev.getRawX()-hd[0]);
                    panelLp.y=hd[3]-((int)ev.getRawY()-hd[1]);
                    wm.updateViewLayout(panel,panelLp);return true;
            }return false;});
        root.addView(head);
        mainBox=new LinearLayout(this);mainBox.setOrientation(LinearLayout.VERTICAL);
        mainBox.setVisibility(collapsed?View.GONE:View.VISIBLE);
        root.addView(mainBox);
        buildMain(mainBox);
        panel=sv;
        // Paysage (draft) : carte ancrée bas-droite sur la zone sombre sous
        // la grille, les picks à gauche, le timer et le mode en haut restent
        // visibles. Portrait : feuille du bas.
        int sw=getResources().getDisplayMetrics().widthPixels;
        int sh=getResources().getDisplayMetrics().heightPixels;
        boolean land=sw>sh;
        int w=collapsed?dp(196):land?Math.min(dp(330),Math.max(dp(262),(int)(sw*0.30)))
            :(int)(sw*0.92);
        int h=collapsed?dp(52):land?(int)(sh*0.72):(int)(sh*0.58);
        panelLp=new WindowManager.LayoutParams(w,h,type(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        panelLp.gravity=Gravity.BOTTOM|Gravity.END;
        panelLp.x=dp(6);panelLp.y=dp(6);
        wm.addView(panel,panelLp);
        updateAll();
    }
    void closePanel(boolean bubbleBack){
        if(panel!=null){wm.removeView(panel);panel=null;}
        if(bubbleBack)showBubble();
    }
    void refresh(){closePanel(false);openPanel();}
    /** Réduit le panneau en fine bande (la grille redevient libre pour
     *  picker) ou le rouvre. Le bouton reste toujours visible. */
    void setCollapsed(boolean c){
        collapsed=c;
        if(panel==null||mainBox==null)return;
        mainBox.setVisibility(c?View.GONE:View.VISIBLE);
        if(reduceBtn!=null)reduceBtn.setText(c?"▴ Agrandir":"▾ Réduire");
        if(headLabel!=null)headLabel.setText(c&&prevTop!=null?"★ "+prevTop:"★");
        int sw=getResources().getDisplayMetrics().widthPixels;
        int sh=getResources().getDisplayMetrics().heightPixels;
        boolean land=sw>sh;
        panelLp.width=c?dp(196):land?Math.min(dp(330),Math.max(dp(262),(int)(sw*0.30)))
            :(int)(sw*0.92);
        panelLp.height=c?dp(52):land?(int)(sh*0.72):(int)(sh*0.58);
        wm.updateViewLayout(panel,panelLp);
    }

    // ---------- Écran principal : lecture d'écran uniquement ----------
    void buildMain(LinearLayout root){
        Button readBtn=new Button(this);
        readBtn.setAllCaps(true);bsTitle(readBtn,16,Color.WHITE);
        readBtn.setBackground(reading?bsButton(0xFF546E7A,0xFF263238)
            :bsButton(BS_GREEN,0xFF1B7A12));
        boolean failed=!detectStatus.isEmpty()&&!detectOk&&!reading;
        readBtn.setText(reading?"Lecture en cours…"
            :failed?"Réessayer la lecture"
            :hasRead?"Relire l'écran"
            :(reader.ready()||A11yService.active())?"Lire l'écran"
            :"Lire l'écran (autoriser la capture)");
        readBtn.setEnabled(!reading);
        readBtn.setOnClickListener(v->readScreen());
        LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,dp(46));
        rlp.setMargins(0,dp(6),0,dp(4));readBtn.setLayoutParams(rlp);
        root.addView(readBtn);
        LinearLayout scanRow=new LinearLayout(this);
        Button scanBtn=new Button(this);
        scanBtn.setAllCaps(false);bsText(scanBtn,11,Color.WHITE);
        scanBtn.setBackground(chunky(BS_CARD,10,BS_CYAN,2));
        scanBtn.setText("Scanner collection");
        scanBtn.setEnabled(!reading);
        scanBtn.setOnClickListener(v->readScreen(1));
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(0,dp(34),1);
        slp.setMargins(0,dp(2),dp(3),dp(3));scanBtn.setLayoutParams(slp);
        scanRow.addView(scanBtn);
        Button detailBtn=new Button(this);
        detailBtn.setAllCaps(false);bsText(detailBtn,11,Color.WHITE);
        detailBtn.setBackground(chunky(BS_CARD,10,BS_CYAN,2));
        detailBtn.setText("Scanner ce brawler");
        detailBtn.setEnabled(!reading);
        detailBtn.setOnClickListener(v->readScreen(2));
        LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(0,dp(34),1);
        dlp.setMargins(dp(3),dp(2),0,dp(3));detailBtn.setLayoutParams(dlp);
        scanRow.addView(detailBtn);
        if(hasRead&&scanMode==0)scanRow.setVisibility(View.GONE);
        root.addView(scanRow);
        TextView ds=text(!detectStatus.isEmpty()?detectStatus
            :A11yService.active()?"Accessibilité active : lecture sans redemander "
                +"l'autorisation. Mets-toi sur l'écran de draft et tapote le bouton."
            :reader.ready()?"Mets-toi sur l'écran de draft et tapote le bouton : "
                +"mode, map, bans, picks et siège sont lus tout seuls."
            :"Première fois : tapote le bouton et accepte la capture système, "
                +"la lecture se lance toute seule juste après.",
            detectStatus.isEmpty()||detectOk?0xFF80CBC4:0xFFFF8A80,13);
        if(hasRead&&detectOk)ds.setVisibility(View.GONE);
        root.addView(ds);
        // Échec de lecture : montrer ce qui a été capturé, pour distinguer
        // capture noire / mauvais écran / OCR qui rate les noms.
        if(lastFrame!=null&&!detectOk&&!detectStatus.isEmpty()&&!reading){
            root.addView(text("Ce que l'appli a capturé :",0xFFB0BEC5,12));
            ImageView iv=new ImageView(this);
            iv.setImageBitmap(lastFrame);
            iv.setAdjustViewBounds(true);
            iv.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(180)));
            root.addView(iv);
        }
        if(pool.isEmpty())
            root.addView(text("⚠ Ton pool maxés est vide : coche tes brawlers niveau 11 "
                +"dans l'appli, sinon aucun pick perso ne sera proposé.",
                0xFFFFD54F,13));
        detectedBox=new LinearLayout(this);detectedBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(detectedBox);
        corrBox=new LinearLayout(this);corrBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(corrBox);
        recoBox=new LinearLayout(this);recoBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(recoBox);
        if(hasRead){
            LinearLayout row=new LinearLayout(this);
            row.addView(chip("Nouvelle draft",false,v->{
                hasRead=false;detectStatus="";corrKind=null;prevTop=null;lastVerdict="";
                st.mode=-1;st.map=-1;st.bans.clear();st.allies.clear();st.enemies.clear();
                refresh();}));
            root.addView(row);
        }
        // Maj appli : bouton dans MainActivity uniquement (v6).
        // Ici, au plus une ligne discrète si une maj existe.
        TextView maj=text("",0xFFFFCC80,11);
        if(Updater.updateAvailable())
            maj.setText("● Mise à jour v"+Updater.latestVersionName+" dispo dans l'appli");
        root.addView(maj);
        Updater.check(this,false,msg->{
            if(Updater.updateAvailable())
                maj.setText("● Mise à jour v"+Updater.latestVersionName+" dispo dans l'appli");});
    }

    void updateAll(){
        if(detectedBox==null)return;
        detectedBox.removeAllViews();corrBox.removeAllViews();recoBox.removeAllViews();
        if(!hasRead)return;
        // Éléments lus, tapotables pour corriger
        detectedBox.addView(label("Lu sur l'écran · tapote pour corriger"));
        LinearLayout r1=new LinearLayout(this);
        r1.addView(chip("Mode : "+(st.mode>=0?Data.MODES[st.mode]:"non lu"),st.mode<0,
            v->{corrKind="mode";corrName=null;updateAll();}));
        r1.addView(chip("Map : "+(st.mode>=0&&st.map>=0?Data.MAPS[st.mode][st.map]:"non lue"),false,
            v->{if(st.mode>=0){corrKind="map";corrName=null;updateAll();}}));
        r1.addView(chip("Siège "+st.pickPos+" • "+(st.teamFirst?"nous first":"ennemi first"),false,
            v->{corrKind="seat";corrName=null;updateAll();}));
        HorizontalScrollView h1=new HorizontalScrollView(this);h1.addView(r1);detectedBox.addView(h1);
        detectedRow("Bans lus :",st.bans,"ban");
        detectedRow("Alliés lus :",st.allies,"ally");
        detectedRow("Ennemis lus :",st.enemies,"enemy");
        buildCorrection();
        if(st.mode<0){
            recoBox.addView(text("Conseils en attente du mode : corrige-le ci-dessus ou relis l'écran.",
                0xFFFFD54F,13));
            return;
        }
        if(st.map<0)st.map=0;
        st.pool=pool.isEmpty()?null:pool; st.collection=Collection.load(prefs);
        st.personal=History.bonus(prefs.getStringSet("history",new HashSet<>()),
            Data.MODES[st.mode],Data.MAPS[st.mode][st.map]);
        // Phase de ban : les bans d'abord. Draft commencée : ton pick
        // en premier, lisible en un coup d'œil pendant ton tour.
        LinearLayout banBox=new LinearLayout(this);banBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout pickBox=new LinearLayout(this);pickBox.setOrientation(LinearLayout.VERTICAL);
        boolean banPhase=st.allies.isEmpty()&&st.enemies.isEmpty();
        recoBox.addView(banPhase?banBox:pickBox);
        recoBox.addView(banPhase?pickBox:banBox);
        banBox.addView(label("Quoi ban ("
            +(st.teamFirst?"ton équipe first pick, toi siège ":"ennemi first pick, toi siège ")
            +st.pickPos+")"));
        List<Engine.Rec> banRecs=Engine.bans(st,3);
        for(int i=0;i<banRecs.size();i++)banBox.addView(recLine(banRecs.get(i),false,i+1));
        if(!banRecs.isEmpty())
            banBox.addView(text("À suggérer en ban : "+banRecs.get(0).b.name,0xFFFFD54F,13));
        pickBox.addView(label("Ton pick · siège "+st.pickPos));
        if(pool.isEmpty()){
            pickBox.addView(text("Coche ton pool niveau 11 dans l'appli : "
                +"je ne te proposerai que des brawlers maxés.",0xFFFFD54F,13));
        }else{
            List<Engine.Rec> recs=Engine.recommend(st,3);
            if(recs.isEmpty())
                pickBox.addView(text("Aucun de tes maxés n'est dispo (bans/picks lus).",Color.WHITE,13));
            for(int i=0;i<recs.size();i++)pickBox.addView(recLine(recs.get(i),true,i+1));
            if(!recs.isEmpty()){
                String top=recs.get(0).b.name;
                String alertEnemy=prevTop!=null&&!prevTop.equals(top)
                    ?Engine.counterAlert(st,prevTop):Engine.counterAlert(st,top);
                if(alertEnemy!=null)
                    pickBox.addView(text("⚠ "+alertEnemy+" counter ton pick envisagé"
                        +(prevTop!=null&&!prevTop.equals(top)?" ("+prevTop+")":"")
                        +" — plan B : "+top,0xFFFF8A80,13));
                prevTop=top;
                // Build et plan de jeu en cartes compactes, juste sous
                // le premier pick, sans regonfler le panneau.
                String load=Loadouts.advice(st,top);
                pickBox.addView(compactCard("Build "+top,
                    load!=null?load+" • Gears : "+Loadouts.gearsAdvice(st,top)
                    :"donnée inconnue, vérifie en jeu • Gears : "
                        +Loadouts.gearsAdvice(st,top),0xFF4A148C,0xFFF3E5F5));
                pickBox.addView(compactCard("Comment jouer",
                    String.join(" ",Engine.gamePlan(st,top)),0xFF1B5E20,0xFFE8F5E9));
            }
        }
        Engine.Grade gr=Engine.grade(st,prevTop);
        recoBox.addView(label("Note de la draft"));
        recoBox.addView(text(gr.verdict+(gr.gaps.isEmpty()?"":" • "+String.join(" • ",gr.gaps)),
            0xFFFFD54F,13));
        String[][] lp=Data.lanes(st.mode,st.map);
        if(lp!=null)recoBox.addView(text("Lanes : mid = "+lp[2][0]+" • sides = "+lp[3][0],0xFF80CBC4,12));
        recoBox.addView(label("À suggérer à tes teammates"));
        java.util.Map<Integer,List<Engine.Rec>> sug=Engine.teammateSuggestions(st);
        if(sug.isEmpty())
            recoBox.addView(text("Tous les sièges alliés sont déjà pickés.",Color.WHITE,13));
        for(java.util.Map.Entry<Integer,List<Engine.Rec>> e:sug.entrySet()){
            if(e.getValue().isEmpty())continue;
            Engine.Rec r=e.getValue().get(0);
            recoBox.addView(text("Siège "+e.getKey()+" : suggère "+r.b.name
                +(e.getValue().size()>1?" (ou "+e.getValue().get(1).b.name+")":"")
                +" — "+String.join(" ; ",r.why),0xFF90CAF9,13));
        }
        recoBox.addView(label("Après la partie"));
        LinearLayout pg=new LinearLayout(this);
        pg.addView(chip("Victoire",false,v->recordResult(true)));
        pg.addView(chip("Défaite",false,v->recordResult(false)));
        recoBox.addView(pg);
        if(!lastVerdict.isEmpty())recoBox.addView(text(lastVerdict,0xFF80CBC4,12));
    }
    void detectedRow(String title,Set<String> set,String kind){
        LinearLayout row=new LinearLayout(this);
        row.addView(text(title+" ",0xFFB0BEC5,13));
        if(set.isEmpty())row.addView(text("aucun",0xFF78909C,13));
        int accent="ally".equals(kind)?BS_BLUE:BS_RED;
        for(String n:new ArrayList<>(set))
            row.addView(chip(("ban".equals(kind)?"✕ ":"")+n,false,accent,
                v->{corrKind=kind;corrName=n;corrQuery="";updateAll();}));
        HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.addView(row);
        detectedBox.addView(hsv);
    }
    // Petit choix de remplacement pour l'élément tapoté, rien d'autre.
    void buildCorrection(){
        if(corrKind==null)return;
        corrBox.addView(label("Corriger : "+("mode".equals(corrKind)?"le mode"
            :"map".equals(corrKind)?"la map":"seat".equals(corrKind)?"le siège / first pick"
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
                row.addView(chip("Siège "+i,st.pickPos==i,v->{st.pickPos=p;updateAll();}));}
            row.addView(chip(st.teamFirst?"Nous first pick":"Ennemi first pick",true,
                v->{st.teamFirst=!st.teamFirst;updateAll();}));
            HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.addView(row);opts.addView(hsv);
        }else{
            EditText search=new EditText(this);search.setHint("Remplacer par… (tape le début du nom)");
            search.setText(corrQuery);search.setTextColor(Color.WHITE);
            search.setHintTextColor(0xFF888888);search.setTextSize(13);
            search.setSelection(corrQuery.length());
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
            row.addView(chip("Retirer "+corrName,false,v->{
                Set<String> set="ban".equals(corrKind)?st.bans
                    :"ally".equals(corrKind)?st.allies:st.enemies;
                set.remove(corrName);corrKind=null;corrName=null;updateAll();}));
            opts.addView(row);
        }
        corrBox.addView(chip("Annuler la correction",false,v->{corrKind=null;corrName=null;updateAll();}));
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
        lastVerdict=(win?"Victoire. ":"Défaite. ")+"Draft : "+gr.verdict.toLowerCase()
            +(gr.gaps.isEmpty()?"":" ("+String.join(", ",gr.gaps)+")")
            +". Le moteur pickait "+pick+" au siège "+st.pickPos+".";
        updateAll();
    }
    /** Petite carte build/plan : titre court + texte 11sp. */
    View compactCard(String title,String body,int bg,int fg){
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8),dp(4),dp(8),dp(5));
        card.setBackground(chunky(bg,12,0xFF000000,2));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(3),0,dp(1));card.setLayoutParams(lp);
        TextView t=new TextView(this);
        t.setText(title.toUpperCase(Locale.ROOT));
        bsTitle(t,12,BS_YELLOW);card.addView(t);
        TextView b=new TextView(this);b.setText(body);
        bsText(b,11,fg);card.addView(b);
        return card;
    }
    /** Carte de reco façon jeu : rang, nom en gros, classe, raisons.
     *  Le premier pick est la carte dorée, lisible en un coup d'œil. */
    View recLine(Engine.Rec r,boolean pick,int rank){
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        boolean hero=pick&&rank==1;
        card.setPadding(dp(7),dp(4),dp(7),dp(4));
        card.setBackground(hero?grad(0xFFFFD94D,0xFFFFAA00,14,0xFF000000,3)
            :pick?grad(0xFF1D4FD7,BS_BLUE,14,0xFF000000,2)
            :grad(0xFFB30F16,BS_RED,14,0xFF000000,2));
        LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,-2);
        clp.setMargins(0,dp(2),0,dp(2));card.setLayoutParams(clp);
        TextView badge=new TextView(this);
        badge.setText(pick?String.valueOf(rank):"✕");
        badge.setGravity(Gravity.CENTER);
        bsTitle(badge,hero?17:14,hero?0xFF1A1200:Color.WHITE);
        badge.setBackground(chunky(hero?0xFFFFFFFF:BS_DARK,10,0xFF000000,2));
        card.addView(badge,new LinearLayout.LayoutParams(dp(hero?34:28),dp(hero?34:28)));
        LinearLayout col=new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(8),0,0,0);
        TextView name=new TextView(this);
        name.setText(r.b.name.toUpperCase(Locale.ROOT)
            +"  ·  "+Data.CLASS_FR[r.b.cls]);
        bsTitle(name,hero?18:15,hero?0xFF1A1200:Color.WHITE);
        if(hero)name.setShadowLayer(0,0,0,0);
        col.addView(name);
        if(!r.why.isEmpty()){
            TextView why=new TextView(this);
            why.setText(String.join(" ; ",r.why));
            bsText(why,hero?12:11,hero?0xFF3A2A00:0xFFE3F2FD);
            if(hero)why.setShadowLayer(0,0,0,0);
            col.addView(why);
        }
        card.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        return card;
    }
    String join(Set<String> s){return s.isEmpty()?"—":String.join(", ",s);}
    public void onDestroy(){
        if(reader!=null)reader.stop();
        if(bubble!=null)wm.removeView(bubble);
        if(panel!=null)wm.removeView(panel);
        super.onDestroy();
    }
}
