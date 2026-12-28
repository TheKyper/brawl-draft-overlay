package fr.tristan.brawldraft;

import java.util.*;

/**
 * Apprentissage depuis l'historique de Tristan (v12) : ses picks, victoires
 * et défaites par map/mode influencent légèrement les recommandations.
 * Garde-fous anti-surajustement : lissage bayésien (prior 4 parties à 50 %),
 * minimum 3 parties effectives, bonus plafonné à ±16 points (le score meta
 * et la logique Bobby restent dominants). Parties sur la même map x2,
 * même mode x1, autres modes x0.5.
 * Format d'entrée historique : ts|mode|map|pick|W/L|alliés|ennemis
 */
public class History {
    public static Map<String,Double> bonus(java.util.Collection<String> entries,String mode,String map){
        Map<String,double[]> agg=new HashMap<>(); // nom -> {victoires pondérées, parties pondérées}
        for(String e:entries){
            String[] p=e.split("\\|",-1);
            if(p.length<5)continue;
            String pick=Data.englishName(p[3]);
            if(pick.isEmpty()||pick.equals("?")||!Data.BY_NAME.containsKey(pick))continue;
            double w=map!=null&&map.equals(p[2])?2.0:(mode!=null&&mode.equals(p[1])?1.0:0.5);
            double[] a=agg.computeIfAbsent(pick,k->new double[2]);
            a[1]+=w;
            if(p[4].equals("W"))a[0]+=w;
        }
        Map<String,Double> out=new HashMap<>();
        for(Map.Entry<String,double[]> en:agg.entrySet()){
            double wins=en.getValue()[0],games=en.getValue()[1];
            if(games<3)continue; // pas assez de parties : aucun effet
            double smoothed=(wins+2.0)/(games+4.0); // prior 4 parties à 50 %
            double b=(smoothed-0.5)*24.0;
            out.put(en.getKey(),Math.max(-16.0,Math.min(16.0,b)));
        }
        return out;
    }
}
