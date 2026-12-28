package fr.tristan.brawldraft;

import android.content.Context;
import android.graphics.*;
import android.hardware.display.*;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import com.googlecode.tesseract.android.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;

/**
 * Capture d'écran standard (MediaProjection) + OCR Tesseract embarqué.
 * Aucune lecture mémoire du jeu. Le VirtualDisplay reste vivant pour
 * capturer plusieurs fois avec une seule autorisation (Android 14+).
 */
public class ScreenReader {
    private final Context ctx;
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private TessBaseAPI tess;
    private int width,height,density;
    public String lastError="";
    public String lastDiag=""; // diagnostic visible du dernier scan collection

    public ScreenReader(Context c){ctx=c;}
    public boolean ready(){return projection!=null&&reader!=null;}
    /** V63 : resultat partiel des que mode/map et phase sont lus
     *  (petits crops), avant l'OCR complet et les portraits. En
     *  phase ban il reste quelques secondes : la proposition de
     *  bans doit s'afficher tout de suite, pas apres tout. */
    public interface PartialListener{void onPartial(Matcher.Detected d);}
    /** V63 : OCR et templates prechauffes au demarrage de l'overlay.
     *  La premiere lecture payait copie des donnees Tesseract,
     *  initialisation du moteur et chargement du pack portraits
     *  pendant la phase ban : rien n'arrivait a temps. */
    public void warmUp(){
        new Thread(()->{initTess();Portraits.load(ctx);}).start();
    }

