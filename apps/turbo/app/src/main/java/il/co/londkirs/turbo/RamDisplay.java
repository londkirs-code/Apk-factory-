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
/** A read-only strip, inline for local work or above Settings for guided work. */
final class RamDisplay {
 final Home h;
 final boolean demo,guided;
 final long before;
 final int total;
 final Handler timer=new Handler(Looper.getMainLooper());
 WindowManager wm;
 boolean floating,disposed;
 String currentId,title="פינוי RAM",delta="";
 int last;
 long lastSample;
 Runnable timeout;
 static boolean enabled(Context c){return prefs(c).getBoolean("ramOverlay",true)&&ready(c);}
 static int percentDone(int finished,int total){return total<=0?0:Math.min(100,Math.max(0,Math.round(100f*finished/total)));}
 RamDisplay(Home owner,boolean demo,boolean guided,long before,int total){
  h=owner;this.demo=demo;this.guided=guided;this.before=before;this.total=total;
  makeBar();
  measure();
 }
 void attach(){
  if(guided||disposed||bar.getParent()!=null)return;
  bar.setKeepScreenOn(!on(h,"screenOffAllowed"));
  h.body.addView(bar,0,new LinearLayout.LayoutParams(-1,-2));
 }
 void update(int completed,String id,String name){
  if(disposed)return;
  last=Math.max(0,Math.min(total,completed));
  if(name!=null){
   title=name;
   if(!Objects.equals(currentId,id)){currentId=id;updateBarIcon();}
  }
  measure();refreshBar();
 }
 void measure(){
  if(disposed||on(h,"hideRam"))return;
  long at=SystemClock.elapsedRealtime();
  if(lastSample!=0&&last<total&&at-lastSample<650)return;
  lastSample=at;
  delta=h.ltr(Plans.delta(before,ram(h).availMem));refreshBar();
 }
 void togglePause(){
  if(disposed||demo||h.displayRun!=this)return;
  h.runPaused=!h.runPaused;
  if(h.stops!=null)h.stops.pause(h.runPaused);
  if(timeout!=null)timer.removeCallbacks(timeout);
  if(h.runPaused){
   timeout=()->{if(!disposed&&h.runPaused){if(h.stops!=null)h.stops.cancel();else h.cancelPlan();}};
   timer.postDelayed(timeout,90000);
  }
  refreshBar();
  Status.show(h,percent.getText()+" · "+barTitle.getText()+" · נותרו "+(total-last),last,total);
 }
 Guide owner;
 LinearLayout bar;
 TextView barTitle,barDetail,percent;
 ImageView barIcon;
 ProgressBar track;
 long retryAfter;
 int failures;
 boolean fallback;
 static boolean compatibility(Context c){return on(c,"ramCompat");}
 static int windowType(boolean enabled,boolean compat,boolean service,boolean ordinary,int sdk){
  if(!enabled)return 0;
  if(!compat&&service)return WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
  return ordinary?(sdk>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE):0;
 }
 static boolean ready(Context c){
  return compatibility(c)?Settings.canDrawOverlays(c):Guide.active!=null;
 }
 static String description(Context c){
  if(!prefs(c).getBoolean("ramOverlay",true))return "כבוי";
  if(compatibility(c))return Settings.canDrawOverlays(c)?"מצב תאימות · פעיל":"מצב תאימות · נדרשת הרשאת הצגה";
  return Guide.active!=null?"דרך שירות הנגישות":"יש להפעיל את שירות הנגישות";
 }
 static int statusFlags(boolean keep){
  return WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|
   (keep?WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON:0);
 }
 private void makeBar(){
  bar=h.box(false);bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  GradientDrawable paper=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff1055c5,0xff08235f});
  paper.setCornerRadius(h.dp(18));bar.setBackground(paper);h.pad(bar,14,7);
  LinearLayout row=h.box(true);h.add(bar,row,-2,0);
  barIcon=new ImageView(h);row.addView(barIcon,h.dp(36),h.dp(36));
  LinearLayout words=h.box(false);h.pad(words,10,0);h.share(row,words);
  barTitle=h.label("",16,Color.WHITE,true);barDetail=h.label("",12,0xffdcf6ff,false);
  for(TextView t:new TextView[]{barTitle,barDetail}){
   t.setSingleLine();t.setEllipsize(android.text.TextUtils.TruncateAt.END);h.add(words,t,-2,0);
  }
  percent=h.centered("",20,0xff74ffea,true);percent.setSingleLine();row.addView(percent);
  if(guided)bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  track=new ProgressBar(h,null,android.R.attr.progressBarStyleHorizontal);track.setMax(100);
  track.setProgressTintList(ColorStateList.valueOf(0xff53f3de));h.add(bar,track,7,2);
  updateBarIcon();refreshBar();
 }
 void updateBarIcon(){
  if(barIcon==null)return;
  if(currentId==null){barIcon.setTag(null);barIcon.setImageResource(R.drawable.logo);}
  else AppIndex.bind(barIcon,currentId);
  if(h.motion()&&!on(h,"stillRing")){barIcon.setAlpha(.55f);barIcon.animate().alpha(1).setDuration(145).start();}
 }
 void refreshBar(){
  if(bar==null)return;
  int pct=percentDone(last,total);
  barTitle.setText(demo?"בדיקת טורבו":h.runPaused?"הפינוי מושהה":title);percent.setText(pct+"%");

  String extra=on(h,"hideRam")?"":" · "+delta;
  barDetail.setText(demo?(owner==null?"מצב תאימות":"חלון נגישות"):"טורבו · נותרו "+Math.max(0,total-last)+extra);
  track.setProgress(pct,h.motion()&&!on(h,"stillRing"));
 }
 void recover(){
  if(disposed||demo)return;
  if(!enabled(h)){if(floating)hide();return;}
  if(floating&&bar!=null&&bar.isAttachedToWindow()&&(owner==null?Settings.canDrawOverlays(h):owner==Guide.active))return;
  if(fallback&&!Settings.canDrawOverlays(h))fallback=false;
  if(SystemClock.elapsedRealtime()<retryAfter)return;
  if(floating)hide();
  show();
 }
 void show(){
  if(!guided||floating||disposed||!enabled(h))return;

  Guide g=Guide.active;
  boolean ordinary=Settings.canDrawOverlays(h);
  int type=windowType(true,compatibility(h)||fallback,g!=null,ordinary,SDK_INT);
  if(type==0)return;
  owner=type==WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY?g:null;
  try{
   Context context=owner!=null?owner:h;
   wm=context.getSystemService(WindowManager.class);
   int flags=statusFlags(!on(h,"screenOffAllowed"));
   int width=Math.min(h.dp(520),h.getResources().getDisplayMetrics().widthPixels-h.dp(16));
   WindowManager.LayoutParams params=new WindowManager.LayoutParams(width,-2,type,flags,PixelFormat.TRANSLUCENT);
   if(owner==null&&SDK_INT>=31){
    float limit=context.getSystemService(android.hardware.input.InputManager.class).getMaximumObscuringOpacityForTouch();
    if(limit<=0){hide();return;}
    params.alpha=Math.min(.75f,limit*.95f);
   }
   params.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;params.y=h.dp(6);
   params.setTitle("טורבו · פינוי RAM");wm.addView(bar,params);
   floating=true;failures=0;retryAfter=0;
   if(owner!=null)owner.overlay=this;
   refreshBar();
  }catch(RuntimeException denied){
   boolean tryRegular=owner!=null&&ordinary&&!compatibility(h);
   hide();failures++;
   if(failures==1)Journal.log(h,"אבחון פינוי","תצוגה "+type+" · "+denied.getClass().getSimpleName(),0);
   if(tryRegular){fallback=true;show();return;}
   fallback=false;retryAfter=SystemClock.elapsedRealtime()+Math.min(5000,failures*1000);
   if(failures<=2)h.toast("התצוגה אינה זמינה כרגע");
  }
 }
 void hide(){
  if(owner!=null&&owner.overlay==this)owner.overlay=null;
  if(wm!=null&&bar!=null&&bar.getParent()!=null)try{wm.removeViewImmediate(bar);}catch(RuntimeException ignored){}
  owner=null;wm=null;floating=false;
 }
 void close(){timer.removeCallbacksAndMessages(null);hide();disposed=true;bar.setKeepScreenOn(false);if(bar.getParent()==h.body)h.body.removeView(bar);if(h.displayRun==this)h.displayRun=null;}
 void test(){
  show();if(!floating){close();return;}
  for(int i=0;i<5;i++){int step=i;timer.postDelayed(()->{update(step+1,h.getPackageName(),"טורבו");},i*1000L);}
  timer.postDelayed(this::close,5000);
 }
}
