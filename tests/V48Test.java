import fr.tristan.brawldraft.*;
import java.util.*;
/** V48 : conseils en game pendant la préparation (demande Tristan
 *  28 déc. 2026, comme l'overlay de Maxime) : focus, attention,
 *  façon de jouer, courts, noms en anglais. */
public class V48Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    static Engine.State state(int mode,int map,String[] ally,String[] enemy){
        Engine.State s=new Engine.State();s.mode=mode;s.map=map;
        s.allies.addAll(Arrays.asList(ally));s.enemies.addAll(Arrays.asList(enemy));
        return s;
    }
    public static void main(String[] a){
        // Tristan en Edgar contre Piper/Tick/El Primo : focus sur un
        // brawler qu'il counter, pas sur le tank.
        Engine.State s=state(4,1,new String[]{"Edgar","Bo","Gene"},
            new String[]{"Piper","Tick","El Primo"});
        List<String> adv=Engine.gameAdvice(s,"Edgar");
        adv.forEach(x->System.out.println("  "+x));
        check("3 lignes",adv.size()==3);
        check("focus Piper ou Tick",
            adv.get(0).startsWith("Focus : Piper")||adv.get(0).startsWith("Focus : Tick"));
        check("attention présente",adv.get(1).startsWith("Attention : "));
        check("joue présent",adv.get(2).startsWith("Joue : "));
        // Tristan counteré : l'attention nomme son counter.
        Engine.State s2=state(0,0,new String[]{"Piper","Bo","Gene"},
            new String[]{"Edgar","Tick","Frank"});
        List<String> adv2=Engine.gameAdvice(s2,"Piper");
        adv2.forEach(x->System.out.println("  "+x));
        check("attention = Edgar qui counter Piper",
            adv2.get(1).startsWith("Attention : Edgar"));
        check("focus pas Edgar",!adv2.get(0).startsWith("Focus : Edgar"));
        // Sans brawler choisi : conseils d'équipe quand même.
        List<String> adv3=Engine.gameAdvice(s,null);
        check("sans myPick 3 lignes",adv3.size()==3);
        // Support ennemi : focus prioritaire si rien de mieux.
        Engine.State s4=state(3,0,new String[]{"Bo","Gene","Surge"},
            new String[]{"Poco","Frank","Brock"});
        List<String> adv4=Engine.gameAdvice(s4,"Bo");
        adv4.forEach(x->System.out.println("  "+x));
        check("focus pas le tank Frank",!adv4.get(0).startsWith("Focus : Frank"));
        // Tous modes/maps, équipes variées : toujours 3 lignes courtes.
        boolean ok=true;
        String[][] teams={{"Surge","Gray","Bo"},{"Melodie","Rico","Amber"},
            {"Mortis","Piper","Tick"},{"El Primo","Poco","Colt"}};
        for(int m=0;m<6;m++)for(int mp=0;mp<4;mp++)
            for(String[] t:teams)for(String[] e:teams){
                if(t==e)continue;
                List<String> v=Engine.gameAdvice(state(m,mp,t,e),t[0]);
                if(v.size()!=3)ok=false;
                for(String line:v)if(line.length()>95)ok=false;
            }
        check("tous modes/maps : 3 lignes courtes",ok);
        // Pas d'ennemis : aucun conseil inventé.
        check("sans ennemis vide",
            Engine.gameAdvice(state(0,0,new String[]{"Bo"},new String[]{}),"Bo").isEmpty());
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V48 OK");
    }
}
