package fr.tristan.brawldraft;

import java.util.*;

/**
 * Données éditables. Meta datée fin décembre 2026 (voir README).
 * Classes de draft selon BobbyBS : THROWER, SPACE (space maker), ANTI (anti-tank),
 * CONTROL, SNIPER, TANK, SUPPORT. Le score meta est une estimation éditoriale
 * croisant les sources citées dans le README, pas une stat officielle.
 */
public class Data {
    /** Version/label des données actives (embarquées ou distantes, v4). */
    public static long dataVersion=20270102L;
    public static String dataLabel="meta fin décembre 2026 (embarquée)";
    public static final int THROWER=0, SPACE=1, ANTI=2, CONTROL=3, SNIPER=4, TANK=5, SUPPORT=6;
    public static final String[] CLASS_EN={"Thrower","Space maker","Anti-tank","Control","Sniper","Tank","Support"};
    /** Ancien nom du tableau, gardé pour compatibilité. */
    public static final String[] CLASS_FR=CLASS_EN;

    public static class B {
        public final String name; public final int cls; public final int meta;
        B(String n,int c,int m){name=n;cls=c;meta=m;}
    }

    public static String[] MODES={"Gem Grab","Brawl Ball","Heist","Hot Zone","Bounty","Knockout"};
    // Maps ranked saison en cours (4 par mode), type: 0 ouvert, 1 mixte, 2 fermé/bushy
    public static String[][] MAPS={
        {"Double Swoosh","Gem Fort","Hard Rock Mine","Undermine"},
        {"Center Stage","Pinball Dreams","Sneaky Fields","Triple Dribble"},
        {"Bridge Too Far","Hot Potato","Kaboom Canyon","Safe Zone"},
        {"Dueling Beetles","Open Business","Parallel Plays","Ring of Fire"},
        {"Dry Season","Hideout","Layer Cake","Shooting Star"},
        {"Belle's Rock","Flaring Phoenix","New Horizons","Out in the Open"}};
    public static int[][] MAP_TYPE={
        {2,1,2,2},{1,2,2,1},{0,2,1,0},{1,1,1,2},{0,1,1,0},{1,1,0,0}};

    private static final Object[][] RAW={
        // Anti-tanks
        {"Surge",ANTI,97},{"Lou",ANTI,96},{"Colette",ANTI,93},{"Otis",ANTI,80},{"Chester",ANTI,95},
        {"Crow",ANTI,69},{"Colt",ANTI,96},{"Emz",ANTI,89},{"Cordelius",ANTI,75},{"Spike",ANTI,91},
        {"R-T",ANTI,76},{"Bea",ANTI,78},{"Griff",ANTI,85},{"Clancy",ANTI,69},{"Gale",ANTI,88},
        {"Maisie",ANTI,74},{"Shelly",ANTI,73},
        // Control
        {"Mr. P",CONTROL,89},{"Bo",CONTROL,78},{"Jessie",CONTROL,66},{"Janet",CONTROL,83},
        {"Rico",CONTROL,97},{"Amber",CONTROL,96},{"Nita",CONTROL,72},{"Gene",CONTROL,78},
        {"Sandy",CONTROL,67},{"8-Bit",CONTROL,86},{"Lumi",CONTROL,81},{"Stu",CONTROL,92},
        {"Leon",CONTROL,75},{"Squeak",CONTROL,88},{"Penny",CONTROL,79},
        // Snipers / ranged
        {"Vince",SNIPER,94},{"Mandy",SNIPER,92},{"Belle",SNIPER,83},{"Angelo",SNIPER,88},
        {"Brock",SNIPER,95},{"Pierce",SNIPER,87},{"Piper",SNIPER,92},{"Pearl",SNIPER,83},
        {"Byron",SNIPER,83},{"Gus",SNIPER,88},
        // Throwers
        {"Juju",THROWER,77},{"Tick",THROWER,70},{"Sirius",THROWER,84},{"Larry & Lawrie",THROWER,77},
        {"Berry",THROWER,81},{"Barley",THROWER,80},{"Willow",THROWER,79},{"Ziggy",THROWER,73},
        {"Dynamike",THROWER,71},{"Sprout",THROWER,82},{"Grom",THROWER,62},
        // Space makers
        {"Melodie",SPACE,98},{"Chuck",SPACE,86},{"Nori",SPACE,90},{"Edgar",SPACE,91},
        {"Mortis",SPACE,92},{"Alli",SPACE,83},{"Kenji",SPACE,77},{"Shade",SPACE,77},
        {"Kaze",SPACE,84},{"Fang",SPACE,75},{"Darryl",SPACE,75},{"Buzz",SPACE,79},
        {"Lily",SPACE,75},{"Mico",SPACE,76},{"Moe",SPACE,82},
        // Tanks
        {"El Primo",TANK,81},{"Hank",TANK,81},{"Bibi",TANK,77},{"Bolt",TANK,80},
        {"Ash",TANK,80},{"Buster",TANK,70},{"Frank",TANK,72},{"Draco",TANK,72},
        {"Trunk",TANK,69},{"Damian",TANK,69},{"Bull",TANK,79},{"Rosa",TANK,74},
        {"Ollie",TANK,75},{"Jacky",TANK,60},
        // Support
        {"Max",SUPPORT,86},{"Kit",SUPPORT,73},{"Wendy",SUPPORT,68},{"Poco",SUPPORT,69},
        {"Pam",SUPPORT,63},{"Doug",SUPPORT,77},
        // Ajout v12 : 23 brawlers manquants, kits vérifiés wiki + meta BrawlLab 27 déc. 2026
        {"Bonnie",SNIPER,73},{"Carl",CONTROL,81},{"Charlie",CONTROL,75},{"Cosmo",CONTROL,74},
        {"Eve",SNIPER,71},{"Finx",CONTROL,75},{"Gigi",SPACE,79},{"Glowy",SUPPORT,76},
        {"Gray",SUPPORT,89},{"Jae-yong",SUPPORT,68},{"Lola",ANTI,69},{"Meeple",CONTROL,76},
        {"Meg",TANK,68},{"Mina",SPACE,89},{"Najia",CONTROL,87},{"Nani",SNIPER,81},
        {"Rey",SNIPER,84},{"Ruby",CONTROL,84},{"Ruffs",SUPPORT,78},{"Sam",SPACE,62},
        {"Starr Nova",SPACE,88},{"Tara",CONTROL,73},{"Thunder Frogs",THROWER,86},
    };

