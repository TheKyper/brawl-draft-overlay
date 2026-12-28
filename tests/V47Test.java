import fr.tristan.brawldraft.*;
import java.util.*;
/** V47 : entraînement saison continué (prédiction vainqueur 61,25 %
 *  sur jours inédits contre 59,47 % en v46), poids saison 1600,
 *  pourcentage de win en préparation, build seulement en
 *  préparation, overlay réduit discret en partie. */
public class V47Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        check("poids saison relevé",Engine.W_SEASON==1600);
        // winProb : borné, équipes incomplètes refusées
        List<String> ally=Arrays.asList("Surge","Gray","Bo");
        List<String> enemy=Arrays.asList("Colt","Piper","Brock");
        double wp=SeasonStats.winProb(3,0,ally,enemy);
        check("winProb borné",wp>0&&wp<1);
        check("winProb incomplet refusé",
            SeasonStats.winProb(3,0,Arrays.asList("Surge"),enemy)==-1);
        double rev=SeasonStats.winProb(3,0,enemy,ally);
        check("winProb quasi symétrique",Math.abs(wp+rev-1)<0.03);
        // Rey/Ruby absents saison : fini, pas de crash
        double wp2=SeasonStats.winProb(0,0,
            Arrays.asList("Rey","Ruby","Shelly"),enemy);
        check("winProb Rey/Ruby fini",wp2>0&&wp2<1);
        // scores saison finis (coefficients plus grands qu'en v46)
        Engine.State s=new Engine.State();s.mode=3;s.map=0;s.pickPos=4;
        s.enemies.add("Surge");s.allies.add("Gray");
        boolean finite=true;
        for(Data.B b:Data.ALL){
            double v=SeasonStats.score(s,b);
            if(!Double.isFinite(v)||Math.abs(v)>2.0)finite=false;
        }
        check("scores saison finis et bornés",finite);
        // phase préparation : 3v3 lockés nommés seulement
        Matcher.Detected d=new Matcher.Detected();
        d.allies.addAll(ally);d.enemies.addAll(Arrays.asList("Colt","Piper"));
        check("pas préparation à 3v2",!Matcher.prepPhase(d));
        d.enemies.add("Brock");
        check("préparation à 3v3",Matcher.prepPhase(d));
        // recommandations toujours valides
        List<Engine.Rec> r=Engine.recommend(s,3);
        check("top 3 picks",r.size()==3&&r.get(0).score>=r.get(1).score);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V47 OK");
    }
}