    public void start(MediaProjection p){
        stop();
        projection=p;
        WindowManager wm=(WindowManager)ctx.getSystemService(Context.WINDOW_SERVICE);
        DisplayMetrics dm=new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        width=dm.widthPixels;height=dm.heightPixels;density=dm.densityDpi;
        reader=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,2);
        projection.registerCallback(new MediaProjection.Callback(){
            public void onStop(){stop();}
        },new Handler(ctx.getMainLooper()));
        display=projection.createVirtualDisplay("brawl-draft",width,height,density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,null);
    }
    public void stop(){
        if(display!=null){display.release();display=null;}
        if(reader!=null){reader.close();reader=null;}
        if(projection!=null){try{projection.stop();}catch(Exception ignored){}projection=null;}
    }

    /** Dernière frame en Bitmap, ou null si pas encore de frame. */
    public Bitmap grab(){
        if(reader==null)return null;
        Image img=null;
        try{
            img=reader.acquireLatestImage();
            if(img==null)return null;
            Image.Plane plane=img.getPlanes()[0];
            ByteBuffer buf=plane.getBuffer();
            int rowStride=plane.getRowStride(),pixelStride=plane.getPixelStride();
            int pad=(rowStride-pixelStride*width)/pixelStride;
            Bitmap bmp=Bitmap.createBitmap(width+pad,height,Bitmap.Config.ARGB_8888);
            bmp.copyPixelsFromBuffer(buf);
            return pad>0?Bitmap.createBitmap(bmp,0,0,width,height):bmp;
        }catch(Exception e){return null;}
        finally{if(img!=null)img.close();}
    }

    private boolean initTess(){
        if(tess!=null)return true;
        try{
            File dir=new File(ctx.getFilesDir(),"tessdata");
            if(!dir.exists())dir.mkdirs();
            File data=new File(dir,"eng.traineddata");
            long assetSize=-1;
            try(android.content.res.AssetFileDescriptor afd=
                    ctx.getAssets().openFd("tessdata/eng.traineddata")){
                assetSize=afd.getLength();
            }catch(Exception ignored){}
            if(!data.exists()||(assetSize>0&&data.length()!=assetSize)){
                InputStream in=ctx.getAssets().open("tessdata/eng.traineddata");
                OutputStream out=new FileOutputStream(data);
                byte[] buf=new byte[65536];int n;
                while((n=in.read(buf))>0)out.write(buf,0,n);
                in.close();out.close();
            }
            tess=new TessBaseAPI();
            if(!tess.init(ctx.getFilesDir().getAbsolutePath(),"eng")){
                tess=null;lastError="OCR engine not initialized";return false;}
            tess.setPageSegMode(11); // texte épars : noms éparpillés sur l'écran de draft
            tess.setVariable(TessBaseAPI.VAR_CHAR_WHITELIST,
                "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789&.-' ");
            return true;
        }catch(Exception e){tess=null;lastError="OCR: "+e.getMessage();return false;}
    }

    /**
     * Lecture draft (v34, retour Tristan : « Ça ne détecte pas » sur
     * Gem Grab Double Swoosh, mode/map en gros texte net en haut).
     * Cause : une seule passe full screen PSM 11 inversée + une passe
     * bandeau identique ; si Tesseract rate le bandeau coloré dans ces
     * deux passes, rien n'est détecté et aucun diagnostic n'était
     * montré. Maintenant passes en cascade jusqu'à lire le mode :
     * plein écran, bandeau zoomé x3 inversé, bandeau texte blanc
     * seuillé (blanc sur violet -> noir sur blanc franc), bandeau
     * PSM 6 non inversé, bandeau haut large PSM 12. lastDiag dit
     * quelle passe a lu quoi, affiché en cas d'échec.
     */
    public Matcher.Detected read(Bitmap bmp){return read(bmp,null);}
    public Matcher.Detected read(Bitmap bmp,PartialListener partial){
        long t0=System.currentTimeMillis();
        StringBuilder diag=new StringBuilder();
        int W0=bmp.getWidth(),H0=bmp.getHeight();
        // V53 (capture réelle Tristan, Hot Zone Open Business, phase
        // ban 9 s, « Ça détecte rien », panneau en READING) : la
        // lecture commençait par l'OCR plein écran PSM 11 sur toute
        // l'image, le plus lent, avant même le bandeau mode/map.
        // En phase ban il reste quelques secondes : rien n'arrivait
        // à temps. Maintenant crops rapides d'abord, bandeau
        // mode/map seuillé, haut-gauche (BAN A BRAWLER TURN) et
        // panneau gauche (badges de siège), quelques fois moins de
        // pixels. Si le mode est lu, on saute le plein écran, les
        // portraits donnent bans et picks. Sinon cascade complète
        // ci-dessous, inchangée, en secours.
        try{
            List<Matcher.Word> fw=new ArrayList<>();
            Bitmap banner0=Bitmap.createBitmap(bmp,(int)(W0*0.345f),0,
                (int)(W0*0.235f),(int)(H0*0.115f));
            Bitmap wt=whiteText(banner0);
            Bitmap big0=Bitmap.createScaledBitmap(wt,
                wt.getWidth()*2,wt.getHeight()*2,true);
            List<Matcher.Word> bw0=readWords(big0,6,false,false);
            if(bw0!=null)addShifted(fw,bw0,0.345f,0f,0.235f,0.115f);
            Bitmap tl=Bitmap.createBitmap(bmp,0,0,
                (int)(W0*0.36f),(int)(H0*0.13f));
            Bitmap tlw=whiteText(tl);
            Bitmap tlBig=Bitmap.createScaledBitmap(tlw,
                tlw.getWidth()*3/2,tlw.getHeight()*3/2,true);
            List<Matcher.Word> tw=readWords(tlBig,6,false,false);
            if(tw!=null)addShifted(fw,tw,0f,0f,0.36f,0.13f);
            // V63 (capture reelle Tristan, Bounty Layer Cake, phase
            // ban 6 s, aucune proposition) : la lecture attendait
            // l'OCR du grand panneau gauche puis les portraits
            // avant tout affichage. Etape rapide d'abord : bandeau,
            // haut-gauche et colonne des badges de siege seulement,
            // proposition de bans affichee immediatement. Le reste
            // (panneau gauche, portraits) complete ensuite.
            Bitmap seats=Bitmap.createBitmap(bmp,(int)(W0*0.26f),
                (int)(H0*0.10f),(int)(W0*0.11f),(int)(H0*0.65f));
            List<Matcher.Word> sw2=readWords(seats,11,false);
            if(sw2!=null)addShifted(fw,sw2,0.26f,0.10f,0.11f,0.65f);
            fw=dedupe(fw);
            Matcher.Detected quick=Matcher.detect(fw);
            if(quick.mode>=0&&partial!=null){
                try{partial.onPartial(quick.copy());}catch(Exception ignored){}
            }
            Bitmap left=Bitmap.createBitmap(bmp,0,(int)(H0*0.10f),
                (int)(W0*0.37f),(int)(H0*0.88f));
            // V63 : panneau gauche reduit a 70 %, les badges et
            // pseudos restent lisibles, l'OCR coute moitie moins.
            Bitmap leftSmall=Bitmap.createScaledBitmap(left,
                left.getWidth()*7/10,left.getHeight()*7/10,true);
            List<Matcher.Word> lw=readWords(leftSmall,11,false);
            if(lw!=null)addShifted(fw,lw,0f,0.10f,0.37f,0.88f);
            fw=dedupe(fw);
            Matcher.Detected fast=Matcher.detect(fw);
            diag.append("fast crops ").append(fw.size()).append(" words");
            if(fast.mode>=0){
                diag.append(" -> mode ").append(Data.MODES[fast.mode])
                    .append(", ").append((System.currentTimeMillis()-t0)/1000)
                    .append(" s");
                lastDiag=diag.toString();
                try{Portraits.supplement(ctx,bmp,fast);}catch(Exception ignored){}
                Matcher.finalizeSeats(fast);
                return fast;
            }
            diag.append(", mode not read, full cascade; ");
        }catch(Exception ignored){}
        List<Matcher.Word> w=readWords(bmp);
        if(w==null)return null;
        diag.append("full screen ").append(w.size()).append(" words");
        Matcher.Detected det=Matcher.detect(w);
        int W=bmp.getWidth(),H=bmp.getHeight();
        // Bandeau mode/map : x 0,345-0,58, y 0-0,115 sur capture réelle.
        Bitmap banner=null;
        try{banner=Bitmap.createBitmap(bmp,(int)(W*0.345f),0,
            (int)(W*0.235f),(int)(H*0.115f));}catch(Exception ignored){}
        if(det.mode<0&&banner!=null){
            Bitmap big=Bitmap.createScaledBitmap(banner,
                banner.getWidth()*3,banner.getHeight()*3,true);
            List<Matcher.Word> bw=readWords(big);
            if(bw!=null){addShifted(w,bw,0.345f,0f,0.235f,0.115f);
                diag.append(", banner x3 ").append(bw.size()).append(" words");
                w=dedupe(w);det=Matcher.detect(w);}
        }
        if(det.mode<0&&banner!=null){
            Bitmap wt=whiteText(banner);
            Bitmap big=Bitmap.createScaledBitmap(wt,
                wt.getWidth()*3,wt.getHeight()*3,true);
            List<Matcher.Word> bw=readWords(big,6,false,false);
            if(bw!=null){addShifted(w,bw,0.345f,0f,0.235f,0.115f);
                diag.append(", thresholded banner ").append(bw.size()).append(" words");
                w=dedupe(w);det=Matcher.detect(w);}
        }
        if(det.mode<0&&banner!=null){
            Bitmap big=Bitmap.createScaledBitmap(banner,
                banner.getWidth()*3,banner.getHeight()*3,true);
            List<Matcher.Word> bw=readWords(big,6,false,false);
            if(bw!=null){addShifted(w,bw,0.345f,0f,0.235f,0.115f);
                diag.append(", raw banner ").append(bw.size()).append(" words");
                w=dedupe(w);det=Matcher.detect(w);}
        }
        if(det.mode<0){
            try{
                Bitmap top=Bitmap.createBitmap(bmp,(int)(W*0.28f),0,
                    (int)(W*0.42f),(int)(H*0.14f));
                Bitmap big=Bitmap.createScaledBitmap(top,
                    top.getWidth()*2,top.getHeight()*2,true);
                List<Matcher.Word> bw=readWords(big,12,false);
                if(bw!=null){addShifted(w,bw,0.28f,0f,0.42f,0.14f);
                    diag.append(", wide top ").append(bw.size()).append(" words");
                    w=dedupe(w);det=Matcher.detect(w);}
            }catch(Exception ignored){}
        }
        diag.append(" -> mode ").append(det.mode>=0?Data.MODES[det.mode]:"not read")
            .append(", ").append((System.currentTimeMillis()-t0)/1000).append(" s");
        lastDiag=diag.toString();
        try{Portraits.supplement(ctx,bmp,det);}catch(Exception ignored){}
        Matcher.finalizeSeats(det);
        return det;
    }
    static void addShifted(List<Matcher.Word> dst,List<Matcher.Word> src,
            float ox,float oy,float sw,float sh){
        for(Matcher.Word word:src)
            dst.add(new Matcher.Word(word.text,ox+word.x*sw,oy+word.y*sh,
                word.w*sw,word.h*sh));
    }
    /** Texte blanc du bandeau -> noir sur blanc : luminance haute = texte. */
    static Bitmap whiteText(Bitmap src){
        int w=src.getWidth(),h=src.getHeight();
        int[] px=new int[w*h];
        src.getPixels(px,0,w,0,0,w,h);
        for(int i=0;i<px.length;i++){
            int r=Color.red(px[i]),g=Color.green(px[i]),b=Color.blue(px[i]);
            int lum=(r*30+g*59+b*11)/100;
            px[i]=lum>165?0xFF000000:0xFFFFFFFF;
        }
        Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        out.setPixels(px,0,w,0,0,w,h);
        return out;
    }
    /**
     * OCR collection (v17, retour Tristan : « Ça n'arrive pas a détecter
     * les brawlers quand je suis dans brawler in-game »). Diagnostic :
     * l'OCR full screen sur la grille colorée rate les noms, petits,
     * blancs, stylisés, posés sur des portraits. La passe x2 plein écran
     * de la v12 ne changeait rien au bruit. Nouvelle stratégie :
     * 1. passe full screen (rapide, suffit si l'écran est net) ;
     * 2. tuiles 3x2 avec recouvrement, chacune agrandie x2 : les noms
     *    deviennent gros et le portrait voisin sort du cadre ;
     * 3. si toujours moins de 3 brawlers reconnus : tuiles binarisées
     *    (texte noir sur fond blanc forcé) + passe full screen PSM 12.
     * lastDiag dit ce que chaque passe a lu, affiché dans le panneau.
     */
    public List<Matcher.Word> readWordsCollection(Bitmap bmp){
        if(bmp==null){lastDiag="no image captured";return null;}
        long t0=System.currentTimeMillis();
        StringBuilder diag=new StringBuilder();
        List<Matcher.Word> all=new ArrayList<>();
        List<Matcher.Word> full=readWords(bmp);
        if(full==null){lastDiag="OCR unavailable";return null;}
        all.addAll(full);
        diag.append("full screen ").append(full.size()).append(" words");
        int found=Matcher.detectCollection(all).size();
        // v19 (retour Tristan : 78/111 après avoir scrollé sur tous les
        // brawlers) : l'ancien seuil « tuiles seulement si moins de 3
        // reconnus » ne lançait presque jamais les tuiles, le plein écran
        // seul reconnaît ~7 cartes sur les ~12 visibles. On complète en
        // tuiles tant qu'on n'a pas ~11 noms, avec arrêt dès que c'est
        // atteint pour ne pas payer les passes restantes.
        if(found<11){
            List<Matcher.Word> tiles=readTiles(bmp,false,all);
            all.addAll(tiles);
            diag.append(", tiles ").append(tiles.size()).append(" words");
            found=Matcher.detectCollection(all).size();
        }
        if(found<11){
            List<Matcher.Word> bin=readTiles(bmp,true,all);
            all.addAll(bin);
            diag.append(", binarized tiles ").append(bin.size()).append(" words");
            found=Matcher.detectCollection(all).size();
        }
        if(found<3){
            List<Matcher.Word> psm12=readWords(bmp,12,false);
            if(psm12!=null){all.addAll(psm12);
                diag.append(", full screen PSM12 ").append(psm12.size()).append(" words");}
            found=Matcher.detectCollection(all).size();
        }
        List<Matcher.Word> dedup=dedupe(all);
        diag.append(" -> ").append(found).append(" brawler(s) recognized, ")
            .append((System.currentTimeMillis()-t0)/1000).append(" s");
        lastDiag=diag.toString();
        return dedup;
    }
    /** Tuiles 3 colonnes x 2 lignes, recouvrement 18%, agrandies x1,5
     *  (v19 : x2 doublait le temps OCR sans gain net sur les noms).
     *  Arrêt anticipé dès ~12 brawlers reconnus au total. */
    List<Matcher.Word> readTiles(Bitmap bmp,boolean binarize,
            List<Matcher.Word> already){
        List<Matcher.Word> out=new ArrayList<>();
        int W=bmp.getWidth(),H=bmp.getHeight();
        int cols=3,rows=2;
        int tw=W/cols,th=H/rows,ox=(int)(tw*0.18),oy=(int)(th*0.18);
        for(int r=0;r<rows;r++)for(int c=0;c<cols;c++){
            int x0=Math.max(0,c*tw-ox),y0=Math.max(0,r*th-oy);
            int x1=Math.min(W,(c+1)*tw+ox),y1=Math.min(H,(r+1)*th+oy);
            Bitmap tile=Bitmap.createBitmap(bmp,x0,y0,x1-x0,y1-y0);
            Bitmap big=Bitmap.createScaledBitmap(tile,(x1-x0)*3/2,(y1-y0)*3/2,true);
            List<Matcher.Word> ws=readWords(big,11,binarize);
            if(ws==null)continue;
            for(Matcher.Word w:ws){
                float fx=(x0+w.x*(x1-x0))/W, fy=(y0+w.y*(y1-y0))/H;
                out.add(new Matcher.Word(w.text,fx,fy,
                    w.w*(x1-x0)/W,w.h*(y1-y0)/H));
            }
            List<Matcher.Word> acc=new ArrayList<>(already);acc.addAll(out);
            if(Matcher.detectCollection(acc).size()>=12)return out;
        }
        return out;
    }
    static List<Matcher.Word> dedupe(List<Matcher.Word> in){
        List<Matcher.Word> out=new ArrayList<>();
        for(Matcher.Word w:in){
            boolean dup=false;
            for(Matcher.Word o:out){
                if(o.text.equalsIgnoreCase(w.text)
                        &&Math.abs(o.x-w.x)<0.03&&Math.abs(o.y-w.y)<0.03){dup=true;break;}
            }
            if(!dup)out.add(w);
        }
        return out;
    }
    /** OCR brut (mots + positions). Null si OCR unavailable. */
    public List<Matcher.Word> readWords(Bitmap bmp){return readWords(bmp,11,false);}
    public List<Matcher.Word> readWords(Bitmap bmp,int psm,boolean binarize){
        return readWords(bmp,psm,binarize,true);
    }
    public List<Matcher.Word> readWords(Bitmap bmp,int psm,boolean binarize,
            boolean invert){
        if(bmp==null){lastError="no image";return null;}
        if(!initTess())return null;
        // Gris inversé : les noms du jeu sont clairs sur fond sombre, Tesseract préfère l'inverse
        Bitmap gray=Bitmap.createBitmap(bmp.getWidth(),bmp.getHeight(),Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(gray);
        Paint paint=new Paint();
        ColorMatrix cm=invert?new ColorMatrix(new float[]{
            -0.33f,-0.33f,-0.33f,0,255, -0.33f,-0.33f,-0.33f,0,255,
            -0.33f,-0.33f,-0.33f,0,255, 0,0,0,1,0})
            :new ColorMatrix(new float[]{
            0.33f,0.33f,0.33f,0,0, 0.33f,0.33f,0.33f,0,0,
            0.33f,0.33f,0.33f,0,0, 0,0,0,1,0});
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        c.drawBitmap(bmp,0,0,paint);
        if(binarize)gray=binarize(gray);
        synchronized(this){
            tess.setPageSegMode(psm);
            tess.setImage(gray);
            tess.getUTF8Text(); // déclenche la reconnaissance
            List<Matcher.Word> words=new ArrayList<>();
            ResultIterator it=tess.getResultIterator();
            if(it!=null){
                it.begin();
                do{
                    String txt=it.getUTF8Text(3); // niveau WORD
                    Rect r=it.getBoundingRect(3);
                    // Chiffres seuls gardés : badges de siège 1..6 (v34)
                    if(txt!=null&&(txt.trim().length()>=2
                            ||(txt.trim().length()==1
                                &&Character.isDigit(txt.trim().charAt(0))))
                            &&r!=null){
                        float cx=(r.left+r.right)/2f/bmp.getWidth();
                        float cy=(r.top+r.bottom)/2f/bmp.getHeight();
                        words.add(new Matcher.Word(txt.trim(),cx,cy,
                            (r.right-r.left)/(float)bmp.getWidth(),
                            (r.bottom-r.top)/(float)bmp.getHeight()));
                    }
                }while(it.next(3));
                it.delete();
            }
            tess.clear();
            return words;
        }
    }
    /** Seuil dur : texte noir, fond blanc. Aide quand le nom blanc est
     *  posé sur un portrait coloré qui bruite la segmentation. */
    static Bitmap binarize(Bitmap gray){
        int w=gray.getWidth(),h=gray.getHeight();
        int[] px=new int[w*h];
        gray.getPixels(px,0,w,0,0,w,h);
        for(int i=0;i<px.length;i++){
            int v=px[i]&0xFF;
            px[i]=v<150?0xFF000000:0xFFFFFFFF;
        }
        Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        out.setPixels(px,0,w,0,0,w,h);
        return out;
    }
}
