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

public class Main extends Activity{
 Study s; SharedPreferences pref; int b,p,tab,chapter,loaded=-1,filter,menuFrom,backPos;
 JSONArray titles; String query=""; LinearLayout root; LinearLayout controls;TextView bookBadge; GridView list; TextView title,sub,foot; Rows adapter;
 int bg,ink,muted,card,green,active,gold,scale;boolean tiny;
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
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5);}
 TextView text(int sz,int color,boolean bold){TextView t=new TextView(this);t.setTextSize(sz);t.setTextColor(color);t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 LinearLayout box(){LinearLayout x=new LinearLayout(this);x.setOrientation(LinearLayout.VERTICAL);return x;}
 void toast(String m){Toast.makeText(this,m,Toast.LENGTH_SHORT).show();}
 public void onCreate(Bundle state){
  super.onCreate(state);pref=getSharedPreferences("amud",0);
  try{
   s=new Study(read(getAssets().open("index.json")),new JSONObject(pref.getString("db","{}")));
   s.state.remove("legacy.chullin");if(s.state.optInt("book")==37)put(s.state,"book",29);b=Math.max(0,Math.min(N-1,s.state.optInt("book",0)));p=s.loc(b);init();
   if(state!=null){
    activeTrack=state.getInt("track",-1);routeOpen=state.getBoolean("routeOpen");
    if(state.containsKey("draft")){draft=new JSONObject(state.getString("draft"));editing=state.getInt("editing");}
    chapter=state.getInt("chapter");menuFrom=state.getInt("from");show(state.getInt("tab"),state.getInt("pos"));}
   else if(hasDaily())show(DAILY,0);else if(s.state.has("book"))open(b);else show(LIB,0);
  }catch(Exception e){new AlertDialog.Builder(this).setMessage("טעינת הנתונים נכשלה. הנתונים השמורים לא נמחקו.").setPositiveButton("סגירה",(d,i)->finish()).show();}
 }
 protected void onSaveInstanceState(Bundle x){super.onSaveInstanceState(x);
  x.putInt("track",activeTrack);x.putBoolean("routeOpen",routeOpen);
  if(draft!=null){x.putString("draft",draft.toString());x.putInt("editing",editing);}
  x.putInt("chapter",chapter);x.putInt("from",menuFrom);x.putInt("pos",pos());x.putInt("tab",tab);}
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
 void dailyCard(String title,Study.Schedule plan,int track,boolean route){
  int count=plan.to-plan.from;
  String description=progressLine(plan)+"  ·  סיום "+date(plan.finish);
  String pace=route&&s.state.optBoolean("perBook")?"לפי מסכת":paceName(plan.rate)+" ביום";
  meter(title+"  ·  "+pace,description,plan.progress(),Math.max(1,count),()->launchPlan(plan,track,route));
  Row cardRow=rows.get(rows.size()-1);
  cardRow.accent=true;
  cardRow.extra=()->{
   if(route)go(ROUTE);
   else if(track>=0)editTrack(track);
   else{b=plan.bookAt(plan.from);p=s.loc(b);activeTrack=-1;routeOpen=false;go(SET);}
  };
 }
 void daily(){
  head("הלימוד היום",jewish(today())+"  ·  "+date(today()));
  JSONArray plans=tracks();
  for(int i=0;i<plans.length();i++){
   JSONObject t=plans.optJSONObject(i);
   int book=t.optInt("trackBook");
   String title=t.optString("title","").trim();
   dailyCard(s.name(book)+(title.isEmpty()?"  ·  "+label(s.ref(book,t.optInt("first")/2)):"  ·  "+title),
     s.new Schedule(book,false,today(),t),i,false);
  }
  for(int i=0;i<N;i++)if(s.cfg(i).has("start"))dailyCard(s.name(i),s.schedule(i,false,today()),-1,false);
  if(routeList().length()>0&&s.state.has("day"))dailyCard("מסלול רציף",s.schedule(b,true,today()),-1,true);
  add("＋  הוספת מסלול","מסכת שלמה או טווח עמודים",()->editTrack(-1));
  if(plans.length()>0)add("עריכת מסלולים","שינוי קצב, תאריכים ויעדים",()->{
   String[] names=new String[plans.length()];
   for(int i=0;i<names.length;i++){
    JSONObject t=plans.optJSONObject(i);int book=t.optInt("trackBook");
    names[i]=s.name(book)+"  ·  "+t.optString("title","")+"  ·  "+label(s.ref(book,t.optInt("first")/2));
   }
   choose("בחירת מסלול",names,this::editTrack);
  });
  add("מסלול רציף בין מסכתות",routeInfo(),()->go(ROUTE));
  add("ספריית המסכתות","פתיחה חופשית של כל מסכת",()->go(LIB));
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
  show(DAILY,editing<0?next.length()-1:editing);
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
  if(s!=null&&list!=null&&shownDay!=today()&&tab!=EDIT)refresh();
 }
 void init(){
  tiny=getResources().getDisplayMetrics().heightPixels<dp(420)||getResources().getDisplayMetrics().widthPixels<dp(300);
  boolean dark=s.state.optBoolean("dark");scale=s.state.optInt("large",0)==3?3:0;
  setTheme(dark?android.R.style.Theme_Holo_NoActionBar:android.R.style.Theme_Holo_Light_NoActionBar);
  bg=dark?0xff0f172a:0xfff8fafc;ink=dark?0xfff8fafc:0xff0f172a;muted=dark?0xffcbd5e1:0xff475569;card=dark?0xff1e293b:0xffffffff;
  green=dark?0xff96e4cb:0xff136857;active=0xff245ad4;gold=0xffbae6fd;
  root=box();root.setBackgroundColor(bg);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setBackgroundColor(card);root.addView(header,-1,-2);
  header.addView(headerAction("⚙","הגדרות",SET));
  header.addView(headerAction("☰","ספריית מסכתות",LIB));

  LinearLayout top=box();top.setPadding(dp(8),dp(tiny?4:10),dp(12),dp(tiny?4:10));header.addView(top,new LinearLayout.LayoutParams(0,-2,1));
  title=text(tiny?16:22,ink,true);sub=text(tiny?11:14,muted,false);top.addView(title);top.addView(sub);
  bookBadge=text(tiny?15:20,-1,true);bookBadge.setGravity(Gravity.CENTER);bookBadge.setContentDescription("הלימוד היום והמסלולים");bookBadge.setOnClickListener(v->go(DAILY));bookBadge.setBackgroundDrawable(surface(active,active,12));LinearLayout.LayoutParams badgeSize=new LinearLayout.LayoutParams(dp(tiny?28:38),dp(tiny?28:38));badgeSize.setMargins(0,0,dp(8),0);header.addView(bookBadge,badgeSize);focusable(bookBadge);
  if(Build.VERSION.SDK_INT>=17)header.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  controls=box();controls.setPadding(dp(6),dp(4),dp(6),dp(3));root.addView(controls,-1,-2);
  list=new GridView(this);list.setNumColumns(1);list.setCacheColorHint(0);list.setHorizontalSpacing(dp(5));list.setVerticalSpacing(dp(tiny?3:7));if(Build.VERSION.SDK_INT>=17)list.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  list.setPadding(dp(tiny?4:10),dp(6),dp(tiny?4:10),dp(6));list.setSelector(new ColorDrawable(0));list.setVerticalScrollBarEnabled(true);
  adapter=new Rows();list.setAdapter(adapter);
  list.setOnFocusChangeListener((v,focused)->paint());
  list.setOnItemLongClickListener((parent,v,i,id)->{
   Runnable extra=rows.get(i).extra;
   if(extra!=null)extra.run();else if(tab==LEARN)quick();else return false;
   return true;
  });
  list.setOnItemClickListener((v,w,i,l)->run(i));
  list.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){paint();}public void onNothingSelected(AdapterView<?> a){paint();}});
  list.setOnScrollListener(new AbsListView.OnScrollListener(){public void onScrollStateChanged(AbsListView l,int st){}public void onScroll(AbsListView l,int f,int n,int c){paint();}});
  root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout bar=new LinearLayout(this);bar.setBackgroundColor(card);
  int[] ids={CHAPS,BOARD,LEARN};String[] labels={"פרקים","לוח מתכלל","הלימוד"};
  if(Build.VERSION.SDK_INT>=17)bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);for(int j=0;j<ids.length;j++){int id=ids[j];TextView t=text(tiny?11:14,-1,true);t.setGravity(Gravity.CENTER);t.setText((tiny?"":new String[]{"📑","🗺","📖"}[j]+"\n")+labels[j]);focusable(t);t.setOnClickListener(v->go(id==LEARN&&hasDaily()?DAILY:id));bar.addView(t,new LinearLayout.LayoutParams(0,dp(tiny?31:56),1));}
  root.addView(bar,-1,-2);setContentView(root);
 }
 GradientDrawable surface(int fill,int border,int radius){
  GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));d.setStroke(dp(1),border);return d;
 }
 LinearLayout controlRow(){
  LinearLayout row=new LinearLayout(this);if(Build.VERSION.SDK_INT>=17)row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);controls.addView(row,-1,-2);return row;
 }
 void control(LinearLayout row,String caption,String value,int color,Runnable action){
  LinearLayout tile=box();tile.setGravity(Gravity.CENTER);tile.setPadding(dp(2),dp(tiny?3:7),dp(2),dp(tiny?3:7));
  tile.setBackgroundDrawable(surface(card,s.state.optBoolean("dark")?0xff475569:0xffdbe3ea,14));
  TextView heading=text(tiny?11:13,muted,true);heading.setGravity(Gravity.CENTER);heading.setText(caption);tile.addView(heading);
  TextView number=text(tiny?14:17,color,true);number.setGravity(Gravity.CENTER);number.setText(value);tile.addView(number);
  if(action!=null){focusable(tile);tile.setOnClickListener(v->{
   boolean keyboard=tile.hasFocus()&&!tile.isInTouchMode();
   int rowIndex=controls.indexOfChild(row),column=row.indexOfChild(tile);
   action.run();
   if(keyboard&&rowIndex>=0&&controls.getChildAt(rowIndex) instanceof LinearLayout)
    ((LinearLayout)controls.getChildAt(rowIndex)).getChildAt(column).requestFocus();
  });tile.setContentDescription(caption+" "+value);}
  LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,-1,1);cell.setMargins(dp(3),dp(2),dp(3),dp(2));row.addView(tile,cell);
 }
 TextView headerAction(String label,String name,int screen){
  TextView button=text(tiny?19:24,active,true);button.setText(label);button.setBackgroundDrawable(surface(card,card,10));focusable(button);button.setContentDescription(name);button.setGravity(Gravity.CENTER);button.setOnClickListener(v->go(screen));button.setLayoutParams(new LinearLayout.LayoutParams(dp(tiny?34:48),dp(tiny?36:48)));return button;
 }
 void paint(){if(list==null)return;for(int j=0;j<list.getChildCount();j++){View v=list.getChildAt(j);int idx=list.getFirstVisiblePosition()+j;if(idx>=0&&idx<rows.size()&&v instanceof LinearLayout)style((LinearLayout)v,idx);}}
 void focusable(View v){
  v.setFocusable(true);
  v.setOnFocusChangeListener((target,focused)->{
   if(focused&&!target.isInTouchMode()){
    target.setTag(0x7f010001,target.getBackground());
    GradientDrawable frame=surface(s.state.optBoolean("dark")?0xff20365d:0xffeaf1ff,active,12);
    frame.setStroke(dp(3),s.state.optBoolean("dark")?gold:active);
    target.setBackgroundDrawable(frame);if(target==bookBadge)bookBadge.setTextColor(ink);
   }else if(target.getTag(0x7f010001)!=null){
    target.setBackgroundDrawable((Drawable)target.getTag(0x7f010001));
    target.setTag(0x7f010001,null);if(target==bookBadge)bookBadge.setTextColor(-1);
   }
  });
 }
 void style(LinearLayout l,int i){
  boolean selected=list.hasFocus()&&i==list.getSelectedItemPosition()&&!list.isInTouchMode();
  Row r=rows.get(i);
  boolean dark=s.state.optBoolean("dark");
  int key=(selected?2:0)+(r.mark?1:0)+(r.accent?4:0);
  if(Integer.valueOf(key).equals(l.getTag()))return;
  l.setTag(key);
  int accent=dark?0xff92bcff:active;
  int fill=r.accent?(dark?0xff20365d:0xffedf3ff):card;
  int border=r.mark?green:r.accent?accent:dark?0xff475569:0xffdbe3ea;
  GradientDrawable shape=surface(selected?active:fill,border,tiny?10:18);
  if(selected)shape.setStroke(dp(3),gold);
  l.setBackgroundDrawable(shape);
  ((TextView)l.getChildAt(0)).setTextColor(selected?-1:r.mark?green:r.accent?accent:ink);
  ((TextView)l.getChildAt(1)).setTextColor(selected?gold:muted);
 }
 void selectRow(int i){
  list.requestFocus();
  list.setSelection(Math.max(0,Math.min(rows.size()-1,i)));
 }
 boolean moveFocus(int k){
  if(!list.hasFocus()||list.isInTouchMode())return false;
  int index=pos(),cols=tab==BOARD?(tiny?3:5):1;
  if(k==KeyEvent.KEYCODE_DPAD_DOWN&&index+cols>=rows.size()){
   if(index/cols<(rows.size()-1)/cols)selectRow(rows.size()-1);
   else ((LinearLayout)root.getChildAt(3)).getChildAt(2).requestFocus();
   return true;
  }
  if(k==KeyEvent.KEYCODE_DPAD_UP&&index<cols){
   if(controls.getVisibility()==View.VISIBLE&&tab==LEARN){
    for(int j=controls.getChildCount()-1;j>=0;j--){
     View child=controls.getChildAt(j);
     if(child instanceof LinearLayout&&((LinearLayout)child).getChildAt(1).requestFocus())return true;
    }
   }
   ((LinearLayout)root.getChildAt(0)).getChildAt(0).requestFocus();
   return true;
  }
  if(k!=KeyEvent.KEYCODE_DPAD_LEFT&&k!=KeyEvent.KEYCODE_DPAD_RIGHT)return false;
  boolean left=k==KeyEvent.KEYCODE_DPAD_LEFT;
  if(tab==BOARD){
   boolean rtl=Build.VERSION.SDK_INT>=17;
   int next=index+(left==rtl?1:-1);
   if(next>=0&&next<rows.size()&&next/cols==index/cols)selectRow(next);
   return true;
  }
  if(tab==LEARN){move(left?1:-1);return true;}
  return false;
 }
 class Rows extends BaseAdapter{
  public int getCount(){return rows.size();}public Row getItem(int i){return rows.get(i);}public long getItemId(int i){return i;}
  public View getView(int i,View old,ViewGroup parent){
   LinearLayout l=(LinearLayout)old;
   if(l==null){l=box();l.setGravity(Gravity.CENTER_VERTICAL);l.setMinimumHeight(dp(tiny?38:55));l.addView(text((tiny?15:18)+scale,ink,true));l.addView(text((tiny?12:14)+scale,muted,false));ProgressBar m=new ProgressBar(Main.this,null,android.R.attr.progressBarStyleHorizontal);m.setMax(100);l.addView(m,-1,dp(7));}
   Row r=rows.get(i);TextView t=(TextView)l.getChildAt(0),d=(TextView)l.getChildAt(1);t.setGravity(tab==BOARD?Gravity.CENTER:Gravity.RIGHT|Gravity.CENTER_VERTICAL);t.setText("\u200f"+r.name);d.setGravity(tab==BOARD?Gravity.CENTER:Gravity.RIGHT);d.setText("\u200f"+r.desc);d.setVisibility(r.desc.length()==0?8:0);
   ProgressBar m=(ProgressBar)l.getChildAt(2);m.setVisibility(r.pct<0?8:0);m.setProgress(Math.max(0,r.pct));
   if(Build.VERSION.SDK_INT>=21)m.setProgressTintList(android.content.res.ColorStateList.valueOf(r.mark?green:s.state.optBoolean("dark")?gold:active));
   l.setTag(null);style(l,i);int h=dp(tiny?6:11),side=dp(tab==BOARD?3:12);l.setPadding(side,h,side,h);return l;
  }
 }
 void run(int i){if(i>=0&&i<rows.size())rows.get(i).action.run();}
 void save(){pref.edit().putString("db",s.state.toString()).apply();}
 int pos(){return Math.max(0,list.getSelectedItemPosition()<0?list.getFirstVisiblePosition():list.getSelectedItemPosition());}
 void head(String a,String d){title.setText("\u200f"+a);sub.setText("\u200f"+d);}
 void show(int screen,int at){
  tab=screen;shownDay=today();currentPlan=currentSchedule();
  bookBadge.setText(screen==LIB||screen==DAILY?"ע":s.name(b).substring(0,1));controls.removeAllViews();controls.setVisibility(screen==BOARD||screen==LEARN&&!tiny?View.VISIBLE:View.GONE);list.setNumColumns(screen==BOARD?(tiny?3:5):1);rows.clear();
  switch(screen){case DAILY:daily();break;case EDIT:editor();break;case LIB:library();break;case LEARN:learn();break;case BOARD:board(false);break;case CHAP:board(true);break;case CHAPS:chapters();break;case SET:settings();break;case HELP:help();break;case ROUTE:route();break;case STATS:stats();break;}
  LinearLayout bar=(LinearLayout)root.getChildAt(3);
  for(int i=0;i<3;i++){TextView v=(TextView)bar.getChildAt(i);boolean on=CHAPS-i==(tab==CHAP?CHAPS:tab==DAILY?LEARN:tab);v.setTag(0x7f010001,null);v.setTextColor(on?(s.state.optBoolean("dark")?gold:active):muted);v.setBackgroundDrawable(surface(card,on?active:card,6));}
  adapter.notifyDataSetChanged();list.requestFocus();list.setSelection(Math.min(Math.max(at,0),rows.size()-1));
 }
 void go(int t){if(tab==EDIT&&t!=EDIT){confirm("לצאת בלי לשמור את השינויים במסלול?",()->{draft=null;tab=DAILY;go(t);});return;}if(t==SET&&tab!=SET)menuFrom=tab==HELP?LEARN:tab;if(t==LEARN)locate();show(t,t==BOARD?p:0);}
 void refresh(){show(tab,pos());}
 void locate(){put(s.state,"book",b);s.config(b,"last",p);save();}
 void open(int book){routeOpen=false;activeTrack=-1;b=book;p=Math.max(0,Math.min(s.size(b)-1,s.planned(b)));jump(p);}
 void jump(int page){p=page;locate();show(LEARN,0);}
 void library(){
  head("עמוד יומי  ·  ספרייה","37 מסכתות  ·  "+jewish(today()));
  if(s.state.has("book"))add("המשך  ·  "+s.name(b)+" "+label(s.ref(b,p)),"חזרה לעמוד האחרון",()->jump(p));
  add("חיפוש מסכת"+(query.isEmpty()?"":"  ·  "+query),"לפי שם או מספר  •  מקש 0",this::search);
  add("סדר  ·  "+orders[filter],"בחירת סדר",()->choose("סדר",orders,i->{filter=i;query="";show(LIB,0);}));
  add("הלימוד היום","יצירה וניהול של מסלולים במקביל",()->go(DAILY));add("סיכום הלימוד","התקדמות לפי סדר ומסכת",()->go(STATS));
  int n=0;
  for(int j=0;j<N;j++){int k=j;
   if(filter>0&&!eng[filter].equals(s.book(k).optString(2)))continue;
   if(!s.name(k).contains(query)&&!s.book(k).optString(1).toLowerCase(Locale.US).contains(query.toLowerCase(Locale.US))&&!query.equals(""+(k+1)))continue;
   int v=s.total(k),all=s.size(k);n++;meter((k+1)+"   "+s.name(k),v+" מתוך "+all+" עמודים   ·   "+s.book(k).optJSONArray(4).length()+" פרקים",v,all,()->open(k));}
  if(n==0)add("אין תוצאות","איפוס החיפוש",()->{filter=0;query="";show(LIB,0);});
 }
 void search(){input("שם מסכת או מספר",query,false,t->{query=t.trim();filter=0;show(LIB,0);});}
 String chapterText(int idx){JSONArray a=s.page(b,idx).optJSONArray(2);String out="";for(int i=0;i<a.length();i++){int c=a.optInt(i);out+=(i==0?"":"  ·  ")+s.book(b).optJSONArray(4).optString(c-1);}return out;}
 String status(int i){JSONObject r=s.data(b,i);int n=s.reviews(b,i,r);return n>0?(s.count(b,i)>0&&s.checked(r)==s.count(b,i)?"מהדרין":"הושלם")+" ×"+n:r.optBoolean("g")||r.optBoolean("r")||s.checked(r)>0?"בלימוד":"טרם נלמד";}
 void learn(){
  JSONObject r=s.data(b,p);int total=s.count(b,p),v=s.reviews(b,p,r),done=s.checked(r),need=s.goal(b,p);
  head(s.name(b)+" • עמוד יומי",label(s.ref(b,p))+"  ·  "+chapterText(p));
  if(tiny){mark("גמרא","1",r.optBoolean("g"),()->flip("g"));
  mark("רש״י"+(s.mode(b)==2?"  ·  רשות":""),"2",r.optBoolean("r"),()->flip("r"));}
  else{
   LinearLayout flags=controlRow();
   control(flags,"רש״י",r.optBoolean("r")?"✓ נלמד":"○ לסימון",r.optBoolean("r")?green:ink,()->flip("r"));
   control(flags,"גמרא",r.optBoolean("g")?"✓ נלמדה":"○ לסימון",r.optBoolean("g")?green:ink,()->flip("g"));
   TextView summary=text(16,ink,true);summary.setPadding(dp(10),dp(6),dp(10),0);summary.setText("תוספות בעמוד   "+done+" מתוך "+total+"   •   יעד "+need);controls.addView(summary);
   if(total>0){LinearLayout actions=controlRow();control(actions,"סימון הכול","100%",active,()->change("t",bits(total,total)));
    control(actions,"המחצית הראשונה","50% ("+((total+1)/2)+")",ink,()->change("t",bits(total,(total+1)/2)));}
  }
  if(currentPlan.enabled){
   Study.Schedule plan=currentPlan;
   add("היום  ·  "+progressLine(plan),"סיום צפוי  ·  "+date(plan.finish),()->launchPlan(plan,activeTrack,routeOpen));
   rows.get(rows.size()-1).accent=true;
  }
  int mask=currentPlan.mask(b,p);
  if(mask==1||mask==2||r.has("halves")||currentPlan.rate%2!=0){
   for(int i=1;i<=2;i++){
    int half=i;
    mark((i==1?"מחצית ראשונה":"מחצית שנייה")+(mask==i?"  ·  היום":""),"גמרא",(s.halves(r)&i)!=0,()->change("halves",s.halves(r)^half));
   }
  }
  if(tiny||total==0)add("תוספות  ·  "+done+" מתוך "+total,total==0?"לפי בדיקת המאגר לא זוהתה פתיחה חדשה בדפוס וילנא":(need>0?"יעד "+need+"  ·  ":"רשות  ·  ")+"סימון מהיר",this::quick);
  try{
   if(loaded!=b){titles=new JSONArray(read(getAssets().open(b+".json")));loaded=b;}
   JSONArray a=titles.getJSONArray(p);String bits=r.optString("t","");
   for(int i=0;i<total;i++){int j=i;mark((i+1)+".  "+a.getString(i),"",bits.length()>i&&bits.charAt(i)=='1',()->toggle(j));}
  }catch(Exception e){add("שגיאה בקריאת הכותרות","ניסיון חוזר",this::refresh);}
  add("חזרות  ·  "+Math.max(0,v-1),v==0?"לאחר השלמת העמוד":"הוספה או הפחתה  ·  עד 10",()->choose("חזרות",new String[]{"הוספת חזרה","הפחתת חזרה"},i->review(i==0?1:-1)));
  add("הערות וציונים",r.optString("note","").isEmpty()?"כתיבת הערה":r.optString("note",""),this::note);
  add("פרק  ·  "+chapterText(p),"מעבר לפרקים",()->go(CHAPS));
  add("בחירת דף","0  ·  הקלדת מספר הדף",this::picker);
  add("העמוד הבא  ‹","חץ שמאלה  ·  4",()->move(1));add("העמוד הקודם  ›","חץ ימינה  ·  6",()->move(-1));
  add("ספרייה ותפריט","* ספרייה   # הגדרות",()->go(LIB));
 }
 void change(String k,Object val){JSONObject r=s.data(b,p);boolean was=s.done(b,p,r);put(r,k,val);
  if(k.equals("halves"))put(r,"g",r.optInt("halves")==3);
  if(k.equals("g"))r.remove("halves");
  boolean ok=s.done(b,p,r);
  if(was&&!ok)put(r,"v",0);if(!was&&ok){put(r,"v",1);toast("העמוד הושלם");try{((Vibrator)getSystemService(VIBRATOR_SERVICE)).vibrate(50);}catch(Exception ignored){}}
  s.config(b,s.ref(b,p),r);save();refresh();}
 void flip(String k){change(k,!s.data(b,p).optBoolean(k));}
 void toggle(int j){String bits=s.data(b,p).optString("t","");if(bits.isEmpty())bits=bits(s.count(b,p),0);char[] a=bits.toCharArray();a[j]=a[j]=='1'?'0':'1';change("t",new String(a));}
 void quick(){int n=s.count(b,p);if(n==0){toast("אין דיבורים חדשים בעמוד");return;}
  choose("תוספות",new String[]{"השלמה ליעד","סימון הכול","ניקוי הסימונים"},i->{if(i==2)confirm("לנקות את סימוני התוספות בעמוד?",()->change("t",bits(n,0)));else if(i==1)change("t",bits(n,n));else{
   String t=s.data(b,p).optString("t","");if(t.isEmpty())t=bits(n,0);int missing=(n*s.pct(b)+99)/100-s.checked(s.data(b,p));while(missing-->0)t=t.replaceFirst("0","1");change("t",t);}});}
 void note(){input("הערה  ·  "+label(s.ref(b,p)),s.data(b,p).optString("note",""),false,t->change("note",t));}
 void review(int delta){int v=s.reviews(b,p,s.data(b,p));if(v==0)toast("יש להשלים תחילה את העמוד");else change("v",Math.min(10,Math.max(1,v+delta)));}
 boolean in(int j,int c){JSONArray a=s.page(b,j).optJSONArray(2);for(int i=0;i<a.length();i++)if(a.optInt(i)==c)return true;return false;}
 void board(boolean one){
  head(s.name(b)+"  ·  "+(one?s.book(b).optJSONArray(4).optString(chapter-1):"לוח"),s.total(b)+" מתוך "+s.size(b)+" עמודים הושלמו");
  if(!one){int headings=0,checked=0,reviews=0;
   for(int j=0;j<s.size(b);j++){JSONObject r=s.data(b,j);headings+=s.count(b,j);checked+=s.checked(r);reviews+=Math.max(0,s.reviews(b,j,r)-1);}
   LinearLayout stats=controlRow();control(stats,"חזרות",""+reviews,s.state.optBoolean("dark")?0xffd8b4fe:0xff7e22ce,null);
   control(stats,"תוספות",checked+" / "+headings,s.state.optBoolean("dark")?gold:active,null);control(stats,"עמודים",s.total(b)+" / "+s.size(b),green,null);
  }
  for(int j=0;j<s.size(b);j++){int k=j;if(one&&!in(j,chapter))continue;JSONObject r=s.data(b,k);
   if(!one){
    String ref=s.ref(b,k);String shortName=heb(Integer.parseInt(ref.substring(0,ref.length()-1)))+(ref.endsWith("a")?".":":");
    int reviews=s.reviews(b,k,r);rows.add(new Row(shortName,reviews>0?"✓ "+reviews:(r.optBoolean("g")||r.optBoolean("r")?"בלימוד":""),()->jump(k),reviews>0,s.count(b,k)>0?100*s.checked(r)/s.count(b,k):-1));
    Row cell=rows.get(rows.size()-1);
    cell.accent=currentPlan.mask(b,k)!=0;
    if(cell.accent)cell.desc="היום";
    cell.extra=()->choose(label(s.ref(b,k)),new String[]{"פתיחה","הערה","סימון תוספות"},i->{jump(k);if(i==1)note();if(i==2)quick();});
    continue;
   }
   mark(label(s.ref(b,k))+"  ·  "+status(k)+(r.optString("note","").trim().isEmpty()?"":"  • הערה"),"גמרא "+(r.optBoolean("g")?"✓":"–")+"   רש״י "+(r.optBoolean("r")?"✓":"–")+"   תוס׳ "+s.checked(r)+"/"+s.count(b,k),s.done(b,k,r),()->jump(k));}
 }
 void chapters(){
  JSONArray a=s.book(b).optJSONArray(4);head(s.name(b)+"  ·  פרקים","עמוד משותף נספר פעם אחת במסכת");
  for(int j=0;j<a.length();j++){int c=j+1,n=0,v=0,first=-1,last=0,tos=0,checked=0,g=0,r=0;
   for(int i=0;i<s.size(b);i++)if(in(i,c)){if(first<0)first=i;last=i;n++;JSONObject row=s.data(b,i);tos+=s.count(b,i);checked+=s.checked(row);if(row.optBoolean("g"))g++;if(row.optBoolean("r"))r++;if(s.done(b,i,row))v++;}
   if(n>0)meter(heb(c)+"  ·  "+a.optString(j),label(s.ref(b,first))+" – "+label(s.ref(b,last))+"   ·   "+v+" מתוך "+n+"\nגמרא "+g+"/"+n+"   רש״י "+r+"/"+n+"   תוספות "+checked+"/"+tos,v,n,()->{chapter=c;go(CHAP);});}
 }
 void stats(){
  int[] n=new int[7],v=new int[7];int ts=0,tt=0,rev=0;
  for(int i=0;i<N;i++){int j=Arrays.asList(eng).indexOf(s.book(i).optString(2));int m=s.total(i);n[0]+=s.size(i);v[0]+=m;n[j]+=s.size(i);v[j]+=m;
   for(int k=0;k<s.size(i);k++){JSONObject r=s.data(i,k);ts+=s.checked(r);tt+=s.count(i,k);rev+=s.reviews(i,k,r);}}
  head("סיכום הלימוד",v[0]+" הושלמו  ·  "+(n[0]-v[0])+" נותרו");
  add("תוספות  ·  "+ts+" מתוך "+tt,"סך לימודים וחזרות  ·  "+rev,()->go(LIB));
  for(int i=0;i<7;i++){int k=i;meter(orders[i],v[i]+" מתוך "+n[i]+" עמודים",v[i],n[i],()->{filter=k;query="";go(LIB);});}
 }
 JSONArray routeList(){JSONArray q=s.state.optJSONArray("route");return q==null?new JSONArray():q;}
 int routeIndex(){JSONArray q=routeList();for(int i=0;i<q.length();i++)if(q.optInt(i)==b)return i;return -1;}
 String routeInfo(){JSONArray q=routeList();int n=0,v=0;for(int i=0;i<q.length();i++){int book=q.optInt(i);n+=s.size(book);v+=s.total(book);}return n==0?"בחירת מסכתות וסדר לימוד":q.length()+" מסכתות  ·  "+v+" מתוך "+n+" עמודים";}
 void move(int d){if(p+d>=0&&p+d<s.size(b)){jump(p+d);return;}JSONArray q=routeList();int i=routeIndex();if(i>=0&&i+d>=0&&i+d<q.length()){b=q.optInt(i+d);jump(d>0?0:s.size(b)-1);}else toast(d>0?"סוף המסכת":"תחילת המסכת");}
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
 void settings(){
  head("הגדרות  ·  "+s.name(b),"עמוד יומי  1.3   ·   מאגר 4");
  mark("מצב לילה","",s.state.optBoolean("dark"),()->look("dark",!s.state.optBoolean("dark")));
  add("הלימוד היום","הוספה ועריכה של מסלולים במקביל",()->go(DAILY));
  add("קצב יומי  ·  "+s.name(b),paceName(s.cfg(b).optInt("rate",2))+" ביום",()->pacePicker(b,false,s.cfg(b)));
  add("עזרה ומקשי הטלפון","כל קיצורי הדרך",()->go(HELP));
  add("רכיבי חובה",modes[s.mode(b)],()->choose("רכיבי חובה",modes,i->set("mode",i)));
  add("יעד תוספות  ·  "+s.pct(b)+"%","אחוז לכל עמוד, בעיגול כלפי מעלה",()->choose("יעד תוספות",new String[]{"25%","50%","75%","100%","אחוז אחר"},i->{if(i<4){set("pct",25*(i+1));return;}input("אחוז בין 1 ל־100",""+s.pct(b),true,t->{int x=num(t);if(x<1||x>100)toast("אחוז לא תקין");else set("pct",x);});}));
  add("ברירת מחדל לכל המסכתות","אימוץ היעד והרכיבים של מסכת זו",()->confirm("להחיל על מסכתות ללא הגדרה אישית?",()->{put(s.state,"mode",s.mode(b));put(s.state,"pct",s.pct(b));save();refresh();}));
  add("חזרה לברירת המחדל",s.name(b),()->{s.config(b,"mode",null);s.config(b,"pct",null);save();refresh();});
  long day=s.cfg(b).optLong("start",today());add("תחילת הלימוד במסכת",s.cfg(b).has("start")?date(day)+"  ·  "+jewish(day):"ללא תאריך",()->datePick(false));
  add("המסלול שלי",routeInfo(),()->go(ROUTE));
  mark("הקלדה עברית במקשים","בחירת קבוצת אותיות ומספר האות",s.state.optBoolean("keypad",!getPackageManager().hasSystemFeature("android.hardware.touchscreen")),()->look("keypad",!s.state.optBoolean("keypad",!getPackageManager().hasSystemFeature("android.hardware.touchscreen"))));
  mark("אותיות גדולות","",scale>0,()->look("large",scale==0?3:0));
  add("ייצוא מסכת כ־HTML","עותק עצמאי עם כל הדיבורים המתחילים",()->choose("ייצוא "+s.name(b),new String[]{"מאגר נקי","עם סימונים והערות"},i->exportHtml(i==1)));
  add("שמירת גיבוי","כל המסכתות בקובץ JSON",()->files(true));
  add("שחזור מגיבוי","כל המסכתות מקובץ JSON",()->files(false));
  if(pref.contains("previous"))add("ביטול השחזור האחרון","חזרה למצב השמור לפני השחזור",()->confirm("להחליף את הנתונים בגיבוי הקודם?",()->load(pref.getString("previous",""))));
  add("איפוס "+s.name(b),"מחיקת סימונים, הערות והגדרות של מסכת זו",()->confirm("למחוק את נתוני "+s.name(b)+"?",()->{pref.edit().putString("previous",s.state.toString()).apply();s.state.remove(s.id(b));p=0;save();refresh();}));
 }
 void set(String key,int v){s.config(b,key,v);save();refresh();}
 void look(String key,Object v){int i=pos();put(s.state,key,v);save();init();show(SET,i);}
 void help(){
  head("מקשים ועזרה","בחירת שורה בחיצים ואישור במקש המרכזי");
  String[] lines={"למעלה ולמטה  ·  בחירת שורה","מקש מרכזי  ·  בחירה וסימון","לחיצה ארוכה  ·  פעולות נוספות","בלוח  ·  ארבעת החיצים לניווט בין העמודים","ימינה או 6  ·  עמוד קודם","שמאלה או 4  ·  עמוד הבא","1  ·  גמרא     2  ·  רש״י","3  ·  סימון המחצית הראשונה או ניקוי","7  ·  הוספת חזרה     8  ·  הפחתה","9  ·  לוח     0 או 5 בלימוד  ·  בחירת דף","כוכבית  ·  ספרייה     סולמית  ·  תפריט","בלוח ובספרייה  ·  4 ו־6 לדפדוף","בספרייה  ·  0 לחיפוש","חזרה  ·  מסך קודם"};
  for(String a:lines)add(a,"",()->go(LEARN));
  add("הקלדה במקשים","בהגדרות אפשר להפעיל מקלדת עברית. לדוגמה, להקלדת ב לוחצים 1 ואז 2. מקש האישור שומר את הטקסט.",()->go(SET));
  add("מקורות","ספריא • תלמוד בבלי ותוספות, קטלוג גרסה 4. מוצגים דיבורים מתחילים בלבד, חלקם מקוצרים. סימון רש״י הוא מעקב אישי. התאריך מתחלף בחצות.",()->go(LEARN));
 }
 interface Pick{void hit(int i);}interface Answer{void hit(String t);}
 void choose(String h,String[] a,Pick f){new AlertDialog.Builder(this).setTitle(h).setItems(a,(d,i)->f.hit(i)).setNegativeButton("ביטול",null).show();}
 void confirm(String h,Runnable yes){new AlertDialog.Builder(this).setMessage(h).setNegativeButton("ביטול",null).setPositiveButton("אישור",(d,i)->yes.run()).show();}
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
 void picker(){input("מספר דף  ·  "+s.name(b),"",true,t->{int d=num(t),a=s.find(b,d+"a"),z=s.find(b,d+"b");if(a<0&&z<0)toast("הדף אינו במסכת");else if(a<0||z<0)jump(Math.max(a,z));else choose("דף "+heb(d),new String[]{"עמוד א","עמוד ב"},i->jump(i==0?a:z));});}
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
 void write(OutputStream o)throws Exception{try{o.write(s.state.toString().getBytes("UTF-8"));}finally{o.close();}}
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
   activeTrack=-1;routeOpen=false;s.state=result;b=Math.min(N-1,Math.max(0,result.optInt("book",0)));p=s.loc(b);init();jump(p);
  });
 }catch(Exception e){toast("גיבוי לא מתאים. הנתונים נשארו ללא שינוי");}}
 public void onBackPressed(){
  if(tab==EDIT){confirm("לצאת ללא שמירה?",()->{draft=null;show(DAILY,0);});return;}
  if(tab==DAILY){finish();return;}
  if(tab==LIB){if(filter>0||!query.isEmpty()){query="";filter=0;go(LIB);}else if(hasDaily())go(DAILY);else finish();}
  else if(tab==HELP)show(SET,0);else if(tab==SET)show(menuFrom,menuFrom==BOARD?p:0);else if(tab==CHAP)show(CHAPS,chapter-1);else if(tab==LEARN||tab==ROUTE||tab==STATS)go(hasDaily()?DAILY:LIB);else go(LEARN);
 }
 void menu(){choose("עמוד יומי",new String[]{"הלימוד היום","לימוד","לוח","פרקים","ספרייה","המסלול שלי","הגדרות","עזרת מקשים"},i->{int t=new int[]{DAILY,LEARN,BOARD,CHAPS,LIB,ROUTE,SET,HELP}[i];if(t==HELP)menuFrom=tab==HELP||tab==SET?LEARN:tab;go(t);});}
 public boolean dispatchKeyEvent(KeyEvent e){
  int k=e.getKeyCode();if(k>=KeyEvent.KEYCODE_NUMPAD_0&&k<=KeyEvent.KEYCODE_NUMPAD_9)k=k-KeyEvent.KEYCODE_NUMPAD_0+7;
  if(list!=null&&k>=19&&k<=22){
   if(e.getAction()==KeyEvent.ACTION_DOWN&&moveFocus(k))return true;
   return super.dispatchKeyEvent(e);
  }
  if(tab==EDIT&&(k==7||k==84||k==17||k==18||k==82))return super.dispatchKeyEvent(e);
  boolean digit=k>=7&&k<=16,ok=k==12,menu=k==82||k==18||k==1,back=k==2||k==67;
  if(s==null||list==null||!(digit||ok||menu||back||k==17||k==84||k==92||k==93))return super.dispatchKeyEvent(e);
  if(e.getAction()!=0||e.getRepeatCount()>0&&k!=21&&k!=22)return true;
  if(menu)menu();else if(back)onBackPressed();else if(k==12&&tab==LEARN)picker();else if(ok)run(pos());else if(k==17)go(LIB);
  else if(k==7||k==84){if(tab==LIB)search();else picker();}
  else if(k==11||k==13||k==92||k==93){int d=k==13||k==93?1:-1;if(tab==LEARN)move(k==11?1:k==13?-1:d);else list.setSelection(Math.max(0,Math.min(rows.size()-1,pos()+d*Math.max(1,list.getChildCount()-1))));}
  else if(tab==LEARN){switch(k-7){case 1:flip("g");break;case 2:flip("r");break;case 3:int goal=(s.count(b,p)+1)/2;String preset=bits(s.count(b,p),goal);change("t",preset.equals(s.data(b,p).optString("t"))?bits(s.count(b,p),0):preset);break;case 7:review(1);break;case 8:review(-1);break;case 9:go(BOARD);break;}}
  return true;
 }
}
