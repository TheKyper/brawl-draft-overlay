import java.nio.file.*;
/** V60 : retours reels Tristan 28 dec. soir. Overlay qui clignote,
 *  build et conseils absents, reduit mal place et format bizarre,
 *  gros message d'erreur au lieu des dernieres recos, raisons de
 *  pick = etat de collection (buffies) au lieu de draft/matchup. */
public class V60Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    static String read(String f)throws Exception{
        return new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/"+f)),"UTF-8");}
    public static void main(String[] a)throws Exception{
        String ov=read("OverlayService.java"),en=read("Engine.java"),
            ma=read("Matcher.java"),po=read("Portraits.java");
        // Clignotement : mise a jour en place, etat identique = rien
        check("panneau en place",ov.contains("mise a jour en place"));
        check("signature affichee",ov.contains("shownSig()")&&ov.contains("sig.equals(lastSig)"));
        check("reduit jamais masque",ov.contains("hiddenForCapture=!collapsed"));
        check("delai capture court",ov.contains("shootA11y(token,0),160"));
        check("cycle auto 3 s",ov.contains("success?3000:4500"));
        // Dernieres recos gardees, pas de gros message d'erreur
        check("recos gardees lecture ratee",ov.contains("pas de gros message d'erreur, recos gardees"));
        check("fusion monotone",ov.contains("mergeKeep(st.allies,d.allies,3)"));
        check("statut masque si recos",ov.contains("!detectStatus.isEmpty()&&!hasRead"));
        // Build et conseils toujours en preparation
        check("prep 3 slots lockes",ma.contains("(a>=3&&e>=3)"));
        check("prep verrouillee",ov.contains("Preparation verrouillee"));
        check("brawler par siege",ov.contains("d.allySeats[i]==mySeat")
            &&po.contains("det.allyBySlot[sl-6]=name"));
        check("builds des 3 allies en secours",ov.contains("Builds (press yours)"));
        check("conseils toujours affiches",ov.contains("In-game tips")
            &&ov.contains("advice.isEmpty()"));
        // Reduit : pilule, cadre rouge exact, positions effacees
        check("largeur cadre exact",ov.contains("sw*(game?0.204f:0.16f)"));
        check("pilule navy",ov.contains("chunky(0xE6071233,18,BS_CYAN,1)"));
        check("pas de croix en reduit",ov.contains("closeBtn.setVisibility(collapsed?View.GONE"));
        check("positions effacees v60",ov.contains("panelCollPosVer\",0)<5"));
        // Raisons draft/matchup, pas collection
        check("plus de raison buffies",!en.contains("buffies \"+ci.buffies"));
        check("plus de raison gears",!en.contains("gears \"+ci.gears"));
        check("plus de raison hyper",!en.contains("\"no hypercharge\""));
        check("raisons matchup d'abord",en.contains("whyRank"));
        check("top meta map anglais",en.contains("top meta on this map"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V60 OK");
    }
}
