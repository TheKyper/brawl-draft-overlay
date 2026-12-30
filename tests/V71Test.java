import fr.tristan.brawldraft.*;
import java.nio.file.*;
import java.util.*;
/** V70 : refonte interface niveau Bulle Draft (demande Tristan
 *  30 dec. 2026), sans regression sur les problemes deja evoques. */
public class V71Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    static String read(String p)throws Exception{
        return new String(Files.readAllBytes(Paths.get(p)),"UTF-8");}
    public static void main(String[] a)throws Exception{
        String main=read("app/src/main/java/fr/tristan/brawldraft/MainActivity.java");
        String ov=read("app/src/main/java/fr/tristan/brawldraft/OverlayService.java");
        String pool=read("app/src/main/java/fr/tristan/brawldraft/PoolUi.java");
        String style=read("app/src/main/java/fr/tristan/brawldraft/BsStyle.java");
        String build=read("build.sh");
        // Interface V70
        check("police Lilita embarquee",style.contains("fonts/lilita.ttf")
            &&Files.exists(Paths.get("app/src/main/assets/fonts/lilita.ttf"))
            &&Files.exists(Paths.get("app/src/main/assets/fonts/OFL.txt")));
        check("hero + etat reel",main.contains("Ready to draft")
            &&main.contains("statusRow"));
        check("tuiles portraits pool",pool.contains("portraitView")
            &&pool.contains("My maxed pool"));
        check("cartes reco portraits",ov.contains("portraitView(this,r.b.name"));
        check("version >= 71",build.contains("--version-code 71")||build.contains("--version-code 72"));
        // Regles Tristan
        String all=main+ov+pool+style;
        check("press, jamais tap utilisateur",
            !all.contains("\"Tap ")&&!all.contains(" tap \\")
            &&!pool.contains("press the Draft bubble")==false);
        check("tout en anglais, bans ordonnes",
            ov.contains("What to ban")&&ov.contains("best to worst"));
        check("top 3 picks",ov.contains("Your 3 picks"));
        check("build chiffres en prep seulement",
            ov.contains("Build ")&&ov.contains("In-game tips"));
        // Regressions deja evoquees
        check("lecture continue",ov.contains("toggleAutoRead")
            &&ov.contains("scheduleAutoRead"));
        check("reduit cadres rouges",ov.contains("0.676f")
            &&ov.contains("0.55f"));
        check("reduit presque invisible",
            OverlayService.collBgColor(true,false)>>>24==0x1A
            &&OverlayService.collBgColor(false,false)>>>24==0x33);
        check("clavier libre",ov.contains("FLAG_NOT_FOCUSABLE"));
        check("pas accessibilite",!ov.contains("AccessibilityService"));
        check("dernieres recos gardees",ov.contains("recos gardees")
            ||ov.contains("reco gardees")||ov.contains("hasRead){detectStatus=\"\""));
        Engine.State st=new Engine.State();
        st.mode=4;st.map=0;st.teamFirst=false;
        st.enemies.add("Surge");st.allies.add("Piper");
        st.bans.addAll(Arrays.asList("Lou","Rico","Amber"));
        st.pool=new HashSet<>(Arrays.asList("Piper","Brock","Mandy",
            "Surge","Chester","Crow","Lou"));
        String rec=Engine.recommend(st,3).toString();
        check("jamais deja pick/ban repropose",
            !rec.contains("Surge")&&!rec.contains("Lou")&&!rec.contains("Piper"));
        String bn=Engine.bans(st,3).toString();
        check("bans sans deja ban/pick",
            !bn.contains("Lou")&&!bn.contains("Surge")&&!bn.contains("Piper"));
        double wp=SeasonStats.winProb(4,0,
            new HashSet<>(Arrays.asList("Piper","Brock","Mandy")),
            new HashSet<>(Arrays.asList("Surge","Chester","Crow")));
        check("winProb prep dans [0,1]",wp>=0&&wp<=1);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V71 OK");
    }
}
