package fr.tristan.brawldraft;

import java.util.*;

/**
 * Gadget / star power / hypercharge conseillés pour le pick choisi.
 * Tristan (28 déc. 2026) : pas les noms, juste le chiffre, 1 ou 2,
 * comme dans l'écran de détail du jeu. Ordre vérifié sur la liste
 * publiée des kits (gadget 1/2, star power 1/2), Rey et Ruby compris.
 * Brawler absent = donnée inconnue, on le dit.
 * Format : {gadget 1|2, star power 1|2, hypercharge, variante agro}
 */
public class Loadouts {
    static final Map<String,String[]> M=new HashMap<>();
    static{
        put("Surge","2","2","Hypercharge for the teamfight, not 1v1","gadget 2 is a must vs aggro");
        put("Lou","1","2","Hypercharge on the zone/objective","gadget 1 to survive the dive");
        put("Colette","2","2","Hypercharge back and forth on the tank/safe","gadget 1 if taking lots of damage");
        put("Otis","1","1","Hypercharge to lock down the enemy carry","gadget 1 vs the assassin");
        put("Chester","2","1","Hypercharge depends on the Super rolled, save the stun","gadget 1 to force the stun");
        put("Crow","2","1","Hypercharge to finish low-HP targets","gadget 1 vs aggro");
        put("Colt","2","2","Hypercharge in a line on the safe/zone","gadget 1 on closed maps");
        put("Emz","1","1","Hypercharge to hold the zone","gadget 1 vs rushing tanks");
        put("Cordelius","2","1","Hypercharge on the isolated carry","gadget 1 to dodge");
        put("Spike","2","2","Hypercharge on the choke","gadget 1 vs close-range aggro");
        put("Mr. P","2","1","Hypercharge to overwhelm snipers","gadget 1 if your porters die fast");
        put("Bo","2","2","Hypercharge to lock down mid","gadget 1 if your comp is Super-reliant");
        put("Jessie","1","1","Hypercharge turret on the objective","gadget 2 if your turret gets focused");
        put("Rico","2","1","Hypercharge in corridors","gadget 1 vs close-range aggro");
        put("Amber","2","1","Hypercharge to burn the zone","gadget 2 vs the assassin");
        put("Nita","2","2","Hypercharge bear on the objective","gadget 1 to stun aggro");
        put("Gene","1","1","Hypercharge pull on the carry","gadget 1 vs the assassin");
        put("Sandy","2","2","Hypercharge for the team engage","gadget 1 to survive");
        put("Stu","1","1","Hypercharge chained dashes","gadget 2 vs walls/throwers");
        put("Leon","2","2","Hypercharge invisibility for the flank","gadget 1 to bait Supers");
        put("Mandy","1","1","Hypercharge in a straight line on the objective","gadget 2 on closed maps");
        put("Belle","2","2","Hypercharge mark on the tank","gadget 1 vs the assassin");
        put("Brock","2","2","Hypercharge to open up the map","gadget 1 to escape aggro");
        put("Piper","1","2","Hypercharge to escape/reposition","gadget 2 on closed maps");
        put("Byron","1","1","Hypercharge heal/damage in the teamfight","gadget 2 vs tank comps");
        put("Gus","1","1","Hypercharge shield on the carry","gadget 2 in emergencies");
        put("Tick","2","1","Hypercharge head on the objective","gadget 2 vs the assassin");
        put("Barley","1","1","Hypercharge on the zone","gadget 2 to hold");
        put("Dynamike","2","2","Hypercharge on grouped enemies","gadget 1 to escape");
        put("Edgar","2","2","Hypercharge jump on the backline","gadget 1 to jump more often");
        put("Mortis","2","2","Hypercharge dashes on low-HP targets","gadget 1 vs spawns");
        put("Fang","2","1","Hypercharge chain on squishies","gadget 1 vs close-range aggro");
        put("Buzz","2","2","Hypercharge stun on the carry","gadget 1 to get back");
        put("El Primo","2","2","Hypercharge jump on grouped enemies","gadget 1 to throw a tank out");
        put("Bibi","1","1","Hypercharge bubble on the objective","gadget 2 vs runners");
        put("Ash","1","2","Hypercharge rats on the zone","gadget 2 for rage");
        put("Frank","1","2","Hypercharge area stun","gadget 2 to group enemies");
        put("Bull","2","2","Hypercharge charge on the objective","gadget 1 to hold");
        put("Rosa","1","2","Hypercharge shield to hold the zone","gadget 2 vs campers");
        put("Max","1","1","Hypercharge team speed for the objective","gadget 2 to reset");
        put("Kit","1","2","Hypercharge on the allied tank","gadget 2 to heal");
        put("Poco","1","1","Hypercharge team heal","gadget 2 vs CC");
        put("Shelly","1","1","Hypercharge Super on the aggro","gadget 2 on open maps");
        put("Bea","1","1","Hypercharge zone slow","gadget 2 vs aggro");
        put("Griff","1","1","Hypercharge area damage","gadget 2 to finish");
        put("Gale","2","2","Hypercharge to push enemies off the objective","gadget 1 for mobility");
        put("Janet","1","2","Hypercharge on the zone","gadget 2 to escape");
        put("8-Bit","1","1","Hypercharge damage turret","gadget 2 to reposition");
        put("Penny","1","2","Hypercharge mortar on the objective","gadget 2 vs aggro");
        put("Squeak","1","1","Hypercharge on grouped enemies","gadget 2 to slow");
        put("Darryl","1","1","Hypercharge double roll on the backline","gadget 2 to slow");
        put("Jacky","1","1","Hypercharge to group enemies","gadget 2 to open walls");
        // Ajout v12 : 23 brawlers, kits vérifiés wiki
        put("Bonnie","2","1","Hypercharge stun on grouped enemies","gadget 1 to escape aggro");
        put("Carl","2","1","Hypercharge spin on the objective","gadget 1 to hold the zone");
        put("Charlie","1","1","Hypercharge cocoon on the carry","gadget 2 vs the assassin");
        put("Cosmo","1","1","Hypercharge root on grouped enemies","gadget 1 vs aggro");
        put("Eve","1","1","Hypercharge hatchlings on the zone","gadget 2 to heal");
        put("Finx","1","1","Hypercharge time zone on the objective","gadget 2 vs the assassin");
        put("Gigi","2","1","Hypercharge teleport on the backline","gadget 1 for range");
        put("Glowy","1","1","Hypercharge fear on grouped enemies","gadget 2 for the tether");
        put("Gray","1","1","Hypercharge portals for the engage","gadget 2 to open walls");
        put("Jae-yong","2","1","Hypercharge mode based on grouped team","gadget 1 for speed");
        put("Lola","2","1","Hypercharge clone on the objective","gadget 1 to swap and heal");
        put("Meeple","2","1","Hypercharge through walls on the zone","gadget 1 to trap");
        put("Meg","1","1","Hypercharge mech on the objective","gadget 2 to heal the mech");
        put("Mina","1","1","Hypercharge on grouped enemies","gadget 2 vs projectiles");
        put("Najia","2","1","Hypercharge snakes on the zone","gadget 1 for the poison zone");
        put("Nani","1","1","Hypercharge Peep on grouped enemies","gadget 2 vs snipers");
        put("Rey","1","1","Hypercharge marks on the enemy team","gadget 2 to push back the assassin");
        put("Ruby","1","1","Hypercharge anti-dash zone on the objective","gadget 2 to heal");
        put("Ruffs","1","1","Hypercharge buff on the allied carry","gadget 2 to open walls");
        put("Sam","1","1","Hypercharge fists on the objective","gadget 2 vs aggro");
        put("Starr Nova","1","1","Hypercharge invulnerable on the backline","gadget 2 to heal the team");
        put("Tara","1","2","Hypercharge pull on grouped enemies","gadget 2 for the shadows");
        put("Thunder Frogs","1","1","Hypercharge jumps on the objective","gadget 2 to heal");
        put("Pam","2","1","Hypercharge heal turret on the zone","gadget 1 for burst heal");
    }
    static void put(String n,String g,String s,String h,String alt){M.put(n,new String[]{g,s,h,alt});}

