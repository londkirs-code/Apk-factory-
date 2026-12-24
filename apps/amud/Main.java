package il.co.londkirs.amud;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import org.json.*;
import java.util.*;
import java.io.*;
import static il.co.londkirs.amud.Study.*;

public class Main extends AmudViews{
 Study s; SharedPreferences pref; int b,p,tab,chapter,loaded=-1,filter,menuFrom,backPos;
 String query="";
 static final String[] orders={"הכול","זרעים","מועד","נשים","נזיקין","קדשים","טהרות"};
 static final String[] eng={"","Zeraim","Moed","Nashim","Nezikin","Kodashim","Tahorot"};
 static final String[] modes={"גמרא, רש״י ותוספות","גמרא ורש״י","גמרא בלבד"};
 static final int LIB=0,LEARN=1,BOARD=2,CHAPS=3,SET=4,CHAP=5,HELP=6,ROUTE=7,STATS=8;
 ArrayList<Row> rows=new ArrayList<Row>();
 class Row{
  String name,desc;Runnable action,extra;boolean mark,accent;int pct;
  Row(String a,String d,Runnable r,boolean m,int v){name=a;desc=d;action=r;mark=m;pct=v;}
 }
 void add(String a,String d,Runnable r){rows.add(new Row(a,d,r,false,-1));}
 void mark(String a,String d,boolean m,Runnable r){rows.add(new Row((m?"✓  ":"○  ")+a,d,r,m,-1));}
 void meter(String a,String d,int yes,int total,Runnable r){rows.add(new Row(a,d,r,yes==total,100*yes/Math.max(1,total)));}
 void toast(String m){Toast.makeText(this,m,Toast.LENGTH_SHORT).show();}
 public void onCreate(Bundle state){
  super.onCreate(state);pref=getSharedPreferences("amud",0);
  try{
   s=new Study(read(getAssets().open("index.json")),new JSONObject(pref.getString("db","{}")));
   s.state.remove("legacy.chullin");if(s.state.optInt("book")==37)put(s.state,"book",29);b=Math.max(0,Math.min(N-1,s.state.optInt("book",0)));p=s.loc(b);init();
   if(state!=null){
    activeTrack=state.getInt("track",-1);routeOpen=state.getBoolean("routeOpen");
    if(state.containsKey("draft")){draft=new JSONObject(state.getString("draft"));editing=state.getInt("editing");}
    step=state.getInt("guide");chapter=state.getInt("chapter");menuFrom=state.getInt("from");show(state.getInt("tab"),state.getInt("pos"));}
   else if(DailyWidget.OPEN.equals(getIntent().getAction()))openWidget(getIntent());
   else show(pref.getBoolean("introduced",false)?DAILY:GUIDE,0);
  }catch(Exception e){android.util.Log.e("Amud","Startup",e);new AlertDialog.Builder(this).setMessage("טעינת הנתונים נכשלה. הנתונים השמורים לא נמחקו.").setPositiveButton("סגירה",(d,i)->finish()).show();}
 }
 protected void onSaveInstanceState(Bundle x){super.onSaveInstanceState(x);
  x.putInt("track",activeTrack);x.putBoolean("routeOpen",routeOpen);
  if(draft!=null){x.putString("draft",draft.toString());x.putInt("editing",editing);}
  x.putInt("guide",step);x.putInt("chapter",chapter);x.putInt("from",menuFrom);x.putInt("pos",pos());x.putInt("tab",tab);}
 static final int DAILY=9,EDIT=10;
 JSONObject draft;
 int editing=-1,activeTrack=-1;
 boolean routeOpen;
 long shownDay;
 Study.Schedule currentPlan;
 JSONArray tracks(){
  JSONArray result=s.state.optJSONArray("tracks");
  return result==null?new JSONArray():result;
 }
 boolean hasDaily(){
  if(tracks().length()>0||s.state.has("day")&&routeList().length()>0)return true;
  for(int i=0;i<N;i++)if(s.cfg(i).has("start"))return true;
  return false;
 }
 Study.Schedule currentSchedule(){
  if(routeOpen&&routeIndex()>=0)return s.schedule(b,true,today());
  JSONObject t=tracks().optJSONObject(activeTrack);
  if(t!=null&&t.optInt("trackBook")==b)return s.new Schedule(b,false,today(),t);
  return s.schedule(b,false,today());
 }
 void launchPlan(Study.Schedule plan,int track,boolean route){
  activeTrack=track;
  routeOpen=route;
  int unit=plan.from;
  while(unit<plan.to){
   int book=plan.bookAt(unit),page=plan.pageAt(unit);
   JSONObject record=s.data(book,page);
   if(!s.done(book,page,record)&&(plan.mask(book,page)==3||(s.halves(record)&(1<<(unit%2)))==0))break;
   unit++;
  }
  if(unit==plan.to)unit=plan.from;
  b=plan.bookAt(unit);
  jump(plan.pageAt(unit));
 }
 String halfCount(int n){
  if(n==1)return "½";
  return (n/2)+(n%2==1?"½":"");
 }
 String progressLine(Study.Schedule plan){
  if(plan.from==plan.to)return plan.range();
  return plan.range()+"\n"+halfCount(plan.progress())+" מתוך "+halfCount(plan.to-plan.from)+" עמ׳";
 }
 static final int GUIDE=19;
 int step;
 Bitmap hall;
 void scene(int height){
  if(hall==null)hall=asset("hall.jpg");
  ImageView photo=new ImageView(this);photo.setImageBitmap(hall);photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
  if(Build.VERSION.SDK_INT>=21){photo.setBackgroundDrawable(surface(card,0,20));photo.setClipToOutline(true);}
  body.addView(photo,MATCH,dp(height));gap(body,spacing);
 }
 void enter(boolean create){
  pref.edit().putBoolean("introduced",true).apply();step=0;
  if(create)editTrack(-1);else show(DAILY,0);
 }
 void guide(){
  head("עמוד יומי","היכרות  ·  "+(step+1)+" מתוך 3");
  scene(tiny?74:Math.min(225,width/2));
  String[] titles={"בית המדרש שלך","מה לומדים היום?","חוזרים בדיוק למקום"};
  String[] copy={"בוחרים מסכת, עמוד התחלה ועמוד סיום. אפשר ללמוד בכמה מסלולים במקביל, אפילו באותה מסכת.",
   "קובעים קצב ותאריך התחלה. בכל יום מחכה לך במסך המסלולים החלק שתכננת ללמוד, מחצי עמוד ועד כמה דפים.",
   "מסמנים גמרא, רש״י ותוספות תוך כדי לימוד. בלוח רואים מה הושלם, ובמסלולים אפשר לפתוח את החוסר הראשון."};
  TextView h=serif(titles[step],24,ink);h.setGravity(Gravity.CENTER);full(body,h);gap(body,8);
  TextView desc=center(copy[step],16,muted);desc.setTypeface(Typeface.DEFAULT);desc.setLineSpacing(dp(3),1);pad(desc,8,3);full(body,desc);gap(body,spacing);
  LinearLayout dots=row();dots.setGravity(Gravity.CENTER);
  for(int i=2;i>=0;i--){int index=i;TextView dot=center(i==step?"━━":"●",13,i==step?blue:muted);action(dot,()->{step=index;show(GUIDE,0);});dots.addView(dot,dp(40),dp(36));}
  full(body,dots);gap(body,spacing);
  full(body,button(step==2?"יצירת מסלול ראשון":"המשך",true,()->{if(step<2){step++;show(GUIDE,0);}else enter(true);}));
  TextView skip=center("מעבר למסלולים",15,blue);skip.setMinimumHeight(dp(45));action(skip,()->enter(false));full(body,skip);
 }
 void openWidget(Intent intent){
  List<DailyWidget.Entry> entries=DailyWidget.entries(s);
  int index=intent.getIntExtra("position",0);
  if(index>=0&&index<entries.size())launch(entries.get(index));else show(DAILY,0);
 }
 protected void onNewIntent(Intent i){
  super.onNewIntent(i);
  if(DailyWidget.OPEN.equals(i.getAction())){
   if(tab==EDIT)confirm("לצאת מהעריכה ללא שמירה?",()->{draft=null;openWidget(i);});
   else openWidget(i);
  }
 }
 void launch(DailyWidget.Entry e){
  if(e.plan.from==e.plan.to&&e.plan.from==e.plan.total){resumeEntry(e);return;}
  launchPlan(e.plan,e.track,e.route);
 }
 int firstMissing(DailyWidget.Entry e){
  Study.Schedule plan=e.plan;
  for(int u=e.first;u<plan.total;u+=2){
   int book=plan.bookAt(u),page=plan.pageAt(u);
   if(!s.done(book,page,s.data(book,page)))return u;
  }
  return plan.total-2;
 }
 void resumeEntry(DailyWidget.Entry e){
  int u=firstMissing(e);activeTrack=e.track;routeOpen=e.route;b=e.plan.bookAt(u);jump(e.plan.pageAt(u));
 }
 void entryEdit(DailyWidget.Entry e){
  if(e.route)go(ROUTE);
  else if(e.track>=0)editTrack(e.track);
  else{b=e.plan.bookAt(0);p=s.loc(b);activeTrack=-1;routeOpen=false;go(SET);}
 }
 void daily(){
  head("המסלולים שלי",jewish(today()));
  List<DailyWidget.Entry> list=DailyWidget.entries(s);
  if(list.isEmpty()){
   scene(tiny?78:Math.min(165,width/2));
   full(body,serif("מתחילים מסלול לימוד",22,ink));gap(body,6);
   full(body,detail("בחר מסכת, מאיפה להתחיל, עד איפה ללמוד ומה הקצב המתאים לך."));gap(body,12);
   full(body,button("הוספת מסלול",true,()->editTrack(-1)));gap(body,10);
  }else{
   int completed=0,active=0;
   for(DailyWidget.Entry e:list)if(e.plan.to>e.plan.from){active++;if(e.plan.progress()==e.plan.to-e.plan.from)completed++;}
   LinearLayout summary=row();
   TextView add=labelView("＋ הוספת מסלול",15,blue);pad(add,5,10);action(add,()->editTrack(-1));summary.addView(add);
   weight(summary,labelView(active==0?"אין לימוד להיום":"היום  ·  "+completed+" מתוך "+active,15,ink));full(body,summary);gap(body,6);
   int cols=tiny||scale>0||width<320||list.size()==1?1:width>690?3:2;
   for(int i=0;i<list.size();i+=cols){
    LinearLayout line=row();line.setGravity(Gravity.TOP);
    for(int j=cols-1;j>=0;j--){
     if(j<cols-1)gap(line,9);
     weight(line,i+j<list.size()?tile(list.get(i+j)):new View(this));
    }
    full(body,line);gap(body,spacing);
   }
  }
  LinearLayout links=panel();
  item(links,"lib","ספריית המסכתות","לימוד חופשי",()->go(LIB));
  item(links,"flag","מסלול רציף בין מסכתות",routeInfo(),()->go(ROUTE));
  item(links,"grid","ויג׳ט למסך הבית","תצוגה מקדימה והוספה",this::widgetPreview);
 }
 LinearLayout tile(DailyWidget.Entry e){
  Study.Schedule plan=e.plan;
  int n=0,total=(plan.total-e.first)/2;
  for(int u=e.first;u<plan.total;u+=2){
   int book=plan.bookAt(u),page=plan.pageAt(u);
   if(s.done(book,page,s.data(book,page)))n++;
  }
  int first=firstMissing(e);
  boolean done=plan.to>plan.from&&plan.progress()==plan.to-plan.from;
  int accent=done||n==total?green:blue;
  LinearLayout l=box();l.setBackgroundDrawable(surface(card,line,17));pad(l,10,8);
  LinearLayout head=row();
  head.addView(tool("more","עריכת מסלול "+e.name,muted,()->entryEdit(e)));
  weight(head,serif(e.name,17,ink));full(l,head);
  String range=plan.point(e.first,e.route).split(" · ")[0]+" – "+plan.point(plan.total-1,e.route).split(" · ")[0];
  full(l,detail(range));full(l,detail(e.route&&s.state.optBoolean("perBook")?"קצב לפי מסכת":paceName(plan.rate)+" ביום"));
  gap(l,7);
  LinearLayout today=box();today.setBackgroundDrawable(surface(done?mint:tint,0,12));pad(today,7,7);
  full(today,labelView(plan.from==plan.to?"לוח הלימוד":"היום",13,accent));
  full(today,serif(plan.range(),17,ink));
  if(plan.to>plan.from){bar(today,plan.progress(),plan.to-plan.from,0,accent);full(today,labelView(e.status(),13,accent));}
  action(today,()->launch(e));full(l,today);gap(l,9);
  full(l,labelView(n+" מתוך "+total+" עמודים",13,ink));bar(l,n,total,0,green);
  full(l,detail("סיום · "+date(plan.finish)));
  TextView resume=labelView(n==total?"המסלול הושלם":(first<plan.from?"להשלמה · ":"להמשך · ")+plan.point(first,e.route).split(" · ")[0],14,accent);
  resume.setMinimumHeight(dp(42));action(resume,()->resumeEntry(e));full(l,resume);
  hold(l,()->entryEdit(e));action(l,()->launch(e));return l;
 }
 void widgetPreview(){
  Dialog d=sheet("ויג׳ט למסך הבית");LinearLayout l=sheetContent;
  List<DailyWidget.Entry> entries=DailyWidget.entries(s);
  FrameLayout frame=new FrameLayout(this);l.addView(frame,MATCH,dp(132));gap(l,12);
  Runnable demo=new Runnable(){
   int index;
   public void run(){
    frame.removeAllViews();
    View preview=DailyWidget.render(Main.this,entries,-42,index).apply(Main.this,frame);
    preview.setOnClickListener(v->{d.dismiss();if(!entries.isEmpty())launch(entries.get(index));});
    preview.findViewById(R.id.cycle).setOnClickListener(v->{if(entries.size()>1){index=(index+1)%entries.size();run();}});
    frame.addView(preview,MATCH,MATCH);
   }
  };demo.run();
  full(l,detail("לחיצה ארוכה במקום פנוי במסך הבית ← ויג׳טים ← עמוד יומי. לחיצה על שם המסלול פותחת את הלימוד. המספר בצד עובר למסלול הבא."));
  if(Build.VERSION.SDK_INT>=26){
   android.appwidget.AppWidgetManager m=android.appwidget.AppWidgetManager.getInstance(this);
   if(m.isRequestPinAppWidgetSupported()){
    gap(l,12);full(l,button("הוספה למסך הבית",true,()->{if(m.requestPinAppWidget(new ComponentName(this,DailyWidget.class),null,null))d.dismiss();else toast("יש להוסיף דרך מסך הבית");}));
   }
  }
  d.show();
 }
 void editTrack(int i){
  editing=i;
  try{draft=i<0?new JSONObject():new JSONObject(tracks().getJSONObject(i).toString());}
  catch(JSONException e){toast("טעינת המסלול נכשלה");return;}
  if(i<0){
   put(draft,"trackBook",b);put(draft,"first",2*p);put(draft,"limit",2*s.size(b));
   put(draft,"start",today());put(draft,"rate",s.cfg(b).optInt("rate",2));
  }
  show(EDIT,0);
 }
 void clearAnchor(JSONObject options){options.remove("anchor");options.remove("offset");}
 void updateTrack(int book,int first,int limit){
  put(draft,"trackBook",book);put(draft,"first",first);put(draft,"limit",limit);
  clearAnchor(draft);refresh();
 }
 void selectPage(int book,boolean end){
  int first=draft.optInt("first")/2;
  int min=end?first:0;
  String[] pages=new String[s.size(book)-min];
  for(int i=0;i<pages.length;i++)pages[i]=label(s.ref(book,i+min));
  choose(end?"עד עמוד זה כולל":"עמוד ראשון",pages,i->{
   int page=min+i;
   if(end)updateTrack(book,2*first,2*(page+1));
   else updateTrack(book,2*page,page>=draft.optInt("limit")/2?2*s.size(book):draft.optInt("limit"));
  });
 }
 void editor(){
  int book=draft.optInt("trackBook"),first=draft.optInt("first")/2,last=draft.optInt("limit")/2-1;
  Study.Schedule plan=s.new Schedule(book,false,today(),draft);
  head(editing<0?"מסלול חדש":"עריכת מסלול","סיום צפוי  ·  "+jewish(plan.finish)+"  ·  "+date(plan.finish));
  add("מסכת  ·  "+s.name(book),"אפשר ללמוד במסכת בכמה מקומות במקביל",()->{
   String[] names=new String[N];for(int i=0;i<N;i++)names[i]=s.name(i);
   choose("בחירת מסכת",names,k->{if(k!=book)updateTrack(k,0,s.size(k)*2);});
  });
  add("שם המסלול",draft.optString("title","").isEmpty()?"לבחירתך":draft.optString("title"),()->input("שם המסלול",draft.optString("title",""),false,t->{put(draft,"title",t.trim());refresh();}));
  add("מתחילים  ·  "+label(s.ref(book,first)),"בחירת עמוד ראשון",()->selectPage(book,false));
  add("יעד  ·  "+(last==s.size(book)-1?"סוף המסכת":label(s.ref(book,last))),"כולל "+label(s.ref(book,last)),()->choose("יעד הלימוד",new String[]{"סוף המסכת","בחירת עמוד אחרון"},i->{
   if(i==0)updateTrack(book,first*2,2*s.size(book));else selectPage(book,true);
  }));
  add("קצב יומי  ·  "+paceName(plan.rate),plan.range(),()->pacePicker(book,false,draft));
  add("תחילת הלימוד",jewish(draft.optLong("start"))+"  ·  "+date(draft.optLong("start")),()->datePick(false));
  add("✓  שמירת המסלול","הצגה במסך הלימוד היום",()->commitTrack(false));
  rows.get(rows.size()-1).accent=true;
  if(editing>=0)add("הסרת המסלול","הסימונים וההערות יישמרו",()->confirm("להסיר את המסלול מהלימוד היומי?",()->commitTrack(true)));
 }
 void commitTrack(boolean remove){
  JSONArray next=new JSONArray(),old=tracks();
  for(int i=0;i<old.length();i++){
   if(i!=editing)next.put(old.optJSONObject(i));else if(!remove)next.put(draft);
  }
  if(editing<0)next.put(draft);
  put(s.state,"tracks",next);save();draft=null;activeTrack=-1;routeOpen=false;
  show(DAILY,0);
 }
 void pacePicker(int book,boolean route,JSONObject options){
  int[] rates={1,2,3,4,5,6,8,10,12};
  String[] choices=new String[rates.length+1];
  for(int i=0;i<rates.length;i++)choices[i]=(options.optInt("rate",2)==rates[i]?"✓  ":"")+paceName(rates[i]);
  choices[rates.length]="התאמה אישית  ·  בקפיצות של חצי עמוד";
  choose("קצב הלימוד היומי",choices,i->{
   if(i<rates.length)previewPace(book,route,options,rates[i]);
   else customRate(book,route,options);
  });
 }
 void customRate(int book,boolean route,JSONObject options){
  int[] rate={options.optInt("rate",2)};
  LinearLayout panel=box();
  panel.setPadding(dp(10),dp(4),dp(10),dp(4));
  panel.setBackgroundColor(bg);
  TextView value=text(tiny?17:21,ink,true);
  value.setGravity(Gravity.CENTER);panel.addView(value);
  LinearLayout buttons=new LinearLayout(this);
  if(Build.VERSION.SDK_INT>=17)buttons.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  panel.addView(buttons);
  TextView preview=text(tiny?12:15,muted,false);
  preview.setGravity(Gravity.CENTER);panel.addView(preview);
  Runnable render=()->{
   value.setText(paceName(rate[0])+" ביום");
   JSONObject trial=new JSONObject();
   for(String key:new String[]{"first","limit","day","start"})if(options.has(key))put(trial,key,options.opt(key));
   put(trial,"rate",rate[0]);
   Study.Schedule plan=s.new Schedule(book,route,today(),trial);
   preview.setText("סיום לפי תאריך ההתחלה  ·  "+date(plan.finish));
  };
  for(int delta:new int[]{-1,1}){
   Button key=new Button(this);key.setText(delta>0?"+ חצי עמוד":"− חצי עמוד");
   key.setOnClickListener(v->{rate[0]=Math.max(1,Math.min(MAX_RATE,rate[0]+delta));render.run();});
   buttons.addView(key,new LinearLayout.LayoutParams(0,-2,1));
  }
  render.run();
  new AlertDialog.Builder(this).setTitle("קצב מותאם אישית").setView(panel)
   .setPositiveButton("המשך",(d,i)->previewPace(book,route,options,rate[0])).setNegativeButton("ביטול",null).show();
 }
 void previewPace(int book,boolean route,JSONObject options,int rate){
  String key=route?"day":"start";
  long now=today();
  Study.Schedule old=s.new Schedule(book,route,now,options);
  JSONObject preview=new JSONObject();
  for(String field:new String[]{key,"first","limit"})if(options.has(field))put(preview,field,options.opt(field));
  put(preview,"rate",rate);
  Study.Schedule reset=s.new Schedule(book,route,now,preview);
  boolean running=old.enabled&&old.from>options.optInt("first")&&old.from<old.total;
  put(preview,"anchor",now);put(preview,"offset",old.from);
  Study.Schedule keep=s.new Schedule(book,route,now,preview);
  String restart=(old.enabled?"חישוב מתאריך ההתחלה":"התחלה היום")+"  ·  סיום "+date(reset.finish);
  String[] choices=running?new String[]{"מהיום, מהנקודה המתוכננת  ·  סיום "+date(keep.finish),restart}:new String[]{restart};
  choose(paceName(rate)+" ביום",choices,i->{
   clearAnchor(options);
   if(running&&i==0){put(options,"anchor",now);put(options,"offset",old.from);}
   if(!old.enabled)put(options,key,now);
   put(options,"rate",rate);
   if(route)options.remove("perBook");
   if(options!=draft){if(!route)put(s.state,s.id(book),options);save();}
   refresh();
  });
 }

