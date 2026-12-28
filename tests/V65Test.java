import fr.tristan.brawldraft.*;
import java.nio.file.*;
import java.util.*;
/** V65 : audit fiabilite complet. Etat verrouille, votes, reduit
 *  dans les cadres, updater un appui, templates embarques legers. */
public class V65Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    static String read(String p)throws Exception{
        return new String(Files.readAllBytes(Paths.get(p)),"UTF-8");}
    public static void main(String[] a)throws Exception{
        // Votes : nom mal lu une fois remplace par relu ensuite
        Map<String,Integer> v=new HashMap<>();
        OverlayService.vote(v,new HashSet<>(Arrays.asList("Chester","Gale")));
        OverlayService.vote(v,new HashSet<>(Arrays.asList("Gale","Piper")));
        OverlayService.vote(v,new HashSet<>(Arrays.asList("Gale","Piper")));
        LinkedHashSet<String> top=OverlayService.byVotes(v,2);
        check("votes: Gale+Piper devant Chester",
            top.contains("Gale")&&top.contains("Piper")&&!top.contains("Chester"));
        // mergeKeep plafond
        LinkedHashSet<String> m=OverlayService.mergeKeep(
            new HashSet<>(Arrays.asList("A","B","C")),
            new HashSet<>(Arrays.asList("D","E")),3);
        check("mergeKeep plafond 3",m.size()==3);
        String ov=read("app/src/main/java/fr/tristan/brawldraft/OverlayService.java");
        check("partiel amorce seulement",ov.contains("if(partial&&hasRead)return;"));
        check("bulle jamais masquee en draft",
            ov.contains("if(hiddenForCapture&&bubble!=null)"));
        check("phase ban verrouillee apres picks",
            ov.contains("banPhaseNow=banScreen&&filledA+filledE==0&&!prepNow;"));
        check("filled monotone",ov.contains("filledA=Math.max(filledA"));
        check("nouvelle draft apres prep/picks",ov.contains("boolean newDraft=banScreen&&hasRead"));
        check("cutout plein ecran",ov.contains("LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES"));
        check("rotation replace le reduit",ov.contains("onConfigurationChanged"));
        check("refresh sans destruction",ov.contains("void refresh(){lastSig=null;openPanel();}"));
        // Reduit dans les cadres rouges
        int sw=2400,sh=1080;
        int draftRight=sw-OverlayService.defaultCollXPx(sw,sh,2.75f,false);
        int gameRight=sw-OverlayService.defaultCollXPx(sw,sh,2.75f,true);
        check("reduit draft bord droit <=70%",draftRight<=sw*0.705);
        check("reduit partie bord droit <=87%",gameRight<=sw*0.875);
        check("fond reduit partie 10%",(OverlayService.collBgColor(true,false)>>>24)==0x1A);
        String up=read("app/src/main/java/fr/tristan/brawldraft/Updater.java");
        check("range identity",up.contains("Accept-Encoding\",\"identity\""));
        check("session abandonnee si echec",up.contains("abandonSession"));
        check("certificat verifie",up.contains("certHash"));
        check("maj en attente relancee",up.contains("pendingUpdate"));
        check("check callback unique",up.contains("checking=false;"));
        String ma=read("app/src/main/java/fr/tristan/brawldraft/MainActivity.java");
        check("update un appui check+download",
            ma.contains("Checking and downloading update"));
        check("clavier: panneau non focusable par defaut",
            ov.contains("FLAG_NOT_FOCUSABLE\n            |WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL"));
        // Templates embarques legers
        Path tpl=Paths.get("app/src/main/assets/tpl");
        long files=Files.list(tpl).count();
        long bytes=Files.list(tpl).mapToLong(p->p.toFile().length()).sum();
        check("333 templates embarques",files==333);
        check("templates < 300 Ko",bytes<300000);
        // Bans meta, pas pool
        Engine.State st=new Engine.State();
        st.mode=4;st.map=0;st.teamFirst=false;
        st.pool=new HashSet<>(Arrays.asList("Piper","Brock","Mandy"));
        List<Engine.Rec> bans=Engine.bans(st,3);
        boolean bad=false;
        for(Engine.Rec r:bans)for(String w:r.why)
            if(w.contains("maxed"))bad=true;
        check("bans sans raison pool",bans.size()==3&&!bad);
        // Deja pick/ban jamais repropose
        st.bans.add(bans.get(0).b.name);
        st.unavailable.addAll(st.bans);
        List<Engine.Rec> bans2=Engine.bans(st,3);
        boolean repropose=false;
        for(Engine.Rec r:bans2)if(st.bans.contains(r.b.name))repropose=true;
        check("ban deja fait jamais repropose",!repropose);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V65 OK");
    }
}
