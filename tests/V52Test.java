import fr.tristan.brawldraft.*;
/** V52 : import sans clé depuis Brawl Time Ninja (demande Tristan
 *  28 déc. 2026 : tirer les données de ses brawlers du site).
 *  Page synthétique : le dictionnaire catalogue (sans power) doit
 *  être ignoré, celui du joueur lu avec hypercharges et buffies. */
public class V52Test {
    static int fail=0;
    static void check(String n,boolean ok){System.out.println((ok?"OK  ":"FAIL")+" "+n);if(!ok)fail++;}
    public static void main(String[] a){
        String html="<title>Test Brawl Stars Profile - Brawl Time Ninja</title>"
            +"{\"brawlers\":{\"shelly\":{\"gadgets\":2,\"starPowers\":2}}}"
            +"{\"brawlers\":{"
            +"\"shelly\":{\"name\":\"SHELLY\",\"power\":11,"
            +"\"gadgets\":[{\"name\":\"FAST FORWARD\"},{\"name\":\"CLAY PIGEONS\"}],"
            +"\"starPowers\":[{\"name\":\"SHELL SHOCK\"}],"
            +"\"gears\":[{\"name\":\"SHIELD\"},{\"name\":\"DAMAGE\"},{\"name\":\"SPEED\"}],"
            +"\"hyperCharges\":[{\"name\":\"DOUBLE BARREL\"}],"
            +"\"buffies\":{\"gadget\":true,\"starPower\":false,\"hyperCharge\":true}},"
            +"\"mrp\":{\"name\":\"MR. P\",\"power\":9,\"gadgets\":[],"
            +"\"starPowers\":[],\"gears\":[],\"hyperCharges\":[],"
            +"\"buffies\":{\"gadget\":false,\"starPower\":false,\"hyperCharge\":false}},"
            +"\"8bit\":{\"name\":\"8-BIT\",\"power\":11,\"gadgets\":[{\"name\":\"X\"}],"
            +"\"starPowers\":[{\"name\":\"Y\"},{\"name\":\"Z\"}],\"gears\":[],"
            +"\"hyperCharges\":[],\"buffies\":{}}"
            +"}}";
        ApiImport.Result r=ApiImport.parseSite(html);
        check("name from title","Test".equals(r.name));
        check("3 brawlers",r.found.size()==3);
        check("2 power 11",r.power11==2);
        Collection.Info s=r.found.get("Shelly");
        check("Shelly gadgets/stars",s!=null&&s.gadgets==2&&s.stars==1);
        check("Shelly hyper+buffies",s!=null&&s.hyper==1&&s.buffies==2);
        check("Shelly gears capped 2, names kept",s!=null&&s.gears==2
            &&s.gearNames.contains("SHIELD"));
        Collection.Info m=r.found.get("Mr. P");
        check("Mr. P canonical, no hyper",m!=null&&m.power==9&&m.hyper==0);
        check("8-Bit canonical",r.found.containsKey("8-Bit"));
        check("no unknown",r.unknown.isEmpty());
        if(fail>0){System.out.println(fail+" FAIL");System.exit(1);}
        System.out.println("V52 OK");
    }
}
