package fr.tristan.brawldraft;

import java.util.*;

/**
 * Gadget / star power / hypercharge conseillés pour le pick choisi.
 * Noms de builds classiques, à vérifier en jeu (les builds changent avec
 * les patches). Brawler absent = donnée inconnue, on le dit.
 * Format : {gadget, star power, hypercharge, variante si agro ennemi}
 */
public class Loadouts {
    static final Map<String,String[]> M=new HashMap<>();
    static{
        put("Surge","Power Shield","Serve Ice Cold","Hypercharge pour le teamfight, pas en 1v1","Power Shield obligatoire contre l'agro");
        put("Lou","Ice Block","Hypothermia","Hypercharge sur la zone/objective","Ice Block pour survivre au dive");
        put("Colette","Gotcha!","Mass Tax","Hypercharge aller-retour sur le tank/coffre","Na-ah! si beaucoup de dégâts entrants");
        put("Otis","Dormant Star","Stencil Glue","Hypercharge pour lock le carry ennemi","Dormant Star contre l'assassin");
        put("Chester","Candy Beans","Bell'O'Mania","Hypercharge selon le super tiré, garde le stun","Spicy Dice si tu veux forcer le stun");
        put("Crow","Slowing Toxin","Extra Toxic","Hypercharge pour finir les low HP","Defense Booster contre l'agro");
        put("Colt","Silver Bullet","Magnum Special","Hypercharge en ligne sur le coffre/zone","Speedloader si map fermée");
        put("Emz","Friendzoner","Bad Karma","Hypercharge pour tenir la zone","Friendzoner contre les tanks qui rushent");
        put("Cordelius","Poison Mushroom","Comboshrooms","Hypercharge sur le carry isolé","Replanting pour esquiver");
        put("Spike","Life Plant","Curveball","Hypercharge sur le choke","Popping Pincushion contre l'agro proche");
        put("Mr. P","Porter Reinforcements","Handle With Care","Hypercharge pour saturer les snipers","Service Bell si tes porteurs meurent vite");
        put("Bo","Tripwire","Snatch 'n' Grab","Hypercharge pour verrouiller le mid","Super Totem si compo super-dépendante");
        put("Jessie","Spark Plug","Energize","Hypercharge tourelle sur l'objectif","Recoil Spring si tourelle focus");
        put("Rico","Bouncy Castle","Super Bouncy","Hypercharge dans les couloirs","Multiball Launcher contre l'agro proche");
        put("Amber","Dancing Flames","Wild Flames","Hypercharge pour brûler la zone","Dancing Flames contre l'assassin");
        put("Nita","Faux Fur","Hyper Bear","Hypercharge ours sur l'objectif","Bear Paws pour stun l'agro");
        put("Gene","Lamp Blowout","Magic Puffs","Hypercharge pull sur le carry","Lamp Blowout contre l'assassin");
        put("Sandy","Sweet Dreams","Rude Sands","Hypercharge pour l'engage d'équipe","Sleep Stimulator pour survivre");
        put("Stu","Speed Zone","Zero Drag","Hypercharge dashs enchaînés","Breakthrough contre les murs/throwers");
        put("Leon","Lollipop Drop","Invisiheal","Hypercharge invisibilité pour le flank","Clone Projector pour bait les supers");
        put("Mandy","Hard Candy","In My Sights","Hypercharge en ligne droite sur l'objectif","Cookie Crumbs si map fermée");
        put("Belle","Reverse Polarity","Grounded","Hypercharge marque sur le tank","Nest Egg contre l'assassin");
        put("Brock","Rocket Fuel","Rocket No. Four","Hypercharge pour ouvrir la map","Rocket Laces pour fuir l'agro");
        put("Piper","Auto Aimer","Snappy Sniping","Hypercharge pour fuir/repositionner","Homemade Recipe si map fermée");
        put("Byron","Shot In The Arm","Malaise","Hypercharge heal/dégâts sur le teamfight","Booster Shots si compo tank");
        put("Gus","Kooky Popper","Health Bonanza","Hypercharge bouclier sur le carry","Soul Switcher en urgence");
        put("Tick","Last Hurrah","Well Oiled","Hypercharge tête sur l'objectif","Last Hurrah contre l'assassin");
        put("Barley","Sticky Syrup Mixer","Medical Use","Hypercharge sur la zone","Herbal Tonic pour tenir");
        put("Dynamike","Satchel Charge","Demolition","Hypercharge sur le regroupement","Fidget Spinner pour fuir");
        put("Edgar","Hardcore","Fisticuffs","Hypercharge jump sur la backline","Let's Fly pour jump plus souvent");
        put("Mortis","Survival Shovel","Coiled Snake","Hypercharge dashs sur les low HP","Combo Spinner contre les spawns");
        put("Fang","Roundhouse Kick","Fresh Kicks","Hypercharge chaîne sur les squishies","Corn-Fu contre l'agro proche");
        put("Buzz","X-Ray Shades","Eyes Sharp","Hypercharge stun sur le carry","Reserve Buoy pour revenir");
        put("El Primo","Asteroid Belt","Meteor Rush","Hypercharge jump sur le regroupement","Suplex Supplement pour sortir un tank");
        put("Bibi","Vitamin Booster","Home Run","Hypercharge bulle sur l'objectif","Extra Sticky contre les fuyards");
        put("Ash","Chill Pill","Mad As Heck","Hypercharge rats sur la zone","Rotten Banana pour la rage");
        put("Frank","Active Noise Canceling","Sponge","Hypercharge stun de zone","Irresistible Attraction pour grouper");
        put("Bull","Stomper","Tough Guy","Hypercharge charge sur l'objectif","T-Bone Injector pour tenir");
        put("Rosa","Grow Light","Thorny Gloves","Hypercharge bouclier pour tenir la zone","Unfriendly Bushes contre les campeurs");
        put("Max","Phase Shifter","Super Charged","Hypercharge vitesse d'équipe pour l'objectif","Sneaky Sneakers pour reset");
        put("Kit","Cardboard Box","Overly Attached","Hypercharge sur le tank allié","Cheeseburger pour heal");
        put("Poco","Tuning Fork","Da Capo!","Hypercharge heal d'équipe","Protective Tunes contre les CC");
        put("Shelly","Fast Forward","Shell Shock","Hypercharge super sur l'agro","Clay Pigeons si map ouverte");
        put("Bea","Honey Molasses","Insta Beaload","Hypercharge ralentissement de zone","Rattled Hive contre l'agro");
        put("Griff","Piggy Bank","Keep The Change","Hypercharge dégâts de zone","Coin Shower pour finir");
        put("Gale","Twister","Blustery Blow","Hypercharge pour repousser de l'objectif","Spring Ejector pour la mobilité");
        put("Janet","Drop The Bass","Vocal Warm Up","Hypercharge sur la zone","Backstage Pass pour fuir");
        put("8-Bit","Cheat Cartridge","Boosted Booster","Hypercharge tourelle dégâts","Extra Credits pour repositionner");
        put("Penny","Salty Barrel","Master Blaster","Hypercharge mortier sur l'objectif","Pocket Detonator contre l'agro");
        put("Squeak","Windup","Chain Reaction","Hypercharge sur le regroupement","Residue pour ralentir");
        put("Darryl","Recoiling Rotator","Steel Hoops","Hypercharge double roll sur la backline","Tar Barrel pour ralentir");
        put("Jacky","Pneumatic Booster","Counter Crush","Hypercharge pour grouper les ennemis","Rebuild pour ouvrir les murs");
        // Ajout v12 : 23 brawlers, kits vérifiés wiki
        put("Bonnie","Crash Test","Black Powder","Hypercharge stun sur le regroupement","Sugar Rush pour fuir l'agro");
        put("Carl","Flying Hook","Power Throw","Hypercharge spin sur l'objectif","Heat Ejector pour tenir la zone");
        put("Charlie","Spiders","Digestive","Hypercharge cocoon sur le carry","Personal Space contre l'assassin");
        put("Cosmo","Planetary Pushback","Precession","Hypercharge root sur le regroupement","Planetary Pushback contre l'agro");
        put("Eve","Gotta Go!","Unnatural Order","Hypercharge hatchlings sur la zone","Motherly Love pour heal");
        put("Finx","Back to the Finxture","Hieroglyph Halt","Hypercharge zone temporelle sur l'objectif","No Escape contre l'assassin");
        put("Gigi","Disappearing Act","Plié Protection","Hypercharge téléport sur la backline","Longer Strings pour la portée");
        put("Glowy","Slippery Savior","Biotic Ecosystem","Hypercharge fear sur le regroupement","More Lumens! pour le tether");
        put("Gray","Walking Cane","Fake Injury","Hypercharge portails pour l'engage","Grand Piano pour ouvrir les murs");
        put("Jae-yong","Time For a Slow Song","The Crowd Goes Mild","Hypercharge mode selon l'équipe groupée","Weekend Warrior pour la vitesse");
        put("Lola","Stunt Double","Improvise","Hypercharge clone sur l'objectif","Freeze Frame pour swap et heal");
        put("Meeple","Ragequit","Do Not Pass Go","Hypercharge à travers murs sur la zone","Mansions of Meeple pour piéger");
        put("Meg","Jolting Volts","Force Field","Hypercharge mecha sur l'objectif","Repurpose pour heal le mecha");
        put("Mina","Windmill","Zum Zum Zum","Hypercharge sur le regroupement","Capo-What? contre les projectiles");
        put("Najia","Najia Jar","Poisonous Protector","Hypercharge serpents sur la zone","Poison Puddles pour la zone poison");
        put("Nani","Warpin' Time","Autofocus","Hypercharge Peep sur le regroupement","Return to Sender contre les snipers");
        put("Rey","Queen's Gambit","Clock Management","Hypercharge marques sur l'équipe ennemie","Rey Lopez pour repousser l'assassin");
        put("Ruby","Shuffle and Cut","Lucky Number","Hypercharge zone anti-dash sur l'objectif","Stack the Deck pour heal");
        put("Ruffs","Take Cover","Air Superiority","Hypercharge buff sur le carry allié","Air Support pour ouvrir les murs");
        put("Sam","Magnetic Field","Hearty Recovery","Hypercharge poings sur l'objectif","Pulse Repellent contre l'agro");
        put("Starr Nova","Floaty Time","Power Level: Maximum!","Hypercharge invulnérable sur la backline","Shining Starr pour heal l'équipe");
        put("Tara","Psychic Enhancer","Black Portal","Hypercharge pull sur le regroupement","Support from Beyond pour les ombres");
        put("Thunder Frogs","Double Jumpers","Leech Landing","Hypercharge sauts sur l'objectif","Soothing Shock pour heal");
        put("Pam","Scrapsucker","Mama's Hug","Hypercharge tourelle heal sur la zone","Pulse Modulator pour burst heal");
    }
    static void put(String n,String g,String s,String h,String alt){M.put(n,new String[]{g,s,h,alt});}

