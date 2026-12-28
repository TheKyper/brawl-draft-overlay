import fr.tristan.brawldraft.*;
import java.nio.file.*;
import java.util.*;
/** V61 : video reelle Tristan, Gem Grab Undermine. FINAL
 *  PREPARATION affiche, overlay en WHAT TO BAN au lieu du build
 *  et des conseils, panneau qui disparait/reapparait. */
public class V61Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        // Mots aux coordonnees de la frame video (haut gauche)
        List<Matcher.Word> w=Arrays.asList(
            new Matcher.Word("FINAL",0.06f,0.04f),
            new Matcher.Word("PREPARATION",0.16f,0.04f),
            new Matcher.Word("9s",0.30f,0.04f),
            new Matcher.Word("GEM",0.43f,0.04f),
            new Matcher.Word("GRAB",0.48f,0.04f),
            new Matcher.Word("Undermine",0.45f,0.08f));
        Matcher.Detected d=Matcher.detect(w);
        check("FINAL PREPARATION lu",d.finalPrep);
        check("mode Gem Grab",d.mode==0);
        check("prepPhase vrai",Matcher.prepPhase(d));
        check("jamais phase ban en prep",!Matcher.banPhase(d));
        // Ecran ban classique inchange
        List<Matcher.Word> b=Arrays.asList(
            new Matcher.Word("BAN",0.05f,0.04f),
            new Matcher.Word("A",0.09f,0.04f),
            new Matcher.Word("BRAWLER",0.15f,0.04f),
            new Matcher.Word("TURN",0.23f,0.04f));
        Matcher.Detected bd=Matcher.detect(b);
        check("ban turn toujours lu",bd.banTurn&&!bd.finalPrep&&Matcher.banPhase(bd));
        String ov=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/OverlayService.java")),"UTF-8");
        check("capture classique masque sans detruire",
            ov.contains("hideForCapture();\n        final int token"));
        check("boucle arretee en prep",ov.contains("++prepReads>=2"));
        check("bouton auto court",ov.contains("Auto-reading · stop"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V61 OK");
    }
}
