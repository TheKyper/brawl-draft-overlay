package fr.tristan.brawldraft;

import java.util.*;

/**
 * Moteur de draft. Logique = BobbyBS (7 classes, triangle control > anti-tank,
 * tank > control, anti-tank > tank/agro ; rôle selon le siège ; thrower en last
 * pick sauf protection ; bans selon first pick). Couche meta datée dans Data.
 */
public class Engine {
    // Poids du moteur, ajustables via data.json distant (v4).
    static double prop(String k,double d){
        String v=System.getProperty("dd."+k); return v==null?d:Double.parseDouble(v);
    }
    public static double W_META=prop("meta",1.5),W_MODE_TOP_BASE=prop("modeBase",60),
        W_MODE_TOP_STEP=prop("modeStep",3.6),
        W_COUNTER=prop("counter",6),W_COUNTERED=prop("countered",6),
        W_BAN_TOP_BASE=24,W_BAN_COUNTER_PLAN=16,W_BAN_LAST=13,W_BAN_PICK23=11;
    // v25 : calibration contre deepdraft (voir README). Exigence Tristan :
    // premier pick dans le top 3 deepdraft au moins 90 % du temps.
    // Poids réglés par descente de coordonnées sur 1600 positions jugées
    // par deepdraft, sélection sur 800 autres, mesure finale sur 800
    // positions fraîches jamais utilisées. Le lookahead maison dégradait
    // l'alignement, poids 0 (code conservé).
    public static double W_MAP_BASE=prop("mapBase",60),W_MAP_STEP=prop("mapStep",3.4),
        W_LOOK=prop("look",0);
    // v31 : modèle appris contre deepdraft (voir Learned.java et README).
    // Exigence Tristan : premier pick identique au meilleur deepdraft
    // dans 80 % des cas, sans passer sous 90 % dans son top 3. Le score
    // appris domine, la logique Bobby/meta ci-dessous départage et
    // garde les nuances pool/collection et le principe counter.
    public static double W_LEARNED=prop("learned",160);
    // v46 : stats de saison ranked en complément de deepdraft
    // (SeasonStats, 4,7 M de sets saison 57). V47 : modèle
    // réentraîné (prédiction vainqueur 61,25 % sur jours inédits
    // contre 59,47 %) et poids relevé 800 -> 1600 après mesure :
    // sur positions réelles inédites, le win attendu monte avec
    // le poids saison, sans aller jusqu'à la saison seule qui
    // écraserait deepdraft et le pool.
    public static double W_SEASON=prop("season",1600);
    public static double[] CLASS_ADJ={
        prop("adjThrower",0),prop("adjSpace",-28),prop("adjAnti",3),
        prop("adjControl",-3),prop("adjSniper",6),prop("adjTank",-18),prop("adjSupport",-18)};
    public static class State {
        public int mode=0, map=0, pickPos=1;      // pickPos 1..6 (siège global)
        public boolean teamFirst=true;
        public Set<String> bans=new HashSet<>(), allies=new HashSet<>(), enemies=new HashSet<>();
        public Set<String> pool=null;             // null = tous
        public Map<String,Collection.Info> collection=null; // nuances p11 (v9)
        public Map<String,Double> personal=null; // bonus historique Tristan (v12)
        public boolean banThreat=false; // v55 : menace de référence bans
        // V56 (retour Tristan : Surge proposé alors que déjà pick en
        // face) : tout brawler déjà pris ou ban, pré-picks affichés
        // compris (icône sans tick vert). Jamais proposé, ni en pick
        // ni en ban. Rempli par l'overlay à chaque lecture.
        public Set<String> unavailable=new HashSet<>();
    }
    public static class Rec {
        public Data.B b; public double score; public List<String> why=new ArrayList<>();
    }

    static int tr0(State s){for(String a:s.allies){
        if(Data.has(a,Data.T_ANTI_THROWER))return 1;
        Data.B ab=Data.BY_NAME.get(a);if(ab!=null&&ab.cls==Data.SPACE)return 1;}return 0;}
    static boolean aggressive(int mode){ return mode==0||mode==1||mode==3; } // GG, BB, HZ
    static boolean passive(int mode){ return mode==4||mode==5; }             // Bounty, KO

    public static List<Rec> recommend(State s,int n){
        List<Rec> out=new ArrayList<>();
        for(Data.B b:Data.ALL){
            if(s.bans.contains(b.name)||s.allies.contains(b.name)
                ||s.enemies.contains(b.name)||s.unavailable.contains(b.name)) continue;
            if(s.pool!=null && !s.pool.contains(b.name)) continue;
            out.add(score(s,b));
        }
        out.sort((x,y)->Double.compare(y.score,x.score));
        // v20, entraînement intensif deepdraft.fr (demande Tristan :
        // « Entraîne toi énormément sur deepdraft ça a l'air très
        // bien ») : deepdraft évalue des positions entières en
        // probabilité de victoire, apprise sur des millions de parties
        // haut rang, pas des picks isolés. On ajoute donc, par-dessus
        // le score Bobby/meta, une évaluation de position et un
        // lookahead sur la suite du snake : réponse ennemie la plus
        // punissante, puis notre meilleure réponse. Un pick fort mais
        // qui offre un counter-pick gratuit à l'ennemi descend, un
        // pick qui tient la réponse monte.
        int cand=Math.min(out.size(),Math.max(n,16));
        double baseValue=positionValue(s,s.allies,s.enemies);
        for(int i=0;i<cand;i++){
            Rec r=out.get(i);
            double v=lookahead(s,r.b.name);
            double delta=v-baseValue;
            r.score+=W_LOOK*delta;
            if(delta>=7&&r.why.size()<3)r.why.add("holds up to the enemy answer (position eval)");
            else if(delta<=-9&&r.why.size()<3)r.why.add("gives the enemy a counter-pick");
        }
        out.sort((x,y)->Double.compare(y.score,x.score));
        return out.subList(0,Math.min(n,out.size()));
    }

