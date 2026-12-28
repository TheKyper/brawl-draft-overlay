import fr.tristan.brawldraft.*;
import java.util.*;
/** V49 : tout en anglais (demande Tristan 28 déc. 2026). */
public class V49Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        Engine.State s=new Engine.State();s.mode=4;s.map=1;
        s.allies.addAll(Arrays.asList("Edgar","Bo","Gene"));
        s.enemies.addAll(Arrays.asList("Piper","Tick","El Primo"));
        List<String> adv=Engine.gameAdvice(s,"Edgar");
        adv.forEach(x->System.out.println("  "+x));
        check("advice prefixes in English",adv.size()==3
            &&adv.get(0).startsWith("Focus: ")
            &&adv.get(1).startsWith("Watch out: ")
            &&adv.get(2).startsWith("Play: "));
        String load=Loadouts.advice(s,"Edgar");
        String gears=Loadouts.gearsAdvice(s,"Edgar");
        System.out.println("  "+load);System.out.println("  "+gears);
        check("build in English",load!=null&&load.startsWith("Gadget ")
            &&!load.contains("Contre")&&!gears.contains("Dégâts"));
        Engine.State b=new Engine.State();b.mode=1;b.map=2;b.teamFirst=false;
        check("ban reasons in English",
            Engine.bans(b,3).get(0).why.toString().contains("enemy first pick"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V49 OK");
    }
}
