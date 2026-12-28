package fr.tristan.brawldraft;

import java.util.*;

/**
 * Correspondance floue OCR -> draft. Pur Java, testable sur JVM.
 * Zones (coordonnées normalisées 0..1, écran paysage) : haut = mode/map/bans,
 * colonne gauche = alliés, colonne droite = ennemis, centre ignoré
 * (grille de sélection = bruit). Heuristique assumée, correction en 1 tap.
 */
public class Matcher {
    public static class Word {
        public String text; public float x,y,w,h; // centre normalisé
        public Word(String t,float x,float y){text=t;this.x=x;this.y=y;}
        public Word(String t,float x,float y,float w,float h){
            text=t;this.x=x;this.y=y;this.w=w;this.h=h;}
    }
    public static class Detected {
        public int mode=-1, map=-1;
        public int nextSeat=-1; public Boolean teamFirst=null; // inférés des picks lus
        public boolean yourTurn=false; // « YOUR PICK TURN » lu en haut à gauche
        public int[] allySeats={-1,-1,-1}, enemySeats={-1,-1,-1}; // badges 1..6 lus
        public boolean[] allyFilled=new boolean[3], enemyFilled=new boolean[3];
        public boolean filledKnown=false; // occupation des slots (portraits)
        // V40 : un pick n'est confirmé que par le tick vert (Tristan,
        // 28 déc. 2026). allyFilled = portrait visible (pré-pick ou
        // locké), allyLocked = tick vert présent. allies/enemies ne
        // contiennent que les picks lockés ; les pré-picks sont dans
        // preAllies/preEnemies, jamais comptés comme picks.
        public boolean[] allyLocked=new boolean[3], enemyLocked=new boolean[3];
        public boolean banTurn=false; // « BAN A BRAWLER TURN » lu
        // V61 (video reelle Tristan, Gem Grab Undermine) : ecran
        // FINAL PREPARATION lu en haut a gauche. Sans ca, la lecture
        // de l'ecran de preparation (skins, aucun slot locke au
        // format draft) retombait en phase ban : WHAT TO BAN pendant
        // la preparation au lieu du build et des conseils.
        public boolean finalPrep=false;
        public LinkedHashSet<String> preAllies=new LinkedHashSet<>(),
            preEnemies=new LinkedHashSet<>();
        public LinkedHashSet<String> bans=new LinkedHashSet<>(),
            allies=new LinkedHashSet<>(), enemies=new LinkedHashSet<>();
        // V60 : nom par slot (ligne) pour identifier le brawler de
        // Tristan via son siege, sans appui manuel en preparation.
        public String[] allyBySlot=new String[3], enemyBySlot=new String[3];
        public List<String> raw=new ArrayList<>();
        // V63 : copie pour le resultat partiel rapide (bandeau lu),
        // pendant que la lecture complete continue en arriere-plan
        // sur l'objet d'origine sans course avec l'affichage.
        public Detected copy(){
            Detected d=new Detected();
            d.mode=mode;d.map=map;d.nextSeat=nextSeat;d.teamFirst=teamFirst;
            d.yourTurn=yourTurn;d.banTurn=banTurn;d.finalPrep=finalPrep;
            d.filledKnown=filledKnown;
            d.allySeats=allySeats.clone();d.enemySeats=enemySeats.clone();
            d.allyFilled=allyFilled.clone();d.enemyFilled=enemyFilled.clone();
            d.allyLocked=allyLocked.clone();d.enemyLocked=enemyLocked.clone();
            d.bans=new LinkedHashSet<>(bans);
            d.allies=new LinkedHashSet<>(allies);
            d.enemies=new LinkedHashSet<>(enemies);
            d.preAllies=new LinkedHashSet<>(preAllies);
            d.preEnemies=new LinkedHashSet<>(preEnemies);
            d.allyBySlot=allyBySlot.clone();d.enemyBySlot=enemyBySlot.clone();
            d.raw=new ArrayList<>(raw);
            return d;
        }
    }

