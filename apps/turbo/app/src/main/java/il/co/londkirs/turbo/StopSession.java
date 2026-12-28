package il.co.londkirs.turbo;

import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.accessibility.AccessibilityNodeInfo;
import android.accessibilityservice.AccessibilityService;
import java.util.*;
import static il.co.londkirs.turbo.Core.*;

// A foreground, explicitly approved batch. Never resume a batch after process death.
final class StopSession {
 static final String SETTINGS="com.android.settings";
 final Home h;
 final int plan,minutes;
 final long started=SystemClock.elapsedRealtime(),before;
 final RetryQueue queue;
 final Handler handler=new Handler(Looper.getMainLooper());
 final List<String[]> result=new ArrayList<>();
 final AppIndex index;
 final Map<String,android.app.usage.UsageStats> usageSnapshot;
 String id,name,problem;
 int phase,window,done;
 boolean paused,scheduled,connectedOnce,betweenApps;
 String pendingSummary,previousName;
 long pausedAt,deadline,reconnectUntil;
 Guide service;
 StopSession(Home home,List<String> ids,int planId){
  h=home;plan=planId;before=ram(h).availMem;queue=new RetryQueue(ids);
  minutes=plan<0?num(h,"recent",15):Plans.recent(h,plan);
  index=AppIndex.get(h);
  usageSnapshot=minutes>0?Guard.history(h,Engine.DAY):Collections.emptyMap();
 }
 void pause(boolean value){
  if(value==paused)return;
  paused=value;
  if(value)pausedAt=SystemClock.elapsedRealtime();
  else deadline+=SystemClock.elapsedRealtime()-pausedAt;
 }
 void reveal(){if(h.displayRun!=null)h.displayRun.hide();}
 boolean stopped(){return Plans.stopped(h,id);}
 boolean protectedNow(){
  return !index.valid(h)||Plans.protectedFor(h,id,minutes,usageSnapshot,plan);
 }
 void log(String reason){
  String detail=(on(h,"hideApp")?"יישום":name)+" · "+reason+" · שלב "+phase;
  Context app=h.getApplicationContext();AppIndex.loader.execute(()->Journal.log(app,"אבחון פינוי",detail,0));
 }
 void record(String reason){
  queue.complete(id);result.add(new String[]{name,reason,id});
 }
 void failure(String why){
  log(why);
  if(!queue.defer(id))result.add(new String[]{name,"עצירה לא אומתה · "+why,id});
 }
 void next(){
  if(h.stops!=this||phase<0)return;
  if(h.away&&!betweenApps){cancel();return;}
  if((id=queue.take())==null){finish("הבדיקה הושלמה");return;}
  name=index.labels.getOrDefault(id,id);phase=0;problem=null;connectedOnce=false;
  if(!index.valid(h)){finish("רשימת היישומים השתנתה");return;}
  if(stopped()){
   if(queue.retry(id)){done++;record("עצירה אומתה בבדיקה חוזרת");}
   else record("כבר נעצר");
  }else if(protectedNow())record("דילוג · מוגן או בשימוש לאחרונה");
  else if(index.counts.getOrDefault(name,0)!=1||name.trim().isEmpty())record("דילוג · שם לא ייחודי");
  else{
   if(h.displayRun==null){
    h.displayRun=new RamDisplay(h,false,true,before,queue.total);
   }
   h.planProgress(queue.completed(),queue.total,id,name);
   RamDisplay d=h.displayRun;
   if(d!=null){
    boolean was=d.floating;d.recover();
    if(!was&&d.floating){handler.postDelayed(this::launch,100);return;}
   }
   launch();return;
  }
  handler.post(this::next);
 }
 void launch(){
  if(h.stops!=this||phase<0)return;
  if(h.away&&!betweenApps){cancel();return;}
  if(paused){if(SystemClock.elapsedRealtime()-pausedAt>90000){cancel();return;}handler.postDelayed(this::launch,180);return;}
  service=Guide.active;
  if(service==null){waitForGuide(false);return;}
  if(betweenApps){
   AccessibilityNodeInfo root=service.getRootInActiveWindow();
   if(!h.away||root==null||root.getWindowId()!=window||!SETTINGS.equals(String.valueOf(root.getPackageName()))||!header(root,previousName)){cancel();return;}
  }
  if(protectedNow()){record("דילוג · הגנה פעילה");handler.post(this::next);return;}
  Intent intent=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+id)).setPackage(SETTINGS);
  try{
   deadline=SystemClock.elapsedRealtime()+8500;
   intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY|Intent.FLAG_ACTIVITY_NO_ANIMATION);
   h.startActivity(intent);betweenApps=false;service.arm(this);
  }catch(RuntimeException ex){clear();failure("לא ניתן לפתוח את פרטי היישום");handler.post(this::next);}
 }
 void detached(Guide old){
  if(h.stops==this&&service==old&&phase>=0&&phase<3)waitForGuide(true);
 }
 void waitForGuide(boolean opened){
  clear();reveal();paused=false;h.runPaused=false;
  if(connectedOnce){cancel();return;}
  connectedOnce=true;reconnectUntil=SystemClock.elapsedRealtime()+6000;
  log("ממתין לחיבור הנגישות");
  Status.show(h,"ממתין לחיבור שירות הנגישות",queue.completed(),queue.total);
  reconnect(opened);
 }
 void reconnect(boolean opened){
  if(h.stops!=this||phase<0)return;
  if(SystemClock.elapsedRealtime()>=reconnectUntil){cancel();return;}
  if(Guide.active==null){handler.postDelayed(()->reconnect(opened),250);return;}
  if(!opened){launch();return;}
  service=Guide.active;deadline=SystemClock.elapsedRealtime()+5000;service.arm(this);
 }
 static boolean force(String s){
  return Arrays.asList("אלץ עצירה","אילוץ עצירה","כפה עצירה","כפיית עצירה","force stop").contains(s.trim().toLowerCase(Locale.ROOT));
 }
 static boolean warning(String s){
  String t=s.toLowerCase(Locale.ROOT);
  return t.contains("force stop")||t.contains("force-stop")||t.contains("עצירה בכפייה")||t.contains("לאלץ עצירה")||t.contains("לעצור את האפליקציה בכוח")||t.contains("עצירת האפליקציה בכפייה")||t.contains("עצירה כפויה")||t.contains("אילוץ עצירה")||t.contains("אלץ עצירה")||t.contains("כפיית עצירה")||t.contains("עצירה בכוח");
 }
 static String text(AccessibilityNodeInfo n){return String.valueOf(n.getText()).trim();}
 static boolean valid(AccessibilityNodeInfo n){return n!=null&&n.isVisibleToUser()&&SETTINGS.contentEquals(String.valueOf(n.getPackageName()));}
 static boolean header(AccessibilityNodeInfo root,String name){
  for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByText(name)){
   String key=n.getViewIdResourceName();
   if(valid(n)&&name.equals(text(n))&&key!=null&&(key.endsWith("/entity_header_title")||key.endsWith("/app_name")||key.endsWith("/app_label")||key.endsWith("/app_snippet_title")))return true;
  }
  return false;
 }
 static AccessibilityNodeInfo button(AccessibilityNodeInfo root){
  for(String key:new String[]{"עצירה","Force stop","FORCE STOP"}){
   for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByText(key)){
    if(!valid(n)||!force(text(n)))continue;
    for(int i=0;i<3&&valid(n)&&n.isEnabled();i++,n=n.getParent())if(n.isClickable())return n;
   }
  }
  return null;
 }
 static AccessibilityNodeInfo positive(AccessibilityNodeInfo root){
  boolean match=false;
  for(String key:new String[]{"android:id/alertTitle","android:id/message","com.android.settings:id/alertTitle"})
   for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByViewId(key))if(valid(n)&&warning(text(n)))match=true;
  if(!match)return null;
  for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByViewId("android:id/button1"))
   if(valid(n)&&n.isEnabled()&&n.isClickable()&&(force(text(n))||"OK".equalsIgnoreCase(text(n))||"אישור".equals(text(n))))return n;
  return null;
 }
 void poll(Guide g){
  if(scheduled||g!=service||h.stops!=this)return;
  scheduled=true;
  handler.postDelayed(()->{
   scheduled=false;
   if(h.stops!=this||service!=g)return;
   try{inspect(g);}catch(RuntimeException e){log(e.getClass().getSimpleName());cancel();}
   if(service==g&&phase<3)poll(g);
  },175);
 }
 void inspect(Guide g){
  long now=SystemClock.elapsedRealtime();
  if(Guide.active!=g){waitForGuide(true);return;}
  if(paused&&now-pausedAt>90000){cancel();return;}
  AccessibilityNodeInfo root=g.getRootInActiveWindow();
  if(!h.away||root==null){
   if(!paused&&now>deadline){log("אין חלון מזוהה");cancel();}
   return;
  }
  if(!SETTINGS.equals(String.valueOf(root.getPackageName()))){
   // Opening the notification shade must not cause any Settings actions.
   if("com.android.systemui".equals(String.valueOf(root.getPackageName()))&&(paused||now<deadline))return;
   if(phase==0&&h.getPackageName().contentEquals(String.valueOf(root.getPackageName()))&&now<deadline)return;
   log("מעבר לחלון אחר");cancel();return;
  }
  if(h.displayRun!=null){
   h.displayRun.recover();h.displayRun.measure();
  }
  if(paused)return;
  if(stopped()){
   // Chain only after confirmation, once the original app details page is back.
   if(phase==2&&queue.completed()+1<queue.total){
    if(root.getWindowId()==window&&header(root,name)){
     clear();done++;record(queue.retry(id)?"עצירה אומתה בניסיון חוזר":"עצירה אומתה");
     previousName=name;betweenApps=true;phase=0;handler.post(this::next);return;
    }
    if(now<deadline)return;
   }
   returnHome(g,phase==0?"כבר נעצר":null);return;
  }
  if(now>deadline){
   returnHome(g,phase==0?"לא זוהה יעד או כפתור פעיל":phase==1?"לא זוהה אישור תואם":"תם זמן אימות העצירה");return;
  }
  if(phase==0){
   if(!header(root,name))return;
   AccessibilityNodeInfo n=button(root);
   if(n==null)return;
   if(protectedNow()){returnHome(g,"הגנה פעילה");return;}
   window=root.getWindowId();
   if(n.performAction(AccessibilityNodeInfo.ACTION_CLICK)){phase=1;deadline=now+4400;}
  }else if(phase==1&&root.getWindowId()!=window){
   AccessibilityNodeInfo ok=positive(root);
   if(ok==null)return;
   if(protectedNow()){returnHome(g,"הגנה פעילה");return;}
   if(ok.performAction(AccessibilityNodeInfo.ACTION_CLICK)){phase=2;deadline=now+3600;}
  }
 }
 // Navigate only from Settings. Never press Back in a foreign app or accept an unknown dialog.
 void returnHome(Guide g,String reason){
  problem=reason;phase=3;clear();
  if((reason==null||"כבר נעצר".equals(reason))&&g.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK))
   handler.postDelayed(this::bringHome,1100);
  else bringHome();
 }
 void bringHome(){
  if(h.stops!=this||phase!=3||!h.away)return;
  Guide g=Guide.active;
  AccessibilityNodeInfo root=g==null?null:g.getRootInActiveWindow();
  if(root==null||!SETTINGS.equals(String.valueOf(root.getPackageName()))){cancel();return;}
  try{
   h.startActivity(new Intent(h,Home.class).setAction("returnRam").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
   handler.postDelayed(()->{if(h.stops==this&&phase==3&&h.away)cancel();},1800);
  }catch(RuntimeException e){cancel();}
 }
 void clear(){handler.removeCallbacksAndMessages(null);scheduled=false;if(service!=null)service.disarm(this);service=null;}
 void cancel(){
  if(h.stops!=this)return;
  clear();phase=-1;queue.stop();h.closeDisplay();Status.clear(h);
  if(!h.away)finish("הפינוי הופסק");
  else Status.result(h,"הפינוי נעצר · חזרה לטורבו לסיכום");
 }
 void returned(){
  clear();
  if(phase!=3){finish("הפינוי הופסק");return;}
  if(pendingSummary!=null){finish(pendingSummary);return;}
  if("כבר נעצר".equals(problem))record(problem);
  else if(stopped()){done++;record(queue.retry(id)?"עצירה אומתה בניסיון חוזר":"עצירה אומתה");}
  else if(protectedNow())record("דילוג · הגנה פעילה");
  else failure(problem==null?"עצירה לא אומתה":problem);
  phase=0;handler.post(this::next);
 }
 void finish(String reason){
  if(h.away&&betweenApps){
   pendingSummary=reason;phase=3;clear();bringHome();return;
  }
  Status.clear(h);clear();h.stops=null;
  String summary=reason+" · עצירות שאומתו "+done;
  Journal.log(h,"בוסט",summary,done);
  prefs(h).edit().putString("result",date(now())+" · "+summary).apply();
  if(plan>=0){h.planFinish(plan,before,ram(h).availMem,done,started,result,!queue.failed.isEmpty()||!reason.contains("הושלמה"),queue.total,queue.failed,3);return;}
  h.start("סיכום הפעולה",()->h.open(0));h.note(summary);
  h.pair(h.page,"זיכרון RAM פנוי לפני",size(before));h.pair(h.page,"זיכרון RAM פנוי כעת",size(ram(h).availMem));
  if(on(h,"cacheBoost"))h.note("ניקוי מטמון דורש Shizuku ולא בוצע.");
  if(!queue.failed.isEmpty())h.small("ניסיון חוזר לנכשלים בלבד",()->h.requestRun(-1,queue.failed,3));
  h.paginate(result,r->{android.widget.LinearLayout appLine=h.line(h.page,null,r[0],r[1],"",null);if(r.length>2)h.appIcon(appLine,r[2]);});Widgets.refresh(h);
 }
}