    /** Valeur statistique d'une position (principe deepdraft) :
     *  meta moyenne, counters par paires, triangle de classes,
     *  couverture des lanes, combos présents, manques flagrants. */
    public static double positionValue(State s,Set<String> ours,Set<String> theirs){
        double v=0;
        for(String o:ours){Data.B ob=Data.BY_NAME.get(o);if(ob==null)continue;
            v+=ob.meta*0.16;
            String[] top=Data.MODE_TOP[s.mode];
            for(int i=0;i<top.length;i++)if(top[i].equals(o)){v+=7-i*0.55;break;}
            String[] mt=Data.mapTop(s.mode,s.map);
            if(mt!=null)for(int i=0;i<mt.length;i++)if(mt[i].equals(o)){v+=5-i*0.5;break;}
            for(String e:theirs){Data.B eb=Data.BY_NAME.get(e);if(eb==null)continue;
                Set<String> c=Data.COUNTERS.get(o);
                if(c!=null&&c.contains(e))v+=6;
                Set<String> ec=Data.COUNTERS.get(e);
                if(ec!=null&&ec.contains(o))v-=6;
                if(ob.cls==Data.ANTI&&(eb.cls==Data.TANK||eb.cls==Data.SPACE))v+=3.5;
                if(ob.cls==Data.TANK&&eb.cls==Data.CONTROL)v+=2.5;
                if(ob.cls==Data.CONTROL&&eb.cls==Data.ANTI)v+=2.5;
                if(ob.cls==Data.SPACE&&(eb.cls==Data.SNIPER||eb.cls==Data.THROWER||eb.cls==Data.SUPPORT))v+=3;
                if(ob.cls==Data.SPACE&&(eb.cls==Data.TANK||eb.cls==Data.ANTI))v-=3;
                if(ob.cls==Data.THROWER&&eb.cls==Data.SPACE)v-=4;
            }
        }
        for(String e:theirs){Data.B eb=Data.BY_NAME.get(e);if(eb!=null)v-=eb.meta*0.16;}
        // Lanes: mid + sides couverts
        int mid=0,side=0,flex=0;
        for(String o:ours){int lo=Data.laneOf(s.mode,s.map,o);
            if(lo==0)mid++;else if(lo==1)side++;else flex++;}
        if(!ours.isEmpty()){
            if(mid>0||flex>0)v+=4; else v-=5;
            if(side>0||flex>0)v+=3; else v-=4;
            if(mid>=2&&side==0)v-=4;
        }
        // Combos présents des deux côtés
        for(Object[] cb:Data.COMBOS){
            int force=(Integer)cb[2];
            if(ours.contains((String)cb[0])&&ours.contains((String)cb[1]))v+=force*0.55;
            if(theirs.contains((String)cb[0])&&theirs.contains((String)cb[1]))v-=force*0.55;
        }
        // Manques flagrants
        boolean hasAnti=false,hasTank=false,hasAnswerThrower=false,hasSafe=false;
        for(String o:ours){Data.B ob=Data.BY_NAME.get(o);if(ob==null)continue;
            if(ob.cls==Data.ANTI)hasAnti=true;
            if(ob.cls==Data.TANK)hasTank=true;
            if(Data.has(o,Data.T_ANTI_THROWER)||Data.has(o,Data.T_WALL_BREAK)||ob.cls==Data.SPACE)hasAnswerThrower=true;
            if(Data.SAFE_DMG.contains(o))hasSafe=true;}
        boolean eAgro=false,eThrower=false;
        for(String e:theirs){Data.B eb=Data.BY_NAME.get(e);if(eb==null)continue;
            if(eb.cls==Data.TANK||eb.cls==Data.SPACE)eAgro=true;
            if(eb.cls==Data.THROWER)eThrower=true;}
        if(eAgro&&!hasAnti&&!hasTank)v-=6;
        if(eThrower&&!hasAnswerThrower)v-=6;
        if(s.mode==2&&ours.size()>=2&&!hasSafe)v-=5;
        return v;
    }

    /** Suite du snake après notre pick : l'ennemi joue sa réponse la
     *  plus punissante (parmi les picks plausibles), puis nous notre
     *  meilleure réponse si un siège allié suit. Deux plis, borné. */
    static double lookahead(State s,String pick){
        Set<String> ours=new HashSet<>(s.allies); ours.add(pick);
        Set<String> theirs=new HashSet<>(s.enemies);
        Set<String> taken=new HashSet<>(s.bans); taken.addAll(ours); taken.addAll(theirs);
        taken.addAll(s.unavailable);
        int[] ally=allySeats(s.teamFirst);
        // Sièges restants après le siège courant, dans l'ordre
        List<Boolean> seq=new ArrayList<>(); // true = allié
        for(int seat=s.pickPos+1;seat<=6;seat++){
            boolean isAlly=false;
            for(int a:ally)if(a==seat)isAlly=true;
            seq.add(isAlly);
        }
        int plies=0;
        for(boolean allyTurn:seq){
            if(plies>=2)break;
            if(allyTurn&&ours.size()>=3)continue;
            if(!allyTurn&&theirs.size()>=3)continue;
            // Picks plausibles : meta du mode + forts meta, borné à 24
            List<Data.B> cand=new ArrayList<>();
            for(String nm:Data.MODE_TOP[s.mode]){
                Data.B b=Data.BY_NAME.get(nm);
                if(b!=null&&!taken.contains(b.name))cand.add(b);}
            List<Data.B> byMeta=new ArrayList<>(Data.ALL);
            byMeta.sort((x,y)->Integer.compare(y.meta,x.meta));
            for(Data.B b:byMeta){
                if(cand.size()>=24)break;
                if(!taken.contains(b.name)&&!cand.contains(b))cand.add(b);}
            if(allyTurn&&s.pool!=null){
                List<Data.B> inPool=new ArrayList<>();
                for(Data.B b:cand)if(s.pool.contains(b.name))inPool.add(b);
                if(!inPool.isEmpty())cand=inPool;
            }
            String best=null; double bestV=allyTurn?-1e9:1e9;
            for(Data.B b:cand){
                Set<String> o2=new HashSet<>(ours),t2=new HashSet<>(theirs);
                if(allyTurn)o2.add(b.name);else t2.add(b.name);
                double v=positionValue(s,o2,t2);
                if(allyTurn?v>bestV:v<bestV){bestV=v;best=b.name;}
            }
            if(best==null)break;
            if(allyTurn)ours.add(best);else theirs.add(best);
            taken.add(best); plies++;
        }
        return positionValue(s,ours,theirs);
    }

