package fr.tristan.brawldraft;

import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import java.io.*;
import java.net.*;
import java.util.*;

/**
 * Mises à jour depuis GitHub (dépôt public TheKyper/brawl-draft-overlay).
 * Données : data.json téléchargé, mis en cache, secours embarqué hors ligne.
 * Code : manifest.json, téléchargement de l'APK en morceaux base64,
 * robuste réseau faible (v7) : progression affichée, nouveaux essais
 * automatiques par morceau avec attente croissante, reprise (les morceaux
 * déjà téléchargés et vérifiés sont conservés sur le téléphone), timeouts
 * longs, erreur claire avec cause probable. Vérification taille + SHA-256
 * de l'APK entier avant installation, inchangée.
 * Aucune donnée personnelle n'est envoyée : simples GET publics.
 */
public class Updater {
    public interface Cb{void done(String status);}
    /** Progression du téléchargement : pourcentage 0-100 et étape lisible. */
    public interface Prog{void progress(int pct,String step);}
    // v26 : version lue depuis le package installé, jamais codée en dur.
    // Cause du bug signalé par Tristan : les constantes restaient à 20
    // depuis la v20 alors que le versionCode de l'APK avançait (21..25),
    // donc l'appli se croyait toujours en v20 avec une maj disponible,
    // alors que l'installation par-dessus remplaçait bien l'ancienne.
    private static long installedVersionCode=-1;
    private static String installedVersionName="";
    public static long appVersionCode(Context ctx){
        if(installedVersionCode<0)readInstalledVersion(ctx);
        return installedVersionCode;
    }
    public static String appVersionName(Context ctx){
        if(installedVersionCode<0)readInstalledVersion(ctx);
        return installedVersionName;
    }
    private static void readInstalledVersion(Context ctx){
        try{
            android.content.pm.PackageInfo pi=ctx.getPackageManager()
                .getPackageInfo(ctx.getPackageName(),0);
            installedVersionCode=Build.VERSION.SDK_INT>=28
                ?pi.getLongVersionCode():pi.versionCode;
            installedVersionName=pi.versionName!=null?pi.versionName:"?";
        }catch(Exception e){
            installedVersionCode=0;installedVersionName="?";
        }
    }
    public static String dataStatus="Données embarquées (hors ligne pour l'instant)";
    public static String updateStatus="";
    public static long latestVersionCode=0;
    public static String latestVersionName="";
    private static Map<String,Object> manifest;
    private static long lastCheck=0;
    private static volatile boolean downloading=false;

