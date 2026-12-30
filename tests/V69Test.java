import fr.tristan.brawldraft.*;
import java.util.*;
/** V69 : accessibilite supprimee (MediaProjection seul), update in
 * app reparee. Capture Tristan 30 dec. 2026 : v66, « Update
 * failed: downloaded file unreadable », Retry v68, Accessibility
 * off. Cause : morceaux v68 encodes individuellement (padding au
 * milieu), decodeur strict en echec boucle. */
public class V69Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        // APK factice > 1 morceau, octets pseudo-aleatoires
        byte[] apk=new byte[150001];
        new Random(42).nextBytes(apk);
        String whole=Base64.getEncoder().encodeToString(apk);
        // Format 1 : base64 global decoupe (make_release, lisible v66)
        List<String> c1=new ArrayList<>();
        for(int i=0;i<whole.length();i+=60000)
            c1.add(whole.substring(i,Math.min(whole.length(),i+60000)));
        check("decode format global (v66 compatible)",
            Arrays.equals(RemoteData.decodeChunks(c1),apk));
        // Format 2 : morceaux encodes individuellement (v68 publie)
        List<String> c2=new ArrayList<>();
        for(int i=0;i<apk.length;i+=45057){
            int n=Math.min(apk.length-i,45057);
            c2.add(Base64.getEncoder().encodeToString(
                Arrays.copyOfRange(apk,i,i+n)));
        }
        check("decode format morceaux individuels (v68)",
            Arrays.equals(RemoteData.decodeChunks(c2),apk));
        // SHA morceau : les deux formes acceptees
        String chunk=c2.get(0);
        String shaText=RemoteData.sha256Hex(chunk.getBytes("UTF-8"));
        String shaRaw=RemoteData.sha256Hex(Base64.getDecoder().decode(chunk));
        check("chunkSha texte",Updater.chunkShaMatches(chunk,shaText));
        check("chunkSha brut",Updater.chunkShaMatches(chunk,shaRaw));
        check("chunkSha faux rejete",
            !Updater.chunkShaMatches(chunk,RemoteData.sha256Hex(new byte[]{1,2,3})));
        // Regression draft : jamais reproposer pick/ban
        Engine.State st=new Engine.State();
        st.mode=4;st.map=0;st.teamFirst=false;
        st.enemies.add("Surge");st.allies.add("Piper");
        st.bans.addAll(Arrays.asList("Lou","Rico","Amber"));
        st.pool=new HashSet<>(Arrays.asList("Piper","Brock","Mandy",
            "Surge","Chester","Crow","Lou"));
        String rec=Engine.recommend(st,3).toString();
        check("pas de Surge/Lou/Piper repropose",
            !rec.contains("Surge")&&!rec.contains("Lou")&&!rec.contains("Piper"));
        String bn=Engine.bans(st,3).toString();
        check("bans sans deja ban/pick",
            !bn.contains("Lou")&&!bn.contains("Surge")&&!bn.contains("Piper"));
        double wp=SeasonStats.winProb(4,0,
            new HashSet<>(Arrays.asList("Piper","Brock","Mandy")),
            new HashSet<>(Arrays.asList("Surge","Chester","Crow")));
        check("winProb dans [0,1]",wp>=0&&wp<=1);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V69 OK");
    }
}
