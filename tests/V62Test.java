import fr.tristan.brawldraft.*;
import java.nio.file.*;
import java.util.*;
/** V62 : maj dans l'appli cassee depuis v59. Le manifest publiait
 *  le SHA-256 des octets bruts de chaque morceau au lieu du texte
 *  base64, l'appli rejetait chaque morceau comme corrompu. */
public class V62Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        byte[] raw=new byte[45000];
        new Random(62).nextBytes(raw);
        String b64=Base64.getEncoder().encodeToString(raw);
        check("morceau 60000 caracteres",b64.length()==60000);
        String shaText=RemoteData.sha256Hex(b64.getBytes("UTF-8"));
        String shaRaw=RemoteData.sha256Hex(raw);
        check("SHA texte base64 accepte",Updater.chunkShaMatches(b64,shaText));
        check("SHA octets bruts v59-v61 accepte",Updater.chunkShaMatches(b64,shaRaw));
        check("SHA faux refuse",!Updater.chunkShaMatches(b64,shaText.replace('a','b')));
        check("SHA vide accepte",Updater.chunkShaMatches(b64,""));
        // Dernier morceau avec padding
        byte[] tail="fin".getBytes("UTF-8");
        String tailB64=Base64.getEncoder().encodeToString(tail);
        check("dernier morceau SHA brut accepte",
            Updater.chunkShaMatches(tailB64,RemoteData.sha256Hex(tail)));
        String up=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/Updater.java")),"UTF-8");
        check("telechargement utilise chunkShaMatches",
            up.contains("if(!chunkShaMatches(content,wantSha)){"));
        check("reprise utilise chunkShaMatches",
            up.contains("if(!chunkShaMatches(content,wantSha))return null;"));
        // Accessibilite : plus de repli voie fichier silencieux
        check("pas de repli ACTION_VIEW",!up.contains("Intent.ACTION_VIEW"));
        check("installeur explicite stable",
            up.contains("setInstallerPackageName(ctx.getPackageName())"));
        check("update ownership demandee",
            up.contains("setRequestUpdateOwnership(true)"));
        check("etat accessibilite memorise avant maj",
            up.contains("putBoolean(\"a11yWasOn\",true)"));
        String rec=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/InstallReceiver.java")),"UTF-8");
        check("receiver signale accessibilite coupee",
            rec.contains("Android turned "));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V62 OK");
    }
}
