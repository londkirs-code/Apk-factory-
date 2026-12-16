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
/** A temporary, branded progress surface. It never forwards touches to Settings. */
final class RamDisplay {
 final Home h;
 final boolean demo,guided;
 final long before;
 final int total;
 final FrameLayout root;
 final LinearLayout screen;
 final Ring ring;
 final ImageView icon;
 final TextView title,left,ramValue,delta,status;
 final Handler timer=new Handler(Looper.getMainLooper());
 WindowManager wm;
 boolean floating,disabled,disposed;
 String currentId;
 int last=-1;
 long lastSample,pausedSince;
 static boolean enabled(Context c){return prefs(c).getBoolean("ramOverlay",true)&&Settings.canDrawOverlays(c);}
 static int percentDone(int finished,int total){return total<=0?0:Math.min(100,Math.max(0,Math.round(100f*finished/total)));}
 RamDisplay(Home owner,boolean demo,boolean guided,long before,int total){
  h=owner;this.demo=demo;this.guided=guided;this.before=before;this.total=total;
  status=h.label(demo?"הדגמה בלבד":"בודק יישומים",12,h.muted,false);
  root=new FrameLayout(h);root.setBackgroundColor(h.bg);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setClickable(true);
  ScrollView sc=new ScrollView(h);sc.setFillViewport(true);root.addView(sc,-1,-1);
  screen=h.box(false);screen.setGravity(Gravity.TOP);sc.addView(screen,-1,-2);
  FrameLayout hero=new FrameLayout(h);
  int height=Math.max(193,Math.min(314,h.getResources().getConfiguration().screenHeightDp*49/100));
  ring=new Ring(h);hero.addView(ring,-1,-1);
  LinearLayout head=h.box(true);h.pad(head,16,1);
  ImageView logo=new ImageView(h);logo.setImageResource(R.drawable.logo);head.addView(logo,h.dp(26),h.dp(26));
  TextView label=h.label(demo?" בדיקת תצוגה":" טורבו · פינוי RAM",14,Color.WHITE,true);h.share(head,label);
  {
   TextView peek=h.centered(demo?"סיום בדיקה":"השהיה",13,0xffdaf4ff,true);h.pad(peek,5,2);
   h.click(peek,()->{
    if(demo){close();return;}
    boolean paused=!h.runPaused;h.runPaused=paused;
    if(h.stops!=null)h.stops.pause(paused);
    peek.setText(paused?"המשך":"השהיה");
    status.setText(paused?"הפינוי מושהה":"בטיפול כעת");
    if(paused)timer.postDelayed(()->{if(!disposed&&h.runPaused&&SystemClock.elapsedRealtime()-pausedSince>=90000){if(h.stops!=null)h.stops.cancel();else h.cancelPlan();}},90100);
    pausedSince=SystemClock.elapsedRealtime();
   });
   head.addView(peek,-2,h.dp(45));
  }
  hero.addView(head,-1,h.dp(46));h.add(screen,hero,height,0);
  LinearLayout sheet=h.box(false);sheet.setGravity(Gravity.CENTER_VERTICAL);h.pad(sheet,17,9);
  GradientDrawable paper=h.shape(h.bg,0);float z=h.dp(23);paper.setCornerRadii(new float[]{z,z,z,z,0,0,0,0});sheet.setBackground(paper);
  LinearLayout.LayoutParams fit=new LinearLayout.LayoutParams(-1,-2,1);fit.topMargin=-h.dp(16);screen.addView(sheet,fit);
  LinearLayout row=h.box(true);icon=new ImageView(h);row.addView(icon,h.dp(43),h.dp(43));
  LinearLayout text=h.box(false);h.pad(text,9,4);h.share(row,text);
  h.add(text,status,-2,0);
  title=h.label("טורבו",18,h.ink,true);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);h.add(text,title,-2,1);
  left=h.centered("",13,h.blue,true);left.setBackground(h.shape(h.soft,18));h.pad(left,9,6);row.addView(left,-2,-2);
  h.add(sheet,row,-2,4);
  LinearLayout values=h.box(true);values.setBackground(h.shape(h.soft,16));h.pad(values,10,12);
  ramValue=metric(values,"זיכרון RAM זמין");View line=new View(h);line.setBackgroundColor(h.dark?0xff385178:0xffd6e2fb);values.addView(line,h.dp(1),h.dp(39));
  delta=metric(values,"שינוי מתחילת הפינוי");h.add(sheet,values,-2,12);
  if(!on(h,"hideRam"))values.setVisibility(View.VISIBLE);else values.setVisibility(View.GONE);
  h.add(sheet,h.centered(demo?"בדיקת תצוגה בלבד · אף יישום לא ייעצר":guided?"טורבו פועלת בהגדרות באמצעות נגישות.\nהישארו במסך עד לסיום כדי שהפינוי לא ייפסק.":"כדי שהפינוי יושלם, הישארו במסך זה עד לסיום.",13,h.muted,false),-2,12);
  TextView stop=h.centered(demo?"סגירת הבדיקה":"◻  עצירת הפינוי",15,h.dark?0xffff96aa:0xffaf2443,true);
  h.click(stop,()->{if(demo){close();return;}if(h.stops!=null)h.stops.cancel();else h.cancelPlan();});h.add(sheet,stop,48,4);
  if(!on(h,"screenOffAllowed"))root.setKeepScreenOn(true);
  icon.setImageResource(R.drawable.logo);update(0,null,null);
 }
 TextView metric(LinearLayout box,String label){
  LinearLayout cell=h.box(false);h.pad(cell,5,0);h.share(box,cell);h.add(cell,h.label(label,12,h.muted,false),-2,0);
  TextView amount=h.label("",21,h.ink,true);amount.setSingleLine();if(SDK_INT>=26)amount.setAutoSizeTextTypeUniformWithConfiguration(13,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  h.add(cell,amount,34,2);return amount;
 }
 void attach(){
  h.getWindow().setStatusBarColor(0xff081e56);
  h.getWindow().getDecorView().setSystemUiVisibility(0);
  h.page.setPadding(0,0,0,0);h.page.setGravity(Gravity.TOP);
  h.page.addView(root,new LinearLayout.LayoutParams(-1,-2,1));
 }
 void update(int completed,String id,String name){
  if(disposed)return;
  int n=Math.max(0,Math.min(total,completed));ring.setProgress(n,total);
  left.setText("נותרו "+(total-n));
  if(name!=null&&(n!=last||!Objects.equals(currentId,id))){
   currentId=id;
   title.setText(name);
   if(id!=null)AppIndex.bind(icon,id);
   if(!demo&&!h.runPaused)status.setText(n==total?"מדידה אחרונה":"בטיפול כעת");
   if(h.motion()&&!on(h,"stillRing")){icon.setScaleX(.76f);icon.setScaleY(.76f);icon.animate().scaleX(1).scaleY(1).setDuration(170).start();h.enter(title);}
  }
  last=n;measure();
 }
 void measure(){
  if(disposed||on(h,"hideRam"))return;
  long at=SystemClock.elapsedRealtime();if(lastSample!=0&&last<total&&at-lastSample<650)return;lastSample=at;
  long current=ram(h).availMem;ramValue.setText(h.size(current));delta.setText(h.ltr(Plans.delta(before,current)));delta.setTextColor(current>=before?h.green:h.muted);
 }
 long retryAfter;
 void recover(){
  if(disposed||demo)return;
  if(!enabled(h)){if(floating)hide();return;}
  if(floating&&root.isAttachedToWindow())return;
  if(SystemClock.elapsedRealtime()<retryAfter)return;
  if(floating)hide();
  disabled=false;show();
 }
 void show(){
  if(floating||disposed||disabled||!enabled(h))return;
  try{
   wm=h.getSystemService(WindowManager.class);
   int flags=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
   if(!on(h,"screenOffAllowed"))flags|=WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
   WindowManager.LayoutParams params=new WindowManager.LayoutParams(-1,-1,SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,flags,PixelFormat.OPAQUE);
   params.setTitle("טורבו · פינוי RAM");wm.addView(root,params);floating=true;
  }catch(RuntimeException denied){disabled=true;hide();if(retryAfter==0)h.toast("הפינוי ממשיך בלי מסך צף");retryAfter=SystemClock.elapsedRealtime()+4000;}
 }
 void hide(){
  if(wm!=null&&root.getParent()!=null)try{wm.removeViewImmediate(root);}catch(RuntimeException ignored){}
  floating=false;
 }
 void close(){timer.removeCallbacksAndMessages(null);hide();disposed=true;root.setKeepScreenOn(false);if(h.displayRun==this)h.displayRun=null;}
 void test(){
  show();if(!floating){close();return;}
  for(int i=0;i<5;i++){int step=i;timer.postDelayed(()->{update(step,h.getPackageName(),"טורבו");left.setText("נותרו "+(5-step)+" שנ׳");},i*1000L);}
  timer.postDelayed(this::close,5000);
 }
 static final class Ring extends View{
  final Paint p=new Paint(3);final RectF arc=new RectF();final Home h;
  final boolean moving;float target,progress;int finished,total;
  Shader sky,track;long birth=SystemClock.elapsedRealtime();
  Ring(Home h){super(h);this.h=h;moving=h.motion()&&!on(h,"stillRing");setBackgroundColor(0xff081e56);}
  protected void onSizeChanged(int w,int height,int oldW,int oldH){
   sky=new RadialGradient(w*.5f,height*.55f,Math.max(1,w*.73f),new int[]{0xff0c62cf,0xff123a9f,0xff081e56},null,Shader.TileMode.CLAMP);
   track=new LinearGradient(-76,72,85,-76,new int[]{0xff389cff,0xff28ebff,0xff76ffe0},null,Shader.TileMode.CLAMP);
  }
  void setProgress(int n,int max){
   finished=n;total=max;target=max==0?0:n/(float)max;
   setContentDescription(percentDone(n,max)+"% · טופלו "+n+" מתוך "+max);invalidate();
  }
  void paint(int col,float width){p.setShader(null);p.setColor(col);p.setStyle(width==0?Paint.Style.FILL:Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);}
  protected void onDraw(Canvas c){
   if(sky==null)return;
   float t=moving?(SystemClock.elapsedRealtime()-birth)*.001f:0;
   float w=getWidth(),height=getHeight();p.setShader(sky);p.setStyle(Paint.Style.FILL);p.setAlpha(255);c.drawRect(0,0,w,height,p);
   c.save();c.translate(w*.5f,(height+h.dp(28))*.5f);float scale=Math.min(w/240,(height-h.dp(61))/187f);c.scale(scale,scale);
   for(int i=0;i<5;i++){c.save();c.rotate(-13+i*1.6f+2*(float)Math.sin(t+i*.3));paint(0x3058deff,.85f);arc.set(-300,-35-7*i,300,35+7*i);c.drawOval(arc,p);c.restore();}
   for(int i=0;i<30;i++){paint(0xffaafcff,0);p.setAlpha((int)(122+93*Math.sin(t*2+i)));c.drawCircle((i*137+t*(5+i%5*4))%450-225,i*39%178-89,.6f+i%3*.33f,p);}
   paint(0xff0b318a,0);c.drawCircle(0,0,82,p);
   for(int i=0;i<60;i++){paint(0x66d7fbff,1);c.drawLine(0,-92,0,i%5==0?-87:-90,p);c.rotate(6);}
   paint(0x42ffffff,6);c.drawCircle(0,0,82,p);
   progress=moving&&Math.abs(target-progress)>.002?progress+(target-progress)*.22f:target;
   arc.set(-82,-82,82,82);paint(Color.WHITE,6);p.setShader(track);c.drawArc(arc,-90,progress*360,false,p);
   float x=82*(float)Math.sin(2*Math.PI*progress),y=-82*(float)Math.cos(2*Math.PI*progress);
   paint(0x4473faff,0);c.drawCircle(x,y,11,p);paint(-1,0);c.drawCircle(x,y,4.6f,p);
   p.setTextAlign(Paint.Align.CENTER);p.setFakeBoldText(true);p.setTextSize(35);c.drawText(percentDone(finished,total)+"%",0,5,p);
   p.setFakeBoldText(false);p.setTextSize(13);p.setColor(0xffd4ebff);c.drawText("טופלו "+finished+" מתוך "+total,0,28,p);
   c.restore();if(moving&&isShown()&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(32);
  }
 }
}
