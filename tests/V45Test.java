import java.io.*;
import java.nio.file.*;
/** V45 : mise à jour depuis l'appli rétablie (retour Tristan
 *  28 déc. 2026, capture v42 voyant la v44 : « Je peux plus
 *  update a partir de l'app »). Cause : la v41 avait retiré
 *  REQUEST_INSTALL_PACKAGES et downloadAndInstall renvoyait
 *  inconditionnellement vers le lien direct du chat. Sans la
 *  permission, Android bloque l'intent d'installation depuis
 *  l'appli. V45 : permission rétablie, un appui télécharge,
 *  vérifie taille + SHA-256 + package et version attendus,
 *  puis propose l'installation ; réglage source inconnue
 *  ouvert une fois si pas encore autorisé. */
public class V45Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        String upd=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/Updater.java")),"UTF-8");
        String man=new String(Files.readAllBytes(Paths.get(
            "app/src/main/AndroidManifest.xml")),"UTF-8");
        check("permission installation déclarée",
            man.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
        check("plus de renvoi inconditionnel vers le lien du chat",
            !upd.contains("installe-la \"\n                +\"avec le lien direct"));
        check("téléchargement réel relancé",
            upd.contains("result=doDownload(ctx,m,prog)"));
        check("source inconnue gérée avant téléchargement",
            upd.contains("canRequestPackageInstalls()")
            &&upd.contains("ACTION_MANAGE_UNKNOWN_APP_SOURCES"));
        check("APK vérifié package et version",
            upd.contains("verifyOwnApk(ctx,cached,version)")
            &&upd.contains("verifyOwnApk(ctx,f,version)")
            &&upd.contains("getPackageArchiveInfo"));
        check("proposition d'installation Android",
            upd.contains("launchInstall(ctx)")
            &&upd.contains("application/vnd.android.package-archive"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V45 OK");
    }
}
