package fr.tristan.brawldraft;

import android.content.*;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Collection de Tristan : par brawler, niveau, hypercharge, buffies,
 * gears, star powers. -1 = inconnu. Stocké dans SharedPreferences
 * "draft", clé "collection", entrées
 * "Nom|niveau|hyper|buffies|gears|stars|dernierVu(secondes)".
 * Le scan d'écran remplit le niveau ; hyper/buffies/gears/stars sont des
 * icônes en jeu, pas du texte : correction manuelle dans l'appli.
 *
 * Scan incrémental (v11, retour Tristan 27 décembre 2026 : « a chaque
 * fois tu retiens ce que tu as vu les fois précédentes pour ne pas avoir
 * a tout remontrer et tu update les infos si tu vois des changements ») :
 * la fusion ne fait que monter les infos connues. Un niveau lu plus bas
 * que le niveau mémorisé est ignoré (erreur OCR probable, un niveau ne
 * baisse jamais en jeu). Chaque changement réel est journalisé et
 * affiché, le reste est conservé tel quel.
 */
public class Collection {
    public static class Info{
        public int power=-1,hyper=-1,buffies=-1,gears=-1,stars=-1,gadgets=-1;
        public String gearNames=""; // noms des gears possédés (v24, import API)
        public long lastSeen=0; // secondes epoch du dernier scan qui l'a vu
        public Info(){}
        Info(int p,int h,int b,int g,int s,long seen){
            power=p;hyper=h;buffies=b;gears=g;stars=s;lastSeen=seen;}
        public Info copy(){Info i=new Info(power,hyper,buffies,gears,stars,lastSeen);
            i.gadgets=gadgets;i.gearNames=gearNames;return i;}
    }
    /** Nom stocké -> nom officiel anglais (v42 : français du jeu et
     *  anciennes orthographes, Barry = Berry, Corbac = Crow...). */
    public static String fixName(String name){
        return Data.englishName(name);
    }
    public static Set<String> loadPool(SharedPreferences prefs){
        Set<String> out=new HashSet<>();
        for(String n:prefs.getStringSet("pool",new HashSet<>()))out.add(fixName(n));
        return out;
    }
    public static Map<String,Info> load(SharedPreferences prefs){
        Map<String,Info> out=new HashMap<>();
        for(String e:prefs.getStringSet("collection",new HashSet<>())){
            String[] f=e.split("\\|"); if(f.length<5)continue;
            try{
                Info i=new Info(Integer.parseInt(f[1]),Integer.parseInt(f[2]),
                    Integer.parseInt(f[3]),Integer.parseInt(f[4]),
                    f.length>5?Integer.parseInt(f[5]):-1,
                    f.length>6?Long.parseLong(f[6]):0);
                if(f.length>7)i.gadgets=Integer.parseInt(f[7]); // v20, import API
                if(f.length>8)i.gearNames=f[8].replace(","," · "); // v24
                out.put(fixName(f[0]),i);
            }catch(Exception ignored){}
        }
        return out;
    }
    public static void save(SharedPreferences prefs,Map<String,Info> map){
        Set<String> out=new HashSet<>();
        for(Map.Entry<String,Info> e:map.entrySet()){
            Info i=e.getValue();
            out.add(e.getKey()+"|"+i.power+"|"+i.hyper+"|"+i.buffies+"|"
                +i.gears+"|"+i.stars+"|"+i.lastSeen+"|"+i.gadgets
                +"|"+i.gearNames.replace(" · ",",").replace("|",""));
        }
        prefs.edit().putStringSet("collection",out).apply();
    }
    /**
     * Fusionne un écran scanné (nom -> niveau lu, -1 si sans niveau)
     * dans la collection mémorisée. Ne dégrade jamais une info connue.
     * Retourne les changements réels, en français, prêts à afficher.
     */
    public static List<String> mergeScan(Map<String,Info> coll,
            Map<String,Integer> found,long nowSec){
        List<String> changes=new ArrayList<>();
        List<String> names=new ArrayList<>(found.keySet());
        Collections.sort(names);
        for(String name:names){
            int read=found.get(name);
            Info old=coll.get(name);
            if(old==null){
                Info i=new Info(); i.lastSeen=nowSec;
                if(read>0)i.power=read;
                coll.put(name,i);
                changes.add(read==11?name+" : nouveau, niveau 11 (maxé !)"
                    :read>0?name+" : nouveau, niveau "+read
                    :name+" : nouveau (niveau non lu)");
            }else{
                old.lastSeen=nowSec;
                if(read>0&&read>old.power){
                    changes.add(old.power>0
                        ?name+" : niveau "+old.power+" → "+read
                            +(read==11?" (maxé !)":"")
                        :name+" : niveau "+read+(read==11?" (maxé !)":""));
                    old.power=read;
                }
                // read <= old.power : rien à changer, info déjà mémorisée
            }
        }
        return changes;
    }
    /** Changements entre deux états d'un brawler (correction manuelle). */
    public static List<String> diff(String name,Info before,Info after){
        List<String> out=new ArrayList<>();
        if(after.power!=before.power&&after.power>0)
            out.add(name+" : niveau "+after.power+(after.power==11?" (maxé !)":""));
        if(after.hyper!=before.hyper&&after.hyper>=0)
            out.add(name+" : hypercharge "+(after.hyper==1?"obtenue":"absente"));
        if(after.buffies!=before.buffies&&after.buffies>=0)
            out.add(name+" : buffies "+after.buffies+"/3");
        if(after.gears!=before.gears&&after.gears>=0)
            out.add(name+" : gears "+after.gears+"/2"
                +(after.gearNames.isEmpty()?"":" ("+after.gearNames+")"));
        if(after.stars!=before.stars&&after.stars>=0)
            out.add(name+" : star powers "+after.stars+"/2");
        if(after.gadgets!=before.gadgets&&after.gadgets>=0)
            out.add(name+" : gadgets "+after.gadgets+"/2");
        return out;
    }
    /** Journalise les changements (30 derniers) + date du dernier scan. */
    public static void recordChanges(SharedPreferences prefs,
            List<String> changes,boolean isScan){
        long now=System.currentTimeMillis()/1000;
        List<String> log=new ArrayList<>(
            prefs.getStringSet("collectionChanges",new HashSet<>()));
        for(String c:changes)log.add(now+"|"+c);
        log.sort((a,b)->b.compareTo(a)); // plus récents d'abord (epoch même longueur)
        if(log.size()>30)log=log.subList(0,30);
        SharedPreferences.Editor ed=prefs.edit()
            .putStringSet("collectionChanges",new HashSet<>(log));
        if(isScan)ed.putLong("lastCollectionScan",now);
        ed.apply();
    }
    /** Journal lisible, plus récent d'abord. */
    public static List<String> changeLog(SharedPreferences prefs){
        List<String> log=new ArrayList<>(
            prefs.getStringSet("collectionChanges",new HashSet<>()));
        log.sort((a,b)->b.compareTo(a));
        List<String> out=new ArrayList<>();
        SimpleDateFormat df=new SimpleDateFormat("d MMM HH:mm",Locale.FRANCE);
        for(String e:log){
            int cut=e.indexOf('|'); if(cut<0)continue;
            try{out.add(df.format(new Date(Long.parseLong(e.substring(0,cut))*1000))
                +" — "+e.substring(cut+1));}catch(Exception ignored){}
        }
        return out;
    }
    public static String lastScanText(SharedPreferences prefs){
        long t=prefs.getLong("lastCollectionScan",0);
        if(t==0)return "jamais scannée";
        return "dernier scan le "+new SimpleDateFormat("d MMM à HH:mm",
            Locale.FRANCE).format(new Date(t*1000));
    }
    /** Badge court pour la grille du pool. */
    public static String badge(Info i){
        if(i==null)return "";
        StringBuilder sb=new StringBuilder();
        if(i.power>0&&i.power<11)sb.append(" p").append(i.power);
        if(i.hyper==1)sb.append(" ⚡"); else if(i.hyper==0)sb.append(" sans⚡");
        if(i.stars==0)sb.append(" sans★");
        else if(i.stars>0)sb.append(" ★").append(i.stars);
        if(i.gears>=0)sb.append(" ⚙").append(i.gears).append("/2");
        if(i.buffies>=0)sb.append(" B").append(i.buffies).append("/3");
        if(i.gadgets>=0)sb.append(" Ga").append(i.gadgets).append("/2");
        return sb.toString();
    }
}
