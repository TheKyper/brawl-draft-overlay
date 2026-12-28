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
 *   côté, vidéo 16:9 de l'autre.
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
    static final int N=16;              // descripteur pick 16x16 couleur+contours
    static final int PICK_DIM=N*N*4;    // RGB + contours
    static final int BAN_N=24;          // descripteur ban 24x24 (v41, meilleur sur vidéos)
    static final int BAN_DIM=BAN_N*BAN_N*3; // RGB seul
    static final int PACK_MAGIC=0x42525034; // "BRP4", pack v41 (bans letterbox)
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
        try(DataInputStream d=new DataInputStream(new FileInputStream(file(c)))){
            return d.readInt()==PACK_MAGIC;
        }catch(Exception e){return false;}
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
        List<List<float[]>> dsts=Arrays.asList(t.pickBlue,t.pickRed);
        for(int k=0;k<2;k++){
            addVariant(dsts.get(k),img,false,bgs[k]);
            addVariant(dsts.get(k),full,false,bgs[k]);
            addVariant(dsts.get(k),full,true,bgs[k]);
        }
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
        centerNorm(col);centerNorm(edge);
        float[] out=new float[PICK_DIM];
        for(int i=0;i<col.length;i++)out[i]=(float)col[i];
        for(int i=0;i<edge.length;i++)out[col.length+i]=(float)(0.5*edge[i]);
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
        centerNorm(v);
        float[] out=new float[BAN_DIM];
        for(int i=0;i<v.length;i++)out[i]=(float)v[i];
        return out;
    }
    static class Cand{String name;double score;}
    /** Candidats d'un slot : descripteurs de crops comparés aux
     *  templates. Picks : moyenne des 5 meilleurs crops par brawler
     *  (stable). Bans : meilleur crop (le pin est petit, un seul
     *  cadrage est le bon). Renvoie le top 3, exclusions appliquées. */
    static List<Cand> matchSlot(List<float[]> crops,boolean ban,boolean ally,
            Set<String> exclude){
        int nt=templates.size(),nc=crops.size();
        float[][] perName=new float[nt][nc];
        for(int t=0;t<nt;t++)Arrays.fill(perName[t],-2f);
        for(int ci=0;ci<nc;ci++){
            float[] slot=crops.get(ci);
            for(int t=0;t<nt;t++){
                Tpl tpl=templates.get(t);
                double best=-2;
                if(ban){
                    if(tpl.ban==null)continue;
                    best=dot(slot,tpl.ban);
                }else{
                    for(float[] v:(ally?tpl.pickBlue:tpl.pickRed)){
                        double s=dot(slot,v);
                        if(s>best)best=s;
                    }
                }
                perName[t][ci]=(float)best;
            }
        }
        List<Cand> out=new ArrayList<>();
        for(int t=0;t<nt;t++){
            if(exclude.contains(templates.get(t).name))continue;
            float[] scores=perName[t].clone();
            Arrays.sort(scores);
            double agg;
            if(ban)agg=scores[nc-1];
            else{
                int k=Math.min(5,nc);double sum=0;
                for(int i=0;i<k;i++)sum+=scores[nc-1-i];
                agg=sum/k;
            }
            if(agg<=-1.5)continue;
            Cand cd=new Cand();cd.name=templates.get(t).name;cd.score=agg;
            out.add(cd);
        }
        Collections.sort(out,(a,b)->Double.compare(b.score,a.score));
        return out.size()>3?out.subList(0,3):out;
    }
    static double dot(float[] a,float[] b){
        double s=0;int n=Math.min(a.length,b.length);
        for(int i=0;i<n;i++)s+=a[i]*b[i];
        return s;
    }
    static List<float[]> crops(Bitmap bmp,float cx,float cy,float[] ws,float[] hs,
            float[] dxs,float[] dys,boolean ban,int[] bg,boolean ally){
        List<float[]> out=new ArrayList<>();
        int W=bmp.getWidth(),H=bmp.getHeight();
        for(float dx:dxs)for(float dy:dys)for(float w:ws)for(float h:hs){
            int x=(int)((cx+dx-w/2)*W),y=(int)((cy+dy-h/2)*H);
            int cw=Math.max(8,(int)(w*W)),ch=Math.max(8,(int)(h*H));
            float[] v=ban?descriptorBan(bmp,x,y,cw,ch,ally)
                         :descriptor(bmp,x,y,cw,ch,bg);
            if(v!=null)out.add(v);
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
        float[] eneX={lerp(0.065f,0.105f,t),lerp(0.15f,0.19f,t),lerp(0.235f,0.275f,t)};
        float allyBanX=lerp(0.282f,0.317f,t);
        float allyPortraitX=lerp(0.055f,0.082f,t);
        float eneBanDy=lerp(0.08f,0.115f,t);
        // États des slots : tick vert d'abord, portrait visible ensuite.
        det.filledKnown=true;
        int[] allyState=new int[3],eneState=new int[3]; // 0 vide, 1 pré-pick, 2 locké
        for(int i=0;i<3;i++){
            double tick=colorFrac(bmp,allyBanX-0.035f,allyY[i]+0.03f,
                allyBanX+0.013f,allyY[i]+0.105f,2); // v54 : +0,03 débordait sur la grille, faux tick siège vide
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
            double tick=colorFrac(bmp,eneX[i]+0.02f,eneY+0.02f,
                eneX[i]+0.065f,eneY+0.055f,2);
            double red=colorFrac(bmp,eneX[i]-0.032f,eneY-0.07f,
                eneX[i]+0.032f,eneY+0.07f,1);
            eneState[i]=(tick>0.008&&tick<0.25)?2:(red<0.45?1:0);
            det.enemyLocked[i]=eneState[i]==2;
            det.enemyFilled[i]=eneState[i]>0;
        }
        if(!load(c)){lastDiag="portrait pack missing or outdated, downloading";return;}
        StringBuilder diag=new StringBuilder();
        // V41 : crops bans carrés en pixels, taille réelle du pin
        // (~0,046 de la largeur), offsets égaux en pixels x/y.
        float[] banOff={-0.01f,-0.0075f,-0.005f,-0.0025f,0,0.0025f,0.005f,0.0075f,0.01f};
        float[] banDy=new float[banOff.length];
        for(int i=0;i<banOff.length;i++)banDy[i]=banOff[i]*aspect;
        // V44 : grille de tailles décalée vers le bas (0,036 remplace
        // 0,055, jamais le meilleur crop). Avec le recalage signe
        // interdit : 288/312 bans étiquetés, captures 24/24. Un prior
        // offset testé donnait 287/312 en cumul, écarté.
        float[] banWs={0.036f,0.038f,0.042f,0.046f,0.050f};
        float[] banHs=new float[banWs.length];
        for(int i=0;i<banWs.length;i++)banHs[i]=banWs[i]*aspect;
        // Bans d'abord, exclusion par camp (même ban des deux côtés possible).
        // V43 : recalage des centres de ban sur le signe interdit
        // rouge vif, détecté en composantes connexes. Le centre du
        // pin est décalé de (-0,012,-0,022) par rapport au centre du
        // signe. Mesuré : bans vidéo anciens + nouveaux écrans
        // anglais améliorés, captures de Tristan inchangées.
        List<float[]> slash=slashBlobs(bmp);
        Set<String> confidentBans=new HashSet<>();
        Set<String> allyBans=new HashSet<>();
        for(int i=0;i<3;i++){
            // V54 : gate signe interdit calculé avant le matching,
            // slot sans ban sauté (405 crops évités par slot vide).
            if(colorFrac(bmp,allyBanX-0.016f,allyY[i]-0.06f,allyBanX+0.016f,allyY[i]+0.02f,3)<0.03){
                diag.append("banA none ; ");continue;}
            float[] bc=refineBan(allyBanX,allyY[i]-0.02f,slash);
            List<Cand> r=matchSlot(crops(bmp,bc[0],bc[1],
                banWs,banHs,banOff,banDy,true,null,true),true,true,allyBans);
            diag.append("banA ").append(fmt(r)).append(" ; ");
            if(acceptBan(r)){det.bans.add(r.get(0).name);allyBans.add(r.get(0).name);
                if(margin(r)>=0.04)confidentBans.add(r.get(0).name);}
        }
        Set<String> eneBans=new HashSet<>();
        for(int i=0;i<3;i++){
            if(colorFrac(bmp,eneX[i]-0.012f,eneY+eneBanDy-0.04f,eneX[i]+0.02f,eneY+eneBanDy+0.04f,3)<0.03){
                diag.append("banE none ; ");continue;}
            float[] bc=refineBan(eneX[i]+0.004f,eneY+eneBanDy,slash);
            List<Cand> r=matchSlot(crops(bmp,bc[0],bc[1],
                banWs,banHs,banOff,banDy,true,null,false),true,false,eneBans);
            diag.append("banE ").append(fmt(r)).append(" ; ");
            if(acceptBan(r)){det.bans.add(r.get(0).name);eneBans.add(r.get(0).name);
                if(margin(r)>=0.04)confidentBans.add(r.get(0).name);}
        }
        // Picks : candidats par slot, attribution lockés d'abord par
        // marge décroissante, pré-picks ensuite. Un nom déjà attribué
        // fait passer au candidat suivant du slot.
        float[] pickDx={-0.03f,-0.015f,0,0.015f,0.03f};
        float[] pickDy={-0.02f,-0.01f,0,0.01f,0.02f};
        List<List<Cand>> allyCands=new ArrayList<>(),eneCands=new ArrayList<>();
        for(int i=0;i<3;i++){
            if(allyState[i]==0){allyCands.add(new ArrayList<>());continue;}
            allyCands.add(matchSlot(crops(bmp,allyPortraitX,allyY[i],
                new float[]{0.08f,0.095f,0.11f,0.125f},
                new float[]{rowH*0.62f,rowH*0.8f,rowH*0.98f},
                pickDx,pickDy,false,new int[]{0,90,230},true),
                false,true,confidentBans));
        }
        for(int i=0;i<3;i++){
            if(eneState[i]==0){eneCands.add(new ArrayList<>());continue;}
            eneCands.add(matchSlot(crops(bmp,eneX[i],eneY,
                new float[]{0.05f,0.06f,0.07f,0.08f},
                new float[]{0.11f,0.135f,0.16f},
                pickDx,pickDy,false,new int[]{160,15,15},false),
                false,false,confidentBans));
        }
        Set<String> used=new HashSet<>(confidentBans);
        assign(det,allyCands,allyState,true,used,diag);
        assign(det,eneCands,eneState,false,used,diag);
        det.allies.removeAll(det.bans);det.enemies.removeAll(det.bans);
        det.enemies.removeAll(det.allies);
        diag.append("portraits ").append((System.currentTimeMillis()-t0)/1000).append(" s");
        lastDiag=diag.toString();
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
    static float[] refineBan(float cx,float cy,List<float[]> slash){
        float[] best=null;double bd=1e9;
        for(float[] b:slash){
            double dx=Math.abs(b[0]-cx),dy=Math.abs(b[1]-cy);
            if(dx<0.04&&dy<0.07&&dx+dy<bd){bd=dx+dy;best=b;}
        }
        if(best==null)return new float[]{cx,cy};
        return new float[]{best[0]-0.012f,best[1]-0.022f};
    }
    static boolean acceptBan(List<Cand> r){
        return !r.isEmpty()&&r.get(0).score>=0.42&&margin(r)>=0.02;
    }
    static double margin(List<Cand> r){
        if(r.isEmpty())return 0;
        return r.size()>1?r.get(0).score-r.get(1).score:r.get(0).score;
    }
    static void assign(Matcher.Detected det,List<List<Cand>> cands,int[] state,
            boolean ally,Set<String> used,StringBuilder diag){
        Integer[] order={0,1,2};
        Arrays.sort(order,(a,b)->{
            if(state[a]!=state[b])return Integer.compare(state[b],state[a]);
            return Double.compare(margin(cands.get(b)),margin(cands.get(a)));
        });
        for(int i:order){
            if(state[i]==0)continue;
            diag.append(ally?"ally":"enemy").append(i+1)
                .append(state[i]==2?" locked ":" pre-pick ")
                .append(fmt(cands.get(i))).append(" ; ");
            for(Cand cd:cands.get(i)){
                if(used.contains(cd.name))continue;
                double minScore=state[i]==2?0.30:0.35;
                if(cd.score<minScore)break;
                used.add(cd.name);
                if(state[i]==2)(ally?det.allies:det.enemies).add(cd.name);
                else (ally?det.preAllies:det.preEnemies).add(cd.name);
                break;
            }
        }
    }
    static String fmt(List<Cand> r){
        if(r==null||r.isEmpty())return "?";
        return r.get(0).name+" "+String.format(Locale.ROOT,"%.2f/%.2f",
            r.get(0).score,margin(r));
    }
}
