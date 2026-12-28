package fr.tristan.brawldraft;

import java.util.*;

/**
 * Données distantes (data.json hébergé sur GitHub, voir README).
 * Applique meta, maps, tops par mode, traits, counters, loadouts et poids
 * du moteur par-dessus les données embarquées. La logique BobbyBS reste
 * dans le code ; seules les données datées viennent du distant.
 */
public class RemoteData {
    public static final String BASE=
        "https://raw.githubusercontent.com/TheKyper/brawl-draft-overlay/main/";
    public static final String DATA_URL=BASE+"data.json";
    public static final String MANIFEST_URL=BASE+"manifest.json";
    /** Version des données embarquées dans cet APK (secours hors ligne). */
    public static final long EMBEDDED_VERSION=20261229L;

    /** Applique un data.json parsé. Renvoie sa version, ou -1 si invalide. */
    public static long apply(String json){
        try{
            Map<String,Object> d=Json.obj(Json.parse(json));
            long version=Json.lng(d,"dataVersion",-1);
            List<Object> brawlers=Json.arr(d.get("brawlers"));
            List<Object> modes=Json.arr(d.get("modes"));
            if(version<=0||brawlers.size()<20||modes.size()!=6)return -1;

            String[] newModes=new String[6];
            for(int i=0;i<6;i++)newModes[i]=(String)modes.get(i);
            String[][] newMaps=matrix(d.get("maps"));
            String[][] newTop=matrix(d.get("modeTop"));
            for(int i=0;i<newTop.length;i++)
                for(int j=0;j<newTop[i].length;j++)
                    newTop[i][j]=Data.englishName(newTop[i][j]);
            int[][] newTypes=new int[6][];
            List<Object> mt=Json.arr(d.get("mapTypes"));
            for(int i=0;i<6;i++){
                List<Object> row=Json.arr(mt.get(i));
                newTypes[i]=new int[row.size()];
                for(int j=0;j<row.size();j++)newTypes[i][j]=(int)((Number)row.get(j)).doubleValue();
            }
            List<Data.B> all=new ArrayList<>();
            Map<String,Data.B> byName=new HashMap<>();
            Map<String,Integer> traits=new HashMap<>();
            for(Object o:brawlers){
                Map<String,Object> b=Json.obj(o);
                Data.B bb=new Data.B(Data.englishName(Json.str(b,"name","?")),
                    (int)Json.num(b,"cls",3),(int)Json.num(b,"meta",80));
                all.add(bb);byName.put(bb.name,bb);
                traits.put(bb.name,(int)Json.lng(b,"traits",0));
            }
            Set<String> safe=new HashSet<>();
            for(Object o:Json.arr(d.get("safeDmg")))safe.add(Data.englishName((String)o));
            Map<String,Set<String>> counters=new HashMap<>();
            Object cObj=d.get("counters");
            if(cObj instanceof Map)for(Map.Entry<String,Object> e:Json.obj(cObj).entrySet()){
                Set<String> set=new HashSet<>();
                for(Object o:Json.arr(e.getValue()))set.add(Data.englishName((String)o));
                counters.put(Data.englishName(e.getKey()),set);
            }
            Map<String,String[]> loadouts=new HashMap<>();
            Object lObj=d.get("loadouts");
            if(lObj instanceof Map)for(Map.Entry<String,Object> e:Json.obj(lObj).entrySet()){
                List<Object> v=Json.arr(e.getValue());
                String[] arr=new String[Math.max(4,v.size())];
                Arrays.fill(arr,"");
                for(int i=0;i<v.size();i++)arr[i]=String.valueOf(v.get(i));
                loadouts.put(Data.englishName(e.getKey()),arr);
            }
            Map<String,String[]> mapTop=new HashMap<>();
            Object mtObj=d.get("mapTop");
            if(mtObj instanceof Map)for(Map.Entry<String,Object> e:Json.obj(mtObj).entrySet()){
                List<Object> v=Json.arr(e.getValue());
                String[] arr=new String[v.size()];
                for(int i=0;i<v.size();i++)arr[i]=Data.englishName(String.valueOf(v.get(i)));
                mapTop.put(e.getKey(),arr);
            }
            // Tout est parsé : on bascule d'un bloc.
            Data.MODES=newModes;Data.MAPS=newMaps;Data.MAP_TYPE=newTypes;Data.MODE_TOP=newTop;
            if(!mapTop.isEmpty()){Data.MAP_TOP.clear();Data.MAP_TOP.putAll(mapTop);}
            Data.ALL.clear();Data.ALL.addAll(all);
            Data.BY_NAME.clear();Data.BY_NAME.putAll(byName);
            Data.TRAITS.clear();Data.TRAITS.putAll(traits);
            Data.SAFE_DMG.clear();Data.SAFE_DMG.addAll(safe);
            Data.COUNTERS.clear();Data.COUNTERS.putAll(counters);
            if(!loadouts.isEmpty()){Loadouts.M.clear();Loadouts.M.putAll(loadouts);}
            Object wObj=d.get("weights");
            if(wObj instanceof Map){
                Map<String,Object> w=Json.obj(wObj);
                Engine.W_META=Json.num(w,"meta",Engine.W_META);
                Engine.W_MODE_TOP_BASE=Json.num(w,"modeTopBase",Engine.W_MODE_TOP_BASE);
                Engine.W_MODE_TOP_STEP=Json.num(w,"modeTopStep",Engine.W_MODE_TOP_STEP);
                Engine.W_COUNTER=Json.num(w,"counterSpecific",Engine.W_COUNTER);
                Engine.W_COUNTERED=Json.num(w,"counteredSpecific",Engine.W_COUNTERED);
                Engine.W_BAN_TOP_BASE=Json.num(w,"banModeTopBase",Engine.W_BAN_TOP_BASE);
                Engine.W_BAN_COUNTER_PLAN=Json.num(w,"banCounterPlan",Engine.W_BAN_COUNTER_PLAN);
                Engine.W_BAN_LAST=Json.num(w,"banLastPick",Engine.W_BAN_LAST);
                Engine.W_BAN_PICK23=Json.num(w,"banPick23",Engine.W_BAN_PICK23);
                Engine.W_MAP_BASE=Json.num(w,"mapTopBase",Engine.W_MAP_BASE);
                Engine.W_MAP_STEP=Json.num(w,"mapTopStep",Engine.W_MAP_STEP);
                Engine.W_LOOK=Json.num(w,"lookahead",Engine.W_LOOK);
                Object ca=w.get("classAdj");
                if(ca instanceof java.util.List){
                    java.util.List<?> l=(java.util.List<?>)ca;
                    for(int i=0;i<Math.min(7,l.size());i++)
                        if(l.get(i) instanceof Number)
                            Engine.CLASS_ADJ[i]=((Number)l.get(i)).doubleValue();
                }
            }
            Data.dataVersion=version;
            Data.dataLabel=Json.str(d,"label","données distantes");
            return version;
        }catch(Exception e){return -1;}
    }
    private static String[][] matrix(Object o){
        List<Object> rows=Json.arr(o);
        String[][] out=new String[rows.size()][];
        for(int i=0;i<rows.size();i++){
            List<Object> row=Json.arr(rows.get(i));
            out[i]=new String[row.size()];
            for(int j=0;j<row.size();j++)out[i][j]=(String)row.get(j);
        }
        return out;
    }
    /** Réassemble un APK publié en morceaux base64 texte (limite du
     *  connecteur GitHub : fichiers UTF-8 seulement). */
    public static byte[] decodeChunks(List<String> chunks){
        StringBuilder sb=new StringBuilder();
        for(String c:chunks)sb.append(c.replaceAll("\\s",""));
        return Base64.getDecoder().decode(sb.toString());
    }
    public static String sha256Hex(byte[] data){
        try{
            byte[] h=java.security.MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder sb=new StringBuilder();
            for(byte b:h)sb.append(String.format("%02x",b));
            return sb.toString();
        }catch(Exception e){return "";}
    }
}
