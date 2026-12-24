package il.co.londkirs.turbo;

import android.app.ActivityManager;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import static il.co.londkirs.turbo.Core.*;

/** Inline selection editor. Only explicit changes turn a dynamic plan into a snapshot. */
final class RamBoard {
 final Home h;
 final int plan;
 final LinearLayout[] slots=new LinearLayout[2];
 final Switch[] switches=new Switch[2];
 final TextView[] subtitles=new TextView[2];
 final LinearLayout[] icons=new LinearLayout[2];
 final View[] arrows=new View[2];
 final Set<String> parked=new HashSet<>();
 PlanPicker data;
 TextView count,run;
 boolean refreshing;
 int expanded=-1;
 RamBoard(Home h,int plan){this.h=h;this.plan=plan;}
 void activate(int i){
  if(check(h,i)==OK)h.ramBoard(i);
 }
 static int check(Home h,int id){
  RamBoard board=new RamBoard(h,id);board.readState();
  return board.need(id,RamProfiles.kind(h,id));
 }
 static void disable(Home h,View v){
  v.setOnClickListener(null);v.setOnLongClickListener(null);v.setOnFocusChangeListener(null);
  v.setEnabled(false);v.setClickable(false);v.setLongClickable(false);v.setFocusable(false);
  if(v instanceof TextView)((TextView)v).setTextColor(h.muted);
  if(v instanceof ViewGroup){
   ViewGroup group=(ViewGroup)v;
   for(int i=0;i<group.getChildCount();i++)disable(h,group.getChildAt(i));
  }
 }
 void reload(){h.ramBoard(plan);}
 void templates(){
  readState();
  h.sheet("איך לבחור יישומים?",l->{
   for(int i=1;i<RamProfiles.names.length;i++){
    int t=i;
    String note=RamProfiles.details[t]+(t>=RamProfiles.CARDS?" · נדרש Shizuku או Root":RamProfiles.needsUsage(t)?" · נדרשים נתוני שימוש":"");
    int unavailable=need(-t,t);
    if(unavailable!=OK){disable(h,h.line(l,"safe",RamProfiles.names[t],reasons[unavailable],null,null));continue;}
    h.line(l,t==2?"moon":t==1?"safe":"apps",RamProfiles.names[t],note,null,()->{
     ((android.app.Dialog)l.getTag()).dismiss();
     h.sheet("שם הפרופיל",form->{
      EditText name=new EditText(h);name.setSingleLine();name.setTextColor(h.ink);
      name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(28)});
      name.setText(RamProfiles.names[t]);name.selectAll();h.add(form,name,-2,8);
      form.addView(h.btn("יצירה ובחירה",true,()->{
       String title=name.getText().toString().trim();if(title.isEmpty())return;
       for(int j=0;j<Plans.count(h);j++)if(title.equals(h.planName(j))){name.setError("שם זה כבר קיים");return;}
       ((android.app.Dialog)form.getTag()).dismiss();activate(RamProfiles.create(h,t,title));
      }));
     });
    });
   }
  });
 }
 void quick(int type){
  readState();if(need(-type,type)!=OK)return;
  for(int i=8;i<Plans.count(h);i++)if(RamProfiles.kind(h,i)==type){activate(i);return;}
  activate(RamProfiles.create(h,type,RamProfiles.names[type]));
 }
 static final int OK=0,USAGE=1,STATS=2,ROOT=3,SHIZUKU=4,ACCESS=5,OVERLAY=6,OS=7,GAME=8,PRESSURE=9;
 static final String[] reasons={"✓ זמין","נדרשים נתוני שימוש","נדרש Shizuku או Root","נדרש Root","Shizuku לא מחובר","נדרשת נגישות","נדרשת הרשאת הצגה","עד Android 13","יש לבחור משחק","ממתין לעומס זיכרון"};
 static int requirement(int type,int route,boolean usage,boolean root,boolean shizuku,boolean guide,boolean overlay,int sdk){
  if(type>=RamProfiles.CARDS&&!root&&!shizuku)return STATS;
  if(RamProfiles.needsUsage(type)&&!usage)return USAGE;
  if(route==1&&!root)return ROOT;
  if(route==2&&!shizuku)return SHIZUKU;
  if(route==4&&sdk>=34)return OS;
  if(route==0||route==3){
   if(!guide)return ACCESS;
   if(!overlay)return OVERLAY;
  }
  return OK;
 }
 boolean hasUsage,hasRoot,hasShell,hasGuide,hasOverlay,pressure;
 int method;
 void readState(){
  hasUsage=usage(h);hasRoot=on(h,"rootEnabled");hasShell=Plans.shizuku();hasGuide=Guide.active!=null;
  hasOverlay=!h.p.getBoolean("ramOverlay",true)||RamDisplay.ready(h);
  pressure=Plans.pressure(h,ram(h));method=num(h,"method",0);
 }
 int need(int id,int t){
  int route=id==7?4:Plans.route(method,hasRoot,hasShell,hasGuide);
  int result=requirement(t,route,hasUsage,hasRoot,hasShell,hasGuide,hasOverlay,android.os.Build.VERSION.SDK_INT);
  if(result!=OK)return result;
  if(id==3&&h.p.getString(Plans.key(id)+"launch","").isEmpty())return GAME;
  if((id==2||id>=0&&on(h,Plans.key(id)+"pressure"))&&!pressure)return PRESSURE;
  return OK;
 }
 void configure(int reason){
  switch(reason){
   case USAGE:h.usageInfo();break;
   case ACCESS:h.accessPrompt();break;
   case OVERLAY:h.displayPermission();break;
   case GAME:h.planApps(plan,true);break;
   case OS:case PRESSURE:h.toast(reasons[reason]+" · אפשר לבחור פרופיל אחר");break;
   default:h.methods();
  }
 }
 void cell(LinearLayout row,int id,int t){
  boolean selected=id==plan;
  int reason=need(id,t);
  String name=id<0?RamProfiles.names[t]:h.planName(id);
  String detail=reasons[reason];
  if(reason==OK&&id>=0&&id==5&&!on(h,Plans.key(id)+"manual")&&(!hasUsage||android.os.Build.VERSION.SDK_INT<29))detail="חלקי · מסומנים בלבד";
  else if(reason==OK&&id>=0&&id<5&&id!=1&&!hasUsage&&!on(h,Plans.key(id)+"manual")&&!on(h,Plans.key(id)+"pickedOnly"))detail="חלקי · בלי נתוני שימוש";
  else if(reason==OK&&(t==RamProfiles.ONLY||id==6)&&!hasSelection(id))detail="לבחירת יישומים";
  LinearLayout item=h.box(false);h.pad(item,9,5);item.setMinimumHeight(h.dp(51));item.setGravity(Gravity.CENTER_VERTICAL);
  if(reason!=OK)item.setBackground(h.shape(h.dark?0xff242b36:0xfff0f2f5,12));
  else if(selected){
   android.graphics.drawable.GradientDrawable shape=h.shape(h.soft,13);shape.setStroke(h.dp(2),h.blue);item.setBackground(shape);
  }
  TextView title=h.label((selected&&reason==OK?"✓  ":"")+name,14,selected?h.blue:h.ink,true);
  title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);h.add(item,title,-2,0);
  int tint=reason==OK&&detail.equals(reasons[OK])?h.green:h.dark?0xffffc576:0xff935000;
  h.add(item,h.label((reason==OK?"":"!  ")+detail,12,tint,false),-2,1);
  item.setSelected(selected);item.setContentDescription(name+" · "+detail+(selected?" · נבחר":""));
  item.setTag("profile."+id);
  if(reason!=OK)disable(h,item);
  else h.click(item,()->{if(selected)return;if(id<0)quick(t);else activate(id);});
  h.share(row,item);
 }
 boolean hasSelection(int id){
  if(id<0)return false;
  for(Map.Entry<String,?> e:h.p.getAll().entrySet())if(Boolean.TRUE.equals(e.getValue())&&(e.getKey().startsWith(Plans.key(id)+"in:")||e.getKey().startsWith(Plans.key(id)+"force:")||e.getKey().startsWith("always:")||id==6&&e.getKey().startsWith("pick:")))return true;
  return false;
 }
 void profile(){
  readState();
  int t=RamProfiles.kind(h,plan),reason=need(plan,t);
  LinearLayout strip=h.box(true);h.add(h.page,strip,-2,2);
  h.share(strip,h.label("פרופיל פינוי",15,h.ink,true));
  strip.addView(h.btn("＋ חדש",false,this::templates));
  TextView edit=h.btn("עריכה",false,()->h.editPlan(plan));strip.addView(edit);
  if(reason!=OK)disable(h,edit);
  boolean available=reason==OK;
  LinearLayout hero=h.box(false);h.pad(hero,14,10);h.add(h.page,hero,-2,0);
  hero.setBackground(h.shape(available?h.accent:h.dark?0xff242b36:0xffedf0f4,18));
  int fg=available?0xffffffff:h.muted;
  LinearLayout head=h.box(true);h.add(hero,head,-2,0);
  head.addView(h.new Glyph(Plans.icons[num(h,Plans.key(plan)+"icon",plan%8)],fg),h.dp(31),h.dp(31));
  LinearLayout title=h.box(false);h.pad(title,10,0);h.share(head,title);
  h.add(title,h.label(available?"הפרופיל הנבחר":"הפרופיל אינו זמין",12,fg,false),-2,0);
  h.add(title,h.label(h.planName(plan),22,fg,true),-2,0);
  h.add(hero,h.label(available?RamProfiles.description(h,plan):reasons[reason],13,fg,false),-2,6);
  if(available){
   String hours=RamTimes.from(h,plan)<0?"קיצור לפי שעות":RamTimes.range(h,plan);
   TextView time=h.btn(hours,false,()->RamTimes.edit(h,plan,this::reload));time.setTextColor(fg);time.setTextSize(13);
   time.setMaxWidth(h.dp(115));time.setBackground(h.shape(0x24ffffff,13));head.addView(time);
  }else{
   disable(h,hero);
   if(reason!=PRESSURE&&reason!=OS)h.line(h.page,"safe","השלמת הגדרה",reasons[reason],"הגדרה",()->configure(reason));
  }
  RamTimes.attach(h);
  LinearLayout choices=h.box(true);h.add(h.page,choices,-2,0);
  for(int scope:new int[]{plan,-1}){
   LinearLayout link=h.box(false);h.pad(link,4,5);link.setMinimumHeight(h.dp(48));h.share(choices,link);
   h.add(link,h.label(scope<0?"כל הפרופילים  ‹":"בפרופיל הזה  ‹",13,h.blue,true),-2,0);
   h.add(link,h.label(RamRules.counts(h,scope),11,h.muted,false),-2,2);
   if(scope<0||available)h.click(link,()->new RamRules(h,scope,this::reload).open());else disable(h,link);
  }
  if(available&&RamProfiles.adjustable(t)){
   boolean time=RamProfiles.hours(t);
   h.selectNumber(t==RamProfiles.AGE?"גיל תהליך מינימלי":t==RamProfiles.RECENT?"נפתחו במהלך":t==RamProfiles.IDLE?"ללא שימוש לפחות":"מספר יישומים מובילים",Plans.key(plan)+"amount",RamProfiles.amount(h,plan),time?new int[]{1,2,3,6,12,24,48,72}:new int[]{3,5,10,15,20,30},time?" שעות":" יישומים",this::reload);
  }
  h.add(h.page,h.label("בחירה בלחיצה",12,h.muted,true),-2,5);
  ArrayList<Integer> ids=new ArrayList<>();
  for(int i=Plans.count(h)-1;i>=8;i--)ids.add(i);
  for(int type=1;type<RamProfiles.names.length;type++){
   boolean found=false;
   for(int i=8;i<Plans.count(h);i++)if(RamProfiles.kind(h,i)==type){found=true;break;}
   if(!found)ids.add(-type);
  }
  for(int i=0;i<8;i++)ids.add(i);
  ids.sort(Comparator.comparingInt(id->need(id,id<0?-id:RamProfiles.kind(h,id))==OK?0:1));
  int cols=h.getResources().getConfiguration().fontScale>1.45f||num(h,"font",100)>140?1:2;
  for(int i=0;i<ids.size();i+=cols){
   LinearLayout row=h.box(true);h.add(h.page,row,-2,2);
   for(int j=i;j<i+cols;j++){
    if(j>=ids.size()){h.share(row,new View(h));break;}
    int id=ids.get(j);cell(row,id,id<0?-id:RamProfiles.kind(h,id));
   }
  }
  if(need(3,0)==GAME&&plan!=3)h.line(h.page,"box","הגדרת פרופיל משחק","","בחירת משחק",()->h.planApps(3,true));
  if(!hasUsage)h.line(h.page,"chart","נתוני שימוש","להמלצות ולהגנה על שימוש אחרון","הפעלה",h::usageInfo);
 }
 void show(){
  h.start("פינוי RAM",()->h.open(0));h.board=this;
  boolean available=check(h,plan)==OK;
  TextView pin=h.btn("＋ וידג׳ט",false,()->Widgets.pin(h,plan));h.header.addView(pin);if(!available)disable(h,pin);
  ActivityManager.MemoryInfo m=ram(h);int pct=percent(m.availMem,m.totalMem);
  LinearLayout card=h.box(false),top=h.box(true);
  card.setBackground(h.shape(h.soft,15));h.pad(card,14,7);h.add(h.page,card,-2,2);h.add(card,top,-2,0);
  LinearLayout words=h.box(false);h.share(top,words);
  h.add(words,h.label("זיכרון RAM פנוי",12,h.muted,false),-2,0);
  h.add(words,h.label(h.size(m.availMem),18,h.ink,true),-2,0);
  top.addView(h.label(h.ltr(pct+"%")+" בשימוש",13,h.ink,true));h.meter(card,pct,false);
  profile();
  if(available){
  section("יישומים לפינוי","שמירה וייצוא",()->h.filesMenu(plan));
  for(int n=0;n<2;n++){
   int i=n;String title=i==0?"יישומי משתמש":"יישומי מערכת";
   LinearLayout row=h.box(true),area=h.box(true);row.setMinimumHeight(h.dp(51));h.add(h.page,row,-2,0);
   h.share(row,area);area.setMinimumHeight(h.dp(48));h.click(area,()->expand(i));
   h.share(area,h.label(title,14,h.ink,true));
   subtitles[i]=h.label("…",12,h.muted,false);area.addView(subtitles[i]);
   icons[i]=h.box(true);icons[i].setGravity(Gravity.CENTER);area.addView(icons[i],h.dp(62),h.dp(28));
   arrows[i]=h.new Glyph("down",h.muted);area.addView(arrows[i],h.dp(18),h.dp(18));
   Switch sw=switches[i]=new Switch(h);sw.setContentDescription(title);sw.setMinHeight(h.dp(48));h.styleSwitch(sw);sw.setEnabled(false);row.addView(sw);
   View divider=new View(h);divider.setBackgroundColor(h.rule);h.add(h.page,divider,1,0);
   sw.setOnCheckedChangeListener((v,on)->{if(!refreshing&&data!=null)toggle(i,on);});
   slots[i]=h.box(false);h.add(h.page,slots[i],-2,0);
  }
  }
  section("בזמן הפינוי","בדיקת תצוגה",this::test);
  int route=Plans.route(h,plan);
  if(route==0||route==3)h.line(h.page,"safe","שירות נגישות","",Guide.active==null?"הפעלה":"✓ פעיל",Guide.active==null?h::accessPrompt:h::methods);
  else h.line(h.page,"safe",Plans.methods[route],"פינוי ישיר בתוך טורבו","שינוי",h::methods);
  boolean on=h.p.getBoolean("ramOverlay",true);
  String status=RamDisplay.description(h);
  LinearLayout line=h.line(h.page,"eye","פס מצב צף",status,"",h::ramOptions);
  Switch overlay=new Switch(h);overlay.setContentDescription("פס מצב צף");h.styleSwitch(overlay);overlay.setChecked(on);line.addView(overlay);
  overlay.setOnCheckedChangeListener((v,b)->{
   set(h,"ramOverlay",b);reload();
   if(b&&!RamDisplay.ready(h))h.displayPermission();
  });
  h.row("שיטה, הגנות והרשאות","בחירת מנוע פינוי ובדיקת הרשאות",h::methods);
  h.row("אפשרויות תצוגה","חלון נגישות, תאימות ואנימציות",h::ramOptions);
  h.note("הכללים הכלליים קודמים לכללי הפרופיל ולבחירת היישומים. הגנות המכשיר ופעילות חיונית קודמות לכול.");
  h.note("הבחירה נשמרת בתוכנית. עצירה עלולה להפסיק התראות וסנכרון עד לפתיחה מחדש.");
  LinearLayout foot=h.box(true);h.pad(foot,16,7);foot.setBackgroundColor(h.bg);foot.setElevation(h.dp(5));
  h.body.addView(foot,1,new LinearLayout.LayoutParams(-1,-2));h.ramFooter=foot;
  LinearLayout info=h.box(false);h.share(foot,info);count=h.label("בודק יישומים…",14,h.ink,true);h.add(info,count,-2,0);
  h.add(info,h.label(h.planName(plan),16,available?h.blue:h.muted,true),-2,0);
  run=h.btn("ϟ  פינוי RAM",true,()->h.startWithAccess(plan,true));
  run.setMinHeight(h.dp(46));foot.addView(run);run.setEnabled(false);
  if(!available){
   count.setText(reasons[need(plan,RamProfiles.kind(h,plan))]);run.setText("לא זמין");
   run.setBackground(h.shape(h.dark?0xff343b46:0xffe4e7ec,22));disable(h,run);
   if(authorized()&&!hasShell)h.page.postDelayed(()->{if(h.board==this&&Plans.shizuku()&&!h.planning&&h.stops==null)reload();},1200);
   return;
  }
  h.async("בודק בחירות והגנות…",()->new PlanPicker(h,plan).scan(true),p->{
   if(hasShell!=Plans.shizuku()||hasGuide!=(Guide.active!=null)){reload();return;}
   data=p;refresh();
  });
 }
 void test(){h.testRamDisplay();}
 void section(String title,String link,Runnable action){
  LinearLayout l=h.box(true);h.share(l,h.label(title,13,h.muted,true));TextView t=h.btn(link,false,action);t.setTextSize(12);t.setMinHeight(h.dp(39));l.addView(t);h.add(h.page,l,-2,0);
 }
 void refresh(){
  refreshing=true;
  for(int i=0;i<2;i++){
   int n=0,total=0;
   for(PlanPicker.Entry e:data.all)if(!e.blocked&&e.sys==(i==1)){total++;if(data.selection.contains(e.id))n++;}
   subtitles[i].setText(n==0?"כבוי":n+" מתוך "+total);
   LinearLayout preview=icons[i];preview.removeAllViews();
   boolean narrow=h.getResources().getConfiguration().screenWidthDp<350||h.getResources().getConfiguration().fontScale>1.16f||num(h,"font",100)>110;
   preview.setVisibility(narrow?View.GONE:View.VISIBLE);
   if(!narrow){
    if(n==0)preview.addView(h.new Glyph(i==1?"safe":"apps",h.muted),h.dp(17),h.dp(17));
    else for(PlanPicker.Entry e:data.all)if(!e.blocked&&e.sys==(i==1)&&data.selection.contains(e.id)){
     ImageView image=new ImageView(h);image.setBackground(h.shape(h.bg,7));h.pad(image,1,1);
     LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(h.dp(21),h.dp(21));
     if(preview.getChildCount()>0)lp.setMarginStart(-h.dp(5));
     preview.addView(image,lp);AppIndex.bind(image,e.id);
     if(preview.getChildCount()==3)break;
    }
   }
   switches[i].setEnabled(total>0);switches[i].setChecked(n>0);
  }
  int type=RamProfiles.kind(h,plan);
  int why=need(plan,type);
  boolean missing=why!=OK;
  count.setText(missing?reasons[why]:data.selection.isEmpty()?type==RamProfiles.ONLY?"בחרו יישומים":type>=RamProfiles.CARDS?"אין נתונים או התאמות":"אין התאמות":data.selection.size()+" יישומים");
  run.setText(missing?"לא זמין":"ϟ  פינוי RAM");
  run.setEnabled(!missing&&!data.selection.isEmpty());run.setAlpha(run.isEnabled()?1f:.52f);refreshing=false;
 }
 void persist(){
  data.system=false;
  for(PlanPicker.Entry e:data.all)if(e.sys&&data.selection.contains(e.id)){data.system=true;break;}
  data.persist();refresh();
 }
 void toggle(int i,boolean on){
  boolean restore=false;
  for(PlanPicker.Entry e:data.all)if(e.sys==(i==1)&&parked.contains(e.id))restore=true;
  for(PlanPicker.Entry e:data.all)if(!e.blocked&&e.sys==(i==1)){
   if(!on){parked.remove(e.id);if(data.selection.remove(e.id))parked.add(e.id);}
   else if(!restore||parked.contains(e.id))data.selection.add(e.id);
  }
  persist();if(expanded==i)render();
 }
 LinearLayout rows;
 EditText search;
 int generation;
 void expand(int i){
  if(data==null){h.toast("טוען את הרשימה…");return;}
  if(search!=null)h.getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(),0);
  generation++;
  for(LinearLayout slot:slots)slot.removeAllViews();
  for(View arrow:arrows)arrow.setRotation(0);
  if(expanded==i){expanded=-1;h.scroll.smoothScrollTo(0,0);return;}
  expanded=i;arrows[i].setRotation(180);LinearLayout area=slots[i];
  search=new EditText(h);search.setSingleLine();search.setHint("חיפוש לפי שם או חבילה");search.setTextSize(14);search.setTextColor(h.ink);search.setHintTextColor(h.muted);search.setBackground(h.shape(h.soft,12));h.pad(search,12,5);h.add(area,search,42,5);
  LinearLayout bulk=h.box(true);h.add(area,bulk,-2,0);
  for(int k:new int[]{1,0,2})h.share(bulk,data.link(new String[]{"ביטול הכול","בחירת הכול","היפוך בחירה"}[k],h.blue,()->{
   PlanPicker.bulk(data.shown,data.selection,true,k);persist();render();
  }));
  rows=h.box(false);h.add(area,rows,-2,0);
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){render();}
   public void afterTextChanged(Editable e){}
  });
  render();area.post(()->{if(h.board==this)h.scroll.smoothScrollTo(0,area.getTop()-h.dp(56));});
 }
 void render(){
  rows.removeAllViews();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);data.shown.clear();
  for(PlanPicker.Entry e:data.all)if(e.sys==(expanded==1)&&(e.name+" "+e.id).toLowerCase(Locale.ROOT).contains(q))data.shown.add(e);
  renderBatch(++generation,0);
  if(data.shown.isEmpty())h.add(rows,h.centered("אין תוצאות",14,h.muted,false),44,0);
 }
 void renderBatch(int token,int start){
  if(token!=generation||h.board!=this)return;
  int end=Math.min(start+24,data.shown.size());
  for(int j=start;j<end;j++){
   PlanPicker.Entry e=data.shown.get(j);
   LinearLayout row=h.box(true);row.setMinimumHeight(h.dp(48));h.add(rows,row,-2,0);
   ImageView image=new ImageView(h);row.addView(image,h.dp(29),h.dp(29));
   AppIndex.bind(image,e.id);
   TextView name=h.label(e.name,14,e.blocked?h.muted:h.ink,true);h.pad(name,8,0);h.share(row,name);
   if(e.blocked){
    int scope=RamRules.local(h,-1,e.id)!=0?-1:plan;
    boolean fixed=data.fixed.contains(e.id);
    row.addView(h.label(data.forced.contains(e.id)?"תמיד לסגור":fixed?"מוגן ✓":"מוגן",12,fixed?h.blue:h.muted,false));
    if(fixed)h.click(row,()->new RamRules(h,scope,this::reload).open());
    continue;
   }
   RadioButton cb=new RadioButton(h){public void toggle(){setChecked(!isChecked());}};cb.setButtonTintList(android.content.res.ColorStateList.valueOf(h.blue));cb.setChecked(data.selection.contains(e.id));cb.setContentDescription(e.name);row.addView(cb);
   cb.setOnCheckedChangeListener((v,b)->{if(b)data.selection.add(e.id);else data.selection.remove(e.id);persist();});h.click(row,cb::toggle);
  }
  if(end<data.shown.size())rows.postOnAnimation(()->renderBatch(token,end));
 }
}
