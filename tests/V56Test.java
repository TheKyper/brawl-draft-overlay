import fr.tristan.brawldraft.*;
import java.util.*;
/** V56 : retour Tristan, Surge proposé en 2e alors que déjà pick
 *  en face. Jamais proposer un brawler déjà pick (allié, ennemi,
 *  pré-pick affiché sans tick) ou déjà ban, ni en pick ni en ban. */
public class V56Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        Engine.State s=new Engine.State();
        s.mode=2;s.map=0;s.pickPos=4;s.teamFirst=true;
        s.enemies.add("Surge");            // déjà pick en face
        s.allies.add("Piper");
        s.bans.add("Tick");
        s.unavailable.addAll(Arrays.asList("Surge","Piper","Tick","Colt")); // Colt = pré-pick ennemi affiché
        List<Engine.Rec> recs=Engine.recommend(s,3);
        boolean clean=true;
        for(Engine.Rec r:recs)
            if(s.unavailable.contains(r.b.name))clean=false;
        check("top 3 picks sans déjà pick/ban/pré-pick",clean&&recs.size()==3);
        List<Engine.Rec> bans=Engine.bans(s,3);
        clean=true;
        for(Engine.Rec r:bans)
            if(s.unavailable.contains(r.b.name))clean=false;
        check("top 3 bans sans déjà pick/ban/pré-pick",clean&&bans.size()==3);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V56 OK");
    }
}
