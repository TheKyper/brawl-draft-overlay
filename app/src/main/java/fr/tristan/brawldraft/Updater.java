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
    public static String dataStatus="Bundled data (offline for now)";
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
                if(v>0)dataStatus="Data v"+v+" ("+Data.dataLabel+", local cache)";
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
                    updateStatus="Update v"+latestVersionName+" available (you're on v"+appVersionName(ctx)+")";
                else updateStatus="App up to date (v"+appVersionName(ctx)+", latest v"+latestVersionName+")";
            }catch(Exception e){manifestChecked=false;
                updateStatus="Latest version not checked (GitHub unreachable), try again";}
            if(cb!=null)post(()->cb.done(dataStatus+" • "+updateStatus));
            try{
                String json=get(RemoteData.DATA_URL+"?t="+System.currentTimeMillis());
                long v=RemoteData.apply(json);
                if(v>0){
                    try(FileOutputStream o=new FileOutputStream(cacheFile(ctx))){
                        o.write(json.getBytes("UTF-8"));}
                    dataStatus="Data v"+v+" ("+Data.dataLabel+") up to date";
                }else dataStatus="Remote data unreadable, keeping local backup";
            }catch(Exception e){
                dataStatus="Offline or GitHub unreachable: keeping local data v"
                    +Data.dataVersion+"";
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
        if(manifest==null){cb.done("No update known yet, try again in a moment.");return;}
        if(downloading){cb.done("Download already in progress…");return;}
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
                cb.done("Allow \"Install unknown apps\" for "
                    +"Brawl Draft Overlay on the screen that opens, then "
                    +"come back and tap \"Update\" again: the "
                    +"download and install will happen here, "
                    +"no chat link needed.");
            }catch(Exception e){
                cb.done("Android is blocking installs from the app: "
                    +"allow \"Install unknown apps\" for "
                    +"Brawl Draft Overlay in Settings, then tap "
                    +"\"Update\" again.");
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
                result="Update failed: "+e.getMessage()
                    +" Downloaded chunks are kept: tap \"Retry update\","
                    +" it will resume where it stopped.";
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
                report(prog,100,"APK already downloaded and verified, installing…");
                launchInstall(ctx);
                return "APK v"+latestVersionName+" already on your phone and verified "
                    +"(SHA-256 OK): no re-download, confirm the install.";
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
            report(prog,0,"Downloading update…");
            apk=downloadBytesWithRetry(apkUrl,prog);
        }else{
            if(chunkPaths.isEmpty())throw new DownloadFail(
                "Update impossible: the GitHub manifest has no APK. "
                +"Tell Michel, it's not your connection.");
            int total=chunkPaths.size();
            // Resuming: morceaux conservés dans files/update-v<N>/, vérifiés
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
                        "Chunk "+(i+1)+"/"+total+" already downloaded, reusing it");
                }else{
                    content=downloadChunk(RemoteData.BASE+chunkPaths.get(i),dest,
                        wantSha,i,total,prog);
                    report(prog,(i+1)*100/total,
                        "Downloading: chunk "+(i+1)+"/"+total
                        +" ("+((i+1)*100/total)+"%)");
                }
                chunks.add(content);
            }
            report(prog,100,"Download done, verifying…");
            try{apk=RemoteData.decodeChunks(chunks);}
            catch(Exception e){
                // Un morceau abîmé malgré tout : on efface la reprise pour
                // repartir propre au prochain essai.
                deleteDir(dir);
                throw new DownloadFail("Update failed: downloaded file unreadable. "
                    +"Tap \"Retry update\" and everything will re-download cleanly.");
            }
            if(reused>0)report(prog,100,"Resuming: "+reused+" chunk(s) already here, verifying…");
        }
        long size=Json.lng(m,"apkSize",-1);
        String sha=Json.str(m,"apkSha256","");
        if(size>0&&apk.length!=size)
            throw new DownloadFail("Update canceled: unexpected size ("
                +apk.length+" ≠ "+size+"). Tap \"Retry update\".");
        if(!sha.isEmpty()&&!sha.equalsIgnoreCase(RemoteData.sha256Hex(apk)))
            throw new DownloadFail("Update canceled: file doesn't match "
                +"the SHA-256 check. Tap \"Retry update\".");
        File f=new File(ctx.getCacheDir(),"BrawlDraftOverlay-update.apk");
        try(FileOutputStream o=new FileOutputStream(f)){o.write(apk);}
        verifyOwnApk(ctx,f,version);
        // Nettoyer la reprise de cette version et des anciennes.
        cleanupUpdateDirs(ctx);
        launchInstall(ctx);
        return "APK v"+latestVersionName+" downloaded and verified (SHA-256 OK), "
            +"confirm the install in the Android prompt.";
    }


    /** V45, garde-fou Play Protect et sécurité : ne proposer que
     *  l'APK de cette appli, à la version annoncée par le manifest,
     *  jamais un autre package téléchargé. */
    private static void verifyOwnApk(Context ctx,File apk,long version)
            throws Exception{
        android.content.pm.PackageInfo pi=ctx.getPackageManager()
            .getPackageArchiveInfo(apk.getAbsolutePath(),0);
        if(pi==null||!ctx.getPackageName().equals(pi.packageName))
            throw new DownloadFail("Update canceled: the downloaded file "
                +"isn't Brawl Draft Overlay.");
        long code=Build.VERSION.SDK_INT>=28?pi.getLongVersionCode():pi.versionCode;
        if(version>0&&code!=version)
            throw new DownloadFail("Update canceled: file version "
                +"("+code+") doesn't match the announced version ("
                +version+").");
    }
    /**
     * V50 : installation par session PackageInstaller, plus par
     * ACTION_VIEW sur le fichier APK. Signalement Tristan 28 déc. 2026 :
     * « A chaque update l'accessibilité et les paramètres restreints se
     * desactivent ». Signature, package et nom du service inchangés
     * entre versions (vérifié) : la cause est la provenance. Installer
     * via l'intent fichier classe l'appli comme sideloadée non fiable,
     * Android réinitialise alors l'autorisation « paramètres
     * restreints » et coupe le service d'accessibilité à chaque maj.
     * La session est la voie des installeurs reconnus : provenance
     * stable d'une maj à l'autre, réglages conservés. Confirmation
     * Android toujours demandée (STATUS_PENDING_USER_ACTION relayé par
     * InstallReceiver).
     * V62 : Tristan signale encore l'accessibilité et les paramètres
     * restreints désactivés à chaque update malgré la v50. Cause en
     * chaîne : la maj dans l'appli était cassée depuis la v59 (SHA de
     * morceaux, voir chunkShaMatches), donc chaque update passait par
     * le lien direct du chat, voie fichier qui réinitialise ces
     * réglages. En plus, le repli ACTION_VIEW silencieux ci-dessous
     * pouvait faire la même chose sans le dire. Il est supprimé :
     * session ou échec clair avec réessai, jamais de voie fichier en
     * silence. Provenance rendue explicite et stable : installeur =
     * cette appli, update ownership demandée (Android 14+).
     */
    private static void launchInstall(Context ctx)throws Exception{
        // Mémoriser l'état accessibilité avant la maj, pour signaler
        // après coup si le système l'a coupée (MainActivity, receiver).
        try{
            if(A11yService.enabledInSettings(ctx))
                ctx.getSharedPreferences("state",Context.MODE_PRIVATE)
                    .edit().putBoolean("a11yWasOn",true).apply();
        }catch(Exception ignored){}
        File apk=new File(ctx.getCacheDir(),"BrawlDraftOverlay-update.apk");
        try{
            android.content.pm.PackageInstaller installer=
                ctx.getPackageManager().getPackageInstaller();
            android.content.pm.PackageInstaller.SessionParams params=
                new android.content.pm.PackageInstaller.SessionParams(
                    android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(ctx.getPackageName());
            params.setInstallerPackageName(ctx.getPackageName());
            if(Build.VERSION.SDK_INT>=34)
                params.setRequestUpdateOwnership(true);
            if(Build.VERSION.SDK_INT>=31)
                params.setRequireUserAction(
                    android.content.pm.PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
            int sessionId=installer.createSession(params);
            android.content.pm.PackageInstaller.Session session=
                installer.openSession(sessionId);
            try{
                try(OutputStream out=session.openWrite("update.apk",0,apk.length());
                    InputStream in=new FileInputStream(apk)){
                    byte[] buf=new byte[65536];int n;
                    while((n=in.read(buf))>0)out.write(buf,0,n);
                    session.fsync(out);
                }
                Intent cb=new Intent(ctx,InstallReceiver.class);
                android.app.PendingIntent pi=android.app.PendingIntent.getBroadcast(
                    ctx,sessionId,cb,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT
                        |(Build.VERSION.SDK_INT>=31
                            ?android.app.PendingIntent.FLAG_MUTABLE:0));
                session.commit(pi.getIntentSender());
            }finally{session.close();}
        }catch(Exception e){
            // V62 : pas de repli voie fichier, elle réinitialise les
            // paramètres restreints et coupe l'accessibilité. Échec
            // clair, APK gardé sur le téléphone, réessai en un appui.
            throw new DownloadFail("Install could not start here ("
                +e.getMessage()+"). The verified APK is kept: tap "
                +"\"Retry update\". Avoid the chat direct link if you "
                +"can, it resets accessibility and restricted settings.");
        }
    }

    /** V62 : un SHA de morceau du manifest peut porter sur le texte
     *  base64 (forme attendue, make_release) ou sur les octets bruts
     *  décodés (forme publiée par erreur en v59-v61 : l'appli rejetait
     *  alors chaque morceau comme corrompu et la maj dans l'appli ne
     *  marchait plus, signalé par Tristan le 28 déc. 2026). Accepter
     *  les deux formes ; le SHA-256 de l'APK entier reste vérifié. */
    public static boolean chunkShaMatches(String content,String wantSha){
        if(wantSha==null||wantSha.isEmpty())return true;
        String clean=content.replaceAll("\\s","");
        try{
            if(wantSha.equalsIgnoreCase(
                RemoteData.sha256Hex(clean.getBytes("UTF-8"))))return true;
        }catch(Exception ignored){}
        try{
            byte[] raw=Base64.getDecoder().decode(clean);
            return wantSha.equalsIgnoreCase(RemoteData.sha256Hex(raw));
        }catch(Exception e){return false;}
    }

    /** Lit un morceau déjà sur le téléphone s'il est valide, sinon null. */
    private static String readValidChunk(File dest,String wantSha){
        try{
            if(!dest.exists()||dest.length()==0)return null;
            String content=new String(readAll(dest),"UTF-8").trim();
            if(content.isEmpty())return null;
            if(!chunkShaMatches(content,wantSha))return null;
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
                    "Weak connection: resuming chunk "+(index+1)+"/"+total
                    +" (attempt "+attempt+"/10)…");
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
                            "Downloading: chunk "+(index+1)+"/"+total
                            +" ("+(done/1024)+" KB)");}
                }
                String content=new String(readAll(part),"UTF-8").trim();
                if(content.isEmpty())throw new IOException("empty chunk");
                if(!chunkShaMatches(content,wantSha)){
                    part.delete();
                    throw new IOException("chunk corrupted during download");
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
        throw new DownloadFail("Download interrupted at chunk "+(index+1)+"/"+total
            +": connection too weak or dropped ("+last.getMessage()+"). "
            +"Everything downloaded so far is kept on your phone: "
            +"tap \"Retry update\" and it will resume exactly where it stopped. "
            +"Otherwise, ask Michel for the backup direct link in chat.");
    }

    private static byte[] downloadBytesWithRetry(String url,Prog prog)throws Exception{
        Exception last=null;
        for(int attempt=1;attempt<=4;attempt++){
            try{
                if(attempt>1)report(prog,0,"Weak connection: retrying ("
                    +attempt+"/4)…");
                HttpURLConnection c=open(url);
                long len=c.getContentLengthLong();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                try(InputStream in=c.getInputStream()){
                    byte[] buf=new byte[65536];int n;long done=0;
                    while((n=in.read(buf))>0){
                        out.write(buf,0,n);done+=n;
                        if(len>0)report(prog,(int)(done*100/len),
                            "Downloading: "+(done*100/len)+"%");
                    }
                }
                return out.toByteArray();
            }catch(Exception e){
                last=e;if(attempt<4)sleep(Math.min(30000L,2000L<<attempt));
            }
        }
        throw new DownloadFail("Download interrupted: connection too weak or dropped ("
            +last.getMessage()+"). Tap \"Retry update\" when your connection is better.");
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
