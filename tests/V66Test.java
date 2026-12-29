import fr.tristan.brawldraft.*;
import java.nio.file.*;
import java.util.*;
/** V66 : l'appli ne se ferme plus toute seule. Toute erreur
 *  (Exception comme Error natif) est absorbee et journalisee. */
public class V66Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    static String read(String p)throws Exception{
        return new String(Files.readAllBytes(Paths.get(p)),"UTF-8");}
    public static void main(String[] a)throws Exception{
        String base="app/src/main/java/fr/tristan/brawldraft/";
        String ov=read(base+"OverlayService.java");
        check("processFrame absorbe Throwable",ov.contains("CrashLog.record(this,\"processFrame\",e)"));
        check("openPanel garde",ov.contains("CrashLog.guard(this,\"openPanel\""));
        check("updateAll garde",ov.contains("CrashLog.guard(this,\"updateAll\""));
        check("onDestroy garde",ov.contains("CrashLog.guard(this,\"onDestroy\""));
        check("vues fenetre sures",ov.contains("void safeAdd")&&ov.contains("void safeRemove"));
        String sr=read(base+"ScreenReader.java");
        check("warmUp garde",sr.contains("CrashLog.guard(ctx,\"warmUp\""));
        check("OCR absorbe Throwable",sr.contains("CrashLog.record(ctx,\"readWords\",e)"));
        String ma=read(base+"MainActivity.java");
        check("MainActivity recupere",ma.contains("hit an error and recovered"));
        check("derniere erreur visible",ma.contains("Last error (recovered)"));
        String cl=read(base+"CrashLog.java");
        check("handler fatal journalise",cl.contains("setDefaultUncaughtExceptionHandler"));
        String ss=read(base+"SeasonStats.java");
        check("decode saison sans crash statique",ss.contains("if(raw.length<rows*cols)return out;"));
        // Moteur toujours fonctionnel apres durcissement
        Engine.State st=new Engine.State();
        st.mode=4;st.map=0;st.teamFirst=false;
        st.pool=new HashSet<>(Arrays.asList("Piper","Brock","Mandy","Surge","Chester"));
        check("bans ok",Engine.bans(st,3).size()==3);
        check("picks ok",Engine.recommend(st,3).size()==3);
        double wp=SeasonStats.winProb(4,0,
            new HashSet<>(Arrays.asList("Piper","Brock","Mandy")),
            new HashSet<>(Arrays.asList("Surge","Chester","Crow")));
        check("winProb dans [0,1]",wp>=0&&wp<=1);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V66 OK");
    }
}
