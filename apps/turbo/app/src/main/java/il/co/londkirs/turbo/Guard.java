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
import android.service.notification.*;
import android.media.AudioManager;

/** Keep package IDs only, never notification text or extras containing message content. */
public class Guard extends NotificationListenerService {
 static volatile Guard connected;
 private final Map<String,String> active=new ConcurrentHashMap<>();
 public void onListenerConnected(){
  active.clear();
  try{StatusBarNotification[] list=getActiveNotifications();if(list!=null)for(StatusBarNotification s:list)onNotificationPosted(s);connected=this;}catch(RuntimeException ignored){}
 }
 public void onListenerDisconnected(){if(connected==this)connected=null;active.clear();}
 public void onDestroy(){onListenerDisconnected();super.onDestroy();}
 public void onNotificationRemoved(StatusBarNotification s){active.remove(s.getKey());}
 public void onNotificationPosted(StatusBarNotification s){
  Notification n=s.getNotification();
  if(s.isOngoing()||Arrays.asList("transport","navigation","call","alarm","progress","service").contains(n.category)||n.extras!=null&&n.extras.containsKey(Notification.EXTRA_PROGRESS_MAX))
   active.put(s.getKey(),s.getPackageName());
  else active.remove(s.getKey());
 }
 static boolean detected(String id){Guard g=connected;return g!=null&&g.active.containsValue(id);}
 static boolean important(Context c,String id){
  Guard g=connected;if(g!=null&&g.active.containsValue(id))return true;
  try{
   AlarmManager.AlarmClockInfo info=c.getSystemService(AlarmManager.class).getNextAlarmClock();
   if(info!=null&&info.getShowIntent()!=null&&id.equals(info.getShowIntent().getCreatorPackage()))return true;
   AudioManager audio=c.getSystemService(AudioManager.class);
   if(audio.getMode()!=AudioManager.MODE_NORMAL)return true;
   return g==null&&audio.isMusicActive();
  }catch(Exception ex){return true;}
 }
 static Map<String,UsageStats> history(Context c,long age){
  try{if(usage(c)){Map<String,UsageStats> m=c.getSystemService(UsageStatsManager.class).queryAndAggregateUsageStats(now()-age,now());if(m!=null)return m;}}catch(Exception ignored){}
  return Collections.emptyMap();
 }
 static boolean recent(Context c,UsageStats u){
  int minutes=num(c,"recent",15);
  return minutes>0&&u!=null&&u.getLastTimeUsed()>now()-minutes*60000L;
 }
 static List<String> suggest(Context c){
  List<String> ids=new ArrayList<>();
  for(UsageStats u:history(c,7*86400000L).values()){
   String id=u.getPackageName();
   if(u.getLastTimeUsed()>0&&!locked(c,id)&&!important(c,id)&&!recent(c,u))ids.add(id);
  }
  return ids;
 }
}
