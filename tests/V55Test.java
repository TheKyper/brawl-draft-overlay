import fr.tristan.brawldraft.*;
import java.util.*;
/** V55 : prédiction, draft et lecture améliorées (demande Tristan
 *  28 déc. 2026 : « Cherche des moyens de devenir meilleur en
 *  prédiction, en draft, et en lecture de draft et applique les »).
 *  Prédiction vainqueur jours inédits 24-25 déc. : 61,25 % (v47)
 *  -> 61,52 %, AUC 0,658 -> 0,662. Draft : poids saison par phase
 *  + réponse ennemie/denial, nouvelle BanTable fusion deepdraft +
 *  saison + valeur marginale. Lecture : pack BRP5, descripteurs
 *  contours/HSV, prior géométrique, attribution jointe bans+picks,
 *  accumulation multi-frames ; réplique écrans étiquetés bans
 *  254 -> 264/288, picks anglais 55 -> 64/66. */
public class V55Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        // winProb nouveau modèle : borné, quasi symétrique
        List<String> ally=Arrays.asList("Surge","Gray","Bo");
        List<String> enemy=Arrays.asList("Colt","Piper","Brock");
        double wp=SeasonStats.winProb(3,0,ally,enemy);
        double rev=SeasonStats.winProb(3,0,enemy,ally);
        check("winProb borné et quasi symétrique",wp>0&&wp<1&&Math.abs(wp+rev-1)<0.03);
        // weightedScore fini dans toutes les phases
        boolean finite=true;
        int[][] phases={{0,0},{1,1},{2,2},{2,3}};
        String[] names={"Surge","Colt","Gray","Piper","Bo"};
        for(int[] ph:phases){
            Engine.State s=new Engine.State();s.mode=0;s.map=0;
            for(int i=0;i<ph[0];i++)s.allies.add(names[i]);
            for(int i=0;i<ph[1];i++)s.enemies.add(names[2+i]);
            for(Data.B b:Data.ALL){
                double v=SeasonStats.weightedScore(s,b);
                if(!Double.isFinite(v)||Math.abs(v)>5000)finite=false;
            }
        }
        check("weightedScore fini toutes phases",finite);
        // recommandations et bans valides, bans distincts classés
        Engine.State s=new Engine.State();s.mode=0;s.map=0;s.pickPos=6;
        s.allies.addAll(ally);s.enemies.addAll(Arrays.asList("Colt","Piper"));
        List<Engine.Rec> r=Engine.recommend(s,3);
        check("top 3 picks last pick",r.size()==3&&r.get(0).score>=r.get(1).score);
        for(boolean first:new boolean[]{true,false}){
            Engine.State bs=new Engine.State();bs.mode=0;bs.map=0;bs.teamFirst=first;
            List<Engine.Rec> bans=Engine.bans(bs,3);
            Set<String> seen=new HashSet<>();
            boolean ok=bans.size()==3;
            for(Engine.Rec x:bans)if(!seen.add(x.b.name))ok=false;
            check("3 bans distincts teamFirst="+first,ok);
        }
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V55 OK");
    }
}