    public static final List<B> ALL=new ArrayList<>();
    public static final Map<String,B> BY_NAME=new HashMap<>();
    static{ for(Object[] r:RAW){ B b=new B((String)r[0],(Integer)r[1],(Integer)r[2]); ALL.add(b); BY_NAME.put(b.name,b);} }

    /**
     * Noms affichés en anglais (demande Tristan 28 déc. 2026 : « Change
     * le nom des brawlers en anglais dans l'app »). Le roster ci-dessus
     * est déjà le nom officiel anglais, vérifié caractère par caractère
     * sur la liste publiée (wiki Category:Brawlers, 111 brawlers,
     * 28 déc. 2026). Le jeu en français localise certains noms
     * (Ambre, Corbac, Bartaba...) : ils sont reconnus à la lecture et
     * dans les données stockées, mais toujours convertis et affichés
     * en anglais.
     */
    private static final Map<String,String> FR_TO_EN=new HashMap<>();
    static{
        String[][] fr={{"Ambre","Amber"},{"Bartaba","Barley"},{"Béa","Bea"},
            {"Billie","Bibi"},{"Corbac","Crow"},{"D'jinn","Gene"},
            {"El Costo","El Primo"},{"Eliz@","Emz"},{"Émeri","Sandy"},
            {"Gaël","Gale"},{"Jae-Yong","Jae-yong"},{"Léon","Leon"},
            {"Médor","Ruffs"},{"Colonel Médor","Ruffs"},
            {"Melody","Melodie"},{"Monsieur M.","Mr. P"},
            {"Polly","Piper"},{"Ricochet","Rico"},{"Wally","Sprout"},
            {"A.R.K.A.D.","8-Bit"},{"Barry","Berry"}};
        for(String[] e:fr)FR_TO_EN.put(normName(e[0]),e[1]);
    }
    private static String normName(String s){
        return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}","").toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]","");
    }
    /** Nom officiel anglais d'un brawler, quelle que soit la langue
     *  d'origine (français du jeu, ancienne orthographe, casse API).
     *  Renvoie l'entrée inchangée si elle n'est pas reconnue. */
    public static String englishName(String name){
        if(name==null)return null;
        String n=normName(name);
        String fr=FR_TO_EN.get(n);
        if(fr!=null)return fr;
        for(B b:ALL)if(normName(b.name).equals(n))return b.name;
        return name;
    }

    /** Tops par mode recalibrés le 28 déc. 2026 sur les essais deepdraft (voir README v23). */
    public static String[][] MODE_TOP={
        {"Chester", "Surge", "Rico", "Lou", "Melodie", "Amber", "Stu", "Mortis", "Spike", "Janet", "Vince", "Gale"},
        {"Rico", "Surge", "Chester", "Lou", "Amber", "Stu", "Melodie", "Spike", "Colt", "Vince", "Emz", "Edgar"},
        {"Colt", "Colette", "Melodie", "Nori", "Amber", "Brock", "8-Bit", "Rico", "Kaze", "Angelo", "Surge", "Lou"},
        {"Surge", "Amber", "Melodie", "Chester", "Lou", "Stu", "Vince", "Spike", "Emz", "Chuck", "Gale", "Rico"},
        {"Brock", "Melodie", "Mandy", "Piper", "Mortis", "Mina", "Gray", "Najia", "Vince", "Lou", "Amber", "Surge"},
        {"Brock", "Mandy", "Piper", "Gray", "Rico", "Najia", "Vince", "Melodie", "Mina", "Lou", "Angelo", "Edgar"}};

    /** Tops par map (v12), clé "mode|map". Stats ranked récentes, voir README.
     *  Vide pour une map = seul le top du mode s'applique. */
    public static final Map<String,String[]> MAP_TOP=new HashMap<>();
    private static void mt(String mode,String map,String... names){
        MAP_TOP.put(mode+"|"+map,names);
    }
    static{
        // Stats ranked fin déc. 2026 : TrophyCoach par map (19 nov.-16 déc.)
        // + StarrStats 26 déc. + Draft Lookout 20-27 déc. (voir README v12).
        mt("Gem Grab","Double Swoosh","Chester","Surge","Lou","Amber","Melodie","Stu","Spike","Emz");
        mt("Gem Grab","Gem Fort","Rico","Surge","Chester","Lou","Melodie","Amber","Mortis","Stu");
        mt("Gem Grab","Hard Rock Mine","Surge","Rico","Chester","Lou","Melodie","Amber","Stu","Mortis");
        mt("Gem Grab","Undermine","Chester","Rico","Surge","Lou","Melodie","Amber","Stu","Mortis");
        mt("Brawl Ball","Center Stage","Rico","Chester","Surge","Lou","Amber","Spike","Melodie","Colt");
        mt("Brawl Ball","Pinball Dreams","Rico","Surge","Chester","Lou","Stu","Melodie","Amber","Colt");
        mt("Brawl Ball","Sneaky Fields","Rico","Surge","Chester","Lou","Amber","Spike","Emz","Stu");
        mt("Brawl Ball","Triple Dribble","Rico","Surge","Lou","Chester","Melodie","Stu","Amber","Spike");
        mt("Heist","Bridge Too Far","Colt","Colette","Melodie","Brock","Piper","8-Bit","Nori","Amber");
        mt("Heist","Hot Potato","Colt","Melodie","Colette","Rico","Surge","Nori","Amber","Lou");
        mt("Heist","Kaboom Canyon","Colt","Colette","Melodie","Amber","Nori","8-Bit","Brock","Angelo");
        mt("Heist","Safe Zone","Colt","Colette","Melodie","Brock","8-Bit","Nori","Amber","Angelo");
        mt("Hot Zone","Dueling Beetles","Surge","Amber","Chester","Melodie","Lou","Stu","Emz","Spike");
        mt("Hot Zone","Open Business","Surge","Amber","Chester","Stu","Melodie","Lou","Emz","Spike");
        mt("Hot Zone","Parallel Plays","Surge","Melodie","Lou","Chester","Amber","Stu","Juju","Nori");
        mt("Hot Zone","Ring of Fire","Surge","Amber","Chester","Melodie","Lou","Rico","Colette","Vince");
        mt("Bounty","Dry Season","Brock","Mandy","Melodie","Mortis","Piper","Mina","Lou","Najia");
        mt("Bounty","Hideout","Brock","Piper","Melodie","Mandy","Mortis","Mina","Max","Najia");
        mt("Bounty","Layer Cake","Brock","Mandy","Surge","Melodie","Rico","Mortis","Lou","Amber");
        mt("Bounty","Shooting Star","Piper","Brock","Melodie","Mandy","Angelo","Gray","Mina","Najia");
        mt("Knockout","Belle's Rock","Brock","Rico","Mandy","Gray","Piper","Najia","Vince","Edgar");
        mt("Knockout","Flaring Phoenix","Brock","Mandy","Gray","Piper","Edgar","Lou","Vince","Najia");
        mt("Knockout","New Horizons","Brock","Piper","Mandy","Gray","Colt","Melodie","Rico","Mina");
        mt("Knockout","Out in the Open","Piper","Brock","Mandy","Angelo","Pearl","Najia","Vince","Mina");
    }
    public static String[] mapTop(int mode,int map){
        if(mode<0||map<0||mode>=MODES.length||map>=MAPS[mode].length)return null;
        return MAP_TOP.get(MODES[mode]+"|"+MAPS[mode][map]);
    }


    /** Profils de lanes par map (v14). Chaque map ranked se joue en 3 lanes :
     *  mid (objectif, control/sniper/support qui aide les deux sides) et deux
     *  sides (duelistes, agro, tanks, anti-aggro selon terrain). Sources :
     *  guides lane par map Draft Lookout 20-27 déc. 2026, théorie 3 lanes
     *  AlexaPlaysGames "How to Draft" (YouTube), BobbyBS. Format :
     *  {mid picks, side picks, libellé mid, libellé side}. */
    public static final Map<String,String[][]> LANES=new HashMap<>();
    private static void ln(String mode,String map,String[] mid,String[] side,String midFr,String sideFr){
        LANES.put(mode+"|"+map,new String[][]{mid,side,{midFr},{sideFr}});
    }
    static{
        ln("Gem Grab","Double Swoosh",new String[]{"Mr. P","Bo","Spike","Janet"},new String[]{"Emz","Chester","Surge","Amber","Alli"},"scout, porteur de gemmes sûr","control des gros bushs, dive tardif");
        ln("Gem Grab","Gem Fort",new String[]{"8-Bit","Janet","Bo","Mr. P"},new String[]{"Surge","Emz","Lou","Rico","Chester"},"ancre de fort, porteur sûr","anti-tank des couloirs du fort");
        ln("Gem Grab","Hard Rock Mine",new String[]{"Janet","Bo","Mr. P"},new String[]{"Rico","Thunder Frogs","Surge","Emz","Mortis"},"porteur de gemmes, vision","couloirs murés, Rico et bushs d'aile");
        ln("Gem Grab","Undermine",new String[]{"Janet","Mr. P","Bo"},new String[]{"Surge","Rico","Alli","Amber"},"scout, porteur de gemmes sûr","dueliste de bush, anti-aggro d'aile");
        ln("Brawl Ball","Center Stage",new String[]{"Lou","Surge","Spike","Emz"},new String[]{"Otis","Chester","Rico","El Primo","Hank"},"control du carré d'herbe central","anti-tank d'herbe, punisher tardif");
        ln("Brawl Ball","Pinball Dreams",new String[]{"Melodie","Stu","Lou"},new String[]{"Thunder Frogs","Rico","Surge","El Primo","Bibi"},"mobilité ou freeze au centre","angles de murs, tank tardif");
        ln("Brawl Ball","Sneaky Fields",new String[]{"Lou","Surge","Chester"},new String[]{"Emz","Rico","Thunder Frogs","El Primo","Ash"},"freeze, anti-aggro mid","control de bush, tank d'herbe tardif");
        ln("Brawl Ball","Triple Dribble",new String[]{"Lou","Surge"},new String[]{"Thunder Frogs","Rico","Willow","Hank","El Primo"},"freeze des chokes d'acier","bully d'angle de mur, tank tardif");
        ln("Heist","Bridge Too Far",new String[]{"8-Bit","Colt","Brock"},new String[]{"Melodie","Nori","Colette","Jessie"},"ancre longue portée du pont","pression coffre, dégâts au coffre");
        ln("Heist","Hot Potato",new String[]{"Jessie","Berry","Colette"},new String[]{"Nori","Melodie","Nita","Chuck"},"défense et dégâts au coffre","pression coffre dans les bushs");
        ln("Heist","Kaboom Canyon",new String[]{"8-Bit","Angelo"},new String[]{"Nori","Colt","Melodie","Colette"},"ancre longue portée mid","couloirs de coffre, wall-break d'aile");
        ln("Heist","Safe Zone",new String[]{"8-Bit","Colt","Colette"},new String[]{"Angelo","Eve","Nori","Melodie","Chuck"},"ancre DPS du pont central","flanc d'eau, course au coffre");
        ln("Hot Zone","Dueling Beetles",new String[]{"Lou","Bo","Amber"},new String[]{"Thunder Frogs","Hank","Emz","Surge","Chuck"},"freeze, ancre de zone","control des portes de choke");
        ln("Hot Zone","Open Business",new String[]{"Chuck","Bo","Lou"},new String[]{"Tick","Surge","Emz","Hank"},"ancre de zone, pression","control d'entrée, anti-aggro");
        ln("Hot Zone","Parallel Plays",new String[]{"Juju","Lou","R-T"},new String[]{"Hank","Surge","Chuck","Bo"},"ancre de zone d'acier","pression de zone, dueliste");
        ln("Hot Zone","Ring of Fire",new String[]{"Bo","Chuck","Draco"},new String[]{"Amber","8-Bit","Alli","Starr Nova"},"ancre de zone ouverte","DPS ouvert, control des bushs latéraux");
        ln("Bounty","Dry Season",new String[]{"Mr. P","Mandy","Brock","Angelo"},new String[]{"Vince","Thunder Frogs","Max","Mina"},"sniper ou spawner mid","scaler derrière cover, flank Blue Star");
        ln("Bounty","Hideout",new String[]{"Mr. P","Mandy","Najia","Angelo"},new String[]{"Thunder Frogs","Vince","Brock","Gray"},"sniper ou spawner mid","control des poches murées, anti-sniper");
        ln("Bounty","Layer Cake",new String[]{"Mandy","Piper","Surge"},new String[]{"Brock","Angelo","Mr. P","Edgar","Mortis"},"ancre de choke longue portée","wall-break, aggro tardif");
        ln("Bounty","Shooting Star",new String[]{"Mandy","Piper","Brock"},new String[]{"Angelo","Nani","Rey","Mr. P","Max"},"sniper principal mid","marksman latéral, drain d'ammo");
        ln("Knockout","Belle's Rock",new String[]{"Brock","Mr. P","Mandy","Pearl"},new String[]{"Tick","Edgar","Angelo","Belle"},"ancre longue portée mid","pression de rochers, dive tardif");
        ln("Knockout","Flaring Phoenix",new String[]{"Brock","Mr. P","Pearl"},new String[]{"Edgar","Tick","Angelo","Mandy"},"ancre mid","flank, dive tardif");
        ln("Knockout","New Horizons",new String[]{"Mr. P","Vince","Thunder Frogs"},new String[]{"Brock","Mandy","Rey","Pearl","Edgar"},"spawner, control de cover","marksman de couloir, anti-dive");
        ln("Knockout","Out in the Open",new String[]{"Mr. P","Mandy","Piper"},new String[]{"Angelo","Rey","Brock","Pearl"},"sniper ou spawner mid","marksman ouvert, closer anti-dive");
    }
    public static String[][] lanes(int mode,int map){
        if(mode<0||map<0||mode>=MODES.length||map>=MAPS[mode].length)return null;
        return LANES.get(MODES[mode]+"|"+MAPS[mode][map]);
    }
    /** Lane naturelle d'un brawler sur cette map : 0 mid, 1 side, -1 les deux/aucune. */
    public static int laneOf(int mode,int map,String name){
        String[][] l=lanes(mode,map); if(l==null)return -1;
        boolean mid=false,side=false;
        for(String n:l[0])if(n.equals(name))mid=true;
        for(String n:l[1])if(n.equals(name))side=true;
        if(mid&&side)return -1;
        if(mid)return 0; if(side)return 1;
        B b=BY_NAME.get(name); if(b==null)return -1;
        // Archétype générique 3 lanes : control/sniper/support au mid,
        // tank/space maker en side, anti-tank et thrower flexibles.
        if(b.cls==CONTROL||b.cls==SNIPER||b.cls==SUPPORT)return 0;
        if(b.cls==TANK||b.cls==SPACE)return 1;
        return -1;
    }

    /** Dégâts au coffre (Heist), estimation éditoriale. */
    public static final Set<String> SAFE_DMG=new HashSet<>(Arrays.asList(
        "Colt","Melodie","Nori","Chuck","Jessie","8-Bit","Bibi","Berry","Bull","Colette","Brock","Rico","Wendy","Bonnie","Lola","Meg","Sam","Starr Nova","Thunder Frogs","Eve"));

    /** Counters spécifiques connus (clé bat les valeurs). */
    public static final Map<String,Set<String>> COUNTERS=new HashMap<>();
    private static void cnt(String a,String... bs){ COUNTERS.put(a,new HashSet<>(Arrays.asList(bs))); }
    static{
        cnt("Lou","Edgar","Mortis","El Primo","Bibi","Fang","Bull");
        cnt("Surge","Edgar","Mortis","El Primo","Hank");
        cnt("Colette","El Primo","Hank","Frank","Ash","Bibi","Chuck");
        cnt("Chester","Edgar","Mortis","El Primo");
        cnt("Gale","Edgar","Mortis","El Primo","Fang");
        cnt("Emz","Edgar","Mortis","El Primo","Hank");
        cnt("Shelly","Edgar","Mortis","Bull","El Primo");
        cnt("Jacky","Bull","El Primo","Mortis","Edgar");
        cnt("Buzz","Tick","Barley","Dynamike","Sprout","Piper");
        cnt("Edgar","Tick","Barley","Dynamike","Piper","Mandy","Sprout","Byron");
        cnt("Mortis","Tick","Barley","Dynamike","Piper","Mandy","Sprout","Mr. P");
        cnt("Alli","Tick","Piper","Mandy","Mr. P");
        cnt("Belle","Frank","El Primo","Hank","Byron");
        cnt("Brock","Tick","Barley","Dynamike","Sprout");
        cnt("Gene","Piper","Mandy","Tick");
        cnt("Cordelius","El Primo","Hank","Edgar","Kit");
        cnt("Otis","Edgar","Mortis","Melodie","El Primo");
        cnt("Crow","El Primo","Hank","Ash");
        cnt("Amber","El Primo","Hank","Bibi");
        cnt("Rico","El Primo","Hank","Frank");
        cnt("Spike","El Primo","Hank","Frank");
        cnt("Bull","Edgar","Mortis","El Primo");
        cnt("El Primo","Edgar","Mortis","Stu","Rico");
        cnt("Stu","Edgar","Mortis","El Primo");
        cnt("Max","Edgar","Mortis");
        cnt("Kit","Tick","Piper");
        cnt("Mr. P","Piper","Mandy","Belle");
        cnt("Tick","Mr. P","Bo");
        cnt("Bo","Tick","Barley");
        cnt("Charlie","Edgar","Mortis","El Primo","Melodie");
        cnt("Tara","Edgar","Mortis","El Primo");
        cnt("Eve","El Primo","Hank","Frank");
        cnt("Carl","El Primo","Hank");
        cnt("Gray","Tick","Barley","Dynamike");
        cnt("Starr Nova","Tick","Piper","Mandy");
        cnt("Sam","Tick","Barley");
        cnt("Thunder Frogs","Piper","Mandy","Mr. P");
        cnt("Rey","Piper","Mandy");
        cnt("Ruby","Edgar","Mortis","El Primo");
        cnt("Bonnie","Piper","Mandy");
        cnt("Nani","Piper","Mandy","Belle");

    }


    /** Combinaisons connues (v15, demande Tristan). Format :
     *  {brawler A, brawler B, force, modes concernés (indices, vide = tous),
     *  explication courte}. Sources : top cheese combos Vatic nov. 2026
     *  (Gray+Doug, Gene+Kit, Kit+Darryl), synergies classiques Poco/Max/
     *  Byron + tank, Gene pull + burst, wall-break + sniper, stats combos
     *  par map fin déc. 2026 (Mr. P+Edgar). */
    public static final Object[][] COMBOS={
        {"Gray","Doug",22,"1,3,5","tp de Gray + revive et hyper de Doug, duo quasi intuable"},
        {"Gene","Kit",20,"4,5,0","pull de Gene, Kit charge son super sur la cible immobilisée"},
        {"Kit","Darryl",16,"4,5","heal de Kit sur Darryl shieldé, survie énorme en passif"},
        {"Gray","El Primo",16,"1,3,5","tp de Gray, El Primo débarque sur la backline"},
        {"Gray","Bull",15,"1,3","tp de Gray, Bull burst au corps à corps"},
        {"Gray","Frank",15,"1,3","tp de Gray, Frank stun dans leur camp"},
        {"Doug","El Primo",15,"1,3","revive de Doug sur le tank qui plonge"},
        {"Doug","Bull",14,"1,3","revive de Doug sur Bull agressif"},
        {"Poco","El Primo",16,"1,3,0","Poco double tank : heal qui annule le poke"},
        {"Poco","Bull",15,"1,3","Poco heal Bull qui avance sans mourir"},
        {"Poco","Frank",15,"1,3","Poco heal Frank, pression permanente"},
        {"Max","El Primo",15,"1,0,3","vitesse de Max, le tank colle l'objectif"},
        {"Max","Bull",14,"1,3","vitesse de Max, Bull inarrêtable en side"},
        {"Max","Mortis",14,"0,1,4","vitesse de Max, Mortis nettoie la backline"},
        {"Byron","El Primo",14,"1,5,0","heal longue portée de Byron sur le tank"},
        {"Berry","El Primo",13,"1,2,3","heal de Berry sur le tank, dégâts au coffre"},
        {"Kit","El Primo",14,"1,3","Kit accroché au tank, heal et dégâts"},
        {"Gene","Tara",15,"0,3,1","pull de Gene dans le vortex de Tara"},
        {"Gene","Surge",14,"0,1,3","pull de Gene, Surge burst la cible"},
        {"Colt","Bea",13,"4,5,2","Colt ouvre les murs, Bea snipe en ligne droite"},
        {"Brock","Piper",13,"4,5","Brock ouvre la map, Piper domine les angles"},
        {"Sandy","Mortis",13,"0,1,3","invisibilité de Sandy, Mortis plonge sans être vu"},
        {"Sandy","Edgar",13,"1,3,5","invisibilité de Sandy, Edgar dive gratuit"},
        {"Gus","Edgar",13,"5,4,1","bouclier de Gus sur Edgar qui dive"},
        {"8-Bit","Colt",12,"2,3","boost de dégâts 8-Bit, Colt fond le coffre"},
        {"Mr. P","Edgar",14,"5,4","porters de Mr. P drainent l'ammo, Edgar finit"},
        {"Edgar","Pearl",13,"5,4","Pearl poke, Edgar finit les cibles affaiblies"},
        {"Ruffs","El Primo",12,"1,3","power-up de Ruffs sur le tank"},
        {"Pam","El Primo",12,"1,3","station de Pam, tank qui ne recule pas"},
    };
    /** Hypercharges qui retournent une partie, par mode (v15).
     *  KO/Bounty : burst longue portée ; Brawl Ball : but ou défense ;
     *  Heist : dégâts au coffre ; GG/HZ : zone et survie. */
    public static final String[][] HYPER_MODE={
        {"Surge","Lou","Sandy","Gene","Max"},
        {"El Primo","Bibi","Frank","Mortis","Melodie","Doug"},
        {"Colt","Melodie","Chuck","Jessie","8-Bit","Berry"},
        {"Lou","Sandy","Amber","Chuck","Bo"},
        {"Mandy","Brock","Pearl","Gus","Belle"},
        {"Mandy","Brock","Pearl","Gus","Doug","Gray"}};

    // Spécificités par brawler (demandées par Tristan) : traits draft utiles.
    public static final int T_LONG=1,T_ANTI_ASSASSIN=2,T_BURST=4,T_SPAWNER=8,T_PIERCE=16,
        T_WALL_JUMP=32,T_WATER=64,T_WALL_BREAK=128,T_CC=256,T_HEAL=512,T_SHIELD=1024,
        T_INVIS=2048,T_ANTITANK=4096,T_SAFE=8192,T_ZONE=16384,T_ANTI_THROWER=32768,
        T_HYPER=65536,T_SINGLE=131072,T_DASH=262144;
    public static final Map<String,Integer> TRAITS=new HashMap<>();
    private static void tr(String n,int t){TRAITS.put(n,t);}
    static{
        int L=T_LONG,AA=T_ANTI_ASSASSIN,BU=T_BURST,SP=T_SPAWNER,PI=T_PIERCE,WJ=T_WALL_JUMP,
            WA=T_WATER,WB=T_WALL_BREAK,CC=T_CC,HE=T_HEAL,SH=T_SHIELD,IN=T_INVIS,AT=T_ANTITANK,
            SA=T_SAFE,ZO=T_ZONE,ATH=T_ANTI_THROWER,HY=T_HYPER,SI=T_SINGLE,DA=T_DASH;
        tr("Surge",AA|AT|DA|HY); tr("Lou",AA|CC|ZO|AT); tr("Colette",AT|SA|DA);
        tr("Otis",AA|CC|AT); tr("Chester",AA|BU|AT); tr("Crow",L|AA|CC);
        tr("Colt",L|SA|WB|AT); tr("Emz",AA|CC|ZO|PI); tr("Cordelius",AA|CC|DA|AT);
        tr("Spike",AT|ZO|PI); tr("R-T",L|AA|CC|SI); tr("Bea",L|AT|CC|SI);
        tr("Griff",AA|BU|AT|WB); tr("Clancy",AT|SA); tr("Gale",AA|CC|WB);
        tr("Maisie",AA|CC|DA); tr("Shelly",AA|BU|CC);
        tr("Mr. P",SP|ZO); tr("Bo",L|ZO|SP); tr("Jessie",SP|PI|SA|HY);
        tr("Janet",L|WJ|ZO); tr("Rico",PI|SA|AT); tr("Amber",AT|ZO|SA);
        tr("Nita",SP|ZO); tr("Gene",L|CC|HE); tr("Sandy",ZO|IN|CC);
        tr("8-Bit",SA|AT|ZO); tr("Lumi",CC|ZO|AA); tr("Stu",DA|AA|CC);
        tr("Leon",IN|DA|BU); tr("Squeak",ZO|CC); tr("Penny",SP|SA|ZO);
        tr("Vince",L|SP|HE); tr("Mandy",L|SI|HY); tr("Belle",L|SI|CC);
        tr("Angelo",L|WA|SI|DA); tr("Brock",L|WB|ATH|SA); tr("Pierce",L|PI|SI);
        tr("Piper",L|SI|DA|AA); tr("Pearl",L|SH|HY|AA); tr("Byron",L|HE|SI);
        tr("Gus",L|SH|CC); tr("Juju",WA|SP|ZO); tr("Tick",ZO|ATH);
        tr("Sirius",AT|ZO); tr("Larry & Lawrie",SP|ZO|SA); tr("Berry",HE|SA|ZO);
        tr("Barley",ZO|SA); tr("Willow",CC|AT); tr("Ziggy",ZO|CC);
        tr("Dynamike",BU|ZO|WJ); tr("Sprout",ZO|WB); tr("Grom",ZO|WB);
        tr("Melodie",DA|SA|SH); tr("Chuck",DA|SA|WJ); tr("Nori",DA|SA|WA);
        tr("Edgar",DA|WJ|ATH); tr("Mortis",DA|ATH|HE); tr("Alli",DA|IN|ATH);
        tr("Kenji",DA|ATH|SH); tr("Shade",DA|WJ|ATH); tr("Kaze",DA|IN|ATH);
        tr("Fang",DA|CC|ATH); tr("Darryl",DA|WA|BU); tr("Buzz",DA|CC|ATH|WA);
        tr("Lily",DA|IN|BU); tr("Mico",WJ|DA|ATH); tr("Moe",DA|BU|SA);
        tr("El Primo",DA|WJ|CC|SA); tr("Hank",ZO|SH); tr("Bibi",DA|CC|SA);
        tr("Bolt",DA|SH); tr("Ash",SP|DA); tr("Buster",SH|CC|DA);
        tr("Frank",CC|BU|SA); tr("Draco",DA|ZO); tr("Trunk",DA|ZO);
        tr("Damian",DA|CC); tr("Bull",BU|DA|SA|WB); tr("Rosa",SH|ZO);
        tr("Ollie",DA|CC|SH); tr("Jacky",AA|BU|ZO);
        tr("Max",DA|AA|HE); tr("Kit",DA|HE|IN); tr("Wendy",HE|SA|ZO);
        tr("Poco",HE|PI|CC); tr("Pam",HE|SP|ZO); tr("Doug",HE|BU);
        tr("Bonnie",L|BU|WJ|AA|SI|SA|HY); tr("Carl",L|PI|ZO|DA|AT|SH);
        tr("Charlie",L|CC|SP|HE|SI); tr("Cosmo",L|CC|ZO|AA);
        tr("Eve",L|WA|SP|WJ|HE|AT|ZO); tr("Finx",L|ZO|CC|DA);
        tr("Gigi",BU|DA|WJ|IN|HE); tr("Glowy",HE|CC|DA|AA);
        tr("Gray",L|DA|WB|CC|HE|SH|ATH|SI); tr("Jae-yong",L|PI|HE|DA|CC);
        tr("Lola",L|SP|DA|HE|SH|AT|SA); tr("Meeple",L|ZO|CC|AA|WA|SI);
        tr("Meg",L|CC|HE|SH|AT|SA|ZO); tr("Mina",BU|DA|CC|HE|AA);
        tr("Najia",PI|AT|SP|ZO|CC); tr("Nani",L|BU|WJ|WA|WB|CC|DA|SH|SI);
        tr("Rey",L|BU|CC|AA|SH|SI); tr("Ruby",L|PI|AT|ZO|CC|HE);
        tr("Ruffs",L|SP|WB|CC|HY); tr("Sam",BU|PI|CC|HE|DA|SA);
        tr("Starr Nova",PI|BU|HE|DA|WJ|SA|HY); tr("Tara",L|PI|BU|CC|WB|SP|HE|ZO);
        tr("Thunder Frogs",L|ZO|CC|WJ|WA|HE|BU|ATH|SA);

    }
    public static int traits(String n){ Integer t=TRAITS.get(n); return t==null?0:t; }
    public static boolean has(String n,int t){ return (traits(n)&t)!=0; }

}
