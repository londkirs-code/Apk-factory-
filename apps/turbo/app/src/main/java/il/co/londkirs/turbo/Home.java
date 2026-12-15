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

 LinearLayout header; int rule,green; Runnable nextPage; Bitmap illustrations;
 String ltr(String v){return "\u2066"+v+"\u2069";}
 String size(long n){return ltr(Core.size(n));}
 String date(long n){return ltr(Core.date(n));}
 TextView centered(String t,int n,int color,boolean bold){TextView v=label(t,n,color,bold);v.setGravity(17);return v;}
 void click(View v,Runnable r){
  v.setFocusable(true);v.setOnClickListener(q->r.run());
  GradientDrawable focus=shape(0x112659ef,13);focus.setStroke(dp(2),blue);
  RippleDrawable ripple=new RippleDrawable(ColorStateList.valueOf(0x254c90ff),null,shape(Color.WHITE,15));
  v.setForeground(ripple);v.setOnFocusChangeListener((q,f)->q.setForeground(f?focus:ripple));
 }
 TextView btn(String s,boolean primary,Runnable r){
  TextView v=centered(s,14,primary?Color.WHITE:blue,true);v.setMinHeight(dp(primary?42:44));
  pad(v,primary?19:8,7);if(primary)v.setBackground(shape(0xff1953e5,24));click(v,r);return v;
 }
 void action(String t,Runnable r){header.addView(btn(t,false,r),-2,-2);}
 void button(String s,Runnable r){TextView v=btn(s,true,r);LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(-2,-2);a.gravity=1;a.topMargin=dp(15);page.addView(v,a);}
 void small(String s,Runnable r){row(s,"",r);}
 void note(String s){TextView t=label(s,13,muted,false);pad(t,1,5);add(page,t,-2,3);}
 void section(String s){add(page,label(s,14,muted,true),-2,15);}
 LinearLayout panel(){LinearLayout l=box(false);pad(l,15,13);l.setBackground(shape(soft,19));add(page,l,-2,5);return l;}
 String iconFor(String s){
  if(s.contains("הגנ")||s.contains("מוגנ")||s.contains("הרשא"))return "safe";
  if(s.contains("סל")||s.contains("הסרה")||s.contains("ריקון"))return "bin";
  if(s.contains("סוללה")||s.contains("טעינה"))return "bat";
  if(s.contains("התראות")||s.contains("ניטור"))return "bell";
  if(s.contains("פרופיל")||s.contains("זיכרון")||s.contains("בוסט")||s.contains("עצירה"))return "bolt";
  if(s.contains("תצוגה")||s.contains("נגישות"))return "eye";
  if(s.contains("התקנ")||s.contains("גיבוי"))return "box";
  if(s.contains("כפול")||s.contains("השוואת"))return "copy";
  if(s.contains("תמונ"))return "photo";
  if(s.contains("סריק")||s.contains("ניקוי"))return "clean";
  if(s.contains("יישומ"))return "apps";
  if(s.contains("קבצ")||s.contains("אחסון")||s.contains("תיקיי"))return "file";
  if(s.contains("היסטורי")||s.contains("פעילות"))return "clock";
  if(s.contains("מדריך"))return "help";
  if(s.contains("לילה")||s.contains("נושא"))return "moon";
  if(s.contains("טקסט"))return "text";
  if(s.contains("שימוש")||s.contains("אבחון")||s.contains("ביצועים"))return "chart";
  return "cfg";
 }
 String path(String k){switch(k){case "home": return "M3 10L12 3L21 10V21H15V14H9V21H3Z";
case "clean": return "M21 3L13 11M10 8L16 14L10 21H3L3 14ZM4 14L10 20";
case "apps": return "M3 3H10V10H3ZM14 3H21V10H14ZM3 14H10V21H3ZM14 14H21V21H14Z";
case "chart": return "M4 20V13M12 20V4M20 20V9";
case "cfg": return "M3 7H6M11 7H21M3 17H13M18 17H21M11 7A2.5 2.5 0 1 1 6 7A2.5 2.5 0 1 1 11 7M18 17A2.5 2.5 0 1 1 13 17A2.5 2.5 0 1 1 18 17";
case "back": return "M9 5L16 12L9 19";
case "go": return "M14 6L8 12L14 18";
case "bolt": return "M14 2L4 14H11L10 22L20 9H13Z";
case "file": return "M2 6Q2 4 4 4H9L12 7H20Q22 7 22 9V18Q22 20 20 20H4Q2 20 2 18ZM2 10H22";
case "safe": return "M12 2L21 6Q21 18 12 22Q3 18 3 6ZM8 12L11 15L16 10";
case "tick": return "M4 12L10 18L20 6";
case "bin": return "M3 6H21M9 6V3H15V6M5 6L6 21H18L19 6M10 10V17M14 10V17";
case "copy": return "M9 9H21V21H9ZM15 6V3H3V15H6";
case "search": return "M17 10A7 7 0 1 1 3 10A7 7 0 1 1 17 10M15 15L21 21";
case "clock": return "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12M12 6V12L16 14";
case "bat": return "M2 6H19V18H2ZM22 10V14M6 10V14M10 10V14";
case "help": return "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12M12 17V11M12 7V7.2";
case "bell": return "M3 17Q6 15 6 9A6 6 0 1 1 18 9Q18 15 21 17ZM10 20Q12 22 14 20";
case "moon": return "M21 14A9 9 0 0 1 10 3A9 9 0 1 0 21 14Z";
case "text": return "M3 6V4H21V6M12 4V20M8 20H16";
case "eye": return "M2 12Q12 -3 22 12Q12 27 2 12M15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12";
case "down": return "M6 9L12 15L18 9";
case "more": return "M4 12h.1M12 12h.1M20 12h.1";
case "sort": return "M3 5H21M3 12H16M3 19H11";
case "phone": return "M6 2H18V22H6ZM11 19H13";
case "wifi": return "M2 8Q12 0 22 8M6 12Q12 7 18 12M10 16Q12 14 14 16M12 20V20.2";
case "video": return "M3 5H21V19H3ZM10 9L15 12L10 15Z";
case "photo": return "M3 3H21V21H3ZM3 17L9 11L13 15L16 12L21 17M15 8h.1";
case "box": return "M3 7L12 2L21 7V17L12 22L3 17ZM3 7L12 12L21 7M12 12V22";
 default:return "M3 12H21";}}
 class Glyph extends View{
  Path line;Paint paint=new Paint(3);
  Glyph(String key,int color){super(Home.this);line=androidx.core.graphics.PathParser.createPathFromPathData(path(key));paint.setColor(color);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.85f);}
  protected void onDraw(Canvas c){float z=Math.min(getHeight(),getWidth())/24f;c.translate((getWidth()-24*z)/2,(getHeight()-24*z)/2);c.scale(z,z);c.drawPath(line,paint);}
 }
 LinearLayout line(LinearLayout parent,String key,String title,String desc,String end,Runnable run){
  View divider=new View(this);divider.setBackgroundColor(rule);add(parent,divider,1,0);
  LinearLayout l=box(true);l.setMinimumHeight(dp(on(this,"lite")?46:52));pad(l,0,6);add(parent,l,-2,0);
  if(key!=null)l.addView(new Glyph(key,blue),dp(20),dp(20));
  LinearLayout t=box(false);pad(t,7,0);share(l,t);TextView name=label(title,14,ink,true);add(t,name,-2,0);
  if(!desc.isEmpty())add(t,label(desc,12,muted,false),-2,2);
  if(end!=null){TextView value=label(end,13,end.startsWith("✓")?green:run==null?ink:blue,true);value.setMaxWidth(dp(115));l.addView(value,-2,-2);}
  else if(run!=null)l.addView(new Glyph("go",muted),dp(16),dp(16));
  if(run!=null)click(l,run);return l;
 }
 LinearLayout row(String t,String d,Runnable r){return line(page,iconFor(t),t,d,null,r);}
 void pair(LinearLayout l,String t,String value){LinearLayout r=box(true);share(r,label(t,13,muted,false));r.addView(label(value,13,ink,true),-2,-2);add(l,r,-2,4);}
 void meter(LinearLayout l,int pct,int color){
  View v=new View(this){protected void onDraw(Canvas c){Paint a=new Paint(3);float h=getHeight();a.setColor(dark?0xff354663:0xffdce6fa);c.drawRoundRect(0,0,getWidth(),h,h/2,h/2,a);a.setColor(color);c.drawRoundRect(getWidth()*(1-Math.min(100,Math.max(0,pct))/100f),0,getWidth(),h,h/2,h/2,a);}};
  add(l,v,on(this,"lite")?4:7,10);
 }

 void styleSwitch(Switch s){
  int[][] states={{android.R.attr.state_checked},{}};
  s.setThumbTintList(new ColorStateList(states,new int[]{blue,dark?0xffb6c4d9:0xff8896ab}));
  s.setTrackTintList(new ColorStateList(states,new int[]{dark?0xff476ba4:0xffadc7ff,dark?0xff506079:0xffdbe2ed}));
 }
 Switch toggle(String title,String detail,String key){LinearLayout l=row(title,detail,null);Switch s=new Switch(this);s.setContentDescription(title);s.setChecked(on(this,key));styleSwitch(s);s.setOnCheckedChangeListener((v,b)->{set(this,key,b);if(key.equals("watch")||key.equals("float"))monitor();});l.addView(s);click(l,s::toggle);return s;}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 AlertDialog.Builder dialog(String s){AlertDialog.Builder b=new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);return b.setTitle(s);}

 void sheet(String title,Consumer<LinearLayout> fill){
  Dialog d=new Dialog(this,dark?android.R.style.Theme_Material_Dialog:android.R.style.Theme_Material_Light_Dialog);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout l=box(false);l.setLayoutDirection(1);l.setTag(d);pad(l,22,20);l.setBackground(shape(card,23));add(l,label(title,20,ink,true),-2,0);fill.accept(l);
  ScrollView sc=new ScrollView(this);sc.addView(l);d.setContentView(sc);Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));w.setGravity(Gravity.BOTTOM);d.setCanceledOnTouchOutside(true);d.show();w.setLayout(-1,-2);
 }
 void confirm(String title,String body,Runnable run){
  sheet(title,l->{Dialog d=(Dialog)l.getTag();add(l,label(body,14,muted,false),-2,12);LinearLayout a=box(true);add(l,a,-2,18);a.addView(btn("ביטול",false,d::dismiss),-2,-2);share(a,new View(this));
   String text=title.contains("לסל")?"העברה לסל":title.contains("למחוק")?"מחיקה לצמיתות":title.contains("לשחזר")?"שחזור":title.startsWith("עצירה")?"עצירה":"המשך";
   TextView ok=btn(text,true,()->{d.dismiss();run.run();});if(title.contains("למחוק")||title.startsWith("עצירה"))ok.setBackground(shape(0xffb02d42,23));a.addView(ok,-2,-2);
  });
 }
 void choose(String title,String[] options,IntConsumer run){sheet(title,l->{for(int i=0;i<options.length;i++){int j=i;line(l,null,options[i],"",null,()->{((Dialog)l.getTag()).dismiss();run.accept(j);});}});}

 void go(Intent i){try{startActivity(i);}catch(Exception ex){toast("הפעולה אינה זמינה במכשיר הזה");}}
 void settings(String action,boolean pkg){Intent i=new Intent(action);if(pkg)i.setData(Uri.parse("package:"+getPackageName()));go(i);}
 void theme(){
  dark=num(this,"theme",0)==2||num(this,"theme",0)==0&&(getResources().getConfiguration().uiMode&48)==32;
  rule=col(dark?"29394E":"EAF0F8");green=col(dark?"58DFC7":"087961");bg=card=col(dark?"101C30":"FFFFFF");ink=col(dark?"F1F6FF":"122447");muted=col(dark?"AFBED8":"506483");soft=col(dark?"1D3050":"EDF3FF");blue=col(dark?"86BDFF":"2157CE");
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(card);getWindow().getDecorView().setSystemUiVisibility(dark?0:8192|(SDK_INT>=26?16:0));
  body=box(false);body.setBackgroundColor(bg);body.setLayoutDirection(1);scroll=new ScrollView(this);scroll.setFillViewport(true);body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));nav=box(true);nav.setBackgroundColor(card);pad(nav,0,3);add(body,nav,-2,0);setContentView(body);
 }

 String[] tabs={"בית","ניקוי","יישומים","נתונים","הגדרות"};
 void start(String title,Runnable up){
  if(moveButton!=null){body.removeView(moveButton);moveButton=null;}if(search!=null)search.removeCallbacks(redrawApps);if(batch!=null)body.removeView(batch);appScreen=false;shown.clear();epoch++;if(work!=null)work.cancel(true);back=up;nextPage=null;scroll.setOnScrollChangeListener(null);scroll.clearFocus();if(page!=null)scroll.removeView(page);
  page=box(false);page.setGravity(Gravity.TOP);page.setPadding(dp(17),dp(5),dp(17),dp(16));scroll.addView(page);scroll.scrollTo(0,0);
  nav.clearFocus();nav.removeAllViews();nav.setVisibility(step>=0||up!=null?8:0);
  if(nav.getVisibility()==0)for(int i=0;i<5;i++){
   int j=i,co=tab==i?blue:muted;LinearLayout l=box(false);l.setGravity(17);pad(l,0,3);
   Glyph g=new Glyph(new String[]{"home","clean","apps","chart","cfg"}[i],co);
   if(tab==i)g.setBackground(shape(soft,14));l.addView(g,dp(38),dp(22));
   TextView t=centered(tabs[i],11,co,tab==i);t.setSingleLine();if(SDK_INT>=26)t.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);add(l,t,-2,2);click(l,()->open(j));share(nav,l);
  }
  header=box(true);if(title.isEmpty())return;
  if(up!=null){Glyph a=new Glyph("back",ink);LinearLayout area=box(true);area.setGravity(17);area.addView(a,dp(22),dp(22));click(area,up);a.setFocusable(false);a.setClickable(false);area.setContentDescription("חזרה");header.addView(area,dp(37),dp(46));}
  share(header,label(title,22,ink,true));header.setMinimumHeight(dp(48));add(page,header,-2,0);
 }

 <T> void async(String msg,Callable<T> fn,Consumer<T> ok){
  ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setIndeterminate(true);bar.setIndeterminateTintList(ColorStateList.valueOf(blue));add(page,bar,8,12);note(msg);View t=page.getChildAt(page.getChildCount()-1);int id=epoch;
  work=pool.submit(()->{try{T result=fn.call();runOnUiThread(()->{if(id==epoch){page.removeView(t);page.removeView(bar);ok.accept(result);}});}catch(Exception ex){runOnUiThread(()->{if(id==epoch){bar.setVisibility(8);((TextView)t).setText("הפעולה הופסקה · "+ex.getClass().getSimpleName());}});}});
 }
 protected void onCreate(Bundle b){super.onCreate(b);p=prefs(this);theme();bind(this);pool.execute(()->expire(this));if(b!=null&&b.getInt("step",-1)>=0){intro(b.getInt("step"));if(b.getBoolean("advanced"))morePermissions();}else if(!on(this,"ready"))intro(0);else if(b!=null)open(b.getInt("tab",0));else dispatch(getIntent());}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("step",step);b.putBoolean("advanced",advanced);b.putInt("tab",tab);}
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(step<0)dispatch(i);}
 void dispatch(Intent i){String s=i.getAction();if("scan".equals(s)){tab=1;scanNow();}else if("boost".equals(s))quick();else open(0);}
 protected void onPause(){super.onPause();away=true;}
 protected void onResume(){super.onResume();bind(this);if(away){if(step==3||permissionPage)refreshPermissions();else if(removing)removeNext();else if(tab==0&&back==null&&step<0)open(0);}away=false;}
 protected void onDestroy(){epoch++;generation++;metadata.shutdownNow();pool.shutdownNow();super.onDestroy();}
 public void onBackPressed(){if(back!=null)back.run();else if(appScreen&&choosing){choosing=false;showApps();}else if(tab!=0)open(0);else super.onBackPressed();}
 public boolean onKeyDown(int k,KeyEvent e){if(step>=0&&step<3&&(k==23||k==66)){if(e.getRepeatCount()==0)page.performClick();return true;}if(getCurrentFocus() instanceof EditText)return super.onKeyDown(k,e);if(step<0&&back==null&&(k==10||k==13)){open((tab+(k==10?4:1))%5);return true;}if(k==9||k==15||k==10||k==13){int dir=k==9?33:k==15?130:k==10?66:17;View v=getCurrentFocus(),n=v==null?page.focusSearch(dir):v.focusSearch(dir);if(n!=null)n.requestFocus();else scroll.arrowScroll(dir);return true;}return super.onKeyDown(k,e);}
 boolean permissionPage,removing;
 void open(int i){if(i!=2)choosing=false;permissionPage=false;step=-1;tab=i;switch(i){case 0:main();break;case 1:clean();break;case 2:apps();break;case 3:stats();break;case 4:options();}}

 void main(){
  start("מצב המכשיר",null);action(new String[]{"מצב עדין","מצב חזק","מצב אגרסיבי"}[num(this,"mode",0)]+"  ⌄",this::modes);
  ActivityManager.MemoryInfo m=ram(this);File f=root();int pct=percent(m.availMem,m.totalMem);
  LinearLayout l=panel(),top=box(true),texts=box(false);add(l,top,-2,0);share(top,texts);
  add(texts,label("זיכרון פנוי",13,muted,false),-2,0);add(texts,label(size(m.availMem),on(this,"lite")?20:25,ink,true),-2,0);
  top.addView(btn("בוסט",true,this::quick),-2,-2);meter(l,pct,blue);pair(l,"בשימוש "+ltr(pct+"%"),"סה״כ "+size(m.totalMem));
  LinearLayout stats=box(true);add(page,stats,-2,10);
  for(int i=0;i<2;i++){int j=i;LinearLayout col=box(false);pad(col,6,9);int n=i==0?percent(f.getUsableSpace(),f.getTotalSpace()):level(battery(this));pair(col,i==0?"אחסון":"סוללה",n<0?"—":ltr(n+"%"));meter(col,n,i==0?blue:0xff10af96);click(col,()->open(j==0?1:3));share(stats,col);}
  row("סריקת קבצים","נותרו "+size(f.getUsableSpace())+" פנויים באחסון",()->{tab=1;scanNow();});
  row("אבחון המכשיר",m.lowMemory?"המערכת מדווחת על עומס זיכרון":"מה עשוי להאט אותו?",this::diagnose);
  if(p.contains("result"))row("פעולה אחרונה",p.getString("result",""),null);
 }

 void quick(){int mode=num(this,"mode",0);if(mode>0){runBoost(mode);return;}
  start("בוסט עדין",()->open(0));async("בודק את מצב הזיכרון…",()->boost(this,selected(this),false),r->{boostSummary(r);note(SDK_INT>=34?"בגרסה זו אנדרואיד מנהל את הזיכרון. עצירה של יישומים אחרים דורשת מצב מתקדם.":"בקשת פינוי אינה מבטיחה שהתהליך נסגר. בחר יישומים מראש במסך היישומים.");recommend();button("אפשרויות בוסט",this::modes);});}
 void boostSummary(String result){
  String[] parts=result.split("\n");LinearLayout l=panel();add(l,label(parts[0],15,ink,true),-2,0);
  if(parts.length>1){String[] values=parts[1].split("  ←  אחרי ");if(values.length==2){
   pair(l,"זיכרון פנוי לפני",ltr(values[0].replace("זיכרון פנוי לפני ","")));pair(l,"אחרי",ltr(values[1]));
  }else note(parts[1]);}
  note("הזיכרון הפנוי משתנה גם בשימוש רגיל.");
 }
 void modes(){start("עוצמת הבוסט",()->open(0));note("עצירה כפויה עלולה להפסיק התראות, הורדות ותזכורות עד לפתיחה מחדש.");String[] labels={"עדין","חזק","אגרסיבי"};
  for(int i=0;i<3;i++){int n=i;line(page,"bolt",labels[i],new String[]{"בדיקה ובקשת פינוי ליישומים שסומנו עד Android 13","עצירה כפויה של יישומים שסומנו","כל יישומי המשתמש שאינם מוגנים"}[i],num(this,"mode",0)==i?"✓ נבחר":i==0?"":"Shizuku",()->{p.edit().putInt("mode",n).apply();modes();});}
  small("בחירה והגנה על יישומים",()->open(2));small("ניהול הרשאות",this::permissions);
  if(Guide.active!=null)small("סגירת כל הכרטיסים האחרונים",()->confirm("סגירת כל הכרטיסים?","המערכת עשויה להסיר גם כרטיסים של יישומים מוגנים. הפעולה אינה עצירה כפויה. אם כפתור הסגירה אינו גלוי, אפשר להשלים את הפעולה ידנית.",()->{if(Guide.active!=null)Guide.active.clearRecentCards();}));
  button("הפעלת בוסט",this::quick);
 }
 void runBoost(int mode){
  bind(this);if(!authorized()||shell==null){confirm("נדרש חיבור ל־Shizuku",authorized()?"השירות מתחבר. נסה שוב בעוד כמה שניות.":"הפעל את Shizuku ואשר גישה לטורבו במסך ההרשאות.",this::permissions);return;}
  List<String> a=new ArrayList<>();if(mode==1)a.addAll(selected(this));else for(ApplicationInfo ai:getPackageManager().getInstalledApplications(0))a.add(ai.packageName);
  a.removeIf(x->locked(this,x));if(a.isEmpty()){toast("אין יישומים מתאימים לעצירה");open(2);return;}
  confirm("עצירה כפויה של "+a.size()+" יישומים","התראות ופעילות רקע עלולות להיפסק עד לפתיחה מחדש.\n"+android.text.TextUtils.join("\n",a),()->{start("בוסט מתקדם",()->open(0));async("שולח פקודות עצירה…",()->boost(this,a,true),r->{boostSummary(r);button("סיום",()->open(0));});});
 }

 boolean advanced;long guard;
 void intro(int i){
  step=i;advanced=false;permissionPage=false;start("",i==0?(on(this,"ready")?this::options:null):()->intro(i-1));
  LinearLayout dots=box(true);dots.setGravity(17);add(page,dots,10,12);
  for(int j=0;j<4;j++){View d=new View(this);d.setBackground(shape(j==i?blue:rule,5));LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(dp(j==i?17:6),dp(6));a.setMargins(dp(3),0,dp(3),0);dots.addView(d,a);}
  if(i==3){
   add(page,label("מה להפעיל בטורבו?",22,ink,true),-2,18);note("כל הרשאה לבחירתך. אפשר לשנות הכול בהגדרות.");permRows();button("כניסה לטורבו",this::ready);return;
  }
  if(illustrations==null)illustrations=BitmapFactory.decodeResource(getResources(),R.drawable.intro);
  LinearLayout middle=box(false);middle.setGravity(17);page.addView(middle,new LinearLayout.LayoutParams(-1,-2,1));
  int side=Math.min(192,Math.max(105,getResources().getConfiguration().screenHeightDp*36/100));
  ImageView v=new ImageView(this);int w=illustrations.getWidth()/3;
  v.setImageBitmap(Bitmap.createBitmap(illustrations,i*w,0,w,illustrations.getHeight()));
  if(dark){v.setBackground(shape(Color.WHITE,side));v.setClipToOutline(true);}
  middle.addView(v,dp(side),dp(side));
  add(middle,centered(new String[]{"נעים להכיר, טורבו","מקום למה שחשוב","שליטה בידיים שלך"}[i],25,ink,true),-2,14);
  add(middle,centered(new String[]{"הזיכרון, האחסון והסוללה במקום אחד.\nהבדיקה מתבצעת במכשיר, בלי חשבון.","מאתרים קבצים גדולים ועותקים כפולים.\nרק מה שבחרת יעבור לסל.","אפשר להגן על יישומים חשובים כדי\nשטורבו לא יעצור אותם בזמן בוסט."}[i],15,muted,false),-2,10);
  add(page,centered("נגיעה בכל מקום להמשך",13,muted,false),-2,16);
  page.setFocusable(true);page.setOnClickListener(q->{if(SystemClock.uptimeMillis()>=guard){guard=SystemClock.uptimeMillis()+300;intro(i+1);}});
 }
 public boolean dispatchTouchEvent(MotionEvent e){if(step>=0&&e.getDownTime()<guard)return true;return super.dispatchTouchEvent(e);}
 void ready(){set(this,"ready",true);open(0);}
 void permissions(){advanced=false;step=-1;permissionPage=true;start("הרשאות",()->open(tab));permRows();}
 void morePermissions(){advanced=true;start("הרשאות נוספות",this::permissionRoot);permRows();}
 void permissionRoot(){if(step==3)intro(3);else permissions();}
 void refreshPermissions(){if(advanced)morePermissions();else permissionRoot();}
 void perm(String a,String b,boolean ok,Runnable r){
  String d=a.equals("Shizuku")?"עצירה כפויה וניקוי מטמון":a.equals("שירות נגישות")?"סיוע בסגירת כרטיסים אחרונים":b;
  line(page,iconFor(a),a,d,ok?"✓ אושר":advanced?"פרטים":"מתן גישה",()->{if(advanced)confirm(a,b+"\nאפשר לבטל את הגישה בהגדרות השירות.",r);else r.run();});
 }

 void permRows(){
  if(!advanced){
  perm("גישה לקבצים","סריקת האחסון המשותף והעברה לסל פרטי",storage(this),()->{if(SDK_INT>=30)settings(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,true);else requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE","android.permission.WRITE_EXTERNAL_STORAGE"},1);});
  perm("נתוני שימוש","זמן פתיחה אחרון ונפח יישומים",usage(this),()->settings(Settings.ACTION_USAGE_ACCESS_SETTINGS,false));
  perm("התראות","התראות חום, סוללה ופעילות רקע",getSystemService(NotificationManager.class).areNotificationsEnabled(),()->{if(SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);else settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true);});
  row("הרשאות נוספות","כפתור צף, התקנה וכלים מתקדמים",this::morePermissions);return;}
  perm("הצגה מעל יישומים","כפתור צף אופציונלי בזמן ניטור",Settings.canDrawOverlays(this),()->settings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,true));
  if(SDK_INT>=26)perm("התקנת עדכונים","פתיחת קובצי התקנה שבחרת באישור המערכת",getPackageManager().canRequestPackageInstalls(),()->settings(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,true));
  section("כלים מתקדמים · לבחירתך");
  perm("שירות נגישות","לבקשתך בלבד, השירות מאתר ולוחץ על סגירת הכול במסך האחרונים או ממקד את כפתור העצירה בהגדרות. תוכן המסך אינו נשמר.",Guide.active!=null,()->settings(Settings.ACTION_ACCESSIBILITY_SETTINGS,false));
  perm("Shizuku","נדרשת אפליקציית Shizuku פעילה בנפרד. מעניקה גישת Shell לעצירה כפויה ולניקוי מטמון במכשירים תומכים.",authorized(),()->{try{if(!rikka.shizuku.Shizuku.pingBinder()){Intent a=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");if(a!=null)go(a);else toast("יש להתקין ולהפעיל את Shizuku בנפרד");}else if(!authorized())rikka.shizuku.Shizuku.requestPermission(42);else bind(this);}catch(Throwable t){toast("השירות אינו זמין");}});
  perm("פעילות ברקע","לניטור רציף בלבד. החרגה עלולה להגדיל את צריכת הסוללה.",getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),()->settings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,false));
  small("רענון מצב",()->{bind(this);refreshPermissions();});
 }
 public void onRequestPermissionsResult(int r,String[] s,int[] a){super.onRequestPermissionsResult(r,s,a);if(step==3||permissionPage)refreshPermissions();}

 void options(){
  start("הגדרות",null);row("הרשאות וגישה","",this::permissions);row("פרופילים","",this::profiles);row("אוטומציות והתראות","",this::automate);
  row("תצוגה","ערכת נושא, טקסט ותצוגה קלה",this::display);row("קבצים וסל המחזור","",this::fileSettings);
  row("מדריך הפעלה","צפייה חוזרת במסכי הפתיחה",()->intro(0));note("טורבו 1.1  ·  נתונים מקומיים בלבד");
 }
 void display(){
  start("תצוגה",this::options);String[] themes={"לפי המכשיר","בהיר","כהה"};
  line(page,"moon","ערכת נושא","",themes[num(this,"theme",0)],()->choose("תצוגה",themes,i->{p.edit().putInt("theme",i).apply();theme();display();}));
  range("גודל טקסט","font",100,new int[]{80,90,100,110,120,130},this::display);toggle("תצוגה קלה","מד קטן ורשימות קומפקטיות","lite");
  section("תצוגה מקדימה");LinearLayout l=panel();add(l,label("אחסון המכשיר",15,ink,true),-2,0);add(l,label("נותרו "+size(root().getUsableSpace())+" פנויים",13,muted,false),-2,4);
  section("ניווט במקשים");note("2 ו־8 למעבר בין פריטים, 4 ו־6 להחלפת לשוניות. מקש האישור פותח את הפריט המסומן.");
 }
 void fileSettings(){start("קבצים וסל המחזור",this::options);
  row("תיקיות וקבצים מוגנים","ניהול הגנה על קבצים",this::protectedFiles);
  row("תיקייה מועדפת",p.getString("keep","בחירה דרך פרטי קובץ"),this::protectedFiles);
  expiry(this::fileSettings);note("ריקון הסל מוחק לצמיתות בפתיחה הבאה או בזמן ניטור.");
 }
 void expiry(Runnable done){range("ריקון אוטומטי","expiry",0,new int[]{0,7,14,30},done);}
 void range(String title,String k,int def,int[] choices,Runnable done){
  String[] opts=new String[choices.length];int ix=0;
  for(int i=0;i<opts.length;i++){int v=choices[i];opts[i]=k.equals("font")?v+"%":v==0?"כבוי":v+" ימים";if(v==num(this,k,def))ix=i;}
  line(page,iconFor(title),title,"",opts[ix],()->choose(title,opts,i->{p.edit().putInt(k,choices[i]).apply();done.run();}));
 }

 void profiles(){start("פרופילים",this::options);
  row("ביצועים","בחירת יישומים לבוסט חזק",()->{p.edit().putInt("mode",1).apply();open(2);});
  row("חיסכון","פתיחת הגדרות חיסכון בסוללה",()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS,false));
  row("לילה","הפעלת בדיקה שקטה בטעינה בלילה",()->{set(this,"night",true);automate();});
  row("ניקיון","סריקת האחסון עכשיו",()->{tab=1;scanNow();});
  row("מכשיר חלש","מד קטן והפסקת ניטור רקע",()->confirm("להפעיל תצוגה קלה?","הניטור ברקע יופסק.",()->{set(this,"lite",true);set(this,"watch",false);monitor();open(0);}));
  row("מותאם אישית","הגדרת תנאים ופעולות",this::automate);
 }
 void monitor(){Intent i=new Intent(this,Monitor.class);if(!on(this,"watch"))stopService(i);else try{androidx.core.content.ContextCompat.startForegroundService(this,i);}catch(Exception e){toast("לא ניתן להתחיל ניטור");}}

 String[] params={"offM","","lowB","free","ram","time","","temp","target","",""};
 int[] defaults={10,0,20,2,10,600,0,42,80,0,0};
 int[][] options={{1,5,10,20,30,60},{},{10,15,20,25,30},{1,2,3,5,10},{5,10,15,20,25},{},{},{35,38,40,42,45,48},{70,80,85,90,95,100},{},{}};
 String amount(int i,int v){return i==5?ltr(String.format(Locale.US,"%02d:%02d",v/60,v%60)):i==0?v+" דקות":ltr(v+(i==3?" GB":i==7?" °C":"%"));}
 String condition(int i,int v){return Monitor.labels[i]+(params[i].isEmpty()?"":" · "+amount(i,v));}
 void automate(){
  start("אוטומציות",this::options);Switch sw=toggle("ניטור ברקע","התראה קבועה בזמן ניטור","watch");sw.setOnCheckedChangeListener((v,b)->{set(this,"watch",b);monitor();automate();});
  toggle("כפתור צף","דורש ניטור והרשאת הצגה מעל יישומים","float");
  for(boolean active:new boolean[]{true,false}){
   section(active?(on(this,"watch")?"כללים פעילים":"כללים מושהים"):"כללים נוספים");int count=0;
   for(int j=0;j<Monitor.keys.length;j++){int i=j;String k=Monitor.keys[i];if(on(this,k)!=active)continue;count++;
    int a=num(this,k+"Act",i==10?3:0),v=num(this,params[i],defaults[i]);
    row(condition(i,v),Monitor.actions[a],()->editRule(i,active,a,v));
   }
   if(count==0)note("אין כללים בקבוצה");
  }
  note("הכללים נבדקים מדי דקה בזמן ניטור. הפעולה מתבצעת בכניסה לתנאי בלבד.");
 }
 void editRule(int i,boolean enabled,int act,int value){
  String k=Monitor.keys[i];start(Monitor.labels[i],this::automate);
  Runnable save=()->{SharedPreferences.Editor ed=p.edit().putBoolean(k,enabled).putInt(k+"Act",act);if(!params[i].isEmpty())ed.putInt(params[i],value);ed.apply();automate();};
  action("שמירה",()->{if(enabled&&act==2){
   if(!authorized()||selected(this).isEmpty()){toast("נדרש חיבור ל־Shizuku ובחירת יישומים לבוסט");return;}
   confirm("להפעיל עצירה אוטומטית?","התראות עלולות להיפסק. הכלל יחול על הרשימה העדכנית של המסומנים.\n"+android.text.TextUtils.join("\n",selected(this)),save);
  }else save.run();});
  LinearLayout l=row("הפעלת הכלל","",null);Switch s=new Switch(this);styleSwitch(s);s.setChecked(enabled);s.setContentDescription("הפעלת הכלל");l.addView(s);click(l,s::toggle);s.setOnCheckedChangeListener((v,b)->editRule(i,b,act,value));
  section("מתי");
  if(i==5)line(page,"clock","שעה","",amount(i,value),()->new TimePickerDialog(this,(v,h,m)->editRule(i,enabled,act,h*60+m),value/60,value%60,true).show());
  else if(options[i].length>0)line(page,"chart",Monitor.labels[i],"",amount(i,value),()->choose("בחירת סף",Arrays.stream(options[i]).mapToObj(n->amount(i,n)).toArray(String[]::new),j->editRule(i,enabled,act,options[i][j])));
  else note(Monitor.labels[i]);
  section("מה יקרה");row("פעולה",Monitor.actions[act],()->choose("פעולה",Monitor.actions,j->editRule(i,enabled,j,value)));
  LinearLayout info=panel();add(info,label(enabled?condition(i,value)+"\n"+Monitor.actions[act]:"הכלל כבוי",14,ink,true),-2,0);
  if(!on(this,"watch"))note("הכלל יישאר מושהה עד להפעלת הניטור ברקע.");
 }

 void diagnose(){start("אבחון המכשיר",()->open(tab));File disk=root();if(percent(disk.getUsableSpace(),disk.getTotalSpace())>=85){LinearLayout l=panel();add(l,label("האחסון כמעט מלא",16,ink,true),-2,0);meter(l,percent(disk.getUsableSpace(),disk.getTotalSpace()),blue);add(l,label("כדאי לבדוק קבצים גדולים",13,muted,false),-2,6);row("סריקת אחסון","",()->{tab=1;scanNow();});}recommend();row("יישומים שהותקנו לאחרונה","מיון לפי תאריך התקנה",()->{sort=3;open(2);});row("שינוי בנפח הקבצים","השוואה לסריקה קודמת",()->{tab=1;scanNow();});}
 void recommend(){ActivityManager.MemoryInfo m=ram(this);File f=root();Intent b=battery(this);
  row(m.lowMemory||m.availMem<m.totalMem/10?"זיכרון זמין נמוך":"זיכרון זמין",size(m.availMem)+" · סף המערכת "+size(m.threshold),this::modes);
  row(f.getUsableSpace()<2L*1073741824?"מעט מקום פנוי":"אחסון",size(f.getUsableSpace())+" פנויים",()->open(1));
  row(b.getIntExtra("temperature",0)>=420?"הסוללה חמה · כדאי להפחית עומס":"טמפרטורת סוללה",heat(b),()->open(3));
  row("חיסכון בסוללה",getSystemService(PowerManager.class).isPowerSaveMode()?"פעיל · עשוי להגביל ביצועים":"כבוי",()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS,false));
  if(SDK_INT>=29)note("מצב עומס תרמי של המערכת · "+getSystemService(PowerManager.class).getCurrentThermalStatus()+" מתוך 6");
 }

 void stats(){
  start("נתוני המכשיר",null);Intent b=battery(this);int u=getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
  int lv=level(b);LinearLayout l=panel();pair(l,"סוללה",lv<0?"—":ltr(lv+"%"));add(l,label(b.getIntExtra("plugged",0)>0?"מחובר לחשמל":"ללא חיבור לחשמל",12,muted,false),-2,3);
  meter(l,lv,0xff10af96);int mv=b.getIntExtra("voltage",0);pair(l,mv>0?"מתח "+ltr(mv+" mV"):"מתח לא זמין","זרם "+(u==Integer.MIN_VALUE||u==0?"לא זמין":ltr(u/1000+" mA")));
  line(page,"bat","טמפרטורת סוללה","קריאת החיישן",ltr(heat(b)),null);
  boolean has=p.contains("sample0");row("היסטוריית סוללה",has?p.getString("rate","דגימות אחרונות"):"איסוף נתונים בזמן ניטור בלבד",this::history);
  row("בדיקת ביצועים",ltr(Build.MODEL+" · Android "+Build.VERSION.RELEASE),this::diagnose);
  boolean compare=storage(this)&&((scan!=null&&scan.prev!=0)||(savedScan!=null&&savedScan.prev!=0));row("השוואת סריקות",compare?"מאז "+date((scan!=null?scan:savedScan).prev):"נדרשות שתי סריקות",compare?()->{tab=1;if(scan==null)scan=savedScan;changes();}:null);
 }
 void history(){
  start("היסטוריית סוללה",this::stats);
  if(p.contains("sample0")){
   section("דגימות אחרונות");LinearLayout chart=box(true);chart.setLayoutDirection(0);chart.setGravity(Gravity.BOTTOM);add(panel(),chart,-2,0);
   for(int j=5;j>=0;j--){long time=p.getLong("sample"+j,0);if(time==0)continue;int n=num(this,"pct"+j,0);LinearLayout l=box(false);
    add(l,centered(n+"%",11,ink,true),-2,0);View bar=new View(this);bar.setBackground(shape(blue,4));LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(dp(16),dp(Math.max(2,n)));a.gravity=1;l.addView(bar,a);
    add(l,centered(new SimpleDateFormat("HH:mm",Locale.US).format(new Date(time)),10,muted,false),-2,2);share(chart,l);
   }
   note("דגימה אחרונה · "+date(p.getLong("sample0",0)));
  }else note("עדיין אין דגימות. הפעלת ניטור ברקע תתחיל לאסוף אותן.");
  row("הגדרות ניטור","",this::automate);
  for(int d=0;d<7;d++){String line=p.getString("day"+Monitor.day(d),"");if(!line.isEmpty())row(d==0?"היום":Monitor.day(d),line,null);}
 }

 void clean(){
  if(!storage(this))scan=savedScan=null;

  if(scan!=null){results();return;}
  start("ניקוי אחסון",null);File f=root();LinearLayout l=panel(),r=box(true),t=box(false);add(l,r,-2,0);share(r,t);
  add(t,label(size(f.getUsableSpace()),24,ink,true),-2,0);add(t,label("מקום פנוי",13,muted,false),-2,0);
  r.addView(btn(storage(this)?"סריקה":"מתן גישה",true,this::scanNow),-2,-2);int n=percent(f.getUsableSpace(),f.getTotalSpace());meter(l,n,blue);add(l,label("אחסון בשימוש · "+ltr(n+"%"),12,muted,false),-2,8);
  if(savedScan!=null&&storage(this))row("תוצאות אחרונות",date(p.getLong("last",0)),()->{scan=savedScan;results();});
  section("אפשרויות ניקוי");row("סל המחזור","שחזור או מחיקה לצמיתות",this::trash);row("תיקיות מוגנות","הגנה מפני העברה לסל",this::protectedFiles);
  note("הסריקה בודקת קבצים גלויים באחסון המשותף הראשי. תיקיות פרטיות, מוסתרות וכרטיסים חיצוניים אינם נכללים.");
  if(p.contains("deleted"))note("נמחקו לצמיתות · "+size(p.getLong("deleted",0)));
 }
 Fileset savedScan;
 void results(){
  start("תוצאות הסריקה",()->{savedScan=scan;scan=null;clean();});action("סריקה חוזרת",this::scanNow);
  LinearLayout info=panel();add(info,label(size(sum(scan.all)),23,ink,true),-2,0);add(info,label(scan.all.size()+" פריטים שנסרקו · "+scan.skipped+" תיקיות לא נגישות",12,muted,false),-2,4);
  row("סל המחזור","",this::trash);

  row("מפת אחסון","חלוקה לפי תיקיות וגודל",()->map(root()));row("מה השתנה?",scan.prev==0?"זו הסריקה הראשונה":"מאז "+date(scan.prev),this::changes);
  row("קבצים כפולים","השוואת תוכן מלאה ובחירת העותקים",()->dups(false));row("תמונות דומות","השוואה חזותית באותה דקת שינוי",()->dups(true));
  filter("קבצים מעל 100 MB",e->e.bytes>=104857600L);
  filter("הורדות בנות יותר מ־30 יום",e->e.f.getPath().contains("/Download/")&&now()-e.time>2592000000L);
  section("לפי סוג");
  for(int i=0;i<12;i++){int j=i;if(scan.counts[i]>0)filter(names[i],e->e.kind==j);}
 }

 void scanNow(){
  if(!storage(this)){permissions();return;}start("סריקת אחסון",this::clean);action("עצירה",this::clean);
  int id=epoch;TextView status=label("מתחיל סריקה…",15,ink,true);add(panel(),status,-2,0);
  async("בודק קבצים במכשיר. לא מתבצעת מחיקה.",()->Fileset.scan(this,msg->runOnUiThread(()->{if(id==epoch)status.setText(msg);})),x->{savedScan=null;scan=x;results();});
 }

 long sum(Collection<Entry> list){long b=0;for(Entry e:list)b+=e.bytes;return b;}
 void filter(String title,Predicate<Entry> fn){List<Entry> a=new ArrayList<>();for(Entry e:scan.all)if(fn.test(e)){e.keeper=null;a.add(e);}line(page,iconFor(title),title,a.size()+" פריטים",size(sum(a)),()->{
  if(title.equals(names[0])){start(title,this::clean);async("משווה גרסאות וחתימות…",()->{apks(this,a);return a;},x->list(title,x));}else list(title,a);});}
 void changes(){start("מה השתנה?",this::clean);note(scan.prev==0?"בסריקה הבאה יוצגו ההפרשים":"שינוי נטו מאז "+date(scan.prev));for(int i=0;i<12;i++)if(scan.delta[i]!=0)row(names[i],(scan.delta[i]>0?"+":"−")+size(Math.abs(scan.delta[i])),null);}
 void map(File dir){
  start(dir.equals(root())?"מפת האחסון":dir.getName(),()->{if(dir.equals(root()))clean();else map(dir.getParentFile());});
  Map<File,Long> totals=new HashMap<>();Map<File,Entry> files=new HashMap<>();
  for(Entry e:scan.all)if(e.f.getPath().startsWith(dir+"/")){File child=new File(dir,e.f.getPath().substring(dir.getPath().length()+1).split("/",2)[0]);totals.merge(child,e.bytes,Long::sum);if(child.equals(e.f))files.put(child,e);}
  List<File> a=new ArrayList<>(totals.keySet());a.sort((x,y)->Long.compare(totals.get(y),totals.get(x)));
  Consumer<File> visit=f->{if(files.containsKey(f))details(files.get(f),()->map(dir));else map(f);};
  if(a.isEmpty())return;

  int[] palette={0xff235bea,0xff11ac9c,0xff8e73e0,0xff4786b7,0xff8092a8};long total=0;for(long b:totals.values())total+=b;final long amount=total;
  note(dir.toString());LinearLayout plot=box(true);add(page,plot,20,14);
  if(total>0)for(int j=0;j<Math.min(a.size(),5);j++){
   long n=totals.get(a.get(j));if(j==4)for(int k=5;k<a.size();k++)n+=totals.get(a.get(k));
   if(n==0)continue;View bar=new View(this);bar.setBackground(shape(palette[j],4));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,(float)n/total);lp.leftMargin=dp(1);plot.addView(bar,lp);
  }
  if(a.size()>5)note("הפלח האחרון כולל את שאר הפריטים");
  int[] index={0};paginate(a,f->{long n=totals.get(f);LinearLayout l=line(page,null,f.getName(),amount==0?"—":ltr(String.format(Locale.US,"%.1f%%",100.0*n/amount)),size(n),()->visit.accept(f));View dot=new View(this);dot.setBackground(shape(palette[Math.min(4,index[0]++)],6));l.addView(dot,0,new LinearLayout.LayoutParams(dp(11),dp(11)));});
 }
 <T> void paginate(List<T> a,Consumer<T> render){
  int[] cursor={0};int id=epoch;
  nextPage=new Runnable(){public void run(){
   if(id!=epoch||nextPage!=this)return;int max=Math.min(a.size(),cursor[0]+25);
   while(cursor[0]<max)render.accept(a.get(cursor[0]++));
   if(cursor[0]>=a.size()){nextPage=null;if(a.size()>25){TextView end=centered("כל הפריטים מוצגים",12,muted,false);add(appScreen?appList:page,end,-2,9);}}
  }};nextPage.run();
  scroll.setOnScrollChangeListener((v,x,y,ox,oy)->{if(id==epoch&&nextPage!=null&&y+v.getHeight()+dp(300)>page.getHeight())nextPage.run();});
 }

 Set<Entry> marked=new LinkedHashSet<>();TextView moveButton;
 void summary(){moveButton.setVisibility(marked.isEmpty()?8:0);moveButton.setText("העברה לסל  ·  "+marked.size()+"  ·  "+size(sum(marked)));}
 void selectBar(){moveButton=btn("",true,()->moveMarked());body.addView(moveButton,1,new LinearLayout.LayoutParams(-2,-2){{gravity=1;bottomMargin=dp(6);}});summary();}
 void item(Entry e,Runnable redraw,boolean keep){
  boolean allowed=safe(this,e.f)&&!keep;

  LinearLayout l=line(page,e.kind==1?"video":e.kind==4||e.kind==5?"photo":"file",e.f.getName(),e.f.getParentFile().getName()+(e.note.isEmpty()?"":" · "+e.note)+(allowed?"":keep?" · עותק שמור":" · מוגן"),size(e.bytes),()->details(e,redraw));
  LinearLayout texts=(LinearLayout)l.getChildAt(1);TextView name=(TextView)texts.getChildAt(0);name.setSingleLine();name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
  if(allowed){
   CheckBox v=new CheckBox(this);v.setChecked(marked.contains(e));v.setContentDescription("בחירת "+e.f.getName());v.setButtonTintList(ColorStateList.valueOf(blue));
   v.setOnCheckedChangeListener((b,k)->{if(k)marked.add(e);else marked.remove(e);summary();});
   if(selecting||!marked.isEmpty()){l.removeViewAt(0);l.addView(v,0);click(l,v::toggle);}
   l.setOnLongClickListener(q->{if(!selecting){marked.add(e);selecting=true;redraw.run();}else details(e,redraw);return true;});
  }
 }
 boolean selecting;
 void fileSelect(Runnable redraw){action(selecting||!marked.isEmpty()?"ביטול":"בחירה",()->{selecting=!(selecting||!marked.isEmpty());marked.clear();redraw.run();});selectBar();}

 void list(String title,List<Entry> a){selecting=false;marked.clear();fileList(title,a);}
 void fileList(String title,List<Entry> a){
  start(title,this::clean);Runnable again=()->fileList(title,a);fileSelect(again);
  if(a.isEmpty())note("אין פריטים בקטגוריה");
  if(title.equals(names[0]))small("בחירת גרסאות ישנות בלבד",()->{marked.clear();for(Entry e:a)if((e.note.contains("עותק ישן")||e.note.contains("מותקנת גרסה חדשה"))&&safe(this,e.f))marked.add(e);again.run();});
  if(title.equals(names[1]))small("מיון לפי משך הסרטון",()->{start(title,this::clean);async("קורא משכי סרטונים…",()->{Map<Entry,Long> times=new HashMap<>();for(Entry e:a){android.media.MediaMetadataRetriever m=new android.media.MediaMetadataRetriever();try{m.setDataSource(e.f.toString());long t=Long.parseLong(m.extractMetadata(9))/1000;times.put(e,t);e.note=String.format(Locale.US,"%d:%02d",t/60,t%60);}catch(Exception ignored){}finally{m.release();}}a.sort((x,y)->Long.compare(times.getOrDefault(y,0L),times.getOrDefault(x,0L)));return a;},v->again.run());});
  paginate(a,e->item(e,again,false));
 }
 void dups(boolean similar){
  selecting=false;marked.clear();start(similar?"תמונות דומות":"כפילויות",this::clean);
  async("משווה קבצים במכשיר…",()->scan.groups(this,similar),g->groupList(g,similar));
 }
 void groupList(List<List<Entry>> groups,boolean similar){groupPage(groups,similar,0);}
 void groupPage(List<List<Entry>> groups,boolean similar,int pos){
  start(similar?"תמונות דומות":"עותקים זהים",this::clean);
  if(groups.isEmpty()){note("לא נמצאו קבוצות מתאימות");return;}
  List<Entry> group=groups.get(pos);
  Runnable redraw=()->groupPage(groups,similar,pos);
  fileSelect(redraw);
  LinearLayout controls=box(true);add(page,controls,-2,0);
  if(pos>0)controls.addView(btn("הקודמת",false,()->groupPage(groups,similar,pos-1)),-2,-2);
  share(controls,centered("קבוצה "+(pos+1)+" מתוך "+groups.size(),13,muted,false));
  if(pos+1<groups.size())controls.addView(btn("הבאה",false,()->groupPage(groups,similar,pos+1)),-2,-2);
  LinearLayout info=panel();pair(info,group.size()+(similar?" תמונות":" עותקים"),size(sum(group)));
  add(info,label(similar?"דמיון חזותי בלבד. יש לבדוק לפני בחירה.":"הקובץ הראשון נשמר במכשיר.",13,ink,false),-2,4);
  if(!similar)line(page,"copy","בחירת עותקים","בקבוצה הנוכחית או בכל הקבוצות",null,()->choose("בחירת עותקים מיותרים",new String[]{"בקבוצה הנוכחית","בכל הקבוצות"},choice->{
   for(List<Entry> g:groups)if(choice==1||g==group)for(Entry e:g.subList(1,g.size()))if(safe(this,e.f))marked.add(e);
   selecting=true;redraw.run();
  }));
  if(!marked.isEmpty())note("הסכום בתחתית כולל בחירות מכל הקבוצות");
  paginate(group,e->item(e,redraw,e==group.get(0)));
 }
 void details(Entry e,Runnable again){
  File f=e.f;start("פרטי קובץ",again);note(f+"\n"+size(e.bytes)+" · "+date(e.time)+"\n"+e.note);
  if(e.kind==4||e.kind==5){ImageView v=new ImageView(this);add(page,v,220,6);BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.toString(),o);o.inSampleSize=Math.max(1,Math.max(o.outWidth,o.outHeight)/650);o.inJustDecodeBounds=false;v.setImageBitmap(BitmapFactory.decodeFile(f.toString(),o));}
  if(e.kind==0&&e.note.contains("חתימה שונה"))note("החתימה שונה מהיישום המותקן. אין אפשרות לעדכן ישירות.");
  if(e.kind!=10)small("שיתוף קובץ",()->{try{
   Uri uri=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".files",f);String type=getContentResolver().getType(uri);
   go(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType(type==null?"*/*":type).putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"שיתוף"));
  }catch(Exception error){toast("אין אפשרות לשתף");}});
  if(e.kind!=10)button(e.kind==0&&f.getName().endsWith(".apk")?"פתיחת מתקין המערכת":"פתיחה בתצוגה מקדימה",()->{try{Uri u=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".files",f);String mime=getContentResolver().getType(u);go(new Intent(Intent.ACTION_VIEW).setDataAndType(u,mime==null?"*/*":mime).addFlags(1));}catch(Exception ex){toast("אין אפשרות לפתוח");}});
  small("פתיחה בתיקייה",()->map(f.getParentFile()));
  for(File protect:new File[]{f,f.getParentFile()})if(!protect.equals(root()))small((on(this,"safe:"+protect)?"ביטול הגנה · ":"הגנה · ")+protect.getName(),()->{set(this,"safe:"+protect,!on(this,"safe:"+protect));marked.removeIf(x->!safe(this,x.f));again.run();});
  small("העדפת תיקייה זו בכפילויות",()->{p.edit().putString("keep",f.getParent()).apply();toast("יחול בסריקת הכפילויות הבאה");});
 }
 void protectedFiles(){start("קבצים מוגנים",()->open(tab));row("תיקייה מועדפת",p.getString("keep","לא נבחרה"),()->{p.edit().remove("keep").apply();protectedFiles();});note("להוספת הגנה יש לפתוח פרטי קובץ. הקשה על פריט כאן תאפשר להסיר הגנה.");for(String k:p.getAll().keySet())if(k.startsWith("safe:")&&on(this,k))row(k.substring(5),"מוגן",()->confirm("להסיר הגנה?",k.substring(5),()->{set(this,k,false);protectedFiles();}));}
 void moveMarked(){
  if(marked.isEmpty()){toast("סמן פריטים תחילה");return;}
  List<Entry> copy=new ArrayList<>(marked);confirm("להעביר "+copy.size()+" פריטים לסל?","הסל הפרטי עדיין תופס מקום. הסרת טורבו או ניקוי נתוני האפליקציה ימחקו את הסל לצמיתות.\n"+size(sum(copy)),()->{
   start("העברה לסל",this::trash);scan=savedScan=null;async("מעביר קבצים…",()->{int done=0;for(Entry e:copy){if(Thread.currentThread().isInterrupted())break;if(move(this,e))done++;}return done;},n->{toast("הועברו "+n+" מתוך "+copy.size());trash();});});
 }
 void trash(){
  start("סל המחזור",this::clean);List<String> ids=new ArrayList<>();long total=0;
  for(String k:p.getAll().keySet())if(k.startsWith("trash:")){String id=k.substring(6);ids.add(id);total+=new File(bin(this),id).length();}
  pair(panel(),ids.size()+" פריטים בסל",size(total));expiry(this::trash);note("הקבצים עדיין תופסים מקום. הסרת טורבו תמחק את הסל. שחזור לא ידרוס קובץ קיים.");
  if(!ids.isEmpty()){action("שחזור הכול",()->trashAction(ids,true));TextView empty=btn("ריקון הסל",false,()->trashAction(ids,false));empty.setTextColor(dark?0xffff9ba5:0xffb52b43);page.addView(empty,-2,-2);}
  paginate(ids,id->line(page,"file",new File(p.getString("trash:"+id,"")).getName(),trashDate(id),"פעולות",()->choose("בחירת פעולה",new String[]{"שחזור","מחיקה לצמיתות"},i->trashAction(Collections.singletonList(id),i==0))));
 }
 String trashDate(String id){long t=Long.parseLong(id.substring(0,id.indexOf('-')));int days=num(this,"expiry",0);return date(t)+(days>0?" · ריקון מ־"+date(t+86400000L*days):"");}
 void trashAction(List<String> ids,boolean restore){confirm(restore?"לשחזר?":"למחוק לצמיתות?",ids.size()+" פריטים"+(restore?"":" · אין אפשרות לשחזר"),()->{long before=root().getUsableSpace();scan=savedScan=null;start("סל המחזור",this::clean);async("מעדכן…",()->{int n=0;for(String id:ids){if(Thread.currentThread().isInterrupted())break;if(finishTrash(this,id,restore))n++;}return n;},n->{toast("בוצע עבור "+n+" מתוך "+ids.size()+(restore?"":" · שינוי במקום הפנוי "+size(Math.max(0,root().getUsableSpace()-before))));trash();});});}

 static class App {String id,name;PackageInfo info;long used;volatile long bytes,cache=-1;boolean fixed;Drawable icon;}
 int sort,days;List<App> data;String query="";boolean system,choosing,loading,hasUsage;
 ExecutorService metadata=Executors.newSingleThreadExecutor();Future<?> sizes;int generation;
 LinearLayout appList;TextView countLabel,appStatus,batch;EditText search;boolean appScreen;
 void apps(){
  start("יישומים",null);if(sizes!=null)sizes.cancel(true);int gen=++generation;
  hasUsage=usage(this);if(!hasUsage){days=0;if(sort==1||sort==2)sort=0;}
  boolean include=system,historyAllowed=hasUsage;
  async("טוען שמות יישומים…",()->{
   PackageManager pm=getPackageManager();List<App> result=new ArrayList<>();
   Map<String,UsageStats> history=Collections.emptyMap();
   if(historyAllowed)try{history=getSystemService(UsageStatsManager.class).queryAndAggregateUsageStats(now()-365L*86400000,now());}catch(Exception ignored){}
   for(PackageInfo pi:pm.getInstalledPackages(0)){
    if(Thread.currentThread().isInterrupted())throw new CancellationException();
    ApplicationInfo ai=pi.applicationInfo;if(ai==null||getPackageName().equals(pi.packageName)||!include&&(ai.flags&1)!=0)continue;
    App a=new App();a.id=pi.packageName;a.info=pi;a.name=ai.loadLabel(pm).toString();a.bytes=new File(ai.sourceDir).length();
    UsageStats u=history==null?null:history.get(a.id);if(u!=null)a.used=u.getLastTimeUsed();result.add(a);
   }return result;
  },result->{
   data=result;loading=SDK_INT>=26&&hasUsage&&!data.isEmpty();processed=0;showApps();
   if(loading)sizes=metadata.submit(()->{
    int current=0;
    for(App a:result){
     if(Thread.currentThread().isInterrupted())return;
     try{StorageStats st=getSystemService(StorageStatsManager.class).queryStatsForPackage(a.info.applicationInfo.storageUuid,a.id,android.os.Process.myUserHandle());a.bytes=st.getAppBytes()+st.getDataBytes();a.cache=st.getCacheBytes();}catch(Exception ignored){}
     int n=++current;if(n%3==0||n==result.size())runOnUiThread(()->{
      if(generation!=gen||isDestroyed())return;processed=n;loading=n<result.size();
      if(appScreen){updateProgress();if(!loading&&scroll.getScrollY()==0&&!search.hasFocus()&&!choosing)drawApps();else {
       for(Map.Entry<App,TextView> e:shown.entrySet())e.getValue().setText(appBytes(e.getKey()));
       if(!loading&&sort<=1){appStatus.setVisibility(0);appStatus.setText("חישוב הנפחים הושלם · הקשה לעדכון הסדר");click(appStatus,()->{appStatus.setVisibility(8);drawApps();scroll.scrollTo(0,0);});}
      }}
     });
    }
   });
  });
 }
 int processed;
 Map<App,TextView> shown=new HashMap<>();
 String appBytes(App a){return a.cache>=0?size(a.bytes):loading?"…":"בסיס "+size(a.bytes);}
 void updateProgress(){
  appStatus.setVisibility(loading||!hasUsage?0:8);
  appStatus.setText(loading?"מחשב נפחים  ·  "+ltr(processed+" / "+data.size()):"גודל בסיס בלבד · מתן גישה לנתוני שימוש");
 }
 String[] sorts={"גודל","מטמון","שימוש אחרון","התקנה אחרונה","שם"};
 long val(App a){return sort==0?a.bytes:sort==1?a.cache:sort==2?a.used:a.info.firstInstallTime;}
 void showApps(){
  start("יישומים",null);appScreen=true;
  action(choosing?"סיום":"בחירה",()->{choosing=!choosing;showApps();});
  LinearLayout field=box(true);field.setBackground(shape(soft,15));pad(field,10,0);add(page,field,-2,3);field.addView(new Glyph("search",muted),dp(17),dp(17));
  search=new EditText(this);search.setBackground(null);search.setHint("חיפוש יישום");search.setHintTextColor(muted);search.setTextColor(ink);search.setSingleLine();search.setTextSize(14);search.setText(query);search.setSelection(query.length());search.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);search.setImeOptions(3);pad(search,6,7);share(field,search);
  Glyph config=new Glyph("cfg",days!=0||system?blue:muted);config.setContentDescription("סינון יישומים");LinearLayout filter=box(true);filter.setGravity(17);filter.addView(config,dp(19),dp(19));filter.setContentDescription("סינון יישומים");click(filter,this::filters);field.addView(filter,dp(42),dp(41));
  search.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence t,int a,int b,int c){}
   public void onTextChanged(CharSequence t,int a,int b,int c){}
   public void afterTextChanged(android.text.Editable t){query=t.toString();search.removeCallbacks(redrawApps);search.postDelayed(redrawApps,180);}
  });
  search.setOnEditorActionListener((v,i,k)->{v.clearFocus();getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(v.getWindowToken(),0);drawApps();return true;});
  appStatus=label("",12,blue,false);add(page,appStatus,-2,4);if(!hasUsage)click(appStatus,this::permissions);updateProgress();
  LinearLayout tools=box(true);add(page,tools,-2,0);countLabel=label("",12,muted,false);share(tools,countLabel);
  tools.addView(btn("לפי "+sorts[sort]+"  ⌄",false,()->choose("מיון",sorts,i->{sort=i;showApps();})),-2,-2);
  batch=btn("",true,this::appActions);if(choosing){note("סימון נשמר לבוסט ולאוטומציות");body.addView(batch,1,new LinearLayout.LayoutParams(-2,-2){{gravity=1;bottomMargin=dp(5);}});}updateBatch();
  appList=box(false);add(page,appList,-2,0);drawApps();
 }
 Runnable redrawApps=()->{if(appScreen){drawApps();scroll.scrollTo(0,0);}};
 void updateBatch(){int n=selected(this).size();batch.setText("פעולות על "+n+" מסומנים");batch.setVisibility(n==0?8:0);}
 void filters(){
  String[] periods={"כל התקופות","ללא שימוש 30 יום","ללא שימוש 60 יום","ללא שימוש 90 יום","אין שימוש מתועד בשנה האחרונה"};
  int[] values={0,30,60,90,-1};
  int[] period={0};for(int i=0;i<values.length;i++)if(days==values[i])period[0]=i;
  sheet("סינון יישומים",l->{Dialog d=(Dialog)l.getTag();
   LinearLayout when=line(l,"clock","זמן ללא שימוש",periods[period[0]],"",null);
   TextView desc=(TextView)((LinearLayout)when.getChildAt(1)).getChildAt(1);
   click(when,()->{if(!hasUsage){d.dismiss();permissions();return;}choose("ללא שימוש",periods,i->{period[0]=i;desc.setText(periods[i]);});});
   LinearLayout sys=line(l,"apps","הצגת יישומי מערכת","","",null);
   Switch sw=new Switch(this);styleSwitch(sw);sw.setChecked(system);sw.setContentDescription("הצגת יישומי מערכת");sys.addView(sw);click(sys,sw::toggle);
   LinearLayout actions=box(true);add(l,actions,-2,12);
   actions.addView(btn("איפוס",false,()->{period[0]=0;desc.setText(periods[0]);sw.setChecked(false);}),-2,-2);
   share(actions,new View(this));actions.addView(btn("הצגת תוצאות",true,()->{d.dismiss();days=values[period[0]];if(system!=sw.isChecked()){system=sw.isChecked();apps();}else showApps();}),-2,-2);
  });
 }
 void appActions(){
  choose("יישומים שסומנו בכל הרשימה",new String[]{"בוסט חזק","הגנה על המסומנים","הסרה ברצף","ניקוי בחירות"},i->{
   if(i==0){runBoost(1);return;}
   if(i==2){queue.clear();for(String pkg:selected(this))if(!locked(this,pkg))queue.add(pkg);if(queue.isEmpty()){toast("אין בחירות זמינות");return;}confirm("להתחיל הסרה?",android.text.TextUtils.join("\n",queue),this::removeNext);return;}
   for(String k:selected(this)){if(i==1)set(this,"lock:"+k,true);set(this,"pick:"+k,false);}showApps();
  });
 }
 void drawApps(){
  if(!appScreen)return;appList.removeAllViews();shown.clear();List<App> filtered=new ArrayList<>();String term=query.trim().toLowerCase(Locale.ROOT);
  for(App a:data)if((days==0||(days<0?a.used==0:Math.max(a.used,a.info.firstInstallTime)<now()-days*86400000L))&&(a.name+" "+a.id).toLowerCase(Locale.ROOT).contains(term))filtered.add(a);
  if(loading&&sort<=1)filtered.sort((a,b)->a.name.compareToIgnoreCase(b.name));
  else filtered.sort((a,b)->sort==4?a.name.compareToIgnoreCase(b.name):Long.compare(val(b),val(a)));
  countLabel.setText(filtered.size()+" יישומים"+(system||days!=0?" · סינון פעיל":""));
  paginate(filtered,a->{
   String last=sort==3?"התקנה · "+date(a.info.firstInstallTime):a.used==0?"אין נתוני שימוש":date(a.used);
   boolean protect=on(this,"lock:"+a.id),pick=on(this,"pick:"+a.id);
   LinearLayout l=line(appList,null,a.name,(protect?"מוגן · ":pick&&!choosing?"מסומן · ":"")+last,appBytes(a),()->app(a));
   shown.put(a,(TextView)l.getChildAt(1));
   ImageView image=new ImageView(this);try{if(a.icon==null)a.icon=a.info.applicationInfo.loadIcon(getPackageManager());image.setImageDrawable(a.icon);}catch(Exception ignored){}
   l.addView(image,0,new LinearLayout.LayoutParams(dp(31),dp(31)));
   if(choosing&&!locked(this,a.id)){
    CheckBox check=new CheckBox(this);check.setButtonTintList(ColorStateList.valueOf(blue));check.setContentDescription("סימון "+a.name);check.setChecked(pick);check.setOnCheckedChangeListener((v,b)->{set(this,"pick:"+a.id,b);updateBatch();});l.addView(check,0);click(l,check::toggle);l.setOnLongClickListener(v->{app(a);return true;});
   }else if(!choosing)l.setOnLongClickListener(v->{if(locked(this,a.id)){toast("היישום מוגן");return true;}choosing=true;set(this,"pick:"+a.id,true);showApps();return true;});
  });
 }

 ArrayDeque<String> queue=new ArrayDeque<>();
 void removeNext(){removing=!queue.isEmpty();if(removing){String id=queue.remove();set(this,"pick:"+id,false);go(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+id)));}else apps();}
 void app(App a){
  start(a.name,this::showApps);String id=a.id;LinearLayout infoBox=panel();pair(infoBox,a.cache<0?"גודל בסיס":"נפח כולל",size(a.bytes));pair(infoBox,"מתוכו מטמון",size(a.cache));action("פרטים",()->confirm("מידע על היישום",id+"\nגרסה "+a.info.versionName+"\nהתקנה "+date(a.info.firstInstallTime)+"\nעדכון "+date(a.info.lastUpdateTime) ,()->{}));
  Runnable info=()->go(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+id)));
  if(!locked(this,id)||on(this,"lock:"+id))row(on(this,"lock:"+id)?"הסרת הגנה":"הגנה מסגירה והסרה","כולל אוטומציות",()->{set(this,"lock:"+id,!on(this,"lock:"+id));set(this,"pick:"+id,false);app(a);});
  row("הגדרות היישום","ניהול פעילות רקע",info);
  if(!locked(this,id)){
   small("עצירה כפויה",()->{if(shell==null){Guide.until=SystemClock.elapsedRealtime()+8000;info.run();}else single(a,0);});
   small("ניקוי מטמון בלבד",()->{if(shell!=null)single(a,1);else confirm("ניקוי ידני","בהגדרות בחר אחסון ואז ניקוי מטמון. ניקוי נתונים ימחק גם את הגדרות היישום.",info);});

  }
  row("גיבוי ושיתוף קובצי התקנה","",()->choose("קובצי התקנה",new String[]{"גיבוי","שיתוף"},i->backup(a,i==1)));if(!locked(this,id))small("הסרה",()->go(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+id))));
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
