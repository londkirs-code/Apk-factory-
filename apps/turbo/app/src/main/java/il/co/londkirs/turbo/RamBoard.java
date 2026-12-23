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
  h.saveInt("plan.home",i);Widgets.refresh(h);h.ramBoard();
 }
 void chooseProfile(){
  h.sheet("פרופיל פינוי",l->{
   android.app.Dialog d=(android.app.Dialog)l.getTag();
   h.line(l,"bolt","פרופיל חדש","בחירת כלל ושם אישי","＋",()->{d.dismiss();templates();});
   for(int j=Plans.count(h)-1;j>=0;j--){
    int i=j<8?7-j:j;
    h.line(l,Plans.icons[num(h,Plans.key(i)+"icon",i%8)],h.planName(i),RamProfiles.description(h,i),i==plan?"✓ פעיל":"",()->{d.dismiss();activate(i);});
   }
   h.line(l,"cfg","ניהול תוכניות","עריכה, שכפול וייבוא",null,()->{d.dismiss();h.plans();});
  });
 }
 void templates(){
  h.sheet("איך לבחור יישומים?",l->{
   for(int i=1;i<RamProfiles.names.length;i++){
    int t=i;
    String note=RamProfiles.details[t]+(t>=RamProfiles.CARDS?" · נדרש Shizuku או Root":RamProfiles.needsUsage(t)?" · נדרשים נתוני שימוש":"");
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
  for(int i=8;i<Plans.count(h);i++)if(RamProfiles.kind(h,i)==type){activate(i);return;}
  activate(RamProfiles.create(h,type,RamProfiles.names[type]));
 }
 void profile(){
  int t=RamProfiles.kind(h,plan);
  LinearLayout strip=h.box(true);h.add(h.page,strip,-2,4);
  h.share(strip,h.label("פרופיל פינוי",13,h.muted,true));
  for(int j=1;j<=2;j++){
   int type=j;TextView v=h.btn(j==1?"יום":"לילה",false,()->quick(type));
   if(t==type)v.setBackground(h.shape(h.soft,16));strip.addView(v);
  }
  strip.addView(h.btn("＋ חדש",false,this::templates));
  h.line(h.page,Plans.icons[num(h,Plans.key(plan)+"icon",plan%8)],h.planName(plan),RamProfiles.description(h,plan),"החלפה  ⌄",this::chooseProfile);
  if(RamProfiles.adjustable(t)){
   boolean time=RamProfiles.hours(t);
   h.selectNumber(t==RamProfiles.AGE?"גיל תהליך מינימלי":t==RamProfiles.RECENT?"נפתחו במהלך":t==RamProfiles.IDLE?"ללא שימוש לפחות":"מספר יישומים מובילים",Plans.key(plan)+"amount",RamProfiles.amount(h,plan),time?new int[]{1,2,3,6,12,24,48,72}:new int[]{3,5,10,15,20,30},time?" שעות":" יישומים",h::ramBoard);
  }
  if(RamProfiles.needsUsage(t)&&!usage(h))h.line(h.page,"chart","נדרשת גישה לנתוני שימוש","","הפעלה",h::usageInfo);
  if(t>=RamProfiles.CARDS&&!authorized()&&!on(h,"rootEnabled"))h.line(h.page,"safe","נדרש Shizuku או Root","אפשר גם לבחור לפי זמן שימוש","הגדרה",h::methods);
 }
 void show(){
  h.start("פינוי RAM",()->h.open(0));h.board=this;
  h.action("＋ וידג׳ט",()->Widgets.pin(h,plan));
  ActivityManager.MemoryInfo m=ram(h);int pct=percent(m.availMem,m.totalMem);
  LinearLayout card=h.box(false),top=h.box(true);
  card.setBackground(h.shape(h.soft,15));h.pad(card,14,7);h.add(h.page,card,-2,2);h.add(card,top,-2,0);
  LinearLayout words=h.box(false);h.share(top,words);
  h.add(words,h.label("זיכרון RAM פנוי",12,h.muted,false),-2,0);
  h.add(words,h.label(h.size(m.availMem),18,h.ink,true),-2,0);
  top.addView(h.label(h.ltr(pct+"%")+" בשימוש",13,h.ink,true));h.meter(card,pct,false);
  profile();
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
  section("בזמן הפינוי","בדיקת תצוגה",this::test);
  int route=Plans.route(h,plan);
  if(route==0||route==3)h.line(h.page,"safe","שירות נגישות","",Guide.active==null?"הפעלה":"✓ פעיל",Guide.active==null?h::accessPrompt:h::methods);
  else h.line(h.page,"safe",Plans.methods[route],"פינוי ישיר בתוך טורבו","שינוי",h::methods);
  boolean on=h.p.getBoolean("ramOverlay",true);
  String status=RamDisplay.description(h);
  LinearLayout line=h.line(h.page,"eye","פס מצב צף",status,"",h::ramOptions);
  Switch overlay=new Switch(h);overlay.setContentDescription("פס מצב צף");h.styleSwitch(overlay);overlay.setChecked(on);line.addView(overlay);
  overlay.setOnCheckedChangeListener((v,b)->{
   set(h,"ramOverlay",b);((TextView)((LinearLayout)line.getChildAt(1)).getChildAt(1)).setText(RamDisplay.description(h));
   if(b&&!RamDisplay.ready(h))h.displayPermission();
  });
  h.row("שיטה, הגנות והרשאות","בחירת מנוע פינוי ובדיקת הרשאות",h::methods);
  h.row("אפשרויות תצוגה","חלון נגישות, תאימות ואנימציות",h::ramOptions);
  h.note("הבחירה נשמרת בתוכנית. עצירה עלולה להפסיק התראות וסנכרון עד לפתיחה מחדש.");
  LinearLayout foot=h.box(true);h.pad(foot,16,7);foot.setBackgroundColor(h.bg);foot.setElevation(h.dp(5));
  h.body.addView(foot,1,new LinearLayout.LayoutParams(-1,-2));h.ramFooter=foot;
  LinearLayout info=h.box(false);h.share(foot,info);count=h.label("בודק יישומים…",14,h.ink,true);h.add(info,count,-2,0);
  h.add(info,h.label("רכיבים חיוניים מוגנים",12,h.muted,false),-2,0);
  run=h.btn("ϟ  פינוי RAM",true,()->h.startWithAccess(plan,true));run.setMinHeight(h.dp(46));foot.addView(run);
  run.setEnabled(false);
  h.async("בודק בחירות והגנות…",()->new PlanPicker(h,plan).scan(true),p->{data=p;refresh();});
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
  boolean missing=RamProfiles.needsUsage(type)&&!usage(h)||type>=RamProfiles.CARDS&&!authorized()&&!on(h,"rootEnabled");
  count.setText(missing?"נדרשת גישה":data.selection.isEmpty()?type==RamProfiles.ONLY?"בחרו יישומים":type>=RamProfiles.CARDS?"אין נתונים או התאמות":"אין התאמות":data.selection.size()+" יישומים");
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
   if(e.blocked){row.addView(h.label("מוגן",12,h.muted,false));continue;}
   RadioButton cb=new RadioButton(h){public void toggle(){setChecked(!isChecked());}};cb.setButtonTintList(android.content.res.ColorStateList.valueOf(h.blue));cb.setChecked(data.selection.contains(e.id));cb.setContentDescription(e.name);row.addView(cb);
   cb.setOnCheckedChangeListener((v,b)->{if(b)data.selection.add(e.id);else data.selection.remove(e.id);persist();});h.click(row,cb::toggle);
  }
  if(end<data.shown.size())rows.postOnAnimation(()->renderBatch(token,end));
 }
}
