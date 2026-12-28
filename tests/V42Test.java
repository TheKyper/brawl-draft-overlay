import fr.tristan.brawldraft.*;
import java.util.*;
/** V42 : noms des brawlers en anglais (demande Tristan 28 déc. 2026 :
 *  « Change le nom des brawlers en anglais dans l'app »). Roster
 *  vérifié caractère par caractère sur la liste publiée anglaise
 *  (wiki Category:Brawlers, 111 brawlers, consultée le 28 déc. 2026 ;
 *  Buzz Lightyear, temporaire retiré, n'en fait pas partie). Le jeu
 *  en français localise certains noms : reconnus à la lecture OCR et
 *  dans les données stockées, convertis et affichés en anglais. */
public class V42Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        String[] official={"8-Bit","Alli","Amber","Angelo","Ash","Barley",
            "Bea","Belle","Berry","Bibi","Bo","Bolt","Bonnie","Brock",
            "Bull","Buster","Buzz","Byron","Carl","Charlie","Chester",
            "Chuck","Clancy","Colette","Colt","Cordelius","Cosmo","Crow",
            "Damian","Darryl","Doug","Draco","Dynamike","Edgar",
            "El Primo","Emz","Eve","Fang","Finx","Frank","Gale","Gene",
            "Gigi","Glowy","Gray","Griff","Grom","Gus","Hank","Jacky",
            "Jae-yong","Janet","Jessie","Juju","Kaze","Kenji","Kit",
            "Larry & Lawrie","Leon","Lily","Lola","Lou","Lumi","Maisie",
            "Mandy","Max","Meeple","Meg","Melodie","Mico","Mina","Moe",
            "Mortis","Mr. P","Najia","Nani","Nita","Nori","Ollie","Otis",
            "Pam","Pearl","Penny","Pierce","Piper","Poco","R-T","Rey",
            "Rico","Rosa","Ruby","Ruffs","Sam","Sandy","Shade","Shelly",
            "Sirius","Spike","Sprout","Squeak","Starr Nova","Stu","Surge",
            "Tara","Thunder Frogs","Tick","Trunk","Vince","Wendy",
            "Willow","Ziggy"};
        Set<String> want=new HashSet<>(Arrays.asList(official));
        Set<String> got=new HashSet<>();
        for(Data.B b:Data.ALL)got.add(b.name);
        check("111 brawlers",Data.ALL.size()==111&&official.length==111);
        check("roster = noms officiels anglais, caractère par caractère",
            got.equals(want));
        // Français du jeu -> anglais affiché.
        String[][] fr={{"Ambre","Amber"},{"Bartaba","Barley"},{"Béa","Bea"},
            {"Billie","Bibi"},{"Corbac","Crow"},{"D'jinn","Gene"},
            {"El Costo","El Primo"},{"Eliz@","Emz"},{"Émeri","Sandy"},
            {"Gaël","Gale"},{"Jae-Yong","Jae-yong"},{"Léon","Leon"},
            {"Médor","Ruffs"},{"Colonel Médor","Ruffs"},
            {"Melody","Melodie"},{"Monsieur M.","Mr. P"},
            {"Polly","Piper"},{"Ricochet","Rico"},{"Wally","Sprout"},
            {"A.R.K.A.D.","8-Bit"},{"Barry","Berry"}};
        boolean conv=true;
        for(String[] e:fr)if(!e[1].equals(Data.englishName(e[0])))conv=false;
        check("noms français convertis en anglais",conv);
        check("nom anglais inchangé","Crow".equals(Data.englishName("Crow"))
            &&"Mr. P".equals(Data.englishName("MR. P"))
            &&"Larry & Lawrie".equals(Data.englishName("LARRY & LAWRIE")));
        check("inconnu inchangé","ZZZ".equals(Data.englishName("ZZZ")));
        // Lecture OCR d'un écran en français : alias vers l'anglais.
        List<Matcher.Word> words=Arrays.asList(
            new Matcher.Word("CORBAC",0.15f,0.30f),
            new Matcher.Word("AMBRE",0.15f,0.80f));
        Matcher.Detected d=Matcher.detect(words);
        check("OCR Corbac lu Crow (allié)",d.allies.contains("Crow"));
        check("OCR Ambre lu Amber (ennemi)",d.enemies.contains("Amber"));
        // Historique stocké en français : bonus sous le nom anglais.
        List<String> hist=new ArrayList<>();
        for(int i=0;i<6;i++)hist.add(i+"|Gem Grab|Double Swoosh|Corbac|W||");
        Map<String,Double> bonus=History.bonus(hist,"Gem Grab","Double Swoosh");
        check("historique Corbac compté pour Crow",bonus.containsKey("Crow"));
        // Import API : casse API et nom français donnent l'anglais.
        check("API CROW -> Crow","Crow".equals(ApiImport.canonical("CROW")));
        check("API Corbac -> Crow","Crow".equals(ApiImport.canonical("Corbac")));
        // Classes affichées en anglais.
        check("classes en anglais","Thrower".equals(Data.CLASS_EN[0])
            &&"Support".equals(Data.CLASS_EN[6]));
        System.out.println(fail==0?"ALL OK":fail+" FAIL");
        if(fail>0)System.exit(1);
    }
}
