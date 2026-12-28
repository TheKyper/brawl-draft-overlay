package fr.tristan.brawldraft;

import java.util.*;

/** Mini parseur JSON (objets, tableaux, chaînes, nombres, booléens, null).
 *  Évite une dépendance et reste testable sur JVM. */
public class Json {
    private final String s; private int i;
    private Json(String s){this.s=s;}
    public static Object parse(String s){
        Json j=new Json(s); j.ws(); Object v=j.value(); j.ws();
        if(j.i!=j.s.length())throw new IllegalArgumentException("JSON: extra content at "+j.i);
        return v;
    }
    private void ws(){while(i<s.length()&&Character.isWhitespace(s.charAt(i)))i++;}
    private Object value(){
        if(i>=s.length())throw new IllegalArgumentException("Truncated JSON");
        char c=s.charAt(i);
        if(c=='{'){i++;Map<String,Object>m=new LinkedHashMap<>();ws();
            if(i<s.length()&&s.charAt(i)=='}'){i++;return m;}
            while(true){ws();String k=string();ws();expect(':');ws();m.put(k,value());ws();
                if(i<s.length()&&s.charAt(i)==','){i++;continue;}
                expect('}');return m;}}
        if(c=='['){i++;List<Object>l=new ArrayList<>();ws();
            if(i<s.length()&&s.charAt(i)==']'){i++;return l;}
            while(true){ws();l.add(value());ws();
                if(i<s.length()&&s.charAt(i)==','){i++;continue;}
                expect(']');return l;}}
        if(c=='"')return string();
        if(s.startsWith("true",i)){i+=4;return Boolean.TRUE;}
        if(s.startsWith("false",i)){i+=5;return Boolean.FALSE;}
        if(s.startsWith("null",i)){i+=4;return null;}
        int st=i;
        while(i<s.length()&&"-+0123456789.eE".indexOf(s.charAt(i))>=0)i++;
        if(st==i)throw new IllegalArgumentException("Invalid JSON at "+i);
        return Double.parseDouble(s.substring(st,i));
    }
    private void expect(char c){
        if(i>=s.length()||s.charAt(i)!=c)throw new IllegalArgumentException("JSON: '"+c+"' expected at "+i);
        i++;
    }
    private String string(){
        expect('"');StringBuilder b=new StringBuilder();
        while(i<s.length()){
            char c=s.charAt(i++);
            if(c=='"')return b.toString();
            if(c=='\\'){
                if(i>=s.length())break;
                char e=s.charAt(i++);
                switch(e){
                    case 'n':b.append('\n');break;
                    case 't':b.append('\t');break;
                    case 'r':b.append('\r');break;
                    case 'b':b.append('\b');break;
                    case 'f':b.append('\f');break;
                    case 'u':b.append((char)Integer.parseInt(s.substring(i,i+4),16));i+=4;break;
                    default:b.append(e);
                }
            }else b.append(c);
        }
        throw new IllegalArgumentException("JSON: unterminated string");
    }
    @SuppressWarnings("unchecked")
    public static Map<String,Object> obj(Object o){return (Map<String,Object>)o;}
    @SuppressWarnings("unchecked")
    public static List<Object> arr(Object o){return o==null?Collections.emptyList():(List<Object>)o;}
    public static String str(Map<String,Object>m,String k,String def){
        Object v=m.get(k);return v instanceof String?(String)v:def;}
    public static double num(Map<String,Object>m,String k,double def){
        Object v=m.get(k);return v instanceof Number?((Number)v).doubleValue():def;}
    public static long lng(Map<String,Object>m,String k,long def){
        Object v=m.get(k);return v instanceof Number?((Number)v).longValue():def;}
}
