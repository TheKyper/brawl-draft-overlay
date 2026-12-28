import fr.tristan.brawldraft.*;
import java.util.*;
/** V54 : bugs mesurés sur la capture Tristan du 28 déc. 2026
 *  (Hot Zone Open Business, phase ban). Pseudo « Nani | M!G3R »
 *  lu comme pick allié par le texte : en phase ban, les noms
 *  texte du panneau gauche sont des pseudos, aucun pick locké.
 *  Faux tick siège 4 (zone débordant sur la grille) et gate ban
 *  ennemi toujours ouvert (panneau rouge r=158) corrigés dans
 *  Portraits, vérifiés au harness sur la capture. */
public class V54Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        List<Matcher.Word> w=new ArrayList<>(Arrays.asList(
            new Matcher.Word("BAN",.07f,.045f),
            new Matcher.Word("BRAWLER",.19f,.045f),
            new Matcher.Word("TURN",.27f,.045f),
            new Matcher.Word("HOT",.435f,.035f),
            new Matcher.Word("ZONE",.475f,.035f),
            new Matcher.Word("Open",.43f,.075f),
            new Matcher.Word("Business",.475f,.075f),
            new Matcher.Word("Nani",.20f,.25f),
            new Matcher.Word("1",.325f,.25f),
            new Matcher.Word("4",.325f,.45f),
            new Matcher.Word("5",.325f,.63f),
            new Matcher.Word("2",.09f,.87f),
            new Matcher.Word("3",.185f,.87f),
            new Matcher.Word("6",.28f,.87f)));
        Matcher.Detected d=Matcher.detect(w);
        check("ban turn",d.banTurn);
        check("pseudo Nani pas un pick",d.allies.isEmpty()&&d.enemies.isEmpty());
        check("mode/map",d.mode>=0&&"Open Business".equals(Data.MAPS[d.mode][d.map]));
        d.filledKnown=true;Matcher.finalizeSeats(d);
        check("phase ban, first pick, siège 1",
            Matcher.banPhase(d)&&d.teamFirst!=null&&d.teamFirst&&d.nextSeat==1);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V54 OK");
    }
}
