package fr.tristan.brawldraft;

import android.content.SharedPreferences;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Récupération automatique des parties ranked (v38, question Tristan
 * 28 déc. 2026 : « Est ce que pour chaque partie plutôt que
 * d'indiquer moi même l'issue, l'App pourra récup les infos des
 * games que de ranked grâce à l'api »).
 *
 * Source : API officielle, GET /v1/players/{tag}/battlelog, même
 * route proxy RoyaleAPI et même clé personnelle que l'import par tag.
 * Le ranked EST distingué dans les données : battle.type vaut
 * "soloRanked" ou "teamRanked" (vérifié le 28 déc. 2026). On ne
 * garde que ces parties, les autres types sont ignorés.
 *
 * Limites honnêtes : l'API ne donne que les 25 dernières batailles,
 * sans bans ni ordre de draft, et le résultat est celui de chaque
 * manche du set. La synchro tourne à l'ouverture de l'appli, au
 * démarrage de l'overlay (au plus toutes les 5 minutes) et sur
 * demande dans l'historique : tant qu'il ouvre l'appli ou l'overlay
 * régulièrement, rien n'est perdu. Déduplication par clé de partie,
 * et une partie déjà indiquée à la main (même mode/map/issue à
 * 90 minutes près) n'est pas comptée deux fois. Le manuel reste en
 * secours si l'API ne répond pas.
 *
 * Format historique inchangé : ts|mode|map|pick|W/L|alliés|ennemis
 */
public class RankedSync {
    public static class Game{
        public String key="",mode="",map="",pick="",result="";
        public long ts=0;
        public final List<String> allies=new ArrayList<>(),
            enemies=new ArrayList<>();
        public String entry(){
            return ts+"|"+mode+"|"+map+"|"+pick+"|"+result+"|"
                +String.join(",",allies)+"|"+String.join(",",enemies);
        }
    }
    public static class Summary{
        public int ranked=0,added=0,already=0,manual=0,draws=0,other=0;
        public String message(){
            if(ranked==0)return "No ranked games in the API's last 25 "
                +"battles.";
            StringBuilder s=new StringBuilder();
            s.append(ranked).append(" ranked game(s) read: ")
             .append(added).append(" added to history");
            if(already>0)s.append(", ").append(already).append(" already there");
            if(manual>0)s.append(", ").append(manual)
                .append(" already entered manually");
            if(draws>0)s.append(", ").append(draws).append(" draw(s) ignored");
            return s.append(".").toString();
        }
    }

    static String modeName(String api){
        if(api==null)return "";
        switch(api){
            case "gemGrab":return "Gem Grab";
            case "brawlBall":return "Brawl Ball";
            case "heist":return "Heist";
            case "hotZone":return "Hot Zone";
            case "bounty":return "Bounty";
            case "knockout":return "Knockout";
            default:return api;
        }
    }
    static boolean isRanked(String type){
        return type!=null&&type.toLowerCase(Locale.ROOT).contains("ranked");
    }
    static long parseTime(String t){
        // Format API : 20261227T231500.000Z
        try{
            SimpleDateFormat f=new SimpleDateFormat(
                "yyyyMMdd'T'HHmmss.SSS'Z'",Locale.ROOT);
            f.setTimeZone(TimeZone.getTimeZone("UTC"));
            return f.parse(t).getTime();
        }catch(Exception e){return 0;}
    }

    /** Parse le journal de batailles, ne garde que le ranked. */
    public static List<Game> parse(String json,String ownTag,Summary sum){
        List<Game> out=new ArrayList<>();
        String own=ApiImport.normalizeTag(ownTag);
        Map<String,Object> root=Json.obj(Json.parse(json));
        for(Object o:Json.arr(root.get("items"))){
            Map<String,Object> item=Json.obj(o);
            Map<String,Object> battle=Json.obj(item.get("battle"));
            String type=Json.str(battle,"type","");
            if(!isRanked(type)){if(sum!=null)sum.other++;continue;}
            if(sum!=null)sum.ranked++;
            String result=Json.str(battle,"result","");
            if(!result.equals("victory")&&!result.equals("defeat")){
                if(sum!=null)sum.draws++;continue;
            }
            Map<String,Object> event=Json.obj(item.get("event"));
            Game g=new Game();
            g.ts=parseTime(Json.str(item,"battleTime",""));
            g.mode=modeName(Json.str(event,"mode",
                Json.str(battle,"mode","")));
            g.map=Json.str(event,"map","");
            g.result=result.equals("victory")?"W":"L";
            // Équipes : la sienne est celle qui contient son tag.
            List<List<String>> teams=new ArrayList<>();
            int mine=-1;
            for(Object to:Json.arr(battle.get("teams"))){
                List<String> team=new ArrayList<>();
                for(Object po:Json.arr(to)){
                    Map<String,Object> p=Json.obj(po);
                    String name=ApiImport.canonical(
                        Json.str(Json.obj(p.get("brawler")),"name",""));
                    if(name==null)continue;
                    team.add(name);
                    String ptag=ApiImport.normalizeTag(Json.str(p,"tag",""));
                    if(own!=null&&own.equals(ptag)){mine=teams.size();g.pick=name;}
                }
                teams.add(team);
            }
            if(mine<0||g.pick.isEmpty())continue;
            for(int i=0;i<teams.size();i++)
                for(String n:teams.get(i)){
                    if(i==mine){if(!n.equals(g.pick))g.allies.add(n);}
                    else g.enemies.add(n);
                }
            g.key=g.ts+"|"+g.mode+"|"+g.map+"|"+g.pick;
            out.add(g);
        }
        return out;
    }

    /**
     * Fusion dans l'historique : dédup par clé de partie déjà
     * synchronisée, et pas de double compte si la partie a déjà été
     * indiquée à la main (même mode, map et issue, à 90 min près).
     */
    public static Summary merge(Set<String> history,Set<String> keys,
            List<Game> games,Summary sum){
        if(sum==null)sum=new Summary();
        for(Game g:games){
            if(keys.contains(g.key)){sum.already++;continue;}
            boolean manual=false;
            for(String h:history){
                String[] f=h.split("\\|",-1);
                if(f.length<5)continue;
                long ts;try{ts=Long.parseLong(f[0]);}catch(Exception e){continue;}
                if(Math.abs(ts-g.ts)<=90L*60*1000&&f[1].equals(g.mode)
                        &&f[2].equals(g.map)&&f[4].equals(g.result)
                        &&(f[3].equals(g.pick)||f[3].equals("?"))){
                    manual=true;break;
                }
            }
            keys.add(g.key);
            if(manual){sum.manual++;continue;}
            history.add(g.entry());sum.added++;
        }
        return sum;
    }

    /** Récupère le journal via le proxy, comme l'import par tag. */
    public static String fetchBattleLog(String tag,String token)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(
            ApiImport.PROXY+tag+"/battlelog").openConnection();
        c.setConnectTimeout(20000);c.setReadTimeout(30000);
        c.setRequestProperty("Authorization","Bearer "+token.trim());
        c.setRequestProperty("Accept","application/json");
        int code=c.getResponseCode();
        InputStream in=code>=200&&code<300?c.getInputStream():c.getErrorStream();
        String body="";
        if(in!=null){
            ByteArrayOutputStream bos=new ByteArrayOutputStream();
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))>0)bos.write(buf,0,n);
            body=new String(bos.toByteArray(),StandardCharsets.UTF_8);
        }
        if(code==200)return body;
        if(code==403)throw new Exception("Key rejected (403). Make sure the key "
            +"has IP "+ApiImport.PROXY_IP+" whitelisted on developer.brawlstars.com.");
        if(code==404)throw new Exception("Tag not found (404). Check the tag you entered.");
        if(code==429)throw new Exception("Too many requests (429), try again in a minute.");
        if(code>=500)throw new Exception("Supercell API or proxy down ("+code+"), try again later.");
        throw new Exception("Sync rejected ("+code+").");
    }

    /**
     * Synchro complète depuis les préférences (tag et clé déjà
     * saisis pour l'import). Retourne null si tag ou clé absents.
     * À appeler hors thread UI.
     */
    public static Summary sync(SharedPreferences prefs)throws Exception{
        String tag=ApiImport.normalizeTag(prefs.getString("apiTag",""));
        String token=prefs.getString("apiToken","").trim();
        if(tag==null||token.isEmpty())return null;
        Summary sum=new Summary();
        List<Game> games=parse(fetchBattleLog(tag,token),tag,sum);
        Set<String> history=new HashSet<>(
            prefs.getStringSet("history",new HashSet<>()));
        Set<String> keys=new HashSet<>(
            prefs.getStringSet("apiBattleKeys",new HashSet<>()));
        merge(history,keys,games,sum);
        prefs.edit().putStringSet("history",history)
            .putStringSet("apiBattleKeys",keys)
            .putLong("lastRankedSync",System.currentTimeMillis()).apply();
        return sum;
    }

    /** Synchro silencieuse en arrière-plan, au plus toutes les
     *  5 minutes, sans rien afficher si elle échoue. */
    public static void syncQuietly(SharedPreferences prefs){
        long last=prefs.getLong("lastRankedSync",0);
        if(System.currentTimeMillis()-last<5L*60*1000)return;
        new Thread(()->{try{sync(prefs);}catch(Exception ignored){}}).start();
    }
}
