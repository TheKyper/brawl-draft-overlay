package fr.tristan.brawldraft;

import android.content.Context;
import android.graphics.*;
import java.io.*;
import java.net.*;
import java.util.*;

/**
 * Lecture des portraits et des pins de ban (v41, 28 déc. 2026).
 * V41 bans : Tristan a précisé que pendant la draft chaque brawler
 * pick ou ban est sans skin, les skins n'apparaissent qu'en
 * préparation (écrans exclus des tests). Les échecs bans v40
 * (19/24 sur ses 4 captures) venaient de la méthode, pas des skins :
 * template pin écrasé en carré alors que les pins ont des aspects
 * variés (Surge 1,38), fond du camp bleu/rouge présent dans le crop
 * mais absent du template sur fond sombre (Crow bleu, Nita rouge
 * gagnaient sur le fond), crops non carrés en pixels et grille trop
 * large qui surajustait. Correctifs : template letterboxé à aspect
 * conservé, fond du camp et signe interdit masqués dans le crop,
 * crops carrés en pixels centrés sur la taille réelle du pin.
 * Résultat mesuré : bans 24/24 sur ses 4 captures, picks 12/12
 * inchangés. Pack BRP4, l'ancien est retéléchargé automatiquement.
 *
 * Méthode calibrée sur les captures de Tristan (Bounty Hideout, Gem Grab
 * Double Swoosh x2, Hot Zone Ring of Fire) et sur des écrans de draft
 * extraits de vidéos publiques ranked (nouvelle interface, nov.-déc.
 * 2026). Points qui changeaient tout :
 * - Un pick n'est confirmé que par le tick de validation vert à côté du
 *   slot (dit par Tristan). L'icône seule peut être un pre-pick : elle
 *   ne compte ni pour la phase, ni pour le siège, ni pour les picks.
 * - Géométrie ancrée sur le panneau bleu (haut/bas détectés par la
 *   couleur, ligne verte de la phase de ban incluse) et interpolée
 *   selon le ratio d'écran : téléphone large de Tristan (2,22) d'un
 *   côté, vidéo 16:9 de l'autre. V59 : oui, le format téléphone
 *   change la géométrie (mesuré sur ses captures 2048x921 contre
 *   frames vidéo 1920x1080). Centres bans ennemis décalés de
 *   +0,02 en hauteur et +0,005..0,01 en largeur, tick allié coupé
 *   par sa zone (0,021 pour un seuil de 0,02), gate ban ennemi
 *   faussé par le panneau rouge vif en phase ban. Endpoints
 *   téléphone recalibrés, zones tick interpolées, présence ban
 *   ennemi par fraction non rouge du crop. Réplique : bans
 *   téléphone 18/24 -> 24/24, tick allié 0,021 -> 0,115, vidéo
 *   inchangée (t=0, fenêtre de recalage directionnelle seulement
 *   en format large, elle coûtait 8 bans en vidéo).
 * - Descripteurs 16x16 couleur + contours (poids 0,5), templates
 *   composés sur fond bleu (alliés) et rouge (ennemis) : les scores
 *   des bons picks montent nettement et les skins passent mieux.
 * - Score d'un slot = moyenne des 5 meilleurs crops d'une petite
 *   grille (picks), meilleur crop (bans). Le crop unique maximal
 *   surajustait et inventait des bans.
 * - Tous les brawlers du roster ont un template : Jae-Yong de l'API
 *   est normalisé en Jae-yong, et Rey, Ruby, Thunder Frogs, absents
 *   de Brawlify, viennent du wiki en secours.
 * Pack téléchargé séparément à la première utilisation, pas dans
 * l'APK de base (artwork Supercell, usage personnel non commercial).
 */
public class Portraits {
    static final int N=16;              // descripteur pick 16x16
    static final int PICK_DIM=N*N*7;    // RGB + contours + HSV (v50)
    static final int BAN_N=24;          // descripteur ban 24x24
    static final int BAN_DIM=BAN_N*BAN_N*4; // RGB + contours (v50)
    static final int PACK_MAGIC=0x42525035; // "BRP5", pack v50 (voir reading-v50)
    public static class Tpl{
        String name;
        List<float[]> pickBlue=new ArrayList<>(), pickRed=new ArrayList<>();
        float[] ban;
    }
    static List<Tpl> templates=null;
    public static String status="portraits not downloaded";
    public static String lastDiag="";

    static File file(Context c){return new File(c.getFilesDir(),"portraits.bin");}
    public static boolean installed(Context c){
        // V64 : templates embarques dans l'APK (comme Bulle Draft de
        // Maxime), plus d'etat pack absent/perime : le telechargement
        // BRP5 echouait sur connexion faible, la draft etait lue sans
        // portraits (video Tristan, Bounty Shooting Star : picks
        // lockes sans nom, siege alternant 1/2/4).
        try{String[] a=c.getAssets().list("tpl");
            if(a!=null&&a.length>=300)return true;}catch(Exception ignored){}
        try(DataInputStream d=new DataInputStream(new FileInputStream(file(c)))){
            return d.readInt()==PACK_MAGIC;
        }catch(Exception e){return false;}
    }
    static String slug(String n){return n.replaceAll("[^A-Za-z0-9]+","_")
        .replaceAll("^_+|_+$","");}
    static byte[] assetBytes(Context c,String path){
        try(InputStream in=c.getAssets().open(path)){
            ByteArrayOutputStream bos=new ByteArrayOutputStream();
            byte[] buf=new byte[16384];int n;
            while((n=in.read(buf))>0)bos.write(buf,0,n);
            return bos.toByteArray();
        }catch(Exception e){return null;}
    }
    /** V64 : descripteurs calcules au premier usage depuis les
     *  templates embarques (111 brawlers x img/full/pin, 80 px WebP),
     *  meme code makeTpl que le pack telecharge. Aucun reseau. */
    static boolean loadEmbedded(Context c){
        List<Tpl> out=new ArrayList<>();
        for(Data.B b:Data.ALL){
            String s=slug(b.name);
            Tpl t=makeTpl(b.name,assetBytes(c,"tpl/"+s+"__img.webp"),
                assetBytes(c,"tpl/"+s+"__full.webp"),
                assetBytes(c,"tpl/"+s+"__pin.webp"));
            if(t!=null)out.add(t);
        }
        if(out.size()<100)return false;
        templates=out;
        status="portraits: "+out.size()+" brawlers (embedded)";
        return true;
    }

