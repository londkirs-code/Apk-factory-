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
public class Monitor extends Service {
 static final String[] keys={"screen","plug","low","space","pressure","daily","boot","hot","charged","drain","night"};
 static final String[] labels={"מסך כבוי","חיבור למטען","סוללה נמוכה","מעט מקום פנוי","לחץ זיכרון","בדיקה יומית","לאחר אתחול","התחממות סוללה","יעד טעינה","ירידה של 15% בשעה לפחות","לילה בטעינה · 23:00 עד 06:00"};
 static final String[] actions={"התראה","בוסט עדין","עצירה חזקה למסומנים","בדיקה שקטה","תזכורת לסריקה"};
 static String day(int ago){Calendar t=Calendar.getInstance();t.add(5,-ago);return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(t.getTime());}
 ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();View floatView;long off;boolean boot;int last=-1;long time;boolean[] active=new boolean[keys.length];
 public IBinder onBind(Intent i){return null;}
 Notification notification(String title,String msg,boolean ongoing,String a){
  String channel=ongoing?"status":"alerts";NotificationManager nm=getSystemService(NotificationManager.class);
  if(SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel(channel,ongoing?"מצב המכשיר":"התראות",ongoing?2:3));
  Notification.Builder b=SDK_INT>=26?new Notification.Builder(this,channel):new Notification.Builder(this);
  return b.setSmallIcon(R.drawable.bolt).setContentTitle(title).setContentText(msg).setStyle(new Notification.BigTextStyle().bigText(msg)).setOngoing(ongoing).setOnlyAlertOnce(ongoing).setAutoCancel(!ongoing).setContentIntent(tap(this,a)).addAction(R.drawable.bolt,"בוסט",tap(this,"boost")).build();
 }
 public void onCreate(){super.onCreate();startForeground(1,notification("טורבו","ניטור פעיל",true,"home"));}
 boolean running;
 public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&i.getBooleanExtra("boot",false))boot=true;
  bind(this);floating();if(!running){running=true;timer.scheduleWithFixedDelay(()->{try{tick();}catch(Exception e){android.util.Log.w("Turbo","monitor",e);}},2,60,TimeUnit.SECONDS);}return START_STICKY;
 }
 void floating(){
  WindowManager w=getSystemService(WindowManager.class);
  if(floatView!=null){w.removeView(floatView);floatView=null;}
  if(!on(this,"float")||!Settings.canDrawOverlays(this))return;
  ImageView v=new ImageView(this);v.setImageResource(R.drawable.logo);v.setContentDescription("בוסט");int n=(int)(48*getResources().getDisplayMetrics().density);
  WindowManager.LayoutParams lp=new WindowManager.LayoutParams(n,n,SDK_INT>=26?2038:2002,8,PixelFormat.TRANSLUCENT);lp.gravity=Gravity.RIGHT|Gravity.CENTER_VERTICAL;
  v.setOnClickListener(x->startActivity(home(this,"boost")));
  v.setOnTouchListener(new View.OnTouchListener(){float y;int origin;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==0){y=e.getRawY();origin=lp.y;}if(e.getAction()==2){lp.y=origin+(int)(e.getRawY()-y);w.updateViewLayout(v,lp);}if(e.getAction()==1&&Math.abs(y-e.getRawY())<12)v.performClick();return true;}});
  try{w.addView(v,lp);floatView=v;}catch(Exception ignored){}
 }
 void tick(){
  if(!on(this,"watch")){stopSelf();return;}
  SharedPreferences p=prefs(this);Intent b=battery(this);int lv=level(b);boolean plug=b.getIntExtra("plugged",0)>0;ActivityManager.MemoryInfo m=ram(this);long free=root().getUsableSpace();
  NotificationManager nm=getSystemService(NotificationManager.class);
  String state=size(m.availMem)+" RAM פנוי · "+lv+"% · "+heat(b);
  nm.notify(1,notification("טורבו",state,true,"home"));Widgets.refresh(this);
  if(getSystemService(PowerManager.class).isInteractive())off=0;else if(off==0)off=now();
  Calendar cal=Calendar.getInstance();int minute=cal.get(11)*60+cal.get(12);
  String key="day"+day(0);int samples=num(this,key+"N",0)+1,charging=num(this,key+"C",0)+(plug?1:0);
  SharedPreferences.Editor ed=p.edit().putInt(key+"N",samples).putInt(key+"C",charging).putString(key,charging+" מתוך "+samples+" דגימות בטעינה · אחרונה "+lv+"% · "+date(now()));
  if(lv>=0&&lv<=100&&now()-p.getLong("sample0",0)>=60000L){
   for(int j=5;j>0;j--){ed.putLong("sample"+j,p.getLong("sample"+(j-1),0));ed.putInt("pct"+j,num(this,"pct"+(j-1),0));}
   ed.putLong("sample0",now()).putInt("pct0",lv);
  }
  for(String old:p.getAll().keySet())if(old.startsWith("day20")&&old.compareTo("day"+day(6))<0)ed.remove(old);
  boolean fast=false;if(last<0||plug||now()<time){last=lv;time=now();}else if(now()-time>=900000){
   double rate=3600000.0*(last-lv)/(now()-time);fast=rate>=15;ed.putString("rate",String.format(Locale.US,"קצב ירידה אחרון · %.1f%% לשעה",Math.max(0,rate)));last=lv;time=now();}
  boolean[] tests={off!=0&&now()-off>=num(this,"offM",10)*60000L,plug,lv>=0&&lv<=num(this,"lowB",20),free<num(this,"free",2)*1073741824L,m.lowMemory||100*m.availMem/m.totalMem<=num(this,"ram",10),minute>=num(this,"time",600)&&!day(0).equals(p.getString("ran","")),boot,b.getIntExtra("temperature",0)>=num(this,"temp",42)*10,plug&&lv>=num(this,"target",80),fast,plug&&(minute>=1380||minute<360)};
  for(int n=0;n<tests.length;n++){
   boolean hit=tests[n]&&on(this,keys[n]);if(hit&&!active[n]){
    if(n==5)ed.putString("ran",day(0));int act=num(this,keys[n]+"Act",n==10?3:0);String msg=state;
    if(act==1||act==2)msg=act==2&&(!authorized()||shell==null)?"Shizuku אינו זמין":boost(this,selected(this),act==2);
    if(act==3)ed.putString("result",date(now())+" · "+labels[n]+"\n"+state);
    else nm.notify(20+n,notification(labels[n],act==4?"הקשה לסריקת קבצים":msg,false,act==4?"scan":"home"));
   }active[n]=hit;
  }boot=false;ed.apply();Fileset.expire(this);
 }
 public void onDestroy(){timer.shutdownNow();if(floatView!=null)getSystemService(WindowManager.class).removeView(floatView);super.onDestroy();}
}
