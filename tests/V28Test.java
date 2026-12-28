import fr.tristan.brawldraft.*;
import java.util.*;
/** v28 : build en chiffres (retours Tristan 28 déc. 2026 : « Pour la
 *  suggestion de build pas besoin de dire le nom des gadget et star
 *  power, dis simplement le premier ou le deuxième pour chacun »,
 *  « Écrits le en chiffres dans l'overlay »). */
public class V28Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        Engine.State st=new Engine.State();
        String mandy=Loadouts.advice(st,"Mandy");
        check("Mandy gadget 1 star 1 en chiffres",
            mandy!=null&&mandy.startsWith("Gadget 1 • Star power 1 •"));
        String surge=Loadouts.advice(st,"Surge");
        check("Surge gadget 2 star 2 en chiffres",
            surge!=null&&surge.startsWith("Gadget 2 • Star power 2 •"));
        st.enemies.add("Bull");
        String agro=Loadouts.advice(st,"Colette");
        check("variante agro en chiffre, sans nom",
            agro!=null&&agro.contains("gadget 1 if taking lots of damage"));
        boolean allDigits=true,noNames=true;
        java.lang.reflect.Field f=Loadouts.class.getDeclaredField("M");f.setAccessible(true);
        Map<String,String[]> m=(Map<String,String[]>)f.get(null);
        for(String name:new ArrayList<>(m.keySet())){
            String adv=Loadouts.advice(new Engine.State(),name);
            if(adv==null||!adv.matches("Gadget [12] • Star power [12] • .*"))allDigits=false;
            if(adv!=null&&(adv.contains("Hard Candy")||adv.contains("Power Shield")))noNames=false;
        }
        check("les 76 builds en chiffres 1/2",allDigits&&m.size()==76);
        check("aucun nom de gadget/star affiché",noNames);
        System.out.println(fail==0?"V28 OK":fail+" échec(s)");
        if(fail>0)System.exit(1);
    }
}
