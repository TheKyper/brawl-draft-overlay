import fr.tristan.brawldraft.*;
import java.util.*;
/** V40 : lecture de draft entraînée la nuit du 28 déc. 2026 sur les
 *  captures de Tristan et des écrans de vidéos ranked publiques.
 *  Règle de Tristan : un pick n'est confirmé que par le tick vert,
 *  l'icône seule peut être un pré-pick. */
public class V40Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        // Pré-pick sans tick : ne compte pas, phase ban si rien de locké.
        Matcher.Detected d=new Matcher.Detected();
        d.filledKnown=true;
        d.allyFilled[2]=true;               // Bull montré, pas validé
        d.preAllies.add("Bull");
        d.allySeats=new int[]{1,4,5};
        d.enemySeats=new int[]{2,3,6};
        Matcher.finalizeSeats(d);
        check("pré-pick ne compte pas comme pick",Matcher.filledCount(d)==0);
        check("phase ban tant que rien n'est locké",Matcher.banPhase(d));
        check("siège suivant = 1 malgré le pré-pick",d.nextSeat==1);
        check("équipe first pick depuis les badges",Boolean.TRUE.equals(d.teamFirst));

        // Pick locké + pré-pick : siège suivant après le locké.
        Matcher.Detected e=new Matcher.Detected();
        e.filledKnown=true;
        e.allyFilled[0]=true;e.allyLocked[0]=true;e.allies.add("Carl");
        e.allyFilled[2]=true;e.preAllies.add("Bull");
        e.enemyFilled[0]=true;e.enemyLocked[0]=true;e.enemies.add("Damian");
        e.enemyFilled[1]=true;e.enemyLocked[1]=true;e.enemies.add("Nita");
        e.allySeats=new int[]{1,4,5};
        e.enemySeats=new int[]{2,3,6};
        Matcher.finalizeSeats(e);
        check("3 picks lockés comptés",Matcher.filledCount(e)==3);
        check("plus en phase ban",!Matcher.banPhase(e));
        check("siège suivant = 4",e.nextSeat==4);

        // « BAN A BRAWLER TURN » lu : phase ban même sans autre info.
        Matcher.Detected b=new Matcher.Detected();
        b.banTurn=true;
        check("banTurn force la phase ban",Matcher.banPhase(b));

        // Roster complet : les brawlers absents de Brawlify existent
        // dans les données et ont un secours wiki dans Portraits.
        for(String n:new String[]{"Rey","Ruby","Thunder Frogs","Jae-yong","Berry","Wendy"})
            check("roster contient "+n,Data.BY_NAME.containsKey(n));
        check("111 brawlers",Data.ALL.size()==111);

        System.out.println(fail==0?"ALL OK":fail+" FAIL");
        if(fail>0)System.exit(1);
    }
}