    private static HttpURLConnection open(String url)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        // Réseau faible (montagne, données mobiles) : laisser le temps.
        c.setConnectTimeout(15000);c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent","BrawlDraftOverlay");
        c.setRequestProperty("Cache-Control","no-cache");
        c.setRequestProperty("Pragma","no-cache");
        c.setUseCaches(false);
        // Pas d'Accept-Encoding identity (v9) : laisser gzip compresser le
        // base64, nettement moins d'octets en connexion faible.
        if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());
        return c;
    }
    private static String getOnce(String url)throws Exception{
        HttpURLConnection c=open(url);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(InputStream in=c.getInputStream()){
            byte[] buf=new byte[16384];int n;
            while((n=in.read(buf))>0)out.write(buf,0,n);
        }
        return out.toString("UTF-8");
    }
    /** GET avec nouveaux essais (3) et attente croissante. */
    private static String get(String url)throws Exception{
        Exception last=null;
        for(int attempt=1;attempt<=3;attempt++){
            try{return getOnce(url);}
            catch(Exception e){last=e;if(attempt<3)sleep(1500L*attempt);}
        }
        throw last;
    }
    private static void sleep(long ms){
        try{Thread.sleep(ms);}catch(InterruptedException ignored){}
    }
    private static File cacheFile(Context ctx){return new File(ctx.getFilesDir(),"remote-data.json");}

    /** Charge le cache local s'il est plus récent que l'embarqué. */
    public static void loadCache(Context ctx){
        try{
            File f=cacheFile(ctx);
            if(!f.exists())return;
            String json=new String(readAll(f),"UTF-8");
            Map<String,Object> d=Json.obj(Json.parse(json));
            if(Json.lng(d,"dataVersion",0)>=RemoteData.EMBEDDED_VERSION){
                long v=RemoteData.apply(json);
                if(v>0)dataStatus="Données v"+v+" ("+Data.dataLabel+", cache local)";
            }
        }catch(Exception ignored){}
    }
    private static byte[] readAll(File f)throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(InputStream in=new FileInputStream(f)){
            byte[] buf=new byte[16384];int n;
            while((n=in.read(buf))>0)out.write(buf,0,n);
        }
        return out.toByteArray();
    }
    private static void post(Runnable r){
        new android.os.Handler(android.os.Looper.getMainLooper()).post(r);
    }

    /** Vérifie manifest puis données (throttle 60 s sauf force).
     *  v14 : manifest en premier, en-têtes no-cache, et un échec de
     *  vérification ne doit jamais s'afficher comme "à jour" (bug v11 :
     *  la v13 publiée n'était pas vue, l'appli disait à jour). */
    public static boolean manifestChecked=false;
    public static void check(Context ctx,boolean force,Cb cb){
        long now=System.currentTimeMillis();
        if(!force&&now-lastCheck<60000){if(cb!=null)cb.done(dataStatus+" • "+updateStatus);return;}
        lastCheck=now;
        new Thread(()->{
            try{
                manifest=Json.obj(Json.parse(get(RemoteData.MANIFEST_URL+"?t="+System.currentTimeMillis())));
                latestVersionCode=Json.lng(manifest,"appVersionCode",appVersionCode(ctx));
                latestVersionName=Json.str(manifest,"appVersionName","");
                manifestChecked=true;
                if(latestVersionCode>appVersionCode(ctx))
                    updateStatus="Mise à jour v"+latestVersionName+" disponible (tu es en v"+appVersionName(ctx)+")";
                else updateStatus="Appli à jour (v"+appVersionName(ctx)+", distante v"+latestVersionName+")";
            }catch(Exception e){manifestChecked=false;
                updateStatus="Version distante non vérifiée (GitHub injoignable), réessaie";}
            if(cb!=null)post(()->cb.done(dataStatus+" • "+updateStatus));
            try{
                String json=get(RemoteData.DATA_URL+"?t="+System.currentTimeMillis());
                long v=RemoteData.apply(json);
                if(v>0){
                    try(FileOutputStream o=new FileOutputStream(cacheFile(ctx))){
                        o.write(json.getBytes("UTF-8"));}
                    dataStatus="Données v"+v+" ("+Data.dataLabel+") à jour";
                }else dataStatus="Données distantes illisibles, secours local gardé";
            }catch(Exception e){
                dataStatus="Hors ligne ou GitHub injoignable : données locales v"
                    +Data.dataVersion+" gardées";
            }
            if(cb!=null)post(()->cb.done(dataStatus+" • "+updateStatus));
        }).start();
    }
    public static boolean updateAvailable(){return manifest!=null&&installedVersionCode>=0&&latestVersionCode>installedVersionCode;}
    /** Manifest lu : la dernière version publiée est téléchargeable,
     *  même si c'est celle déjà installée (bouton secours v25). */
    public static boolean manifestReady(){return manifest!=null;}
    public static boolean isDownloading(){return downloading;}

    public static void downloadAndInstall(Context ctx,Cb cb){
        downloadAndInstall(ctx,cb,null);
    }

    /** Télécharge (avec progression, retries et reprise), vérifie
     *  (taille + SHA-256) et lance l'installation. */
    public static void downloadAndInstall(Context ctx,Cb cb,Prog prog){
        if(manifest==null){cb.done("Aucune mise à jour connue, réessaie dans un instant.");return;}
        if(downloading){cb.done("Téléchargement déjà en cours…");return;}
        // V45 : mise à jour depuis l'appli rétablie (retour Tristan :
        // « Je peux plus update a partir de l'app »). La v41 avait
        // retiré l'auto-installation pour Play Protect et le bouton
        // ne faisait plus que renvoyer vers le lien direct du chat.
        // Un appui télécharge, vérifie et propose l'installation.
        // Si Android n'autorise pas encore cette appli comme source
        // d'installation, on ouvre le réglage une fois, puis réappui.
        if(Build.VERSION.SDK_INT>=26
            &&!ctx.getPackageManager().canRequestPackageInstalls()){
            try{
                Intent s=new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:"+ctx.getPackageName()));
                s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(s);
                cb.done("Autorise « Installer des applis inconnues » pour "
                    +"Brawl Draft Overlay dans l'écran qui s'ouvre, puis "
                    +"reviens et réappuie sur « Mettre à jour » : le "
                    +"téléchargement et l'installation se feront ici, "
                    +"sans lien du chat.");
            }catch(Exception e){
                cb.done("Android refuse l'installation depuis l'appli : "
                    +"autorise « Installer des applis inconnues » pour "
                    +"Brawl Draft Overlay dans les réglages, puis réappuie "
                    +"sur « Mettre à jour ».");
            }
            return;
        }
        final Map<String,Object> m=manifest;
        downloading=true;
        new Thread(()->{
            String result;
            try{
                result=doDownload(ctx,m,prog);
            }catch(DownloadFail f){
                result=f.getMessage();
            }catch(Exception e){
                result="Mise à jour échouée : "+e.getMessage()
                    +" Les morceaux déjà téléchargés sont gardés : réappuie sur « Réessayer »,"
                    +" ça reprendra où ça s'était arrêté.";
            }finally{downloading=false;}
            final String r=result;
            post(()->cb.done(r));
        }).start();
    }
    private static class DownloadFail extends Exception{
        DownloadFail(String msg){super(msg);}
    }
    private static void report(Prog prog,int pct,String step){
        if(prog!=null)post(()->prog.progress(pct,step));
    }

    private static String doDownload(Context ctx,Map<String,Object> m,Prog prog)throws Exception{
        long version=Json.lng(m,"appVersionCode",0);
        // Réutilisation (v10, demande Tristan) : si l'APK de cette version
        // est déjà téléchargé et complet sur l'appareil, vérifier taille +
        // SHA-256 et relancer directement l'installation, zéro retéléchargement.
        File cached=new File(ctx.getCacheDir(),"BrawlDraftOverlay-update.apk");
        long wantSize=Json.lng(m,"apkSize",-1);
        String apkSha=Json.str(m,"apkSha256","");
        if(cached.exists()&&wantSize>0&&cached.length()==wantSize){
            byte[] bytes=readAll(cached);
            if(apkSha.isEmpty()||apkSha.equalsIgnoreCase(RemoteData.sha256Hex(bytes))){
                verifyOwnApk(ctx,cached,version);
                report(prog,100,"APK déjà téléchargé et vérifié, installation directe…");
                launchInstall(ctx);
                return "APK v"+latestVersionName+" déjà sur ton téléphone et vérifié "
                    +"(SHA-256 OK) : aucun retéléchargement, confirme l'installation.";
            }
        }
        List<String> chunkPaths=new ArrayList<>();
        for(Object o:Json.arr(m.get("apkChunks")))chunkPaths.add(String.valueOf(o));
        List<String> chunkSha=new ArrayList<>();
        for(Object o:Json.arr(m.get("apkChunkSha256")))chunkSha.add(String.valueOf(o));
        String apkUrl=Json.str(m,"apkUrl","");
        byte[] apk;
        if(chunkPaths.isEmpty()&&!apkUrl.isEmpty()){
            // Ancien format lien direct : un seul fichier, retries globaux.
            report(prog,0,"Téléchargement de la mise à jour…");
            apk=downloadBytesWithRetry(apkUrl,prog);
        }else{
            if(chunkPaths.isEmpty())throw new DownloadFail(
                "Mise à jour impossible : le manifest GitHub ne contient pas l'APK. "
                +"Dis-le à Michel, ce n'est pas ton réseau.");
            int total=chunkPaths.size();
            // Reprise : morceaux conservés dans files/update-v<N>/, vérifiés
            // par leur SHA-256 (manifest) avant réutilisation.
            File dir=new File(ctx.getFilesDir(),"update-v"+version);
            if(!dir.exists())dir.mkdirs();
            List<String> chunks=new ArrayList<>();
            int reused=0;
            for(int i=0;i<total;i++){
                String name="part-"+String.format("%02d",i)+".b64";
                File dest=new File(dir,name);
                String wantSha=i<chunkSha.size()?chunkSha.get(i):"";
                String content=readValidChunk(dest,wantSha);
                if(content!=null){
                    reused++;
                    report(prog,(i+1)*100/total,
                        "Morceau "+(i+1)+"/"+total+" déjà téléchargé, repris tel quel");
                }else{
                    content=downloadChunk(RemoteData.BASE+chunkPaths.get(i),dest,
                        wantSha,i,total,prog);
                    report(prog,(i+1)*100/total,
                        "Téléchargement : morceau "+(i+1)+"/"+total
                        +" ("+((i+1)*100/total)+" %)");
                }
                chunks.add(content);
            }
            report(prog,100,"Téléchargement terminé, vérification…");
            try{apk=RemoteData.decodeChunks(chunks);}
            catch(Exception e){
                // Un morceau abîmé malgré tout : on efface la reprise pour
                // repartir propre au prochain essai.
                deleteDir(dir);
                throw new DownloadFail("Mise à jour échouée : fichier téléchargé illisible. "
                    +"Réappuie sur « Réessayer », tout sera retéléchargé proprement.");
            }
            if(reused>0)report(prog,100,"Reprise : "+reused+" morceau(x) déjà là, vérification…");
        }
        long size=Json.lng(m,"apkSize",-1);
        String sha=Json.str(m,"apkSha256","");
        if(size>0&&apk.length!=size)
            throw new DownloadFail("Mise à jour annulée : taille inattendue ("
                +apk.length+" ≠ "+size+"). Réappuie sur « Réessayer ».");
        if(!sha.isEmpty()&&!sha.equalsIgnoreCase(RemoteData.sha256Hex(apk)))
            throw new DownloadFail("Mise à jour annulée : le fichier ne correspond pas "
                +"à la vérification SHA-256. Réappuie sur « Réessayer ».");
        File f=new File(ctx.getCacheDir(),"BrawlDraftOverlay-update.apk");
        try(FileOutputStream o=new FileOutputStream(f)){o.write(apk);}
        verifyOwnApk(ctx,f,version);
        // Nettoyer la reprise de cette version et des anciennes.
        cleanupUpdateDirs(ctx);
        launchInstall(ctx);
        return "APK v"+latestVersionName+" téléchargé et vérifié (SHA-256 OK), "
            +"confirme l'installation dans la fenêtre Android.";
    }


    /** V45, garde-fou Play Protect et sécurité : ne proposer que
     *  l'APK de cette appli, à la version annoncée par le manifest,
     *  jamais un autre package téléchargé. */
    private static void verifyOwnApk(Context ctx,File apk,long version)
            throws Exception{
        android.content.pm.PackageInfo pi=ctx.getPackageManager()
            .getPackageArchiveInfo(apk.getAbsolutePath(),0);
        if(pi==null||!ctx.getPackageName().equals(pi.packageName))
            throw new DownloadFail("Mise à jour annulée : le fichier "
                +"téléchargé n'est pas Brawl Draft Overlay.");
        long code=Build.VERSION.SDK_INT>=28?pi.getLongVersionCode():pi.versionCode;
        if(version>0&&code!=version)
            throw new DownloadFail("Mise à jour annulée : version du "
                +"fichier ("+code+") différente de celle annoncée ("
                +version+").");
    }
    private static void launchInstall(Context ctx){
        Uri uri=Uri.parse("content://fr.tristan.brawldraft.apk/update.apk");
        Intent i=new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri,"application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ctx.startActivity(i);
    }

    /** Lit un morceau déjà sur le téléphone s'il est valide, sinon null. */
    private static String readValidChunk(File dest,String wantSha){
        try{
            if(!dest.exists()||dest.length()==0)return null;
            String content=new String(readAll(dest),"UTF-8").trim();
            if(content.isEmpty())return null;
            if(!wantSha.isEmpty()
                &&!wantSha.equalsIgnoreCase(RemoteData.sha256Hex(content.getBytes("UTF-8"))))
                return null;
            return content;
        }catch(Exception e){return null;}
    }

    /** Télécharge un morceau en flux (v9) : écriture progressive dans un
     *  .part, reprise HTTP Range là où ça s'était arrêté, progression en
     *  octets, 10 essais. Morceaux de 60 Ko (make_release) : même en très
     *  mauvaise connexion, chaque morceau finit par passer. */
    private static String downloadChunk(String url,File dest,String wantSha,
                                        int index,int total,Prog prog)throws Exception{
        File part=new File(dest.getParentFile(),dest.getName()+".part");
        Exception last=null;
        for(int attempt=1;attempt<=10;attempt++){
            try{
                if(attempt>1)report(prog,index*100/total,
                    "Connexion faible : reprise du morceau "+(index+1)+"/"+total
                    +" (essai "+attempt+"/10)…");
                long have=part.exists()?part.length():0;
                HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
                c.setConnectTimeout(15000);c.setReadTimeout(30000);
                c.setRequestProperty("User-Agent","BrawlDraftOverlay");
        c.setRequestProperty("Cache-Control","no-cache");
        c.setRequestProperty("Pragma","no-cache");
        c.setUseCaches(false);
                if(have>0)c.setRequestProperty("Range","bytes="+have+"-");
                int code=c.getResponseCode();
                if(code!=200&&code!=206)throw new IOException("HTTP "+code);
                boolean append=have>0&&code==206;
                if(!append)have=0;
                try(InputStream in=c.getInputStream();
                    FileOutputStream out=new FileOutputStream(part,append)){
                    byte[] buf=new byte[8192];int n;long done=have;
                    while((n=in.read(buf))>0){out.write(buf,0,n);done+=n;
                        report(prog,index*100/total,
                            "Téléchargement : morceau "+(index+1)+"/"+total
                            +" ("+(done/1024)+" Ko)");}
                }
                String content=new String(readAll(part),"UTF-8").trim();
                if(content.isEmpty())throw new IOException("morceau vide");
                if(!wantSha.isEmpty()
                    &&!wantSha.equalsIgnoreCase(RemoteData.sha256Hex(content.getBytes("UTF-8")))){
                    part.delete();
                    throw new IOException("morceau abîmé pendant le téléchargement");
                }
                if(dest.exists())dest.delete();
                if(!part.renameTo(dest)){
                    try(FileOutputStream o=new FileOutputStream(dest)){
                        o.write(content.getBytes("UTF-8"));}
                    part.delete();
                }
                return content;
            }catch(Exception e){
                last=e;
                if(attempt<10)sleep(Math.min(20000L,1500L<<attempt));
            }
        }
        throw new DownloadFail("Téléchargement interrompu au morceau "+(index+1)+"/"+total
            +" : connexion trop faible ou coupée ("+last.getMessage()+"). "
            +"Tout ce qui est déjà téléchargé est gardé sur le téléphone : "
            +"réappuie sur « Réessayer », ça reprendra exactement où ça s'était arrêté. "
            +"Sinon, demande le lien direct de secours à Michel dans le chat.");
    }

    private static byte[] downloadBytesWithRetry(String url,Prog prog)throws Exception{
        Exception last=null;
        for(int attempt=1;attempt<=4;attempt++){
            try{
                if(attempt>1)report(prog,0,"Connexion faible : nouvel essai ("
                    +attempt+"/4)…");
                HttpURLConnection c=open(url);
                long len=c.getContentLengthLong();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                try(InputStream in=c.getInputStream()){
                    byte[] buf=new byte[65536];int n;long done=0;
                    while((n=in.read(buf))>0){
                        out.write(buf,0,n);done+=n;
                        if(len>0)report(prog,(int)(done*100/len),
                            "Téléchargement : "+(done*100/len)+" %");
                    }
                }
                return out.toByteArray();
            }catch(Exception e){
                last=e;if(attempt<4)sleep(Math.min(30000L,2000L<<attempt));
            }
        }
        throw new DownloadFail("Téléchargement interrompu : connexion trop faible ou coupée ("
            +last.getMessage()+"). Réappuie sur « Réessayer » quand le réseau est meilleur.");
    }

    private static void deleteDir(File dir){
        File[] files=dir.listFiles();
        if(files!=null)for(File f:files)f.delete();
        dir.delete();
    }
    private static void cleanupUpdateDirs(Context ctx){
        File[] files=ctx.getFilesDir().listFiles();
        if(files!=null)for(File f:files)
            if(f.isDirectory()&&f.getName().startsWith("update-v"))deleteDir(f);
    }
}
