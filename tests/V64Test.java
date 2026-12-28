import fr.tristan.brawldraft.*;
import java.nio.file.*;
import java.util.*;
/** V64 : video reelle Tristan, Bounty Shooting Star, alternance
 *  pick/ban et SEAT 1/2/4, portrait pack missing, ban Chester pour
 *  mauvaise raison, reduit a decaler et presque invisible.
 *  Templates embarques comme Bulle Draft de Maxime. */
public class V64Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        // Templates embarques : 111 brawlers x img/full/pin
        Path tpl=Paths.get("app/src/main/assets/tpl");
        long files=Files.list(tpl).count();
        check("333 templates embarques",files==333);
        String po=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/Portraits.java")),"UTF-8");
        check("chargement embarque avant telechargement",
            po.contains("if(loadEmbedded(c))return true;"));
        check("plus d'etat pack missing",!po.contains("missing or outdated"));
        // Phase : pick locke = jamais phase ban, meme si OCR dit BAN
        Matcher.Detected d=new Matcher.Detected();
        d.banTurn=true;d.allyLocked[0]=true;
        check("pick locke tranche sur BAN relu",!Matcher.banPhase(d));
        Matcher.Detected d2=new Matcher.Detected();d2.banTurn=true;
        check("phase ban sans pick",Matcher.banPhase(d2));
        // Bans : meta map + ordre de pick, pas le pool
        Engine.State st=new Engine.State();
        st.mode=4;st.map=0;st.teamFirst=false;
        st.pool=new HashSet<>(Arrays.asList("Piper","Brock","Mandy"));
        List<Engine.Rec> bans=Engine.bans(st,3);
        check("3 bans proposes",bans.size()==3);
        boolean badReason=false;
        for(Engine.Rec r:bans)for(String w:r.why)
            if(w.contains("none of your maxed")||w.contains("of your maxed brawlers"))badReason=true;
        check("aucune raison pool dans les bans",!badReason);
        String en=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/Engine.java")),"UTF-8");
        check("bonus pool ban supprime",!en.contains("countersPool"));
        // Etat stable : partiel ignore apres lecture complete, siege monotone
        String ov=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/OverlayService.java")),"UTF-8");
        check("partiel n'ecrase pas l'etat complet",
            ov.contains("if(partial&&hasRead&&(!banPhaseNow||filledA+filledE>0))return;"));
        check("siege monotone",ov.contains("Math.max(st.pickPos,d.nextSeat)"));
        // Reduit decale a droite, presque invisible
        check("reduit draft decale a droite",
            OverlayService.defaultCollXPx(2400,1080,2.75f,false)
            <2400-(int)(2400*0.54f)-OverlayService.collWidthPx(2400,1080,2.75f,false));
        check("fond reduit draft 20 %",(OverlayService.collBgColor(false,false)>>>24)==0x33);
        check("fond reduit prep 15 %",(OverlayService.collBgColor(false,true)>>>24)==0x26);
        check("fond reduit partie 10 %",(OverlayService.collBgColor(true,false)>>>24)==0x1A);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V64 OK");
    }
}
