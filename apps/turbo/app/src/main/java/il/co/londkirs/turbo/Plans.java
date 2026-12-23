package il.co.londkirs.turbo;
import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.text.SimpleDateFormat;
import static android.os.Build.VERSION.SDK_INT;
import static il.co.londkirs.turbo.Core.*;
final class Plans {
 static final String[] titles={"מהיר","מרבי","חכם","משחק","לילה","חיסכון","ממוקד","עדין"};
 static final String[] info={"מסומנים והמלצות לפי שימוש","כל יישומי המשתמש בכפוף להגנות","רק בזמן עומס זיכרון","פינוי ופתיחת המשחק","מסומנים ויישומים שלא נפתחו בשעה האחרונה","יישומים עם שימוש ברקע לפי נתוני שימוש","רק המסומנים וקבועים","בקשת פינוי רגילה עד Android 13"};
 static final String[] methods={"אוטומטי","Root","Shizuku","נגישות","בקשת מערכת"};
 static final String[] icons={"bolt","apps","chart","box","moon","bat","safe","eye"};
 static final int[] colors={0xff1953e5,0xff008777,0xff8154cf,0xffbd466b,0xffcc6905};
 static final String[] palette={"כחול","טורקיז","סגול","ורוד","כתום"};
 static int count(Context c){return titles.length+num(c,"custom",0);}
 static int current(Context c,String source){
  int fallback=new int[]{7,0,1,2}[num(c,"mode",1)];
  int main=num(c,"plan.home",fallback);
  int id=num(c,"plan."+source,main);
  return id>=0&&id<count(c)?id:main;
 }
 static String key(int i){return "plan:"+i+":";}
 static String title(Context c,int i){return prefs(c).getString(key(i)+"name",i<8?titles[i]:"אישי "+(i-7));}
 static int recent(Context c,int i){return num(c,key(i)+"minutes",i==4?60:num(c,"recent",15));}
 static boolean pressure(Context c,ActivityManager.MemoryInfo m){
  return m.lowMemory||m.availMem<=Math.max(m.threshold,num(c,"ramMB",0)*1048576L)||m.availMem*100<=m.totalMem*num(c,"ram",10);
 }
 static String state(Context c,ActivityManager.MemoryInfo m){
  int used=percent(m.availMem,m.totalMem);
  return pressure(c,m)?"מעט זיכרון זמין":used>=85?"שימוש גבוה":used>=75?"שימוש מוגבר":used>=60?"מצב תקין":"יש מספיק זיכרון";
 }
 static List<String> targets(Context c,int i){return targets(c,i,true);}
 static List<String> targets(Context c,int i,boolean rules){
  String k=key(i);Set<String> ids=new LinkedHashSet<>();
  int kind=RamProfiles.kind(c,i);
  if(kind!=0)ids.addAll(RamProfiles.automatic(c,i,kind));
  boolean manual=kind!=0||on(c,k+"manual");
  if(!manual&&(i<8||on(c,k+"all")))ids.addAll(Engine.targets(c,i==1||on(c,k+"all"),rules));
  if(!manual&&i<5&&i!=1&&!on(c,k+"pickedOnly")){
   for(UsageStats u:Guard.history(c,7*Engine.DAY).values())if(u.getLastTimeUsed()>0)ids.add(u.getPackageName());
  }
  if(!manual&&i==5&&SDK_INT>=29)for(UsageStats u:Guard.history(c,Engine.DAY).values())
   if(u.getTotalTimeForegroundServiceUsed()>0)ids.add(u.getPackageName());
  for(String s:prefs(c).getAll().keySet())if(s.startsWith(k+"in:")&&on(c,s))ids.add(s.substring((k+"in:").length()));
  ids.removeIf(x->on(c,k+"out:"+x));
  if(rules)RamRules.apply(c,i,ids);
  ids.removeIf(x->x.equals(prefs(c).getString(k+"launch",""))||locked(c,x,allowed(c,i,x)));
  return new ArrayList<>(ids);
 }
 static boolean allowed(Context c,int i,String id){
  return i>=0&&optionalApp(id)&&(on(c,key(i)+"system")&&on(c,key(i)+"in:"+id)||RamRules.resolve(c,i,id)==RamRules.INCLUDE);
 }
 static boolean hasSystem(Context c,List<String> list){
  for(String id:list)try{if(systemApp(c.getPackageManager().getApplicationInfo(id,0)))return true;}catch(Exception e){return true;}
  return false;
 }
 static boolean shizuku(){return authorized()&&shell!=null&&shell.asBinder().isBinderAlive();}
 static int route(int choice,boolean root,boolean shizuku,boolean guide){
  if(choice!=0)return choice;
  return root?1:shizuku?2:guide?3:0;
 }
 static int route(Context c,int id){return id==7?4:route(num(c,"method",0),on(c,"rootEnabled"),shizuku(),Guide.active!=null);}
 static boolean candidate(){
  for(String dir:System.getenv("PATH")==null?new String[0]:System.getenv("PATH").split(":"))if(new File(dir,"su").canExecute())return true;
  return false;
 }
 static boolean validId(String id){return id!=null&&id.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+");}
 // Only two operations are possible. Never accept shell text from an intent or profile.
 static boolean root(Context c,String id){return root(c,id,-1);}
 static boolean root(Context c,String id,int plan){
  if(id!=null&&(!validId(id)||!on(c,"rootEnabled")||locked(c,id,allowed(c,plan,id))||Guard.important(c,id)))return false;
  java.lang.Process proc=null;
  try{
   proc=new ProcessBuilder("su","-c",id==null?"id -u":"/system/bin/am force-stop --user current "+id).redirectErrorStream(true).start();
   long until=SystemClock.elapsedRealtime()+(id==null?25000:4500);
   while(SystemClock.elapsedRealtime()<until){
    try{if(proc.exitValue()!=0)return false;break;}catch(IllegalThreadStateException running){Thread.sleep(80);}
   }
   if(proc.exitValue()!=0)return false;
   return id!=null||"0".equals(new BufferedReader(new InputStreamReader(proc.getInputStream())).readLine());
  }catch(Exception e){if(e instanceof InterruptedException)Thread.currentThread().interrupt();return false;}
  finally{if(proc!=null)proc.destroy();}
 }
 static boolean stopped(Context c,String id){
  try{return (c.getPackageManager().getApplicationInfo(id,0).flags&ApplicationInfo.FLAG_STOPPED)!=0;}catch(Exception ex){return false;}
 }
 static boolean protectedFor(Context c,String id,int minutes,Map<String,UsageStats> hist,int plan){
  UsageStats u=hist.get(id);
  int rule=RamRules.resolve(c,plan,id);
  return rule==RamRules.KEEP||locked(c,id,allowed(c,plan,id))||Guard.important(c,id)||rule!=RamRules.INCLUDE&&minutes>0&&u!=null&&u.getLastTimeUsed()>now()-minutes*60000L;
 }
 static String delta(long a,long b){return (b>=a?"+":"−")+size(Math.abs(b-a));}
 static String stamp(){return new SimpleDateFormat("HH:mm",Locale.US).format(new Date());}
}
