package il.co.londkirs.turbo;

import android.app.usage.UsageStats;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import java.util.*;
import static il.co.londkirs.turbo.Core.*;

final class RamProfiles {
 static final int DAY=1,NIGHT=2,EXCEPT=3,ONLY=4,FREQUENT=5,RECENT=6,IDLE=7,CARDS=8,MEMORY=9,AGE=10;
 static final String[] names={"","יום רגיל","לילה וטיסה","הכול חוץ מ…","רק מה שבחרתי","הכי בשימוש","נפתחו לאחרונה","ללא שימוש","מסך האחרונים","צריכת RAM גבוהה","תהליכים ותיקים"};
 static final String[] details={"","שומר על יישומי הודעות ומוזיקה מזוהים ועל שימוש אחרון","פינוי מרבי של יישומי משתמש, גם בשימוש אחרון. התראות עלולות להיפסק","כל יישום משתמש חדש יצורף אוטומטית. בטלו סימון כדי להחריג","רק יישומים שסימנתם","לפי זמן במסך בשבעת הימים האחרונים","לפי זמן פתיחה אחרון","נפתחו בחודש האחרון ומאז לא היו בשימוש","יישומים שמופיעים ברשימת המשימות האחרונות","לפי זיכרון תושב משוער (RSS), כולל זיכרון משותף","לפי גיל התהליך, כולל תהליכי רקע"};
 static int kind(Context c,int plan){return num(c,Plans.key(plan)+"kind",0);}
 static int amount(Context c,int plan){int type=kind(c,plan);return num(c,Plans.key(plan)+"amount",type==AGE||type==IDLE?3:type==RECENT?24:10);}
 static boolean hours(int t){return t==AGE||t==IDLE||t==RECENT;}
 static boolean adjustable(int t){return hours(t)||t==FREQUENT||t==MEMORY;}
 static boolean needsUsage(int t){return t>=FREQUENT&&t<=IDLE;}
 static String description(Context c,int i){
  int t=kind(c,i);
  if(t==0)return on(c,Plans.key(i)+"manual")?"רשימה קבועה":i<8?Plans.info[i]:"תוכנית אישית";
  return details[t];
 }
 static int create(Context c,int t,String name){
  int id=Plans.count(c);String k=Plans.key(id);
  prefs(c).edit().putInt("custom",id-7).putString(k+"name",name).putInt(k+"kind",t)
   .putInt(k+"minutes",t==DAY?15:0).putInt(k+"icon",t==NIGHT?4:t==DAY?6:2)
   .putBoolean(k+"manual",t==ONLY).apply();
  return id;
 }
 static boolean dayGuard(String id,int category){
  return category==ApplicationInfo.CATEGORY_AUDIO||category==ApplicationInfo.CATEGORY_SOCIAL||Arrays.asList("com.whatsapp","com.whatsapp.w4b","org.telegram.messenger","org.telegram.messenger.web","org.thoughtcrime.securesms","com.facebook.orca","com.viber.voip","com.discord","com.google.android.apps.messaging","com.spotify.music","com.google.android.apps.youtube.music","com.microsoft.teams","com.Slack").contains(id);
 }
 static Set<String> dayApps(Context c){
  HashSet<String> protectedIds=new HashSet<>();
  PackageManager pm=c.getPackageManager();
  for(ApplicationInfo a:pm.getInstalledApplications(0))if(dayGuard(a.packageName,Build.VERSION.SDK_INT>=26?a.category:-1))protectedIds.add(a.packageName);
  for(String category:new String[]{"android.intent.category.APP_MESSAGING","android.intent.category.APP_MUSIC"}){
   for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category),0))
    if(r.activityInfo!=null)protectedIds.add(r.activityInfo.packageName);
  }
  return protectedIds;
 }
 static LinkedHashSet<String> ranked(Map<String,Long> scores,int limit){
  ArrayList<String> order=new ArrayList<>(scores.keySet());
  order.sort(Comparator.<String>comparingLong(scores::get).reversed().thenComparing(x->x));
  return new LinkedHashSet<>(order.subList(0,Math.min(limit,order.size())));
 }
 static String stats(Context c,boolean tasks){
  int user=android.os.Process.myUid()/100000;
  try{
   if(authorized()&&!Plans.shizuku()){bind(c);for(int i=0;i<12&&!Plans.shizuku();i++)SystemClock.sleep(60);}
   if(Plans.shizuku())return shell.profileStats(tasks,user);
   if(on(c,"rootEnabled"))return ProfileStats.probe(tasks,user,true);
  }catch(Exception ignored){}
  return "";
 }
 static Set<String> automatic(Context c,int plan,int t){
  int value=amount(c,plan);
  Set<String> ids=new LinkedHashSet<>();
  AppIndex index=AppIndex.get(c);
  Map<String,Long> scores=new HashMap<>();
  if(t==ONLY)return ids;
  if(t<=EXCEPT){
   ids.addAll(index.labels.keySet());ids.removeAll(index.system);
   if(t==DAY)ids.removeAll(dayApps(c));
  }else if(needsUsage(t)){
   long at=now(),cut=at-value*3600000L;
   for(UsageStats u:Guard.history(c,(t==FREQUENT?7:30)*Engine.DAY).values()){
    long last=u.getLastTimeUsed();if(last<=0||last>at)continue;
    if(t==FREQUENT&&u.getTotalTimeInForeground()>0&&last>=at-7*Engine.DAY)scores.put(u.getPackageName(),u.getTotalTimeInForeground());
    if(t==RECENT&&last>=cut||t==IDLE&&last<cut&&last>=at-30*Engine.DAY)ids.add(u.getPackageName());
   }
  }else{
   for(String row:stats(c,t==CARDS).split("\n")){
    String[] a=row.split(" ");if(a.length!=3)continue;
    if(t==MEMORY)scores.put(a[0],Long.parseLong(a[1]));
    else if(t==CARDS||Long.parseLong(a[2])>=value*3600L)ids.add(a[0]);
   }
  }
  scores.keySet().removeIf(id->!index.labels.containsKey(id)||index.system.contains(id)||locked(c,id));
  ids.addAll(ranked(scores,value));ids.retainAll(index.labels.keySet());ids.removeAll(index.system);
  return ids;
 }
}
