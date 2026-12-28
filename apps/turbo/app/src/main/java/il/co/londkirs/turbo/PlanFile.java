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
import org.json.*;
import java.nio.charset.StandardCharsets;

/** Portable snapshot. Never import privileges, auto-run rules, or silent execution. */
final class PlanFile {
 static final int EXPORT=81,IMPORT=82;
 static final String TYPE="application/json";
 final Set<String> included=new LinkedHashSet<>(),excluded=new LinkedHashSet<>();
 String name;int color,icon,minutes,missing,blocked,systemCount;boolean pressure,back,cards;
 final Set<String> keep=new LinkedHashSet<>(),force=new LinkedHashSet<>();
 int kind,amount;
 String launch="";
 static PlanFile from(Context c,int i){
  PlanFile f=new PlanFile();String k=Plans.key(i);
  f.name=Plans.title(c,i);f.color=num(c,k+"color",0);f.icon=num(c,k+"icon",i%8);
  f.minutes=Plans.recent(c,i);f.pressure=i==2||on(c,k+"pressure");f.back=on(c,k+"return");f.cards=on(c,k+"cards");
  f.launch=prefs(c).getString(k+"launch","");
  f.kind=RamProfiles.kind(c,i);f.amount=RamProfiles.amount(c,i);
  if(f.kind==0)f.included.addAll(Plans.targets(c,i,false));
  else for(String s:prefs(c).getAll().keySet())if(s.startsWith(k+"in:")&&on(c,s))f.included.add(s.substring((k+"in:").length()));
  for(String s:prefs(c).getAll().keySet())if(s.startsWith(k+"out:")&&on(c,s))f.excluded.add(s.substring((k+"out:").length()));
  for(String x:prefs(c).getAll().keySet()){
   if(x.startsWith(k+"keep:")&&on(c,x))f.keep.add(x.substring(k.length()+5));
   if(x.startsWith(k+"force:")&&on(c,x))f.force.add(x.substring(k.length()+6));
  }
  return f;
 }
 byte[] bytes()throws Exception{
  JSONObject obj=new JSONObject().put("schema","turbo-plan-1").put("name",name).put("color",color).put("icon",icon)
   .put("keep",new JSONArray(keep)).put("force",new JSONArray(force)).put("kind",kind).put("amount",amount).put("minutes",minutes).put("pressure",pressure).put("return",back).put("cards",cards).put("launch",launch)
   .put("included",new JSONArray(included)).put("excluded",new JSONArray(excluded));
  return obj.toString(2).getBytes(StandardCharsets.UTF_8);
 }
 static int number(JSONObject obj,String key,int max)throws Exception{
  Object v=obj.get(key);if(!(v instanceof Integer)||(int)v<0||(int)v>max)throw new IOException("value");return (int)v;
 }
 static void ids(JSONArray a,Set<String> out)throws Exception{
  if(a.length()>4000)throw new IOException("count");
  for(int i=0;i<a.length();i++){String id=a.getString(i);if(id.length()>255||!Plans.validId(id))throw new IOException("id");out.add(id);}
 }
 static PlanFile parse(Context c,InputStream in)throws Exception{
  JSONObject obj=new JSONObject(SettingsIO.readText(in));if(!"turbo-plan-1".equals(obj.getString("schema")))throw new IOException("schema");
  PlanFile f=new PlanFile();f.name=obj.getString("name").trim();
  if(f.name.isEmpty()||f.name.length()>32||f.name.matches("(?s).*[\\p{Cc}\\p{Cf}].*"))throw new IOException("name");
  f.color=number(obj,"color",Plans.colors.length-1);f.icon=number(obj,"icon",Plans.icons.length-1);f.minutes=number(obj,"minutes",1440);
  if(obj.has("kind")){
   f.kind=number(obj,"kind",RamProfiles.AGE);f.amount=number(obj,"amount",72);
   if(f.kind!=0&&f.amount<1)throw new IOException("amount");
  }
  f.pressure=obj.getBoolean("pressure");f.back=obj.getBoolean("return");f.cards=obj.getBoolean("cards");
  String target=obj.optString("launch","");
  if(!target.isEmpty()&&Plans.validId(target)&&!target.equals(c.getPackageName())&&c.getPackageManager().getLaunchIntentForPackage(target)!=null)f.launch=target;
  if(obj.has("keep"))ids(obj.getJSONArray("keep"),f.keep);
  if(obj.has("force")){
   Set<String> forced=new LinkedHashSet<>();ids(obj.getJSONArray("force"),forced);
   for(String id:forced){
    if(f.keep.contains(id)||locked(c,id,true)){f.blocked++;continue;}
    try{if(systemApp(c.getPackageManager().getApplicationInfo(id,0)))f.systemCount++;f.force.add(id);}
    catch(PackageManager.NameNotFoundException e){f.missing++;}
   }
  }
  ids(obj.getJSONArray("excluded"),f.excluded);Set<String> requested=new LinkedHashSet<>();ids(obj.getJSONArray("included"),requested);
  for(String id:requested){
   try{
    ApplicationInfo a=c.getPackageManager().getApplicationInfo(id,0);
    if(locked(c,id,true)||f.excluded.contains(id)||id.equals(f.launch)){f.blocked++;continue;}
    if(systemApp(a))f.systemCount++;f.included.add(id);
   }catch(PackageManager.NameNotFoundException e){f.missing++;}
  }
  return f;
 }
 int insert(Home h,boolean allowSystem){
  int index=Plans.count(h);String k=Plans.key(index);
  SharedPreferences.Editor e=h.p.edit().putInt("custom",index-7).putString(k+"name",name)
   .putInt(k+"color",color).putInt(k+"icon",icon).putInt(k+"minutes",minutes).putInt(k+"kind",kind).putInt(k+"amount",amount).putBoolean(k+"manual",kind==0||kind==RamProfiles.ONLY)
   .putBoolean(k+"system",allowSystem).putBoolean(k+"pressure",pressure).putBoolean(k+"return",back)
   .putBoolean(k+"cards",cards).putBoolean(k+"fast",false);
  if(!launch.isEmpty())e.putString(k+"launch",launch);
  for(String id:included)if(!locked(h,id,allowSystem))e.putBoolean(k+"in:"+id,true);
  for(String id:keep)e.putBoolean(k+"keep:"+id,true);
  for(String id:force)if(!locked(h,id,allowSystem))e.putBoolean(k+"force:"+id,true);
  for(String id:excluded)e.putBoolean(k+"out:"+id,true);
  e.apply();return index;
 }
 void review(Home h){
  h.start("בדיקת תוכנית",h::plans);
  LinearLayout card=h.panel();h.add(card,h.label(name,18,h.ink,true),-2,0);
  if(kind!=0)h.note("פרופיל דינמי · "+RamProfiles.names[kind]+" · "+RamProfiles.details[kind]+". הרשימה תחושב מחדש במכשיר זה.");
  h.pair(card,kind==0?"זמינים לבחירה":"תוספות ידניות",String.valueOf(included.size()));h.pair(card,"חסרים במכשיר",String.valueOf(missing));h.pair(card,"מוגנים או מוחרגים",String.valueOf(blocked));
  if(!keep.isEmpty()||!force.isEmpty())h.note("מוגנים בפרופיל "+keep.size()+" · תמיד לסגור "+force.size()+" · כללים כלליים אינם משתנים");
  for(String id:force)h.appRow(Engine.name(h,id),"תמיד לסגור בפרופיל",id,null);
  h.note("ייבוא יוצר עותק נפרד. לא יופעל פינוי ולא יועברו הרשאות או אישור להפעלה מהירה.");
  if(!launch.isEmpty())h.note("יישום לפתיחה בסיום · "+Engine.name(h,launch));
  Switch sw=new Switch(h);h.styleSwitch(sw);sw.setTextColor(h.ink);sw.setText("כולל "+systemCount+" יישומי מערכת אופציונליים");
  if(systemCount>0)h.add(h.page,sw,48,0);
  h.button("שמירת עותק",()->h.editPlan(insert(h,sw.isChecked())));
  h.paginate(new ArrayList<>(included),id->h.appRow(Engine.name(h,id),id,id,null));
 }
}