    static int whyRank(String w){
        String s=w.toLowerCase(Locale.ROOT);
        if(s.contains("counter")||s.contains("combo")||s.contains("lane")
            ||s.contains("thrower")||s.contains("anti-tank")
            ||s.contains("assassin")||s.contains("spawn"))return 0;
        if(s.contains("top meta")||s.contains("strong on this map"))return 2;
        return 1;
    }
    static Rec score(State s,Data.B b){
        Rec r=new Rec(); r.b=b;
        double sc=b.meta*W_META+CLASS_ADJ[b.cls];
        // Meta du mode
        String[] top=Data.MODE_TOP[s.mode];
        for(int i=0;i<top.length;i++) if(top[i].equals(b.name)){
            sc+=W_MODE_TOP_BASE-i*W_MODE_TOP_STEP; if(i<5) r.why.add("top meta "+Data.MODES[s.mode]); break;
        }
        // Meta par map (v12) : top spécifique de la map, par-dessus le mode
        String[] mapTop=Data.mapTop(s.mode,s.map);
        if(mapTop!=null)for(int i=0;i<mapTop.length;i++)if(mapTop[i].equals(b.name)){
            sc+=W_MAP_BASE-i*W_MAP_STEP; // v23/v25 : poids map calibré deepdraft if(i<4)r.why.add("top meta on this map"); break;
        }
        // Historique personnel (v12), plafonné dans History
        if(s.personal!=null){
            Double pb=s.personal.get(b.name);
            if(pb!=null&&Math.abs(pb)>=2)sc+=pb; // v60 : historique perso = score seul, pas une raison affichee
        }
        // Type de map
        int mt=Data.MAP_TYPE[s.mode][s.map];
        if(mt==0){ if(b.cls==Data.SNIPER)sc+=7; if(b.cls==Data.TANK)sc-=7; if(b.cls==Data.THROWER)sc-=4; }
        if(mt==2){ if(b.cls==Data.TANK||b.cls==Data.SPACE)sc+=7; if(b.cls==Data.THROWER)sc+=5; if(b.cls==Data.SNIPER)sc-=8; }

        boolean first=s.pickPos==1, last=s.pickPos==6||s.enemies.size()>=3;
        // Logique Bobby par siège et mode
        if(aggressive(s.mode)){
            if(first){ if(b.cls==Data.ANTI){sc+=16;r.why.add("best anti-tank first pick (Bobby)");}
                if(b.cls==Data.THROWER)sc-=24; if(b.cls==Data.SPACE)sc-=9;
                if(b.cls==Data.SNIPER)sc-=12; if(b.cls==Data.TANK)sc-=7; if(b.cls==Data.SUPPORT)sc-=8; }
            else if(s.pickPos<=3){ if(b.cls==Data.ANTI||b.cls==Data.SPACE)sc+=9; if(b.cls==Data.THROWER)sc-=14; }
            else { if(b.cls==Data.SPACE)sc+=8; if(b.cls==Data.TANK)sc+=(s.mode==1?18:6); if(s.mode==1&&b.cls==Data.TANK)r.why.add("pressure and goals in Brawl Ball"); }
        } else if(s.mode==2){ // Heist
            if(Data.SAFE_DMG.contains(b.name)){sc+=14;r.why.add("big safe damage");}
            if(b.cls==Data.ANTI)sc+=8;
            if(first&&b.cls==Data.THROWER&&!b.name.equals("Berry"))sc-=16;
            if(b.cls==Data.SNIPER&&!b.name.equals("Brock"))sc-=6;
            if(s.pickPos==5&&(tr0(s)&1)==0&&(Data.has(b.name,Data.T_ANTI_THROWER)||b.cls==Data.SPACE)){
                sc+=18;r.why.add("covers the enemy last-pick thrower");}
        } else if(passive(s.mode)){
            if(first){ if(b.cls==Data.CONTROL||b.cls==Data.SNIPER||b.cls==Data.ANTI){sc+=12;r.why.add("solid first pick, survives aggro");}
                if(b.cls==Data.THROWER)sc-=20; if(b.cls==Data.SPACE)sc-=13; if(b.cls==Data.TANK)sc-=10; }
            else if(s.pickPos<=3){ if(b.cls==Data.SNIPER||b.cls==Data.SUPPORT||b.cls==Data.CONTROL)sc+=8; if(b.cls==Data.THROWER)sc-=10; }
            else { if(b.cls==Data.SPACE)sc+=9; }
            if(s.mode==5&&(b.name.equals("Brock")||b.name.equals("Pearl")||b.name.equals("Mandy")||b.name.equals("Gus")))sc+=4; // valeur Hypercharge, estimation
        }
        // Nuances de collection (v9) : un p11 sans hyper ou buffies
        // partielles ne vaut pas un maxé complet, surtout en Knockout.
        if(s.collection!=null){
            Collection.Info ci=s.collection.get(b.name);
            if(ci!=null){
                // V60 (retour Tristan : il sait deja ses buffies) :
                // l'etat de collection pese sur le score, jamais affiche
                // en raison. Les raisons = draft et matchup.
                if(ci.hyper==0){ double pen=s.mode==5?22:(s.mode==4?12:8); sc-=pen; }
                else if(ci.hyper==1&&s.mode==5)sc+=8;
                if(ci.buffies>=0&&ci.buffies<3)sc-=(3-ci.buffies)*4;
                if(ci.gears>=0&&ci.gears<2)sc-=(2-ci.gears)*3;
                if(ci.stars==0)sc-=6;
                if(ci.gadgets==0)sc-=5;
            }
        }
        if(last){ sc+=0; } // le poids counter ci-dessous fait le travail

        // Counters : triangle Bobby + classes, pondérés par le siège
        double w=last?1.7:(s.pickPos>=4?1.25:0.9);
        int eTank=0,eSpace=0,eSniper=0,eThrower=0,eControl=0,eAnti=0,eSupport=0;
        for(String e:s.enemies){ Data.B eb=Data.BY_NAME.get(e); if(eb==null)continue;
            switch(eb.cls){case Data.TANK:eTank++;break;case Data.SPACE:eSpace++;break;
                case Data.SNIPER:eSniper++;break;case Data.THROWER:eThrower++;break;
                case Data.CONTROL:eControl++;break;case Data.ANTI:eAnti++;break;default:eSupport++;}
            Set<String> c=Data.COUNTERS.get(b.name);
            if(c!=null&&c.contains(e)){ sc+=W_COUNTER*w; r.why.add("counter "+e); }
            Set<String> ec=Data.COUNTERS.get(e);
            if(ec!=null&&ec.contains(b.name)){ sc-=W_COUNTERED*w; }
        }
        // Principe Tristan (28 déc. 2026) : « parfois certains picks
        // off meta sont meilleurs que la meta » quand ils counter
        // bien l'équipe en face. Pas une règle rigide : le bonus
        // counter grandit avec le nombre d'ennemis counterés et
        // compense un retard de meta, sans l'écraser à tous les coups.
        {
            Set<String> cc=Data.COUNTERS.get(b.name);
            int cnt=0; if(cc!=null)for(String e:s.enemies)if(cc.contains(e))cnt++;
            if(cnt>=2){
                double share=(double)cnt/Math.max(1,s.enemies.size());
                double metaGap=Math.max(0,92-b.meta)*0.35; // retard meta compensé en partie
                sc+=share*140+metaGap*2; // v25 : échelle des scores relevée, principe gardé
                if(cnt>=3)r.why.add(0,"counters their whole team, meta or not");
                else if(s.enemies.size()>=3)r.why.add(0,"counters two of three enemies, meta or not");
                else r.why.add(0,"counters the enemies picked so far");
            }
        }
        if(!s.enemies.isEmpty()){
            if(b.cls==Data.ANTI&&(eTank+eSpace)>0){sc+=Math.min(16,8*(eTank+eSpace))*w;r.why.add("anti-tank vs their aggro");}
            if(b.cls==Data.SPACE&&(eSniper+eThrower+eSupport)>0){sc+=Math.min(22,10*(eSniper+eThrower+eSupport))*(eTank>0?0.45:1)*w;r.why.add("space maker into their backline");}
            if(b.cls==Data.SPACE&&eTank>0)sc-=13*w;
            if(b.cls==Data.SPACE&&eAnti>0)sc-=12*w;
            if(b.cls==Data.TANK&&eSpace>0){sc+=8*w;r.why.add("tank, assassins cannot kill them");}
            if(b.cls==Data.TANK&&eControl>0&&eAnti==0){sc+=13*w;r.why.add("tank, they have no anti-tank");}
            if(b.cls==Data.TANK&&eAnti>0)sc-=13*w;
            if(b.cls==Data.CONTROL&&eAnti>0){sc+=13*w;r.why.add("control beats anti-tank");}
            if(b.cls==Data.CONTROL&&(eTank+eSpace)>0)sc-=9*w;
            if(b.cls==Data.THROWER){
                if(eSpace==0&&(eTank+eControl)>0){sc+=15*w;r.why.add("thrower, nobody can reach them");}
                if(eSpace>0)sc-=16*w;
            }
            if(b.cls==Data.SNIPER&&eSpace>0)sc-=11*w;
            if(b.cls==Data.SUPPORT&&s.allies.stream().anyMatch(a->{Data.B ab=Data.BY_NAME.get(a);return ab!=null&&(ab.cls==Data.TANK||ab.cls==Data.SPACE);}))
                {sc+=9;r.why.add("support for your aggro");}
        }

        // Interactions de spécificités (traits par brawler)
        int tr=Data.traits(b.name);
        int eSingle=0,eSpawner=0,eLong=0;
        for(String e:s.enemies){
            if(Data.has(e,Data.T_SINGLE))eSingle++;
            if(Data.has(e,Data.T_SPAWNER))eSpawner++;
            if(Data.has(e,Data.T_LONG))eLong++;
        }
        if((tr&Data.T_SPAWNER)!=0&&eSingle>0){sc+=9*w*eSingle;r.why.add("strong spawn vs their single shooters");}
        if((tr&Data.T_PIERCE)!=0&&eSpawner>0){sc+=8*w;r.why.add("piercing shots vs their spawns");}
        if((tr&Data.T_ANTI_ASSASSIN)!=0&&eSpace>0){sc+=9*w;r.why.add("anti-assassin vs their aggro");}
        if((tr&Data.T_BURST)!=0&&(eSpace+eTank)>0)sc+=5*w;
        if((tr&Data.T_ANTITANK)!=0&&eTank>0){sc+=7*w;r.why.add("DPS anti-tank");}
        if((tr&Data.T_ANTI_THROWER)!=0&&eThrower>0){sc+=8*w;r.why.add("can go get their thrower");}
        if((tr&Data.T_WALL_BREAK)!=0&&eThrower>0){sc+=6*w;r.why.add("wall-break vs their thrower");}
        if((tr&Data.T_CC)!=0&&(eSpace+eTank)>0)sc+=5*w;
        if((tr&Data.T_SINGLE)!=0&&eSpawner>0)sc-=8*w;
        if((tr&Data.T_LONG)!=0&&mt==0)sc+=4;
        if((tr&Data.T_WALL_JUMP)!=0&&mt==2){sc+=6;r.why.add("jumps walls on this map");}
        if((tr&Data.T_WATER)!=0&&(s.mode==2||s.map==3&&s.mode==0))sc+=4; // maps avec eau, estimation
        if((tr&Data.T_INVIS)!=0&&mt==2)sc+=5;
        if((tr&Data.T_HEAL)!=0&&s.allies.size()>=1)sc+=4;
        if((tr&Data.T_HYPER)!=0&&s.mode==5)sc+=4;
        // Composition alliée : rôle manquant, doublon, protection du thrower
        int aAnti=0,aSpace=0,aTank=0,aControl=0; boolean sameClass=false;
        for(String a:s.allies){ Data.B ab=Data.BY_NAME.get(a); if(ab==null)continue;
            if(ab.cls==Data.ANTI)aAnti++; if(ab.cls==Data.SPACE)aSpace++;
            if(ab.cls==Data.TANK)aTank++; if(ab.cls==Data.CONTROL)aControl++;
            if(ab.cls==b.cls)sameClass=true; }
        if(b.cls==Data.ANTI&&aAnti==0&&(eTank+eSpace)>0)sc+=7;
        if(b.cls==Data.SPACE&&aSpace==0&&(eSniper+eThrower)>0)sc+=6;
        if(b.cls==Data.THROWER&&!last&&(aTank+aAnti)>=1)sc+=8; // protégé par l'équipe
        if(sameClass&&b.cls!=Data.ANTI)sc-=6;
        if(b.cls==Data.SUPPORT&&aTank+aSpace==0)sc-=8; // support sans dégâts = compo molle
        boolean aLong=false;for(String a:s.allies)if(Data.has(a,Data.T_LONG))aLong=true;
        if(!s.allies.isEmpty()&&!aLong&&aAnti==0){
            // AshBS Open Business (20 déc.) : Stu + Finx, réponse Colt.
            // Une équipe sans DPS ni longue portée a besoin d'un vrai
            // DPS wall-break, pas d'un control de plus.
            if(b.cls==Data.ANTI){sc+=9;r.why.add("your team lacks DPS");}
            if((tr&Data.T_WALL_BREAK)!=0){sc+=9;r.why.add("wall-break, your team has none");}
            if((tr&Data.T_LONG)!=0)sc+=7;
            if(b.cls==Data.CONTROL)sc-=7;
            if(b.cls==Data.SPACE)sc-=6;
        }

        // Équilibre des 3 lanes (v14) : un mid et deux sides. On assigne les
        // alliés déjà pickés à leur lane naturelle, puis on favorise le pick
        // qui remplit la lane libre de cette map.
        {
            int[] laneCount=new int[2]; int flex=0;
            for(String a:s.allies){int lo=Data.laneOf(s.mode,s.map,a);
                if(lo>=0)laneCount[lo]++;else flex++;}
            int myLane=Data.laneOf(s.mode,s.map,b.name);
            String[][] lp=Data.lanes(s.mode,s.map);
            boolean namedMid=false,namedSide=false;
            if(lp!=null){for(String n:lp[0])if(n.equals(b.name))namedMid=true;
                for(String n:lp[1])if(n.equals(b.name))namedSide=true;}
            if(namedMid)sc+=7; if(namedSide)sc+=7;
            if(!s.allies.isEmpty()&&myLane>=0){
                int cap=myLane==0?1:2;
                if(laneCount[myLane]<cap){
                    sc+=10;
                    r.why.add(myLane==0?"open mid lane: "+(lp!=null?lp[2][0]:"objective control")
                        :"open side lane: "+(lp!=null?lp[3][0]:"side duelist"));
                } else {
                    sc-=11;
                    r.why.add(myLane==0?"mid already taken by an ally":"both side lanes already taken");
                }
            }
            if(s.allies.size()>=2&&laneCount[0]==0&&flex==0&&myLane!=0)sc-=8; // nobody in mid
        }

        // Combinaisons (v15) : allié membre d'un combo = recommander l'autre
        // membre ; ennemi membre = voler l'autre membre ou le counter.
        for(Object[] cb:Data.COMBOS){
            String a=(String)cb[0],bb=(String)cb[1];
            int force=(Integer)cb[2]; String modes=(String)cb[3];
            if(!modes.isEmpty()&&!Arrays.asList(modes.split(",")).contains(""+s.mode))continue;
            String partner=b.name.equals(a)?bb:b.name.equals(bb)?a:null;
            if(partner==null)continue;
            if(s.allies.contains(partner)){sc+=force*6.0;r.why.add(0,"combo "+a+" + "+bb+": "+cb[4]);}
            else if(s.enemies.contains(partner)){sc+=force*2.0;
                r.why.add(0,"steals the enemy combo "+a+" + "+bb);}
        }
        // Matchups 1v1 par lane (v15) : gagner ou perdre sa lane contre
        // l'ennemi de la même lane pèse plus que le counter générique.
        {
            int myLane=Data.laneOf(s.mode,s.map,b.name);
            if(myLane>=0)for(String e:s.enemies){
                if(Data.laneOf(s.mode,s.map,e)!=myLane)continue;
                Set<String> c=Data.COUNTERS.get(b.name);
                if(c!=null&&c.contains(e)){sc+=8*w;r.why.add("wins lane vs "+e);}
                Set<String> ec=Data.COUNTERS.get(e);
                if(ec!=null&&ec.contains(b.name)){sc-=9*w;r.why.add("loses lane vs "+e);}
            }
        }
        // Hypercharge qui retourne la partie selon le mode (v15)
        for(String h:Data.HYPER_MODE[s.mode])if(h.equals(b.name)){
            boolean noHyper=s.collection!=null&&s.collection.get(b.name)!=null
                &&s.collection.get(b.name).hyper==0;
            if(!noHyper){sc+=s.mode==5||s.mode==1?7:5;
                r.why.add("decisive hypercharge in "+Data.MODES[s.mode]);}
            break;
        }
        // Ordre de pick et risque de counter (v15) : tôt = sûr et polyvalent,
        // tard = counter ciblé déjà pondéré ci-dessus.
        if(s.pickPos<=2){
            int countersAgainst=0;
            for(Map.Entry<String,Set<String>> en:Data.COUNTERS.entrySet())
                if(en.getValue().contains(b.name))countersAgainst++;
            if(countersAgainst>=4){sc-=6;r.why.add("easy to counter, risky early");}
            if(b.cls==Data.ANTI||b.cls==Data.CONTROL)sc+=4;
        }
        // Last pick ennemi à venir (v19, AshBS Hot Potato 19 déc. :
        // siège 5, réponse Edgar ; Chuck puni par Otis ou double agro,
        // Otis/8-Bit punis par un thrower last pick). Quand l'ennemi
        // ferme la draft, éviter les picks hard-counterables et
        // favoriser la pression qui ne se fait pas counter.
        boolean enemyLast=s.teamFirst&&s.pickPos>=4&&s.enemies.size()<3;
        if(enemyLast){
            if(b.cls==Data.SPACE){sc+=11;r.why.add("pressure, hard to counter with their last pick coming");}
            if(b.cls==Data.ANTI&&(tr&Data.T_ANTI_THROWER)==0)sc-=8;
            if(b.cls==Data.SUPPORT)sc-=6;
            if(b.cls==Data.THROWER)sc-=10;
            if(s.mode==2&&b.cls==Data.SPACE)sc+=7; // pression coffre Heist
        }
        // Brawl Ball map fermée, fin de draft (AshBS Sneaky Fields) :
        // pression et win condition de but plutôt qu'un control de plus
        // quand l'équipe a déjà de quoi tenir.
        if(s.mode==1&&mt==2&&s.pickPos>=4){
            if(b.cls==Data.SPACE)sc+=9;
            if(b.cls==Data.CONTROL&&(aControl+aAnti)>=1)sc-=8;
        }
        sc+=W_LEARNED*Learned.score(s,b);
        double season=SeasonStats.score(s,b);
        sc+=SeasonStats.weightedScore(s,b); // v55 : poids saison par phase + réponse/denial
        if(season>=0.12)r.why.add(0,"strong on this map this season (ranked stats)");
        r.score=sc;
        if(r.why.isEmpty())r.why.add("solid in this mode's meta");
        // V60 : raisons draft/matchup d'abord (counter, combo, lane),
        // meta ensuite. Tri stable, 3 raisons max.
        r.why.sort((x,y)->Integer.compare(whyRank(x),whyRank(y)));
        if(r.why.size()>3)r.why=new ArrayList<>(r.why.subList(0,3));
        return r;
    }

