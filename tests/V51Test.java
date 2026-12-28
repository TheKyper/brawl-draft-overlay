import java.nio.file.*;
/** V51 : overlay réduit/ouvert ne bloque plus le clavier des autres applis.
 *  Signalement Tristan 28 déc. 2026 : overlay open et réduit, impossible
 *  de taper, clavier ne s'ouvre pas. Cause : fenêtre panneau sans
 *  FLAG_NOT_FOCUSABLE, elle prenait le focus clavier. */
public class V51Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a)throws Exception{
        String ov=new String(Files.readAllBytes(Paths.get(
            "app/src/main/java/fr/tristan/brawldraft/OverlayService.java")),"UTF-8");
        check("panel not focusable by default",ov.contains(
            "FLAG_NOT_FOCUSABLE\n            |WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL"));
        check("bubble not focusable",ov.contains(
            "bubbleLp=new WindowManager.LayoutParams(dp(62),dp(62),type(),\n            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE"));
        check("focus only for correction search",ov.contains(
            "search.setOnClickListener(v->panelFocusable(true,search))"));
        check("focus released when correction done",ov.contains(
            "if(corrKind==null)panelFocusable(false,null)"));
        check("focus released when collapsed",ov.contains(
            "if(c)panelFocusable(false,null)"));
        check("keyboard hidden on release",ov.contains("hideSoftInputFromWindow"));
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V51 OK");
    }
}
