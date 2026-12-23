package il.co.londkirs.amud;
import org.json.*;
import java.util.*;
import java.io.*;
class Study {
 static final int N=37;
 static String read(InputStream in)throws Exception{
  try{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
   while((n=in.read(buf))!=-1){if(out.size()+n>12000000)throw new IOException();out.write(buf,0,n);}
   return out.toString("UTF-8");}finally{in.close();}
 }
 static void put(JSONObject o,String k,Object v){try{o.put(k,v);}catch(Exception e){throw new IllegalArgumentException(e);}}
 static JSONObject obj(JSONObject o,String k){JSONObject a=o.optJSONObject(k);return a==null?new JSONObject():a;}
 static String heb(int n){
  String a="";int[] values={400,300,200,100,90,80,70,60,50,40,30,20,10,9,8,7,6,5,4,3,2,1};
  for(int j=0;j<values.length;j++)while(n>=values[j]){a+="תשרקצפעסנמלכיטחזוהדגבא".charAt(j);n-=values[j];}
  a=a.replace("יה","טו").replace("יו","טז");int l=a.length();
  return l<2?a:a.substring(0,l-1)+"״"+a.substring(l-1);
 }
 static String label(String ref){return heb(Integer.parseInt(ref.substring(0,ref.length()-1)))+" ע״"+(ref.endsWith("a")?"א":"ב");}
 static long day(int y,int m,int d){Calendar c=new GregorianCalendar(TimeZone.getTimeZone("GMT"));c.clear();c.set(y,m,d);return c.getTimeInMillis()/86400000L;}
 static long today(){Calendar c=Calendar.getInstance();return day(c.get(1),c.get(2),c.get(5));}
 static String date(long day){Calendar c=new GregorianCalendar(TimeZone.getTimeZone("GMT"));c.setTimeInMillis(day*86400000L);return c.get(5)+"/"+(c.get(2)+1)+"/"+c.get(1);}
 static long first(int y){long months=(235L*y-234)/19,parts=12084+13753*months,d=29*months+parts/25920;if((3*(d+1))%7<3)d++;return d;}
 static long rosh(int y){long d=first(y);return d+(first(y+1)-d==356?2:d-first(y-1)==382?1:0)-2092590;}
 static String jewish(long d){int y=5785+(int)((d-20000)/365);while(d<rosh(y))y--;while(d>=rosh(y+1))y++;
  int n=(int)(d-rosh(y)),l=(int)(rosh(y+1)-rosh(y));boolean leap=l>360;
  int[] len={30,l%10==5?30:29,l%10==3?29:30,29,30,leap?30:0,29,30,29,30,29,30,29};
  String[] names={"תשרי","חשוון","כסלו","טבת","שבט","אדר א׳",leap?"אדר ב׳":"אדר","ניסן","אייר","סיוון","תמוז","אב","אלול"};
  int i=0;while(n>=len[i])n-=len[i++];return heb(n+1)+" ב"+names[i]+" "+heb(y%1000);
 }
 JSONArray all;JSONObject state;
 Study(String index,JSONObject data)throws Exception{all=new JSONArray(index);state=data;put(state,"schema","amud-1-v4");}
 JSONArray book(int b){return all.optJSONArray(b);}
 String name(int b){return book(b).optString(0);}
 String id(int b){return book(b).optString(3);}
 JSONArray pages(int b){return book(b).optJSONArray(5);}
 int size(int b){return pages(b).length();}
 JSONArray page(int b,int p){return pages(b).optJSONArray(p);}
 String ref(int b,int p){return page(b,p).optString(0);}
 int count(int b,int p){return page(b,p).optInt(1);}
 JSONObject cfg(int b){return obj(state,id(b));}
 void config(int b,String key,Object value){JSONObject c=cfg(b);put(c,key,value);put(state,id(b),c);}
 int loc(int b){return Math.min(size(b)-1,Math.max(0,cfg(b).optInt("last",0)));}
 int mode(int b){return cfg(b).optInt("mode",state.optInt("mode",0));}
 int pct(int b){return cfg(b).optInt("pct",state.optInt("pct",50));}
 int goal(int b,int p){return mode(b)==0?(count(b,p)*pct(b)+99)/100:0;}
 JSONObject data(int b,int p){return obj(cfg(b),ref(b,p));}
 int checked(JSONObject r){int n=0;String s=r.optString("t","");for(int i=0;i<s.length();i++)if(s.charAt(i)=='1')n++;return n;}
 boolean done(int b,int p,JSONObject r){return r.optBoolean("g")&&(mode(b)==2||r.optBoolean("r"))&&checked(r)>=goal(b,p);}
 int reviews(int b,int p,JSONObject r){return done(b,p,r)?Math.max(1,r.optInt("v")):0;}
 int total(int b){int n=0;JSONObject c=cfg(b);for(int i=0;i<size(b);i++){JSONObject r=c.optJSONObject(ref(b,i));if(r!=null&&done(b,i,r))n++;}return n;}
 int planned(int b){return cfg(b).has("start")?(int)(today()-cfg(b).optLong("start")):loc(b);}
 int find(int b,String ref){for(int p=0;p<size(b);p++)if(ref(b,p).equals(ref))return p;return -1;}
 static String bits(int count,int yes){StringBuilder s=new StringBuilder();for(int i=0;i<count;i++)s.append(i<yes?'1':'0');return s.toString();}
 void validate(JSONObject x)throws Exception{
  if(!"amud-1-v4".equals(x.getString("schema")))throw new Exception();
  for(int b=-1;b<N;b++){
   JSONObject c=b<0?x:x.optJSONObject(id(b));if(c==null){if(x.has(id(b)))throw new Exception();continue;}
   int m=c.optInt("mode",0),a=c.optInt("pct",50);if(m<0||m>2||a<1||a>100)throw new Exception();
   if(b<0)continue;
   for(Iterator<?> it=c.keys();it.hasNext();){String k=(String)it.next();if(k.matches("last|mode|pct|start"))continue;
    int p=find(b,k);JSONObject r=c.getJSONObject(k);String bits=r.optString("t","");
    if(p<0||(!bits.isEmpty()&&bits.length()!=count(b,p))||!bits.matches("[01]*")||r.optInt("v")<0||r.optInt("v")>10)throw new Exception();
   }
  }
  JSONArray q=x.optJSONArray("route");if(q!=null){HashSet<Integer> used=new HashSet<Integer>();for(int i=0;i<q.length();i++){int b=q.getInt(i);if(b<0||b>=N||!used.add(b))throw new Exception();}}
 }
}