    /** Bans conseillés, classés du meilleur au moins bon (v37,
     *  demande Tristan : « Je veux les bans dans l'ordre du meilleur
     *  au moins bon parmis les 3 meilleurs bans pour savoir lequel
     *  privilégier, tu as bien pris en compte que si notre team a le
     *  first pick on ne ban pas les mêmes choses que si on a le last
     *  pick »). Logique Bobby selon l'ordre de pick :
     *  - ennemi first pick (nous last pick, sièges 2/3/6) : retirer
     *    les plus fortes menaces de first pick de la map avant qu'il
     *    les prenne, pool de Tristan indifférent (avant v37, cette
     *    branche ne bannissait que dans son pool : bug).
     *  - we have first pick (sièges 1/4/5) : ne jamais bannir le first
     *    pick qu'on peut prendre nous-mêmes (protégé, exclu de la
     *    liste) ; bannir ce qui counter ce plan, les forts picks 2-3
     *    ennemis et les forts last picks (siège 6 ennemi) durs à
     *    counter.
     *  Dans les deux cas : bonus si le brawler counter plusieurs
     *  maxés de Tristan ou si aucun de ses maxés ne le counter, et
     *  ban anti-combo. Tri strictement décroissant, le n°1 est celui
     *  à privilégier. */
    public static List<Rec> bans(State s,int n){
        // Notre first pick prévu si nous commençons : le meilleur de
        // son pool maxé au siège 1. Il est protégé, jamais banni.
        String ours=null;
        if(s.teamFirst){
            State fp=new State(); fp.mode=s.mode; fp.map=s.map; fp.pickPos=1;
            fp.teamFirst=true; fp.bans=new HashSet<>(s.bans); fp.pool=s.pool;
            fp.unavailable=new HashSet<>(s.unavailable);
            fp.collection=s.collection;
            List<Rec> firsts=recommend(fp,1);
            if(!firsts.isEmpty())ours=firsts.get(0).b.name;
        }
        // Menace de référence : force du brawler au siège où l'ennemi
        // le prendrait. Ennemi first : siège 1. Nous first : sièges
        // 2-3 ennemis (et 6 pour les last picks, via le bonus classe).
        // Pool, collection et historique de Tristan neutralisés :
        // c'est la force chez l'ennemi qui compte.
        State threat=new State(); threat.mode=s.mode; threat.map=s.map;
        threat.pickPos=s.teamFirst?2:1; threat.teamFirst=!s.teamFirst;
        threat.bans=new HashSet<>(s.bans); threat.banThreat=true;
        threat.unavailable=new HashSet<>(s.unavailable);
        List<Rec> out=new ArrayList<>();
        for(Data.B b:Data.ALL){
            if(s.bans.contains(b.name)||s.allies.contains(b.name)
                ||s.enemies.contains(b.name)||s.unavailable.contains(b.name)
                ||b.name.equals(ours))continue;
            Rec x=new Rec(); x.b=b;
            // Table de bans apprise contre deepdraft par map et par
            // ordre de pick (BanTable, v37) : elle domine, la menace
            // meta et les ajustements pool/combo départagent.
            int banRank=BanTable.rank(s.mode,s.map,s.teamFirst,b.name);
            double sc=BanTable.bonus(s.mode,s.map,s.teamFirst,b.name)
                +score(threat,b).score*0.15
                +400*SeasonStats.banThreat(s.mode,s.map,b.name); // v55 : table intègre déjà la saison
            if(banRank>=0&&banRank<3)
                x.why.add("top deepdraft ban on this map, "
                    +(s.teamFirst?"we have first pick":"enemy first pick, we're last"));
            Set<String> ctr=Data.COUNTERS.get(b.name);
            if(!s.teamFirst){
                x.why.add("enemy first pick (we're last): strongest threat on the map, remove it before they take it");
            }else if(ours!=null&&ctr!=null&&ctr.contains(ours)){
                sc+=W_BAN_COUNTER_PLAN*6;
                x.why.add("we have first pick ("+ours+"): counters our plan");
            }else if(b.cls==Data.SPACE||b.cls==Data.THROWER){
                sc+=W_BAN_LAST*4;
                x.why.add("we have first pick: strong enemy last pick, hard to counter");
            }else if(b.cls==Data.ANTI||b.cls==Data.CONTROL){
                sc+=W_BAN_PICK23*4;
                x.why.add("we have first pick: strong enemy pick 2-3");
            }else x.why.add("we have first pick: meta threat, our first pick "+ours+" is kept");
            // Bans selon le pool de maxés de Tristan (v15, les deux ordres)
            if(s.pool!=null&&!s.pool.isEmpty()){
                int countersPool=0; boolean poolAnswers=false;
                for(String pm:s.pool){
                    if(ctr!=null&&ctr.contains(pm))countersPool++;
                    Set<String> pc=Data.COUNTERS.get(pm);
                    if(pc!=null&&pc.contains(b.name))poolAnswers=true;
                }
                if(countersPool>=2){sc+=60+countersPool*20;
                    x.why.add(0,"counter "+countersPool+" of your maxed brawlers");}
                if(!poolAnswers&&b.meta>=88){sc+=70;
                    x.why.add(0,"none of your maxed brawlers counters them");}
            }
            // Ban anti-combo (v15, les deux ordres) : casser un gros combo
            for(Object[] cb:Data.COMBOS){
                if((Integer)cb[2]<16)continue;
                String modes=(String)cb[3];
                if(!modes.isEmpty()&&!Arrays.asList(modes.split(",")).contains(""+s.mode))continue;
                if(b.name.equals(cb[0])||b.name.equals(cb[1])){
                    sc+=24;x.why.add(0,"breaks the combo "+cb[0]+" + "+cb[1]);break;}
            }
            if(x.why.size()>2)x.why=new ArrayList<>(x.why.subList(0,2));
            x.score=sc; out.add(x);
        }
        // Classement strict : meilleur d'abord, départage déterministe.
        out.sort((x,y)->{int c=Double.compare(y.score,x.score);
            if(c!=0)return c;
            c=Integer.compare(y.b.meta,x.b.meta);
            return c!=0?c:x.b.name.compareTo(y.b.name);});
        return new ArrayList<>(out.subList(0,Math.min(n,out.size())));
    }

