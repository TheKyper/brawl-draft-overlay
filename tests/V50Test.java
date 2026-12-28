import java.nio.file.*;
/** V50 : maj par session PackageInstaller (accessibilité conservée).
 *  Signalement Tristan 28 déc. 2026 : à chaque update, accessibilité
 *  et paramètres restreints désactivés. Cause : installation via
 *  ACTION_VIEW fichier = provenance sideload non fiable. */
public class V50Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    static String read(String p)throws Exception{
        return new String(Files.readAllBytes(Paths.get(p)),"UTF-8");}
    public static void main(String[] a)throws Exception{
        String up=read("app/src/main/java/fr/tristan/brawldraft/Updater.java");
        check("session installer used",up.contains("getPackageInstaller()")
            &&up.contains("MODE_FULL_INSTALL")&&up.contains("session.commit"));
        check("user confirmation kept",up.contains("USER_ACTION_REQUIRED"));
        String man=read("app/src/main/AndroidManifest.xml");
        check("InstallReceiver declared",man.contains(".InstallReceiver"));
        check("a11y service name stable",man.contains(".A11yService")
            &&man.contains("fr.tristan.brawldraft"));
        String main=read("app/src/main/java/fr/tristan/brawldraft/MainActivity.java");
        check("app info shortcut",main.contains("ACTION_APPLICATION_DETAILS_SETTINGS"));
        check("a11y was-on memory",main.contains("a11yWasOn"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V50 OK");
    }
}
