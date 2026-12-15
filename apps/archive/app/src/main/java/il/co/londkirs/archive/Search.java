package il.co.londkirs.archive;

import java.util.*;

final class Search {
    final String sql;
    final String[] args;
    static final String EDGE="[^0-9a-z_א-תÀ-ÖØ-öø-ÿА-яء-ي]";
    static boolean boundaries(String s,int i,int length){
        int end=i+length;
        return (i==0||!word(s.charAt(i-1)))&&(end==s.length()||!word(s.charAt(end)));
    }
    static boolean word(char c){return Character.isLetterOrDigit(c)||c=='_';}
    static String pattern(String term){
        String literal=term.replace("[","[[]").replace("*","[*]").replace("?","[?]");
        return "*"+EDGE+literal+EDGE+"*";
    }
    static String whole(String field){
        return "(' '||lower("+field+")||' ') GLOB lower(?)";
    }
    Search(int page,String key,String term,int filter,boolean exact){
        String canonical=ReaderCore.key(term);
        String normal=canonical.startsWith("p:")?canonical.substring(2):term;
        String title="coalesce(h.device,h.title)";
        String where=filter==1?"h.k LIKE 'p:%'":filter==2?"h.k LIKE 's:%'":"1";
        boolean precise=exact&&!term.isEmpty();
        String phrase=precise?pattern(term):term;
        if(page==1){
            String match=precise?whole("n")+" OR "+whole("org")+" OR instr(char(10)||lower(mail)||char(10),char(10)||lower(?)||char(10))>0 OR instr(' '||keys,' '||?||' ')>0":
                "instr(lower(n||' '||tel||' '||mail||' '||org),lower(?))>0 OR instr(keys,?)>0";
            sql="SELECT _id,n,tel,mail,org FROM person WHERE "+match+" ORDER BY coalesce(nullif(n,''),tel) COLLATE NOCASE";
            args=precise?new String[]{phrase,phrase,term,canonical}:new String[]{term,normal};
        }else if(page==2){
            sql="SELECT _id,body,t,kind FROM msg WHERE k=? AND "+(precise?whole("body"):"instr(lower(body),lower(?))>0")+" ORDER BY t,_id";
            args=new String[]{key,phrase};
        }else{
            String base="SELECT m._id,"+title+",h.addr,m.t,m.kind,substr(m.body,1,160),h.k,h.total FROM thread h JOIN msg m ON m._id=h.lastid WHERE "+where;
            if(term.isEmpty()){
                sql=base+" ORDER BY m.t DESC,m._id DESC";args=new String[0];
            }else{
                String identity=precise?"h.k=? OR ("+title+"<>h.addr AND "+whole(title)+")":
                    "instr(lower("+title+"||' '||h.addr),lower(?))>0 OR instr(lower(substr(h.k,3)),lower(?))>0";
                String body=precise?whole("m.body"):"instr(lower(m.body),lower(?))>0";
                sql=base+" AND ("+identity+") UNION ALL SELECT m._id,"+title+",h.addr,m.t,m.kind,substr(m.body,max(1,instr(lower(m.body),lower(?))-35),160),h.k,0 FROM msg m JOIN thread h ON h.k=m.k WHERE "+where+" AND "+body+" ORDER BY 4 DESC,1 DESC";
                args=precise?new String[]{canonical,phrase,term,phrase}:new String[]{term,normal,term,term};
            }
        }
    }
    static void remember(Map<String,String> names,String key,String name){
        if(!key.startsWith("p:")||name.isEmpty()||ReaderCore.key(name).startsWith("p:"))return;
        String old=names.get(key);
        names.put(key,old==null||old.equals(name)?name:"");
    }
}