    /** Sièges alliés selon l'ordre de pick (snake 1-2-2-1). */
    public static int[] allySeats(boolean teamFirst){
        return teamFirst?new int[]{1,4,5}:new int[]{2,3,6};
    }
    /** Pick à suggérer à chaque teammate restant (sans filtre pool de Tristan,
     *  pool des teammates inconnu). Clé = siège, valeur = top 2. */
    public static LinkedHashMap<Integer,List<Rec>> teammateSuggestions(State s){
        LinkedHashMap<Integer,List<Rec>> out=new LinkedHashMap<>();
        Set<String> assumed=new HashSet<>(s.allies);
        int filled=s.allies.size();
        for(int seat:allySeats(s.teamFirst)){
            if(seat==s.pickPos)continue;
            if(filled>0){filled--;continue;} // siège allié déjà pické
            State probe=new State();
            probe.mode=s.mode;probe.map=s.map;probe.pickPos=seat;probe.teamFirst=s.teamFirst;
            probe.bans=new HashSet<>(s.bans);probe.allies=new HashSet<>(assumed);
            probe.enemies=new HashSet<>(s.enemies);probe.pool=null;
            probe.unavailable=new HashSet<>(s.unavailable);
            List<Rec> recs=recommend(probe,2);
            out.put(seat,recs);
            if(!recs.isEmpty())assumed.add(recs.get(0).b.name);
        }
        return out;
    }