    static String norm(String s){
        String t=java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}","").toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]","");
        // Confusions OCR fréquentes (0/O, 1/l) hors noms à chiffres (8-Bit)
        if(!t.startsWith("8"))t=t.replace('0','o').replace('1','l');
        t=t.replace('5','s'); // BU5TER lu pour BUSTER, A5H pour ASH
        return t;
    }
    /** Alias OCR / anciennes orthographes -> nom officiel (v8, audit noms). */
    static final Map<String,String> ALIASES=new HashMap<>();
    static{
        ALIASES.put("shroud","shade");   // Shade lu « Shroud » par l'OCR
        ALIASES.put("seryus","sirius"); ALIASES.put("serius","sirius");
        // Berry (thrower) lu « Barry » par l'OCR. Ne pas confondre avec
        // Wendy (support, brawler distinct) ni Barley (thrower).
        ALIASES.put("barry","berry");
        ALIASES.put("mrp","mrp"); ALIASES.put("elprimo","elprimo");
        ALIASES.put("larry","larrylawrie"); ALIASES.put("lawrie","larrylawrie");
        ALIASES.put("8bit","8bit"); ALIASES.put("rt","rt");
        // Jeu en français : noms localisés lus à l'écran, affichés en
        // anglais (v42, demande Tristan). Clé et valeur normalisées.
        ALIASES.put("ambre","amber"); ALIASES.put("bartaba","barley");
        ALIASES.put("billie","bibi"); ALIASES.put("corbac","crow");
        ALIASES.put("djinn","gene"); ALIASES.put("elcosto","elprimo");
        ALIASES.put("eliz","emz"); ALIASES.put("emeri","sandy");
        ALIASES.put("gael","gale"); ALIASES.put("medor","ruffs");
        ALIASES.put("melody","melodie"); ALIASES.put("monsieurm","mrp");
        ALIASES.put("polly","piper"); ALIASES.put("ricochet","rico");
        ALIASES.put("wally","sprout"); ALIASES.put("arkad","8bit");
    }
    static int lev(String a,String b){
        int[] d=new int[b.length()+1];
        for(int j=0;j<=b.length();j++)d[j]=j;
        for(int i=1;i<=a.length();i++){int prev=d[0];d[0]=i;
            for(int j=1;j<=b.length();j++){int t=d[j];
                d[j]=Math.min(Math.min(d[j]+1,d[j-1]+1),prev+(a.charAt(i-1)==b.charAt(j-1)?0:1));prev=t;}}
        return d[b.length()];
    }
    /** Score 0..100, 0 = pas de match. */
    static int matchScore(String ocr,String target){
        String a=norm(ocr),b=norm(target);
        if(a.equals(b)&&a.length()>=2)return 100;
        if(b.equals(ALIASES.get(a)))return 95;
        if(a.length()<3||b.length()<3)return 0;
        if(b.startsWith(a)&&a.length()>=4)return 85;
        // Nom collé à un chiffre ou un symbole lu en plus (SHELLY11, BULL.)
        if(a.contains(b)&&b.length()>=4)return 82;
        if(b.contains(a)&&a.length()>=4)return 80;
        int d=lev(a,b);
        // v17 : tolérance relevée, les noms de collection sont stylisés.
        // L'ambiguïté est gérée par la marge meilleur/deuxième dans
        // detectCollection, pas en refusant tout nom court imparfait.
        // v19 : noms courts (Ash, Max, Eve, Bull, Hank) tolèrent 1 erreur,
        // sinon un seul caractère stylisé mal lu les faisait disparaître
        // du scan (78/111 enregistrés). La marge meilleur/deuxième dans
        // detectCollection écarte les confusions.
        int tol=b.length()>=8?3:(b.length()>=6?2:1);
        if(d<=tol)return 90-d*10;
        return 0;
    }

    public static Detected detect(List<Word> words){
        Detected out=new Detected();
        for(Word w:words)out.raw.add(w.text);
        // Mode + map : noms EN et FR (le jeu peut être en français),
        // cherchés partout (la bannière n'est pas toujours en haut).
        String[][] aliases={{"Gem Grab","Razzia de gemmes","Pique-Gema"},
            {"Brawl Ball","Fute-Brawl"},
            {"Heist","Braquage","Roubo"},
            {"Hot Zone","Zone réservée","Zona Estratégica"},
            {"Bounty","Chasse aux étoiles","Caça-Estrelas"},
            {"Knockout","Hors-jeu","Nocaute"}};
        int bestModeScore=0;
        for(int m=0;m<Data.MODES.length&&m<aliases.length;m++)
            for(String a:aliases[m]){
                int sc=phraseScore(words,a);
                if(sc>bestModeScore){bestModeScore=sc;out.mode=m;}
            }
        if(bestModeScore<70)out.mode=-1;
        // Map : si le mode n'a pas été lu, une map reconnue le donne.
        int bestMap=0,bestMapMode=-1,bestMapIdx=-1;
        for(int m=0;m<Data.MAPS.length;m++)
            for(int i=0;i<Data.MAPS[m].length;i++){
                int sc=phraseScore(words,Data.MAPS[m][i]);
                if(sc>bestMap){bestMap=sc;bestMapMode=m;bestMapIdx=i;}
            }
        if(bestMap>=70&&(out.mode<0||bestMapMode==out.mode)){
            out.mode=bestMapMode;out.map=bestMapIdx;
        }
        // Brawlers par zone, meilleur score par nom
        Map<String,Integer> banSc=new HashMap<>(),allySc=new HashMap<>(),eneSc=new HashMap<>();
        for(int i=0;i<words.size();i++){
            Word w=words.get(i);
            String cand=w.text;
            String pair=i+1<words.size()?w.text+" "+words.get(i+1).text:null;
            for(Data.B b:Data.ALL){
                int sc=Math.max(matchScore(cand,b.name),
                    pair==null||!b.name.contains(" ")?0:matchScore(pair,b.name));
                if(sc<70)continue;
                // Zones calibrées sur capture réelle (27 déc. 2026) :
                // panneau gauche = alliés en haut, ennemis en bas (rouge),
                // droite = grille de sélection en portraits sans noms.
                // Les picks/bans n'ont pas de nom en texte : portraits.
                Map<String,Integer> zone;
                if(w.x<0.34f&&w.y>=0.11f&&w.y<0.70f)zone=allySc;
                else if(w.x<0.34f&&w.y>=0.70f)zone=eneSc;
                else continue; // grille de droite = bruit (MAX, BANNED, classes)
                if(sc>zone.getOrDefault(b.name,0))zone.put(b.name,sc);
            }
        }
        fill(out.bans,banSc,6);fill(out.allies,allySc,3);fill(out.enemies,eneSc,3);
        out.allies.removeAll(out.bans);out.enemies.removeAll(out.bans);
        out.enemies.removeAll(out.allies);
        parseSeats(words,out);
        // V54 (capture Tristan : pseudo « Nani | M!G3R » lu comme
        // pick allié) : en phase ban, aucun pick n'est locké, les
        // noms texte du panneau gauche sont des pseudos.
        if(out.banTurn){out.allies.clear();out.enemies.clear();}
        finalizeSeats(out);
        return out;
    }
    /**
     * Sièges et tour (v34, captures Gem Grab Double Swoosh de Tristan) :
     * les badges 1..6 sont en texte (bord droit des lignes alliées,
     * sous les portraits ennemis) et « YOUR PICK TURN » en haut à
     * gauche. Avant, les chiffres seuls étaient jetés par l'OCR
     * (mots de longueur >= 2) et le siège était deviné au nombre de
     * picks lockés, faux dès qu'un teammate pré-pick (siège 5 locké
     * avant le siège 4 sur sa capture).
     */
    static void parseSeats(List<Word> words,Detected out){
        boolean your=false,pick=false,ban=false,fin=false,prep=false;
        for(Word w:words){
            String n=norm(w.text);
            if(w.x<0.40f&&w.y<0.12f){
                if(n.equals("your"))your=true;
                if(n.equals("pick")||n.equals("turn"))pick=true;
                if(n.equals("ban")||n.contains("banabrawler"))ban=true;
                if(n.equals("final"))fin=true;
                if(n.startsWith("preparat"))prep=true;
            }
            if(n.contains("finalpreparation")){fin=true;prep=true;}
            if(w.text.length()!=1)continue;
            char c=w.text.charAt(0);
            if(c<'1'||c>'6')continue;
            int seat=c-'0';
            if(w.x>=0.26f&&w.x<0.37f&&w.y>=0.11f&&w.y<0.70f){
                int row=w.y<0.30f?0:w.y<0.50f?1:2;
                out.allySeats[row]=seat;
            }else if(w.x<0.34f&&w.y>=0.74f){
                float[] centers={0.118f,0.205f,0.290f};
                int col=-1;float bd=1f;
                for(int i=0;i<3;i++){float d=Math.abs(w.x-centers[i]);
                    if(d<bd){bd=d;col=i;}}
                if(bd<0.045f)out.enemySeats[col]=seat;
            }
        }
        out.yourTurn=your&&pick;
        out.finalPrep=fin&&prep;
        out.banTurn=ban&&!out.finalPrep;
    }
    /** Picks confirmés (tick vert), noms reconnus ou non. V40 : un
     *  pré-pick sans tick ne compte pas, sinon la phase et le siège
     *  sont faux dès qu'un teammate montre son choix sans valider. */
    public static int filledCount(Detected out){
        int n=0;
        for(boolean f:out.allyLocked)if(f)n++;
        for(boolean f:out.enemyLocked)if(f)n++;
        return Math.max(n,out.allies.size()+out.enemies.size());
    }
    /** Phase de ban seulement si aucun pick n'est locké. V36, capture
     *  Hot Zone de Tristan : 3 picks visibles mais aucun nom reconnu,
     *  l'ancien test (alliés et ennemis vides) affichait « quoi ban »
     *  en pleine phase de picks. L'occupation des slots tranche. */
    public static boolean banPhase(Detected out){
        if(out.finalPrep)return false; // v61 : jamais de bans en preparation
        // V64 (video Tristan : alternance pick/ban) : un pick locke
        // tranche, meme si l'OCR croit relire BAN en haut a gauche.
        if(filledCount(out)>0)return false;
        return out.banTurn||filledCount(out)==0;
    }
    /** Préparation des builds (v47, demande Tristan) : draft finie,
     *  3 picks lockés nommés de chaque côté. Plus de suggestions de
     *  pick, seulement pourcentage de win et build. */
    public static boolean prepPhase(Detected out){
        // V60 : 3 slots lockes de chaque cote suffit, meme si un nom
        // n'est pas reconnu. Exiger 3v3 nommes privait Tristan du
        // build et des conseils des qu'une lecture ratait un pick.
        if(out.finalPrep)return true; // v61 : texte FINAL PREPARATION lu
        int a=0,e=0;
        for(boolean f:out.allyLocked)if(f)a++;
        for(boolean f:out.enemyLocked)if(f)e++;
        return (out.allies.size()>=3&&out.enemies.size()>=3)||(a>=3&&e>=3);
    }
    /** First pick et siège de Tristan, à rappeler après les portraits
     *  (occupation des slots alliés connue seulement là). V36 : les
     *  badges lus donnent le camp first pick sans exiger le badge 1
     *  (sièges alliés 1/4/5 = nous first, 2/3/6 = ennemi first), et
     *  le prochain siège vient des slots remplis même si aucun nom
     *  de pick n'a été reconnu. */
    public static void finalizeSeats(Detected out){
        for(int seat:out.allySeats)
            if(seat==1||seat==4||seat==5)out.teamFirst=Boolean.TRUE;
            else if(seat>0)out.teamFirst=Boolean.FALSE;
        for(int seat:out.enemySeats)
            if(seat==1||seat==4||seat==5)out.teamFirst=Boolean.FALSE;
            else if(seat>0)out.teamFirst=Boolean.TRUE;
        if(out.filledKnown){
            int best=-1;
            for(int i=0;i<3;i++){
                if(!out.allyLocked[i]&&out.allySeats[i]>0
                        &&(best<0||out.allySeats[i]<best))best=out.allySeats[i];
                if(!out.enemyLocked[i]&&out.enemySeats[i]>0
                        &&(best<0||out.enemySeats[i]<best))best=out.enemySeats[i];
            }
            if(best>0){out.nextSeat=best;return;}
        }
        int locked=filledCount(out);
        if(locked<6)out.nextSeat=locked+1;
        if(out.teamFirst==null&&locked>0){
            int a=0,e=0;
            for(boolean f:out.allyLocked)if(f)a++;
            for(boolean f:out.enemyLocked)if(f)e++;
            a=Math.max(a,out.allies.size());e=Math.max(e,out.enemies.size());
            if(a>e)out.teamFirst=Boolean.TRUE;
            else if(e>a)out.teamFirst=Boolean.FALSE;
        }
    }
    static void fill(LinkedHashSet<String> dst,Map<String,Integer> sc,int max){
        List<Map.Entry<String,Integer>> l=new ArrayList<>(sc.entrySet());
        l.sort((a,b)->Integer.compare(b.getValue(),a.getValue()));
        for(Map.Entry<String,Integer> e:l){if(dst.size()>=max)break;dst.add(e.getKey());}
    }
    /**
     * Scan collection (v9) : noms de brawlers lus partout sur l'écran +
     * niveau = nombre 1..11 le plus proche du nom (badge sous/à côté de
     * la carte). Retourne nom -> niveau (-1 si nom lu sans niveau).
     * Hypercharge, buffies et gears sont des icônes, pas du texte :
     * non détectés ici, à corriger dans l'appli.
     */
    public static Map<String,Integer> detectCollection(List<Word> words){
        Map<String,Integer> out=new HashMap<>();
        Map<String,Float> nameX=new HashMap<>(),nameY=new HashMap<>();
        Map<String,Integer> nameSc=new HashMap<>();
        for(int i=0;i<words.size();i++){
            Word w=words.get(i);
            // Paire seulement si le mot suivant est spatialement collé
            // (même ligne, juste à droite) : l'ordre OCR n'est pas spatial,
            // la paire aveugle collait des noms de cartes voisines.
            String pair=null;
            if(i+1<words.size()){
                Word n=words.get(i+1);
                if(Math.abs(n.y-w.y)<0.03&&n.x>w.x&&n.x-w.x<0.14)
                    pair=w.text+" "+n.text;
            }
            // v12 : seuil abaissé (85 -> 70, noms petits/stylisés de la
            // collection) mais un seul brawler par mot lu, le meilleur,
            // pour ne pas inventer de faux positifs en cascade.
            String bestName=null;int bestSc=0,secondSc=0;
            for(Data.B b:Data.ALL){
                // Paire seulement pour les noms en deux mots (El Primo) :
                // dans la grille, le mot suivant est le nom de la carte
                // voisine, la paire créait un faux deuxième candidat.
                int sc=Math.max(matchScore(w.text,b.name),
                    pair==null||!b.name.contains(" ")?0:matchScore(pair,b.name));
                if(sc>bestSc){secondSc=bestSc;bestSc=sc;bestName=b.name;}
                else if(sc>secondSc)secondSc=sc;
            }
            // Marge exigée sauf match quasi exact : évite Rico/Mico.
            // v19 : on garde la meilleure occurrence du nom, pas la
            // première : une lecture floue en premier passage ne doit pas
            // écraser la position (donc le niveau associé) d'une lecture
            // nette en passe tuiles.
            if(bestName!=null&&bestSc>=70&&(bestSc>=90||bestSc-secondSc>=5)
                    &&bestSc>nameSc.getOrDefault(bestName,0)){
                out.put(bestName,-1);nameX.put(bestName,w.x);nameY.put(bestName,w.y);
                nameSc.put(bestName,bestSc);
            }
        }
        // Niveau : calibré sur la capture réelle de Tristan (27 déc. 2026,
        // écran collection trié par classe). Le badge rose est en haut à
        // droite de la carte, le nom en bas à droite : le niveau est donc
        // environ +0,04 en x et -0,175 en y par rapport au centre du nom.
        // L'ancienne fenêtre (dy >= -0,05) excluait le badge : aucun niveau
        // n'était jamais associé. On cherche le nombre 1..11 le plus proche
        // de cette position attendue, ce qui écarte le rang en bas à gauche
        // et le compteur de buffies en flamme près du nom.
        for(String name:new ArrayList<>(out.keySet())){
            float nx=nameX.get(name),ny=nameY.get(name);
            int best=-1;double bestD=1e9;
            for(Word w:words){
                int v=parseLevel(w.text);
                if(v<1||v>11)continue;
                double dx=w.x-nx,dy=w.y-ny;
                if(dx<-0.03||dx>0.11||dy<-0.24||dy>0.03)continue;
                double d=Math.abs(dx-0.04)+Math.abs(dy+0.175);
                if(d<bestD){bestD=d;best=v;}
            }
            if(best>0)out.put(name,best);
        }
        return out;
    }
    /**
     * Page de détail d'un brawler (v19, retour Tristan : Bull détecté
     * comme Hank). L'ancien code prenait le premier nom d'une HashMap,
     * donc au hasard parmi tous les noms lus sur l'écran (descriptions,
     * gadgets, autres brawlers cités). Ici : le nom du brawler affiché
     * est en très gros titre, on pondère par la hauteur du mot lu et sa
     * position haute, et on exige une marge. Null si ambigu : mieux vaut
     * ne rien enregistrer qu'enregistrer le mauvais brawler.
     */
    public static String detectDetail(List<Word> words){
        String best=null;double bs=0,second=0;
        Map<String,Double> score=new HashMap<>();
        for(Word w:words){
            String bestName=null;int bestSc=0,secondSc=0;
            for(Data.B b:Data.ALL){
                int sc=matchScore(w.text,b.name);
                if(sc>bestSc){secondSc=bestSc;bestSc=sc;bestName=b.name;}
                else if(sc>secondSc)secondSc=sc;
            }
            if(bestName==null||bestSc<80||bestSc-secondSc<5&&bestSc<100)continue;
            // Titre énorme (h ~0,06-0,12) contre mentions en petit texte
            // (h ~0,02) : la hauteur départage Bull titre de Hank cité.
            double s=bestSc+w.h*600+(w.y<0.45?15:0);
            if(s>score.getOrDefault(bestName,0.0))score.put(bestName,s);
        }
        for(Map.Entry<String,Double> e:score.entrySet()){
            if(e.getValue()>bs){second=bs;bs=e.getValue();best=e.getKey();}
            else if(e.getValue()>second)second=e.getValue();
        }
        return best!=null&&bs-second>=20?best:null;
    }
    /** Brawlers du roster pas encore enregistrés, pour dire ce qui manque. */
    public static List<String> missingNames(Set<String> known){
        List<String> out=new ArrayList<>();
        for(Data.B b:Data.ALL)if(!known.contains(b.name))out.add(b.name);
        Collections.sort(out);
        return out;
    }
    /** Nombre lu comme niveau. Ne pas passer par norm() : elle convertit
     *  1 en l, donc « 11 » devenait « ll » et le niveau 11 n'était jamais
     *  associé. Accepte aussi ll/II lu pour 11, O pour 0. */
    static int parseLevel(String text){
        String t=text.trim();
        if(t.length()<1||t.length()>2)return -1;
        StringBuilder sb=new StringBuilder();
        for(char c:t.toCharArray()){
            if(c>='0'&&c<='9')sb.append(c);
            else if(c=='l'||c=='I'||c=='|')sb.append('1');
            else if(c=='O'||c=='o')sb.append('0');
            else return -1;
        }
        try{return Integer.parseInt(sb.toString());}catch(Exception e){return -1;}
    }
    /** Diagnostic : mots lus presque reconnus mais rejetés, pour comprendre
     *  un scan à zéro au lieu de deviner. Format « LU~Nom 62 ». */
    public static List<String> nearMisses(List<Word> words){
        List<String> out=new ArrayList<>();
        Set<String> seen=new HashSet<>();
        for(Word w:words){
            String bestName=null;int bestSc=0;
            for(Data.B b:Data.ALL){
                int sc=matchScore(w.text,b.name);
                if(sc>bestSc){bestSc=sc;bestName=b.name;}
            }
            if(bestName!=null&&bestSc>=40&&bestSc<70&&seen.add(w.text))
                out.add(w.text+"~"+bestName+" "+bestSc);
            if(out.size()>=8)break;
        }
        return out;
    }
    /**
     * Score d'une phrase (« Gem Grab », « Double Swoosh »). V34 : les
     * mots OCR ne sont pas forcément consécutifs dans la liste (PSM 11
     * épars, passes multiples fusionnées) : l'ancien score exigeait des
     * indices voisins, un mot de bruit entre GEM et GRAB faisait rater
     * le mode alors qu'il est en gros texte net. On cherche chaque mot
     * de la phrase séparément, en exigeant la même ligne à l'écran.
     */
    static int phraseScore(List<Word> words,String phrase){
        String[] toks=phrase.split(" ");
        if(toks.length==1){
            int best=0;
            for(Word w:words)best=Math.max(best,matchScore(w.text,phrase));
            return best;
        }
        int best=0;
        // Indices consécutifs (cas propre) : gardé.
        for(int i=0;i+toks.length<=words.size();i++){
            StringBuilder sb=new StringBuilder();
            for(int k=0;k<toks.length;k++){
                if(k>0)sb.append(' ');
                sb.append(words.get(i+k).text);
            }
            best=Math.max(best,matchScore(sb.toString(),phrase));
        }
        // Mots séparés mais sur la même ligne, proches en x.
        Word[] hit=new Word[toks.length];int[] hitSc=new int[toks.length];
        for(int k=0;k<toks.length;k++){
            for(Word w:words){
                int sc=matchScore(w.text,toks[k]);
                if(sc>hitSc[k]){hitSc[k]=sc;hit[k]=w;}
            }
            if(hitSc[k]<70)return best;
        }
        float minY=1,maxY=0,minX=1,maxX=0;int sum=0;
        for(int k=0;k<toks.length;k++){
            minY=Math.min(minY,hit[k].y);maxY=Math.max(maxY,hit[k].y);
            minX=Math.min(minX,hit[k].x);maxX=Math.max(maxX,hit[k].x);
            sum+=hitSc[k];
        }
        if(maxY-minY<0.05f&&maxX-minX<0.30f)
            best=Math.max(best,sum/toks.length);
        return best;
    }
}
