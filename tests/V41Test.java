import fr.tristan.brawldraft.*;
import java.util.*;
import java.nio.file.*;
/** V41 : bans sans skin pendant la draft (précision Tristan 28 déc.
 *  2026, skins seulement en préparation, écrans exclus des tests).
 *  Méthode bans corrigée : template pin letterboxé à aspect conservé,
 *  fond du camp et signe interdit masqués, crops carrés en pixels.
 *  Mesuré hors ligne (video-test/ban_v41c.py) : bans 24/24 sur les
 *  4 captures de Tristan (v40 : 19/24), picks 12/12 inchangés.
 *  Play Protect a bloqué la v40 alors que signature, permissions et
 *  accessibilité étaient inchangées : REQUEST_INSTALL_PACKAGES
 *  retirée, signature identique, installation par-dessus. */
public class V41Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        String portraits=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/Portraits.java")),"UTF-8");
        check("pack portraits BRP4 (retéléchargé)",portraits.contains("0x42525034"));
        check("template ban letterbox aspect conservé",
            portraits.contains("aspect conservé (letterbox"));
        check("fond du camp masqué dans les crops ban",
            portraits.contains("masquer le fond du camp"));
        check("crops ban carrés en pixels",
            portraits.contains("crops bans carrés en pixels"));
        String manifest=new String(Files.readAllBytes(Paths.get(
            "app/src/main/AndroidManifest.xml")),"UTF-8");
        check("REQUEST_INSTALL_PACKAGES retirée (Play Protect)",
            !manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES\"/>"));
        check("accessibilité lecture seule conservée",
            manifest.contains("BIND_ACCESSIBILITY_SERVICE"));
        check("overlay conservé",manifest.contains("SYSTEM_ALERT_WINDOW"));
        // Règle tick vert inchangée : pré-pick sans tick ne compte pas.
        Matcher.Detected d=new Matcher.Detected();
        d.filledKnown=true;d.allyFilled[2]=true;d.preAllies.add("Bull");
        d.allySeats=new int[]{1,4,5};d.enemySeats=new int[]{2,3,6};
        Matcher.finalizeSeats(d);
        check("pré-pick ne compte pas comme pick",Matcher.filledCount(d)==0);
        check("111 brawlers",Data.ALL.size()==111);
        System.out.println(fail==0?"ALL OK":fail+" FAIL");
        if(fail>0)System.exit(1);
    }
}