    /** Note de draft en direct : avantage + manques de notre équipe. */
    public static class Grade{public String verdict;public List<String> gaps=new ArrayList<>();}
    public static Grade grade(State s,String myPick){
        Grade g=new Grade();
        Set<String> ours=new HashSet<>(s.allies);if(myPick!=null)ours.add(myPick);
        int adv=0;
        for(String o:ours){Data.B ob=Data.BY_NAME.get(o);if(ob==null)continue;
            for(String e:s.enemies){Data.B eb=Data.BY_NAME.get(e);if(eb==null)continue;
                Set<String> c=Data.COUNTERS.get(o);if(c!=null&&c.contains(e))adv+=2;
                Set<String> ec=Data.COUNTERS.get(e);if(ec!=null&&ec.contains(o))adv-=2;
                adv+=Integer.signum(ob.meta-eb.meta);
            }}
        g.verdict=s.enemies.isEmpty()?"Draft in progress"
            :adv>=4?"Your team has the advantage":adv<=-4?"Enemy team has the advantage":"Even draft";
        boolean hasAnti=false,hasSpace=false,hasTank=false,hasLong=false,hasSafe=false,hasAntiThrower=false;
        for(String o:ours){Data.B ob=Data.BY_NAME.get(o);if(ob==null)continue;
            if(ob.cls==Data.ANTI)hasAnti=true;if(ob.cls==Data.SPACE)hasSpace=true;
            if(ob.cls==Data.TANK)hasTank=true;
            if(Data.has(o,Data.T_LONG))hasLong=true;
            if(Data.SAFE_DMG.contains(o))hasSafe=true;
            if(Data.has(o,Data.T_ANTI_THROWER)||Data.has(o,Data.T_WALL_BREAK)||ob.cls==Data.SPACE)hasAntiThrower=true;}
        boolean eThrower=false,eAgro=false;
        for(String e:s.enemies){Data.B eb=Data.BY_NAME.get(e);if(eb==null)continue;
            if(eb.cls==Data.THROWER)eThrower=true;
            if(eb.cls==Data.TANK||eb.cls==Data.SPACE)eAgro=true;}
        if(eThrower&&!hasAntiThrower)g.gaps.add("no answer to their thrower");
        if(eAgro&&!hasAnti&&!hasTank)g.gaps.add("no anti-tank vs their aggro");
        if(s.mode==2&&!ours.isEmpty()&&!hasSafe)g.gaps.add("no big safe damage (Heist)");
        if(Data.MAP_TYPE[s.mode][s.map]==0&&!ours.isEmpty()&&!hasLong)g.gaps.add("no long range on an open map");
        if(s.mode==1&&!ours.isEmpty()&&!hasTank&&!hasSpace)g.gaps.add("no pressure to score (Brawl Ball)");
        if(ours.size()>=2){
            int mid=0,side=0,flexL=0;
            for(String o:ours){int lo=Data.laneOf(s.mode,s.map,o);
                if(lo==0)mid++;else if(lo==1)side++;else flexL++;}
            if(mid==0&&flexL==0)g.gaps.add("nobody in mid");
            if(side==0&&flexL==0)g.gaps.add("no side lane duelist");
            if(mid>=2&&side==0)g.gaps.add("two mids, side lanes open");
        }
        if(g.gaps.isEmpty()&&!s.enemies.isEmpty())g.gaps.add("no glaring gaps");
        return g;
    }

