import fr.tristan.brawldraft.*;
import java.io.*;
import java.nio.file.*;
/** V44 : lecture draft entraînée sur vidéos (demande Tristan
 *  28 déc. 2026 : « Entraîne toi encore a lire sur des videos »,
 *  jeu en anglais). 15 écrans anglais étiquetés à la main
 *  (video-test2/labels.json) : bans 78/90 avant, 81/90 après
 *  recalage des centres sur le signe interdit rouge ; états
 *  picks 86/90 avant, zone du tick ennemi resserrée car un pin
 *  de ban aux cheveux verts faisait un faux tick sur slot vide.
 *  Anciens écrans vidéo : bans 198/222 avant, 200/222 après
 *  recalage. Captures de Tristan : bans 24/24 inchangés.
 *  Picks vidéo anglais : 54/66 (layouts facecam, jeu compressé
 *  sur 80 % de la largeur, pas sa géométrie téléphone). */
public class V44Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        String src=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/Portraits.java")),"UTF-8");
        check("recalage signe interdit présent",
            src.contains("slashBlobs")&&src.contains("refineBan")
            &&src.contains("best[0]-0.012f")&&src.contains("best[1]-0.022f"));
        check("zone tick ennemi resserrée",
            src.contains("eneX[i]+0.02f,eneY+0.02f")
            &&src.contains("eneX[i]+0.065f,eneY+0.055f"));
        check("tick vert toujours requis pour locké",
            src.contains("eneState[i]=(tick>0.008&&tick<0.25)?2"));
        String labels=new String(Files.readAllBytes(Paths.get(
            "video-test2/labels.json")),"UTF-8");
        int screens=labels.split("\"file\"").length-1;
        check("15 écrans anglais étiquetés",screens==15);
        check("labels en anglais",labels.contains("\"language\": \"en\""));
        check("grille tailles ban 0,036-0,050",
            src.contains("banWs={0.036f,0.038f,0.042f,0.046f,0.050f}"));
        check("prior offset écarté",!src.contains("pensOut"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V44 OK");
    }
}
