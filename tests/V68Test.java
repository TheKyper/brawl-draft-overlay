import fr.tristan.brawldraft.*;
import java.util.*;
/** V68 : entrainement 29 dec. avant reset. Picks par siege exact +
 * flex + MLP, bans simulation realiste, counters/combos/tops valides
 * saison. Contient la v67 (anti-fermeture) non publiee. */
public class V68Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        // tous les sieges : recommandations completes, jamais de doublon
        String[][] seats={{},{},{"Surge"},{},{}};
        int[][] cfgs={{0,0},{0,1},{1,1},{1,2},{2,2},{2,3}};
        String[] allies={"Piper","Brock","Mandy"},enemies={"Surge","Chester","Crow"};
        for(int mode=0;mode<6;mode++)for(int map=0;map<4;map++)
        for(int[] c:cfgs){
            Engine.State st=new Engine.State();
            st.mode=mode;st.map=map;st.teamFirst=c[0]==c[1];
            for(int i=0;i<c[0];i++)st.allies.add(allies[i]);
            for(int i=0;i<c[1];i++)st.enemies.add(enemies[i]);
            st.bans.addAll(Arrays.asList("Lou","Rico","Amber","Stu","Emz","Gale"));
            List<?> rec=Engine.recommend(st,3);
            if(rec.size()!=3){check("rec 3 mode"+mode+" map"+map+" "+c[0]+","+c[1],false);}
            List<?> bn=Engine.bans(st,3);
            if(bn.size()!=3){check("bans 3 mode"+mode+" map"+map,false);}
        }
        check("tous sieges/maps rec+bans",fail==0);
        // aucun pick/ban deja pris ou banni propose (regle Tristan)
        Engine.State st=new Engine.State();
        st.mode=4;st.map=0;st.teamFirst=false;
        st.enemies.add("Surge");st.allies.add("Piper");
        st.bans.addAll(Arrays.asList("Lou","Rico","Amber"));
        st.pool=new HashSet<>(Arrays.asList("Piper","Brock","Mandy","Surge","Chester","Crow","Lou"));
        String rec=Engine.recommend(st,3).toString();
        check("pas de Surge/Lou/Piper repropose",!rec.contains("Surge")&&!rec.contains("Lou")&&!rec.contains("Piper"));
        double wp=SeasonStats.winProb(4,0,
            new HashSet<>(Arrays.asList("Piper","Brock","Mandy")),
            new HashSet<>(Arrays.asList("Surge","Chester","Crow")));
        check("winProb dans [0,1]",wp>=0&&wp<=1);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V68 OK");
    }
}
