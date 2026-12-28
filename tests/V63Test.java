import fr.tristan.brawldraft.*;
import java.nio.file.*;
import java.util.*;
/** V63 : capture reelle Tristan, Bounty Layer Cake, BAN A BRAWLER
 *  TURN 6 s, panneau ouvert, aucune proposition, clignotement,
 *  reduit trop opaque. Resultat partiel des le bandeau lu,
 *  panneau jamais masque en draft, fond reduit translucide. */
public class V63Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        // Mots de l'etape rapide aux coordonnees de sa capture :
        // bandeau, haut-gauche, colonne des badges de siege 1/4/5.
        List<Matcher.Word> w=Arrays.asList(
            new Matcher.Word("BAN",0.06f,0.05f),
            new Matcher.Word("A",0.10f,0.05f),
            new Matcher.Word("BRAWLER",0.16f,0.05f),
            new Matcher.Word("TURN",0.24f,0.05f),
            new Matcher.Word("BOUNTY",0.46f,0.04f),
            new Matcher.Word("Layer",0.44f,0.09f),
            new Matcher.Word("Cake",0.48f,0.09f),
            new Matcher.Word("1",0.315f,0.22f),
            new Matcher.Word("4",0.315f,0.44f),
            new Matcher.Word("5",0.315f,0.65f));
        Matcher.Detected d=Matcher.detect(w);
        check("mode Bounty lu des l'etape rapide",d.mode==4);
        check("map Layer Cake lue",d.map==2);
        check("phase ban",d.banTurn&&Matcher.banPhase(d));
        check("nous first pick (sieges 1/4/5)",
            d.teamFirst!=null&&d.teamFirst);
        // Proposition de bans immediate, sans attendre les portraits
        Engine.State st=new Engine.State();
        st.mode=d.mode;st.map=d.map;st.teamFirst=d.teamFirst;
        List<Engine.Rec> bans=Engine.bans(st,3);
        check("3 bans proposes tout de suite",bans.size()==3);
        Set<String> names=new HashSet<>();
        for(Engine.Rec r:bans)names.add(r.b.name);
        check("bans distincts",names.size()==3);
        // Copie partielle independante de l'objet en cours de lecture
        Matcher.Detected c=d.copy();
        d.bans.add("Surge");
        check("copie partielle independante",c.bans.isEmpty()&&c.mode==4);
        // Reduit translucide : fond 55 % draft, 40 % prep, 30 % partie
        check("fond reduit draft 55 %",
            (OverlayService.collBgColor(false,false)>>>24)==0x8C);
        check("fond reduit prep 40 %",
            (OverlayService.collBgColor(false,true)>>>24)==0x66);
        check("fond reduit partie 30 %",
            (OverlayService.collBgColor(true,false)>>>24)==0x4D);
        String ov=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/OverlayService.java")),"UTF-8");
        check("panneau jamais masque en draft",
            ov.contains("hiddenForCapture=scanMode!=0&&!collapsed;"));
        check("resultat partiel applique",
            ov.contains("applyDetected(part,true)"));
        check("OCR prechauffe au demarrage",ov.contains("reader.warmUp();"));
        check("fenetre reduite non opaquee en bloc",
            ov.contains("panelLp.alpha=1f;"));
        String sr=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/ScreenReader.java")),"UTF-8");
        check("etape rapide avant panneau gauche",
            sr.indexOf("partial.onPartial")<sr.indexOf("leftSmall"));
        check("colonne sieges dans l'etape rapide",
            sr.contains("0.26f,0.10f,0.11f,0.65f"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V63 OK");
    }
}
