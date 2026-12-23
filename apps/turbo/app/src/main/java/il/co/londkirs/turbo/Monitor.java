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
 static final String[] labels={"מסך כבוי","חיבור למטען","סוללה נמוכה","מעט מקום פנוי","לחץ זיכרון RAM","בדיקה יומית","לאחר אתחול","התחממות סוללה","יעד טעינה","ירידה של 15% בשעה לפחות","לילה בטעינה · 23:00 עד 06:00"};
 static final String[] actions={"התראה","בוסט עדין","עצירה חזקה למסומנים","בדיקה שקטה","תזכורת לסריקה"};
 static String day(int ago){Calendar t=Calendar.getInstance();t.add(5,-ago);return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(t.getTime());}
 ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();View floatView;long off;boolean boot;int last=-1;long time;boolean[] active=new boolean[keys.length];
 public IBinder onBind(Intent i){return null;}
 Notification notification(String title,String msg,boolean ongoing,String a){
  String channel=ongoing?"status":"alerts";NotificationManager nm=getSystemService(NotificationManager.class);
  if(SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel(channel,ongoing?"מצב המכשיר":"התראות",ongoing?2:3));
  Notification.Builder b=SDK_INT>=26?new Notification.Builder(this,channel):new Notification.Builder(this);
  if(ongoing)b.setColor(0xff1953e5).setShowWhen(false);
  b.setSmallIcon(R.drawable.bolt).setContentTitle(title).setContentText(msg).setStyle(new Notification.BigTextStyle().bigText(msg)).setOngoing(ongoing).setOnlyAlertOnce(ongoing).setAutoCancel(!ongoing).setContentIntent(tap(this,a));
  b.addAction(R.drawable.bolt,"פינוי RAM",trusted(this,a.startsWith("plan:")?a:"notice"));
  if(ongoing){
   b.addAction(R.drawable.bolt,"תוכניות",tap(this,"plans"));
   b.addAction(R.drawable.bolt,"רענון",PendingIntent.getService(this,21,new Intent(this,Monitor.class).setAction("refresh"),PendingIntent.FLAG_IMMUTABLE));
  }
  return b.build();
 }
 public void onCreate(){super.onCreate();startForeground(1,notification("טורבו","ניטור פעיל",true,"home"));}
 volatile ScheduledFuture<?> job;long pressureSince;
 public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&i.getBooleanExtra("boot",false))boot=true;
  bind(this);floating();if(job!=null)job.cancel(false);
  job=timer.scheduleWithFixedDelay(()->{try{tick();}catch(Exception e){Journal.error(this,"ניטור",e);}},0,Math.max(30,num(this,"interval",60)),TimeUnit.SECONDS);
  return START_STICKY;
 }
 void floating(){
  WindowManager w=getSystemService(WindowManager.class);
  if(floatView!=null){w.removeView(floatView);floatView=null;}
  if(!on(this,"float")||!Settings.canDrawOverlays(this))return;
  float d=getResources().getDisplayMetrics().density;
  ImageView v=new ImageView(this);v.setImageResource(R.drawable.logo);v.setContentDescription("פינוי RAM · לחיצה ארוכה לתוכניות");
  int n=(int)(num(this,"floatSize",46)*d),width=on(this,"edge")?(int)(19*d):n;
  GradientDrawable mask=new GradientDrawable();mask.setColor(0xff0057db);mask.setCornerRadius(n*.28f);v.setBackground(mask);v.setClipToOutline(true);
  v.setAlpha(num(this,"opacity",85)/100f);
  WindowManager.LayoutParams lp=new WindowManager.LayoutParams(width,n,SDK_INT>=26?2038:2002,8,PixelFormat.TRANSLUCENT);lp.gravity=Gravity.LEFT|Gravity.TOP;
  int right=Math.max(0,getResources().getDisplayMetrics().widthPixels-width),bottom=Math.max(0,getResources().getDisplayMetrics().heightPixels-n);
  lp.x=on(this,"leftSide")?0:right;lp.y=Math.min(bottom,num(this,"floatY",bottom/2));
  v.setOnClickListener(x->{try{trusted(this,"float").send();}catch(Exception e){startActivity(home(this,"float"));}});
  v.setOnLongClickListener(x->{startActivity(home(this,"plans"));return true;});
  v.setOnTouchListener(new View.OnTouchListener(){
   float x,y;int ox,oy;boolean drag;
   public boolean onTouch(View v,MotionEvent e){
    float dx=e.getRawX()-x,dy=e.getRawY()-y;
    switch(e.getActionMasked()){
     case MotionEvent.ACTION_DOWN:x=e.getRawX();y=e.getRawY();ox=lp.x;oy=lp.y;drag=false;break;
     case MotionEvent.ACTION_MOVE:
      if(Math.hypot(dx,dy)>7*d)drag=true;
      if(drag){lp.x=Math.max(0,Math.min(right,ox+(int)dx));lp.y=Math.max(0,Math.min(bottom,oy+(int)dy));w.updateViewLayout(v,lp);}break;
     case MotionEvent.ACTION_UP:
      if(drag){lp.x=lp.x<right/2?0:right;w.updateViewLayout(v,lp);prefs(v.getContext()).edit().putBoolean("leftSide",lp.x==0).putInt("floatY",lp.y).apply();}
      else if(e.getEventTime()-e.getDownTime()>=ViewConfiguration.getLongPressTimeout())v.performLongClick();else v.performClick();
    }return true;
   }
  });
  try{w.addView(v,lp);floatView=v;}catch(Exception ignored){}
 }
 long heatStart,slowStart;boolean warmSent,slowSent;
 static double watts(Context c,Intent b){
  int ua=c.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW),mv=b.getIntExtra("voltage",0);
  return ua<=0||mv<=0?-1:ua*(double)mv/1e9;
 }
 void tick(){
  if(!on(this,"watch")){stopSelf();return;}
  SharedPreferences p=prefs(this);Intent b=battery(this);int lv=level(b);boolean plug=b.getIntExtra("plugged",0)>0;ActivityManager.MemoryInfo m=ram(this);long free=root().getUsableSpace();
  NotificationManager nm=getSystemService(NotificationManager.class);
  Journal.sample(this,b,m);
  String state=Plans.state(this,m)+" · "+Plans.title(this,Plans.current(this,"notice"))+(on(this,"ramOnly")?"":" · סוללה "+lv+"%")+" · "+Plans.stamp();
  if(now()-p.getLong("lastFinished",0)<60000L)state+=" · "+p.getString("lastDelta","");
  if(floatView!=null)new Handler(Looper.getMainLooper()).post(()->{
   if(floatView==null)return;
   floatView.setVisibility(on(this,"floatLow")&&!Plans.pressure(this,m)?8:0);
   ((GradientDrawable)floatView.getBackground()).setStroke(5,Pulse.tone(percent(m.availMem,m.totalMem),false,true));
  });
  double watts=watts(this,b);
  if(on(this,"slow")&&plug&&lv>=0&&lv<80&&watts>=0&&watts<3){
   if(slowStart==0)slowStart=now();else if(!slowSent&&now()-slowStart>=900000){slowSent=true;nm.notify(51,notification("טעינה איטית","הספק נמוך במשך 15 דקות",false,"home"));Journal.log(this,"התראה","טעינה איטית",0);}
  }else{slowStart=0;slowSent=false;}
  if(on(this,"warm")&&b.getIntExtra("temperature",0)>=num(this,"temp",42)*10){
   if(heatStart==0)heatStart=now();else if(!warmSent&&now()-heatStart>=300000){warmSent=true;nm.notify(52,notification("חום מתמשך",state,false,"home"));Journal.log(this,"התראה","חום מתמשך",0);}
  }else{heatStart=0;warmSent=false;}
  nm.notify(1,notification("RAM זמין · "+size(m.availMem)+" · "+percent(m.availMem,m.totalMem)+"% בשימוש",state,true,"home"));Widgets.refresh(this,m);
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
  if(!Plans.pressure(this,m))pressureSince=0;else if(pressureSince==0)pressureSince=now();
  boolean bootReady=boot&&SystemClock.elapsedRealtime()>=num(this,"bootDelay",3)*60000L;
  boolean[] tests={off!=0&&now()-off>=num(this,"offM",10)*60000L,plug,lv>=0&&lv<=num(this,"lowB",20),free<num(this,"free",2)*1073741824L,pressureSince>0&&now()-pressureSince>=num(this,"hold",2)*60000L,minute>=num(this,"time",600)&&!day(0).equals(p.getString("ran","")),bootReady,b.getIntExtra("temperature",0)>=num(this,"temp",42)*10,plug&&lv>=num(this,"target",80),fast,plug&&(minute>=1380||minute<360)};
  for(int n=0;n<tests.length;n++){
   boolean hit=tests[n]&&on(this,keys[n]);if(hit&&!active[n]){
    if(n==5)ed.putString("ran",day(0));int act=num(this,keys[n]+"Act",n==10?3:0);String msg=state;
    if(act==1||act==2){
     long wait=num(this,"wait",30)*60000L;
     if(now()-p.getLong("lastAuto",0)<wait){Journal.log(this,"המתנה",labels[n]+" · מרווח בין בוסטים",0);continue;}
     int count=day(0).equals(p.getString("autoDay",""))?num(this,"autoCount",0):0;
     if(count>=num(this,"dailyCap",4)||now()<p.getLong("restUntil",0)||Status.busy()){active[n]=true;continue;}
     boolean rootMode=on(this,"rootEnabled")&&(num(this,"method",0)==0||num(this,"method",0)==1);
     int plan=num(this,"plan.rule"+n,-1);
     if(act==2&&!rootMode&&!Plans.shizuku())msg="לפעולה דרך נגישות יש להקיש על ההתראה";
     else{
      List<String> list=plan<0?selected(this):Plans.targets(this,plan);
      list.retainAll(selected(this));
      if(list.isEmpty()){active[n]=true;continue;}
      Engine.Report r=Engine.execute(this,list,act==2,false,false,labels[n],act==2&&rootMode,plan<0?num(this,"recent",15):Plans.recent(this,plan),null,plan);
      msg=r.text();p.edit().putLong("lastAuto",now()).putString("autoDay",day(0)).putInt("autoCount",count+1).putLong("restUntil",r.after<=r.before?now()+3600000L:0).apply();
     }
    }
    Journal.log(this,"אוטומציה",labels[n]+" · "+actions[act]+"\n"+msg,0);
    if(act==3)ed.putString("result",date(now())+" · "+labels[n]+"\n"+state);
    else nm.notify(20+n,notification(labels[n],act==4?"הקשה לסריקת קבצים":msg,false,act==4?"scan":"plan:"+Plans.current(this,"rule"+n)));
   }active[n]=hit;
  }if(bootReady)boot=false;ed.apply();Fileset.expire(this);
 }
 public void onDestroy(){timer.shutdownNow();if(floatView!=null)getSystemService(WindowManager.class).removeView(floatView);super.onDestroy();}
}
