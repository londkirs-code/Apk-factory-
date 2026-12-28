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
 ExecutorService pool=Executors.newSingleThreadExecutor();Future<?> work;volatile int epoch;Fileset scan;boolean started,away;Runnable back;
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
  pad(v,primary?19:8,7);if(primary)v.setBackground(shape(accent,24));click(v,r);return v;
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
 void meter(LinearLayout l,int pct,boolean battery){
  int color=Pulse.tone(pct,battery,dark);
  View v=new View(this){protected void onDraw(Canvas c){Paint a=new Paint(3);float h=getHeight();a.setColor(dark?0xff354663:0xffdce6fa);c.drawRoundRect(0,0,getWidth(),h,h/2,h/2,a);a.setColor(color);c.drawRoundRect(getWidth()*(1-Math.min(100,Math.max(0,pct))/100f),0,getWidth(),h,h/2,h/2,a);}};
  add(l,v,on(this,"lite")?4:7,10);
 }

 void styleSwitch(Switch s){
  int[][] states={{android.R.attr.state_checked},{}};
  s.setThumbTintList(new ColorStateList(states,new int[]{blue,dark?0xffb6c4d9:0xff8896ab}));
  s.setTrackTintList(new ColorStateList(states,new int[]{dark?0xff476ba4:0xffadc7ff,dark?0xff506079:0xffdbe2ed}));
 }
 Switch toggle(String title,String detail,String key){LinearLayout l=row(title,detail,null);Switch s=new Switch(this);s.setContentDescription(title);s.setChecked(on(this,key));styleSwitch(s);s.setOnCheckedChangeListener((v,b)->{set(this,key,b);if(key.equals("watch")||key.equals("float"))monitor();});l.addView(s);click(l,s::toggle);return s;}
  void appIcon(View target,String id){
   if(!(target instanceof LinearLayout)||id==null||id.isEmpty())return;
   LinearLayout l=(LinearLayout)target;
   if(l.getChildCount()>0&&l.getChildAt(0) instanceof Glyph)l.removeViewAt(0);
   ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
   l.addView(image,0,new LinearLayout.LayoutParams(dp(31),dp(31)));AppIndex.bind(image,id);
  }
  LinearLayout appRow(String title,String detail,String id,Runnable run){
   LinearLayout l=line(page,null,title,detail,null,run);appIcon(l,id);return l;
  }
  Switch appToggle(String title,String detail,String id,String key){
   Switch s=toggle(title,detail,key);appIcon((View)s.getParent(),id);return s;
  }
  LinearLayout appResultRow(String[] result){
   LinearLayout l=line(page,"apps",result[0],result[1],"",null);
   if(result.length>2)appIcon(l,result[2]);return l;
  }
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
  int ix=num(this,"accent",0);accent=new int[]{0xff1953e5,0xff007766,0xff7240c9,0xffa52d54}[ix];blue=dark?new int[]{0xff93baff,0xff64e3c8,0xffc6afff,0xffffa6c2}[ix]:accent;
  soft=(dark?new int[]{0xff1d3050,0xff153c3a,0xff30264e,0xff46253b}:new int[]{0xffedf3ff,0xffe4f7f2,0xfff1ebff,0xffffebf2})[ix];
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(card);getWindow().getDecorView().setSystemUiVisibility(dark?0:8192|(SDK_INT>=26?16:0));
  body=box(false);body.setBackgroundColor(bg);body.setLayoutDirection(1);scroll=new ScrollView(this);scroll.setFillViewport(true);body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));nav=box(true);nav.setBackgroundColor(card);pad(nav,0,3);add(body,nav,-2,0);setContentView(body);
 }

 String[] tabs={"בית","ניקוי","יישומים","נתונים","הגדרות"};
 void start(String title,Runnable up){
  waiting=null;board=null;if(ramFooter!=null){body.removeView(ramFooter);ramFooter=null;}
  closeDisplay();ramPage=false;
  if(planning){planning=false;Status.clear(this);}
  getWindow().setStatusBarColor(bg);getWindow().getDecorView().setSystemUiVisibility(dark?0:8192|(SDK_INT>=26?16:0));
  media.cancel();if(moveButton!=null){body.removeView(moveButton);moveButton=null;}if(search!=null)search.removeCallbacks(redrawApps);if(batch!=null)body.removeView(batch);appScreen=false;shown.clear();epoch++;if(work!=null)work.cancel(true);runPaused=false;back=up;nextPage=null;scroll.setOnScrollChangeListener(null);scroll.clearFocus();if(page!=null)scroll.removeView(page);
  page=box(false);page.setGravity(Gravity.TOP);page.setPadding(dp(17),dp(5),dp(17),dp(16));scroll.addView(page);scroll.scrollTo(0,0);enter(page);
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
  if(planning||displayRun!=null){t.setVisibility(8);bar.setVisibility(8);}
  work=pool.submit(()->{try{T result=fn.call();runOnUiThread(()->{if(id==epoch){page.removeView(t);page.removeView(bar);ok.accept(result);}});}catch(Exception ex){if(!(ex instanceof CancellationException)&&!Thread.currentThread().isInterrupted())Journal.error(this,msg,ex);runOnUiThread(()->{if(id==epoch){if(planning){closeDisplay();planning=false;Status.clear(this);}bar.setVisibility(8);t.setVisibility(0);((TextView)t).setText("הפעולה הופסקה · "+ex.getClass().getSimpleName());}});}});
 }
 protected void onCreate(Bundle b){super.onCreate(b);AppIndex.warm(this);if(b!=null)exporting=b.getInt("exporting",-1);p=prefs(this);theme();if(num(this,"shortcutBuild",0)!=BuildConfig.VERSION_CODE)Shortcuts.install(this);bind(this);pool.execute(()->expire(this));if(b!=null&&b.getInt("step",-1)>=0){intro(b.getInt("step"));if(b.getBoolean("advanced"))morePermissions();}else if(!on(this,"ready"))intro(0);else if(b!=null){open(b.getInt("tab",0));waiting=b.getBundle("runPermission");if(waiting==null&&b.getBoolean("ramBoard"))ramBoard(b.getInt("preview",defaultPlan()));}else{dispatch(getIntent());if(num(this,"seen",0)<BuildConfig.VERSION_CODE&&Intent.ACTION_MAIN.equals(getIntent().getAction())){p.edit().putInt("seen",BuildConfig.VERSION_CODE).apply();news();}}}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("exporting",exporting);b.putBoolean("ramBoard",board!=null);if(board!=null)b.putInt("preview",board.plan);if(waiting!=null)b.putBundle("runPermission",waiting);b.putInt("step",step);b.putBoolean("advanced",advanced);b.putInt("tab",tab);}
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(step<0&&stops==null&&!planning&&waiting==null){away=false;dispatch(i);}}
 void dispatch(Intent i){
  String a=i.getAction();boolean local=p.contains("localToken")&&p.getString("localToken","").equals(i.getStringExtra("localToken"));
  open(0);if(a==null)return;
  switch(a){
   case "scan":tab=1;scanNow();return;
   case "plans":case "menu":plans();return;
   case "android.service.quicksettings.action.QS_TILE_PREFERENCES":surfaces();return;
   case "refresh":Widgets.refresh(this);if(on(this,"watch"))monitor();toast("הנתונים רועננו");return;
   case "watchTile":case "floatTile":
    if(local){
     String key=a.equals("watchTile")?"watch":"float";
     if(key.equals("float")&&!Settings.canDrawOverlays(this)){morePermissions();return;}
     set(this,key,!on(this,key));if(key.equals("float")&&on(this,key))set(this,"watch",true);
     monitor();toast(on(this,key)?"הופעל":"כובה");moveTaskToBack(true);
    }return;
   case "boost":case "shortcut":case "tile":case "notice":case "float":startWithAccess(Plans.current(this,a.equals("boost")?"shortcut":a),local);return;
  }
  if(a.matches("plan:[0-9]{1,6}"))startWithAccess(Integer.parseInt(a.substring(5)),local);
  if(local&&a.matches("widget:[0-9]{1,9}"))startWithAccess(Widgets.plan(this,Integer.parseInt(a.substring(7))),true);
 }
 protected void onPause(){super.onPause();away=true;if(displayRun!=null&&displayRun.demo)closeDisplay();}
 protected void onResume(){super.onResume();bind(this);if(waiting!=null){away=false;returnedFromPermission(0);return;}if(away&&stops!=null){away=false;stops.returned();return;}if(away&&!planning){if(board!=null)ramBoard(board.plan);else if(ramPage)ramOptions();else if(step==3||permissionPage)refreshPermissions();else if(removing)removeNext();else if(tab==0&&back==null&&step<0)open(0);}away=false;}
 protected void onDestroy(){closeDisplay();if(planning||stops!=null)Status.clear(this);if(stops!=null){stops.clear();stops=null;}epoch++;generation++;media.cancel();previews.shutdownNow();metadata.shutdownNow();pool.shutdownNow();super.onDestroy();}
 public void onBackPressed(){if(stops!=null){stops.cancel();return;}if(planning){cancelPlan();return;}if(back!=null)back.run();else if(appScreen&&choosing){choosing=false;showApps();}else if(tab!=0)open(0);else super.onBackPressed();}
 public boolean onKeyDown(int k,KeyEvent e){if(step>=0&&step<3&&(k==23||k==66)){if(e.getRepeatCount()==0)page.performClick();return true;}if(getCurrentFocus() instanceof EditText)return super.onKeyDown(k,e);if(step<0&&back==null&&(k==10||k==13)){open((tab+(k==10?4:1))%5);return true;}if(k==9||k==15||k==10||k==13){int dir=k==9?33:k==15?130:k==10?66:17;View v=getCurrentFocus(),n=v==null?page.focusSearch(dir):v.focusSearch(dir);if(n!=null)n.requestFocus();else scroll.arrowScroll(dir);return true;}return super.onKeyDown(k,e);}
 boolean permissionPage,removing;
 void open(int i){if(i!=2)choosing=false;permissionPage=false;step=-1;tab=i;switch(i){case 0:main();break;case 1:clean();break;case 2:apps();break;case 3:stats();break;case 4:options();}}

 void main(){
  start("פינוי זיכרון",null);action(planName(defaultPlan())+"  ⌄",this::ramBoard);
  ActivityManager.MemoryInfo m=ram(this);File f=root();int pct=percent(m.availMem,m.totalMem);
  LinearLayout l=panel(),top=box(true),texts=box(false);add(l,top,-2,0);share(top,texts);
  add(texts,label("זיכרון RAM פנוי",13,muted,false),-2,0);TextView ramView=label("",on(this,"lite")?20:25,ink,true);add(texts,ramView,-2,0);ramView.setText(size(m.availMem));
  TextView clear=btn("פינוי RAM",true,this::quick);clear.setMinHeight(dp(48));clear.setOnLongClickListener(v->{plans();return true;});top.addView(clear,-2,-2);click(texts,this::ramBoard);meter(l,pct,false);pair(l,"RAM בשימוש "+ltr(pct+"%"),"סה״כ "+size(m.totalMem));
  int missing=RamBoard.check(this,defaultPlan());
  if(missing!=RamBoard.OK){
   clear.setBackground(shape(dark?0xff343b46:0xffe4e7ec,22));clear.setOnClickListener(null);clear.setOnLongClickListener(null);clear.setLongClickable(false);RamBoard.disable(this,clear);
  }
  RamTimes.attach(this);
  TextView state=label(missing==RamBoard.OK?Plans.state(this,m)+"  ·  "+methodText():RamBoard.reasons[missing]+" · בחירת פרופיל",12,muted,false);add(l,state,-2,6);click(state,this::ramBoard);
  LinearLayout stats=box(true);add(page,stats,-2,10);
  for(int i=0;i<2;i++){int j=i;LinearLayout col=box(false);pad(col,6,9);int n=i==0?percent(f.getUsableSpace(),f.getTotalSpace()):level(battery(this));pair(col,i==0?"אחסון":"סוללה",n<0?"—":ltr(n+"%"));meter(col,n,i==1);click(col,()->open(j==0?1:3));share(stats,col);}
  line(page,"apps","בחירת יישומים לפינוי",planName(defaultPlan())+" · משתמש, מערכת והרשאות",null,this::ramBoard);
  row("גישה מהירה","קיצורים, אריחים, התראות ווידג׳טים",this::surfaces);
  row("אבחון המכשיר",m.lowMemory?"המערכת מדווחת על עומס בזיכרון RAM":"מה עשוי להאט אותו?",this::diagnose);
  if(p.contains("result"))row("היסטוריית פעולות",p.getString("result","").split("\n")[0],this::activityLog);
 }

 int accent;
 boolean motion(){return !on(this,"lite")&&(SDK_INT<26||android.animation.ValueAnimator.areAnimatorsEnabled());}
 void enter(View v){if(!motion())return;v.setTranslationY(dp(7));v.setAlpha(.45f);v.animate().alpha(1).translationY(0).setDuration(185).start();}
 void counter(TextView v,long from,long to){
  if(!motion()){v.setText(size(to));return;}
  android.animation.ValueAnimator a=android.animation.ValueAnimator.ofFloat(0,1);a.setDuration(460);a.addUpdateListener(x->v.setText(size(from+(long)((to-from)*(float)x.getAnimatedValue()))));a.start();
 }
 void empty(String icon,String title,String desc){
  LinearLayout l=panel();l.setGravity(17);Glyph g=new Glyph(icon,blue);l.addView(g,dp(36),dp(36));add(l,centered(title,16,ink,true),-2,8);add(l,centered(desc,13,muted,false),-2,5);
 }
 void permitHeading(){
  int n=(Guide.active!=null?1:0)+(Settings.canDrawOverlays(this)?1:0)+(storage(this)?1:0)+(usage(this)?1:0)+(getSystemService(NotificationManager.class).areNotificationsEnabled()?1:0);
  LinearLayout outer=page;pad(outer,0,0);
  getWindow().setStatusBarColor(0xff081947);getWindow().getDecorView().setSystemUiVisibility(dark||SDK_INT<26?0:16);
  int height=Math.min(218,Math.max(104,getResources().getConfiguration().screenHeightDp*27/100));
  add(outer,new Pulse(this,n),height,0);
  page=box(false);page.setGravity(Gravity.TOP);page.setPadding(dp(18),dp(13),dp(18),dp(12));
  GradientDrawable paper=shape(bg,0);float z=dp(23);paper.setCornerRadii(new float[]{z,z,z,z,0,0,0,0});page.setBackground(paper);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=-dp(19);outer.addView(page,lp);
  LinearLayout title=box(true);share(title,label("רגע לפני שמתחילים",19,ink,true));
  TextView badge=centered(n+" מתוך 5",12,blue,true);pad(badge,10,4);badge.setBackground(shape(soft,16));title.addView(badge,-2,-2);add(page,title,-2,0);
  add(page,label("" + (Plans.shizuku()?"Shizuku מחובר":Guide.active!=null?"נגישות פעילה":on(this,"rootEnabled")?"Root אושר":"מומלץ להפעיל נגישות") + " · כל הרשאה לבחירתך",13,muted,false),-2,2);
  add(page,label("נגישות מאפשרת עצירה ופס התקדמות. הרשאת הצגה נוספת מיועדת למצב תאימות ולכפתור הצף.",13,blue,true),-2,5);
  permRows();
  LinearLayout launch=box(true);launch.setGravity(17);launch.setMinimumHeight(dp(48));pad(launch,10,2);
  launch.addView(centered("כניסה לטורבו",15,blue,true),-2,-2);
  Glyph arrow=new Glyph("go",blue);launch.addView(arrow,dp(23),dp(18));
  if(motion()){
   android.animation.ObjectAnimator glide=android.animation.ObjectAnimator.ofFloat(arrow,"translationX",0,-dp(4),0);
   glide.setDuration(1450);glide.setRepeatCount(4);glide.start();
  }
  click(launch,()->{
   if(!motion()){ready();return;}
   int token=epoch;launch.setEnabled(false);
   launch.animate().translationX(-dp(38)).alpha(0).setDuration(190).withEndAction(()->{if(epoch==token)ready();}).start();
  });
  LinearLayout.LayoutParams place=new LinearLayout.LayoutParams(-2,-2);place.gravity=Gravity.CENTER_HORIZONTAL;place.topMargin=dp(3);page.addView(launch,place);
  if(motion())for(int i=0;i<page.getChildCount();i++){
   View child=page.getChildAt(i);child.setAlpha(0);child.setTranslationY(dp(10));
   child.animate().translationY(0).alpha(1).setDuration(260).setStartDelay(50L*i).start();
  }
  page=outer;
 }
 void onboardingRow(String icon,String title,String desc,boolean granted,boolean extra,Runnable run){
  LinearLayout l=box(true);pad(l,0,3);l.setMinimumHeight(dp(45));add(page,l,-2,1);
  FrameLayout circle=new FrameLayout(this);circle.setBackground(shape(granted?(dark?0xff153e39:0xffe5faf5):soft,12));
  circle.addView(new Glyph(icon,granted?green:blue),new FrameLayout.LayoutParams(dp(19),dp(19),17));l.addView(circle,dp(33),dp(33));
  LinearLayout texts=box(false);share(l,texts);pad(texts,6,0);
  add(texts,label(title,14,ink,true),-2,0);add(texts,label(desc,12,muted,false),-2,1);
  if(extra)l.addView(new Glyph("go",muted),dp(17),dp(17));
  else l.addView(label(granted?"✓ אושר":"מתן גישה",13,granted?green:blue,true),-2,-2);
  click(l,run);
 }
 void capabilities(){
  start("מה זמין במכשיר?",this::permissions);
  line(page,"chart","מדידת RAM וסוללה","","✓ זמין",null);
  String[] titles={"סריקה וסל מחזור","המלצות לפי שימוש","עצירה מתקדמת","הגנת פעילות חיה","סגירת כרטיסים","תפריט צף","התראות ניטור"};
  boolean[] access={storage(this),usage(this),(authorized()&&shell!=null)||Guide.active!=null,Guard.connected!=null,Guide.active!=null,Settings.canDrawOverlays(this)&&on(this,"watch")&&on(this,"float"),getSystemService(NotificationManager.class).areNotificationsEnabled()&&on(this,"watch")};
  for(int i=0;i<access.length;i++){int j=i;line(page,iconFor(titles[i]),titles[i],"",access[i]?"✓ זמין":"הגדרה",()->{if(j<2)permissions();else if(j>=5)automate();else morePermissions();});}
  note("בוסט עדין שולח בקשת פינוי בגרסאות עד אנדרואיד 13. פינוי בפועל נקבע במערכת.");
 }
 TextView progressName;
 ProgressBar planBar;
 long planStart;
 boolean planning;
 volatile boolean runPaused;
 int defaultPlan(){return Plans.current(this,"home");}
 String planName(int i){return Plans.title(this,i);}
 void saveInt(String key,int value){p.edit().putInt(key,value).apply();}
 void selectNumber(String title,String key,int initial,int[] values,String suffix,Runnable refresh){
  row(title,num(this,key,initial)+suffix,()->choose(title,Arrays.stream(values).mapToObj(n->n+suffix).toArray(String[]::new),j->{saveInt(key,values[j]);refresh.run();}));
 }
 void pickPlan(String source,Runnable after){
  String[] names=new String[Plans.count(this)+1];names[0]="כמו במסך הבית";
  for(int i=1;i<names.length;i++)names[i]=planName(i-1);
  choose("בחירת תוכנית",names,j->{if(j==0)p.edit().remove("plan."+source).apply();else saveInt("plan."+source,j-1);Widgets.refresh(this);after.run();});
 }
 void plans(){
  start("תוכניות פינוי",()->open(0));action("יצירה ＋",()->namePlan(Plans.count(this)));
  note("הפרופיל האחרון שהופעל יישמר לפעם הבאה.");
  for(int j=0;j<Plans.count(this);j++){
   int i=j;String k=Plans.key(i);
   int why=RamBoard.check(this,i);
   LinearLayout r=line(page,Plans.icons[num(this,k+"icon",i%8)],planName(i),why==0?RamProfiles.description(this,i):RamBoard.reasons[why],defaultPlan()==i?"✓ אחרון":null,why==0?()->editPlan(i):null);
   if(why!=0)RamBoard.disable(this,r);
   if(i>=8)r.getChildAt(0).setBackground(shape(0x22000000|(Plans.colors[num(this,k+"color",0)]&0xffffff),8));
  }
  section("אפשרויות");
  row("פינוי RAM","בחירה, פס מצב והרשאות",this::ramBoard);
  row("ייבוא תוכנית","בדיקה לפני שמירה",this::importFile);
  row("שיטת פינוי",methodText(),this::methods);
  row("קיצורים וגישה מהירה","התראה, אריחים, וידג׳טים וכפתור צף",this::surfaces);
  row("הגנות וכלי בוסט","החרגות, מטמון וכרטיסים אחרונים",this::modes);
 }
 void namePlan(int i){
  boolean fresh=i==Plans.count(this);
  sheet("שם התוכנית",l->{
   EditText field=new EditText(this);field.setSingleLine();field.setTextColor(ink);field.setHint("למשל לפני ניווט");field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(22)});
   if(!fresh)field.setText(planName(i));add(l,field,-2,6);
   l.addView(btn("שמירה",true,()->{
    String name=field.getText().toString().trim();if(name.isEmpty())return;
    p.edit().putString(Plans.key(i)+"name",name).putInt("custom",num(this,"custom",0)+(fresh?1:0)).apply();
    ((Dialog)l.getTag()).dismiss();Widgets.refresh(this);editPlan(i);
   }));
  });
 }
 void editPlan(int i){
  String k=Plans.key(i);Runnable again=()->editPlan(i);
  start(planName(i),()->ramBoard(i));
  int why=RamBoard.check(this,i);
  if(why==0)action("הפעלה",()->startWithAccess(i,true));else note(RamBoard.reasons[why]);
  row("מוגנים ותמיד לסגור",RamRules.counts(this,i),()->new RamRules(this,i,again).open());
  row("כללים לכל הפרופילים",RamRules.counts(this,-1),()->new RamRules(this,-1,again).open());
  row("קיצור לפי שעות",RamTimes.from(this,i)<0?"הצגת סמל לפינוי בלחיצה אחת":RamTimes.range(this,i),()->RamTimes.edit(this,i,again));
  row("שם התוכנית",planName(i),()->namePlan(i));
  if(i>=8){
   row("צבע",Plans.palette[num(this,k+"color",0)],()->choose("צבע",Plans.palette,j->{saveInt(k+"color",j);again.run();}));
   row("סמל","בחירת סמל לתוכנית",()->choose("סמל",new String[]{"ברק","יישומים","נתונים","קופסה","ירח","סוללה","מגן","עין"},j->{saveInt(k+"icon",j);again.run();}));
   if(RamProfiles.kind(this,i)==0&&!on(this,k+"manual"))toggle("כל היישומים","בכפוף להגנות ולהחרגות",k+"all");
  }else if(!on(this,k+"manual"))note(Plans.info[i]);
  if(RamProfiles.kind(this,i)!=0){
   row("עריכת פרופיל הפינוי",RamProfiles.description(this,i),()->ramBoard(i));
   row("איפוס התאמות","ניקוי הבחירות וההחרגות האישיות",()->confirm("לאפס את ההתאמות?","הכלל המקורי יישמר.",()->{
    SharedPreferences.Editor ed=p.edit();for(String x:p.getAll().keySet())if(x.startsWith(k+"in:")||x.startsWith(k+"out:"))ed.remove(x);
    ed.remove(k+"system").apply();again.run();
   }));
  }else if(on(this,k+"manual")){
   long count=p.getAll().keySet().stream().filter(x->x.startsWith(k+"in:")&&on(this,x)).count();
   row("בחירת יישומים",count+" נבחרו · רשימה קבועה",()->picker(i));
   row("איפוס הבחירה","חזרה להגדרות המקור של התוכנית",()->confirm("איפוס בחירה?","רשימת היישומים האישית של תוכנית זו תימחק.",()->{
    SharedPreferences.Editor ed=p.edit();for(String x:p.getAll().keySet())if(x.startsWith(k+"in:")||x.startsWith(k+"out:"))ed.remove(x);
    ed.remove(k+"manual").remove(k+"system").remove(k+"fast").apply();again.run();
   }));
  }else{
   if(i==0||i==2||i==3||i==4)toggle("רק מה שבחרתי","ללא המלצות מנתוני שימוש",k+"pickedOnly");
   row("בחירת יישומים","משתמש ומערכת · שמירה כרשימה קבועה",()->picker(i));
  }
  row("שמירה וייצוא","שם חדש, שכפול, שיתוף וייבוא",()->filesMenu(i));
  String target=p.getString(k+"launch","");
  row(i==3?"בחירת משחק":"פתיחת יישום בסיום",target.isEmpty()?"ללא":Engine.name(this,target),()->planApps(i,true));
  selectNumber("הגנה על שימוש אחרון",k+"minutes",Plans.recent(this,i),new int[]{0,5,15,30,60,120}," דקות",again);
  if(i!=2)toggle("רק בלחץ זיכרון","לפי דיווח Android והסף שנבחר",k+"pressure");
  toggle("חזרה בסיום","חזרה במקום הצגת דוח מפורט",k+"return");
  toggle("סגירת כרטיסים בסיום","פעולה נפרדת באישור, כולל כרטיסים מוגנים",k+"cards");
  row("הוספת וידג׳ט",planName(i),()->Widgets.pin(this,i));
  row("הוספה למסך הבית","קיצור אישי לתוכנית",()->pinPlan(i));
 }
 void planApps(int i,boolean launch){
  String k=Plans.key(i);start(launch?"פתיחה בסיום":"יישומים בתוכנית",()->editPlan(i));
  if(launch)small("ללא פתיחת יישום",()->{p.edit().remove(k+"launch").apply();editPlan(i);});
  else note("החרגה קודמת לבחירה. הגנות המכשיר חלות גם על יישומים שנוספו.");
  async("טוען יישומים…",()->{
   List<String> list=new ArrayList<>();PackageManager pm=getPackageManager();
   for(ApplicationInfo a:pm.getInstalledApplications(0))if(launch?!a.packageName.equals(getPackageName())&&pm.getLaunchIntentForPackage(a.packageName)!=null:!locked(this,a.packageName))list.add(a.packageName);
   list.sort(String.CASE_INSENSITIVE_ORDER);return list;
  },ids->paginate(ids,id->{
   if(launch){appRow(Engine.name(this,id),id,id,()->{p.edit().putString(k+"launch",id).apply();editPlan(i);});return;}
   String[] values={"לפי התוכנית","לכלול","להחריג"};
   String name=Engine.name(this,id);LinearLayout item=line(page,null,name,id,values[on(this,k+"out:"+id)?2:on(this,k+"in:"+id)?1:0],null);appIcon(item,id);
   TextView status=(TextView)item.getChildAt(2);click(item,()->choose(name,values,j->{p.edit().putBoolean(k+"in:"+id,j==1).putBoolean(k+"out:"+id,j==2).apply();status.setText(values[j]);}));
  }));
 }
 String methodText(){
  int i=Plans.route(this,defaultPlan());
  return i==0?"נדרשת הגדרת נגישות":Plans.methods[i];
 }
 void methods(){
  start("שיטת פינוי",this::ramBoard);
  note(Build.MODEL+" · Android "+Build.VERSION.RELEASE+" · "+size(ram(this).totalMem)+" RAM");
  row("בחירה",Plans.methods[num(this,"method",0)],()->choose("שיטת פינוי",Plans.methods,i->{saveInt("method",i);methods();}));
  note("בחירה אוטומטית מעדיפה Root שאושר, אחריו Shizuku ואז נגישות. ניתן לבחור בקשת מערכת רגילה במכשירים עד Android 13.");
  row("שירות נגישות",Guide.active!=null?"פעיל":"עצירה דרך הגדרות המכשיר",this::accessPrompt);
  row("Shizuku",Plans.shizuku()?"מחובר":"הגדרה בהרשאות נוספות",this::morePermissions);
  row("Root",on(this,"rootEnabled")?"אושר · הקשה לביטול השימוש":Plans.candidate()?"זוהה מנהל הרשאות · בדיקה ואישור":"בדיקת זמינות ואישור",()->{
   if(on(this,"rootEnabled")){set(this,"rootEnabled",false);methods();return;}
   confirm("בדיקת הרשאת Root","הרשאה זו מעניקה לטורבו גישה מלאה למכשיר. טורבו תבדוק את זהות המשתמש ותשתמש בגישה לעצירת יישומים בתוכניות שאישרת. ניתן לבטל במנהל הרוט.",()->{
    start("בודק הרשאה",this::methods);async("ממתין למנהל ההרשאות…",()->Plans.root(this,null),ok->{set(this,"rootEnabled",ok);methods();toast(ok?"הגישה אומתה":"אין הרשאת Root זמינה");});
   });
  });
  row("הגנת פעילות חיה",Guard.connected==null?"הפעלת זיהוי ניווט, נגינה והורדה":"פעילה",this::morePermissions);
  row("נתוני שימוש",usage(this)?"פעילים":"נדרשים להמלצות ולהגנה לפי זמן",this::permissions);
  note("זיכרון תהליך טורבו · "+size((long)Debug.getPss()*1024));
 }
 RamDisplay displayRun;
 int exporting=-1;
 boolean ramPage;
 void closeDisplay(){if(displayRun!=null)displayRun.close();}
 void overlayInfo(){
  confirm("הצגה מעל אפליקציות אחרות","הרשאה אופציונלית לחלון התאימות ולכפתור הצף. בתצוגת הנגישות הרגילה אין צורך בהרשאה זו. אפשר להחליף מצב באפשרויות התצוגה.",()->{
   settings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,SDK_INT<30);
  });
 }
 void notificationInfo(){
  confirm("התראות בזמן הפינוי","ההתראה מציגה את היישום הנוכחי ופעולות השהיה ועצירה גם כשפס המצב כבוי. היא אופציונלית.",()->{
   set(this,"noProgress",false);
   if(SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&!on(this,"notificationsAsked")){
    set(this,"notificationsAsked",true);requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
   }else if(SDK_INT>=26)go(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
   else settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true);
  });
 }
 void usageInfo(){
  confirm("גישה לנתוני שימוש","טורבו נעזרת בזמן הפתיחה האחרון כדי להציע יישומים לפינוי ולהגן על יישומים שנפתחו לאחרונה. בלי גישה ניתן לבחור רשימה ידנית, אך הגנת זמן השימוש לא תהיה זמינה.",()->settings(Settings.ACTION_USAGE_ACCESS_SETTINGS,false));
 }
 void displayPermission(){
  if(RamDisplay.compatibility(this))overlayInfo();else accessPrompt();
 }
 void testRamDisplay(){
  closeDisplay();
  if(!p.getBoolean("ramOverlay",true)){toast("הפעילו את פס המצב כדי לבדוק אותו");return;}
  if(!RamDisplay.ready(this)){displayPermission();return;}
  displayRun=new RamDisplay(this,true,true,ram(this).availMem,5);displayRun.test();
 }
 void ramOptions(){
  start("תצוגת הפינוי",this::ramBoard);ramPage=true;
  LinearLayout l=panel(),top=box(true);share(top,label("פס מצב צף",17,ink,true));
  Switch sw=new Switch(this);sw.setContentDescription("פס מצב צף");styleSwitch(sw);sw.setChecked(p.getBoolean("ramOverlay",true));top.addView(sw);click(top,sw::toggle);add(l,top,-2,0);
  sw.setOnCheckedChangeListener((v,b)->{set(this,"ramOverlay",b);ramOptions();if(b&&!RamDisplay.ready(this))displayPermission();});
  add(l,label(RamDisplay.description(this),13,muted,false),-2,6);
  l.addView(btn("בדיקת תצוגה · 5 שניות",false,this::testRamDisplay),-2,-2);
  row("סוג החלון",RamDisplay.compatibility(this)?"מצב תאימות · חלון רגיל":"חלון נגישות · ברירת מחדל",()->choose("תצוגה בזמן הפינוי",new String[]{"חלון נגישות","מצב תאימות · חלון רגיל"},i->{
   set(this,"ramCompat",i==1);ramOptions();
   if(p.getBoolean("ramOverlay",true)&&!RamDisplay.ready(this))displayPermission();
  }));
  note("פס המצב בראש המסך אינו קולט לחיצות. כדי להשהות או לעצור מההתראה, יש לאפשר התראות לטורבו. במצב תאימות נדרשת הרשאת הצגה מעל יישומים.");
  row("בחירת יישומים",planName(defaultPlan())+" · בחירה, סינון והיפוך",()->picker(defaultPlan()));
  row("שמירה וייצוא","שכפול, שיתוף וייבוא תוכנית",()->filesMenu(defaultPlan()));
  row("שיטת פינוי והרשאות",methodText(),this::methods);
  row("התראות",getSystemService(NotificationManager.class).areNotificationsEnabled()?"הצגת התקדמות ועצירה":"מתן הרשאה לקבלת חיווי",this::notificationInfo);
  section("בזמן הפינוי");
  positive("אנימציות ואפקטים","בהתאם להגדרות האנימציה במכשיר","stillRing");
  positive("שם וסמל היישום","הצגת היישום שמטופל כעת","hideApp");
  positive("מדידת זיכרון חיה","השינוי ב־RAM הזמין מתחילת הפינוי","hideRam");
  positive("מסך דולק","בזמן שתצוגת הפינוי גלויה","screenOffAllowed");
  section("בסיום");
  positive("הצגת סיכום","תקלות יוצגו גם כשהסיכום כבוי","skipSummary");
  toggle("חזרה אוטומטית","חזרה ליישום הקודם לאחר הצלחה","autoBack");
  toggle("רטט קצר","עם השלמת הפינוי","ramVibrate");
  note("כיבוי פס המצב לא מבטל את הפינוי. אם המכשיר מגביל את התצוגה, אפשר לעקוב בהתראה.");
 }
 void positive(String title,String desc,String k){
  LinearLayout r=row(title,desc,null);Switch s=new Switch(this);s.setContentDescription(title);styleSwitch(s);s.setChecked(!on(this,k));s.setOnCheckedChangeListener((v,b)->set(this,k,!b));r.addView(s);click(r,s::toggle);
 }
 void picker(int i){
  start("בחירת יישומים",()->editPlan(i));
  note(RamProfiles.kind(this,i)!=0?"השינויים יישמרו כהתאמות לפרופיל.":"הבחירה תישמר כרשימה קבועה בתוכנית "+planName(i)+". הפעולות חלות על הרשימה המסוננת.");
  small("פתיחת הרשימה",()->picker(i));
  async("טוען יישומים והגנות…",()->new PlanPicker(this,i).scan(),picker->{if(!away&&!isFinishing())picker.show();});
 }
 void filesMenu(int i){
  choose("שמירה וייצוא · "+planName(i),new String[]{"שמירה בשם חדש","שכפול תוכנית","ייצוא לקובץ JSON","שיתוף תוכנית","ייבוא מקובץ"},j->{
   if(j==4){importFile();return;}
   if(j==2){exporting=i;saveAs(PlanFile.EXPORT,"Turbo-plan-"+(i+1)+".json",PlanFile.TYPE);return;}
   start("שמירת תוכנית",()->editPlan(i));
   async("מכין עותק של הבחירה הנוכחית…",()->PlanFile.from(this,i),f->{
    editPlan(i);
    if(j==3){
     confirm("שיתוף תוכנית","הקובץ מכיל שמות חבילות והעדפות פינוי. הרשאות והפעלה מהירה אינן נכללות.",()->{
      try{File out=shareFile("Turbo-"+UUID.randomUUID()+".json");try(FileOutputStream stream=new FileOutputStream(out)){stream.write(f.bytes());}shareOut(out,PlanFile.TYPE,false);}
      catch(Exception e){toast("לא ניתן לשתף את התוכנית");}
     });return;
    }
    f.name=f.name.substring(0,Math.min(17,f.name.length()))+" עותק";
    if(j==1){editPlan(f.insert(this,on(this,Plans.key(i)+"system")));return;}
    sheet("שמירה בשם חדש",l->{EditText field=new EditText(this);field.setTextColor(ink);field.setSingleLine();field.setText(f.name);field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(22)});add(l,field,-2,6);
     l.addView(btn("שמירה",true,()->{String name=field.getText().toString().trim();if(name.isEmpty())return;f.name=name;((Dialog)l.getTag()).dismiss();editPlan(f.insert(this,on(this,Plans.key(i)+"system")));}));
    });
   });
  });
 }
 void importFile(){goFor(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),PlanFile.IMPORT);}
 void planFile(int request,Uri uri){
  int i=exporting;exporting=-1;
  start(request==PlanFile.IMPORT?"ייבוא תוכנית":"ייצוא תוכנית",this::plans);
  if(request==PlanFile.IMPORT){
   async("בודק את הקובץ ואת הגנות המכשיר…",()->{try(InputStream stream=getContentResolver().openInputStream(uri)){return PlanFile.parse(this,stream);}catch(Exception bad){return (PlanFile)null;}},f->{if(f==null)note("לא ניתן לקרוא את התוכנית. יש לבחור קובץ JSON שיוצא מטורבו.");else f.review(this);});
  }else if(i>=0&&i<Plans.count(this)){
   async("שומר את הרשימה וההעדפות…",()->{byte[] bytes=PlanFile.from(this,i).bytes();try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){out.write(bytes);}return true;},ok->{editPlan(i);toast("התוכנית יוצאה בהצלחה");});
  }else note("יש לבחור את התוכנית מחדש.");
 }
 RamBoard board;
 LinearLayout ramFooter;
 void ramBoard(){ramBoard(defaultPlan());}
 void ramBoard(int id){new RamBoard(this,id).show();}
 void rememberRun(int id){
  if(id<0||id>=Plans.count(this))return;
  saveInt("plan.home",id);Widgets.refresh(this);
 }
 Bundle waiting;
 static final int ACCESS=1,FLOATING=2;
 static int permissionNeeded(int method,boolean connected,boolean overlay,boolean granted){
  if(method!=0&&method!=3)return 0;
  return !connected?ACCESS:overlay&&!granted?FLOATING:0;
 }
 void startWithAccess(int i,boolean local){
  if(i<0||i>=Plans.count(this)||planning||stops!=null||waiting!=null)return;
  if(!local){ramBoard();return;}
  String k=Plans.key(i);
  int type=RamProfiles.kind(this,i);
  int why=RamBoard.check(this,i);
  if(why!=RamBoard.OK){
   ramBoard(i);toast(RamBoard.reasons[why]);return;
  }
  List<String> snapshot=type==0&&board!=null&&board.plan==i&&board.data!=null?new ArrayList<>(board.data.selection):null;
  beginRamRun();
  async("בודק הגנות…",()->{
   List<String> ids=snapshot==null?Plans.targets(this,i):snapshot;
   if(snapshot!=null){
    Set<String> effective=new LinkedHashSet<>(ids);RamRules.apply(this,i,effective);
    ids=new ArrayList<>(effective);ids.removeIf(id->locked(this,id,Plans.allowed(this,i,id)));
   }
   ids.removeIf(id->id.equals(p.getString(k+"launch","")));
   if(Guide.active==null&&authorized()&&shell==null)for(int j=0;j<9&&shell==null;j++)SystemClock.sleep(50);
   return ids;
  },ids->{
   planning=false;
   if(away){ramBoard();return;}
   if(ids.isEmpty()){ramBoard(i);toast(type>=RamProfiles.CARDS?"אין התאמות או שהמכשיר לא מספק את הנתונים":"אין יישומים לפינוי. אפשר לבחור ידנית או להפעיל נתוני שימוש");return;}
   if(RamBoard.check(this,i)!=RamBoard.OK){ramBoard(i);return;}
   int route=Plans.route(this,i);
   if(route==3&&Guide.active!=null&&(!p.getBoolean("ramOverlay",true)||RamDisplay.ready(this))){
    prepareGuided(ids,i);return;
   }
   requestRun(i,ids,route);
  });
 }
 void requestRun(int i,List<String> ids,int method){
  if(planning||stops!=null||waiting!=null)return;
  Bundle r=new Bundle();r.putInt("plan",i);r.putInt("method",method==0?3:method);
  r.putLong("since",SystemClock.elapsedRealtime());r.putStringArrayList("ids",new ArrayList<>(ids));
  continueRun(r);
 }
 void continueRun(Bundle r){
  int i=r.getInt("plan"),method=r.getInt("method");
  ArrayList<String> ids=r.getStringArrayList("ids");
  long age=SystemClock.elapsedRealtime()-r.getLong("since");
  if(age<0||age>300000||ids==null||ids.isEmpty()||i>=Plans.count(this)){ramBoard();toast("בקשת הפינוי פגה");return;}
  int need=permissionNeeded(method,Guide.active!=null,p.getBoolean("ramOverlay",true),RamDisplay.ready(this));
  if(need!=0){permissionForRun(r,need);return;}
  if(method==1&&!on(this,"rootEnabled")||method==2&&!Plans.shizuku()||method==4&&SDK_INT>=34){methods();toast("השיטה שנבחרה אינה זמינה");return;}
  if(method==3)startGuided(ids,i);else executePlan(i,method,ids);
 }
 void permissionForRun(Bundle r,int need){
  boolean access=need==ACCESS;
  start("פינוי RAM",this::ramBoard);action("ביטול",this::ramBoard);
  LinearLayout art=box(true);art.setGravity(17);add(page,art,108,10);
  Glyph g=new Glyph(access?"safe":"eye",blue);g.setBackground(shape(soft,44));pad(g,19,19);art.addView(g,dp(80),dp(80));
  add(page,centered(access?"שירות הנגישות של טורבו":"הצגה מעל אפליקציות אחרות",20,ink,true),-2,6);
  add(page,centered(access?"בחרו בטורבו בהגדרות הנגישות והפעילו את השירות. הוא קורא את פרטי היישום ולוחץ על ״אלץ עצירה״ ואישור עבור הבחירה שלכם. התראות עלולות להיפסק. תוכן המסך אינו נשמר או נשלח.":"בחרו בטורבו ואפשרו הצגה מעל אפליקציות אחרות כדי לראות את ההתקדמות גם בזמן העבודה בהגדרות.",14,muted,false),-2,12);
  LinearLayout info=panel();
  add(info,centered("הבחירה נשמרה · "+r.getStringArrayList("ids").size()+" יישומים",15,ink,true),-2,0);
  add(info,centered("הפינוי יתחיל אוטומטית בחזרה מהאישור האחרון.",13,blue,false),-2,4);
  button(access?"להגדרות הנגישות":"למתן הרשאה",()->{
   if(waiting!=null)return;
   r.putInt("need",need);waiting=r;
   Intent s=new Intent(access?Settings.ACTION_ACCESSIBILITY_SETTINGS:Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
   if(!access&&SDK_INT<30)s.setData(Uri.parse("package:"+getPackageName()));
   try{startActivity(s);}catch(RuntimeException ex){waiting=null;toast("מסך ההרשאה אינו זמין במכשיר הזה");}
  });
  if(!access){TextView skip=btn("המשך בלי פס מצב",false,()->{set(this,"ramOverlay",false);continueRun(r);});add(page,skip,-2,6);}
 }
 void returnedFromPermission(int retry){
  if(waiting==null||away||isFinishing()||isDestroyed())return;
  Bundle r=waiting;
  boolean access=r.getInt("need")==ACCESS;
  boolean granted=access?Guide.active!=null:Settings.canDrawOverlays(this);
  if(!granted&&retry<8){page.postDelayed(()->{if(waiting==r)returnedFromPermission(retry+1);},150);return;}
  waiting=null;
  if(granted){open(0);continueRun(r);}
  else{ramBoard();toast("ההרשאה לא ניתנה · הפינוי בוטל");}
 }
 void beginRamRun(){
  closeDisplay();runPaused=false;
  epoch++;if(work!=null)work.cancel(true);
  planning=true;
 }
 void executePlan(int i,int method,List<String> ids){
  rememberRun(i);beginRamRun();Status.owner=new java.lang.ref.WeakReference<>(this);planStart=SystemClock.elapsedRealtime();
  displayRun=new RamDisplay(this,false,false,ram(this).availMem,ids.size());displayRun.attach();
  int token=epoch;
  async("בודק את זיכרון ה־RAM…",()->Engine.execute(this,ids,method!=4,on(this,"cacheBoost")&&Plans.shizuku(),false,planName(i),method==1,Plans.recent(this,i),(index,id)->{
   while(runPaused&&!Thread.currentThread().isInterrupted())SystemClock.sleep(100);
   if(Thread.currentThread().isInterrupted()||epoch!=token)throw new CancellationException();
   String name=AppIndex.title(this,id);runOnUiThread(()->{if(token==epoch)planProgress(index-1,ids.size(),id,name);});
  },i),r->{
   planning=false;
   if(method==1&&r.errors>0&&r.stopped==0){set(this,"rootEnabled",false);toast("עצירה דרך Root לא אומתה. בדקו הרשאות לפני ניסיון נוסף.");}
   planFinish(i,r.before,r.after,r.stopped,planStart,r.details,r.errors>0,ids.size(),r.failed,method);
  });
 }
 void cancelPlan(){open(0);toast("הופסק · פעולות שכבר נשלחו עשויות להסתיים");}
 void planProgress(int completed,int count,String id,String name){
  boolean hidden=on(this,"hideApp");
  if(displayRun!=null)displayRun.update(completed,hidden?getPackageName():id,hidden?"פינוי RAM":name);
  String text=RamDisplay.percentDone(completed,count)+"% · נותרו "+(count-completed)+(hidden?"":" · "+name);
  Status.progress(this,text,completed,count);
 }
 void openTarget(int i){
  String target=p.getString(Plans.key(i)+"launch","");
  if(!target.isEmpty()){Intent launch=getPackageManager().getLaunchIntentForPackage(target);if(launch!=null)go(launch);else toast("היישום אינו זמין");}
  else if(on(this,Plans.key(i)+"return"))moveTaskToBack(true);
 }
 void planFinish(int i,long before,long after,int done,long since,List<String[]> rows,boolean incomplete,int total,List<String> failures,int method){
  String diff=Plans.delta(before,after),summary=planName(i)+" · "+diff+" זמינים · "+done+" עצירות";
  p.edit().putString("result",Plans.stamp()+" · "+summary).putString("lastDelta",diff).putLong("lastFinished",now()).apply();
  if(displayRun!=null&&!incomplete)displayRun.update(displayRun.total,null,null);
  start("סיכום הפינוי",()->open(0));Status.result(this,summary);Widgets.refresh(this);
  LinearLayout l=panel();l.setGravity(Gravity.CENTER);
  Glyph emblem=new Glyph(incomplete?"clock":"safe",incomplete?blue:green);l.addView(emblem,dp(36),dp(36));
  add(l,centered(incomplete?"הפעולה הסתיימה חלקית":"הפינוי הושלם",17,ink,true),-2,4);
  add(l,centered(ltr(diff),30,after>=before?green:muted,true),-2,2);
  add(l,centered("שינוי בזיכרון RAM הזמין",13,muted,false),-2,1);enter(l);
  pair(l,"אחרי הפינוי",size(after));
  pair(l,"יישומים שנבחרו",String.valueOf(total));
  long already=rows.stream().filter(a->a[1].startsWith("כבר")).count();
  if(already>0)pair(l,"כבר נעצרו",String.valueOf(already));
  if(rows.size()<total)pair(l,"טרם טופלו",String.valueOf(total-rows.size()));
  long skips=rows.stream().filter(a->a[1].startsWith("דילוג")).count();
  if(skips>0)pair(l,"דילוגים",String.valueOf(skips));
  long failed=rows.stream().filter(a->a[1].contains("לא אומתה")||a[1].contains("לא אושרה")||a[1].contains("שגיאה")).count();
  if(failed>0)pair(l,"עצירות שלא אומתו",String.valueOf(failed));
  if(!incomplete&&on(this,"ramVibrate"))try{Vibrator vib=getSystemService(Vibrator.class);if(SDK_INT>=26)vib.vibrate(VibrationEffect.createOneShot(45,VibrationEffect.DEFAULT_AMPLITUDE));else vib.vibrate(45);}catch(Exception ignored){}

  pair(l,"לפני הפינוי",size(before));pair(l,"עצירות שאומתו",String.valueOf(done));
  pair(l,"משך הפעולה",String.format(Locale.US,"%.1f שניות",(SystemClock.elapsedRealtime()-since)/1000.0));
  note(incomplete?"חלק מהפעולות לא הושלמו. ניתן לבדוק את הפירוט.":"כמות הזיכרון משתנה גם עקב פעילות של המערכת.");
  if(!failures.isEmpty())line(page,"clock","ניסיון חוזר לנכשלים בלבד",failures.size()+" יישומים",null,()->requestRun(i,failures,method));
  button("סיום",()->open(0));paginate(rows,this::appResultRow);
  if(!incomplete&&!away){
   if(on(this,Plans.key(i)+"cards")&&Guide.active!=null)confirm("סגירת כרטיסים אחרונים?","גם כרטיסים של יישומים מוגנים עשויים להיסגר.",()->{if(Guide.active!=null)Guide.active.clearRecentCards();});
   else if(p.contains(Plans.key(i)+"launch")||on(this,Plans.key(i)+"return"))openTarget(i);
   else if(on(this,"autoBack")){open(0);moveTaskToBack(true);}
   else if(on(this,"skipSummary"))open(0);
  }
 }
 void surfaces(){
  start("גישה מהירה",this::plans);
  String[] ids={"shortcut","tile","notice","float","widget"},names={"לחיצה ארוכה על הסמל","אריח פינוי RAM","התראה","כפתור צף","וידג׳טים"};
  for(int j=0;j<ids.length;j++){String key=ids[j];row(names[j],planName(Plans.current(this,key)),()->pickPlan(key,this::surfaces));}
  section("מסך הבית");
  row("סדר קיצורים","בחירת עד ארבע פעולות",this::shortcutOrder);
  row("וידג׳טים","תצוגה מקדימה והתאמה אישית",this::widgetList);
  row("הוספת אריח","פינוי RAM, פינוי מרבי, תוכניות או סריקה",()->choose("הוספת אריח",Tile.labels,j->{
   if(SDK_INT>=33)getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,Tile.types[j]),Tile.labels[j],Icon.createWithResource(this,R.drawable.bolt),getMainExecutor(),result->toast(result==0?"האריח לא נוסף":"בדקו את וילון ההגדרות"));
   else toast("פתחו את עריכת האריחים וגררו את האריח למעלה");
  }));
  section("התראה וניטור");
  toggle("מצב RAM קבוע","ניטור שקט וכללי רקע","watch");
  toggle("הסתרת סוללה","הצגת זיכרון בלבד","ramOnly");
  toggle("הסתרת עדכוני פינוי","ללא התראה זמנית בזמן פעולה","noProgress");
  selectNumber("רענון מצב","interval",60,new int[]{30,60,120,300}," שניות",this::surfaces);
  row("כללי פינוי","ספים, תזמון ומגבלה יומית",this::automate);
  section("מעל יישומים");
  toggle("כפתור צף","נגיעה לפינוי, לחיצה ממושכת לתוכניות","float");
  toggle("רק בלחץ זיכרון","נבדק בזמן ניטור","floatLow");
  toggle("לשונית צד","הצמדה דקה לשולי המסך","edge");
  selectNumber("גודל","floatSize",46,new int[]{32,40,46,56,64}," dp",this::surfaces);
  selectNumber("אטימות","opacity",85,new int[]{30,50,70,85,100},"% ",this::surfaces);
  row("הרשאות","התראות והצגה מעל יישומים",this::permissions);
  action("החלה",()->{monitor();Widgets.refresh(this);open(0);});
 }
 void shortcutOrder(){
  start("קיצורי דרך",this::surfaces);
  String[] actions=Shortcuts.options(this);
  for(int i=0;i<4;i++){
   int index=i;
   row("מיקום "+(i+1),actions[num(this,"slot"+i,i)],()->choose("פעולה",actions,n->{
    for(int x=0;x<4;x++)if(x!=index&&num(this,"slot"+x,x)==n)saveInt("slot"+x,num(this,"slot"+index,index));
    saveInt("slot"+index,n);Shortcuts.install(this);shortcutOrder();
   }));
  }
  note("מספר הקיצורים וסדר התצוגה תלויים במסך הבית. אפשר גם להצמיד תוכנית מתוך מסך העריכה שלה.");
 }
 void pinPlan(int id){
  if(SDK_INT>=26){
   ShortcutManager sm=getSystemService(ShortcutManager.class);
   try{if(sm.isRequestPinShortcutSupported()&&sm.requestPinShortcut(Shortcuts.item(this,id+4,0),null))return;}catch(Exception ignored){}
  }toast("מסך הבית אינו תומך בהצמדה כאן");
 }
 void widgetList(){
  start("וידג׳טים",this::surfaces);
  android.appwidget.AppWidgetManager manager=android.appwidget.AppWidgetManager.getInstance(this);
  note("הקישו על דוגמה להוספה. וידג׳טים שכבר הוספתם מופיעים מתחתיה.");
  for(int i=0;i<Widgets.types.length;i++){
   Class<?> cls=Widgets.types[i];ComponentName cn=new ComponentName(this,cls);
   final int index=i;
   LinearLayout card=panel();card.setGravity(17);
   TextView title=centered(Widgets.names[i],14,ink,true);add(card,title,-2,0);
   View preview=Widgets.preview(this,index).apply(this,card);preview.setBackground(shape(0xff122854,16));
   card.addView(preview,dp(new int[]{64,140,146,245,246,66,145}[i]),dp(new int[]{64,68,146,72,138,66,110}[i]));
   Runnable pin=()->{if(SDK_INT>=26&&manager.isRequestPinAppWidgetSupported()&&manager.requestPinAppWidget(cn,null,null))return;toast("לחצו לחיצה ארוכה על מסך הבית ובחרו וידג׳טים");};
   click(card,pin);click(preview,pin);
   for(int id:manager.getAppWidgetIds(cn))row("התאמה אישית · "+id,cls==Widgets.Disk.class?"אחסון":planName(Widgets.plan(this,id)),()->widgetSettings(id,cls==Widgets.Disk.class));
  }
 }
 void widgetSettings(int id,boolean disk){
  String k="w"+id;Runnable again=()->{Widgets.refresh(this);widgetSettings(id,disk);};
  start("וידג׳ט "+id,this::widgetList);
  if(!disk)row("תוכנית",planName(Widgets.plan(this,id)),()->pickPlan(k,again));
  String[] modes={"כהה","בהיר","שקוף"};
  row("רקע",modes[num(this,k+"bg",0)],()->choose("רקע",modes,j->{saveInt(k+"bg",j);again.run();}));
  selectNumber("אטימות רקע",k+"alpha",100,new int[]{25,50,75,100},"% ",again);
  toggle("כמות זמינה במד","במקום אחוז תפוסה",k+"free").setOnCheckedChangeListener((v,b)->{set(this,k+"free",b);Widgets.refresh(this);});
  String[] actions={"הפעלה","תוכניות","פתיחת טורבו","רענון"};
  row("בלחיצה",actions[num(this,k+"action",0)],()->choose("פעולה",actions,j->{saveInt(k+"action",j);again.run();}));
 }
 void quick(){startWithAccess(defaultPlan(),true);}
 StopSession stops;
 void accessPrompt(){
  confirm("שירות נגישות של טורבו","בהגדרות הנגישות בוחרים בטורבו ומפעילים את השירות. בהפעלת פינוי, טורבו תקרא את פרטי היישום בהגדרות ותלחץ על ״אלץ עצירה״ ועל האישור. אפשר גם לבקש סגירת כרטיסים אחרונים. תוכן המסך אינו נשמר או נשלח. אפשר לבטל את השירות בכל עת.",()->settings(Settings.ACTION_ACCESSIBILITY_SETTINGS,false));
 }
 void guided(List<String> ids){
  if(ids.isEmpty()){ramBoard();return;}
  requestRun(-1,ids,3);
 }
 void startGuided(List<String> ids,int plan){
  beginRamRun();
  prepareGuided(ids,plan);
 }
 void prepareGuided(List<String> ids,int plan){
  planning=true;
  async("בודק הגנות…",()->new StopSession(this,ids,plan),session->{
   planning=false;
   if(away||isFinishing()){note("הפעולה הופסקה.");return;}
   if(plan>=0&&RamBoard.check(this,plan)!=RamBoard.OK){ramBoard(plan);return;}
   rememberRun(plan);Status.owner=new java.lang.ref.WeakReference<>(this);stops=session;session.next();
  });
 }
 void runBoost(int mode){
  List<String> ids=mode==2?Engine.targets(this,true):Engine.targets(this,false);
  perform(ids,true,on(this,"cacheBoost"),false,"בוסט מתקדם",null);
 }
 void perform(List<String> ids,boolean hard,boolean cache,boolean only,String title,Runnable after){
  bind(this);
  if(hard&&!only&&(!authorized()||shell==null)){guided(ids);return;}
  if(hard||only)if(!authorized()||shell==null){confirm("נדרש חיבור ל־Shizuku","שירות פעיל והרשאה נדרשים לפעולה הזאת. אפשר לבדוק את החיבור בהרשאות הנוספות.",this::morePermissions);return;}
  Runnable execute=()->{
   start(title,()->open(0));LinearLayout l=panel();l.setGravity(17);Glyph g=new Glyph("bolt",blue);l.addView(g,dp(44),dp(44));
   add(l,centered("בודק זיכרון RAM",16,ink,true),-2,6);
   if(motion()){android.animation.ObjectAnimator a=android.animation.ObjectAnimator.ofFloat(g,"alpha",1,.35f,1);a.setDuration(760);a.setRepeatCount(9);a.start();}
   async("טורבו בודקת הגנות ומודדת זיכרון פנוי…",()->Engine.run(this,ids,hard,cache,only,title),report->{
    start("סיכום הפעולה",()->open(0));
    LinearLayout card=panel();add(card,label("זיכרון RAM פנוי",14,muted,true),-2,0);
    TextView v=label("",26,ink,true);add(card,v,-2,3);counter(v,report.before,report.after);pair(card,"לפני הפעולה",size(report.before));
    long delta=report.after-report.before;pair(card,"שינוי במדידה",(delta<0?"−":delta>0?"+":"")+size(Math.abs(delta)));enter(card);
    note(report.summary());note("ה־RAM משתנה גם בשימוש רגיל. בקשה שנשלחה אינה אישור לסגירה.");
    if(report.details.isEmpty())row("בחירת יישומים","לא נבחרו יישומים לפעולה",()->open(2));
    if(SDK_INT>=34&&!hard&&!only)note("מערכת זו מגבילה בקשות פינוי של יישומים אחרים.");
    if(cache&&(!authorized()||shell==null))row("ניקוי המטמון לא זמין","נדרש Shizuku",this::morePermissions);
    if(after!=null)after.run();
    small("תוכניות פינוי",this::plans);paginate(report.details,this::appResultRow);Widgets.refresh(this);
   });
  };
  if(only)confirm("ניקוי מטמון בלבד?",ids.size()+" מועמדים · יישומים מוגנים יוחרגו. ייתכן שיידרש להוריד תוכן מחדש.",execute);else execute.run();
 }
 void boostTools(){
  start("כלי בוסט",this::modes);
  row("המלצות לבוסט","לפי שימוש בשבוע האחרון",this::suggested);
  row("הגנה ורשימות","יישומים מוגנים ויישומים קבועים",this::lists);
  row("מצב משחק","בוסט עדין לפני פתיחת משחק",this::games);
  line(page,"clock","שמירה על שימוש אחרון","דורש נתוני שימוש",num(this,"recent",15)+" דקות",()->choose("משך הגנה",new String[]{"כבוי","5 דקות","15 דקות","30 דקות","שעה"},i->{p.edit().putInt("recent",new int[]{0,5,15,30,60}[i]).apply();boostTools();}));
  row("הגנת פעילות חיה",Guard.connected==null?"הפעלת זיהוי ניווט, נגינה והורדות":"גישה פעילה",this::morePermissions);
  section("מטמון");toggle("שילוב ניקוי בבוסט","ליישומי היעד בלבד · דורש Shizuku","cacheBoost");
  row("ניקוי מרוכז","כל יישומי המשתמש הנתמכים",()->perform(Engine.targets(this,true),false,true,true,"ניקוי מטמון",null));
  small("תזמון ובוסט לילה",this::automate);
 }
 void suggested(){
  start("המלצות לבוסט",this::boostTools);if(!usage(this)){row("גישה לנתוני שימוש","דרושה לחישוב ההמלצות",this::permissions);return;}
  note("יישומים שנפתחו בשבוע האחרון, למעט שימוש טרי ופעילות מוגנת. אין ודאות שהם עדיין רצים. סימון משמש גם לאוטומציות.");
  async("מחשב המלצות…",()->Guard.suggest(this),ids->{
   if(ids.isEmpty())empty("safe","אין המלצות כרגע","לא נמצאו מועמדים מתאימים");
   paginate(ids,id->appToggle(Engine.name(this,id),id,id,"pick:"+id));
  });
 }
 void lists(){
  start("הגנה ורשימות",this::boostTools);
  row("ניהול דרך היישומים","נגיעה ביישום פותחת את אפשרויות ההגנה",()->open(2));
  for(String k:new String[]{"lock:","always:","pick:"}){
   section(k.equals("lock:")?"מוגנים ידנית":k.equals("always:")?"קבועים בבוסט":"מסומנים");int n=0;
   for(String key:p.getAll().keySet())if(key.startsWith(k)&&on(this,key)){String id=key.substring(k.length());n++;appRow(Engine.name(this,id),"",id,()->{set(this,key,false);lists();});}
   if(n==0)note("הרשימה ריקה");
  }
  note("הגנות המערכת והפעילות קודמות גם לבחירות קבועות.");
 }
 void games(){
  start("מצב משחק",this::boostTools);note("בחירה תפעיל בוסט עדין למסומנים ואז תפתח את המשחק. המשחק עצמו מוחרג.");
  async("מחפש יישומים…",()->{List<String> out=new ArrayList<>();for(ApplicationInfo a:getPackageManager().getInstalledApplications(0))if(!a.packageName.equals(getPackageName())&&(a.flags&1)==0&&getPackageManager().getLaunchIntentForPackage(a.packageName)!=null)out.add(a.packageName);return out;},ids->paginate(ids,id->appRow(Engine.name(this,id),"",id,()->{
   List<String> list=Engine.targets(this,false);list.remove(id);perform(list,false,false,false,"מצב משחק",()->{Intent launch=getPackageManager().getLaunchIntentForPackage(id);if(launch!=null)go(launch);});
  })));
 }
 void saver(){
  start("חיסכון מותאם",this::profiles);
  toggle("תצוגה קלה","פחות אנימציות ומדדים קטנים יותר","lite");toggle("ניטור ברקע","כיבוי משהה את כל הכללים","watch");toggle("כפתור צף","זמין בזמן ניטור","float");
  line(page,"bat","סף סוללה נמוכה","",num(this,"lowB",20)+"%",()->editRule(2,on(this,"low"),num(this,"lowAct",0),num(this,"lowB",20)));
  row("חיסכון בסוללה","הגדרות המערכת",()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS,false));
 }

 void modes(){start("כלים מתקדמים",this::plans);note("עצירה כפויה עלולה להפסיק התראות, הורדות ותזכורות עד לפתיחה מחדש.");
  row("תוכנית פעילה",planName(defaultPlan()),this::plans);
  row("כלי בוסט","המלצות, מטמון, משחקים ורשימות",this::boostTools);small("ניהול הרשאות",this::permissions);
  if(Guide.active!=null)small("סגירת כל הכרטיסים האחרונים",()->confirm("סגירת כל הכרטיסים?","המערכת עשויה להסיר גם כרטיסים של יישומים מוגנים. הפעולה אינה עצירה כפויה. אם כפתור הסגירה אינו גלוי, אפשר להשלים את הפעולה ידנית.",()->{if(Guide.active!=null)Guide.active.clearRecentCards();}));
  button("הפעלת בוסט",this::quick);
 }

 boolean advanced;long guard;
 void intro(int i){
  step=i;advanced=false;permissionPage=false;start("",i==0?(on(this,"ready")?this::options:null):()->intro(i-1));
  if(i==3){permitHeading();return;}
  LinearLayout dots=box(true);dots.setGravity(17);add(page,dots,10,12);
  for(int j=0;j<4;j++){View d=new View(this);d.setBackground(shape(j==i?blue:rule,5));LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(dp(j==i?17:6),dp(6));a.setMargins(dp(3),0,dp(3),0);dots.addView(d,a);}

  if(illustrations==null)illustrations=BitmapFactory.decodeResource(getResources(),R.drawable.intro);
  LinearLayout middle=box(false);middle.setGravity(17);page.addView(middle,new LinearLayout.LayoutParams(-1,-2,1));
  int side=Math.min(192,Math.max(105,getResources().getConfiguration().screenHeightDp*36/100));
  ImageView v=new ImageView(this);int w=illustrations.getWidth()/3;
  v.setImageBitmap(Bitmap.createBitmap(illustrations,i*w,0,w,illustrations.getHeight()));
  if(dark){v.setBackground(shape(Color.WHITE,side));v.setClipToOutline(true);}
  middle.addView(v,dp(side),dp(side));
  if(i==1&&motion()){android.animation.ObjectAnimator a=android.animation.ObjectAnimator.ofFloat(v,"translationY",0,-dp(5),0);a.setDuration(1600);a.setRepeatCount(3);a.start();}
  if(i==2){TextView protect=btn("בחירת יישומים מוגנים",false,()->{start("יישומים מוגנים",()->intro(2));async("טוען יישומים…",()->getPackageManager().getInstalledApplications(0),all->paginate(all,a->{if(!locked(this,a.packageName)||on(this,"lock:"+a.packageName))appToggle(Engine.name(this,a.packageName),a.packageName,a.packageName,"lock:"+a.packageName);}));});middle.addView(protect,-2,-2);}

  add(middle,centered(new String[]{"פינוי RAM בלחיצה","מכל מקום במכשיר","מה נשאר פתוח?"}[i],25,ink,true),-2,14);
  add(middle,centered(new String[]{"בחרו יישומים ולחצו על פינוי RAM.\nבסיום תראו כמה זיכרון זמין כעת.","לחיצה ארוכה על הסמל, אריח או וידג׳ט.\nלכל קיצור אפשר לבחור תוכנית משלו.","יישומי מערכת חיוניים מוגנים תמיד.\nאפשר להוסיף הגנות במסך היישומים."}[i],15,muted,false),-2,10);
  add(page,centered("נגיעה בכל מקום להמשך",13,muted,false),-2,16);
  page.setFocusable(true);page.setOnClickListener(q->{if(SystemClock.uptimeMillis()>=guard){guard=SystemClock.uptimeMillis()+300;intro(i+1);}});
 }
 public boolean dispatchTouchEvent(MotionEvent e){if(step>=0&&e.getDownTime()<guard)return true;return super.dispatchTouchEvent(e);}
 void ready(){p.edit().putInt("seen",BuildConfig.VERSION_CODE).apply();set(this,"ready",true);open(0);}
 void permissions(){advanced=false;step=-1;permissionPage=true;start("הרשאות",()->open(tab));row("מה זמין במכשיר?","מצב היכולות לפי ההרשאות",this::capabilities);permRows();}
 void morePermissions(){advanced=true;start("הרשאות נוספות",this::permissionRoot);permRows();}
 void permissionRoot(){if(step==3)intro(3);else permissions();}
 void refreshPermissions(){if(advanced)morePermissions();else permissionRoot();}
 void perm(String a,String b,boolean ok,Runnable r){
  if(step==3&&!advanced){
   boolean files=a.equals("גישה לקבצים"),usage=a.equals("נתוני שימוש");
   onboardingRow(files?"file":usage?"chart":"bell",a,files?"לסריקת אחסון בלבד":usage?"להגנה על שימוש אחרון":"להתקדמות ולעצירה",ok,false,r);return;
  }
  String d=a.equals("הגנת פעילות חיה")?"נגינה, ניווט והורדות":a.equals("Shizuku")?"עצירה כפויה וניקוי מטמון":a.equals("שירות נגישות")?"סיוע בסגירת כרטיסים אחרונים":b;
  line(page,iconFor(a),a,d,ok?"✓ אושר":advanced?"פרטים":"מתן גישה",()->{if(advanced)confirm(a,b+"\nאפשר לבטל את הגישה בהגדרות השירות.",r);else r.run();});
 }

 void permRows(){
  if(!advanced){
  boolean enabled=Guide.active!=null;
  String assist="לעצירה דרך ההגדרות ולהצגת ההתקדמות";
  if(step==3)onboardingRow("bolt","שירות נגישות",assist,enabled,false,this::accessPrompt);
  else line(page,"bolt","שירות נגישות",assist,enabled?"✓ אושר":"הפעלה",this::accessPrompt);
  if(step==3)onboardingRow("eye","הצגה מעל יישומים","רק למצב תאימות ולכפתור הצף",Settings.canDrawOverlays(this),false,this::overlayInfo);
  else line(page,"eye","הצגה מעל יישומים","רק למצב תאימות ולכפתור הצף",Settings.canDrawOverlays(this)?"✓ אושר":"הפעלה",this::overlayInfo);
  perm("גישה לקבצים","לסריקת אחסון בלבד · לא נדרשת לפינוי RAM",storage(this),()->confirm("גישה לקבצים","רק לסריקת קבצים והעברה לסל. אין צורך בגישה זו לפינוי RAM.",()->{if(SDK_INT>=30)settings(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,true);else requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE","android.permission.WRITE_EXTERNAL_STORAGE"},1);}));

  perm("נתוני שימוש","להמלצות ולהגנה על שימוש אחרון",usage(this),this::usageInfo);
  perm("התראות","להצגת התקדמות ועצירה",getSystemService(NotificationManager.class).areNotificationsEnabled(),this::notificationInfo);
  if(step==3){onboardingRow("safe","הרשאות נוספות","כלים מתקדמים וכפתור צף",false,true,this::morePermissions);return;}
  row("הרשאות נוספות","כפתור צף, התקנה וכלים מתקדמים",this::morePermissions);return;}
  perm("הצגה מעל יישומים","כפתור צף אופציונלי בזמן ניטור",Settings.canDrawOverlays(this),()->settings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,true));
  if(SDK_INT>=26)perm("התקנת עדכונים","פתיחת קובצי התקנה שבחרת באישור המערכת",getPackageManager().canRequestPackageInstalls(),()->settings(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,true));
  section("כלים מתקדמים · לבחירתך");
  perm("הגנת פעילות חיה","גישה להתראות מאפשרת למערכת למסור לטורבו גם תוכן רגיש. טורבו בודקת את סוג ההתראה ואת שם היישום לצורך הגנה על פעילות, בלי לשמור את תוכן ההודעות.",Guard.connected!=null,()->settings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,false));
  perm("Shizuku","נדרשת אפליקציית Shizuku פעילה בנפרד. מעניקה גישת Shell לעצירה כפויה ולניקוי מטמון במכשירים תומכים.",authorized(),()->{try{if(!rikka.shizuku.Shizuku.pingBinder()){Intent a=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");if(a!=null)go(a);else toast("יש להתקין ולהפעיל את Shizuku בנפרד");}else if(!authorized())rikka.shizuku.Shizuku.requestPermission(42);else bind(this);}catch(Throwable t){toast("השירות אינו זמין");}});
  perm("פעילות ברקע","לניטור רציף בלבד. החרגה עלולה להגדיל את צריכת הסוללה.",getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),()->settings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,false));
  small("רענון מצב",()->{bind(this);refreshPermissions();});
 }
 public void onRequestPermissionsResult(int r,String[] s,int[] a){super.onRequestPermissionsResult(r,s,a);if(step==3||permissionPage)refreshPermissions();else if(ramPage)ramOptions();}

 void options(){
  start("הגדרות",null);action("חיפוש",this::settingsSearch);row("הגדרות פינוי RAM","פס מצב, בחירת יישומים וייצוא",this::ramBoard);row("תוכניות פינוי",planName(defaultPlan()),this::plans);row("גישה מהירה","התראות, קיצורים ואריחים",this::surfaces);row("הרשאות וגישה","",this::permissions);row("פרופילים","",this::profiles);row("אוטומציות והתראות","",this::automate);
  row("תצוגה","ערכת נושא, טקסט ותצוגה קלה",this::display);row("קבצים וסל המחזור","",this::fileSettings);
  row("מדריך הפעלה","צפייה חוזרת במסכי הפתיחה",()->intro(0));row("כלים ועדכונים","טורבו "+BuildConfig.VERSION_NAME+" · גיבוי, שיתוף ואיפוס",this::manage);
 }
 void display(){
  start("תצוגה",this::options);String[] themes={"לפי המכשיר","בהיר","כהה"};
  line(page,"moon","ערכת נושא","",themes[num(this,"theme",0)],()->choose("תצוגה",themes,i->{p.edit().putInt("theme",i).apply();theme();display();}));
  String[] colors={"כחול","טורקיז","סגול","פטל"};line(page,"eye","צבע ראשי","",colors[num(this,"accent",0)],()->choose("צבע ראשי",colors,i->{p.edit().putInt("accent",i).apply();theme();display();}));
  range("גודל טקסט","font",100,new int[]{80,90,100,110,120,130},this::display);toggle("תצוגה קלה","מד קטן ורשימות קומפקטיות","lite");
  section("תצוגה מקדימה");LinearLayout l=panel();add(l,label("אחסון המכשיר",15,ink,true),-2,0);add(l,label("נותרו "+size(root().getUsableSpace())+" פנויים",13,muted,false),-2,4);
  section("ניווט במקשים");note("2 ו־8 למעבר בין פריטים, 4 ו־6 להחלפת לשוניות. מקש האישור פותח את הפריט המסומן.");
 }
 void fileSettings(){start("קבצים וסל המחזור",this::options);
  row("תיקיות וקבצים מוגנים","ניהול הגנה על קבצים",this::protectedFiles);
  small("תיקיות שלא ייסרקו",this::exclusions);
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
  row("ביצועים","בחירת יישומים לבוסט חזק",()->ramBoard(6));
  row("חיסכון","התאמה אישית וחיסכון בסוללה",this::saver);row("משחקים","בוסט ופתיחה",this::games);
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
  start("אוטומציות",this::options);action("תנאים",this::limits);Switch sw=toggle("ניטור ברקע","התראה קבועה בזמן ניטור","watch");sw.setOnCheckedChangeListener((v,b)->{set(this,"watch",b);monitor();automate();});
  toggle("כפתור צף","דורש ניטור והרשאת הצגה מעל יישומים","float");
  selectNumber("מקסימום פינויים ביום","dailyCap",4,new int[]{1,2,4,6,12},"",this::automate);
  selectNumber("סף זיכרון זמין נוסף","ramMB",0,new int[]{0,150,250,300,500,750}," MB",this::automate);
  selectNumber("משך עומס לפני פעולה","hold",2,new int[]{0,1,2,5,10}," דקות",this::automate);
  selectNumber("המתנה אחרי אתחול","bootDelay",3,new int[]{0,1,3,5,10}," דקות",this::automate);
  for(boolean active:new boolean[]{true,false}){
   section(active?(on(this,"watch")?"כללים פעילים":"כללים מושהים"):"כללים נוספים");int count=0;
   for(int j=0;j<Monitor.keys.length;j++){int i=j;String k=Monitor.keys[i];if(on(this,k)!=active)continue;count++;
    int a=num(this,k+"Act",i==10?3:0),v=num(this,params[i],defaults[i]);
    row(condition(i,v),Monitor.actions[a],()->editRule(i,active,a,v));
   }
   if(count==0)note("אין כללים בקבוצה");
  }
  note("הכללים נבדקים לפי מרווח הרענון בזמן ניטור. הפעולה מתבצעת בכניסה לתנאי בלבד.");
 }
 void editRule(int i,boolean enabled,int act,int value){
  String k=Monitor.keys[i];start(Monitor.labels[i],this::automate);
  Runnable save=()->{SharedPreferences.Editor ed=p.edit().putBoolean(k,enabled).putInt(k+"Act",act);if(!params[i].isEmpty())ed.putInt(params[i],value);ed.apply();automate();};
  action("שמירה",()->{if(enabled&&act==2){
   if((!authorized()&&!on(this,"rootEnabled"))||selected(this).isEmpty()){toast("נדרש Root או Shizuku ובחירת יישומים");return;}
   confirm("להפעיל עצירה אוטומטית?","התראות עלולות להיפסק. הכלל יחול רק על מסומנים שנכללים בתוכנית.\n"+android.text.TextUtils.join("\n",selected(this)),save);
  }else save.run();});
  LinearLayout l=row("הפעלת הכלל","",null);Switch s=new Switch(this);styleSwitch(s);s.setChecked(enabled);s.setContentDescription("הפעלת הכלל");l.addView(s);click(l,s::toggle);s.setOnCheckedChangeListener((v,b)->editRule(i,b,act,value));
  section("מתי");
  if(i==5)line(page,"clock","שעה","",amount(i,value),()->new TimePickerDialog(this,(v,h,m)->editRule(i,enabled,act,h*60+m),value/60,value%60,true).show());
  else if(options[i].length>0)line(page,"chart",Monitor.labels[i],"",amount(i,value),()->choose("בחירת סף",Arrays.stream(options[i]).mapToObj(n->amount(i,n)).toArray(String[]::new),j->editRule(i,enabled,act,options[i][j])));
  else note(Monitor.labels[i]);
  row("תוכנית לכלל ולהתראה",planName(Plans.current(this,"rule"+i)),()->pickPlan("rule"+i,()->editRule(i,enabled,act,value)));
  section("מה יקרה");row("פעולה",Monitor.actions[act],()->choose("פעולה",Monitor.actions,j->editRule(i,enabled,j,value)));
  LinearLayout info=panel();add(info,label(enabled?condition(i,value)+"\n"+Monitor.actions[act]:"הכלל כבוי",14,ink,true),-2,0);
  if(!on(this,"watch"))note("הכלל יישאר מושהה עד להפעלת הניטור ברקע.");
 }

 void diagnose(){start("אבחון המכשיר",()->open(tab));File disk=root();if(percent(disk.getUsableSpace(),disk.getTotalSpace())>=85){LinearLayout l=panel();add(l,label("האחסון כמעט מלא",16,ink,true),-2,0);meter(l,percent(disk.getUsableSpace(),disk.getTotalSpace()),false);add(l,label("כדאי לבדוק קבצים גדולים",13,muted,false),-2,6);row("סריקת אחסון","",()->{tab=1;scanNow();});}recommend();row("יישומים שהותקנו לאחרונה","מיון לפי תאריך התקנה",()->{sort=3;open(2);});row("שינוי בנפח הקבצים","השוואה לסריקה קודמת",()->{tab=1;scanNow();});}
 void recommend(){ActivityManager.MemoryInfo m=ram(this);File f=root();Intent b=battery(this);
  row(m.lowMemory||m.availMem<m.totalMem/10?"זיכרון RAM זמין נמוך":"זיכרון RAM זמין",size(m.availMem)+" · סף המערכת "+size(m.threshold),this::modes);
  row(f.getUsableSpace()<2L*1073741824?"מעט מקום פנוי":"אחסון",size(f.getUsableSpace())+" פנויים",()->open(1));
  row(b.getIntExtra("temperature",0)>=420?"הסוללה חמה · כדאי להפחית עומס":"טמפרטורת סוללה",heat(b),()->open(3));
  row("חיסכון בסוללה",getSystemService(PowerManager.class).isPowerSaveMode()?"פעיל · עשוי להגביל ביצועים":"כבוי",()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS,false));
  if(SDK_INT>=29)note("מצב עומס תרמי של המערכת · "+getSystemService(PowerManager.class).getCurrentThermalStatus()+" מתוך 6");
 }

 void stats(){
  start("נתוני המכשיר",null);action("יומן",this::activityLog);Intent b=battery(this);int u=getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
  int lv=level(b);LinearLayout l=panel();pair(l,"סוללה",lv<0?"—":ltr(lv+"%"));add(l,label(b.getIntExtra("plugged",0)>0?"מחובר לחשמל":"ללא חיבור לחשמל",12,muted,false),-2,3);
  meter(l,lv,true);int mv=b.getIntExtra("voltage",0);pair(l,mv>0?"מתח "+ltr(mv+" mV"):"מתח לא זמין","זרם "+(u==Integer.MIN_VALUE||u==0?"לא זמין":ltr(u/1000+" mA")));
  line(page,"bat","טמפרטורת סוללה","קריאת החיישן",ltr(heat(b)),null);
  row("סוללה וטעינה","בריאות, הספק וזמן משוער",this::batteryDetails);
  row("מגמות המכשיר","סוללה, RAM, נפח וחום · יום ושבוע",this::history);
  row("מעבד ופעילות","ליבות, זמני שימוש ושירותים",this::hardware);
  row("בדיקת ביצועים",ltr(Build.MODEL+" · Android "+Build.VERSION.RELEASE),this::diagnose);
  boolean compare=storage(this)&&((scan!=null&&scan.prev!=0)||(savedScan!=null&&savedScan.prev!=0));row("השוואת סריקות",compare?"מאז "+date((scan!=null?scan:savedScan).prev):"נדרשות שתי סריקות",compare?()->{tab=1;if(scan==null)scan=savedScan;changes();}:null);
 }
 void limits(){
  start("תנאי ניטור",this::automate);
  int[] intervals={5,15,30,60,120};
  line(page,"clock","המתנה בין בוסטים","לכל הפעולות האוטומטיות",num(this,"wait",30)+" דקות",()->choose("המתנה בדקות",Arrays.stream(intervals).mapToObj(String::valueOf).toArray(String[]::new),i->{p.edit().putInt("wait",intervals[i]).apply();limits();}));
  toggle("טעינה איטית","התרעה אחרי 15 דקות מתחת ל־3W ועד 80%","slow");
  toggle("חום מתמשך","התרעה אחרי חמש דקות מעל סף החום","warm");
  row("בוסט אוטומטי לפי RAM","הגדרת סף ופעולה",()->editRule(4,on(this,"pressure"),num(this,"pressureAct",1),num(this,"ram",10)));
  row("תחזוקת לילה","בטעינה בין 23:00 ל־06:00",()->editRule(10,on(this,"night"),num(this,"nightAct",1),0));
  if(!on(this,"watch"))note("הכללים מושהים עד להפעלת ניטור ברקע");
 }
 void history(){graphs(false);}
 void graphs(boolean week){
  start("מגמות המכשיר",this::stats);action(week?"24 שעות":"שבוע",()->graphs(!week));
  long span=Journal.DAY*(week?7:1);
  async("טוען מדידות…",()->Journal.get(this).samples(span),rows->{
   if(rows.isEmpty())empty("chart","ממתינים למדידות","הפעלת ניטור תאפשר להציג כאן גרפים לאורך זמן.");
   else{
    for(int i=1;i<=4;i++){
     final int col=i;section(new String[]{"","רמת סוללה","זיכרון RAM בשימוש","מקום פנוי באחסון","טמפרטורת סוללה"}[i]);
     long[] last=rows.get(rows.size()-1);LinearLayout l=panel();pair(l,date(last[0]),reading(i,last[i]));
     final long base=now()-span;
     double max=i==3?1:100;
     if(i==3)for(long[] a:rows)max=Math.max(max,a[i]);
     final double ceiling=max;
     View chart=new View(this){protected void onDraw(Canvas c){
      Paint p=new Paint(3);p.setColor(muted);p.setAlpha(48);p.setStrokeWidth(dp(1));
      for(int j=1;j<=3;j++)c.drawLine(0,getHeight()*j/4f,getWidth(),getHeight()*j/4f,p);
      p.setColor(col==1?green:blue);p.setStrokeWidth(dp(2));p.setStrokeCap(Paint.Cap.ROUND);
      long previous=0;float px=0,py=0;
      for(long[] a:rows){
       if(a[col]<0||col==4&&a[col]==0)continue;
       float x=(a[0]-base)*(getWidth()-6f)/span+3,y=(float)((getHeight()-6)*(1-Math.min(1,a[col]/(col==4?650.0:ceiling)))+3);
       if(previous>0&&a[0]-previous<600000)c.drawLine(px,py,x,y,p);else c.drawCircle(x,y,dp(2),p);
       previous=a[0];px=x;py=y;
      }
     }};
     chart.setContentDescription("דגימות "+rows.size()+" · ערך אחרון "+reading(i,last[i]));add(l,chart,80,8);
     pair(l,"עכשיו",week?"לפני שבוע":"לפני יממה");
    }
    note("מדידות מקומיות בזמן ניטור. פערים ללא דגימות נשארים ריקים.");
   }
   row("הגדרות ניטור","",this::automate);
   for(int d=0;d<7;d++){String line=p.getString("day"+Monitor.day(d),"");if(!line.isEmpty())row(d==0?"היום":Monitor.day(d),line,null);}
  });
 }
 String reading(int i,long v){return v<0||i==4&&v==0?"—":i==3?size(v):ltr(i==4?v/10f+" °C":v+"%");}
 void batteryDetails(){
  start("סוללה וטעינה",this::stats);
  Intent b=battery(this);boolean plugged=b.getIntExtra("plugged",0)>0;
  double watts=Monitor.watts(this,b);
  LinearLayout l=panel();pair(l,"רמת טעינה",level(b)<0?"—":ltr(level(b)+"%"));pair(l,"חום",ltr(heat(b)));
  if(plugged)pair(l,"הספק סוללה משוער",watts<0?"לא זמין":ltr(String.format(Locale.US,"%.1f W",watts)));
  int health=b.getIntExtra("health",1);
  row("בריאות לפי המערכת",health>=2&&health<=7?new String[]{"","","תקינה","חימום יתר","סוללה פגומה","מתח יתר","כשל","קור חריג"}[health]:"לא זמין",null);
  int cap=getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
  if(cap>0&&level(b)>=30)pair(panel(),"קיבולת מלאה משוערת",ltr((long)cap*100/(1000L*level(b))+" mAh"));
  long eta=SDK_INT>=28&&plugged?getSystemService(BatteryManager.class).computeChargeTimeRemaining():-1;
  if(eta<=0)eta=Journal.estimate(Journal.get(this).samples(Journal.DAY),plugged);
  row(plugged?"זמן משוער עד לטעינה מלאה":"זמן משוער עד להתרוקנות",eta<=0?"אין מספיק מדידות רצופות":eta/3600000+" שעות ו־"+eta/60000%60+" דקות",null);
  note("ההערכה משתנה לפי העומס. הקיבולת מחושבת ממונה המטען והאחוז הנוכחי ואינה מדד בלאי. ההספק נמדד בסוללה.");
  small("מגמות המכשיר",this::history);
 }
 void hardware(){
  start("מעבד ופעילות",this::stats);
  LinearLayout l=panel();pair(l,"מעבד",SDK_INT>=31?Build.SOC_MODEL:Build.HARDWARE);pair(l,"ליבות זמינות",""+Runtime.getRuntime().availableProcessors());pair(l,"ארכיטקטורה",Build.SUPPORTED_ABIS[0]);
  if(!usage(this)){row("גישה לנתוני שימוש","להצגת זמני פעילות",this::permissions);return;}
  section("שימוש ביממה האחרונה");note("זמני מסך ושירותים קדמיים לפי Android. זמן שירות אינו מדד CPU או הוכחה שהיישום עדיין פועל.");
  async("קורא פעילות…",()->{List<UsageStats> list=new ArrayList<>(Guard.history(this,Journal.DAY).values());list.removeIf(u->u.getTotalTimeInForeground()==0&&(SDK_INT<29||u.getTotalTimeForegroundServiceUsed()==0));list.sort((a,b)->Long.compare(b.getTotalTimeInForeground(),a.getTotalTimeInForeground()));return list;},list->paginate(list,u->{LinearLayout appLine=line(page,null,Engine.name(this,u.getPackageName()),"מסך "+u.getTotalTimeInForeground()/60000+" דק׳"+(SDK_INT>=29?" · שירות "+u.getTotalTimeForegroundServiceUsed()/60000+" דק׳":""),"",null);appIcon(appLine,u.getPackageName());}));
 }
 void activityLog(){
  start("יומן וסטטיסטיקה",()->open(tab));action("ייצוא",this::exportReport);
  Journal db=Journal.get(this);Calendar c=Calendar.getInstance();c.set(11,0);c.set(12,0);c.set(13,0);c.set(14,0);
  LinearLayout l=panel();add(l,label("נפח שנמחק לצמיתות",15,ink,true),-2,0);
  pair(l,"היום",size(db.total("מחיקה",c.getTimeInMillis())));Calendar w=(Calendar)c.clone();w.add(5,1-c.get(7));pair(l,"השבוע",size(db.total("מחיקה",w.getTimeInMillis())));c.set(5,1);pair(l,"החודש",size(db.total("מחיקה",c.getTimeInMillis())));
  pair(l,"פקודות עצירה שאושרו",""+db.total("בוסט",0));note("סריקה אחרונה · "+date(p.getLong("last",0))+"\nנתונים לפי היומן המקומי · עד 5,000 אירועים");
  small("יומן תקלות",this::errors);section("פעולות אחרונות");
  List<String[]> rows=db.events(false);if(rows.isEmpty())empty("clock","טרם נרשמו פעולות","סריקות, בוסטים ואוטומציות יופיעו כאן.");
  paginate(rows,a->row(a[1]+" · "+ltr(a[0]),a[2].split("\\n")[0],()->sheet(a[1],l2->add(l2,label(a[2],14,ink,false),-2,12))));
 }
 void errors(){
  start("יומן תקלות",this::activityLog);StringBuilder t=new StringBuilder();
  for(String[] e:Journal.get(this).events(true))t.append(e[0]).append(" · ").append(e[2]).append("\n");
  if(t.length()==0){empty("safe","לא נרשמו תקלות","כאן יופיעו תקלות שזוהו בפעולות טורבו.");return;}
  action("העתקה",()->{getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Turbo",t.toString()));toast("הועתק");});note(t.toString());
 }

 void clean(){
  if(!storage(this)||scan!=null&&!volumes(this).contains(scan.base))scan=savedScan=null;

  if(savedScan!=null&&!volumes(this).contains(savedScan.base))savedScan=null;
  if(scan!=null){results();return;}
  start("ניקוי אחסון",null);if(!volumes(this).contains(volume))volume=root();if(volumes(this).size()>1)action(volume.equals(root())?"פנימי ⌄":"כרטיס ⌄",this::volumePicker);File f=volume;LinearLayout l=panel(),r=box(true),t=box(false);add(l,r,-2,0);share(r,t);
  add(t,label(size(f.getUsableSpace()),24,ink,true),-2,0);add(t,label("מקום פנוי",13,muted,false),-2,0);
  r.addView(btn(storage(this)?"סריקה":"מתן גישה",true,this::scanNow),-2,-2);int n=percent(f.getUsableSpace(),f.getTotalSpace());meter(l,n,false);add(l,label("אחסון בשימוש · "+ltr(n+"%"),12,muted,false),-2,8);
  if(savedScan!=null&&storage(this))row("תוצאות אחרונות",date(p.getLong("last",0)),()->{scan=savedScan;results();});
  section("אפשרויות ניקוי");row("סל המחזור","שחזור או מחיקה לצמיתות",this::trash);row("תיקיות מוגנות","הגנה מפני העברה לסל",this::protectedFiles);
  note("הסריקה בודקת קבצים גלויים באחסון הנבחר. תיקיות פרטיות, מוסתרות ומוחרגות אינן נכללות.");
  if(p.contains("deleted"))note("נמחקו לצמיתות · "+size(p.getLong("deleted",0)));
 }
 Fileset savedScan;
 void results(){
  start("תוצאות הסריקה",()->{savedScan=scan;scan=null;clean();});action("סריקה חוזרת",this::scanNow);
  LinearLayout info=panel();add(info,label(size(sum(scan.all)),23,ink,true),-2,0);add(info,label(scan.all.size()+" פריטים שנסרקו · "+scan.skipped+" תיקיות לא נגישות",12,muted,false),-2,4);
  row("סל המחזור","",this::trash);

  row("ניקוי מדיה","WhatsApp, Telegram, הקלטות, שאריות וטשטוש",this::mediaHub);row("מסנני סריקה","גיל הורדות, גודל והחרגות",this::adjustScan);
  row("מפת אחסון","חלוקה לפי תיקיות וגודל",()->map(scan.base));row("מה השתנה?",scan.prev==0?"זו הסריקה הראשונה":"מאז "+date(scan.prev),this::changes);
  row("קבצים כפולים","השוואת תוכן מלאה ובחירת העותקים",()->dups(false));row("תמונות דומות","השוואה חזותית בין תאריכים שונים",()->dups(true));
  int limit=num(this,"mb",100),age=num(this,"age",30);filter("קבצים מעל "+limit+" MB",e->e.bytes>=limit*1048576L);
  filter("הורדות בנות יותר מ־"+age+" יום",e->e.f.getPath().contains("/Download/")&&now()-e.time>age*86400000L);
  section("לפי סוג");
  for(int i=0;i<12;i++){int j=i;if(scan.counts[i]>0)filter(names[i],e->e.kind==j);}
 }

 void scanNow(){
  if(!storage(this)){permissions();return;}if(!volumes(this).contains(volume)){toast("האחסון לא מחובר");volume=root();scan=savedScan=null;clean();return;}start("סריקת אחסון",this::clean);action("עצירה",this::clean);
  int id=epoch;TextView status=label("מתחיל סריקה…",15,ink,true);add(panel(),status,-2,0);
  async("בודק קבצים במכשיר. לא מתבצעת מחיקה.",()->Fileset.scan(this,volume,msg->runOnUiThread(()->{if(id==epoch)status.setText(msg);})),x->{savedScan=null;scan=x;Journal.log(this,"סריקה",x.all.size()+" פריטים · "+x.skipped+" תיקיות לא נגישות",0);results();});
 }

 long sum(Collection<Entry> list){long b=0;for(Entry e:list)b+=e.bytes;return b;}
 void filter(String title,Predicate<Entry> fn){List<Entry> a=new ArrayList<>();for(Entry e:scan.all)if(fn.test(e)){e.keeper=null;a.add(e);}line(page,iconFor(title),title,a.size()+" פריטים",size(sum(a)),()->{
  if(title.equals(names[0])){start(title,this::clean);async("משווה גרסאות וחתימות…",()->{apks(this,a);return a;},x->list(title,x));}else list(title,a);});}
 void changes(){start("מה השתנה?",this::clean);note(scan.prev==0?"בסריקה הבאה יוצגו ההפרשים":"שינוי נטו מאז "+date(scan.prev));for(int i=0;i<12;i++)if(scan.delta[i]!=0)row(names[i],(scan.delta[i]>0?"+":"−")+size(Math.abs(scan.delta[i])),null);}
 void map(File dir){
  start(dir.equals(scan.base)?"מפת האחסון":dir.getName(),()->{if(dir.equals(scan.base))clean();else map(dir.getParentFile());});
  Map<File,Long> totals=new HashMap<>();Map<File,Entry> files=new HashMap<>();
  for(Entry e:scan.all)if(e.f.getPath().startsWith(dir+"/")){File child=new File(dir,e.f.getPath().substring(dir.getPath().length()+1).split("/",2)[0]);totals.merge(child,e.bytes,Long::sum);if(child.equals(e.f))files.put(child,e);}
  List<File> a=new ArrayList<>(totals.keySet());a.sort((x,y)->Long.compare(totals.get(y),totals.get(x)));
  Consumer<File> visit=f->{if(files.containsKey(f))details(files.get(f),()->map(dir));else map(f);};
  if(a.isEmpty()){empty("file","אין פריטים","לא נמצאו קבצים גלויים");return;}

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
  if(!selecting&&marked.isEmpty()&&(e.kind==1||e.kind==4||e.kind==5))thumb(e,l);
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
  start(title,this::clean);Runnable again=()->fileList(title,a);action("בחירה ומיון",()->fileMenu(title,a,again));selectBar();
  if(a.isEmpty())empty("file","אין פריטים בקטגוריה","אפשר לחזור לתוצאות ולשנות את המסננים.");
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
  if(e.kind==1||e.kind==4||e.kind==5)row("יצירת עותק דחוס","המקור נשמר · הורדות / Turbo",()->confirm("ליצור עותק דחוס?",e.kind==1?"וידאו בקידוד H.264 בגובה 720 פיקסלים. ייתכן אובדן איכות.":"תמונת JPEG באיכות מופחתת. שקיפות, אנימציה ומטא־נתונים עלולים להיעלם.",()->{
   Runnable backToFile=()->details(e,again);
   if(e.kind==1)media.video(this,e,backToFile);
   else{start("דחיסת תמונה",backToFile);async("יוצר עותק…",()->MediaTools.photo(f),out->compressed(e,out,backToFile));}
  }));
  if(!f.getParentFile().equals(scan.base))small("החרגת התיקייה מסריקות",()->confirm("להחריג מהסריקה הבאה?",f.getParent(),()->{set(this,"exclude:"+f.getParent(),true);toast("התיקייה הוחרגה");}));
  if(e.kind!=10)small("שיתוף קובץ",()->{try{
   Uri uri=shareUri(f);String type=getContentResolver().getType(uri);
   go(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType(type==null?"*/*":type).putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"שיתוף"));
  }catch(Exception error){toast("אין אפשרות לשתף");}});
  if(e.kind!=10)button(e.kind==0&&f.getName().endsWith(".apk")?"פתיחת מתקין המערכת":"פתיחה בתצוגה מקדימה",()->{try{Uri u=shareUri(f);String mime=getContentResolver().getType(u);go(new Intent(Intent.ACTION_VIEW).setDataAndType(u,mime==null?"*/*":mime).addFlags(1));}catch(Exception ex){toast("אין אפשרות לפתוח");}});
  small("פתיחה בתיקייה",()->map(f.getParentFile()));
  for(File protect:new File[]{f,f.getParentFile()})if(!protect.equals(scan.base))small((on(this,"safe:"+protect)?"ביטול הגנה · ":"הגנה · ")+protect.getName(),()->{set(this,"safe:"+protect,!on(this,"safe:"+protect));marked.removeIf(x->!safe(this,x.f));again.run();});
  small("העדפת תיקייה זו בכפילויות",()->{p.edit().putString("keep",f.getParent()).apply();toast("יחול בסריקת הכפילויות הבאה");});
 }
 void protectedFiles(){start("קבצים מוגנים",()->open(tab));row("תיקייה מועדפת",p.getString("keep","לא נבחרה"),()->{p.edit().remove("keep").apply();protectedFiles();});note("להוספת הגנה יש לפתוח פרטי קובץ. הקשה על פריט כאן תאפשר להסיר הגנה.");for(String k:p.getAll().keySet())if(k.startsWith("safe:")&&on(this,k))row(k.substring(5),"מוגן",()->confirm("להסיר הגנה?",k.substring(5),()->{set(this,k,false);protectedFiles();}));}
 void moveMarked(){
  if(marked.isEmpty()){toast("סמן פריטים תחילה");return;}
  List<Entry> copy=new ArrayList<>(marked);confirm("להעביר "+copy.size()+" פריטים לסל?","פינוי צפוי רק לאחר ריקון הסל. ההעברה לבדה אינה מפנה נפח. הסרת טורבו או ניקוי נתוני האפליקציה ימחקו את הסל לצמיתות.\n"+size(sum(copy)),()->{
   start("העברה לסל",this::trash);scan=savedScan=null;async("מעביר קבצים…",()->{int done=0;for(Entry e:copy){if(Thread.currentThread().isInterrupted())break;if(move(this,e))done++;}return done;},n->{Journal.log(this,"העברה לסל",n+" מתוך "+copy.size(),0);toast("הועברו "+n+" מתוך "+copy.size());trash();});});
 }
 void trash(){
  start("סל המחזור",this::clean);List<String> ids=new ArrayList<>();long total=0;
  for(String k:p.getAll().keySet())if(k.startsWith("trash:")){String id=k.substring(6);ids.add(id);File stored=trashed(this,id);if(stored!=null)total+=stored.length();}
  pair(panel(),ids.size()+" פריטים בסל",size(total));expiry(this::trash);note("הקבצים עדיין תופסים מקום. הסרת טורבו תמחק את הסל. שחזור לא ידרוס קובץ קיים.");
  if(ids.isEmpty())empty("bin","סל המחזור ריק","קבצים שהועברו לכאן יופיעו לשחזור.");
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
   for(String k:selected(this)){if(i==1){set(this,"lock:"+k,true);set(this,"always:"+k,false);}set(this,"pick:"+k,false);}showApps();
  });
 }
 void drawApps(){
  if(!appScreen)return;appList.removeAllViews();shown.clear();List<App> filtered=new ArrayList<>();String term=query.trim().toLowerCase(Locale.ROOT);
  for(App a:data)if((days==0||(days<0?a.used==0:Math.max(a.used,a.info.firstInstallTime)<now()-days*86400000L))&&(a.name+" "+a.id).toLowerCase(Locale.ROOT).contains(term))filtered.add(a);
  if(filtered.isEmpty())add(appList,centered("לא נמצאו יישומים מתאימים",14,muted,false),-2,22);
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
  if(!locked(this,id)||on(this,"lock:"+id))row(on(this,"lock:"+id)?"הסרת הגנה":"הגנה מסגירה והסרה","כולל אוטומציות",()->{set(this,"lock:"+id,!on(this,"lock:"+id));set(this,"pick:"+id,false);set(this,"always:"+id,false);app(a);});
  if(!locked(this,id))toggle("קבוע בבוסט","ייכלל גם כשאינו מסומן, בכפוף להגנות","always:"+id);
  row("הגדרות היישום","ניהול פעילות רקע",info);
  row("הגנה זמנית",p.getLong("until:"+id,0)>now()?date(p.getLong("until:"+id,0)):"ללא",()->choose("משך ההגנה",new String[]{"ביטול","שעה","עד חצות"},j->{Calendar midnight=Calendar.getInstance();midnight.add(Calendar.DAY_OF_YEAR,1);midnight.set(Calendar.HOUR_OF_DAY,0);midnight.set(Calendar.MINUTE,0);midnight.set(Calendar.SECOND,0);p.edit().putLong("until:"+id,j==0?0:j==1?now()+3600000L:midnight.getTimeInMillis()).apply();app(a);}));

  if(!locked(this,id)&&Guard.important(this,id))note("עצירה וניקוי הושהו כדי להגן על פעילות חשובה.");
  if(!locked(this,id)&&!Guard.important(this,id)){
   small("עצירה כפויה",()->{if(shell==null||!authorized())guided(Collections.singletonList(id));else single(a,0);});
   small("ניקוי מטמון בלבד",()->{if(shell!=null)single(a,1);else confirm("ניקוי ידני","בהגדרות בחר אחסון ואז ניקוי מטמון. ניקוי נתונים ימחק גם את הגדרות היישום.",info);});

  }
  row("גיבוי ושיתוף קובצי התקנה","",()->choose("קובצי התקנה",new String[]{"גיבוי","שיתוף"},i->backup(a,i==1)));if(!locked(this,id))small("הסרה",()->go(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+id))));
 }
 void single(App a,int mode){confirm(mode==0?"לעצור בכוח?":"לנקות מטמון?",a.name+(mode==0?" · התראות עלולות להיפסק":""),()->{start(a.name,()->app(a));async("מבצע…",()->!locked(this,a.id)&&!Guard.important(this,a.id)&&shell!=null&&shell.perform(a.id,mode)==0,ok->{note(ok?"הפקודה הצליחה":"הפקודה אינה נתמכת או נכשלה. אפשר להשתמש בהגדרות היישום.");button("חזרה",()->app(a));});});}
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

 final MediaTools media=new MediaTools();
 final ExecutorService previews=Executors.newFixedThreadPool(2);
 File volume=root();
 void volumePicker(){
  List<File> roots=volumes(this);String[] values=new String[roots.size()];
  for(int i=0;i<roots.size();i++)values[i]=i==0?"אחסון פנימי":"כרטיס חיצוני · "+roots.get(i).getName();
  choose("מיקום הסריקה",values,i->{volume=roots.get(i);scan=savedScan=null;clean();});
 }
 void compressed(Entry e,File f,Runnable back){
  start("תוצאת הדחיסה",back);
  if(f==null||!f.exists()||f.length()==0){note("הקובץ לא נוצר.");return;}
  android.media.MediaScannerConnection.scanFile(this,new String[]{f.toString()},null,null);
  LinearLayout l=panel();pair(l,"מקור",size(e.bytes));pair(l,"עותק",size(f.length()));
  note(f.length()>=e.bytes?"העותק לא קטן מהמקור. שני הקבצים נשמרו.":"הפרש גודל · "+size(e.bytes-f.length())+" · שני הקבצים נשמרו.");
  note(f.getAbsolutePath());Journal.log(this,"דחיסה","נוצר עותק · "+size(f.length()),0);
  small("פתיחת העותק",()->{Uri u=shareUri(f);go(new Intent(Intent.ACTION_VIEW).setDataAndType(u,e.kind==1?"video/mp4":"image/jpeg").addFlags(1));});
 }
 void thumb(Entry e,LinearLayout row){
  ImageView v=new ImageView(this);v.setScaleType(ImageView.ScaleType.CENTER_CROP);v.setBackground(shape(soft,9));v.setClipToOutline(true);
  row.removeViewAt(0);row.addView(v,0,new LinearLayout.LayoutParams(dp(39),dp(39)));int token=epoch;
  previews.execute(()->{if(epoch!=token)return;try{Bitmap b=MediaTools.preview(e);if(b!=null)v.post(()->{if(epoch==token)v.setImageBitmap(b);});}catch(Exception ignored){}});
 }
 void mediaHub(){
  start("ניקוי מדיה",this::results);
  filter("WhatsApp",e->e.f.getPath().toLowerCase(Locale.ROOT).matches(".*/(whatsapp[^/]*|com[.]whatsapp[^/]*)/.*"));
  filter("Telegram",e->e.f.getPath().toLowerCase(Locale.ROOT).matches(".*/(telegram[^/]*|org[.]telegram[^/]*)/.*"));
  row("סרטונים כפולים","השוואת תוכן מלאה",()->{
   Fileset videos=new Fileset();for(Entry e:scan.all)if(e.kind==1)videos.all.add(e);
   start("סרטונים כפולים",this::mediaHub);marked.clear();selecting=false;async("משווה סרטונים…",()->videos.groups(this,false),g->groupList(g,false));
  });
  row("חשד לטשטוש","לבדיקה ידנית · גם רקע חלק עשוי להיכלל",()->analyze(true));
  row("הקלטות ארוכות וכבדות","שמע מעל 20 דקות או 30 MB",()->analyze(false));
  row("שאריות אפשריות","תיקיות מדיה ללא יישום תואם",this::remnants);
  note("ליצירת עותק דחוס, פתחו תמונה או סרטון מהרשימה ובחרו בדחיסה.");
 }
 void analyze(boolean blur){
  String title=blur?"חשד לטשטוש":"הקלטות ארוכות וכבדות";start(title,this::mediaHub);Fileset snapshot=scan;
  async("בודק במכשיר…",()->{List<Entry> out=new ArrayList<>();for(Entry e:snapshot.all){
   if(Thread.interrupted())throw new CancellationException();
   if(blur&&e.kind==4&&MediaTools.soft(e.f))out.add(e);
   if(!blur&&e.kind==6){long secs=MediaTools.duration(e.f);if(secs>=1200||e.bytes>=31457280){e.note=secs==0?"":secs/60+" דקות";out.add(e);}}
  }return out;},out->list(title,out));
 }
 void remnants(){
  start("שאריות אפשריות",this::mediaHub);note("תיקיות ב־Android/media ללא יישום מזוהה עשויות להכיל מדיה אישית. יש לבדוק כל קובץ.");
  Map<String,List<Entry>> groups=new TreeMap<>();Set<String> installed=new HashSet<>();
  for(ApplicationInfo a:getPackageManager().getInstalledApplications(0))installed.add(a.packageName);
  String parent=new File(scan.base,"Android/media")+"/";
  for(Entry e:scan.all)if(e.f.toString().startsWith(parent)){String id=e.f.toString().substring(parent.length()).split("/",2)[0];if(id.contains(".")&&!installed.contains(id))groups.computeIfAbsent(id,k->new ArrayList<>()).add(e);}
  if(groups.isEmpty())empty("file","לא נמצאו שאריות מזוהות","הבדיקה מוגבלת לתיקיות מדיה נגישות.");
  for(String id:groups.keySet())line(page,"file",id,"",size(sum(groups.get(id))),()->list(id,groups.get(id)));
 }
 void adjustScan(){
  start("מסנני סריקה",this::results);
  int[] age={7,14,30,60,90,180,365},mb={10,25,50,100,250,500,1000};
  line(page,"clock","גיל הורדות","",num(this,"age",30)+" ימים",()->choose("גיל בימים",Arrays.stream(age).mapToObj(String::valueOf).toArray(String[]::new),i->{p.edit().putInt("age",age[i]).apply();adjustScan();}));
  line(page,"file","קבצים גדולים","",ltr(num(this,"mb",100)+" MB"),()->choose("גודל במגה־בייט",Arrays.stream(mb).mapToObj(String::valueOf).toArray(String[]::new),i->{p.edit().putInt("mb",mb[i]).apply();adjustScan();}));
  small("תיקיות שלא ייסרקו",this::exclusions);
 }
 void exclusions(){
  start("החרגות מסריקה",this::fileSettings);note("להוספה פותחים פרטי קובץ ובוחרים בהחרגת התיקייה. השינוי יחול בסריקה הבאה.");
  for(String k:p.getAll().keySet())if(k.startsWith("exclude:")&&on(this,k))line(page,"file",k.substring(8),"","הסרה",()->{set(this,k,false);exclusions();});
 }
 void fileMenu(String title,List<Entry> a,Runnable again){
  choose("פעולות ברשימה",new String[]{selecting?"ביטול בחירה":"בחירה","בחירת הכול","היפוך בחירה","לפי גודל","לפי תאריך","לפי שם","לפי סוג"},i->{
   if(i==0){selecting=!selecting;marked.clear();}
   else if(i<3){selecting=true;for(Entry e:a)if(safe(this,e.f)){if(i==2&&marked.contains(e))marked.remove(e);else marked.add(e);}}
   else if(i==3)a.sort((x,y)->Long.compare(y.bytes,x.bytes));
   else if(i==4)a.sort((x,y)->Long.compare(y.time,x.time));
   else if(i==5)a.sort((x,y)->x.f.getName().compareToIgnoreCase(y.f.getName()));
   else a.sort(Comparator.comparingInt(x->x.kind));
   again.run();
  });
 }

 void settingsSearch(){
  start("חיפוש בהגדרות",this::options);
  EditText input=new EditText(this);input.setSingleLine();input.setTextColor(ink);input.setTextSize(15);input.setHintTextColor(muted);input.setBackground(shape(soft,15));pad(input,12,9);input.setHint("מה לחפש?");add(page,input,-2,4);
  String[] titles={"הרשאות וגישה","פרופילים","אוטומציות והתראות","תצוגה","קבצים וסל המחזור","מדריך הפעלה","כלים ועדכונים","בוסט","יומן","מגמות המכשיר","חיסכון","תנאי ניטור","יישומים"};
  String[] words={"קבצים שימוש נגישות Shizuku הגנות","משחקים לילה","ניטור רקע כפתור צף","גודל טקסט גופן צבע מצב כהה בהיר מקשים","החרגות מועדפים הגנה ריקון אוטומטי","היכרות עזרה","עדכון שיתוף גיבוי שחזור הגדרות איפוס גרסה","RAM זיכרון רם מטמון עוצמה","היסטוריה דוח תקלות סטטיסטיקות","סוללה גרפים נפח","חיסכון בסוללה","חום טעינה איטית מרווח","יישומי מערכת"};
  Runnable[] links={this::permissions,this::profiles,this::automate,this::display,this::fileSettings,()->intro(0),this::manage,this::modes,this::activityLog,this::history,this::saver,this::limits,()->open(2)};
  LinearLayout results=box(false);add(page,results,-2,10);
  Runnable filter=()->{results.removeAllViews();String q=input.getText().toString().trim().toLowerCase(Locale.ROOT);for(int i=0;i<titles.length;i++)if((titles[i]+" "+words[i]).toLowerCase(Locale.ROOT).contains(q))line(results,iconFor(titles[i]),titles[i],"",null,links[i]);if(results.getChildCount()==0)add(results,label("לא נמצאו תוצאות",14,muted,false),-2,10);};
  input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence t,int a,int b,int c){}public void onTextChanged(CharSequence t,int a,int b,int c){}public void afterTextChanged(android.text.Editable e){filter.run();}});
  filter.run();input.requestFocus();
 }
 void manage(){
  start("כלים ועדכונים",this::options);
  row("בדיקת עדכונים","טורבו "+BuildConfig.VERSION_NAME+" · בדיקה ידנית מול GitHub",this::checkUpdate);
  row("מה חדש בגרסה","",this::news);
  row("שיתוף האפליקציה","שליחת קובץ התקנה בלבד",()->async("מכין קובץ לשיתוף…",()->{
   File f=shareFile("טורבו v"+BuildConfig.VERSION_NAME+".apk");try(OutputStream o=new FileOutputStream(f)){copy(getApplicationInfo().sourceDir,o);}return f;
  },f->shareOut(f,"application/vnd.android.package-archive",false)));
  section("העדפות");row("גיבוי הגדרות","תצוגה, ספים ורשימות · ללא תוכן אישי מהקבצים",()->saveAs(71,"Turbo-settings.json","application/json"));
  row("שחזור הגדרות","הניטור יישאר כבוי לאחר השחזור",()->goFor(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),72));
  row("איפוס הגדרות","שמירה על הסל, ההגנות והיומן",()->confirm("לאפס הגדרות?","פעולות אוטומטיות יכובו והעדפות ישוחזרו לברירות המחדל.",()->applyOptions(new HashMap<>())));
  section("אבחון");small("ייצוא דוח",this::exportReport);small("יומן תקלות",this::errors);
 }
 void news(){
  sheet("חדש בטורבו "+BuildConfig.VERSION_NAME,l->{ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.logo);mark.setBackground(shape(soft,16));mark.setClipToOutline(true);l.addView(mark,dp(64),dp(64));add(l,label("הפרופיל האחרון שהפעלתם נשמר אוטומטית. פרופילים חסרי הרשאה מוצגים באפור. בחרו קיצור לפי שעות להפעלה בלחיצה אחת מהבית או ממסך הפינוי.",15,ink,false),-2,12);
   line(l,"bolt","הגדרות פינוי RAM","בדיקת תצוגה והרשאות",null,()->{((Dialog)l.getTag()).dismiss();ramBoard();});
   l.addView(btn("הבנתי",true,()->((Dialog)l.getTag()).dismiss()),-2,-2);
  });
 }
 void goFor(Intent intent,int code){try{startActivityForResult(intent,code);}catch(Exception ex){toast("בורר הקבצים לא זמין");}}
 void saveAs(int code,String name,String type){goFor(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type).putExtra(Intent.EXTRA_TITLE,name),code);}
 void exportReport(){confirm("ייצוא דוח מקומי","הדוח מכיל דגם, גרסת Android, מדדי מכשיר ויומן פעולות שעשוי לכלול שמות יישומים.",()->saveAs(73,"Turbo-report.txt","text/plain"));}
 String report(){
  StringBuilder t=new StringBuilder("Turbo "+BuildConfig.VERSION_NAME+" · "+Build.MODEL+" · Android "+Build.VERSION.RELEASE+"\nRAM "+Core.size(ram(this).availMem)+" / "+Core.size(ram(this).totalMem)+"\nאחסון פנוי "+Core.size(root().getUsableSpace())+"\nסוללה "+level(battery(this))+"%\n");
  for(String[] a:Journal.get(this).events(false))t.append(a[0]+" · "+a[1]+"\n"+a[2]+"\n\n");return t.toString();
 }
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==PlanFile.IMPORT||request==PlanFile.EXPORT){
   if(result==RESULT_OK&&data!=null&&data.getData()!=null&&"content".equals(data.getData().getScheme()))planFile(request,data.getData());
   else exporting=-1;
   return;
  }
  if(result!=RESULT_OK||data==null||data.getData()==null||request<71||request>73)return;
  Uri uri=data.getData();if(!"content".equals(uri.getScheme()))return;
  if(request==72){
   async("בודק את הגיבוי…",()->{try(InputStream in=getContentResolver().openInputStream(uri)){return SettingsIO.read(in);}},map->confirm("לשחזר "+map.size()+" הגדרות?","כולל רשימות יישומים וספי כללים. ניטור, ניקוי מטמון וריקון אוטומטי יישארו כבויים. הגנות קיימות נשמרות.",()->applyOptions(map)));
  }else async("שומר…",()->{String content=request==71?SettingsIO.backup(p):report();try(OutputStream o=getContentResolver().openOutputStream(uri,"wt")){o.write(content.getBytes("UTF-8"));}return true;},ok->toast("הקובץ נשמר"));
 }
 void applyOptions(Map<String,Object> map){
  stopService(new Intent(this,Monitor.class));SharedPreferences.Editor ed=p.edit();
  for(String k:p.getAll().keySet())if(SettingsIO.option(k)&&!k.startsWith("lock:"))ed.remove(k);
  for(Map.Entry<String,Object> item:map.entrySet()){
   Object value=item.getValue();String k=item.getKey();
   if(value instanceof Integer)ed.putInt(k,(Integer)value);else if(!k.startsWith("lock:")||Boolean.TRUE.equals(value))ed.putBoolean(k,(Boolean)value);
  }
  ed.remove("plan.home").remove("rootEnabled").remove("method").putBoolean("watch",false).putBoolean("float",false).putBoolean("cacheBoost",false).putInt("expiry",0).putInt("mode",1).apply();
  theme();open(4);toast("ההגדרות עודכנו");
 }
 File shareFile(String name)throws IOException{
  File dir=new File(getCacheDir(),"share");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();return new File(dir,name);
 }
 Uri shareUri(File f){
  try{return androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".files",f);}
  catch(IllegalArgumentException ex){
   if(SDK_INT>=30)for(android.os.storage.StorageVolume vol:getSystemService(android.os.storage.StorageManager.class).getStorageVolumes()){
    File base=vol.getDirectory();String volumeName=vol.getMediaStoreVolumeName();
    if(base==null||volumeName==null||!f.toString().startsWith(base+"/"))continue;
    Uri collection=android.provider.MediaStore.Files.getContentUri(volumeName);
    try(android.database.Cursor cur=getContentResolver().query(collection,new String[]{"_id"},"_data=?",new String[]{f.getAbsolutePath()},null)){
     if(cur!=null&&cur.moveToFirst())return ContentUris.withAppendedId(collection,cur.getLong(0));
    }
   }throw ex;
  }
 }
 void shareOut(File f,String type,boolean install){
  Uri u=shareUri(f);
  if(install)go(new Intent(Intent.ACTION_VIEW).setDataAndType(u,type).addFlags(1));
  else go(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM,u).addFlags(1),"שיתוף"));
 }
 void checkUpdate(){
  start("עדכון טורבו",this::manage);note("בדיקה ידנית בלבד. קובץ העדכון ייבדק מול מזהה החבילה ותעודת החתימה לפני פתיחת מתקין המערכת.");
  async("בודק את גרסת APK Factory…",()->SettingsIO.latest(this),name->{
   if(name==null){empty("safe","הגרסה עדכנית","טורבו "+BuildConfig.VERSION_NAME+" מותקנת במכשיר.");return;}
   row("גרסה זמינה",name,null);
   button("הורדה ובדיקה",()->{
    start("הורדת עדכון",this::manage);
    async("מוריד ומאמת חתימה…",()->SettingsIO.download(this),f->{
     row("החתימה תואמת","ההתקנה דורשת אישור במערכת",null);
     button("התקנת עדכון",()->{if(SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls())settings(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,true);else shareOut(f,"application/vnd.android.package-archive",true);});
    });
   });
  });
 }

}
