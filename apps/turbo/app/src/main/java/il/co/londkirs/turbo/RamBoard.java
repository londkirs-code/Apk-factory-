package il.co.londkirs.turbo;

import android.app.ActivityManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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
 final Set<String> parked=new HashSet<>();
 PlanPicker data;
 TextView count,run;
 boolean refreshing;
 int expanded=-1;
 RamBoard(Home h,int plan){this.h=h;this.plan=plan;}
 void show(){
  h.start("פינוי RAM",()->h.open(0));h.board=this;
  TextView menu=h.btn(h.planName(plan)+"  ⌄",false,()->{
   String[] names=new String[Plans.count(h)+1];
   for(int j=0;j<names.length-1;j++)names[j]=h.planName(j);
   names[names.length-1]="ניהול תוכניות";
   h.choose("תוכנית ברירת המחדל",names,j->{
    if(j==names.length-1){h.plans();return;}
    h.saveInt("plan.home",j);Widgets.refresh(h);h.ramBoard();
   });
  });
  menu.setMaxWidth(h.dp(132));menu.setSingleLine();menu.setEllipsize(TextUtils.TruncateAt.END);h.header.addView(menu);
  ActivityManager.MemoryInfo m=ram(h);int pct=percent(m.availMem,m.totalMem);
  LinearLayout card=h.box(false),top=h.box(true);
  GradientDrawable gradient=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff0979c6,0xff164cc0,0xff092567});
  gradient.setCornerRadius(h.dp(18));card.setBackground(gradient);h.pad(card,14,10);h.add(h.page,card,-2,2);h.add(card,top,-2,0);
  ImageView logo=new ImageView(h);logo.setImageResource(R.drawable.logo);logo.setBackground(h.shape(h.blue,11));logo.setClipToOutline(true);top.addView(logo,h.dp(39),h.dp(39));
  LinearLayout words=h.box(false);h.pad(words,8,0);h.share(top,words);
  h.add(words,h.label("זיכרון RAM פנוי",12,Color.WHITE,false),-2,0);
  h.add(words,h.label(h.size(m.availMem),21,Color.WHITE,true),-2,0);
  top.addView(h.label(h.ltr(pct+"%")+" בשימוש",13,Color.WHITE,true));h.meter(card,pct,false);
  section("מה לסגור?","שמירה וייצוא",()->h.filesMenu(plan));
  for(int n=0;n<2;n++){
   int i=n;String title=i==0?"יישומי משתמש":"יישומי מערכת";
   LinearLayout row=h.line(h.page,i==0?"apps":"cfg",title,"טוען…","⌄",()->expand(i));
   subtitles[i]=(TextView)((LinearLayout)row.getChildAt(1)).getChildAt(1);
   Switch sw=switches[i]=new Switch(h);sw.setContentDescription(title);h.styleSwitch(sw);sw.setEnabled(false);row.addView(sw);
   sw.setOnCheckedChangeListener((v,on)->{if(!refreshing&&data!=null)toggle(i,on);});
   slots[i]=h.box(false);h.add(h.page,slots[i],-2,0);
  }
  section("שיטת הפינוי","בדיקת תצוגה",this::test);
  int route=Plans.route(h,plan);
  if(route==0||route==3)h.line(h.page,"safe","שירות נגישות","עצירה דרך הגדרות המכשיר",Guide.active==null?"הפעלה":"✓ פעיל",Guide.active==null?h::accessPrompt:h::methods);
  else h.line(h.page,"safe",Plans.methods[route],"פינוי ישיר בתוך טורבו","שינוי",h::methods);
  boolean on=h.p.getBoolean("ramOverlay",true);
  String status=!on?"כבוי":Settings.canDrawOverlays(h)?"הרשאת תצוגה פעילה":"נדרשת הרשאת תצוגה";
  LinearLayout line=h.line(h.page,"eye","מסך פינוי צף",status,"",()->{if(!Settings.canDrawOverlays(h))h.overlayInfo();else test();});
  Switch overlay=new Switch(h);overlay.setContentDescription("מסך פינוי צף");h.styleSwitch(overlay);overlay.setChecked(on);line.addView(overlay);
  overlay.setOnCheckedChangeListener((v,b)->{
   set(h,"ramOverlay",b);((TextView)((LinearLayout)line.getChildAt(1)).getChildAt(1)).setText(!b?"כבוי":Settings.canDrawOverlays(h)?"הרשאת תצוגה פעילה":"נדרשת הרשאת תצוגה");
   if(b&&!Settings.canDrawOverlays(h))h.overlayInfo();
  });
  h.row("שיטה, הגנות והרשאות","בחירת מנוע פינוי ובדיקת הרשאות",h::methods);
  h.row("אפשרויות תצוגה","התראות, אנימציות וסיכום",h::ramOptions);
  h.note("הבחירה נשמרת בתוכנית. עצירה עלולה להפסיק התראות וסנכרון עד לפתיחה מחדש.");
  LinearLayout foot=h.box(true);h.pad(foot,16,7);foot.setBackgroundColor(h.bg);foot.setElevation(h.dp(5));
  h.body.addView(foot,1,new LinearLayout.LayoutParams(-1,-2));h.ramFooter=foot;
  LinearLayout info=h.box(false);h.share(foot,info);count=h.label("בודק יישומים…",14,h.ink,true);h.add(info,count,-2,0);
  h.add(info,h.label("רכיבים חיוניים מוגנים",12,h.muted,false),-2,0);
  run=h.btn("ϟ  פינוי RAM",true,()->h.startWithAccess(plan,true));run.setMinHeight(h.dp(46));foot.addView(run);
  h.async("בודק בחירות והגנות…",()->new PlanPicker(h,plan).scan(),p->{data=p;refresh();});
 }
 void test(){
  if(!h.p.getBoolean("ramOverlay",true)){h.toast("יש להפעיל את המסך הצף");return;}
  if(!Settings.canDrawOverlays(h)){h.overlayInfo();return;}
  h.closeDisplay();h.displayRun=new RamDisplay(h,true,true,ram(h).availMem,5);h.displayRun.test();
 }
 void section(String title,String link,Runnable action){
  LinearLayout l=h.box(true);h.share(l,h.label(title,15,h.ink,true));TextView t=h.btn(link,false,action);t.setTextSize(13);t.setMinHeight(h.dp(39));l.addView(t);h.add(h.page,l,-2,0);
 }
 void refresh(){
  refreshing=true;
  for(int i=0;i<2;i++){
   int n=0,total=0;
   for(PlanPicker.Entry e:data.all)if(!e.blocked&&e.sys==(i==1)){total++;if(data.selection.contains(e.id))n++;}
   subtitles[i].setText(total==0?"אין יישומים זמינים":n==0?"כבוי · "+total+" זמינים":"נבחרו "+n+" מתוך "+total);
   switches[i].setEnabled(total>0);switches[i].setChecked(n>0);
  }
  count.setText(data.selection.size()+" יישומים");run.setEnabled(!data.selection.isEmpty());run.setAlpha(run.isEnabled()?1f:.52f);refreshing=false;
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
 int limit;
 void expand(int i){
  if(data==null){h.toast("טוען את הרשימה…");return;}
  for(LinearLayout slot:slots)slot.removeAllViews();
  if(expanded==i){expanded=-1;return;}
  expanded=i;limit=12;LinearLayout area=slots[i];
  search=new EditText(h);search.setSingleLine();search.setHint("חיפוש לפי שם או חבילה");search.setTextSize(14);search.setTextColor(h.ink);search.setHintTextColor(h.muted);search.setBackground(h.shape(h.soft,12));h.pad(search,12,5);h.add(area,search,42,5);
  LinearLayout bulk=h.box(true);h.add(area,bulk,-2,0);
  for(int k:new int[]{1,0,2})h.share(bulk,data.link(new String[]{"ביטול הכול","בחירת הכול","היפוך בחירה"}[k],h.blue,()->{
   PlanPicker.bulk(data.shown,data.selection,true,k);persist();render();
  }));
  rows=h.box(false);h.add(area,rows,-2,0);
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){limit=12;render();}
   public void afterTextChanged(Editable e){}
  });
  render();area.post(()->{if(h.board==this)h.scroll.smoothScrollTo(0,area.getTop()-h.dp(56));});
 }
 void render(){
  rows.removeAllViews();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);data.shown.clear();
  for(PlanPicker.Entry e:data.all)if(e.sys==(expanded==1)&&(e.name+" "+e.id).toLowerCase(Locale.ROOT).contains(q))data.shown.add(e);
  int n=0;
  for(PlanPicker.Entry e:data.shown){
   if(++n>limit){h.add(rows,data.link("הצגת יישומים נוספים",h.blue,()->{limit+=12;render();}),-2,0);break;}
   LinearLayout row=h.box(true);row.setMinimumHeight(h.dp(48));h.add(rows,row,-2,0);
   ImageView image=new ImageView(h);row.addView(image,h.dp(29),h.dp(29));
   try{if(data.art.get(e.id)==null)data.art.put(e.id,h.getPackageManager().getApplicationIcon(e.id));image.setImageDrawable(data.art.get(e.id));}catch(Exception ignored){}
   TextView name=h.label(e.name,14,e.blocked?h.muted:h.ink,true);h.pad(name,8,0);h.share(row,name);
   if(e.blocked){row.addView(h.label("מוגן",12,h.muted,false));continue;}
   CheckBox cb=new CheckBox(h);cb.setChecked(data.selection.contains(e.id));cb.setContentDescription(e.name);row.addView(cb);
   cb.setOnCheckedChangeListener((v,b)->{if(b)data.selection.add(e.id);else data.selection.remove(e.id);persist();});h.click(row,cb::toggle);
  }
  if(data.shown.isEmpty())h.add(rows,h.centered("אין תוצאות",14,h.muted,false),44,0);
 }
}
