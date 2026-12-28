package fr.tristan.brawldraft;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Import de la collection par tag joueur (v20, retour Tristan
 * 27 décembre 2026 : « Sinon tu ne peux pas récupérer les données de
 * mes brawlers avec mon # ? »).
 *
 * Source : API officielle Brawl Stars (api.brawlstars.com), endpoint
 * GET /v1/players/{tag}. Elle donne, pour chaque brawler débloqué :
 * niveau de puissance, gadgets, star powers et gears possédés.
 * Elle n'expose ni l'hypercharge ni les buffies (vérifié le
 * 27 décembre 2026) : ces infos restent celles du scan et de la
 * correction manuelle, jamais dégradées par l'import. Si l'API ajoute
 * un jour des champs hypercharges/buffies, ils sont lus aussi.
 *
 * Accès sans clé secrète dans l'APK : les clés Supercell sont liées à
 * une IP, donc inutilisables telles quelles depuis un téléphone en IP
 * dynamique. Route retenue : le proxy public RoyaleAPI
 * (bsproxy.royaleapi.dev, IP fixe 45.79.218.79 à mettre en liste
 * blanche à la création de la clé). Tristan crée sa propre clé sur
 * developer.brawlstars.com et la colle dans l'appli : elle reste sur
 * son téléphone (SharedPreferences privées), n'est ni dans l'APK ni
 * dans le dépôt GitHub. Le tag non plus n'est pas codé en dur.
 */
public class ApiImport {
    public static final String PROXY="https://bsproxy.royaleapi.dev/v1/players/%23";
    public static final String PROXY_IP="45.79.218.79";

    public static class Result{
        public String name="",tag="";
        public final Map<String,Collection.Info> found=new LinkedHashMap<>();
        public final List<String> unknown=new ArrayList<>();
        public int power11=0;
    }

    /** Nettoie un tag saisi : retire #, espaces, O -> 0, majuscules.
     *  Retourne null si le tag ne peut pas être un tag Supercell. */
    public static String normalizeTag(String raw){
        if(raw==null)return null;
        String t=raw.trim().toUpperCase(Locale.ROOT)
            .replace("#","").replace(" ","").replace("O","0");
        if(t.length()<3||t.length()>14)return null;
        for(char c:t.toCharArray())
            if("0289PYLQGRJCUV".indexOf(c)<0)return null;
        return t;
    }

    /** Nom API (souvent en majuscules : EL PRIMO, 8-BIT, MR. P) ->
     *  nom canonique du roster, comparaison alphanumérique. */
    public static String canonical(String apiName){
        if(apiName==null)return null;
        String en=Data.englishName(apiName);
        if(Data.BY_NAME.containsKey(en))return en;
        String want=apiName.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]","");
        for(Data.B b:Data.ALL)
            if(b.name.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]","").equals(want))
                return b.name;
        return null;
    }

    private static int count(Map<String,Object> m,String key,int cap){
        Object v=m.get(key);
        if(!(v instanceof List))return -1;
        return Math.min(cap,((List<?>)v).size());
    }

    /** Noms des gears possédés, ex. "DAMAGE · SHIELD" (v24 : Tristan
     *  ne voyait pas ses gears, seul le compte était gardé). */
    private static String gearNames(Map<String,Object> b){
        List<String> names=new ArrayList<>();
        for(Object o:Json.arr(b.get("gears"))){
            String n=Json.str(Json.obj(o),"name","");
            if(!n.isEmpty()&&!names.contains(n))names.add(n);
        }
        return String.join(" · ",names);
    }

    /** Parse la réponse joueur de l'API officielle. */
    public static Result parsePlayer(String json){
        Map<String,Object> root=Json.obj(Json.parse(json));
        Result r=new Result();
        r.name=Json.str(root,"name","");
        r.tag=Json.str(root,"tag","");
        for(Object o:Json.arr(root.get("brawlers"))){
            Map<String,Object> b=Json.obj(o);
            String apiName=Json.str(b,"name","");
            String name=canonical(apiName);
            if(name==null){ if(!apiName.isEmpty())r.unknown.add(apiName); continue; }
            Collection.Info i=new Collection.Info();
            int power=(int)Json.num(b,"power",-1);
            if(power>0)i.power=Math.min(11,power);
            i.gadgets=count(b,"gadgets",2);
            i.stars=count(b,"starPowers",2);
            i.gears=count(b,"gears",2);
            i.gearNames=gearNames(b);
            // Absents de l'API au 27 déc. 2026 ; lus si Supercell les ajoute.
            int hyper=count(b,"hypercharges",1);
            if(hyper>=0)i.hyper=hyper;
            int buffies=count(b,"buffies",3);
            if(buffies>=0)i.buffies=buffies;
            r.found.put(name,i);
            if(i.power==11)r.power11++;
        }
        return r;
    }

    /**
     * Fusion incrémentale : ne dégrade jamais une info connue, en
     * particulier hypercharge et buffies (absentes de l'API, réglées
     * par scan ou à la main). Un compte ne peut que monter en jeu.
     * Retourne les changements réels, prêts à afficher/journaliser.
     */
    public static List<String> mergeApi(Map<String,Collection.Info> coll,
            Map<String,Collection.Info> found,long nowSec){
        List<String> changes=new ArrayList<>();
        List<String> names=new ArrayList<>(found.keySet());
        Collections.sort(names);
        for(String name:names){
            Collection.Info api=found.get(name);
            Collection.Info old=coll.get(name);
            if(old==null){
                Collection.Info i=api.copy(); i.lastSeen=nowSec;
                coll.put(name,i);
                changes.add(name+": imported, power "+i.power
                    +(i.power==11?" (maxed!)":""));
                continue;
            }
            Collection.Info before=old.copy();
            old.lastSeen=nowSec;
            if(api.power>old.power)old.power=api.power;
            if(api.gadgets>old.gadgets)old.gadgets=api.gadgets;
            if(api.stars>old.stars)old.stars=api.stars;
            if(api.gears>old.gears)old.gears=api.gears;
            if(!api.gearNames.isEmpty())old.gearNames=api.gearNames;
            if(api.hyper>old.hyper)old.hyper=api.hyper;
            if(api.buffies>old.buffies)old.buffies=api.buffies;
            changes.addAll(Collection.diff(name,before,old));
        }
        return changes;
    }

    // ---- Import sans clé depuis un site public (v52, demande Tristan
    // 28 déc. 2026 : « Est ce que tu peux pas tirer les données de mes
    // brawlers de ce site ? »). Brawl Time Ninja affiche le profil
    // complet par tag seul, données embarquées en JSON dans la page :
    // niveau, gadgets, star powers, gears, ET hypercharges + buffies,
    // que l'API officielle ne donne pas. Aucune clé, aucun compte.
    // Le tag reste saisi par Tristan, jamais codé en dur ni publié.
    public static final String SITE="https://brawltime.ninja/profile/";

    /** Extrait l'objet JSON équilibré qui commence à l'index donné. */
    static String balanced(String s,int start){
        int depth=0; boolean inStr=false,esc=false;
        for(int i=start;i<s.length();i++){
            char c=s.charAt(i);
            if(inStr){
                if(esc)esc=false;
                else if(c=='\\')esc=true;
                else if(c=='"')inStr=false;
            }else if(c=='"')inStr=true;
            else if(c=='{')depth++;
            else if(c=='}'&&--depth==0)return s.substring(start,i+1);
        }
        return null;
    }

    /** Parse la page profil Brawl Time Ninja : cherche le dictionnaire
     *  "brawlers" dont les entrées portent un niveau (power). */
    public static Result parseSite(String html){
        Result r=new Result();
        int t=html.indexOf("<title>");
        if(t>=0){
            int e=html.indexOf(" Brawl Stars Profile",t);
            if(e>t)r.name=html.substring(t+7,e).trim();
        }
        String needle="\"brawlers\":{";
        for(int at=html.indexOf(needle);at>=0;at=html.indexOf(needle,at+1)){
            String js=balanced(html,at+needle.length()-1);
            if(js==null)continue;
            Map<String,Object> dict;
            try{dict=Json.obj(Json.parse(js));}catch(Exception ex){continue;}
            boolean hasPower=false;
            for(Object v:dict.values())
                if(v instanceof Map&&((Map<?,?>)v).containsKey("power"))
                    {hasPower=true;break;}
            if(!hasPower)continue;
            for(Object v:dict.values()){
                if(!(v instanceof Map))continue;
                Map<String,Object> b=Json.obj(v);
                String apiName=Json.str(b,"name","");
                String name=canonical(apiName);
                if(name==null){if(!apiName.isEmpty())r.unknown.add(apiName);continue;}
                Collection.Info i=new Collection.Info();
                int power=(int)Json.num(b,"power",-1);
                if(power>0)i.power=Math.min(11,power);
                i.gadgets=count(b,"gadgets",2);
                i.stars=count(b,"starPowers",2);
                i.gears=count(b,"gears",2);
                i.gearNames=gearNames(b);
                i.hyper=count(b,"hyperCharges",1);
                Object buff=b.get("buffies");
                if(buff instanceof Map){
                    int n=0;
                    for(Object x:((Map<?,?>)buff).values())
                        if(Boolean.TRUE.equals(x))n++;
                    i.buffies=Math.min(3,n);
                }
                r.found.put(name,i);
                if(i.power==11)r.power11++;
            }
            if(!r.found.isEmpty())return r;
        }
        return r;
    }

    /** Récupère le profil public par tag seul, sans clé API. */
    public static Result fetchSite(String tag)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(SITE+tag).openConnection();
        c.setConnectTimeout(20000); c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android 14)");
        c.setRequestProperty("Accept","text/html");
        int code=c.getResponseCode();
        InputStream in=code>=200&&code<300?c.getInputStream():c.getErrorStream();
        String body="";
        if(in!=null){
            ByteArrayOutputStream bos=new ByteArrayOutputStream();
            byte[] buf=new byte[16384]; int n;
            while((n=in.read(buf))>0)bos.write(buf,0,n);
            body=new String(bos.toByteArray(),StandardCharsets.UTF_8);
        }
        if(code==404)throw new Exception("Tag not found on Brawl Time Ninja (404). Check the tag.");
        if(code!=200)throw new Exception("Brawl Time Ninja unreachable ("+code+"), try again later.");
        Result r=parseSite(body);
        if(r.found.isEmpty())throw new Exception(
            "No brawler data found on your Brawl Time Ninja page. "
            +"Open brawltime.ninja once with your tag, then retry.");
        r.tag="#"+tag;
        return r;
    }

    /** Récupère le profil via le proxy RoyaleAPI avec la clé de
     *  Tristan. Lève une exception avec un message clair en français. */
    public static Result fetch(String tag,String token)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(PROXY+tag).openConnection();
        c.setConnectTimeout(20000); c.setReadTimeout(30000);
        c.setRequestProperty("Authorization","Bearer "+token.trim());
        c.setRequestProperty("Accept","application/json");
        int code=c.getResponseCode();
        InputStream in=code>=200&&code<300?c.getInputStream():c.getErrorStream();
        String body="";
        if(in!=null){
            ByteArrayOutputStream bos=new ByteArrayOutputStream();
            byte[] buf=new byte[8192]; int n;
            while((n=in.read(buf))>0)bos.write(buf,0,n);
            body=new String(bos.toByteArray(),StandardCharsets.UTF_8);
        }
        if(code==200)return parsePlayer(body);
        String reason="";
        try{
            Map<String,Object> e=Json.obj(Json.parse(body));
            reason=Json.str(e,"reason","")+" "+Json.str(e,"message","");
        }catch(Exception ignored){}
        if(code==403)throw new Exception("Key rejected (403). Make sure the key "
            +"has IP "+PROXY_IP+" whitelisted on developer.brawlstars.com. "+reason.trim());
        if(code==404)throw new Exception("Tag not found (404). Check the tag you entered.");
        if(code==429)throw new Exception("Too many requests (429), try again in a minute.");
        if(code>=500)throw new Exception("Supercell API or proxy down ("+code+"), try again later.");
        throw new Exception("Import rejected ("+code+"). "+reason.trim());
    }
}
