import fr.tristan.brawldraft.*;
import java.nio.file.*;
/** V73 : lecture a 0 mot, cause racine et refonte (Tristan,
 *  30 dec. 2026, capture Knockout Belle's Rock : « Ça ne marche
 *  toujours pas... la prochaine fois que je teste je ne veux
 *  aucun message d'erreurs, aucun problème »).
 *  Cause : capture demandee en portrait au demarrage (v69),
 *  VirtualDisplay aux dimensions portrait, jeu paysage reduit
 *  entre bandes noires, crops dans le noir, OCR 0 mot.
 *  Correctifs : surface toujours paysage comme Bulle Draft,
 *  ecran entier impose, mode par couleur du bandeau, OCR petits
 *  crops seulement, aucun message d'erreur en draft. */
public class V73Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    static String read(String p)throws Exception{
        return new String(Files.readAllBytes(Paths.get(p)),"UTF-8");}
    public static void main(String[] a)throws Exception{
        // Surface toujours paysage, quel que soit le sens au demarrage
        int[] p=ScreenReader.landscapeSize(1220,2712);
        check("portrait -> paysage",p[0]==2712&&p[1]==1220);
        int[] l=ScreenReader.landscapeSize(2712,1220);
        check("paysage inchange",l[0]==2712&&l[1]==1220);
        // Mode par couleur du bandeau, mesure sur captures reelles
        check("Gem Grab violet",ScreenReader.modeByColor(152,60,243)==0);
        check("Hot Zone rouge",ScreenReader.modeByColor(227,59,78)==3);
        check("Bounty cyan",ScreenReader.modeByColor(2,206,255)==4);
        check("Knockout orange",ScreenReader.modeByColor(247,128,23)==5);
        check("noir = aucun mode",ScreenReader.modeByColor(0,0,0)==-1);
        check("Heist rose != Hot Zone",ScreenReader.modeByColor(235,70,170)==2);
        check("Brawl Ball bleu != Bounty",ScreenReader.modeByColor(0,140,240)==1);
        String sr=read("app/src/main/java/fr/tristan/brawldraft/ScreenReader.java");
        check("surface paysage forcee",sr.contains("landscapeSize(dm.widthPixels"));
        check("resize contenu capture",sr.contains("onCapturedContentResize"));
        check("frame noire rejetee",sr.contains("mostlyBlack"));
        // OCR plein ecran seulement dans le scan collection, jamais en draft
        String draftPart=sr.substring(sr.indexOf("public Matcher.Detected read(Bitmap bmp,PartialListener"),
            sr.indexOf("static void addShifted"));
        check("plus d'OCR plein ecran en draft",
            !draftPart.contains("readWords(bmp)"));
        check("mode couleur avant OCR",sr.indexOf("bannerMode(bmp)")
            <sr.indexOf("readWords(big0"));
        String ca=read("app/src/main/java/fr/tristan/brawldraft/CaptureActivity.java");
        check("ecran entier impose",ca.contains("createConfigForDefaultDisplay"));
        String ov=read("app/src/main/java/fr/tristan/brawldraft/OverlayService.java");
        check("aucun Nothing detected affiche",!ov.contains("Nothing detected"));
        // Reste seulement dans les scans collection/detail, hors draft
        check("aucun Try reading again en draft",
            ov.indexOf("Try reading again")==ov.lastIndexOf("Try reading again"));
        check("boucle ne s'arrete plus sur echecs",!ov.contains("autoFails>=6"));
        check("bulle demarre la lecture",ov.contains("openPanel();if(!autoRead)toggleAutoRead()"));
        check("frame absente reessai silencieux",ov.contains("nullFrames>=4"));
        // Regressions deja evoquees
        check("version 73",read("build.sh").contains("--version-code 73"));
        check("lecture continue",ov.contains("toggleAutoRead"));
        check("pas accessibilite",!ov.contains("AccessibilityService"));
        check("clavier libre",ov.contains("FLAG_NOT_FOCUSABLE"));
        check("6 pretes saison",Data.seasonFreeMaxed.size()==6);
        check("jamais reproposer pick/ban",ov.contains("st.unavailable.addAll(st.bans)"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V73 OK");
    }
}