    /** Plan de jeu court après la draft (v15) : lanes, combo, hyper, objectif. */
    public static List<String> gamePlan(State s,String myPick){
        List<String> out=new ArrayList<>();
        Set<String> ours=new LinkedHashSet<>(s.allies);
        if(myPick!=null)ours.add(myPick);
        String mid=null; List<String> sides=new ArrayList<>();
        for(String o:ours){int lo=Data.laneOf(s.mode,s.map,o);
            if(lo==0&&mid==null)mid=o;else sides.add(o);}
        if(mid!=null)out.add("Lanes: "+mid+" in mid"
            +(sides.isEmpty()?"":", "+String.join(" and ",sides)+" in side lanes")+".");
        for(Object[] cb:Data.COMBOS){
            if(ours.contains((String)cb[0])&&ours.contains((String)cb[1])){
                out.add("Combo "+cb[0]+" + "+cb[1]+": "+cb[4]+".");break;}
        }
        for(String e:s.enemies)for(Object[] cb:Data.COMBOS){
            String partner=e.equals(cb[0])?(String)cb[1]:e.equals(cb[1])?(String)cb[0]:null;
            if(partner!=null&&!s.bans.contains(partner)&&!ours.contains(partner)
                &&!s.enemies.contains(partner)&&(Integer)cb[2]>=16){
                out.add("Watch out, possible enemy combo: "+cb[0]+" + "+cb[1]+".");e=null;break;}
            if(e==null)break;
        }
        if(myPick!=null)for(String h:Data.HYPER_MODE[s.mode])
            if(h.equals(myPick)){out.add("Save your hypercharge for the decisive moment in "
                +Data.MODES[s.mode]+".");break;}
        String obj=s.mode==0?"Protect the gem carrier, do not die during the countdown."
            :s.mode==1?"Create the opening before shooting, one defender stays back."
            :s.mode==2?"Safe damage first, do not chase their aggro."
            :s.mode==3?"Hold the zone, do not leave for a free kill."
            :s.mode==4?"Do not give up the first star, play the clock."
            :"No free deaths, first elimination decides the round.";
        out.add(obj);
        return out;
    }
    /** Conseils en game pendant la préparation (v48, demande Tristan
     *  28 déc. 2026, comme l'overlay de Maxime : qui focus, de qui se
     *  méfier, quoi jouer selon le matchup). Trois lignes courtes,
     *  noms en anglais. myPick peut être null avant qu'il appuie sur
     *  son brawler : conseils d'équipe, puis personnalisés. */
    public static List<String> gameAdvice(State s,String myPick){
        List<String> out=new ArrayList<>();
        if(s.enemies.isEmpty())return out;
        Set<String> mine=myPick!=null&&Data.COUNTERS.get(myPick)!=null
            ?Data.COUNTERS.get(myPick):Collections.emptySet();
        // Focus: l'ennemi à tomber en premier. On favorise celui que
        // Tristan counter, les supports qui soignent et les throwers
        // qui zonent, on évite de focus le tank et celui qui le counter.
        String focus=null;double best=-1e9;String focusWhy="";
        for(String e:s.enemies){
            Data.B eb=Data.BY_NAME.get(e);if(eb==null)continue;
            double sc=eb.meta+SeasonStats.banThreat(s.mode,s.map,e)*40;
            String why="biggest threat on their team";
            if(mine.contains(e)){sc+=34;why="you counter them";}
            else for(String a:s.allies){
                Set<String> c=Data.COUNTERS.get(a);
                if(c!=null&&c.contains(e)){sc+=11;why=a+" counters them";break;}
            }
            if(eb.cls==Data.SUPPORT||Data.has(e,Data.T_HEAL)){
                sc+=15;if(!mine.contains(e))why="support, cut the heal first";}
            if(eb.cls==Data.THROWER){sc+=9;
                if(!mine.contains(e))why="thrower, do not let them zone";}
            if(eb.cls==Data.TANK)sc-=13;
            Set<String> ec=Data.COUNTERS.get(e);
            if(myPick!=null&&ec!=null&&ec.contains(myPick))sc-=22;
            if(sc>best){best=sc;focus=e;focusWhy=why;}
        }
        if(focus!=null)out.add("Focus: "+focus+" · "+focusWhy+".");
        // Watch out: de qui se méfier. D'abord celui qui counter
        // Tristan, sinon la plus grosse menace restante.
        String danger=counterAlert(s,myPick);String dangerWhy=null;
        if(danger!=null)dangerWhy="counters you, keep your distance";
        if(danger==null){
            double bd=-1e9;
            for(String e:s.enemies){
                if(e.equals(focus))continue;
                Data.B eb=Data.BY_NAME.get(e);if(eb==null)continue;
                double sc=eb.meta+SeasonStats.banThreat(s.mode,s.map,e)*40;
                if(eb.cls==Data.SPACE||Data.has(e,Data.T_INVIS))sc+=8;
                if(sc>bd){bd=sc;danger=e;}
            }
            if(danger!=null){
                Data.B db=Data.BY_NAME.get(danger);
                dangerWhy=db.cls==Data.THROWER?"thrower behind walls, go around"
                    :Data.has(danger,Data.T_INVIS)?"can come in invisible, save your gadget"
                    :db.cls==Data.SPACE?"can jump on you, stay grouped"
                    :Data.has(danger,Data.T_CC)?"their control can lock you down, play walls"
                    :"biggest damage on their team, do not trade alone";
            }
        }
        if(danger!=null)out.add("Watch out: "+danger+" · "+dangerWhy+".");
        // Play: lane de Tristan si connue, combo allié, objectif mode.
        StringBuilder play=new StringBuilder("Play: ");
        int lane=myPick!=null?Data.laneOf(s.mode,s.map,myPick):-1;
        if(lane==0)play.append("mid. ");
        else if(lane==1)play.append("side lane, win your duel. ");
        for(Object[] cb:Data.COMBOS){
            if(s.allies.contains((String)cb[0])&&s.allies.contains((String)cb[1])){
                play.append("Combo ").append(cb[0]).append(" + ")
                    .append(cb[1]).append(". ");break;}
        }
        play.append(s.mode==0?"Protect the gem carrier."
            :s.mode==1?"Create the opening before shooting."
            :s.mode==2?"Safe damage first."
            :s.mode==3?"Hold the zone, no chasing."
            :s.mode==4?"Do not give up the first star."
            :"First elimination is decisive.");
        out.add(play.toString());
        return out;
    }
    /** Ennemi qui counter directement le pick envisagé, ou null. */
    public static String counterAlert(State s,String envisaged){
        if(envisaged==null)return null;
        for(String e:s.enemies){
            Set<String> ec=Data.COUNTERS.get(e);
            if(ec!=null&&ec.contains(envisaged))return e;
        }
        return null;
    }
}
