import fr.tristan.brawldraft.*;
import java.util.*;
/** V37 : bans classés du meilleur au moins bon, logique selon
 *  l'ordre de pick (demande Tristan 28 déc. 2026 : « Je veux les
 *  bans dans l'ordre du meilleur au moins bon parmis les 3 meilleurs
 *  bans pour savoir lequel privilégier, tu as bien pris en compte
 *  que si notre team a le first pick on ne ban pas les mêmes choses
 *  que si on a le last pick »). */
public class V37Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    static Engine.State state(int mode,int map,boolean teamFirst,Set<String> pool){
        Engine.State s=new Engine.State();
        s.mode=mode;s.map=map;s.teamFirst=teamFirst;
        s.pickPos=teamFirst?1:2;s.pool=pool;
        return s;
    }
    public static void main(String[] a){
        Set<String> pool=new HashSet<>(Arrays.asList(
            "Shelly","Colt","Bull","Rosa","El Primo"));
        boolean sorted=true,three=true,distinct=true,protectedOk=true,
            outsidePool=false,poolReason=false,differs=false;
        for(int mode=0;mode<6;mode++)for(int map=0;map<4;map++){
            List<Engine.Rec> first=Engine.bans(state(mode,map,true,pool),3);
            List<Engine.Rec> last=Engine.bans(state(mode,map,false,pool),3);
            for(List<Engine.Rec> b:Arrays.asList(first,last)){
                if(b.size()!=3)three=false;
                Set<String> names=new HashSet<>();
                for(int i=0;i<b.size();i++){
                    if(!names.add(b.get(i).b.name))distinct=false;
                    if(i>0&&b.get(i-1).score<b.get(i).score)sorted=false;
                    for(String w:b.get(i).why)
                        if(w.contains("of your maxed brawlers"))poolReason=true;
                }
            }
            // Nous first : le first pick qu'on peut prendre (meilleur
            // du pool au siège 1) n'est jamais dans les bans.
            Engine.State fp=state(mode,map,true,pool);
            String ours=Engine.recommend(fp,1).get(0).b.name;
            for(Engine.Rec r:first)if(r.b.name.equals(ours))protectedOk=false;
            // Ennemi first (nous last) : bans non limités au pool.
            for(Engine.Rec r:last)if(!pool.contains(r.b.name))outsidePool=true;
            if(!first.get(0).b.name.equals(last.get(0).b.name)
                ||!first.get(1).b.name.equals(last.get(1).b.name)
                ||!first.get(2).b.name.equals(last.get(2).b.name))differs=true;
        }
        check("3 bans partout, les deux ordres",three);
        check("classés du meilleur au moins bon (scores décroissants)",sorted);
        check("bans distincts",distinct);
        check("nous first : notre first pick jamais banni",protectedOk);
        check("ennemi first : bans hors pool possibles",outsidePool);
        check("first pick et last pick ne bannissent pas pareil",differs);
        check("pool maxé pris en compte dans les raisons",poolReason);
        // Cas net : Heist, Colt est notre first pick du pool, protégé
        // chez nous first, banni n°1 quand l'ennemi commence.
        List<Engine.Rec> heistFirst=Engine.bans(state(2,0,true,pool),3);
        List<Engine.Rec> heistLast=Engine.bans(state(2,0,false,pool),3);
        boolean coltBannedFirst=false;
        for(Engine.Rec r:heistFirst)if(r.b.name.equals("Colt"))coltBannedFirst=true;
        check("Heist nous first : Colt gardé, pas banni",!coltBannedFirst);
        check("Heist ennemi first : Colt ban n°1",
            heistLast.get(0).b.name.equals("Colt"));
        // Bans déjà posés exclus
        Engine.State s=state(0,0,false,pool);
        s.bans.add(heistLast.get(0).b.name);
        boolean excluded=true;
        for(Engine.Rec r:Engine.bans(s,3))
            if(s.bans.contains(r.b.name))excluded=false;
        check("ban déjà posé jamais reproposé",excluded);
        // Table apprise deepdraft : sans pool, nos 3 bans sont ceux
        // de la table, dans l'ordre, pour les 24 maps x 2 ordres.
        boolean tableOk=true;
        for(int mode=0;mode<6;mode++)for(int map=0;map<4;map++)
            for(boolean tf:new boolean[]{true,false}){
                List<Engine.Rec> b=Engine.bans(state(mode,map,tf,null),3);
                String[] t=BanTable.TOP[mode][map][tf?1:0];
                for(int i=0;i<3;i++)
                    if(!b.get(i).b.name.equals(t[i]))tableOk=false;
            }
        check("bans appris deepdraft par map et ordre, ordre respecté",tableOk);
        System.out.println(fail==0?"V37 OK":"V37 FAIL "+fail);
        if(fail>0)System.exit(1);
    }
}
