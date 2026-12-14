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
import static il.co.londkirs.turbo.Fileset.*;
import java.util.function.*;
public class Home extends Activity {
 SharedPreferences p;LinearLayout page,nav,body;ScrollView scroll;int bg,card,ink,muted,blue,soft,tab,step=-1;boolean dark;
 ExecutorService pool=Executors.newSingleThreadExecutor();Future<?> work;int epoch;Fileset scan;boolean started,away;Runnable back;
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 int col(String s){return Color.parseColor("#"+s);}
 GradientDrawable shape(int color,int r){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));return d;}
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 LinearLayout box(boolean row){LinearLayout l=new LinearLayout(this);l.setOrientation(row?0:1);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void add(LinearLayout l,View v,int h,int margin){LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(-1,h<0?h:dp(h));a.topMargin=dp(margin);l.addView(v,a);}
 void share(LinearLayout l,View v){LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,-2,1);a.setMargins(dp(2),0,dp(2),0);l.addView(v,a);}
 TextView label(String s,int sp,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextColor(color);v.setTextSize(sp*num(this,"font",100)/100f);v.setTypeface(Typeface.create("sans-serif",bold?1:0));v.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);v.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);v.setLineSpacing(dp(2),1);return v;}
 void click(View v,Runnable r){v.setFocusable(true);v.setOnClickListener(q->r.run());v.setForeground(new RippleDrawable(ColorStateList.valueOf(0x334c90ff),null,shape(Color.WHITE,18)));v.setOnFocusChangeListener((q,f)->q.setAlpha(f?.72f:1));}
 TextView btn(String s,boolean primary,Runnable r){TextView v=label(s,16,primary?Color.WHITE:blue,true);v.setGravity(17);v.setMinHeight(dp(50));pad(v,10,11);v.setBackground(shape(primary?col("285DE4"):soft,17));click(v,r);return v;}
 void button(String s,Runnable r){add(page,btn(s,true,r),-2,12);}
 void small(String s,Runnable r){add(page,btn(s,false,r),-2,10);}
 void note(String s){TextView t=label(s,14,muted,false);pad(t,5,6);add(page,t,-2,5);}
 void section(String s){add(page,label(s,19,ink,true),-2,22);}
 LinearLayout panel(){LinearLayout l=box(false);pad(l,16,14);l.setBackground(shape(card,22));add(page,l,-2,10);return l;}
 LinearLayout row(String a,String b,Runnable r){LinearLayout l=panel();l.setOrientation(0);LinearLayout t=box(false);share(l,t);add(t,label(a,16,ink,true),-2,0);if(!b.isEmpty())add(t,label(b,13,muted,false),-2,4);if(r!=null){l.addView(label("  ‹",24,blue,true));click(l,r);}return l;}
 Switch toggle(String title,String detail,String key){LinearLayout l=row(title,detail,null);Switch s=new Switch(this);s.setContentDescription(title);s.setChecked(on(this,key));s.setOnCheckedChangeListener((v,b)->{set(this,key,b);if(key.equals("watch")||key.equals("float"))monitor();});l.addView(s);click(l,s::toggle);return s;}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 AlertDialog.Builder dialog(String s){AlertDialog.Builder b=new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);return b.setTitle(s);}
 void confirm(String a,String b,Runnable r){dialog(a).setMessage(b).setNegativeButton("ביטול",null).setPositiveButton("המשך",(d,i)->r.run()).show();}
 void choose(String title,String[] options,IntConsumer run){dialog(title).setItems(options,(d,i)->run.accept(i)).show();}
 void go(Intent i){try{startActivity(i);}catch(Exception ex){toast("הפעולה אינה זמינה במכשיר הזה");}}
 void settings(String action,boolean pkg){Intent i=new Intent(action);if(pkg)i.setData(Uri.parse("package:"+getPackageName()));go(i);}
 void theme(){
  dark=num(this,"theme",0)==2||num(this,"theme",0)==0&&(getResources().getConfiguration().uiMode&48)==32;
  bg=col(dark?"0C1324":"F1F5FC");card=col(dark?"17233B":"FFFFFF");ink=col(dark?"F1F6FF":"122447");muted=col(dark?"AFBED8":"506483");soft=col(dark?"223860":"E1EBFF");blue=col(dark?"86BDFF":"2157CE");
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(card);getWindow().getDecorView().setSystemUiVisibility(dark?0:8192|(SDK_INT>=26?16:0));
  body=box(false);body.setBackgroundColor(bg);body.setLayoutDirection(1);scroll=new ScrollView(this);scroll.setFillViewport(true);body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));nav=box(true);nav.setBackgroundColor(card);pad(nav,4,8);add(body,nav,-2,0);setContentView(body);
 }
 String[] tabs={"ראשי","ניקוי","יישומים","נתונים","הגדרות"};
 class Icon extends View {
  int n,color;
  Icon(int i,int c){super(Home.this);n=i;color=c;}
  protected void onDraw(Canvas c){
   c.scale(getWidth()/24f,getHeight()/24f);Paint a=new Paint(3);a.setStyle(Paint.Style.STROKE);a.setStrokeWidth(1.9f);a.setStrokeCap(Paint.Cap.ROUND);a.setStrokeJoin(Paint.Join.ROUND);a.setColor(color);
   if(n==0){Path path=new Path();path.moveTo(3,10);for(int[] v:new int[][]{{12,3},{21,10},{21,21},{15,21},{15,14},{9,14},{9,21},{3,21}})path.lineTo(v[0],v[1]);path.close();c.drawPath(path,a);}
   if(n==1){c.drawLine(13,11,20,3,a);Path t=new Path();t.moveTo(3,18);t.lineTo(10,9);t.lineTo(16,14);t.lineTo(13,21);t.lineTo(3,18);c.drawPath(t,a);c.drawLine(9,16,7,19,a);}
   if(n==2)for(int x:new int[]{3,14})for(int y:new int[]{3,14})c.drawRoundRect(x,y,x+7,y+7,2,2,a);
   if(n==3)for(int x:new int[]{5,12,19})c.drawLine(x,20,x,x==5?12:x==12?4:8,a);
   if(n==4){c.drawCircle(12,12,7,a);c.drawCircle(12,12,2.5f,a);for(int i=0;i<8;i++){c.rotate(45,12,12);c.drawLine(12,2,12,5,a);}}
  }
 }
 void start(String title,Runnable up){
  epoch++;if(work!=null)work.cancel(true);back=up;scroll.removeAllViews();page=box(false);page.setGravity(Gravity.TOP);page.setPadding(dp(17),dp(14),dp(17),dp(32));scroll.addView(page);scroll.scrollTo(0,0);
  nav.removeAllViews();nav.setVisibility(step>=0?8:0);
  for(int i=0;i<5;i++){int j=i,co=tab==i?blue:muted;LinearLayout l=box(false);l.setGravity(17);pad(l,0,5);if(tab==i)l.setBackground(shape(soft,18));l.addView(new Icon(i,co),dp(22),dp(22));l.addView(label(tabs[i],11,co,tab==i));click(l,()->open(j));share(nav,l);}
  LinearLayout h=box(true);if(up!=null)h.addView(btn("→",false,up));share(h,label(" "+title,26,ink,true));if(up==null){ImageView v=new ImageView(this);v.setImageResource(R.drawable.logo);h.addView(v,dp(38),dp(38));}add(page,h,-2,0);
 }
 <T> void async(String msg,Callable<T> fn,Consumer<T> ok){
  ProgressBar bar=new ProgressBar(this);add(page,bar,40,16);note(msg);View t=page.getChildAt(page.getChildCount()-1);int id=epoch;
  work=pool.submit(()->{try{T result=fn.call();runOnUiThread(()->{if(id==epoch){page.removeView(t);page.removeView(bar);ok.accept(result);}});}catch(Exception ex){runOnUiThread(()->{if(id==epoch){bar.setVisibility(8);((TextView)t).setText("הפעולה הופסקה · "+ex.getClass().getSimpleName());}});}});
 }
 protected void onCreate(Bundle b){super.onCreate(b);p=prefs(this);theme();bind(this);pool.execute(()->expire(this));if(!on(this,"ready"))intro(0);else dispatch(getIntent());}
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(step<0)dispatch(i);}
 void dispatch(Intent i){String s=i.getAction();if("scan".equals(s)){tab=1;scanNow();}else if("boost".equals(s))quick();else open(0);}
 protected void onPause(){super.onPause();away=true;}
 protected void onResume(){super.onResume();bind(this);if(away){if(step==3)intro(3);else if(permissionPage)permissions();else if(removing)removeNext();else if(tab==0&&back==null&&step<0)open(0);}away=false;}
 protected void onDestroy(){epoch++;pool.shutdownNow();super.onDestroy();}
 public void onBackPressed(){if(back!=null)back.run();else if(tab!=0)open(0);else super.onBackPressed();}
 public boolean onKeyDown(int k,KeyEvent e){if(k==9||k==15||k==10||k==13){int dir=k==9?33:k==15?130:k==10?66:17;View v=getCurrentFocus(),n=v==null?page.focusSearch(dir):v.focusSearch(dir);if(n!=null)n.requestFocus();else scroll.arrowScroll(dir);return true;}return super.onKeyDown(k,e);}
 boolean permissionPage,removing;
 void open(int i){permissionPage=false;step=-1;tab=i;switch(i){case 0:main();break;case 1:clean();break;case 2:apps();break;case 3:stats();break;case 4:options();}}
 class Gauge extends View {
  int percent;Gauge(int n){super(Home.this);percent=n;}
  protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),r=Math.min(w*.43f,h*.44f);c.translate(w/2,h*.51f);
   Paint a=new Paint(3);a.setStrokeCap(Paint.Cap.ROUND);a.setStyle(Paint.Style.STROKE);a.setStrokeWidth(dp(9));a.setColor(0x335daaff);c.drawArc(-r,-r,r,r,135,270,false,a);
   a.setShader(new LinearGradient(-r,0,r,0,0xff22ebd0,0xff7894ff,Shader.TileMode.CLAMP));c.drawArc(-r,-r,r,r,135,2.7f*percent,false,a);a.setShader(null);
   for(int i=0;i<=30;i++){double theta=Math.toRadians(135+i*9);float x=(float)Math.cos(theta),y=(float)Math.sin(theta);a.setColor(i*100<=percent*30?0xff8debe8:0x446aaaff);a.setStrokeWidth(dp(1.5f));c.drawLine(x*r*.85f,y*r*.85f,x*r*.8f,y*r*.8f,a);}
   a.setStyle(Paint.Style.FILL);a.setTextAlign(Paint.Align.CENTER);a.setColor(-1);a.setFakeBoldText(true);a.setTextSize(r*.39f);c.drawText("בוסט",0,r*.08f,a);a.setFakeBoldText(false);a.setTextSize(r*.16f);a.setColor(0xffbdd6fc);c.drawText(percent+"% RAM",0,r*.38f,a);
   Drawable d=getDrawable(R.drawable.bolt);int z=(int)(r*.15);d.setBounds(-z,-4*z,z,-2*z);d.draw(c);
  }
 }
 LinearLayout hero(){LinearLayout l=panel();l.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{col("122849"),col("183B80"),col("353374")}){{setCornerRadius(dp(28));}});return l;}
 void main(){
  start("טורבו",null);ActivityManager.MemoryInfo m=ram(this);Intent b=battery(this);File f=root();int pct=percent(m.availMem,m.totalMem);
  LinearLayout l=hero();Gauge g=new Gauge(pct);g.setContentDescription("הפעלת בוסט · "+pct+" אחוז זיכרון בשימוש");add(l,g,on(this,"lite")?145:207,0);click(g,()->{g.animate().scaleX(.94f).scaleY(.94f).setDuration(110).withEndAction(this::quick).start();});
  TextView status=label(m.lowMemory?"עומס זיכרון · כדאי לבדוק":size(m.availMem)+" פנויים מתוך "+size(m.totalMem),15,-1,true);status.setGravity(17);add(l,status,-2,0);
  LinearLayout tiles=box(true);add(page,tiles,-2,12);
  String[] values={pct+"%",percent(f.getUsableSpace(),f.getTotalSpace())+"%",level(b)+"%",heat(b)};
  for(int i=0;i<4;i++){LinearLayout a=box(false);a.setGravity(17);a.setBackground(shape(card,17));pad(a,0,11);a.addView(label(values[i],16,blue,true));a.addView(label(new String[]{"זיכרון","אחסון","סוללה","חום"}[i],12,muted,false));int j=i;click(a,()->open(j==1?1:3));share(tiles,a);}
  section("מומלץ עכשיו");row("למה המכשיר איטי?","אבחון עומס, חום ומקום פנוי",this::diagnose);
  row("סריקה חכמה",size(f.getUsableSpace())+" פנויים באחסון",()->{tab=1;scanNow();});
  row("אפשרויות בוסט",authorized()?"הרשאת Shizuku פעילה":"בחירת אפליקציות ורמת פעולה",this::modes);
  if(p.contains("result"))row("פעולה אחרונה",p.getString("result",""),null);
  note("נמחקו לצמיתות דרך טורבו · "+size(p.getLong("deleted",0)));
 }
 void quick(){int mode=num(this,"mode",0);if(mode>0){runBoost(mode);return;}
  start("בוסט עדין",()->open(0));async("בודק את מצב הזיכרון…",()->boost(this,selected(this),false),r->{row("מדידה בפועל",r,null);note(SDK_INT>=34?"בגרסה זו אנדרואיד מנהל את הזיכרון. עצירה של יישומים אחרים דורשת מצב מתקדם.":"בקשת פינוי אינה מבטיחה שהתהליך נסגר. בחר יישומים מראש במסך היישומים.");recommend();button("אפשרויות בוסט",this::modes);});}
 void modes(){start("עוצמת הבוסט",()->open(0));note("עצירה כפויה עלולה להפסיק התראות, הורדות ותזכורות עד לפתיחה מחדש.");String[] labels={"עדין","חזק","אגרסיבי"};
  for(int i=0;i<3;i++){int n=i;row((num(this,"mode",0)==i?"✓  ":"")+labels[i],new String[]{"בדיקה ובקשת פינוי ליישומים שסומנו עד Android 13","עצירה כפויה של יישומים שסומנו","כל יישומי המשתמש שאינם מוגנים"}[i],()->{p.edit().putInt("mode",n).apply();modes();});}
  button("הפעלת בוסט",this::quick);small("בחירה והגנה על יישומים",()->open(2));small("ניהול הרשאות",this::permissions);
  if(Guide.active!=null)small("סגירת כל הכרטיסים האחרונים",()->confirm("סגירת כל הכרטיסים?","המערכת עשויה להסיר גם כרטיסים של יישומים מוגנים. הפעולה אינה עצירה כפויה. אם כפתור הסגירה אינו גלוי, אפשר להשלים את הפעולה ידנית.",()->{if(Guide.active!=null)Guide.active.clearRecentCards();}));
 }
 void runBoost(int mode){
  bind(this);if(!authorized()||shell==null){confirm("נדרש חיבור ל־Shizuku",authorized()?"השירות מתחבר. נסה שוב בעוד כמה שניות.":"הפעל את Shizuku ואשר גישה לטורבו במסך ההרשאות.",this::permissions);return;}
  List<String> a=new ArrayList<>();if(mode==1)a.addAll(selected(this));else for(ApplicationInfo ai:getPackageManager().getInstalledApplications(0))a.add(ai.packageName);
  a.removeIf(x->locked(this,x));if(a.isEmpty()){toast("אין יישומים מתאימים לעצירה");open(2);return;}
  confirm("עצירה כפויה של "+a.size()+" יישומים","התראות ופעילות רקע עלולות להיפסק עד לפתיחה מחדש.\n"+android.text.TextUtils.join("\n",a),()->{start("בוסט מתקדם",()->open(0));async("שולח פקודות עצירה…",()->boost(this,a,true),r->{row("סיכום",r,null);button("סיום",()->open(0));});});
 }
 void intro(int i){
  step=i;start("טורבו    ·    "+(i+1)+" / 4",i==0?null:()->intro(i-1));
  LinearLayout dots=box(true);add(page,dots,6,18);for(int j=0;j<4;j++){TextView t=label("",1,0,false);t.setBackground(shape(j<=i?blue:soft,5));share(dots,t);}
  if(i==3){section("אתה בוחר מה להפעיל");note("כל הרשאה נפרדת. אפשר לדלג ולחזור דרך ההגדרות.");button("כניסה לטורבו",this::ready);permRows();small("סיום",this::ready);return;}
  LinearLayout h=hero();add(h,new Artwork(this,i),156,14);
  TextView big=label(new String[]{"נעים להכיר","מקום למה שחשוב","שליטה בידיים שלך"}[i],25,-1,true);big.setGravity(17);add(h,big,-2,20);
  TextView desc=label(new String[]{"בדיקה מהירה של הזיכרון, האחסון והסוללה, במקום אחד.","אפשר למצוא קבצים כבדים וכפולים ולבדוק כל עותק לפני מחיקה.","אפשר לבחור מי ייסגר ומי ימשיך לקבל הודעות."}[i],16,0xffdbeaff,false);desc.setGravity(17);pad(desc,8,15);add(h,desc,-2,0);
  row(new String[]{"בלי חשבון ובלי אינטרנט","קודם בודקים, אחר כך מפנים","התחלה בטוחה"}[i],new String[]{"הנתונים נשמרים במכשיר. הקשה על המד מפעילה את מצב הבוסט שבחרת.","הקבצים בסל עדיין תופסים מקום. ריקון הסל או הסרת טורבו ימחקו אותם לצמיתות.","הבוסט העדין נבחר מראש. עצירה כפויה דורשת הרשאה נוספת ועלולה לעצור גם תזכורות."}[i],null);
  button(i==2?"מעבר להרשאות":"המשך",()->intro(i+1));small("דילוג להרשאות",()->intro(3));
 }
 void ready(){set(this,"ready",true);open(0);}
 void permissions(){step=-1;permissionPage=true;start("הרשאות",()->open(4));permRows();}
 void perm(String a,String b,boolean ok,Runnable r){row((ok?"✓  ":"○  ")+a,b,r);}
 void permRows(){
  perm("גישה לקבצים","סריקת האחסון המשותף והעברה לסל פרטי",storage(this),()->{if(SDK_INT>=30)settings(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,true);else requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE","android.permission.WRITE_EXTERNAL_STORAGE"},1);});
  perm("נתוני שימוש","זמן פתיחה אחרון ונפח יישומים",usage(this),()->settings(Settings.ACTION_USAGE_ACCESS_SETTINGS,false));
  perm("התראות","התראות חום, סוללה ופעילות רקע",getSystemService(NotificationManager.class).areNotificationsEnabled(),()->{if(SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);else settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true);});
  perm("הצגה מעל יישומים","כפתור צף אופציונלי בזמן ניטור",Settings.canDrawOverlays(this),()->settings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,true));
  if(SDK_INT>=26)perm("התקנת עדכונים","פתיחת קובצי התקנה שבחרת באישור המערכת",getPackageManager().canRequestPackageInstalls(),()->settings(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,true));
  section("כלים מתקדמים · לבחירתך");
  perm("שירות נגישות","לבקשתך בלבד, השירות מאתר ולוחץ על סגירת הכול במסך האחרונים או ממקד את כפתור העצירה בהגדרות. תוכן המסך אינו נשמר.",Guide.active!=null,()->settings(Settings.ACTION_ACCESSIBILITY_SETTINGS,false));
  perm("Shizuku","נדרשת אפליקציית Shizuku פעילה בנפרד. מעניקה גישת Shell לעצירה כפויה ולניקוי מטמון במכשירים תומכים.",authorized(),()->{try{if(!rikka.shizuku.Shizuku.pingBinder()){Intent a=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");if(a!=null)go(a);else toast("יש להתקין ולהפעיל את Shizuku בנפרד");}else if(!authorized())rikka.shizuku.Shizuku.requestPermission(42);else bind(this);}catch(Throwable t){toast("השירות אינו זמין");}});
  perm("פעילות ברקע","לניטור רציף בלבד. החרגה עלולה להגדיל את צריכת הסוללה.",getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),()->settings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,false));
  small("רענון מצב",()->{bind(this);if(step==3)intro(3);else permissions();});
 }
 public void onRequestPermissionsResult(int r,String[] s,int[] a){super.onRequestPermissionsResult(r,s,a);if(step==3)intro(3);else permissions();}
 void options(){start("הגדרות",null);row("מדריך הפעלה","צפייה חוזרת בארבעת מסכי הפתיחה",()->intro(0));row("הרשאות וגישה מיוחדת","בדיקת מצב והפעלה",this::permissions);
  row("פרופילים","ביצועים, חיסכון, לילה, ניקיון והתאמה אישית",this::profiles);row("אוטומציות והתראות","תנאים, ספים ופעולות",this::automate);
  section("תצוגה");row("ערכת נושא",new String[]{"לפי המכשיר","בהיר","כהה"}[num(this,"theme",0)],()->choose("תצוגה",new String[]{"לפי המכשיר","בהיר","כהה"},i->{p.edit().putInt("theme",i).apply();theme();open(4);}));
  range("גודל טקסט","font",100,new int[]{80,90,100,110,120,130},this::options);toggle("תצוגה קלה","מד קומפקטי למכשירים קטנים","lite");
  note("מקשי 2 ו־8 לניווט אנכי, 4 ו־6 לניווט אופקי, ומקש אישור לבחירה.");
  section("קבצים");row("מועדפים ותיקיות מוגנות","ניהול ההגנות ותיקיית העותק המועדף",this::protectedFiles);
  range("ריקון אוטומטי אחרי ימים · 0 כבוי","expiry",0,new int[]{0,7,14,30},this::options);
  note("ריקון הסל מוחק לצמיתות בפתיחה הבאה או בזמן ניטור.\nטורבו 1.0  ·  נתונים מקומיים בלבד");
 }
 void range(String name,String k,int def,int[] a,Runnable r){row(name,String.valueOf(num(this,k,def)),()->choose(name,Arrays.stream(a).mapToObj(String::valueOf).toArray(String[]::new),i->{p.edit().putInt(k,a[i]).apply();r.run();}));}
 void profiles(){start("פרופילים",this::options);
  row("ביצועים","בחירת יישומים לבוסט חזק",()->{p.edit().putInt("mode",1).apply();open(2);});
  row("חיסכון","פתיחת הגדרות חיסכון בסוללה",()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS,false));
  row("לילה","הפעלת בדיקה שקטה בטעינה בלילה",()->{set(this,"night",true);automate();});
  row("ניקיון","סריקת האחסון עכשיו",()->{tab=1;scanNow();});
  row("מכשיר חלש","מד קטן והפסקת ניטור רקע",()->{set(this,"lite",true);set(this,"watch",false);monitor();open(0);});
  row("מותאם אישית","הגדרת תנאים ופעולות",this::automate);
 }
 void monitor(){Intent i=new Intent(this,Monitor.class);if(!on(this,"watch"))stopService(i);else try{androidx.core.content.ContextCompat.startForegroundService(this,i);}catch(Exception e){toast("לא ניתן להתחיל ניטור");}}
 void automate(){
  start("אוטומציות",this::options);toggle("ניטור ברקע","שירות פעיל עם התראה קבועה. כיבוי מפסיק את כל הכללים.","watch");toggle("כפתור צף","דורש ניטור והרשאת הצגה מעל יישומים","float");
  note("הכללים נבדקים מדי דקה בזמן ניטור, בכפוף למגבלות המערכת. פעולה מתבצעת בכניסה לתנאי בלבד.");
  for(int i=0;i<Monitor.keys.length;i++){String k=Monitor.keys[i];String name=Monitor.labels[i];toggle(name,"הפעלה לפי תנאי",k);row("פעולה · "+name,Monitor.actions[num(this,k+"Act",k.equals("night")?3:0)],()->choose(name,Monitor.actions,j->{p.edit().putInt(k+"Act",j).apply();automate();}));}
  section("ספים");range("מסך כבוי בדקות","offM",10,new int[]{1,5,10,20,30,60},this::automate);range("סוללה נמוכה באחוזים","lowB",20,new int[]{10,15,20,25,30},this::automate);
  range("יעד טעינה באחוזים","target",80,new int[]{70,80,85,90,95,100},this::automate);range("טמפרטורת הסוללה במעלות","temp",42,new int[]{35,38,40,42,45,48},this::automate);
  range("אחסון פנוי ב־GB","free",2,new int[]{1,2,3,5,10},this::automate);range("זיכרון פנוי באחוזים","ram",10,new int[]{5,10,15,20,25},this::automate);
  int time=num(this,"time",600);row("שעת בדיקה",String.format(Locale.US,"%02d:%02d",time/60,time%60),()->new TimePickerDialog(this,(v,h,m)->{p.edit().putInt("time",h*60+m).apply();automate();},time/60,time%60,true).show());
  note("פעולה חזקה עוצרת רק יישומים שסומנו, ועלולה לשבש התראות. אין מחיקה אוטומטית מחוץ לסל.");
 }
 void diagnose(){start("אבחון המכשיר",()->open(0));recommend();row("יישומים שהותקנו לאחרונה","מיון לפי תאריך התקנה",()->{sort=3;open(2);});row("שינוי בנפח הקבצים","השוואה לסריקה קודמת",()->{tab=1;scanNow();});}
 void recommend(){ActivityManager.MemoryInfo m=ram(this);File f=root();Intent b=battery(this);
  row(m.lowMemory||m.availMem<m.totalMem/10?"זיכרון זמין נמוך":"זיכרון זמין",size(m.availMem)+" · סף המערכת "+size(m.threshold),this::modes);
  row(f.getUsableSpace()<2L*1073741824?"מעט מקום פנוי":"אחסון",size(f.getUsableSpace())+" פנויים",()->open(1));
  row(b.getIntExtra("temperature",0)>=420?"הסוללה חמה · כדאי להפחית עומס":"טמפרטורת סוללה",heat(b),()->open(3));
  row("חיסכון בסוללה",getSystemService(PowerManager.class).isPowerSaveMode()?"פעיל · עשוי להגביל ביצועים":"כבוי",()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS,false));
  if(SDK_INT>=29)note("מצב עומס תרמי של המערכת · "+getSystemService(PowerManager.class).getCurrentThermalStatus()+" מתוך 6");
 }
 void stats(){
  start("נתוני המכשיר",null);Intent b=battery(this);int u=getSystemService(BatteryManager.class).getIntProperty(2);
  row("סוללה · "+level(b)+"%   "+heat(b),"מתח "+b.getIntExtra("voltage",0)+" mV    ·    זרם "+(u==Integer.MIN_VALUE||u==0?"לא זמין":u/1000+" mA")+"\n"+(b.getIntExtra("plugged",0)>0?"מחובר לחשמל":"ללא חיבור לחשמל"),null);
  row("היסטוריית סוללה","הדגימות נשמרות בעת ניטור בלבד",this::automate);
  for(int d=0;d<7;d++){String line=p.getString("day"+Monitor.day(d),"");if(!line.isEmpty())row(d==0?"היום":Monitor.day(d),line,null);}
  note(p.getString("rate","טרם נאספו מספיק דגימות"));row("בדיקת ביצועים",Build.MODEL+" · Android "+Build.VERSION.RELEASE,this::diagnose);
  row("השוואת סריקות",date(p.getLong("last",0)),()->open(1));note("מקום שנמחק דרך הסל · "+size(p.getLong("deleted",0)));
 }
 void clean(){
  if(!storage(this))scan=null;
  start("ניקוי אחסון",null);button(storage(this)?"סריקה חדשה":"מתן גישה לקבצים",()->{if(storage(this))scanNow();else permissions();});
  row("סל המחזור","שחזור ומחיקה לצמיתות",this::trash);row("הגנה על קבצים","מועדפים ותיקיות מוגנות",this::protectedFiles);
  if(scan==null){note("הסריקה תכלול קבצים גלויים באחסון המשותף הראשי. תיקיות פרטיות, מוסתרות וכרטיסים חיצוניים אינם נכללים.");return;}
  note(scan.all.size()+" פריטים · "+date(p.getLong("last",0))+" · "+scan.skipped+" תיקיות לא נגישות");
  row("מפת אחסון","חלוקה לפי תיקיות וגודל",()->map(root()));row("מה השתנה?",scan.prev==0?"זו הסריקה הראשונה":"מאז "+date(scan.prev),this::changes);
  row("קבצים כפולים","השוואת תוכן מלאה ובחירת העותקים",()->dups(false));row("תמונות דומות","השוואה חזותית באותה דקת שינוי",()->dups(true));
  filter("קבצים מעל 100 MB",e->e.bytes>=104857600L);
  filter("הורדות בנות יותר מ־30 יום",e->e.f.getPath().contains("/Download/")&&now()-e.time>2592000000L);
  section("לפי סוג");
  for(int i=0;i<12;i++){int j=i;if(scan.counts[i]>0)filter(names[i],e->e.kind==j);}
 }
 void scanNow(){if(!storage(this)){permissions();return;}start("סריקת אחסון",this::clean);async("ממיין קבצים ותיקיות…",()->Fileset.scan(this),x->{scan=x;clean();});}
 long sum(Collection<Entry> list){long b=0;for(Entry e:list)b+=e.bytes;return b;}
 void filter(String title,Predicate<Entry> fn){List<Entry> a=new ArrayList<>();for(Entry e:scan.all)if(fn.test(e)){e.keeper=null;a.add(e);}row(title,a.size()+" פריטים  ·  "+size(sum(a)),()->{
  if(title.equals(names[0])){start(title,this::clean);async("משווה גרסאות וחתימות…",()->{apks(this,a);return a;},x->list(title,x));}else list(title,a);});}
 void changes(){start("מה השתנה?",this::clean);note(scan.prev==0?"בסריקה הבאה יוצגו ההפרשים":"שינוי נטו מאז "+date(scan.prev));for(int i=0;i<12;i++)if(scan.delta[i]!=0)row(names[i],(scan.delta[i]>0?"+":"−")+size(Math.abs(scan.delta[i])),null);}
 void map(File dir){
  start(dir.equals(root())?"מפת האחסון":dir.getName(),()->{if(dir.equals(root()))clean();else map(dir.getParentFile());});
  Map<File,Long> totals=new HashMap<>();Map<File,Entry> files=new HashMap<>();
  for(Entry e:scan.all)if(e.f.getPath().startsWith(dir+"/")){File child=new File(dir,e.f.getPath().substring(dir.getPath().length()+1).split("/",2)[0]);totals.merge(child,e.bytes,Long::sum);if(child.equals(e.f))files.put(child,e);}
  List<File> a=new ArrayList<>(totals.keySet());a.sort((x,y)->Long.compare(totals.get(y),totals.get(x)));
  Consumer<File> visit=f->{if(files.containsKey(f))details(files.get(f),()->map(dir));else map(f);};
  if(a.isEmpty())return;
  View plot=new View(this){
   List<RectF> rects=new ArrayList<>();
   void drawPart(Canvas c,int i,int end,RectF r){
    if(end==i+1){rects.add(r);Paint paint=new Paint(3);paint.setColor(new int[]{0xff2258bb,0xff007c80,0xff5d46bd,0xff295786,0xff086692}[i%5]);c.drawRoundRect(r,dp(7),dp(7),paint);
     if(r.width()>dp(36)&&r.height()>dp(20)){c.save();c.clipRect(r);paint.setTextSize(dp(13));paint.setTextAlign(Paint.Align.RIGHT);paint.setColor(-1);c.drawText(a.get(i).getName(),r.right-dp(5),r.top+dp(17),paint);if(r.height()>dp(40))c.drawText(size(totals.get(a.get(i))),r.right-dp(5),r.top+dp(36),paint);c.restore();}return;}
    long total=0,n=0;for(int z=i;z<end;z++)total+=Math.max(1,totals.get(a.get(z)));int k=i;while(k<end-1&&n*2<total)n+=Math.max(1,totals.get(a.get(k++)));
    RectF x=new RectF(r),y=new RectF(r);if(r.width()>r.height()){x.right=y.left=r.left+r.width()*n/total;}else{x.bottom=y.top=r.top+r.height()*n/total;}drawPart(c,i,k,x);drawPart(c,k,end,y);
   }
   protected void onDraw(Canvas c){rects.clear();drawPart(c,0,Math.min(30,a.size()),new RectF(0,0,getWidth(),getHeight()));}
   public boolean onTouchEvent(MotionEvent m){if(m.getAction()==1)for(int i=0;i<rects.size();i++)if(rects.get(i).contains(m.getX(),m.getY())){visit.accept(a.get(i));break;}return true;}
  };note("עד 30 הפריטים הגדולים · הקשה על מלבן לפתיחה");add(page,plot,230,12);
  paginate(a,f->row(f.getName(),size(totals.get(f)),()->visit.accept(f)));
 }
 <T> void paginate(List<T> a,Consumer<T> render){int[] cursor={0};Runnable more=new Runnable(){public void run(){int max=Math.min(a.size(),cursor[0]+40);while(cursor[0]<max)render.accept(a.get(cursor[0]++));if(cursor[0]<a.size()){TextView b=btn("הצגת פריטים נוספים",false,()->{});click(b,()->{page.removeView(b);run();});add(page,b,-2,12);}}};more.run();}
 Set<Entry> marked=new LinkedHashSet<>();TextView moveButton;
 void summary(){moveButton.setText("העברה לסל  ·  "+marked.size()+"  ·  "+size(sum(marked)));}
 void selectBar(){moveButton=btn("",true,()->moveMarked());add(page,moveButton,-2,12);summary();}
 void item(Entry e,Runnable redraw,boolean keep){
  boolean allowed=safe(this,e.f)&&!keep;
  LinearLayout l=row(e.f.getName(),size(e.bytes)+" · "+date(e.time)+(e.note.isEmpty()?"":"\n"+e.note)+(allowed?"":keep?" · עותק שמור":" · מוגן"),()->details(e,redraw));
  if(allowed){CheckBox v=new CheckBox(this);v.setChecked(marked.contains(e));v.setContentDescription("בחירת "+e.f.getName());v.setOnCheckedChangeListener((b,k)->{if(k)marked.add(e);else marked.remove(e);summary();});l.addView(v,0);}
 }
 void list(String title,List<Entry> a){marked.clear();fileList(title,a);}
 void fileList(String title,List<Entry> a){
  start(title,this::clean);Runnable again=()->fileList(title,a);selectBar();
  if(a.isEmpty())note("אין פריטים בקטגוריה");
  if(title.equals(names[0]))small("בחירת גרסאות ישנות בלבד",()->{marked.clear();for(Entry e:a)if((e.note.contains("עותק ישן")||e.note.contains("מותקנת גרסה חדשה"))&&safe(this,e.f))marked.add(e);again.run();});
  if(title.equals(names[1]))small("מיון לפי משך הסרטון",()->{start(title,this::clean);async("קורא משכי סרטונים…",()->{Map<Entry,Long> times=new HashMap<>();for(Entry e:a){android.media.MediaMetadataRetriever m=new android.media.MediaMetadataRetriever();try{m.setDataSource(e.f.toString());long t=Long.parseLong(m.extractMetadata(9))/1000;times.put(e,t);e.note=String.format(Locale.US,"%d:%02d",t/60,t%60);}catch(Exception ignored){}finally{m.release();}}a.sort((x,y)->Long.compare(times.getOrDefault(y,0L),times.getOrDefault(x,0L)));return a;},v->again.run());});
  if(!marked.isEmpty())small("ביטול בחירות",()->list(title,a));paginate(a,e->item(e,again,false));
 }
 void dups(boolean similar){
  marked.clear();start(similar?"תמונות דומות":"כפילויות",this::clean);
  async("משווה קבצים במכשיר…",()->scan.groups(this,similar),g->groupList(g,similar));
 }
 void groupList(List<List<Entry>> groups,boolean similar){
  start(similar?"תמונות דומות":"כפילויות",this::clean);note(groups.size()+" קבוצות · הפריט הראשון בכל קבוצה נשמר");selectBar();
  Runnable redraw=()->groupList(groups,similar);
  if(!similar)small("בחירת העותקים המיותרים",()->{marked.clear();for(List<Entry> g:groups)for(Entry e:g.subList(1,g.size()))if(safe(this,e.f))marked.add(e);redraw.run();});
  small("ביטול בחירות",()->{marked.clear();redraw.run();});
  paginate(groups,g->{section(g.size()+" עותקים");for(Entry e:g)item(e,redraw,e==g.get(0));});
 }
 void details(Entry e,Runnable again){
  File f=e.f;start("פרטי קובץ",again);note(f+"\n"+size(e.bytes)+" · "+date(e.time)+"\n"+e.note);
  if(e.kind==4||e.kind==5){ImageView v=new ImageView(this);add(page,v,220,6);BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.toString(),o);o.inSampleSize=Math.max(1,Math.max(o.outWidth,o.outHeight)/650);o.inJustDecodeBounds=false;v.setImageBitmap(BitmapFactory.decodeFile(f.toString(),o));}
  if(e.kind==0&&e.note.contains("חתימה שונה"))note("החתימה שונה מהיישום המותקן. אין אפשרות לעדכן ישירות.");
  if(e.kind!=10)button(e.kind==0&&f.getName().endsWith(".apk")?"פתיחת מתקין המערכת":"פתיחה בתצוגה מקדימה",()->{try{Uri u=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".files",f);String mime=getContentResolver().getType(u);go(new Intent(Intent.ACTION_VIEW).setDataAndType(u,mime==null?"*/*":mime).addFlags(1));}catch(Exception ex){toast("אין אפשרות לפתוח");}});
  small("פתיחה בתיקייה",()->map(f.getParentFile()));
  for(File protect:new File[]{f,f.getParentFile()})if(!protect.equals(root()))small((on(this,"safe:"+protect)?"ביטול הגנה · ":"הגנה · ")+protect.getName(),()->{set(this,"safe:"+protect,!on(this,"safe:"+protect));marked.removeIf(x->!safe(this,x.f));again.run();});
  small("העדפת תיקייה זו בכפילויות",()->{p.edit().putString("keep",f.getParent()).apply();toast("יחול בסריקת הכפילויות הבאה");});
 }
 void protectedFiles(){start("קבצים מוגנים",()->open(tab));row("תיקייה מועדפת",p.getString("keep","לא נבחרה"),()->{p.edit().remove("keep").apply();protectedFiles();});note("להוספת הגנה יש לפתוח פרטי קובץ. הקשה על פריט כאן תאפשר להסיר הגנה.");for(String k:p.getAll().keySet())if(k.startsWith("safe:")&&on(this,k))row(k.substring(5),"מוגן",()->confirm("להסיר הגנה?",k.substring(5),()->{set(this,k,false);protectedFiles();}));}
 void moveMarked(){
  if(marked.isEmpty()){toast("סמן פריטים תחילה");return;}
  List<Entry> copy=new ArrayList<>(marked);confirm("להעביר "+copy.size()+" פריטים לסל?","הסל הפרטי עדיין תופס מקום. הסרת טורבו או ניקוי נתוני האפליקציה ימחקו את הסל לצמיתות.\n"+size(sum(copy)),()->{
   start("העברה לסל",this::trash);scan=null;async("מעביר קבצים…",()->{int done=0;for(Entry e:copy){if(Thread.currentThread().isInterrupted())break;if(move(this,e))done++;}return done;},n->{toast("הועברו "+n+" מתוך "+copy.size());trash();});});
 }
 void trash(){
  start("סל המחזור",this::clean);List<String> ids=new ArrayList<>();long total=0;
  for(String k:p.getAll().keySet())if(k.startsWith("trash:")){String id=k.substring(6);ids.add(id);total+=new File(bin(this),id).length();}
  note(ids.size()+" פריטים · "+size(total)+"\nהסרת טורבו תמחק גם את הסל. שחזור לא ידרוס קובץ קיים.");
  if(!ids.isEmpty()){button("שחזור הכול",()->trashAction(ids,true));small("ריקון הסל",()->trashAction(ids,false));}
  paginate(ids,id->row(p.getString("trash:"+id,""),date(Long.parseLong(id.substring(0,id.indexOf('-')))),()->choose("בחירת פעולה",new String[]{"שחזור","מחיקה לצמיתות"},i->trashAction(Collections.singletonList(id),i==0))));
 }
 void trashAction(List<String> ids,boolean restore){confirm(restore?"לשחזר?":"למחוק לצמיתות?",ids.size()+" פריטים"+(restore?"":" · אין אפשרות לשחזר"),()->{long before=root().getUsableSpace();scan=null;start("סל המחזור",this::clean);async("מעדכן…",()->{int n=0;for(String id:ids){if(Thread.currentThread().isInterrupted())break;if(finishTrash(this,id,restore))n++;}return n;},n->{toast("בוצע עבור "+n+" מתוך "+ids.size()+(restore?"":" · שינוי במקום הפנוי "+size(Math.max(0,root().getUsableSpace()-before))));trash();});});}
 static class App {String id,name;PackageInfo info;long used,bytes,cache=-1;}
 int sort=0,days=0;List<App> data;String query="";boolean system;
 List<App> loadApps(){
  List<App> result=new ArrayList<>();PackageManager pm=getPackageManager();Map<String,UsageStats> history=usage(this)?getSystemService(UsageStatsManager.class).queryAndAggregateUsageStats(now()-365L*86400000,now()):Collections.emptyMap();
  for(PackageInfo pi:pm.getInstalledPackages(0)){
   if(Thread.currentThread().isInterrupted())throw new CancellationException();
   ApplicationInfo ai=pi.applicationInfo;if(ai==null||getPackageName().equals(pi.packageName)||!system&&(ai.flags&1)!=0)continue;
   App a=new App();a.id=pi.packageName;a.name=ai.loadLabel(pm).toString();a.info=pi;a.bytes=new File(ai.sourceDir).length();UsageStats u=history==null?null:history.get(a.id);if(u!=null)a.used=u.getLastTimeUsed();
   if(SDK_INT>=26&&usage(this))try{android.app.usage.StorageStats st=getSystemService(StorageStatsManager.class).queryStatsForPackage(ai.storageUuid,a.id,android.os.Process.myUserHandle());a.bytes=st.getAppBytes()+st.getDataBytes();a.cache=st.getCacheBytes();}catch(Exception ignored){}
   result.add(a);
  }return result;
 }
 void apps(){start("יישומים",null);async("קורא נתוני יישומים…",this::loadApps,a->{data=a;showApps();});}
 String[] sorts={"גודל","מטמון","שימוש אחרון","התקנה אחרונה","שם"};
 long val(App a){return sort==0?a.bytes:sort==1?a.cache:sort==2?a.used:a.info.firstInstallTime;}
 void showApps(){
  start("יישומים",null);if(!usage(this))row("הפעלת נתוני שימוש","ללא הרשאה מוצג גודל קובץ הבסיס בלבד",this::permissions);
  LinearLayout tools=box(true);add(page,tools,-2,10);share(tools,btn(sorts[sort],false,()->choose("מיון",sorts,i->{sort=i;showApps();})));share(tools,btn(days==0?"כל התקופות":days<0?"ללא שימוש":days+" יום",false,()->{if(!usage(this)){permissions();return;}choose("ללא שימוש",new String[]{"הכול","30 יום","60 יום","90 יום","אין שימוש מתועד בשנה האחרונה"},i->{days=new int[]{0,30,60,90,-1}[i];showApps();});}));
  EditText e=new EditText(this);e.setHint("חיפוש יישום");e.setHintTextColor(muted);e.setTextColor(ink);e.setSingleLine();e.setText(query);e.setImeOptions(3);e.setOnEditorActionListener((v,i,k)->{query=e.getText().toString();showApps();return true;});add(page,e,-2,10);
  small("פעולות על המסומנים · "+selected(this).size(),()->choose("יישומים שסומנו בכל הרשימה",new String[]{"בוסט חזק","הסרה ברצף","ניקוי בחירות"},i->{if(i==0)runBoost(1);else if(i==1){queue.clear();for(String pkg:selected(this))if(!locked(this,pkg))queue.add(pkg);if(queue.isEmpty()){toast("אין בחירות זמינות");return;}confirm("להתחיל הסרה?",android.text.TextUtils.join("\n",queue),this::removeNext);}else{for(String k:selected(this))set(this,"pick:"+k,false);showApps();}}));
  small(system?"הסתרת יישומי מערכת":"הצגת יישומי מערכת",()->{system=!system;apps();});
  note("סימון משמש גם לבוסט חזק ולאוטומציות. בחר בשם היישום להגנה ולפעולות נוספות.");
  List<App> filtered=new ArrayList<>();for(App a:data)if((days==0||(days<0?a.used==0:Math.max(a.used,a.info.firstInstallTime)<now()-days*86400000L))&&(a.name+" "+a.id).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))filtered.add(a);
  filtered.sort((a,b)->sort==4?a.name.compareToIgnoreCase(b.name):Long.compare(val(b),val(a)));note(filtered.size()+" יישומים");
  TextView batch=(TextView)page.getChildAt(page.indexOfChild(e)+1);
  paginate(filtered,a->{boolean lock=locked(this,a.id);LinearLayout l=row(a.name,(lock?"מוגן · ":"")+size(a.bytes)+(a.cache<0?" בסיס":" · מטמון "+size(a.cache))+"\nשימוש אחרון · "+date(a.used),()->app(a));
   if(!lock){CheckBox check=new CheckBox(this);check.setContentDescription("סימון "+a.name);check.setChecked(on(this,"pick:"+a.id));check.setOnCheckedChangeListener((v,b)->{set(this,"pick:"+a.id,b);batch.setText("פעולות על המסומנים · "+selected(this).size());});l.addView(check,0);}
  });
 }
 ArrayDeque<String> queue=new ArrayDeque<>();
 void removeNext(){removing=!queue.isEmpty();if(removing){String id=queue.remove();set(this,"pick:"+id,false);go(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+id)));}else apps();}
 void app(App a){
  start(a.name,this::showApps);String id=a.id;note(id+"\nגרסה "+a.info.versionName+"\nהתקנה "+date(a.info.firstInstallTime)+"\nעדכון "+date(a.info.lastUpdateTime)+"\nמטמון "+size(a.cache));
  Runnable info=()->go(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+id)));
  if(!locked(this,id)||on(this,"lock:"+id))row(on(this,"lock:"+id)?"הסרת הגנה":"הגנה מסגירה והסרה","כולל אוטומציות",()->{set(this,"lock:"+id,!on(this,"lock:"+id));set(this,"pick:"+id,false);app(a);});
  button("הגדרות יישום והגבלת פעילות רקע",info);
  if(!locked(this,id)){
   small("עצירה כפויה",()->{if(shell==null){Guide.until=SystemClock.elapsedRealtime()+8000;info.run();}else single(a,0);});
   small("ניקוי מטמון בלבד",()->{if(shell!=null)single(a,1);else confirm("ניקוי ידני","בהגדרות בחר אחסון ואז ניקוי מטמון. ניקוי נתונים ימחק גם את הגדרות היישום.",info);});
   small("הסרה",()->go(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+id))));
  }
  small("גיבוי קובצי התקנה",()->backup(a,false));small("שיתוף קובצי התקנה",()->backup(a,true));
 }
 void single(App a,int mode){confirm(mode==0?"לעצור בכוח?":"לנקות מטמון?",a.name+(mode==0?" · התראות עלולות להיפסק":""),()->{start(a.name,()->app(a));async("מבצע…",()->!locked(this,a.id)&&shell!=null&&shell.perform(a.id,mode)==0,ok->{note(ok?"הפקודה הצליחה":"הפקודה אינה נתמכת או נכשלה. אפשר להשתמש בהגדרות היישום.");button("חזרה",()->app(a));});});}
 void copy(String path,OutputStream out)throws IOException{try(InputStream in=new FileInputStream(path)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}}
 void backup(App a,boolean send){
  if(!send&&!storage(this)){permissions();return;}start(a.name,()->app(a));
  async("מעתיק קובצי התקנה ללא נתונים אישיים…",()->{
   ApplicationInfo ai=a.info.applicationInfo;boolean split=ai.splitSourceDirs!=null&&ai.splitSourceDirs.length>0;
   File dir=send?new File(getCacheDir(),"share"):new File(root(),"Download/Turbo");dir.mkdirs();
   File out=new File(dir,a.id+"-"+version(a.info)+"-"+now()+(split?".apks":".apk"));
   try(OutputStream os=new FileOutputStream(out)){if(!split)copy(ai.sourceDir,os);else try(java.util.zip.ZipOutputStream z=new java.util.zip.ZipOutputStream(os)){z.putNextEntry(new java.util.zip.ZipEntry("base.apk"));copy(ai.sourceDir,z);z.closeEntry();for(String file:ai.splitSourceDirs){z.putNextEntry(new java.util.zip.ZipEntry(new File(file).getName()));copy(file,z);z.closeEntry();}}}catch(Exception ex){out.delete();throw ex;}return out;
  },out->{if(send){Uri uri=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".files",out);go(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("application/octet-stream").putExtra(Intent.EXTRA_STREAM,uri).addFlags(1),"שיתוף"));}note(out.toString());});
 }
}