    /** Conseil loadout selon ennemis/map, ou null si donnée inconnue. */
    public static String advice(Engine.State st,String pick){
        String[] l=M.get(pick);
        if(l==null)return null;
        boolean agro=false;
        for(String e:st.enemies){Data.B eb=Data.BY_NAME.get(e);
            if(eb!=null&&(eb.cls==Data.SPACE||eb.cls==Data.TANK))agro=true;}
        return "Gadget "+l[0]+" • Star power "+l[1]+" • "+l[2]
            +(agro?" • Vs their aggro: "+l[3]:"");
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
            return "Speed + Damage (bushy map, close the distance)";
        if(type==2)return "Vision + Shield (bushy map, spot hidden aggro)";
        if(b!=null&&b.cls==Data.SNIPER)
            return sniper?"Damage + Shield (sniper duel)"
                :"Damage + Health (hold your lane from range)";
        if(b!=null&&(b.cls==Data.TANK||b.cls==Data.SPACE))
            return agro?"Health + Damage (you tank their aggro)"
                :"Damage + Health (pressure the objective)";
        if(b!=null&&(b.cls==Data.THROWER||b.cls==Data.CONTROL))
            return "Reload + Shield (constant zoning, survive dives)";
        if(b!=null&&b.cls==Data.SUPPORT)
            return "Health + Reload (stay alive for your team)";
        return agro?"Shield + Damage (survive their aggro)"
            :"Damage + Shield";
    }
}
