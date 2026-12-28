import fr.tristan.brawldraft.*;
import java.nio.file.*;
/** V58 : plus de bouton portraits (retour Tristan). Le pack sert
 *  à lire picks et bans, il se télécharge tout seul :
 *  Portraits.ensureAsync existe, aucun texte de bouton dans
 *  MainActivity, appels auto dans MainActivity et OverlayService. */
public class V58Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        boolean ensure=false;
        for(java.lang.reflect.Method m:Portraits.class.getDeclaredMethods())
            if(m.getName().equals("ensureAsync"))ensure=true;
        check("ensureAsync présent",ensure);
        String main=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/MainActivity.java")),"UTF-8");
        String over=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/OverlayService.java")),"UTF-8");
        String port=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/Portraits.java")),"UTF-8");
        check("plus de bouton Download portraits",!main.contains("Download portraits"));
        check("auto à l'ouverture appli",main.contains("Portraits.ensureAsync(this)"));
        check("auto au démarrage overlay",over.contains("Portraits.ensureAsync(this)"));
        check("auto à la lecture si pack absent",port.contains("ensureAsync(c)"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V58 OK");
    }
}
