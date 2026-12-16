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
 final Home h; int plan=-1;long started=SystemClock.elapsedRealtime();
 final ArrayDeque<String> todo;
 final Handler handler=new Handler(Looper.getMainLooper());
 final Map<String,Integer> labels=new HashMap<>();
 final List<String[]> result=new ArrayList<>();
 final long before;
 String id,name;
 int phase,window,done;
 final Map<String,String> names=new HashMap<>();
 final android.util.LruCache<String,android.graphics.drawable.Drawable> art=new android.util.LruCache<>(24);
 boolean paused;
 long pausedAt;
 void pause(boolean value){
  if(value==paused)return;
  paused=value;
  if(value)pausedAt=SystemClock.elapsedRealtime();
  else deadline+=SystemClock.elapsedRealtime()-pausedAt;
 }
 void reveal(){if(h.displayRun!=null)h.displayRun.hide();}
 void dismiss(){if(h.displayRun!=null)h.closeDisplay();}

 long deadline;
 boolean scheduled;
 Guide service;
 StopSession(Home home,List<String> ids){
  h=home;todo=new ArrayDeque<>(new LinkedHashSet<>(ids));before=ram(h).availMem;
  PackageManager pm=h.getPackageManager();
  Set<String> wanted=new HashSet<>(todo);
  for(ApplicationInfo a:pm.getInstalledApplications(0)){
   if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
   String label=Engine.name(h,a.packageName);
   if(wanted.contains(a.packageName))names.put(a.packageName,label);
   labels.put(label,labels.getOrDefault(label,0)+1);
  }
  if(!on(h,"hideApp"))for(String pkg:todo){
   if(art.size()>=24||Thread.currentThread().isInterrupted())break;
   try{art.put(pkg,pm.getApplicationIcon(pkg));}catch(Exception ignored){}
  }
 }
 boolean stopped(){
  try{return (h.getPackageManager().getApplicationInfo(id,0).flags&ApplicationInfo.FLAG_STOPPED)!=0;}
  catch(Exception ex){return false;}
 }
 boolean protectedNow(){
  return Plans.protectedFor(h,id,plan<0?num(h,"recent",15):Plans.recent(h,plan),Guard.history(h,Engine.DAY),plan);
 }
 void next(){
  if(h.stops!=this||h.away)return;
  while(!todo.isEmpty()){
   id=todo.remove();name=names.getOrDefault(id,id);phase=0;
   if(protectedNow()||stopped()){result.add(new String[]{name,"דילוג · מוגן, בשימוש לאחרונה או כבר נעצר"});continue;}
   if(labels.getOrDefault(name,0)!=1||name.trim().isEmpty()){result.add(new String[]{name,"דילוג · שם לא ייחודי"});continue;}

   int count=result.size()+todo.size()+1;
   if(h.displayRun==null&&RamDisplay.enabled(h))h.displayRun=new RamDisplay(h,false,true,before,count);
   h.planProgress(result.size(),count,id,name);
   if(h.displayRun!=null&&!h.displayRun.floating&&!h.displayRun.disabled){
    h.displayRun.show();
    if(h.displayRun.floating){
     handler.postDelayed(this::launch,120);
     return;
    }
   }
   launch();return;
  }
  finish("הבדיקה הושלמה");
 }
 void launch(){
   if(h.stops!=this||phase<0)return;
   if(h.away){cancel();return;}
   if(paused){if(SystemClock.elapsedRealtime()-pausedAt>90000){cancel();return;}handler.postDelayed(this::launch,180);return;}
   service=Guide.active;
   if(service==null){finish("שירות הנגישות אינו פעיל");return;}
   Intent intent=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+id)).setPackage(SETTINGS);
   try{
    deadline=SystemClock.elapsedRealtime()+8500;
    h.startActivity(intent);service.arm(this);return;
   }catch(RuntimeException ex){finish("לא ניתן לפתוח את פרטי היישום");return;}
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
   try{inspect(g);}catch(RuntimeException e){cancel();}
   if(service==g&&phase<3)poll(g);
  },175);
 }
 void inspect(Guide g){
  if((!paused&&SystemClock.elapsedRealtime()>deadline)||(paused&&SystemClock.elapsedRealtime()-pausedAt>90000)||Guide.active!=g){cancel();return;}
  AccessibilityNodeInfo root=g.getRootInActiveWindow();
  if(root==null||!h.away)return;
  if(h.displayRun!=null){if(!RamDisplay.enabled(h)){reveal();paused=false;}else h.displayRun.measure();}
  if(!SETTINGS.equals(String.valueOf(root.getPackageName()))){if(phase!=0||!h.getPackageName().contentEquals(String.valueOf(root.getPackageName())))cancel();return;}
  if(paused)return;
  if(phase==0){
   if(!header(root,name))return;
   AccessibilityNodeInfo n=button(root);
   if(n!=null){
    if(protectedNow()||stopped()){cancel();return;}
    // Only the verified Settings window may advance this user-requested batch.
    window=root.getWindowId();phase=1;
    if(!n.performAction(AccessibilityNodeInfo.ACTION_CLICK))cancel();
   }
  }else if(phase==1&&root.getWindowId()!=window){
   AccessibilityNodeInfo ok=positive(root);
   if(ok!=null){
    if(protectedNow()){cancel();return;}
    phase=2;if(!ok.performAction(AccessibilityNodeInfo.ACTION_CLICK))cancel();
   }
  }else if(phase>=1&&root.getWindowId()==window&&header(root,name)&&stopped()){
   phase=3;clear();
   if(!g.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)){reveal();h.toast("יש לחזור לטורבו להמשך");}
   else handler.postDelayed(()->{if(h.stops==this&&h.away&&phase==3)reveal();},1600);
  }
 }
 void clear(){handler.removeCallbacksAndMessages(null);scheduled=false;if(service!=null)service.disarm(this);service=null;}
 void cancel(){dismiss();Status.clear(h);clear();phase=-1;todo.clear();if(!h.away){finish("הפינוי הופסק");return;}h.toast("הפעולה הופסקה. אפשר להשלים ידנית ולחזור לטורבו");}
 void returned(){
  clear();
  boolean ok=stopped();
  if(ok)done++;
  result.add(new String[]{name,ok?"עצירה אומתה":"עצירה לא אומתה"});
  if(phase!=3||!ok){finish("הרצף הופסק");return;}
  next();
 }
 void finish(String reason){
  Status.clear(h);clear();h.stops=null;
  String summary=reason+" · עצירות שאומתו "+done;
  Journal.log(h,"בוסט",summary,done);
  prefs(h).edit().putString("result",date(now())+" · "+summary).apply();
  if(plan>=0){h.planFinish(plan,before,ram(h).availMem,done,started,result,phase<0||reason.contains("הופסק")||!reason.contains("הושלמה"));return;}
  h.start("סיכום הפעולה",()->h.open(0));h.note(summary);
  h.pair(h.page,"זיכרון RAM פנוי לפני",size(before));h.pair(h.page,"זיכרון RAM פנוי כעת",size(ram(h).availMem));
  if(on(h,"cacheBoost"))h.note("ניקוי מטמון דורש Shizuku ולא בוצע.");
  h.paginate(result,r->h.line(h.page,"apps",r[0],r[1],"",null));Widgets.refresh(h);
 }
}