    /** Secours wiki pour les brawlers absents de Brawlify (vérifié le
     *  28 déc. 2026 : Rey, Ruby, Thunder Frogs). Portrait, plein corps, pin. */
    static final String[][] WIKI_FALLBACK={
        {"Rey",
         "https://static.wikia.nocookie.net/brawlstars/images/4/47/Rey_Portrait.png/revision/latest?cb=20261105004209",
         "https://static.wikia.nocookie.net/brawlstars/images/1/17/Rey_Skin-Default.png/revision/latest?cb=20261105234025",
         "https://static.wikia.nocookie.net/brawlstars/images/3/34/Rey_Pin-Neutral.png/revision/latest?cb=20261104230136"},
        {"Ruby",
         "https://static.wikia.nocookie.net/brawlstars/images/3/31/Ruby_Portrait.png/revision/latest?cb=20261105004149",
         "https://static.wikia.nocookie.net/brawlstars/images/a/a9/Ruby_Skin-Default.png/revision/latest?cb=20261105232658",
         "https://static.wikia.nocookie.net/brawlstars/images/8/86/Ruby_Pin-Neutral.png/revision/latest?cb=20261104230507"},
        {"Thunder Frogs",
         "https://static.wikia.nocookie.net/brawlstars/images/2/29/Thunder_Frogs_Portrait.png/revision/latest?cb=20261105003946",
         "https://static.wikia.nocookie.net/brawlstars/images/a/ac/Thunder_Frogs_Skin-Default.png/revision/latest?cb=20261102161922",
         "https://static.wikia.nocookie.net/brawlstars/images/7/7f/Thunder_Frogs_Pin-Neutral.png/revision/latest?cb=20261104231200"},
    };
    static String normName(String s){
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
    }

    static volatile boolean downloading=false;
    static volatile long lastTry=0;
    /** V58 (retour Tristan) : le pack est indispensable à la lecture
     *  picks/bans, mais aucun bouton à presser. Téléchargement
     *  automatique dès l'ouverture de l'appli, au démarrage de
     *  l'overlay et à chaque lecture si le pack manque encore,
     *  réessai au plus une fois par minute si la connexion lâche. */
    public static void ensureAsync(Context c){
        if(templates!=null||installed(c))return;
        long now=System.currentTimeMillis();
        synchronized(Portraits.class){
            if(downloading||now-lastTry<60000)return;
            downloading=true;lastTry=now;
        }
        final Context app=c.getApplicationContext();
        new Thread(()->{
            try{download(app);}finally{downloading=false;}
        }).start();
    }

