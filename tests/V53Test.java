import fr.tristan.brawldraft.*;
import java.util.*;
/** V53 : capture réelle Tristan 28 déc. 2026, Hot Zone Open
 *  Business, BAN A BRAWLER TURN 9 s, sièges alliés 1/4/5,
 *  ennemis 2/3/6, « Ça détecte rien » panneau en READING.
 *  Mots aux coordonnées de la capture : la détection doit donner
 *  mode, map, phase ban, nous first pick, prochain siège 1.
 *  Réduit : bord gauche à 22,5 % de la largeur, bande 168 dp,
 *  entre barres gemmes/% et timer centre haut. */
public class V53Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        List<Matcher.Word> w=new ArrayList<>(Arrays.asList(
            new Matcher.Word("BAN",.07f,.045f),
            new Matcher.Word("A",.115f,.045f),
            new Matcher.Word("BRAWLER",.19f,.045f),
            new Matcher.Word("TURN",.27f,.045f),
            new Matcher.Word("HOT",.435f,.035f),
            new Matcher.Word("ZONE",.475f,.035f),
            new Matcher.Word("Open",.43f,.075f),
            new Matcher.Word("Business",.475f,.075f),
            new Matcher.Word("1",.325f,.25f),
            new Matcher.Word("4",.325f,.45f),
            new Matcher.Word("5",.325f,.63f),
            new Matcher.Word("2",.09f,.87f),
            new Matcher.Word("3",.185f,.87f),
            new Matcher.Word("6",.28f,.87f)));
        Matcher.Detected d=Matcher.detect(w);
        check("mode Hot Zone",d.mode>=0&&"Hot Zone".equals(Data.MODES[d.mode]));
        check("map Open Business",d.map>=0&&"Open Business".equals(Data.MAPS[d.mode][d.map]));
        check("ban turn lu",d.banTurn);
        d.filledKnown=true; // aucun pick locké en phase ban
        Matcher.finalizeSeats(d);
        check("phase ban",Matcher.banPhase(d));
        check("nous first pick",d.teamFirst!=null&&d.teamFirst);
        check("prochain siège 1",d.nextSeat==1);
        // Réduit v53 sur 2400 px, densité 2,75 : 168 dp = 462 px
        int sw=2400,strip=462;
        int left=(int)(sw*0.225f),right=left+strip;
        check("réduit après barres gemmes (21 %)",left>sw*0.21);
        check("réduit avant timer (44,5 %)",right<sw*0.445);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V53 OK");
    }
}
