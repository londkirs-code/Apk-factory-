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
public final class Status {
 static long last;
 static boolean busy(){Home h=owner.get();return h!=null&&!h.isDestroyed()&&(h.planning||h.stops!=null);}
 static void progress(Context c,String label,int index,int count){
  if(index>0&&index!=count&&SystemClock.elapsedRealtime()-last<550)return;
  last=SystemClock.elapsedRealtime();show(c,label,index,count);
 }
 static void result(Context c,String msg){show(c,msg,0,0);}
 static void clear(Context c){c.getSystemService(NotificationManager.class).cancel(207);}
 static void show(Context c,String label,int index,int count){
  if(on(c,"noProgress"))return;
  try{
   NotificationManager m=c.getSystemService(NotificationManager.class);if(!m.areNotificationsEnabled())return;
   if(SDK_INT>=26)m.createNotificationChannel(new NotificationChannel("ramRun","פינוי RAM",2));
   Notification.Builder b=SDK_INT>=26?new Notification.Builder(c,"ramRun").setTimeoutAfter(count==0?6500:0):new Notification.Builder(c);
   b.setContentTitle(count==0?"סיכום פינוי RAM":"פינוי RAM").setSmallIcon(R.drawable.bolt).setContentText(label).setOnlyAlertOnce(true).setContentIntent(tap(c,"home"));
   if(count>0){
    Home home=owner.get();
    boolean paused=home!=null&&home.runPaused;
    b.setOngoing(true).setProgress(count,index,false);
    if(home!=null&&home.displayRun!=null)
     b.addAction(R.drawable.bolt,paused?"המשך":"השהיה",PendingIntent.getBroadcast(c,1,new Intent(c,Cancel.class).setAction("togglePause"),PendingIntent.FLAG_IMMUTABLE));
    b.addAction(R.drawable.bolt,"עצירה",PendingIntent.getBroadcast(c,0,new Intent(c,Cancel.class),PendingIntent.FLAG_IMMUTABLE));
   }
   m.notify(207,b.build());
  }catch(Exception ignored){}
 }
 static java.lang.ref.WeakReference<Home> owner=new java.lang.ref.WeakReference<>(null);
 public static class Cancel extends BroadcastReceiver{
  public void onReceive(Context c,Intent i){Home h=owner.get();if(h!=null&&!h.isDestroyed()){
   if("togglePause".equals(i.getAction())){if(h.displayRun!=null)h.displayRun.togglePause();return;}
   if(h.stops!=null)h.stops.cancel();else if(h.planning)h.cancelPlan();
  }clear(c);}
 }
}