 protected void onResume(){
  super.onResume();
  if(s!=null&&scroll!=null&&shownDay!=today()&&tab!=EDIT)refresh();
 }
 static final int GOALS=11,DISPLAY=12,BACKUP=13,ABOUT=14,ORDERS=15,SEARCH=16,GAPS=17,FOCUS=18;
 final int[] positions=new int[20];
 int expanded=-1,boardFilter=0,chapterFilter=0,gapType=0,searchLimit=24;
 boolean favoritesOnly,globalGoals,searchHere;
 String term="";
 int pendingScroll=-1;
 View boardCursor;
 final List<View> boardCells=new ArrayList<>();
 final Map<Integer,JSONArray> cache=new LinkedHashMap<Integer,JSONArray>(){
  protected boolean removeEldestEntry(Map.Entry<Integer,JSONArray> entry){return size()>4;}
 };
 JSONArray headings(int book,int page){
  try{
   if(!cache.containsKey(book))cache.put(book,new JSONArray(read(getAssets().open(book+".json"))));
   return cache.get(book).getJSONArray(page);
  }catch(Exception e){throw new IllegalStateException("Missing page "+book+"/"+page,e);}
 }
 void init(){palette(s.state);}
 void save(){pref.edit().putString("db",s.state.toString()).apply();DailyWidget.sync(this,s,-1);}
 void locate(){
  put(s.state,"book",b);s.config(b,"last",p);
  JSONArray recent=new JSONArray().put(b),old=s.state.optJSONArray("recent");
  if(old!=null)for(int i=0;i<old.length()&&recent.length()<6;i++)if(old.optInt(i)!=b)recent.put(old.optInt(i));
  put(s.state,"recent",recent);save();
 }
 void open(int book){
  routeOpen=false;activeTrack=-1;b=book;boardFilter=0;expanded=-1;
  int page=s.planned(b);jump(page);
 }
 void jump(int page){
  p=Math.max(0,Math.min(page,s.size(b)-1));locate();
  show(tab==FOCUS?FOCUS:LEARN,pref.getInt("scroll-"+b+"-"+p,0));
 }
 void head(String label,String description){title.setText(label);sub.setText(description);}
 int pos(){return scroll==null?0:scroll.getScrollY();}
 void remember(){
  positions[tab]=pos();
  if(tab==LEARN)pref.edit().putInt("scroll-"+b+"-"+p,pos()).apply();
 }
 protected void onPause(){if(scroll!=null)remember();super.onPause();}
 public void onConfigurationChanged(android.content.res.Configuration cfg){
  super.onConfigurationChanged(cfg);init();refresh();
 }
 void go(int screen){
  if(tab==EDIT&&screen!=EDIT){confirm("לצאת בלי לשמור את המסלול?",()->{draft=null;tab=DAILY;go(screen);});return;}
  remember();
  if(screen==SET&&tab!=SET)menuFrom=tab;
  if(screen==BOARD&&tab==BOARD){centerPage();return;}
  if(screen==DAILY){show(DAILY,0);return;}
  if(screen==tab){scroll.scrollTo(0,0);return;}
  show(screen,positions[screen]);
 }
 void centerPage(){
  if(boardCursor==null)return;
  Rect bounds=new Rect();boardCursor.getDrawingRect(bounds);body.offsetDescendantRectToMyCoords(boardCursor,bounds);
  scroll.scrollTo(0,Math.max(0,bounds.centerY()-scroll.getHeight()/2));
 }
 void refresh(){
  View v=getCurrentFocus();int id=v==null?-1:v.getId();
  show(tab,pos());
  if(id>0&&!root.isInTouchMode()){View next=root.findViewById(id);if(next!=null)next.requestFocus();}
 }
 void identify(View v,int[] counter){
  if(v.isFocusable()&&v!=scroll)v.setId(++counter[0]);
  if(v instanceof ViewGroup){
   ViewGroup parent=(ViewGroup)v;
   for(int i=0;i<parent.getChildCount();i++)identify(parent.getChildAt(i),counter);
  }
 }
 void show(int screen,int at){
  int old=tab;tab=screen;keyBoard=false;shownDay=today();currentPlan=currentSchedule();rows.clear();boardCursor=null;boardCells.clear();
  root=box();root.setBackgroundColor(bg);
  LinearLayout header=row();header.setBackgroundColor(card);pad(header,tiny?2:8,tiny?2:6);
  boolean main=screen==LEARN||screen==BOARD||screen==CHAPS||screen==DAILY;
  if(main){
   header.addView(tool("gear","הגדרות",ink,()->go(SET)));
   header.addView(tool("lib","ספריית מסכתות",ink,()->go(LIB)));
  }
  if(screen==DAILY){header.addView(tool("grid","תצוגת הוויג׳ט",blue,this::widgetPreview));}
  else if(screen!=GUIDE&&screen!=EDIT)header.addView(tool("more","פעולות מהירות",muted,this::menu));
  LinearLayout heading=box();
  title=serif("",tiny?19:22,ink);sub=detail("");full(heading,title);full(heading,sub);weight(header,heading);
  if(main){
   if(screen!=DAILY){action(title,this::switchBook);action(sub,this::picker);}else action(title,this::menu);
   gap(header,7);TextView badge=center(screen==DAILY?"+":s.name(b).substring(0,1),19,WHITE);
   heroColor(badge);badge.setContentDescription(screen==DAILY?"מסלול חדש":"הלימוד היום והמסלולים");action(badge,()->{if(screen==DAILY)editTrack(-1);else go(DAILY);});
   header.addView(badge,dp(tiny?32:41),dp(tiny?32:41));
  }else header.addView(tool("right","חזרה",ink,this::onBackPressed));
  full(root,header);divider(root);
  scroll=new ScrollView(this);scroll.setFillViewport(false);
  body=box();pad(body,tiny?5:12,spacing);scroll.addView(body);
  root.addView(scroll,new LinearLayout.LayoutParams(MATCH,0,1));
  switch(screen){
   case GUIDE:guide();break;
   case LIB:library();break;
   case LEARN:case FOCUS:learn();break;
   case BOARD:board();break;
   case CHAPS:chapters();break;
   case SET:settings();break;
   case HELP:help();break;
   case ROUTE:route();break;
   case STATS:stats();break;
   case DAILY:daily();break;
   case EDIT:editor();break;
   case GOALS:goals();break;
   case DISPLAY:display();break;
   case BACKUP:backup();break;
   case ABOUT:about();break;
   case ORDERS:ordersScreen();break;
   case GAPS:gaps();break;
   case SEARCH:searchScreen();break;
  }
  if(!rows.isEmpty())renderRows();
  if(screen==LEARN&&s.state.optBoolean("hints",tiny))full(root,center("1 גמרא   2 רש״י   4 הבא   5 דף   6 קודם",12,muted));
  if(main)navigation();
  identify(root,new int[]{1000});
  setContentView(root);
  ScrollView current=scroll;
  scroll.post(()->{
   if(current!=scroll)return;
   if(tab==BOARD&&old!=BOARD&&(at==0||keyBoard)){
    centerPage();
    if(boardCursor!=null&&(!root.isInTouchMode()||keyBoard)){
     boardCursor.setFocusableInTouchMode(true);
     boardCursor.requestFocus();
    }
   }
   else scroll.scrollTo(0,at);
  });
  if(old!=tab&&animate){body.setAlpha(.6f);body.animate().alpha(1f).setDuration(150);}
 }
 void navigation(){
  divider(root);
  LinearLayout nav=row();nav.setBackgroundColor(card);pad(nav,4,tiny?1:5);
  String[] labels={"פרקים","לוח","לימוד","מסלולים"},glyphs={"list","grid","book","target"};
  for(int i=0;i<4;i++){
   int screen=i==3?DAILY:CHAPS-i;
   boolean selected=tab==screen;
   LinearLayout cell=box();cell.setGravity(Gravity.CENTER);
   if(!tiny){
    ImageView symbol=icon(glyphs[i],selected?blue:muted,30);
    if(selected)symbol.setBackgroundDrawable(surface(tint,0,17));
    pad(symbol,12,3);cell.addView(symbol,dp(49),dp(28));
   }
   TextView text=center(labels[i],13,selected?blue:muted);pad(text,1,tiny?7:2);full(cell,text);
   action(cell,()->go(screen));weight(nav,cell);
  }
  full(root,nav);
 }
 void renderRows(){
  if(tab==EDIT){
   LinearLayout card=panel();
   String[] glyphs={"lib","note","flag","target","clock","cal"};
   for(int i=0;i<rows.size();i++){
    Row r=rows.get(i);
    if(i<6)item(card,glyphs[i],r.name,i==0||i==2||i==3?"":r.desc,r.action);
    else if(i==6)full(body,button("שמירת המסלול",true,r.action));
    else item(body,"trash",r.name,r.desc,r.action);
   }
   return;
  }
  for(int i=0;i<rows.size();i++){
   Row r=rows.get(i);LinearLayout wrap=panel();
   if(r.accent){
    heroColor(wrap);pad(wrap,14,14);
    full(wrap,serif(r.name,19,WHITE));gap(wrap,4);full(wrap,labelView(r.desc,14,0xffe1edff));
    if(r.pct>=0){gap(wrap,6);bar(wrap,r.pct,100,0,0xff43caa8);}
    if(r.extra!=null){
     LinearLayout actions=row();gap(wrap,6);weight(actions,button("עריכה",false,r.extra));gap(actions,8);
     weight(actions,button("ללימוד",true,r.action));full(wrap,actions);hold(wrap,r.extra);
    }
    action(wrap,r.action);
   }else{
    if(r.pct>=0)bar(wrap,r.pct,100,0,green);
    item(wrap,r.name.startsWith("＋")?"add":tab==ROUTE?"flag":"book",r.name,r.desc,r.action);
   }
  }
 }
 void switchBook(){
  JSONArray recent=s.state.optJSONArray("recent");
  Dialog dialog=sheet("מעבר מהיר למסכת");LinearLayout l=sheetContent;
  full(l,button("חיפוש מסכת",false,()->{dialog.dismiss();search();}));
  if(recent!=null)for(int i=0;i<recent.length();i++){
   int book=recent.optInt(i,-1);if(book<0||book>=N)continue;
   item(l,"book",s.name(book),label(s.ref(book,s.loc(book))),()->{dialog.dismiss();open(book);});
  }
  full(l,button("לכל המסכתות",true,()->{dialog.dismiss();go(LIB);}));dialog.show();
 }
 void library(){
  head("ספריית המסכתות","37 מסכתות  ·  שישה סדרים");
  LinearLayout top=row();
  top.addView(tool("filter","ששת הסדרים",blue,()->go(ORDERS)));
  weight(top,button(query.isEmpty()?"חיפוש מסכת":query,false,this::search));
  top.addView(tool("search","חיפוש בדיבורים המתחילים",blue,()->go(SEARCH)));
  full(body,top);gap(body,spacing);
  if(s.state.has("book")&&query.isEmpty())hero("המשך הלימוד",s.name(b)+"  ·  "+label(s.ref(b,p)),chapterText(p),()->jump(p));
  LinearLayout options=row();
  boolean grid=!s.state.optBoolean("list")&&!tiny;
  options.addView(tool(grid?"list":"grid","שינוי תצוגה",blue,()->prefChange("list",grid)));
  options.addView(tool("star","מועדפים",favoritesOnly?gold:muted,()->{favoritesOnly=!favoritesOnly;refresh();}));
  weight(options,button("סדר  ·  "+orders[filter],false,()->choose("בחירת סדר",orders,i->{query="";filter=i;refresh();})));
  full(body,options);gap(body,spacing);
  ArrayList<Integer> matches=new ArrayList<>();
  for(int book=0;book<N;book++){
   if(filter>0&&!eng[filter].equals(s.book(book).optString(2)))continue;
   if(favoritesOnly&&!s.state.optBoolean("fav"+book))continue;
   if(!s.name(book).contains(query)&&!s.book(book).optString(1).toLowerCase(Locale.US).contains(query.toLowerCase(Locale.US))&&!query.equals(""+(book+1)))continue;
   matches.add(book);
  }
  if(matches.isEmpty())full(body,button("אין תוצאות  ·  איפוס הסינון",false,()->{query="";filter=0;favoritesOnly=false;refresh();}));
  for(int i=0;i<matches.size();i+=grid?2:1){
   LinearLayout pair=row();
   if(grid){weight(pair,i+1<matches.size()?libraryCard(matches.get(i+1)):new View(this));gap(pair,8);}
   weight(pair,libraryCard(matches.get(i)));full(body,pair);gap(body,spacing);
  }
  full(body,button("הלימוד היום והמסלולים",true,()->go(DAILY)));
 }
 LinearLayout libraryCard(int book){
  LinearLayout l=box();pad(l,10,9);l.setBackgroundDrawable(surface(card,line,17));
  int total=s.size(book),count=s.total(book);
  LinearLayout header=row();String key="fav"+book;
  header.addView(tool("star","מועדפת  ·  "+s.name(book),s.state.optBoolean(key)?gold:muted,()->prefChange(key,!s.state.optBoolean(key))));
  weight(header,serif(s.name(book),18,ink));full(l,header);
  full(l,detail(count+" מתוך "+total+" עמ׳"));gap(l,4);bar(l,count,total,0,count==total?green:blue);
  action(l,()->open(book));return l;
 }
 void ordersScreen(){
  head("ששת סדרי הש״ס","ספריית המסכתות");
  LinearLayout l=panel();
  for(int i=1;i<orders.length;i++){
   int f=i,count=0;for(int k=0;k<N;k++)if(eng[i].equals(s.book(k).optString(2)))count++;
   item(l,"lib",orders[i],count==1?"מסכת אחת":count+" מסכתות",()->{filter=f;query="";favoritesOnly=false;show(LIB,0);});
  }
  full(body,button("כל המסכתות",true,()->{filter=0;favoritesOnly=false;query="";show(LIB,0);}));
 }
 void search(){input("שם מסכת או מספר",query,false,t->{query=t.trim();filter=0;show(LIB,0);});}
 String chapterText(int idx){JSONArray a=s.page(b,idx).optJSONArray(2);String out="";for(int i=0;i<a.length();i++){int c=a.optInt(i);out+=(i==0?"":"  ·  ")+s.book(b).optJSONArray(4).optString(c-1);}return out;}
 String status(int i){JSONObject r=s.data(b,i);int n=s.reviews(b,i,r);return n>0?(s.count(b,i)>0&&s.checked(r)==s.count(b,i)?"מהדרין":"הושלם")+" ×"+n:r.optBoolean("g")||r.optBoolean("r")||s.checked(r)>0?"בלימוד":"טרם נלמד";}
 String shortPage(int page){
  String ref=s.ref(b,page);
  return heb(Integer.parseInt(ref.substring(0,ref.length()-1)))+(ref.endsWith("a")?".":":");
 }
 String chapterName(int idx){
  int c=s.page(b,idx).optJSONArray(2).optInt(0);
  return "פרק "+heb(c)+"׳  ·  "+chapterText(idx);
 }
 String hint(int page){
  JSONObject r=s.data(b,page);
  if(s.done(b,page,r))return s.count(b,page)>0&&s.checked(r)==s.count(b,page)?"כל הדיבורים נלמדו":"העמוד הושלם";
  if(!r.optBoolean("g"))return "גמרא להשלמה";
  if(s.mode(b)!=2&&!r.optBoolean("r"))return "רש״י להשלמה";
  int left=s.goal(b,page)-s.checked(r);
  return left==1?"נשאר דיבור אחד להשלמת היעד":"נשארו עוד "+left+" דיבורים ליעד";
 }
 LinearLayout flag(int page,String key,String name){
  boolean checked=s.data(b,page).optBoolean(key);
  LinearLayout l=row();l.setBackgroundDrawable(surface(checked?mint:card,checked?green:line,15));pad(l,9,tiny?6:10);
  l.setMinimumHeight(dp(tiny?37:49));
  l.addView(icon(key.equals("g")?"book":"file",checked?green:muted,18));
  weight(l,serif(name,18,checked?green:ink));gap(l,7);l.addView(check(checked));
  action(l,()->update(page,key,!checked));return l;
 }
 View check(boolean on){
  ImageView v=icon("tick",on?WHITE:card,tiny?17:22);pad(v,3,3);
  v.setBackgroundDrawable(surface(on?0xff07866b:card,on?0xff07866b:muted,25));
  v.setContentDescription(on?"מסומן":"לא מסומן");return v;
 }
 void learn(){
  boolean focus=tab==FOCUS;
  head(focus?s.name(b)+"  ·  "+label(s.ref(b,p)):s.name(b),focus?"לימוד ממוקד":chapterName(p));
  JSONObject r=s.data(b,p);
  if(!focus){
   LinearLayout page=panel(),top=row();
   TextView next=center("‹ הבא",15,blue),prev=center("הקודם ›",15,blue);
   next.setMinimumHeight(dp(44));prev.setMinimumHeight(dp(44));
   next.setContentDescription("העמוד הבא");prev.setContentDescription("העמוד הקודם");
   action(next,()->move(1));action(prev,()->move(-1));
   top.addView(next,dp(tiny?43:61),WRAP);
   LinearLayout middle=box();
   TextView name=serif("דף "+label(s.ref(b,p))+" ▾",21,ink);name.setGravity(Gravity.CENTER);full(middle,name);
   if(!tiny)full(middle,center("בחירת דף",12,muted));
   action(middle,this::picker);weight(top,middle);top.addView(prev,dp(tiny?49:66),WRAP);full(page,top);
   int completed=s.total(b);bar(page,completed,s.size(b),0,green);
   if(!tiny)full(page,center("הושלמו "+completed+" מתוך "+s.size(b)+" עמודים",13,muted));
   LinearLayout flags=row();weight(flags,flag(p,"r","רש״י"));gap(flags,8);weight(flags,flag(p,"g","גמרא"));full(body,flags);gap(body,spacing);
   if(currentPlan.enabled){
    String todayText="היום  ·  "+progressLine(currentPlan);
    TextView plan=center(todayText,14,blue);pad(plan,5,6);plan.setBackgroundDrawable(surface(tint,0,12));
    action(plan,()->launchPlan(currentPlan,activeTrack,routeOpen));full(body,plan);gap(body,spacing);
   }
   int mask=currentPlan.mask(b,p);
   if(mask==1||mask==2||r.has("halves")||currentPlan.rate%2!=0){
    LinearLayout halves=row();
    for(int i=2;i>=1;i--){
     int half=i;boolean selected=(s.halves(r)&i)!=0;
     weight(halves,button((selected?"✓ ":"")+(i==1?"מחצית ראשונה":"מחצית שנייה")+(mask==i?" · היום":""),selected,()->change("halves",s.halves(r)^half)));
     if(i==2)gap(halves,6);
    }
    full(body,halves);gap(body,spacing);
   }
  }
  if(s.count(b,p)>0)tosCard(panel(),p,null);
  else{
   TextView empty=detail("אין דיבור מתחיל חדש בעמוד הזה");pad(empty,8,10);full(body,empty);
  }
  if(focus){full(body,button("יציאה ממצב ממוקד",false,()->go(LEARN)));return;}
  LinearLayout actions=row();weight(actions,button(r.optString("note","").isEmpty()?"הוספת הערה":"הערות  ·  1",false,this::note));gap(actions,8);
  weight(actions,button("חזרות  ·  "+Math.max(0,s.reviews(b,p,r)-1),false,this::reviewSheet));full(body,actions);
  String note=r.optString("note","");if(!note.isEmpty()){gap(body,spacing);TextView t=detail(note);t.setMaxLines(3);pad(t,6,6);action(t,this::note);full(body,t);}
  gap(body,spacing);
  full(body,button("מעבר לפרק  ·  "+chapterText(p),false,()->{expanded=s.page(b,p).optJSONArray(2).optInt(0);show(CHAPS,0);}));
  if(currentPlan.enabled){gap(body,spacing);full(body,button("חזרה ללימוד היום",false,()->go(DAILY)));}
 }
 void tosCard(LinearLayout l,int page,Runnable after){
  int total=s.count(b,page),goal=s.goal(b,page);
  if(total==0){full(l,detail("אין דיבור מתחיל חדש בעמוד"));return;}
  JSONObject r=s.data(b,page);String flags=r.optString("t","");
  int checked=s.checked(r);
  LinearLayout heading=row();heading.addView(labelView(checked+" מתוך "+total,16,blue));weight(heading,labelView("תוספות בעמוד",18,ink));full(l,heading);
  gap(l,6);bar(l,checked,total,goal,checked==total?0xffdb9a24:checked>=goal&&goal>0?green:blue);
  LinearLayout status=row();status.addView(labelView(goal>0?"יעד "+s.pct(b)+"%":"רשות",13,muted));gap(status,6);weight(status,labelView(hint(page),13,s.done(b,page,r)?green:muted));full(l,status);
  gap(l,7);LinearLayout quick=row();
  quick.addView(tool("trash","ניקוי הסימונים",muted,()->confirm("לנקות את סימוני התוספות בעמוד?",()->bulk(page,0,after))));
  weight(quick,button("סימון הכול",false,()->bulk(page,total,after)));gap(quick,5);
  weight(quick,button("השלמה ליעד",false,()->bulk(page,(total*s.pct(b)+99)/100,after)));
  full(l,quick);gap(l,5);
  JSONArray names=headings(b,page);
  for(int i=0;i<total;i++){
   int index=i;boolean on=flags.length()>i&&flags.charAt(i)=='1';
   if(i>0)divider(l);
   LinearLayout entry=row();entry.setMinimumHeight(dp(tiny?37:tab==FOCUS?58:46));
   pad(entry,5,Math.max(4,spacing-4));
   if(on)entry.setBackgroundDrawable(surface(mint,0,10));
   entry.addView(center(""+(i+1),13,muted),dp(23),WRAP);gap(entry,4);
   TextView opening=serif(names.optString(i),Math.min(22,Math.max(16,s.state.optInt("titleSize",19))),on?green:ink);weight(entry,opening);
   gap(entry,8);entry.addView(check(on));
   action(entry,()->{
    String old=s.data(b,page).optString("t","");
    char[] values=(old.isEmpty()?bits(total,0):old).toCharArray();
    values[index]=values[index]=='0'?'1':'0';
    update(page,"t",new String(values));
    if(after!=null)after.run();
   });
   full(l,entry);
  }
 }
 void bulk(int page,int desired,Runnable after){
  int count=s.count(b,page);String old=s.data(b,page).optString("t","");
  String value=old.isEmpty()?bits(count,0):old;
  if(desired==0)value=bits(count,0);
  else for(int i=s.checked(s.data(b,page));i<desired;i++)value=value.replaceFirst("0","1");
  if(value.equals(old))return;
  update(page,"t",value);if(after!=null)after.run();
  if(after==null){
   int book=b;
   TextView undo=button("ביטול הסימון האחרון",false,()->{if(b==book)update(page,"t",old);});
   LinearLayout parent=root;parent.addView(undo,parent.getChildCount()-1,new LinearLayout.LayoutParams(MATCH,WRAP));
   undo.postDelayed(()->parent.removeView(undo),4500);
  }
 }
 void editTos(int page){
  Dialog dialog=sheet("תוספות  ·  "+label(s.ref(b,page)));
  LinearLayout content=sheetContent;
  Runnable render=new Runnable(){public void run(){
   content.removeAllViews();tosCard(content,page,this);
   full(content,button("סיום העריכה",true,dialog::dismiss));
  }};
  render.run();dialog.show();
 }
 void update(int page,String key,Object value){
  JSONObject r=s.data(b,page);boolean was=s.done(b,page,r);put(r,key,value);
  if(key.equals("halves"))put(r,"g",r.optInt("halves")==3);
  if(key.equals("g"))r.remove("halves");
  boolean complete=s.done(b,page,r);
  if(was&&!complete)put(r,"v",0);
  if(!was&&complete){
   put(r,"v",1);put(r,"learned",today());
   if(s.state.optBoolean("vibrate",true))root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
  }
  s.config(b,s.ref(b,page),r);save();refresh();
  if(!was&&complete)celebrate(page);
 }
 void celebrate(int page){
  int number=s.page(b,page).optJSONArray(2).optInt(0);
  for(int i=0;i<s.size(b);i++)if(in(i,number)&&!s.done(b,i,s.data(b,i))){toast("העמוד הושלם");return;}
  boolean all=s.total(b)==s.size(b);
  String name=all?"מסכת "+s.name(b):s.book(b).optJSONArray(4).optString(number-1);
  put(s.state,"finished-"+s.id(b)+"-"+number,today());save();
  Dialog dialog=sheet(all?"סיום מסכת":"סיום פרק");LinearLayout l=sheetContent;
  ImageView image=new ImageView(this);image.setImageBitmap(volume);l.addView(image,MATCH,dp(tiny?82:148));
  TextView h=serif("הדרן עלך "+name,24,ink);h.setGravity(Gravity.CENTER);full(l,h);
  full(l,center(jewish(today()),15,gold));gap(l,16);
  full(l,button(all?"לסיכום הלימוד":"לפרקי המסכת",true,()->{dialog.dismiss();go(all?STATS:CHAPS);}));
  dialog.show();
 }
 void change(String key,Object value){update(p,key,value);}
 void flip(String key){change(key,!s.data(b,p).optBoolean(key));}
 void note(){noteAt(p);}
 void noteAt(int page){
  String key=s.ref(b,page);int book=b;
  String original=s.data(book,page).optString("note","");
  if(useKeypad()){input("הערה  ·  "+label(key),original,false,t->update(page,"note",t));return;}
  Dialog dialog=sheet("הערה  ·  "+s.name(book)+" "+label(key));LinearLayout l=sheetContent;
  EditText e=new EditText(this);e.setMinLines(4);e.setGravity(Gravity.TOP|Gravity.RIGHT);
  e.setTextColor(ink);e.setText(original);e.setSelection(original.length());e.setBackgroundDrawable(surface(bg,line,14));pad(e,12,12);full(l,e);
  Runnable persist=()->{JSONObject data=s.data(book,page);put(data,"note",e.getText().toString());s.config(book,key,data);save();};
  e.addTextChangedListener(new TextWatcher(){
   public void onTextChanged(CharSequence c,int a,int z,int k){}
   public void beforeTextChanged(CharSequence c,int a,int z,int k){}
   public void afterTextChanged(Editable value){e.removeCallbacks(persist);e.postDelayed(persist,300);}
  });
  dialog.setOnDismissListener(d->{e.removeCallbacks(persist);persist.run();refresh();});
  full(l,detail("השינויים נשמרים אוטומטית"));gap(l,8);
  full(l,button("סיום העריכה",true,dialog::dismiss));
  item(l,"trash","מחיקת ההערה","",()->confirm("למחוק את ההערה?",()->{e.setText("");dialog.dismiss();}));
  dialog.show();
 }
 void review(int delta){reviewAt(p,delta);}
 void reviewAt(int page,int delta){
  JSONObject r=s.data(b,page);int n=s.reviews(b,page,r);
  if(n==0){toast("יש להשלים תחילה את העמוד");return;}
  if(n+delta<1||n+delta>10){toast(n==1?"אין חזרות להפחתה":"עד תשע חזרות");return;}
  put(r,"review"+(delta>0?n:n-1),delta>0?Long.valueOf(today()):null);update(page,"v",n+delta);
 }
 void reviewSheet(){
  Dialog dialog=sheet("חזרות  ·  "+label(s.ref(b,p)));LinearLayout l=sheetContent;
  JSONObject r=s.data(b,p);int n=s.reviews(b,p,r);
  LinearLayout controls=row();
  controls.addView(tool("minus","הפחתת חזרה",blue,()->{dialog.dismiss();review(-1);reviewSheet();}));
  weight(controls,center(""+Math.max(0,n-1),30,purple));
  controls.addView(tool("add","הוספת חזרה",blue,()->{dialog.dismiss();review(1);reviewSheet();}));full(l,controls);
  full(l,center("היסטוריית הלימוד",17,ink));
  for(int i=n-1;i>=0;i--){
   String key=i==0?"learned":"review"+i;
   item(l,"tick",i==0?"לימוד ראשון":"חזרה "+i,r.has(key)?date(r.optLong(key)):"תאריך לא תועד",null);
  }
  full(l,button("סגירה",true,dialog::dismiss));dialog.show();
 }
 boolean in(int j,int c){JSONArray a=s.page(b,j).optJSONArray(2);for(int i=0;i<a.length();i++)if(a.optInt(i)==c)return true;return false;}
 final String[] filters={"כל העמודים","טרם נלמדו","לימוד חלקי","חסר ליעד התוספות","יש הערה","נלמד ללא חזרה","השלמה מלאה","חזרה אחת","שתי חזרות","שלוש חזרות ומעלה","עמודים שמורים"};
 boolean matches(int i,int filter){
  JSONObject r=s.data(b,i);int count=s.checked(r),learned=s.reviews(b,i,r);
  boolean started=r.optBoolean("r")||s.halves(r)>0||count>0;
  switch(filter){
   case 1:return !started;
   case 2:return started&&learned==0;
   case 3:return count<s.goal(b,i);
   case 4:return !r.optString("note","").trim().isEmpty();
   case 5:return learned==1;
   case 6:return learned>0&&count==s.count(b,i);
   case 7:return learned==2;
   case 8:return learned==3;
   case 9:return learned>=4;
   case 10:return r.optBoolean("saved");
   default:return true;
  }
 }
 void filterBoard(){
  String[] labels=new String[filters.length];
  for(int f=0;f<labels.length;f++){
   int count=0;for(int i=0;i<s.size(b);i++)if(matches(i,f))count++;
   labels[f]=filters[f]+"  ·  "+count;
  }
  choose("סינון עמודים",labels,f->{boardFilter=f;show(BOARD,0);});
 }
 void statTile(LinearLayout parent,String name,int number,int total,int color){
  LinearLayout block=box();block.setBackgroundDrawable(surface(card,line,15));pad(block,3,spacing);
  full(block,center(name,14,muted));full(block,center(""+number,tiny?17:23,color));
  if(total>0){full(block,center("מתוך "+total,13,muted));bar(block,number,total,0,color);}
  else if(!tiny)full(block,center("מצטברות",13,muted));
  weight(parent,block);
 }
 void board(){
  head(s.name(b),"לוח מתכלל  ·  "+s.size(b)+" עמודים");
  int count=0,total=0,reviews=0;
  for(int i=0;i<s.size(b);i++){
   JSONObject r=s.data(b,i);count+=s.checked(r);total+=s.count(b,i);reviews+=Math.max(0,s.reviews(b,i,r)-1);
  }
  LinearLayout stats=row();statTile(stats,"חזרות",reviews,0,purple);gap(stats,6);
  statTile(stats,"תוספות",count,total,blue);gap(stats,6);statTile(stats,"עמודים",s.total(b),s.size(b),green);full(body,stats);gap(body,spacing);
  int[] colors={muted,green,blue,purple,gold},fills={card,mint,tint,dark?0xff33294f:0xfff3ecff,dark?0xff463621:0xfffff5da};
  int[] levels={1,5,7,8,9};
  LinearLayout legend=panel(),keys=row();
  for(int i=4;i>=0;i--){
   int f=levels[i];TextView t=center(new String[]{"טרם","נלמד","1","2","3+"}[i],13,colors[i]);
   t.setBackgroundDrawable(surface(fills[i],colors[i],10));pad(t,1,8);
   action(t,()->{boardFilter=boardFilter==f?0:f;show(BOARD,0);});weight(keys,t);if(i>0)gap(keys,5);
  }
  full(legend,keys);gap(legend,6);
  full(legend,center("צבע לפי חזרות  ·  פס תוספות  ·  נקודה להערה",12,muted));
  boolean split=s.state.optBoolean("split");
  tabs(body,new String[]{"לוח רציף","לפי פרקים"},split?1:0,i->prefChange("split",i==1));
  LinearLayout options=row();options.addView(tool("target","לעמוד הנוכחי",blue,this::centerPage));
  weight(options,button(boardFilter==0?"סינון עמודים":filters[boardFilter],false,this::filterBoard));
  options.addView(tool("list","השלמת חוסרים",blue,()->go(GAPS)));full(body,options);gap(body,spacing);
  int cols=Math.max(3,Math.min(12,(width-20)/(scale>0?74:60))),used=0,section=0;
  LinearLayout grid=null;
  for(int i=0;i<s.size(b);i++){
   if(!matches(i,boardFilter))continue;
   int page=i;JSONArray chapters=s.page(b,i).optJSONArray(2);int current=chapters.optInt(chapters.length()-1);
   if(split&&current!=section){
    section=current;section(chapterName(i));used=0;
   }
   if(used==0){
    grid=row();full(body,grid);gap(body,6);
    for(int j=0;j<cols;j++){weight(grid,new View(this));if(j+1<cols)gap(grid,5);}
   }
   JSONObject r=s.data(b,i);
   int level=Math.min(4,s.reviews(b,i,r));
   int color=colors[level];
   boolean today=currentPlan.mask(b,i)>0;
   LinearLayout cell=box();GradientDrawable g=surface(fills[level],r.optBoolean("r")?green:level>0?color:line,13);
   if(i==p||today)g.setStroke(dp(2),i==p?blue:gold);cell.setBackgroundDrawable(g);
   pad(cell,2,3);
   String markers=(r.optString("note","").isEmpty()?"":"•")+(r.optBoolean("saved")?" ★":"")+(today?" היום":"");
   if(level==0&&(r.optBoolean("g")||s.halves(r)>0))markers+=" ג";
   full(cell,center(markers,11,today?gold:purple));
   full(cell,center(shortPage(i),16,color));
   bar(cell,s.checked(r),s.count(b,i),0,s.count(b,i)==s.checked(r)?0xffe5ac39:blue);
   cell.setContentDescription(label(s.ref(b,i))+" "+status(i)+markers);
   action(cell,()->jump(page));hold(cell,()->quickPage(page));
   int index=(cols-1-used)*2;grid.removeViewAt(index);
   grid.addView(cell,index,new LinearLayout.LayoutParams(0,WRAP,1));
   boardCells.add(cell);if(i==p)boardCursor=cell;
   used=(used+1)%cols;
  }
  if(grid==null)full(body,button("אין עמודים מתאימים  ·  הצגת הכול",false,()->{boardFilter=0;show(BOARD,0);}));
 }
 void quickPage(int page){
  Dialog d=sheet(s.name(b)+"  ·  "+label(s.ref(b,page)));LinearLayout l=sheetContent;
  JSONObject r=s.data(b,page);
  for(String key:new String[]{"g","r"}){
   item(l,r.optBoolean(key)?"tick":"book",key.equals("g")?"גמרא":"רש״י",r.optBoolean(key)?"נלמד":"לסימון",()->{
    d.dismiss();update(page,key,!r.optBoolean(key));quickPage(page);
   });
  }
  item(l,"file","תוספות",s.checked(r)+" מתוך "+s.count(b,page),()->{d.dismiss();editTos(page);});
  item(l,"note","הערות",r.optString("note",""),()->{d.dismiss();noteAt(page);});
  item(l,"repeat","הוספת חזרה","",()->{d.dismiss();reviewAt(page,1);});
  item(l,"mark",r.optBoolean("saved")?"הסרה מהשמורים":"שמירת העמוד","",()->{d.dismiss();update(page,"saved",!r.optBoolean("saved"));});
  full(l,button("פתיחה במסך הלימוד",true,()->{d.dismiss();jump(page);}));d.show();
 }
 void chapters(){
  head(s.name(b),"פרקים  ·  "+orders[Arrays.asList(eng).indexOf(s.book(b).optString(2))]);
  LinearLayout summary=panel(),summaryRow=row();int learned=0,tos=0,finished=0;
  for(int i=0;i<s.size(b);i++){learned+=s.checked(s.data(b,i));tos+=s.count(b,i);}
  int pages=s.total(b);summaryRow.addView(new Gauge(pages,s.size(b),0,blue,true),dp(tiny?57:76),dp(tiny?57:76));
  gap(summaryRow,9);LinearLayout info=lines("התקדמות במסכת",pages+" עמודים  ·  "+learned+" מתוך "+tos+" תוספות");weight(summaryRow,info);full(summary,summaryRow);
  JSONArray names=s.book(b).optJSONArray(4);
  for(int i=0;i<names.length();i++){
   int c=i+1,n=0,v=0,g=0,r=0,checked=0,total=0,first=-1,last=0;
   for(int k=0;k<s.size(b);k++)if(in(k,c)){
    if(first==-1)first=k;last=k;n++;JSONObject data=s.data(b,k);
    if(s.done(b,k,data))v++;if(data.optBoolean("g"))g++;if(data.optBoolean("r"))r++;
    checked+=s.checked(data);total+=s.count(b,k);
   }
   if(n==0)continue;
   if(n==v)finished++;
   int color=n==v?green:blue;
   LinearLayout l=panel(),top=box(),name=row();
   name.addView(icon(expanded==c?"up":"down",color,17));gap(name,5);
   name.addView(labelView(Math.round(100f*v/n)+"%",15,color));
   weight(name,serif(heb(c)+"  ·  "+names.optString(i),18,ink));full(top,name);
   full(top,detail(shortPage(first)+" – "+shortPage(last)+"    ·    "+v+" מתוך "+n+" עמודים"));
   gap(top,5);bar(top,v,n,0,color);gap(top,5);
   full(top,labelView("גמרא "+g+"/"+n+"    רש״י "+r+"/"+n+"    תוספות "+checked+"/"+total,13,muted));
   String key="finished-"+s.id(b)+"-"+c;
   if(n==v&&s.state.has(key))full(top,labelView("הושלם  ·  "+jewish(s.state.optLong(key)),13,green));
   action(top,()->{expanded=expanded==c?-1:c;chapterFilter=0;refresh();});full(l,top);
   if(expanded!=c)continue;
   gap(l,spacing);tabs(l,new String[]{"הכול","חסרים","הערות","תוספות"},chapterFilter,j->{chapterFilter=j;refresh();});
   for(int j=first;j<=last;j++){
    int page=j;JSONObject data=s.data(b,j);
    if(chapterFilter==1&&s.done(b,j,data)||chapterFilter==2&&!matches(j,4)||chapterFilter==3&&!matches(j,3))continue;
    divider(l);LinearLayout lineRow=row();
    lineRow.addView(tool("left","ללימוד "+shortPage(j),blue,()->jump(page)));
    weight(lineRow,button("תוס׳ "+s.checked(data)+"/"+s.count(b,j),false,()->editTos(page)));
    for(String key2:new String[]{"r","g"}){
     boolean on=data.optBoolean(key2);
     TextView toggle=center((on?"✓ ":"○ ")+(key2.equals("g")?"גמרא":"רש״י"),13,on?green:muted);
     toggle.setMinimumHeight(dp(47));action(toggle,()->update(page,key2,!on));weight(lineRow,toggle);
    }
    TextView label=serif(shortPage(j),16,ink);action(label,()->jump(page));lineRow.addView(label);
    full(l,lineRow);
   }
  }
  full(info,labelView(finished+" מתוך "+names.length()+" פרקים הושלמו",13,green));
 }
 void gaps(){
  head("השלמת חוסרים",s.name(b));
  tabs(body,new String[]{"הכול","גמרא","רש״י","תוספות","חזרה"},gapType,i->{gapType=i;refresh();});
  ArrayList<Integer> found=new ArrayList<>();
  for(int i=0;i<s.size(b);i++){
   JSONObject r=s.data(b,i);
   if(gapType==0&&!s.done(b,i,r)||gapType==1&&!r.optBoolean("g")||gapType==2&&!r.optBoolean("r")||gapType==3&&matches(i,3)||gapType==4&&matches(i,5))found.add(i);
  }
  if(found.isEmpty()){section("אין חוסרים בסינון הזה");return;}
  full(body,button("לחוסר הראשון  ·  "+found.size()+" עמודים",true,()->jump(found.get(0))));gap(body,spacing);
  LinearLayout l=panel();
  for(int i:found)item(l,"book","דף "+label(s.ref(b,i)),gapType==4?"נלמד פעם אחת":gapType==0?hint(i):"להשלמה",()->jump(i));
 }
 void searchScreen(){
  head("חיפוש בדיבורים המתחילים","25,255 דיבורים  ·  37 מסכתות");
  full(body,button(term.isEmpty()?"הקלדת מילות חיפוש":term,false,()->input("חיפוש בדיבורים",term,false,t->{term=t.trim();searchLimit=24;show(SEARCH,0);})));
  gap(body,spacing);tabs(body,new String[]{"כל המסכתות",s.name(b)+" בלבד"},searchHere?1:0,i->{searchHere=i==1;searchLimit=24;show(SEARCH,0);});
  if(term.isEmpty())return;
  LinearLayout results=panel();full(results,detail("מחפש…"));
  String needle=term;boolean here=searchHere;int current=b,limit=searchLimit;
  new Thread(()->{
   ArrayList<int[]> hits=new ArrayList<>();ArrayList<String> texts=new ArrayList<>();
   try{
    outer:for(int book=0;book<N;book++){
     if(here&&current!=book)continue;
     JSONArray docs=new JSONArray(read(getAssets().open(book+".json")));
     for(int j=0;j<docs.length();j++){
      JSONArray names=docs.getJSONArray(j);
      for(int k=0;k<names.length();k++)if(names.getString(k).contains(needle)){
       hits.add(new int[]{book,j});texts.add(names.getString(k));if(hits.size()>limit)break outer;
      }
     }
    }
   }catch(Exception e){runOnUiThread(()->toast("קריאת המאגר נכשלה"));return;}
   runOnUiThread(()->{
    if(results.getParent()!=body||isFinishing())return;
    results.removeAllViews();
    if(hits.isEmpty())full(results,detail("לא נמצאו דיבורים מתאימים"));
    for(int j=0;j<Math.min(limit,hits.size());j++){
     int[] hit=hits.get(j);item(results,"book",texts.get(j),s.name(hit[0])+" · "+label(s.ref(hit[0],hit[1])),()->{
      activeTrack=-1;routeOpen=false;b=hit[0];jump(hit[1]);
     });
    }
    if(hits.size()>limit)full(results,button("תוצאות נוספות",false,()->{searchLimit+=24;refresh();}));
   });
  }).start();
 }
 void stats(){
  int[] n=new int[7],v=new int[7];int ts=0,tt=0,rev=0;
  for(int i=0;i<N;i++){int j=Arrays.asList(eng).indexOf(s.book(i).optString(2));int m=s.total(i);n[0]+=s.size(i);v[0]+=m;n[j]+=s.size(i);v[j]+=m;
   for(int k=0;k<s.size(i);k++){JSONObject r=s.data(i,k);ts+=s.checked(r);tt+=s.count(i,k);rev+=Math.max(0,s.reviews(i,k,r)-1);}}
  head("סיכום הלימוד",v[0]+" הושלמו  ·  "+(n[0]-v[0])+" נותרו");
  add("תוספות  ·  "+ts+" מתוך "+tt,"חזרות נוספות  ·  "+rev,()->go(LIB));
  for(int i=0;i<7;i++){int k=i;meter(orders[i],v[i]+" מתוך "+n[i]+" עמודים",v[i],n[i],()->{filter=k;query="";go(LIB);});}
 }
 JSONArray routeList(){JSONArray q=s.state.optJSONArray("route");return q==null?new JSONArray():q;}
 int routeIndex(){JSONArray q=routeList();for(int i=0;i<q.length();i++)if(q.optInt(i)==b)return i;return -1;}
 String routeInfo(){JSONArray q=routeList();int n=0,v=0;for(int i=0;i<q.length();i++){int book=q.optInt(i);n+=s.size(book);v+=s.total(book);}return n==0?"בחירת מסכתות וסדר לימוד":q.length()+" מסכתות  ·  "+v+" מתוך "+n+" עמודים";}
 void move(int d){remember();if(p+d>=0&&p+d<s.size(b)){jump(p+d);return;}JSONArray q=routeList();int i=routeIndex();if(routeOpen&&i>=0&&i+d>=0&&i+d<q.length()){b=q.optInt(i+d);jump(d>0?0:s.size(b)-1);}else toast(d>0?"סוף המסכת":"תחילת המסכת");}
 void plan(JSONArray q){clearAnchor(s.state);routeOpen=false;put(s.state,"route",q);save();show(ROUTE,0);}
 void route(){
  JSONArray q=routeList();head("המסלול שלי",routeInfo());
  if(q.length()>0){
   Study.Schedule plan=s.schedule(b,true,today());
   add("היום  ·  "+plan.range(),plan.enabled?"סיום "+date(plan.finish):"פתיחת המסכת הראשונה",()->{
    if(plan.enabled)launchPlan(plan,-1,true);else open(q.optInt(0));
   });
   add("תאריך התחלה",plan.enabled?date(s.state.optLong("day")):"ללא תאריך",()->datePick(true));
   add("קצב יומי למסלול",s.state.optBoolean("perBook")?"לפי הקצב בכל מסכת":paceName(plan.rate),()->pacePicker(b,true,s.state));
   mark("קצב לפי מסכת","לפי ההגדרות בכל מסכת במסלול",s.state.optBoolean("perBook"),()->{
    put(s.state,"perBook",!s.state.optBoolean("perBook"));save();refresh();
   });
  }
  add("הוספת מסכת לסוף המסלול","לפי סדר הבחירה",()->{String[] names=new String[N];for(int i=0;i<N;i++)names[i]=s.name(i);choose("הוספת מסכת",names,k->{for(int j=0;j<q.length();j++)if(q.optInt(j)==k){toast("המסכת כבר במסלול");return;}plan(q.put(k));});});
  add("כל הש״ס","37 מסכתות",()->confirm("להחליף את סדר המסלול בכל הש״ס?",()->{JSONArray all=new JSONArray();for(int i=0;i<N;i++)all.put(i);plan(all);}));
  for(int i=0;i<q.length();i++){int j=i,k=q.optInt(i);add((i+1)+"  ·  "+s.name(k),"פתיחה, שינוי סדר או הסרה",()->choose(s.name(k),new String[]{"פתיחה","העברה לראש","הסרה מהמסלול"},a->{if(a==0){open(k);return;}JSONArray t=new JSONArray();if(a==1)t.put(k);for(int l=0;l<q.length();l++)if(l!=j)t.put(q.optInt(l));plan(t);}));}
 }
 void datePick(boolean route){choose("תאריך התחלה",new String[]{"היום","בחירת תאריך לועזי","בחירת תאריך עברי","ניקוי התאריך"},i->{if(i==1){Calendar c=Calendar.getInstance();new DatePickerDialog(this,(v,y,m,d)->setDate(route,day(y,m,d)),c.get(1),c.get(2),c.get(5)).show();}else if(i==2)hebrewDate(route);else setDate(route,i==0?Long.valueOf(today()):null);});}
 void hebrewDate(boolean route){
  long now=today();int year=5785;while(rosh(year)>now)year--;while(rosh(year+1)<=now)year++;
  final int firstYear=year-20;String[] years=new String[41];for(int i=0;i<years.length;i++)years[i]=heb((firstYear+i)%1000);
  choose("שנת תחילת הלימוד",years,y->{
   ArrayList<Long> starts=new ArrayList<>();ArrayList<String> months=new ArrayList<>();
   for(long d=rosh(firstYear+y);d<rosh(firstYear+y+1);d++){String label=jewish(d);if(label.startsWith("א ב")){starts.add(d);months.add(label.substring(3,label.lastIndexOf(' ')));}}
   choose("חודש",months.toArray(new String[0]),m->{
    long first=starts.get(m),end=m+1<starts.size()?starts.get(m+1):rosh(firstYear+y+1);String[] days=new String[(int)(end-first)];
    for(int i=0;i<days.length;i++)days[i]=heb(i+1);choose("יום בחודש",days,d->setDate(route,first+d));});
  });
 }
 void setDate(boolean route,Long day){
  if(tab==EDIT){
   if(day==null){toast("מסלול יומי מחייב תאריך התחלה");return;}
   clearAnchor(draft);put(draft,"start",day);refresh();return;
  }
  JSONObject options=route?s.state:s.cfg(b);
  clearAnchor(options);put(options,route?"day":"start",day);
  if(!route)put(s.state,s.id(b),options);
  save();refresh();
 }
 boolean useKeypad(){return s.state.optBoolean("keypad",!getPackageManager().hasSystemFeature("android.hardware.touchscreen"));}
 void prefChange(String key,Object value){put(s.state,key,value);save();init();refresh();}
 void settings(){
  head("הגדרות","עמוד יומי  ·  2.2");
  LinearLayout a=panel();
  item(a,"cal","הלימוד היום","ניהול מסלולים מקבילים",()->go(DAILY));
  item(a,"target","יעדי הלימוד",modes[s.mode(b)]+(s.mode(b)==0?"  ·  "+s.pct(b)+"%":""),()->go(GOALS));
  item(a,"moon","תצוגה והתאמה אישית",dark?"מצב לילה":"מצב יום",()->go(DISPLAY));
  section("תכנון  ·  "+s.name(b));
  LinearLayout l=panel();long start=s.cfg(b).optLong("start",today());
  item(l,"cal","תחילת הלימוד",s.cfg(b).has("start")?jewish(start)+"  ·  "+date(start):"ללא תאריך",()->datePick(false));
  item(l,"clock","קצב יומי",paceName(s.cfg(b).optInt("rate",2)),()->pacePicker(b,false,s.cfg(b)));
  item(l,"flag","מסלול בין מסכתות",routeInfo(),()->go(ROUTE));
  LinearLayout m=panel();
  item(m,"info","מדריך פתיחה","היכרות עם המסלולים",()->{step=0;go(GUIDE);});
  item(m,"key","מקשים ועזרה","ניווט, סימון והקלדה",()->go(HELP));
  item(m,"cloud","גיבוי ושחזור","ייצוא, שחזור ואיפוס",()->go(BACKUP));
  item(m,"info","אודות","גרסה ומקורות",()->go(ABOUT));
 }
 void goalChange(String k,int value){
  if(globalGoals)put(s.state,k,value);else s.config(b,k,value);save();refresh();
 }
 void goals(){
  head("יעדי הלימוד","מתי עמוד נחשב שהושלם");
  tabs(body,new String[]{s.name(b),"ברירת מחדל"},globalGoals?1:0,i->{globalGoals=i==1;refresh();});
  int mode=globalGoals?s.state.optInt("mode"):s.mode(b),pct=globalGoals?s.state.optInt("pct",50):s.pct(b);
  LinearLayout l=panel();
  for(int i=0;i<modes.length;i++){
   int j=i;item(l,i==mode?"tick":"book",modes[i],i==mode?"נבחר":"",()->goalChange("mode",j));
  }
  if(mode==0){
   LinearLayout t=panel();full(t,labelView("יעד תוספות בעמוד",17,ink));
   LinearLayout n=row();n.addView(tool("minus","הפחתת אחוז",blue,()->goalChange("pct",Math.max(1,pct-1))));
   TextView value=center(pct+"%",26,blue);action(value,()->input("אחוז בין 1 ל־100",""+pct,true,a->{
    int v=num(a);if(v>=1&&v<=100)goalChange("pct",v);else toast("אחוז לא תקין");
   }));weight(n,value);n.addView(tool("add","הוספת אחוז",blue,()->goalChange("pct",Math.min(100,pct+1))));full(t,n);
   tabs(t,new String[]{"25%","50%","75%","100%"},pct%25==0?pct/25-1:-1,i->goalChange("pct",25*(i+1)));
   full(t,detail("מעגלים כלפי מעלה. בעמוד הנוכחי נדרשים "+((s.count(b,p)*pct+99)/100)+" מתוך "+s.count(b,p)+" דיבורים."));
  }
  if(globalGoals)full(body,detail("חל על כל מסכת ללא יעד אישי."));
  else full(body,button("שימוש בברירת המחדל",false,()->{s.config(b,"mode",null);s.config(b,"pct",null);save();refresh();}));
 }
 void togglePref(LinearLayout l,String name,String key,boolean value){
  item(l,value?"tick":"minus",name,value?"מופעל":"כבוי",()->{if(key.equals("large"))prefChange(key,value?0:3);else prefChange(key,!value);});
 }
 void display(){
  head("תצוגה והתאמה אישית","התצוגה מתעדכנת מיד");
  section("מראה");
  tabs(body,new String[]{"יום","לילה","מערכת"},s.state.optBoolean("autoTheme")?2:dark?1:0,i->{put(s.state,"autoTheme",i==2);prefChange("dark",i==1);});
  LinearLayout l=panel();int size=Math.min(22,Math.max(16,s.state.optInt("titleSize",19)));
  full(l,serif("מתני׳ הכל שוחטין",size,ink));gap(l,8);
  tabs(l,new String[]{"קטן","רגיל","גדול"},(size-16)/3,i->prefChange("titleSize",16+i*3));
  togglePref(l,"הגדלת כיתוב בממשק","large",scale>0);
  section("מרווחים");
  tabs(body,new String[]{"מרווח","רגיל","צפוף"},s.state.optInt("density",1),i->prefChange("density",i));
  LinearLayout options=panel();
  togglePref(options,"הנפשות","animate",animate);
  togglePref(options,"רטט בסיום עמוד","vibrate",s.state.optBoolean("vibrate",true));
  togglePref(options,"הקלדה עברית במקשים","keypad",useKeypad());
  togglePref(options,"שורת קיצורי מקשים","hints",s.state.optBoolean("hints",tiny));
 }
 void backup(){
  head("גיבוי ושחזור","נתוני הלימוד נשמרים במכשיר");
  LinearLayout l=panel();
  item(l,"cloud","שמירת גיבוי JSON",pref.contains("backupDay")?"ייצוא אחרון  ·  "+date(pref.getLong("backupDay",0)):"כל המסכתות, ההערות והמסלולים",()->files(true));
  item(l,"repeat","שחזור מקובץ","לאחר בדיקה ואישור",()->files(false));
  if(pref.contains("previous"))item(l,"repeat","שחזור המצב הקודם","לפני השחזור או האיפוס האחרון",()->load(pref.getString("previous","")));
  section("קובץ HTML עצמאי  ·  "+s.name(b));
  LinearLayout html=panel();
  item(html,"book","מאגר נקי","דיבורים מתחילים בלבד",()->exportHtml(false));
  item(html,"file","עותק מלא","כולל סימונים והערות",()->exportHtml(true));
  item(panel(),"trash","איפוס נתונים","בחירת היקף האיפוס",()->choose("מה לאפס?",new String[]{"סימוני העמוד הנוכחי","סימוני מסכת "+s.name(b),"כל הנתונים וההגדרות"},i->{
   String scope=i==0?label(s.ref(b,p)):i==1?s.name(b):"כל הנתונים כולל הערות ומסלולים";
   confirm("לאפס את "+scope+"? יישמר עותק מקומי של המצב הקודם.",()->{
    if(!pref.edit().putString("previous",s.state.toString()).commit()){toast("שמירה נכשלה");return;}
    if(i==2){s.state=new JSONObject();put(s.state,"schema","amud-1-v4");activeTrack=-1;routeOpen=false;b=p=filter=0;query="";favoritesOnly=false;init();}
    else for(int j=0;j<s.size(b);j++)if(i==1||j==p){
     JSONObject data=s.data(b,j);for(String k:new String[]{"g","r","t","halves","v","learned"})data.remove(k);
     s.config(b,s.ref(b,j),data.length()==0?null:data);
    }
    save();show(i==2?LIB:BACKUP,0);
   });
  }));
 }
 void about(){
  head("אודות","גרסה 2.2");
  hero("עמוד יומי","לימוד הש״ס","37 מסכתות  ·  מאגר 4",()->go(LIB));
  LinearLayout l=panel();
  item(l,"lib","תלמוד בבלי ותוספות","מקור הנתונים בספריא. מוצגים דיבורים מתחילים, חלקם מקוצרים. סימוני גמרא ורש״י מיועדים למעקב אישי.",null);
  item(l,"clock","לוח הלימוד","היום מתחלף בחצות לפי שעון המכשיר. סימוני עמוד משותפים למסלולים חופפים.",null);
  item(l,"info","Noto Serif Hebrew","SIL Open Font License 1.1",()->{try{choose("רישיון הגופן",new String[]{read(getAssets().open("font-license.txt"))},i->{});}catch(Exception e){toast("לא ניתן להציג את הרישיון");}});
 }
 void picker(){
  choose("בחירת דף  ·  "+s.name(b),new String[]{"לפי אותיות","לפי מספר","לפי פרק","לוח העמודים","לעמוד של היום"},i->{
   if(i==4){if(currentPlan.enabled)launchPlan(currentPlan,activeTrack,routeOpen);else go(DAILY);return;}
   if(i==1){numericPicker();return;}if(i==2){go(CHAPS);return;}if(i==3){go(BOARD);return;}
   ArrayList<String> names=new ArrayList<>();ArrayList<Integer> pages=new ArrayList<>();
   for(int j=0;j<s.size(b);j++){
    String a=shortPage(j);a=a.substring(0,a.length()-1);
    if(names.isEmpty()||!names.get(names.size()-1).equals(a)){names.add(a);pages.add(j);}
   }
   choose("דף",names.toArray(new String[0]),j->{
    int a=pages.get(j),z=j+1<pages.size()?pages.get(j+1):s.size(b);
    if(z-a==1)jump(a);else choose("דף "+names.get(j),new String[]{"עמוד א","עמוד ב"},v->jump(a+v));
   });
  });
 }
 void help(){
  head("מקשים ועזרה","בחירת שורה בחיצים ואישור במקש המרכזי");
  String[] lines={"ארבעת החיצים  ·  מעבר בין פקדים","מקש מרכזי  ·  בחירה וסימון","לחיצה ארוכה  ·  פעולות נוספות","בלוח  ·  ארבעת החיצים לניווט בין העמודים","6  ·  עמוד קודם","4  ·  עמוד הבא","1  ·  גמרא     2  ·  רש״י","3  ·  סימון המחצית הראשונה או ניקוי","7  ·  הוספת חזרה     8  ·  הפחתה","9  ·  לוח     0 או 5 בלימוד  ·  בחירת דף","כוכבית  ·  ספרייה     סולמית  ·  תפריט","בלוח ובספרייה  ·  4 ו־6 לדפדוף","בספרייה  ·  0 לחיפוש","חזרה  ·  מסך קודם"};
  for(String a:lines)add(a,"",()->go(LEARN));
  add("הקלדה במקשים","בהגדרות אפשר להפעיל מקלדת עברית. לדוגמה, להקלדת ב לוחצים 1 ואז 2. מקש האישור שומר את הטקסט.",()->go(SET));
  add("מקורות","ספריא • תלמוד בבלי ותוספות, קטלוג גרסה 4. מוצגים דיבורים מתחילים בלבד, חלקם מקוצרים. סימון רש״י הוא מעקב אישי. התאריך מתחלף בחצות.",()->go(LEARN));
 }
 interface Answer{void hit(String t);}
 void keypad(String h,String initial,Answer result){
  LinearLayout panel=box();panel.setPadding(dp(8),0,dp(8),0);
  TextView content=text(16,ink,true),guide=text(tiny?12:15,muted,false);
  content.setMaxLines(tiny?2:5);content.setEllipsize(TextUtils.TruncateAt.START);panel.addView(content);panel.addView(guide);
  StringBuilder value=new StringBuilder(initial);
  String[] groups={"","אבג","דהו","זחט","יכל","מנס","עפצ","קרשת","ךםןףץ",".,?!׳״־"};
  String home="1 אבג   2 דהו   3 זחט\n4 יכל   5 מנס   6 עפצ\n7 קרשת   8 סופיות   9 פיסוק\n0 רווח   * מחיקה   # ספרות";
  int[] mode={0};
  Runnable draw=()->{content.setText("\u200f"+value.toString()+"▏");String line=home;
   if(mode[0]>0){line="";String letters=groups[mode[0]];for(int j=0;j<letters.length();j++)line+=(j+1)+" "+letters.charAt(j)+"    ";line+="\n* חזרה";}
   if(mode[0]<0)line="הקשת ספרות  ·  # חזרה";guide.setText("\u200f"+line);};
  draw.run();
  AlertDialog a=new AlertDialog.Builder(this).setTitle(h).setView(panel).setPositiveButton("שמירה",(d,i)->result.hit(value.toString())).setNegativeButton("ביטול",null).create();
  a.setOnKeyListener((dialog,k,e)->{
   if(k>=144&&k<=153)k=k-144+7;
   if(k!=23&&k!=66&&k!=160&&(k<7||k>18)&&k!=67)return false;
   if(e.getAction()!=0||e.getRepeatCount()>0)return true;
   int d=k-7;
   if(k==23||k==66||k==160){a.dismiss();result.hit(value.toString());return true;}
   if(k==18)mode[0]=mode[0]<0?0:-1;
   else if(k==17||k==67){if(mode[0]>0)mode[0]=0;else if(value.length()>0)value.delete(value.offsetByCodePoints(value.length(),-1),value.length());}
   else if(mode[0]<0)value.append(d);
   else if(mode[0]>0){String letters=groups[mode[0]];if(d>0&&d<=letters.length()){value.append(letters.charAt(d-1));mode[0]=0;}}
   else if(d==0)value.append(' ');else mode[0]=d;
   draw.run();return true;
  });a.show();
 }
 void input(String h,String value,boolean number,Answer f){
  if(!number&&s.state.optBoolean("keypad",!getPackageManager().hasSystemFeature("android.hardware.touchscreen"))){keypad(h,value,f);return;}
  EditText e=new EditText(this);e.setGravity(Gravity.RIGHT);e.setInputType(number?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);e.setText(value);e.setSelectAllOnFocus(number);e.setSelection(value.length());
  AlertDialog a=new AlertDialog.Builder(this).setTitle(h).setView(e).setNegativeButton("ביטול",null).setPositiveButton("אישור",(d,i)->f.hit(e.getText().toString())).create();
  e.setOnKeyListener((v,k,ev)->{if(k==23||k==66&&number){if(ev.getAction()==1){a.dismiss();f.hit(e.getText().toString());}return true;}return false;});a.show();e.requestFocus();
 }
 int num(String t){try{return Integer.parseInt(t.trim());}catch(Exception e){return -1;}}
 void numericPicker(){input("מספר דף  ·  "+s.name(b),"",true,t->{int d=num(t),a=s.find(b,d+"a"),z=s.find(b,d+"b");if(a<0&&z<0)toast("הדף אינו במסכת");else if(a<0||z<0)jump(Math.max(a,z));else choose("דף "+heb(d),new String[]{"עמוד א","עמוד ב"},i->jump(i==0?a:z));});}
 void exportHtml(boolean withProgress){
  int request=withProgress?13:12;
  if(Build.VERSION.SDK_INT>=19){
   Intent intent=new Intent("android.intent.action.CREATE_DOCUMENT").addCategory(Intent.CATEGORY_OPENABLE).setType("text/html");
   intent.putExtra(Intent.EXTRA_TITLE,s.name(b)+".html");
   try{startActivityForResult(intent,request);return;}catch(ActivityNotFoundException ignored){}
  }
  try{File dir=Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);dir.mkdirs();
   File target=new File(dir,s.name(b)+"-"+System.currentTimeMillis()+".html");writeHtml(new FileOutputStream(target),withProgress);toast("נשמר בהורדות");}
  catch(Exception e){toast("שמירת הקובץ נכשלה");}
 }
 void writeHtml(OutputStream out,boolean withProgress)throws Exception{
  try{
   JSONArray items=new JSONArray(read(getAssets().open(b+".json"))),pages=new JSONArray();JSONObject records=new JSONObject(),model=new JSONObject();
   for(int i=0;i<s.size(b);i++){String ref=s.ref(b,i);pages.put(new JSONArray().put(label(ref)).put(ref).put(items.getJSONArray(i)));
    if(withProgress&&s.cfg(b).has(ref))records.put(ref,s.data(b,i));}
   model.put("name",s.name(b)).put("pages",pages).put("page",withProgress?p:0).put("records",records);
   String template=read(getAssets().open("standalone.html"));
   out.write(template.replace("AMUD_PAYLOAD",model.toString().replace("<","\\u003c")).getBytes("UTF-8"));
  }finally{out.close();}
 }
 void files(boolean output){
  if(Build.VERSION.SDK_INT>=19){
   try{Intent i=new Intent(output?"android.intent.action.CREATE_DOCUMENT":"android.intent.action.OPEN_DOCUMENT").addCategory(Intent.CATEGORY_OPENABLE).setType(output?"application/json":"*/*");if(output)i.putExtra(Intent.EXTRA_TITLE,"Amud-"+System.currentTimeMillis()+".json");startActivityForResult(i,output?10:11);return;}catch(Exception e){toast("בורר המסמכים אינו זמין");}
  }
  if(!output){try{startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),11);return;}catch(Exception ignored){}}
  File dir=Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
  if(output){try{dir.mkdirs();File f=new File(dir,"Amud-"+System.currentTimeMillis()+".json");write(new FileOutputStream(f));toast("נשמר בהורדות  "+f.getName());}catch(Exception e){toast("לא ניתן לשמור בהורדות");}}
  else{String[] names=dir.list((f,n)->n.endsWith(".json"));if(names==null||names.length==0){toast("לא נמצאו גיבויים בהורדות");return;}choose("הורדות",names,i->{try{load(read(new FileInputStream(new File(dir,names[i]))));}catch(Exception e){toast("קריאת הקובץ נכשלה");}});}
 }
 void write(OutputStream o)throws Exception{try{o.write(s.state.toString().getBytes("UTF-8"));}finally{o.close();}pref.edit().putLong("backupDay",today()).apply();}
 protected void onActivityResult(int req,int result,Intent i){super.onActivityResult(req,result,i);if(result!=RESULT_OK||i==null||i.getData()==null)return;
  try{if(req==10){write(getContentResolver().openOutputStream(i.getData(),"wt"));toast("הגיבוי נשמר");}else if(req==12||req==13){writeHtml(getContentResolver().openOutputStream(i.getData(),"wt"),req==13);toast("קובץ המסכת נשמר");}else if(req==11)load(read(getContentResolver().openInputStream(i.getData())));}catch(Exception e){toast("פעולת הקובץ נכשלה");}
 }
 void load(String json){try{
  JSONObject result=new JSONObject(json);
  s.validate(result);
  result.remove("legacy.chullin");
  if(result.optInt("book")==37)put(result,"book",29);
  confirm("להחליף את נתוני הלימוד בגיבוי?",()->{
   if(!pref.edit().putString("previous",s.state.toString()).putString("db",result.toString()).commit()){toast("שמירה נכשלה");return;}
   activeTrack=-1;routeOpen=false;s.state=result;DailyWidget.sync(this,s,-1);b=Math.min(N-1,Math.max(0,result.optInt("book",0)));p=s.loc(b);init();jump(p);
  });
 }catch(Exception e){toast("גיבוי לא מתאים. הנתונים נשארו ללא שינוי");}}
 public void onBackPressed(){
  if(tab==EDIT){confirm("לצאת ללא שמירה?",()->{draft=null;show(DAILY,0);});return;}
  if(tab==GUIDE){if(step>0){step--;show(GUIDE,0);}else enter(false);return;}
  if(tab==DAILY){finish();return;}
  if(tab==LIB){
   if(filter>0||favoritesOnly||!query.isEmpty()){query="";filter=0;favoritesOnly=false;show(LIB,0);}
   else go(DAILY);return;
  }
  switch(tab){
   case ABOUT:case DISPLAY:case BACKUP:case GOALS:case HELP:show(SET,positions[SET]);break;
   case SET:show(menuFrom,positions[menuFrom]);break;
   case ORDERS:go(LIB);break;
   case CHAPS:if(expanded!=-1){expanded=-1;refresh();break;}go(LEARN);break;
   case LEARN:case ROUTE:case STATS:go(DAILY);break;
   default:go(LEARN);
  }
 }
 void menu(){
  if(tab==EDIT){onBackPressed();return;}
  Dialog d=sheet("פעולות מהירות");LinearLayout l=sheetContent;
  String[] names={"הלימוד היום","לימוד ממוקד","לוח מתכלל","פרקים","חיפוש בתוספות","השלמת חוסרים","ספריית מסכתות","סיכום הלימוד","המסלול שלי","הגדרות","מקשים ועזרה"};
  String[] glyphs={"cal","expand","grid","list","search","target","lib","chart","flag","gear","key"};
  int[] screens={DAILY,FOCUS,BOARD,CHAPS,SEARCH,GAPS,LIB,STATS,ROUTE,SET,HELP};
  if(tab==LEARN||tab==FOCUS){
   boolean saved=s.data(b,p).optBoolean("saved");
   item(l,"mark",saved?"הסרת סימנייה":"שמירת סימנייה",label(s.ref(b,p)),()->{d.dismiss();change("saved",!saved);});
  }
  for(int i=0;i<screens.length;i++){
   int dest=screens[i];item(l,glyphs[i],names[i],"",()->{d.dismiss();go(dest);});
  }
  d.show();
 }
 public boolean dispatchKeyEvent(KeyEvent e){
  int k=e.getKeyCode();
  if(s==null||scroll==null)return super.dispatchKeyEvent(e);
  if(k>=144&&k<=153)k=k-144+7;
  if(k>=19&&k<=22){
   if(tab==BOARD&&e.getAction()==0&&!boardCells.isEmpty()){
    View current=getCurrentFocus();
    if(keyBoard||current==null||(root.isInTouchMode()&&!boardCells.contains(current))){
     View first=boardCursor==null?boardCells.get(0):boardCursor;
     keyBoard=false;first.setFocusableInTouchMode(true);first.requestFocus();current=first;
    }
    if(boardCells.contains(current)){
     // KeyEvent codes and View focus directions are separate Android constants.
     int direction=k==KeyEvent.KEYCODE_DPAD_UP?View.FOCUS_UP:k==KeyEvent.KEYCODE_DPAD_DOWN?View.FOCUS_DOWN:
      k==KeyEvent.KEYCODE_DPAD_LEFT?View.FOCUS_LEFT:View.FOCUS_RIGHT;
     View next=current.focusSearch(direction);
     if(next!=null&&boardCells.contains(next)){next.setFocusableInTouchMode(true);next.requestFocus();return true;}
    }
   }
   return super.dispatchKeyEvent(e);
  }
  if(k==160||k==66||k==23){
   View target=getCurrentFocus();
   if(keyBoard&&tab==BOARD&&boardCursor!=null){
    keyBoard=false;target=boardCursor;target.setFocusableInTouchMode(true);target.requestFocus();
   }
   if(target!=null&&target.isClickable()){
    if(e.getAction()==0){
     if(e.getRepeatCount()==0)longPress=false;
     if(e.getRepeatCount()>0&&!longPress&&target.isLongClickable())longPress=target.performLongClick();
    }else if(!longPress&&!e.isCanceled())target.performClick();
    return true;
   }
  }
  if(k==2||k==67){if(e.getAction()==0&&e.getRepeatCount()==0)onBackPressed();return true;}
  if(tab==EDIT||tab==GUIDE)return super.dispatchKeyEvent(e);
  if(!(k>=7&&k<=18||k==82||k==1||k==84||k==92||k==93))return super.dispatchKeyEvent(e);
  if(e.getAction()!=0||e.getRepeatCount()>0)return true;
  boolean studying=tab==LEARN||tab==FOCUS;
  if(k==18||k==82||k==1)menu();
  else if(k==17)go(LIB);
  else if(k==7||k==84||k==12&&studying){if(tab==LIB)search();else picker();}
  else if(k==12){View v=getCurrentFocus();if(v!=null)v.performClick();}
  else if(k==11||k==13||k==92||k==93){
   boolean next=k==11||k==93;
   if(studying)move(next?1:-1);else scroll.pageScroll(next?View.FOCUS_DOWN:View.FOCUS_UP);
  }else if(studying)switch(k-7){
   case 1:flip("g");break;
   case 2:flip("r");break;
   case 3:int n=s.count(b,p);String preset=bits(n,(n+1)/2);change("t",preset.equals(s.data(b,p).optString("t"))?bits(n,0):preset);break;
   case 7:review(1);break;
   case 8:review(-1);break;
   case 9:go(BOARD);keyBoard=true;break;
  }
  return true;
 }
 boolean longPress,keyBoard;
 float startX,startY;
 public boolean dispatchTouchEvent(MotionEvent event){
  keyBoard=false;
  if(event.getAction()==MotionEvent.ACTION_DOWN){startX=event.getX();startY=event.getY();}
  if(event.getAction()==MotionEvent.ACTION_UP&&(tab==LEARN||tab==FOCUS||tab==GUIDE)){
   float dx=event.getX()-startX,dy=event.getY()-startY;
   if(Math.abs(dx)>dp(64)&&Math.abs(dx)>Math.abs(dy)*2){
    MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();
    if(tab==GUIDE){step=Math.max(0,Math.min(2,step+(dx>0?1:-1)));show(GUIDE,0);}
    else move(dx>0?1:-1);
    return true;
   }
  }
  return super.dispatchTouchEvent(event);
 }
}
