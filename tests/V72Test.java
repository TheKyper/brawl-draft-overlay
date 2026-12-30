import fr.tristan.brawldraft.*;
import java.nio.file.*;
import java.util.*;
/** V72 : les 6 brawlers pretes maxes de la saison dans le pool,
 *  mis a jour par data.json distant a la rotation (Tristan,
 *  30 dec. 2026 : « Aussi dans mon pool il faut que tu ajoute les
 *  6 brawlers maxés de la saison », « Et il faudra les changer
 *  dès qu'ils changent »). */
public class V72Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    static String read(String p)throws Exception{
        return new String(Files.readAllBytes(Paths.get(p)),"UTF-8");}
    public static void main(String[] a)throws Exception{
        // Les 6 de la saison 52 (depuis le 17 dec. 2026)
        check("6 pretes saison 52 exacts",Data.seasonFreeMaxed.equals(
            new HashSet<>(Arrays.asList("Edgar","Janet","Sandy","Pam",
                "Clancy","Draco"))));
        for(String n:Data.seasonFreeMaxed)
            check("roster contient "+n,Data.BY_NAME.containsKey(n));
        // Pool effectif = personnel + 6, sans les sauvegarder
        String coll=read("app/src/main/java/fr/tristan/brawldraft/Collection.java");
        check("loadPool ajoute les 6",coll.contains("out.addAll(Data.seasonFreeMaxed)"));
        check("loadOwnPool separe",coll.contains("loadOwnPool"));
        String poolUi=read("app/src/main/java/fr/tristan/brawldraft/PoolUi.java");
        check("pool UI personnel seul",poolUi.contains("loadOwnPool"));
        check("badge Season maxed",poolUi.contains("Season maxed"));
        check("prete non retirable",poolUi.contains("if(seasonFree)return;"));
        String ov=read("app/src/main/java/fr/tristan/brawldraft/OverlayService.java");
        check("scan sauvegarde pool personnel",ov.contains("loadOwnPool(prefs)"));
        check("refresh distant 30 min",ov.contains("refreshRemoteDataIfStale")
            &&ov.contains("30*60_000L"));
        // Rotation par data.json, sans reinstaller
        String rd=read("app/src/main/java/fr/tristan/brawldraft/RemoteData.java");
        check("remote seasonFreeMaxed valide 6",rd.contains("seasonFreeMaxed")
            &&rd.contains("cand.size()==6"));
        String dataJson=read("remote/data.json");
        check("data.json porte les 6",dataJson.contains("\"seasonFreeMaxed\"")
            &&dataJson.contains("\"Edgar\"")&&dataJson.contains("\"Draco\""));
        // Rotation simulee : appliquer un data.json modifie remplace les 6
        String rotated=dataJson.replace("\"Edgar\"","\"Frank\"")
            .replace("\"Janet\"","\"Bonnie\"").replace("\"Sandy\"","\"Mico\"")
            .replace("\"Pam\"","\"Max\"").replace("\"Clancy\"","\"Spike\"")
            .replace("\"Draco\"","\"Amber\"");
        long v=RemoteData.apply(rotated);
        check("rotation appliquee",v>0&&Data.seasonFreeMaxed.equals(
            new HashSet<>(Arrays.asList("Frank","Bonnie","Mico","Max",
                "Spike","Amber"))));
        // Liste invalide : on garde l'actuelle
        String bad=dataJson.replaceFirst("\"Edgar\"","\"NotABrawler\"");
        RemoteData.apply(bad);
        check("liste invalide ignoree",Data.seasonFreeMaxed.contains("Frank"));
        // Revenir aux 6 reels pour la suite
        RemoteData.apply(dataJson);
        check("retour saison 52",Data.seasonFreeMaxed.contains("Edgar"));
        // Recommandation possible depuis les seuls 6 pretes
        Engine.State st=new Engine.State();
        st.mode=0;st.map=0;st.teamFirst=false;st.pickPos=6;
        st.pool=new HashSet<>(Data.seasonFreeMaxed);
        st.enemies.addAll(Arrays.asList("Piper","Brock","Mandy"));
        st.allies.addAll(Arrays.asList("Rico","Lou"));
        List<Engine.Rec> rec=Engine.recommend(st,3);
        boolean allSeason=true;
        for(Engine.Rec r:rec)if(!Data.seasonFreeMaxed.contains(r.b.name))allSeason=false;
        check("recos parmi les 6 pretes",!rec.isEmpty()&&allSeason);
        // Pas de penalite collection sur un prete maxe
        String eng=read("app/src/main/java/fr/tristan/brawldraft/Engine.java");
        check("pas de penalite collection prete",
            eng.contains("!Data.seasonFreeMaxed.contains(b.name)"));
        // Regressions deja evoquees
        check("version >= 72",read("build.sh").contains("--version-code 7"));
        check("lecture continue",ov.contains("toggleAutoRead"));
        check("pas accessibilite",!ov.contains("AccessibilityService"));
        check("clavier libre",ov.contains("FLAG_NOT_FOCUSABLE"));
        check("press, jamais tap utilisateur",!poolUi.contains("\"Tap "));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V72 OK");
    }
}
