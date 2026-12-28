import java.nio.file.*;
/** V59 : géométrie téléphone (question Tristan : téléphone contre
 *  tablette/vidéos). Son Redmi 20:9 (ratio 2,22) contre frames
 *  vidéo 16:9 (1,78) : centres bans ennemis, zones tick et gate
 *  de présence recalibrés sur ses captures, vidéo inchangée. */
public class V59Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        String port=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/Portraits.java")),"UTF-8");
        check("eneX téléphone mesuré",port.contains("lerp(0.065f,0.100f,t)"));
        check("eneBanDy téléphone 0,095",port.contains("lerp(0.08f,0.095f,t)"));
        check("allyBanX téléphone 0,312",port.contains("lerp(0.282f,0.312f,t)"));
        check("zone tick allié interpolée",port.contains("lerp(0.013f,0.032f,t)"));
        check("zone tick ennemi interpolée",port.contains("lerp(0.055f,0.075f,t)"));
        check("présence ban ennemi non rouge",port.contains("nonRedFrac(bmp,eneX[i-3]+0.004f,eneY+eneBanDy)>0.15"));
        check("recalage directionnel format large",port.contains("aspect>2.0f"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V59 OK");
    }
}
