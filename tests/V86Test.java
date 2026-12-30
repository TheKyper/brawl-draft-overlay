import fr.tristan.brawldraft.*;
import java.nio.file.*;
import java.util.*;
/** V86 : Tristan 30 dec. 21h14, « avec tes 4 derniers pick
 *  j'ai tout perdu », « Deja ban plutôt », capture Heist
 *  Kaboom Canyon siege 4, Melodie bannie reproposee n1.
 *  Causes : siege connu seulement a son tour, ban present
 *  perdu en aval (seuil jointAssign + votes top 6
 *  evincables), build du mauvais allie, aucune maitrise. */
public class V86Test {
    static int fail=0;
    static void check(String n,boolean ok){
        System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    static String read(String p)throws Exception{
        return new String(Files.readAllBytes(Paths.get(p)),"UTF-8");}
    static Engine.State st(int mode,int map,int pos,boolean first){
        Engine.State s=new Engine.State();
        s.mode=mode;s.map=map;s.pickPos=pos;s.teamFirst=first;return s;}
    static Map<String,fr.tristan.brawldraft.Collection.Info> coll(
            int trophies,String... names){
        Map<String,fr.tristan.brawldraft.Collection.Info> m=new HashMap<>();
        for(String n:names){
            fr.tristan.brawldraft.Collection.Info i=
                new fr.tristan.brawldraft.Collection.Info();
            i.power=11;i.hyper=1;i.buffies=3;i.gears=2;i.stars=2;
            i.gadgets=2;i.trophies=trophies;m.put(n,i);}
        return m;}
    public static void main(String[] a)throws Exception{
        check("version 86",read("build.sh").contains("--version-code 86"));
        String ov=read("app/src/main/java/fr/tristan/brawldraft/OverlayService.java");
        String sr=read("app/src/main/java/fr/tristan/brawldraft/ScreenReader.java");
        String po=read("app/src/main/java/fr/tristan/brawldraft/Portraits.java");
        String en=read("app/src/main/java/fr/tristan/brawldraft/Engine.java");
        // Siege : pseudo des les bans + NEXT, son siege seulement
        check("pseudo OCR par ligne",sr.contains("playerName")
            &&sr.contains("Matcher.nameMatches"));
        check("NEXT pixel",po.contains("nextRow(Pix pix"));
        check("mySeat depuis sa ligne",ov.contains("seatForRow(d.allySeats,myRow)"));
        check("seatForRow",OverlayService.seatForRow(new int[]{1,4,5},1)==4);
        check("nameMatches prefixe clan",
            Matcher.nameMatches("BZ | SomePlayer","SomePlayer"));
        check("nameMatches autre joueur",
            !Matcher.nameMatches("relaxkaktus0","SomePlayer"));
        check("plus de picks autre siege",
            !ov.contains("Enemy seat \"+targetSeat")
            &&!ov.contains("Teammate seat"));
        check("siege inconnu attente",ov.contains("Your seat not read yet"));
        check("plus de suggestions coequipiers",
            !ov.contains("teammateSuggestions")
            &&!en.contains("teammateSuggestions(State"));
        // Ban present incertain : top 3 exclus, Melodie capture
        Matcher.Detected d=new Matcher.Detected();
        d.banPresent[1]=true;d.banUncertain[1]=true;
        d.banCands[1]=Arrays.asList("Melodie","Charlie","Gus","Rosa");
        Set<String> ex=OverlayService.uncertainExcluded(d,new HashSet<>());
        check("Melodie bannie incertaine exclue",ex.contains("Melodie")
            &&ex.contains("Charlie")&&ex.contains("Gus")
            &&!ex.contains("Rosa"));
        check("correction manuelle leve exclusion",
            !OverlayService.uncertainExcluded(d,
                new HashSet<>(Arrays.asList("Melodie")))
                .contains("Melodie"));
        check("ban verrouille par slot",ov.contains("banSlot[i]=neu"));
        check("meilleur candidat sous seuil retenu",
            po.contains("slot present (signe interdit"));
        // Pick locke incertain : meme regle
        Matcher.Detected d2=new Matcher.Detected();
        d2.allyLocked[0]=true;d2.allyUncertain[0]=true;
        d2.allyCands[0]=Arrays.asList("Bull","Rey","Hank");
        check("pick locke incertain exclu",
            OverlayService.uncertainExcluded(d2,new HashSet<>())
                .contains("Bull"));
        // Jamais reproposer : Melodie exclue des recos Kaboom siege 4
        Engine.State ks=st(2,2,4,true);ks.mySeat=4;ks.forMe=true;
        ks.allies.add("Chester");
        ks.enemies.addAll(Arrays.asList("Edgar","Nori"));
        ks.bans.addAll(Arrays.asList("Mr. P","Alli","Jessie"));
        ks.unavailable.addAll(ks.bans);ks.unavailable.addAll(ex);
        ks.pool=new HashSet<>(Arrays.asList("Colette","Melodie",
            "Surge","Lou","Colt","Emz","Rico","Edgar","Janet",
            "Sandy","Pam","Clancy","Draco"));
        List<Engine.Rec> kr=Engine.recommend(ks,3);
        boolean melodie=false;
        for(Engine.Rec r:kr)if(r.b.name.equals("Melodie"))melodie=true;
        check("Kaboom siege 4 sans Melodie",!melodie&&kr.size()==3);
        check("comptes coherents siege 4",Engine.coherentCounts(ks));
        ks.enemies.remove("Nori");
        check("comptes incoherents detectes",!Engine.coherentCounts(ks));
        // Build : myPick deterministe, prep ignoree, correction sa ligne
        check("myPick slot de sa ligne",
            ov.contains("allyLockedRow[myRow]"));
        check("frames prep ignorees identite",
            ov.contains("frames preparation ignorees"));
        check("correction allie pas son pick",
            ov.contains("if(i>=0&&i==myRow)myPick=newName"));
        // Maitrise : echelle 300-600, saison non joue, main 1000
        Engine.State ms=st(0,0,1,true);ms.forMe=true;ms.mySeat=1;
        check("prete saison inconnu -450",
            Engine.masteryPenalty(ms,"Edgar")==-450);
        ms.collection=coll(500,"Colette");
        check("500 trophees -225",
            Engine.masteryPenalty(ms,"Colette")==-225);
        check("absent collection -300",
            Engine.masteryPenalty(ms,"Surge")==-300);
        ms.collection=coll(1000,"Colette");
        check("main 1000 trophees 0",
            Engine.masteryPenalty(ms,"Colette")==0);
        ms.forMe=false;
        check("maitrise seulement pour lui",
            Engine.masteryPenalty(ms,"Edgar")==0);
        // Concentration first pick : Edgar prete non joue sort du top1
        Map<String,Integer> top1=new TreeMap<>();
        for(int mode=0;mode<6;mode++)for(int map=0;map<4;map++){
            Engine.State s=st(mode,map,1,true);
            s.mySeat=1;s.forMe=true;
            top1.merge(Engine.recommend(s,1).get(0).b.name,1,Integer::sum);}
        check("Edgar prete plus top1 partout",
            top1.getOrDefault("Edgar",0)==0);
        // Collection hors heuristique 100-300
        Engine.State cs=st(5,0,6,false);cs.forMe=true;
        fr.tristan.brawldraft.Collection.Info bad=
            new fr.tristan.brawldraft.Collection.Info();
        bad.hyper=0;bad.buffies=0;bad.gears=0;bad.stars=0;bad.gadgets=0;
        cs.collection=new HashMap<>();cs.collection.put("Colette",bad);
        check("penalite collection KO plafonnee 300",
            Engine.collectionPenalty(cs,"Colette")==-300);
        cs.mode=0;
        check("penalite collection echelle reelle",
            Engine.collectionPenalty(cs,"Colette")<=-200);
        // Blend par siege cible, pas par comptes lus
        double[] b1=SeasonStats.blendParamsForSeat(true,1);
        double[] b4=SeasonStats.blendParamsForSeat(true,4);
        double[] b6=SeasonStats.blendParamsForSeat(false,6);
        check("blend siege 1",b1[0]==0&&b1[1]==0.12);
        check("blend siege 4",b4[0]==0.25&&b4[2]==2800);
        check("blend siege 6",b6[0]==0.38&&b6[1]==0);
        // Elo absent rang connu n'ecrase pas LEVEL
        SeasonStats.setLevelFromElo(5539);
        double lv=SeasonStats.LEVEL;
        SeasonStats.setLevelFromRankName("Mythic III");
        check("LEVEL elo garde malgre rang",SeasonStats.LEVEL==lv
            &&Math.abs(lv-15.078)<0.01);
        SeasonStats.LEVEL=15;
        // Pool personnel vide alerte
        check("alerte pool vide",ov.contains("Your pool is empty"));
        // Trophees importes et persistes
        String api=read("app/src/main/java/fr/tristan/brawldraft/ApiImport.java");
        String col=read("app/src/main/java/fr/tristan/brawldraft/Collection.java");
        check("trophees import",api.contains("Json.num(b,\"trophies\""));
        check("trophees persistes",col.contains("i.trophies"));
        // Aucun service accessibilite, meme certificat via build
        String man=read("app/src/main/AndroidManifest.xml");
        check("pas accessibilite",!man.contains("ACCESSIBILITY"));
        check("meme keystore",read("build.sh").contains("--ks debug.keystore"));
        System.out.println(fail==0?"ALL OK":fail+" FAIL");
        if(fail>0)System.exit(1);
    }
}
