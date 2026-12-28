import fr.tristan.brawldraft.*;
/** V57 : réduit aux cadres rouges de Tristan (captures 28 déc.
 *  2026). Draft : x 54 % -> 70 %, y ~1,5 %. Partie : x 66,6 % ->
 *  87 %, y ~2,5 %. Écran type 2400x1080, densité 2,75. */
public class V57Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        int sw=2400,sh=1080;float d=2.75f;
        int dw=OverlayService.collWidthPx(sw,sh,d,false);
        int dx=OverlayService.defaultCollXPx(sw,sh,d,false);
        int dy=OverlayService.defaultCollYPx(sw,sh,d,false);
        int dLeft=sw-dx-dw;
        check("draft bord gauche 54 %",Math.abs(dLeft-sw*0.54f)<=2);
        check("draft bord droit <= 70 %",dLeft+dw<=sw*0.70f+2);
        check("draft haut ~1,5 %",Math.abs(dy-sh*0.015f)<=2);
        int gw=OverlayService.collWidthPx(sw,sh,d,true);
        int gx=OverlayService.defaultCollXPx(sw,sh,d,true);
        int gy=OverlayService.defaultCollYPx(sw,sh,d,true);
        int gLeft=sw-gx-gw;
        check("partie bord gauche 66,6 %",Math.abs(gLeft-sw*0.666f)<=2);
        check("partie bord droit <= 87 %",gLeft+gw<=sw*0.87f+2);
        check("partie haut ~2,5 %",Math.abs(gy-sh*0.025f)<=2);
        check("draft et partie distincts",dLeft!=gLeft&&dy!=gy);
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V57 OK");
    }
}