    /** Télécharge le pack (thread appelant = arrière-plan). Renvoie un message. */
    public static String download(Context c){
        try{
            Map<String,String> byNorm=new HashMap<>();
            for(Data.B b:Data.ALL)byNorm.put(normName(b.name),b.name);
            String json=fetch("https://api.brawlapi.com/v1/brawlers");
            Map<String,Object> root=Json.obj(Json.parse(json));
            List<Object> list=Json.arr(root.get("list"));
            Map<String,Tpl> out=new LinkedHashMap<>();
            for(Object o:list){
                Map<String,Object> b=Json.obj(o);
                String name=byNorm.get(normName(Json.str(b,"name","")));
                if(name==null||out.containsKey(name))continue;
                Tpl t=makeTpl(name,
                    fetchBytes(Json.str(b,"imageUrl","")),
                    fetchBytes(Json.str(b,"imageUrl2","")),
                    fetchBytes(Json.str(b,"imageUrl3","")));
                if(t!=null)out.put(name,t);
            }
            for(String[] w:WIKI_FALLBACK){
                if(out.containsKey(w[0]))continue;
                Tpl t=makeTpl(w[0],fetchBytes(w[1]),fetchBytes(w[2]),fetchBytes(w[3]));
                if(t!=null)out.put(w[0],t);
            }
            if(out.size()<50)return "portrait pack incomplete ("+out.size()+"), try again";
            DataOutputStream d=new DataOutputStream(new BufferedOutputStream(
                new FileOutputStream(file(c))));
            d.writeInt(PACK_MAGIC);
            d.writeInt(out.size());
            for(Tpl t:out.values()){
                d.writeUTF(t.name);
                writeVecs(d,t.pickBlue);writeVecs(d,t.pickRed);
                writeVec(d,t.ban);
            }
            d.close();
            templates=new ArrayList<>(out.values());
            status="portraits: "+out.size()+" brawlers";
            return status+" downloaded";
        }catch(Exception e){return "portraits failed: "+e.getMessage();}
    }
    static Tpl makeTpl(String name,byte[] img,byte[] full,byte[] pin){
        Tpl t=new Tpl();t.name=name;
        int[][] bgs={{0,90,230},{160,15,15}};
        // Alliés : variantes img + borderless + crops (grand portrait).
        addVariant(t.pickBlue,img,false,bgs[0]);
        addVariant(t.pickBlue,full,false,bgs[0]);
        addVariant(t.pickBlue,full,true,bgs[0]);
        // Ennemis (v50) : img seul. L'icône ennemie est exactement
        // l'art "borders" (fond rareté + bordure noire) ; les
        // variantes borderless faisaient gagner de mauvais brawlers
        // (mesuré picks 55 -> 58/66 à elles seules, reading-v50).
        addVariant(t.pickRed,img,false,bgs[1]);
        if(t.pickRed.isEmpty())addVariant(t.pickRed,full,false,bgs[1]);
        t.ban=descriptorBan(pin);
        return t.pickBlue.isEmpty()?null:t;
    }
    static void writeVecs(DataOutputStream d,List<float[]> vs)throws IOException{
        d.writeInt(vs.size());
        for(float[] v:vs)writeVec(d,v);
    }
    static void writeVec(DataOutputStream d,float[] v)throws IOException{
        d.writeBoolean(v!=null);
        if(v!=null){d.writeInt(v.length);for(float f:v)d.writeFloat(f);}
    }
    static float[] readVec(DataInputStream d)throws IOException{
        if(!d.readBoolean())return null;
        float[] v=new float[d.readInt()];
        for(int i=0;i<v.length;i++)v[i]=d.readFloat();
        return v;
    }
    static List<float[]> readVecs(DataInputStream d)throws IOException{
        int n=d.readInt();List<float[]> out=new ArrayList<>();
        for(int i=0;i<n;i++){float[] v=readVec(d);if(v!=null)out.add(v);}
        return out;
    }
    static void addVariant(List<float[]> dst,byte[] png,boolean crops,int[] bg){
        if(png==null||png.length==0)return;
        Bitmap b=BitmapFactory.decodeByteArray(png,0,png.length);
        if(b==null)return;
        int w=b.getWidth(),h=b.getHeight();
        if(!crops){
            float[] v=descriptor(b,0,0,w,h,bg);
            if(v!=null)dst.add(v);
            return;
        }
        float[] v1=descriptor(b,0,0,w,Math.max(8,(int)(h*0.55f)),bg);
        if(v1!=null)dst.add(v1);
        int side=Math.min(w,(int)(h*0.62f));
        float[] v2=descriptor(b,(w-side)/2,0,side,side,bg);
        if(v2!=null)dst.add(v2);
    }
    public static boolean load(Context c){
        if(templates!=null)return true;
        if(loadEmbedded(c))return true; // v64 : embarque d'abord
        if(!installed(c))return false;
        try{
            DataInputStream d=new DataInputStream(new BufferedInputStream(
                new FileInputStream(file(c))));
            if(d.readInt()!=PACK_MAGIC)return false;
            int n=d.readInt();List<Tpl> out=new ArrayList<>();
            for(int i=0;i<n;i++){Tpl t=new Tpl();t.name=d.readUTF();
                t.pickBlue=readVecs(d);t.pickRed=readVecs(d);t.ban=readVec(d);
                out.add(t);}
            d.close();templates=out;
            status="portraits: "+n+" brawlers";
            return true;
        }catch(Exception e){return false;}
    }
    static String fetch(String url)throws IOException{
        return new String(fetchBytes(url),"UTF-8");
    }
    static byte[] fetchBytes(String url)throws IOException{
        if(url==null||url.isEmpty())return null;
        HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();
        conn.setConnectTimeout(15000);conn.setReadTimeout(30000);
        conn.setRequestProperty("User-Agent","BrawlDraftOverlay/12");
        InputStream in=conn.getInputStream();
        ByteArrayOutputStream bos=new ByteArrayOutputStream();
        byte[] buf=new byte[16384];int n;
        while((n=in.read(buf))>0)bos.write(buf,0,n);
        in.close();conn.disconnect();
        return bos.toByteArray();
    }
    /** Descripteur pick : 16x16 couleur composée sur fond du camp +
     *  contours (poids 0,5), chaque canal centré et normalisé. */
    static float[] descriptor(Bitmap src,int x,int y,int w,int h,int[] bg){
        if(w<=0||h<=0||x<0||y<0||x+w>src.getWidth()||y+h>src.getHeight())return null;
        Bitmap crop=Bitmap.createBitmap(src,x,y,w,h);
        Bitmap small=Bitmap.createScaledBitmap(crop,N,N,true);
        double[][] v=new double[N][N*3];
        double[] gray=new double[N*N];
        for(int j=0;j<N;j++)for(int i=0;i<N;i++){
            int px=small.getPixel(i,j);
            float a=Color.alpha(px)/255f;
            double r=Color.red(px)*a+bg[0]*(1-a);
            double g=Color.green(px)*a+bg[1]*(1-a);
            double b=Color.blue(px)*a+bg[2]*(1-a);
            v[j][i*3]=r;v[j][i*3+1]=g;v[j][i*3+2]=b;
            gray[j*N+i]=(r+g+b)/3;
        }
        double[] col=new double[N*N*3];
        for(int j=0;j<N;j++)System.arraycopy(v[j],0,col,j*N*3,N*3);
        double[] edge=new double[N*N];
        for(int j=0;j<N;j++)for(int i=0;i<N;i++){
            double gx=i>0?Math.abs(gray[j*N+i]-gray[j*N+i-1]):0;
            double gy=j>0?Math.abs(gray[j*N+i]-gray[(j-1)*N+i]):0;
            edge[j*N+i]=gx+gy;
        }
        // V50 : canal HSV (cos,sin)*sat*sqrt(val), val ; poids 0,5.
        // Robuste aux changements de luminosité/compression vidéo.
        double[] hsv=new double[N*N*3];
        for(int j=0;j<N;j++)for(int i=0;i<N;i++){
            double r=v[j][i*3]/255,g=v[j][i*3+1]/255,b=v[j][i*3+2]/255;
            double mx=Math.max(r,Math.max(g,b)),mn=Math.min(r,Math.min(g,b));
            double d=mx-mn,hue=0;
            if(d>1e-6){
                if(mx==r)hue=((g-b)/d)%6;else if(mx==g)hue=(b-r)/d+2;
                else hue=(r-g)/d+4;
                hue*=Math.PI/3;
            }
            double sat=mx>0?d/mx:0,hw=sat*Math.sqrt(mx);
            int k=(j*N+i)*3;
            hsv[k]=Math.cos(hue)*hw;hsv[k+1]=Math.sin(hue)*hw;hsv[k+2]=mx;
        }
        centerNorm(col);centerNorm(edge);centerNorm(hsv);
        float[] out=new float[PICK_DIM];
        for(int i=0;i<col.length;i++)out[i]=(float)col[i];
        for(int i=0;i<edge.length;i++)out[col.length+i]=(float)(0.5*edge[i]);
        for(int i=0;i<hsv.length;i++)out[col.length+edge.length+i]=(float)(0.5*hsv[i]);
        double norm=0;for(float f:out)norm+=f*f;
        norm=Math.sqrt(norm);
        if(norm<1e-6)return null;
        for(int i=0;i<out.length;i++)out[i]/=norm;
        return out;
    }
    static void centerNorm(double[] v){
        double mean=0;for(double d:v)mean+=d;
        mean/=v.length;double norm=0;
        for(int i=0;i<v.length;i++){v[i]-=mean;norm+=v[i]*v[i];}
        norm=Math.sqrt(norm);
        if(norm<1e-6)return;
        for(int i=0;i<v.length;i++)v[i]/=norm;
    }
    /** Descripteur ban : pin 16x16 sur fond sombre, coin bas-droit
     *  masqué (le signe interdit rouge y est posé dans le jeu).
     *  Template recadré sur sa boîte alpha : les pins du wiki ont
     *  des marges qui faussaient la comparaison. */
    static float[] descriptorBan(byte[] png){
        if(png==null||png.length==0)return null;
        Bitmap b=BitmapFactory.decodeByteArray(png,0,png.length);
        if(b==null)return null;
        int minX=b.getWidth(),minY=b.getHeight(),maxX=-1,maxY=-1;
        for(int j=0;j<b.getHeight();j++)for(int i=0;i<b.getWidth();i++){
            if(Color.alpha(b.getPixel(i,j))>128){
                if(i<minX)minX=i;if(i>maxX)maxX=i;
                if(j<minY)minY=j;if(j>maxY)maxY=j;
            }
        }
        if(maxX<0)return null;
        // V41 : aspect conservé (letterbox sur fond sombre), pas
        // d'écrasement en carré. Le jeu affiche le pin à son aspect
        // réel dans un cadre carré ; le template doit faire pareil.
        Bitmap pin=Bitmap.createBitmap(b,minX,minY,maxX-minX+1,maxY-minY+1);
        float scale=(float)BAN_N/Math.max(pin.getWidth(),pin.getHeight());
        int nw=Math.max(1,Math.round(pin.getWidth()*scale));
        int nh=Math.max(1,Math.round(pin.getHeight()*scale));
        Bitmap small=Bitmap.createScaledBitmap(pin,nw,nh,true);
        Bitmap canvas=Bitmap.createBitmap(BAN_N,BAN_N,Bitmap.Config.ARGB_8888);
        Canvas cv=new Canvas(canvas);
        cv.drawColor(Color.rgb(30,30,40));
        cv.drawBitmap(small,(BAN_N-nw)/2f,(BAN_N-nh)/2f,null);
        return descriptorBan(canvas,0,0,BAN_N,BAN_N,null);
    }
    static float[] descriptorBan(Bitmap src,int x,int y,int w,int h,Boolean ally){
        if(w<=0||h<=0||x<0||y<0||x+w>src.getWidth()||y+h>src.getHeight())return null;
        Bitmap crop=Bitmap.createBitmap(src,x,y,w,h);
        Bitmap small=Bitmap.createScaledBitmap(crop,BAN_N,BAN_N,true);
        double[] v=new double[BAN_DIM];
        int mask=(int)(BAN_N*0.69);
        for(int j=0;j<BAN_N;j++)for(int i=0;i<BAN_N;i++){
            int px=small.getPixel(i,j);int k=(j*BAN_N+i)*3;
            float a=Color.alpha(px)/255f;
            double r=Color.red(px)*a+30*(1-a);
            double g=Color.green(px)*a+30*(1-a);
            double bl=Color.blue(px)*a+40*(1-a);
            // V41 : masquer le fond du camp et le signe interdit rouge
            // vers le fond sombre du template. Sans ça, le fond bleu
            // allié faisait gagner Crow et le fond rouge ennemi Nita.
            boolean campBg=ally==null?false:ally?(bl>110&&bl>r+45&&g<170)
                                :(r>55&&r>g+30&&r>bl+30&&r<190);
            boolean slash=ally!=null&&r>150&&g<100&&bl<100;
            if(campBg||slash){r=30;g=30;bl=40;}
            v[k]=r;v[k+1]=g;v[k+2]=bl;
            if(j>=mask&&i>=mask){v[k]=30;v[k+1]=30;v[k+2]=40;}
        }
        // V50 : contours poids 0,5 (bans 261 -> 262/288 réplique,
        // et 264 avec la grille élargie ci-dessous).
        double[] edge=new double[BAN_N*BAN_N];
        for(int j=0;j<BAN_N;j++)for(int i=0;i<BAN_N;i++){
            int k=(j*BAN_N+i)*3;
            double gr=(v[k]+v[k+1]+v[k+2])/3;
            double gx=0,gy=0;
            if(i>0){int k2=k-3;gx=Math.abs(gr-(v[k2]+v[k2+1]+v[k2+2])/3);}
            if(j>0){int k2=k-BAN_N*3;gy=Math.abs(gr-(v[k2]+v[k2+1]+v[k2+2])/3);}
            edge[j*BAN_N+i]=gx+gy;
        }
        centerNorm(v);centerNorm(edge);
        float[] out=new float[BAN_DIM];
        for(int i=0;i<v.length;i++)out[i]=(float)v[i];
        for(int i=0;i<edge.length;i++)out[v.length+i]=(float)(0.5*edge[i]);
        double norm=0;for(float f:out)norm+=f*f;
        norm=Math.sqrt(norm);
        if(norm<1e-6)return null;
        for(int i=0;i<out.length;i++)out[i]/=norm;
        return out;
    }
    static class Cand{String name;double score;}
    static class CropSet{List<float[]> descs=new ArrayList<>();List<Float> pens=new ArrayList<>();}
    /** Candidats d'un slot, tous les brawlers triés (l'attribution
     *  jointe prend le top 8). Score crop pénalisé par la distance
     *  au centre attendu (prior géométrique v50 : le max brut sur
     *  une grande grille surajuste les crops décalés). Bans :
     *  meilleur crop pénalisé. Picks : moyenne des 3 meilleurs. */
    static List<Cand> matchSlot(CropSet crops,boolean ban,boolean ally){
        int nt=templates.size(),nc=crops.descs.size();
        List<Cand> out=new ArrayList<>();
        for(int t=0;t<nt;t++){
            Tpl tpl=templates.get(t);
            float[] scores=new float[nc];
            for(int ci=0;ci<nc;ci++){
                float[] slot=crops.descs.get(ci);
                double best=-2;
                if(ban){
                    if(tpl.ban==null)continue;
                    best=dot(slot,tpl.ban);
                }else{
                    for(float[] v:(ally?tpl.pickBlue:tpl.pickRed)){
                        double sc=dot(slot,v);
                        if(sc>best)best=sc;
                    }
                }
                scores[ci]=(float)(best-crops.pens.get(ci));
            }
            Arrays.sort(scores);
            double agg;
            if(ban)agg=scores[nc-1];
            else{
                int k=Math.min(3,nc);double sum=0;
                for(int i=0;i<k;i++)sum+=scores[nc-1-i];
                agg=sum/k;
            }
            if(agg<=-1.5)continue;
            Cand cd=new Cand();cd.name=tpl.name;cd.score=agg;
            out.add(cd);
        }
        Collections.sort(out,(a,b)->Double.compare(b.score,a.score));
        return out;
    }
    static double dot(float[] a,float[] b){
        double s=0;int n=Math.min(a.length,b.length);
        for(int i=0;i<n;i++)s+=a[i]*b[i];
        return s;
    }
    /** Crops d'un slot avec pénalité de prior : pen = lam *
     *  (|dx-penCx| + |dy/dyPenScale-penCy|) / penScale, crops de
     *  pénalité > penMax écartés (coût borné, perte mesurée nulle
     *  picks, -1/288 bans). Bans : dyPenScale=aspect (dy en unités
     *  de largeur), penCy=0,0025 (biais mesuré du centre du pin
     *  par rapport au signe interdit), lam=0,06, penScale=0,01.
     *  Picks : dyPenScale=1, penCy=0, lam=0,03, penScale=0,02. */
    static CropSet crops(Bitmap bmp,float cx,float cy,float[] ws,float[] hs,
            float[] dxs,float[] dys,boolean ban,int[] bg,boolean ally,
            float lam,float penCx,float penCy,float penScale,float penMax,
            float dyPenScale){
        CropSet out=new CropSet();
        int W=bmp.getWidth(),H=bmp.getHeight();
        for(float dx:dxs)for(float dy:dys)for(float w:ws)for(float h:hs){
            float pen=lam*(Math.abs(dx-penCx)
                +Math.abs(dy/dyPenScale-penCy))/penScale;
            if(pen>penMax)continue;
            int x=(int)((cx+dx-w/2)*W),y=(int)((cy+dy-h/2)*H);
            int cw=Math.max(8,(int)(w*W)),ch=Math.max(8,(int)(h*H));
            x=Math.min(Math.max(0,x),W-cw);y=Math.min(Math.max(0,y),H-ch);
            float[] v=ban?descriptorBan(bmp,x,y,cw,ch,ally)
                         :descriptor(bmp,x,y,cw,ch,bg);
            if(v!=null){out.descs.add(v);out.pens.add(pen);}
        }
        return out;
    }
    /** Fraction de pixels d'une couleur dans une zone normalisée.
     *  kind : 0 bleu allié, 1 rouge ennemi, 2 vert du tick. */
    static double colorFrac(Bitmap bmp,float x0,float y0,float x1,float y1,int kind){
        int W=bmp.getWidth(),H=bmp.getHeight();
        int ax=Math.max(0,(int)(x0*W)),ay=Math.max(0,(int)(y0*H));
        int bx=Math.min(W,(int)(x1*W)),by=Math.min(H,(int)(y1*H));
        if(bx<=ax||by<=ay)return 0;
        int step=Math.max(1,(bx-ax)/64);
        int hit=0,total=0;
        for(int j=ay;j<by;j+=step)for(int i=ax;i<bx;i+=step){
            int px=bmp.getPixel(i,j);
            int r=Color.red(px),g=Color.green(px),b=Color.blue(px);
            boolean ok=kind==0?(b>130&&b>r+50)
                :kind==1?(r>60&&r>g+30&&r>b+30)
                :kind==3?(r>200&&r>g+60) // v54 : panneau rouge ennemi r=158, signe interdit r~234
                :(g>110&&g>r+40&&g>b+30);
            if(ok)hit++;
            total++;
        }
        return total==0?0:(double)hit/total;
    }
    /** Haut et bas du panneau allié : lignes où le bleu (ou le vert
     *  de la ligne de ban) domine la colonne de gauche. Null si
     *  l'écran ne ressemble pas à une draft. */
    static float[] panelAnchors(Bitmap bmp){
        int W=bmp.getWidth(),H=bmp.getHeight();
        int xlim=(int)(W*0.36);
        float top=-1,bottom=-1;
        for(int j=(int)(H*0.04);j<H*0.82;j+=2){
            int hit=0,total=0;
            for(int i=0;i<xlim;i+=4){
                int px=bmp.getPixel(i,j);
                int r=Color.red(px),g=Color.green(px),b=Color.blue(px);
                if((b>130&&b>r+50)||(g>150&&g>r+50&&g>b+20))hit++;
                total++;
            }
            if(total>0&&(double)hit/total>0.28){
                if(top<0)top=(float)j/H;
                bottom=(float)j/H;
            }
        }
        if(top<0||bottom-top<0.25f||bottom>0.80f)return null;
        return new float[]{top,bottom};
    }
    static float lerp(float a,float b,float t){return a+(b-a)*t;}
    /**
     * Complète une détection OCR avec les portraits, les pins de ban
     * et les ticks verts. allies/enemies = picks lockés seulement,
     * preAllies/preEnemies = pré-picks sans tick.
     */
    public static void supplement(Context c,Bitmap bmp,Matcher.Detected det){
        long t0=System.currentTimeMillis();
        lastDiag="";
        if(bmp==null)return;
        float[] anchors=panelAnchors(bmp);
        float top=anchors!=null?anchors[0]:0.115f;
        float bottom=anchors!=null?anchors[1]:0.678f;
        float rowH=(bottom-top)/3f;
        float[] allyY=new float[3];
        for(int i=0;i<3;i++)allyY[i]=top+rowH*(i+0.5f);
        float aspect=(float)bmp.getWidth()/bmp.getHeight();
        float t=Math.max(0f,Math.min(1f,(aspect-1.78f)/0.44f));
        float eneY=bottom+lerp(0.134f,0.152f,t);
        float[] eneX={lerp(0.065f,0.100f,t),lerp(0.15f,0.183f,t),lerp(0.235f,0.265f,t)}; // v59 centres mesurés téléphone
        float allyBanX=lerp(0.282f,0.312f,t); // v59
        float allyPortraitX=lerp(0.055f,0.082f,t);
        float eneBanDy=lerp(0.08f,0.095f,t); // v59 : centre ban ennemi téléphone 0,925, pas 0,945
        // États des slots : tick vert d'abord, portrait visible ensuite.
        det.filledKnown=true;
        int[] allyState=new int[3],eneState=new int[3]; // 0 vide, 1 pré-pick, 2 locké
        for(int i=0;i<3;i++){
            // V59 : sur téléphone le tick allié est plus à droite
            // (centre allyBanX+0,024 mesuré), l'ancienne zone le
            // coupait (0,021 pour un seuil de 0,02). Zone interpolée,
            // bord droit téléphone 0,344, avant la grille (~0,345).
            double tick=colorFrac(bmp,allyBanX+lerp(-0.035f,-0.02f,t),allyY[i]+0.03f,
                allyBanX+lerp(0.013f,0.032f,t),allyY[i]+0.105f,2);
            double blue=colorFrac(bmp,0.01f,allyY[i]-rowH*0.42f,
                0.13f,allyY[i]+rowH*0.42f,0);
            allyState[i]=(tick>0.02&&tick<0.25)?2:(tick>=0.25?0:(blue<0.38?1:0));
            det.allyLocked[i]=allyState[i]==2;
            det.allyFilled[i]=allyState[i]>0;
        }
        for(int i=0;i<3;i++){
            // V43 : zone du tick ennemi resserrée (x+0,02..0,065,
            // y+0,02..0,055) : l'ancienne descendait sur le pin de
            // ban, un pin aux cheveux verts (Angelo) faisait un
            // faux tick sur slot vide. Séparation nette mesurée
            // sur 15 écrans anglais et les captures de Tristan.
            // V59 : tick ennemi téléphone plus bas (centre
            // eneY+0,059 mesuré contre +0,043 en vidéo).
            double tick=colorFrac(bmp,eneX[i]+0.02f,eneY+lerp(0.02f,0.035f,t),
                eneX[i]+0.065f,eneY+lerp(0.055f,0.075f,t),2);
            double red=colorFrac(bmp,eneX[i]-0.032f,eneY-0.07f,
                eneX[i]+0.032f,eneY+0.07f,1);
            eneState[i]=(tick>0.008&&tick<0.25)?2:(red<0.45?1:0);
            det.enemyLocked[i]=eneState[i]==2;
            det.enemyFilled[i]=eneState[i]>0;
        }
        if(!load(c)){ensureAsync(c);
            lastDiag="portraits unavailable";return;}
        StringBuilder diag=new StringBuilder();
        // V50 (reading-v50, mesuré sur 48 écrans vidéo étiquetés,
        // réplique Python de ce code) : grille bans élargie
        // offsets -0,0125..0,01 pas 0,0025, tailles 0,034..0,046
        // pas 0,002, prior de centre (voir crops()) ; grille picks
        // élargie + prior ; attribution jointe bans+picks.
        // Réplique : bans 254 -> 264/288, picks 55 -> 63/66
        // (64/66 en attribution jointe, pré-picks doublons permis).
        float[] banOff=new float[10];
        for(int i=0;i<10;i++)banOff[i]=-0.0125f+0.0025f*i;
        float[] banDy=new float[banOff.length];
        for(int i=0;i<banOff.length;i++)banDy[i]=banOff[i]*aspect;
        float[] banWs={0.034f,0.036f,0.038f,0.040f,0.042f,0.044f,0.046f};
        float[] banHs=new float[banWs.length];
        for(int i=0;i<banWs.length;i++)banHs[i]=banWs[i]*aspect;
        List<float[]> slash=slashBlobs(bmp);
        boolean[] banPresent=new boolean[6];
        // Slots calculés en parallèle (4 threads) : les grilles
        // élargies coûtent ~1,5x les produits scalaires v44.
        List<List<Cand>> banCands=parallelSlots(6,i->{
            if(i<3){
                float[] bc=refineBan(allyBanX,allyY[i]-0.02f,slash,aspect);
                banPresent[i]=colorFrac(bmp,allyBanX-0.016f,allyY[i]-0.06f,
                    allyBanX+0.016f,allyY[i]+0.02f,3)>=0.03;
                return matchSlot(crops(bmp,bc[0],bc[1],
                    banWs,banHs,banOff,banDy,true,null,true,
                    0.06f,0f,0.0025f,0.01f,0.09f,aspect),true,true);
            }
            float[] bc=refineBan(eneX[i-3]+0.004f,eneY+eneBanDy,slash,aspect);
            // V59 : gate signe interdit faussé sur téléphone, le
            // panneau rouge vif passe le seuil en phase ban (0,58
            // sans pin). Présence = fraction non rouge du crop :
            // pin présent 0,44..0,64 téléphone, 0,38+ vidéo, absent
            // 0,02..0,04. Seuil 0,15.
            banPresent[i]=nonRedFrac(bmp,eneX[i-3]+0.004f,eneY+eneBanDy)>0.15;
            return matchSlot(crops(bmp,bc[0],bc[1],
                banWs,banHs,banOff,banDy,true,null,false,
                0.06f,0f,0.0025f,0.01f,0.09f,aspect),true,false);
        });
        // Accumulation multi-frames des bans (max des scores par
        // slot/brawler sur la même draft) : mesuré sur 13 paires
        // d'écrans de même draft, max 74/78 contre 73 et 70/78 en
        // frame unique. Reset si mode/map change, >120 s, ou
        // occupation qui régresse (nouvelle draft même map).
        accumulateBans(det,banCands,banPresent,allyState,eneState);
        for(int i=0;i<6;i++)
            diag.append("ban").append(i<3?"A":"E").append(i%3+1).append(" ")
                .append(fmt(banCands.get(i))).append(" ; ");
        // Picks : grilles élargies + prior de centre.
        float[] allyDx=new float[9],eneDx=new float[9],pickDy=new float[5];
        for(int i=0;i<9;i++){allyDx[i]=-0.045f+0.01125f*i;eneDx[i]=-0.04f+0.01f*i;}
        for(int i=0;i<5;i++)pickDy[i]=-0.03f+0.015f*i;
        List<List<Cand>> pickCands=parallelSlots(6,i->{
            if(i<3){
                if(allyState[i]==0)return new ArrayList<>();
                return matchSlot(crops(bmp,allyPortraitX,allyY[i],
                    new float[]{0.065f,0.08f,0.095f,0.11f,0.125f},
                    new float[]{rowH*0.55f,rowH*0.7f,rowH*0.85f,rowH*1.0f},
                    allyDx,pickDy,false,new int[]{0,90,230},true,
                    0.03f,0f,0f,0.02f,0.06f,1f),false,true);
            }
            if(eneState[i-3]==0)return new ArrayList<>();
            return matchSlot(crops(bmp,eneX[i-3],eneY,
                new float[]{0.04f,0.05f,0.06f,0.07f,0.08f,0.09f},
                new float[]{0.09f,0.11f,0.13f,0.15f,0.17f},
                eneDx,pickDy,false,new int[]{160,15,15},false,
                0.03f,0f,0f,0.02f,0.06f,1f),false,false);
        });
        int[] pickState=new int[6];
        for(int i=0;i<3;i++){pickState[i]=allyState[i];pickState[3+i]=eneState[i];}
        for(int i=0;i<6;i++)if(pickState[i]>0)
            diag.append(i<3?"ally":"enemy").append(i%3+1)
                .append(pickState[i]==2?" locked ":" pre-pick ")
                .append(fmt(pickCands.get(i))).append(" ; ");
        jointAssign(det,banCands,banPresent,pickCands,pickState);
        det.allies.removeAll(det.bans);det.enemies.removeAll(det.bans);
        det.enemies.removeAll(det.allies);
        lastDiag=diag.toString();
    }
    interface SlotTask{List<Cand> run(int i);}
    static List<List<Cand>> parallelSlots(int n,SlotTask task){
        @SuppressWarnings("unchecked")
        List<Cand>[] out=new List[n];
        java.util.concurrent.atomic.AtomicInteger next=
            new java.util.concurrent.atomic.AtomicInteger();
        RuntimeException[] err=new RuntimeException[1];
        Thread[] th=new Thread[Math.min(4,n)];
        for(int t=0;t<th.length;t++){
            th[t]=new Thread(()->{
                int i;
                while((i=next.getAndIncrement())<n){
                    try{out[i]=task.run(i);}
                    catch(RuntimeException e){err[0]=e;return;}
                }
            });
            th[t].start();
        }
        for(Thread t:th)try{t.join();}catch(InterruptedException e){
            Thread.currentThread().interrupt();}
        if(err[0]!=null)throw err[0];
        return Arrays.asList(out);
    }
    // --- accumulation bans multi-frames ---
    static Map<String,Double>[] banAccum=null;
    static int accumSig=Integer.MIN_VALUE,accumFilled=-1;
    static long accumTime=0;
    @SuppressWarnings("unchecked")
    static void accumulateBans(Matcher.Detected det,List<List<Cand>> banCands,
            boolean[] banPresent,int[] allyState,int[] eneState){
        int sig=det.mode*100+det.map;
        int filled=0;
        for(int v:allyState)if(v>0)filled++;
        for(int v:eneState)if(v>0)filled++;
        long now=System.currentTimeMillis();
        if(banAccum==null||sig!=accumSig||now-accumTime>120000
                ||filled<accumFilled){
            banAccum=new Map[6];
            for(int i=0;i<6;i++)banAccum[i]=new HashMap<>();
            accumSig=sig;
        }
        accumTime=now;accumFilled=filled;
        for(int i=0;i<6;i++){
            if(!banPresent[i])continue;
            for(Cand cd:banCands.get(i)){
                Double old=banAccum[i].get(cd.name);
                if(old==null||cd.score>old)banAccum[i].put(cd.name,cd.score);
            }
            List<Cand> merged=new ArrayList<>();
            for(Map.Entry<String,Double> e:banAccum[i].entrySet()){
                Cand cd=new Cand();cd.name=e.getKey();cd.score=e.getValue();
                merged.add(cd);
            }
            Collections.sort(merged,(a,b)->Double.compare(b.score,a.score));
            banCands.set(i,merged);
        }
    }
    /** Attribution jointe bans+picks (v50) : maximise la somme des
     *  scores sous contraintes de draft : bans distincts par camp
     *  (même ban des deux côtés permis), picks distincts sauf
     *  pré-picks doublons entre eux, aucun pick = un ban. Seuil
     *  d'acceptation intégré comme option "non assigné" de valeur
     *  seuil : ban 0,42, pick locké 0,30, pré-pick 0,35. Top 8
     *  candidats par slot, backtracking avec élagage. */
    static void jointAssign(Matcher.Detected det,List<List<Cand>> banCands,
            boolean[] banPresent,List<List<Cand>> pickCands,int[] pickState){
        // slots : 0..5 bans, 6..11 picks ; -1 = absent
        List<Integer> slots=new ArrayList<>();
        for(int i=0;i<6;i++)if(banPresent[i])slots.add(i);
        for(int i=0;i<6;i++)if(pickState[i]>0)slots.add(6+i);
        int n=slots.size();
        List<List<Cand>> cand=new ArrayList<>();
        double[] thr=new double[n];
        for(int k=0;k<n;k++){
            int sl=slots.get(k);
            List<Cand> src=sl<6?banCands.get(sl):pickCands.get(sl-6);
            cand.add(src.subList(0,Math.min(8,src.size())));
            thr[k]=sl<6?0.42:(pickState[sl-6]==2?0.30:0.35);
        }
        Integer[] order=new Integer[n];
        for(int i=0;i<n;i++)order[i]=i;
        Arrays.sort(order,(a,b)->Double.compare(
            margin(cand.get(b)),margin(cand.get(a))));
        double[] suffix=new double[n+1];
        for(int t=n-1;t>=0;t--){
            double best=cand.get(order[t]).isEmpty()?thr[order[t]]
                :Math.max(thr[order[t]],cand.get(order[t]).get(0).score);
            suffix[t]=suffix[t+1]+best;
        }
        String[] chosen=new String[n];
        double[] bestTotal={-1e18};
        String[][] bestChosen=new String[1][];
        jointRec(0,0,slots,cand,thr,order,suffix,pickState,chosen,
            bestTotal,bestChosen);
        if(bestChosen[0]==null)return;
        for(int k=0;k<n;k++){
            String name=bestChosen[0][k];
            if(name==null)continue;
            int sl=slots.get(k);
            if(sl<6)det.bans.add(name);
            else{
                if(sl<9)det.allyBySlot[sl-6]=name;
                else det.enemyBySlot[sl-9]=name;
                if(pickState[sl-6]==2)
                    (sl<9?det.allies:det.enemies).add(name);
                else (sl<9?det.preAllies:det.preEnemies).add(name);
            }
        }
    }
    static void jointRec(int t,double total,List<Integer> slots,
            List<List<Cand>> cand,double[] thr,Integer[] order,
            double[] suffix,int[] pickState,String[] chosen,
            double[] bestTotal,String[][] bestChosen){
        if(total+suffix[t]<=bestTotal[0])return;
        if(t==slots.size()){
            bestTotal[0]=total;bestChosen[0]=chosen.clone();return;
        }
        int k=order[t],sl=slots.get(k);
        // option non assigné (valeur seuil)
        chosen[k]=null;
        jointRec(t+1,total+thr[k],slots,cand,thr,order,suffix,
            pickState,chosen,bestTotal,bestChosen);
        for(Cand cd:cand.get(k)){
            boolean ok=true;
            for(int t2=0;t2<t&&ok;t2++){
                int k2=order[t2],sl2=slots.get(k2);
                if(!cd.name.equals(chosen[k2]))continue;
                if(sl<6&&sl2<6)ok=(sl<3)!=(sl2<3); // bans : camps opposés ok
                else if(sl>=6&&sl2>=6)
                    ok=pickState[sl-6]==1&&pickState[sl2-6]==1;
                else ok=false; // pick = ban interdit
            }
            if(!ok)continue;
            chosen[k]=cd.name;
            jointRec(t+1,total+cd.score,slots,cand,thr,order,suffix,
                pickState,chosen,bestTotal,bestChosen);
            chosen[k]=null;
        }
    }
    /** Centres normalisés des signes interdits : blobs rouge vif
     *  (r>150, r>g+60, r>b+40) de taille compatible, x<0,42. */
    static List<float[]> slashBlobs(Bitmap bmp){
        int W=bmp.getWidth(),H=bmp.getHeight(),step=2;
        int gw=(int)(W*0.42)/step,gh=H/step;
        boolean[] mask=new boolean[gw*gh];
        for(int j=0;j<gh;j++)for(int i=0;i<gw;i++){
            int px=bmp.getPixel(i*step,j*step);
            int r=Color.red(px),g=Color.green(px),b=Color.blue(px);
            mask[j*gw+i]=r>150&&r>g+60&&r>b+40;
        }
        List<float[]> out=new ArrayList<>();
        int[] stack=new int[gw*gh];
        for(int s=0;s<mask.length;s++){
            if(!mask[s])continue;
            int sp=0;stack[sp++]=s;mask[s]=false;
            int minx=gw,maxx=0,miny=gh,maxy=0,area=0;long sx=0,sy=0;
            while(sp>0){
                int cur=stack[--sp],x=cur%gw,y=cur/gw;
                area++;sx+=x;sy+=y;
                if(x<minx)minx=x;if(x>maxx)maxx=x;
                if(y<miny)miny=y;if(y>maxy)maxy=y;
                for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                    int nx=x+dx,ny=y+dy;
                    if(nx<0||ny<0||nx>=gw||ny>=gh)continue;
                    int n=ny*gw+nx;
                    if(mask[n]){mask[n]=false;stack[sp++]=n;}
                }
            }
            float w=(maxx-minx+1)*(float)step/W,h=(maxy-miny+1)*(float)step/H;
            double frac=(double)area*step*step/((double)W*H);
            if(w>0.012f&&w<0.032f&&h>0.022f&&h<0.06f&&frac>0.00025)
                out.add(new float[]{(float)sx/area*step/W,(float)sy/area*step/H});
        }
        return out;
    }
    /** Fraction du crop ban qui n'est ni rouge vif ni rouge sombre
     *  (panneau ennemi) : présence réelle du pin (v59). */
    static double nonRedFrac(Bitmap bmp,float cx,float cy){
        int W=bmp.getWidth(),H=bmp.getHeight();
        float aspect=(float)W/H,w=0.038f,h=w*aspect;
        int ax=Math.max(0,(int)((cx-w/2)*W)),ay=Math.max(0,(int)((cy-h/2)*H));
        int bx=Math.min(W,(int)((cx+w/2)*W)),by=Math.min(H,(int)((cy+h/2)*H));
        if(bx<=ax||by<=ay)return 0;
        int hit=0,total=0;
        for(int j=ay;j<by;j+=2)for(int i=ax;i<bx;i+=2){
            int px=bmp.getPixel(i,j);
            int r=Color.red(px),g=Color.green(px),b=Color.blue(px);
            boolean bright=r>150&&g<100&&b<100;
            boolean dark=r<110&&g<60&&b<60;
            if(!bright&&!dark)hit++;
            total++;
        }
        return total==0?0:(double)hit/total;
    }
    static float[] refineBan(float cx,float cy,List<float[]> slash,float aspect){
        float[] best=null;double bd=1e9;
        for(float[] b:slash){
            double dx=b[0]-cx,dy=b[1]-cy;
            // V59 : en format large (téléphone) le signe interdit est
            // toujours en bas à droite du centre du pin (dx
            // +0,01..0,02, dy +0,02..0,03 mesurés) ; la fenêtre
            // symétrique attrapait un blob du pick ennemi au-dessus.
            // En vidéo la fenêtre directionnelle coûtait 8 bans
            // sur 288, on garde l'ancienne.
            boolean ok=aspect>2.0f
                ?(dx>=-0.005&&dx<=0.03&&dy>=0.0&&dy<=0.045)
                :(Math.abs(dx)<0.04&&Math.abs(dy)<0.07);
            if(ok&&Math.abs(dx)+Math.abs(dy)<bd){bd=Math.abs(dx)+Math.abs(dy);best=b;}
        }
        if(best==null)return new float[]{cx,cy};
        return new float[]{best[0]-0.012f,best[1]-0.022f};
    }
    static double margin(List<Cand> r){
        if(r.isEmpty())return 0;
        return r.size()>1?r.get(0).score-r.get(1).score:r.get(0).score;
    }
    static String fmt(List<Cand> r){
        if(r==null||r.isEmpty())return "?";
        return r.get(0).name+" "+String.format(Locale.ROOT,"%.2f/%.2f",
            r.get(0).score,margin(r));
    }
}
