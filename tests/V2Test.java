import fr.tristan.brawldraft.*;
import java.util.*;
public class V2Test {
    static int fail=0;
    static void check(String name,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+name);if(!ok)fail++;}
    public static void main(String[] a){
        // Matcher: écran simulé (mode/map haut, bans haut-coins, alliés gauche, ennemis droite, grille centre ignorée)
        List<Matcher.Word> w=new ArrayList<>();
        w.add(new Matcher.Word("Brawl",.45f,.06f));w.add(new Matcher.Word("Ball",.55f,.06f));
        w.add(new Matcher.Word("Sneaky",.45f,.12f));w.add(new Matcher.Word("Fields",.56f,.12f));
        w.add(new Matcher.Word("Edgar",.08f,.05f));w.add(new Matcher.Word("Lou",.92f,.05f));
        w.add(new Matcher.Word("Rico",.10f,.40f));           // allié
        w.add(new Matcher.Word("El",.88f,.35f));w.add(new Matcher.Word("Primo",.93f,.35f)); // ennemi, 2 mots
        w.add(new Matcher.Word("Surge",.50f,.50f));           // grille centre: ignoré
        w.add(new Matcher.Word("Mortis",.90f,.60f));          // ennemi
        Matcher.Detected d=Matcher.detect(w);
        check("mode Brawl Ball",d.mode==1);
        check("map Sneaky Fields",d.map==2);
        check("bans Edgar+Lou",d.bans.contains("Edgar")&&d.bans.contains("Lou"));
        check("allié Rico",d.allies.contains("Rico")&&d.allies.size()==1);
        check("ennemis El Primo+Mortis",d.enemies.contains("El Primo")&&d.enemies.contains("Mortis"));
        check("grille centre ignorée",!d.allies.contains("Surge")&&!d.enemies.contains("Surge")&&!d.bans.contains("Surge"));
        // OCR bruité
        List<Matcher.Word> w2=Arrays.asList(new Matcher.Word("C0lette",.1f,.4f),new Matcher.Word("Mr",.9f,.4f),new Matcher.Word("P",.94f,.4f));
        Matcher.Detected d2=Matcher.detect(w2);
        check("fuzzy C0lette->Colette allié",d2.allies.contains("Colette"));
        // Pool strict
        Engine.State s=new Engine.State();s.mode=1;s.map=2;s.pickPos=4;s.teamFirst=true;
        s.pool=new HashSet<>(Arrays.asList("Bull","Poco"));
        List<Engine.Rec> r=Engine.recommend(s,3);
        check("pool strict: que des maxés",r.stream().allMatch(x->s.pool.contains(x.b.name))&&r.size()==2);
        // Suggestions teammates: nous first, Tristan siège 4, allié siège1 déjà pické
        s.pool=null;s.allies.add("Rico");s.enemies.add("El Primo");
        Map<Integer,List<Engine.Rec>> sug=Engine.teammateSuggestions(s);
        check("teammate siège 5 suggéré",sug.containsKey(5)&&!sug.get(5).isEmpty());
        check("pas de suggestion pour Tristan (4) ni siège pické (1)",!sug.containsKey(4)&&!sug.containsKey(1));
        // Bans selon ordre de pick
        Engine.State b1=new Engine.State();b1.mode=1;b1.map=2;b1.teamFirst=false;
        List<Engine.Rec> bansE=Engine.bans(b1,3);
        check("ennemi first: raison ordre de pick",bansE.get(0).why.toString().contains("enemy first pick"));
        Engine.State b2=new Engine.State();b2.mode=1;b2.map=2;b2.teamFirst=true;
        List<Engine.Rec> bansU=Engine.bans(b2,3);
        check("nous first: raison ordre de pick",bansU.stream().allMatch(x->x.why.toString().contains("we have first pick")||x.why.toString().contains("threat")));
        String ourFirst=Engine.recommend(b2,1).get(0).b.name;
        check("nous first: on ne ban pas notre first pick ("+ourFirst+")",
            bansU.stream().noneMatch(x->x.b.name.equals(ourFirst)));
        
        // Note de draft: thrower ennemi sans réponse
        Engine.State g=new Engine.State();g.mode=3;g.map=0;g.allies.add("Bo");g.enemies.add("Tick");
        Engine.Grade gr=Engine.grade(g,"Sandy");
        check("grade: manque réponse thrower",gr.gaps.toString().contains("thrower"));
        // Alerte counter
        String someCounter=null,enemy=null;
        outer: for(Map.Entry<String,Set<String>> e:Data.COUNTERS.entrySet())
            for(String v:e.getValue()){enemy=e.getKey();someCounter=v;break outer;}
        Engine.State ca=new Engine.State();ca.enemies.add(enemy);
        check("alerte counter "+enemy+" > "+someCounter,enemy.equals(Engine.counterAlert(ca,someCounter)));
        check("pas d'alerte sans counter",Engine.counterAlert(ca,"Zzz")==null);
        // Loadout connu / inconnu
        check("loadout Surge connu",Loadouts.advice(new Engine.State(),"Surge")!=null);
        check("loadout inconnu = null",Loadouts.advice(new Engine.State(),"Vince")==null);
        System.out.println(fail==0?"ALL OK":fail+" FAILURES");
        if(fail>0)System.exit(1);
    }
}