    /** Conseil loadout selon ennemis/map, ou null si donnée inconnue. */
    public static String advice(Engine.State st,String pick){
        String[] l=M.get(pick);
        if(l==null)return null;
        boolean agro=false;
        for(String e:st.enemies){Data.B eb=Data.BY_NAME.get(e);
            if(eb!=null&&(eb.cls==Data.SPACE||eb.cls==Data.TANK))agro=true;}
        return "Gadget : "+l[0]+" • Star power : "+l[1]+" • "+l[2]
            +(agro?" • Contre leur agro : "+l[3]:"");
    }

    /** Gears conseillés selon map, classe du pick et ennemis (v27).
     *  Règles courtes : bushy = vitesse/vision, sniper = dégâts/bouclier,
     *  tank/space maker = vie/dégâts, thrower/control = recharge. */
    public static String gearsAdvice(Engine.State st,String pick){
        Data.B b=Data.BY_NAME.get(pick);
        int type=(st.mode>=0&&st.map>=0)?Data.MAP_TYPE[st.mode][st.map]:1;
        boolean agro=false,sniper=false;
        for(String e:st.enemies){Data.B eb=Data.BY_NAME.get(e);
            if(eb==null)continue;
            if(eb.cls==Data.SPACE||eb.cls==Data.TANK)agro=true;
            if(eb.cls==Data.SNIPER)sniper=true;}
        if(type==2&&(b!=null&&(b.cls==Data.TANK||b.cls==Data.SPACE)))
            return "Vitesse + Dégâts (map bushy, tu dois fermer la distance)";
        if(type==2)return "Vision + Bouclier (map bushy, repère l'agro caché)";
        if(b!=null&&b.cls==Data.SNIPER)
            return sniper?"Dégâts + Bouclier (duel de snipers)"
                :"Dégâts + Vie (tiens ta lane de loin)";
        if(b!=null&&(b.cls==Data.TANK||b.cls==Data.SPACE))
            return agro?"Vie + Dégâts (tu encaisses leur agro)"
                :"Dégâts + Vie (pression sur l'objectif)";
        if(b!=null&&(b.cls==Data.THROWER||b.cls==Data.CONTROL))
            return "Recharge + Bouclier (zone en continu, survie au dive)";
        if(b!=null&&b.cls==Data.SUPPORT)
            return "Vie + Recharge (reste en vie pour ton équipe)";
        return agro?"Bouclier + Dégâts (survie à leur agro)"
            :"Dégâts + Bouclier";
    }
}
