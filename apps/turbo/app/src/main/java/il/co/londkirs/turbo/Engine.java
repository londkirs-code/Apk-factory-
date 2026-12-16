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
final class Engine {
 static final class Report {
  long before,after;int stopped,requested,caches,skipped,errors;
  List<String[]> details=new ArrayList<>();
  String summary(){return "בקשות פינוי "+requested+" · עצירות שאושרו "+stopped+" · ניקויי מטמון "+caches+"\nדילוגים "+skipped+" · כשלים "+errors;}
  String text(){return summary()+"\nRAM פנוי לפני ⁦"+size(before)+"⁩ · אחרי ⁦"+size(after)+"⁩";}
 }
 static String name(Context c,String id){
  try{PackageManager pm=c.getPackageManager();return pm.getApplicationLabel(pm.getApplicationInfo(id,0)).toString();}catch(Exception e){return id;}
 }
 static List<String> targets(Context c,boolean all){
  Set<String> ids=new LinkedHashSet<>(selected(c));
  if(all)for(ApplicationInfo ai:c.getPackageManager().getInstalledApplications(0))if(!locked(c,ai.packageName))ids.add(ai.packageName);
  for(String k:prefs(c).getAll().keySet())if(k.startsWith("always:")&&on(c,k))ids.add(k.substring(7));
  return new ArrayList<>(ids);
 }
 static synchronized Report run(Context c,Collection<String> ids,boolean hard,boolean cache,boolean onlyCache,String why){
  return execute(c,ids,hard,cache,onlyCache,why,false,num(c,"recent",15),null);
 }
 interface Progress {void update(int current,String id);}
 static synchronized Report execute(Context c,Collection<String> ids,boolean hard,boolean cache,boolean onlyCache,String why,boolean rootMode,int minutes,Progress listener){
  return execute(c,ids,hard,cache,onlyCache,why,rootMode,minutes,listener,-1);
 }
 static synchronized Report execute(Context c,Collection<String> ids,boolean hard,boolean cache,boolean onlyCache,String why,boolean rootMode,int minutes,Progress listener,int plan){
  Report r=new Report();r.before=ram(c).availMem;
  Map<String,UsageStats> history=Guard.history(c,DAY);
  boolean privileged=authorized()&&shell!=null;
  for(String id:new LinkedHashSet<>(ids)){
   if(Thread.currentThread().isInterrupted())break;
   if(listener!=null)listener.update(r.details.size()+1,id);
   String detail="";
   if(locked(c,id,Plans.allowed(c,plan,id))||Guard.important(c,id)){detail="דילוג · מוגן או פעילות חשובה";r.skipped++;}
   else if(minutes>0&&history.get(id)!=null&&history.get(id).getLastTimeUsed()>now()-minutes*60000L){detail="דילוג · שימוש לאחרונה";r.skipped++;}
   else {
    if(!onlyCache){
     try{
      if(hard){
       if(Plans.stopped(c,id)){detail="כבר נעצר";r.skipped++;}
       else if(rootMode?Plans.root(c,id,plan):privileged&&shell.perform(id,0)==0){
        if(!Plans.stopped(c,id))SystemClock.sleep(100);
        if(Plans.stopped(c,id)){detail="עצירה אומתה";r.stopped++;}
        else{detail="הפקודה נשלחה · עצירה לא אומתה";r.errors++;}
       }
       else{detail="עצירה לא אושרה";r.errors++;}
      }else if(SDK_INT<34){c.getSystemService(ActivityManager.class).killBackgroundProcesses(id);r.requested++;detail="נשלחה בקשה בלבד";}
      else{detail="פינוי רקע אינו נתמך";r.skipped++;}
     }catch(Exception e){detail="שגיאה בעצירה";r.errors++;}
    }
    if(cache&&!locked(c,id)){
     boolean ok=false;
     try{ok=privileged&&shell.perform(id,1)==0;}catch(Exception ignored){}
     if(ok)r.caches++;else r.errors++;
     detail+=(detail.isEmpty()?"":" · ")+(ok?"מטמון נוקה":"מטמון לא נוקה");
    }
   }
   r.details.add(new String[]{name(c,id),detail});
  }
  if(r.requested+r.stopped+r.caches>0)SystemClock.sleep(650);
  r.after=ram(c).availMem;
  prefs(c).edit().putString("result",date(now())+" · "+why+"\n"+r.text()).apply();
  StringBuilder detail=new StringBuilder(why+"\n"+r.text());
  for(String[] row:r.details)detail.append("\n").append(row[0]).append(" · ").append(row[1]);
  Journal.log(c,"בוסט",detail.toString(),r.stopped);
  if(r.errors>0)Journal.log(c,"תקלה",why+" · "+r.errors+" פעולות נכשלו",0);
  return r;
 }
 static final long DAY=86400000L;
}
