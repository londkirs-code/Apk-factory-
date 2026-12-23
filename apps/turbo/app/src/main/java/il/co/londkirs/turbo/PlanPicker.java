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
import android.text.*;
import java.text.Collator;

final class PlanPicker {
 final Home h;
 final int plan;
 final String key;
 final ArrayList<Entry> all=new ArrayList<>(),shown=new ArrayList<>();
 final Set<String> selection=new LinkedHashSet<>();
 final Set<String> fixed=new HashSet<>(),forced=new HashSet<>();
 final Set<String> prior=new HashSet<>();
 final Map<String,Long> recent=new HashMap<>();
 final Map<String,Boolean> live=new HashMap<>();
 final TextView[] tabs=new TextView[3];
 TextView count,scope;
 EditText search;
 Dialog dialog;
 ListView list;
 BaseAdapter adapter;
 int tab,sort;
 boolean system;
 static final class Entry {
  final String id,name; final boolean sys,blocked; final long bytes;
  Entry(String pkg,String title,boolean isSystem,boolean lock,long size){
   id=pkg;name=title;sys=isSystem;blocked=lock;bytes=size;
  }
 }
 PlanPicker(Home h,int id){this.h=h;plan=id;key=Plans.key(id);system=on(h,key+"system");}
 PlanPicker scan(){return scan(false);}
 PlanPicker scan(boolean inline){
  PackageManager pm=h.getPackageManager();
  Set<String> initial=new HashSet<>(Plans.targets(h,plan));
  if(!inline)for(UsageStats u:Guard.history(h,30*Engine.DAY).values())recent.put(u.getPackageName(),u.getLastTimeUsed());
  AppIndex index=AppIndex.get(h);
  for(String id:index.labels.keySet()){
   if(Thread.currentThread().isInterrupted())throw new CancellationException();
   boolean sys=index.system.contains(id);
   boolean blocked=sys&&!optionalApp(id)||locked(h,id,true);
   int rule=RamRules.resolve(h,plan,id);
   if(rule!=RamRules.DEFAULT){
    fixed.add(id);
    if(!blocked&&rule==RamRules.INCLUDE&&initial.contains(id)){selection.add(id);forced.add(id);}
    blocked=true;
   }
   if(initial.contains(id)&&!blocked)selection.add(id);
   String label=index.labels.get(id);long bytes=0;
   if(!inline)try{bytes=new File(pm.getApplicationInfo(id,0).sourceDir).length();}catch(Exception ignored){}
   all.add(new Entry(id,label,sys,blocked,bytes));
   if(Guard.detected(id))live.put(id,true);
  }
  prior.addAll(selection);order();return this;
 }
 void order(){
  Collator c=Collator.getInstance(new Locale("he"));
  Comparator<Entry> byName=(a,b)->c.compare(a.name,b.name);
  Comparator<Entry> cmp=byName;
  if(sort==1)cmp=Comparator.<Entry>comparingLong(e->recent.getOrDefault(e.id,0L)).reversed().thenComparing(byName);
  if(sort==2)cmp=Comparator.<Entry>comparingLong(e->e.bytes).reversed().thenComparing(byName);
  if(sort==3)cmp=Comparator.<Entry>comparingInt(e->live.containsKey(e.id)?0:1).thenComparing(byName);
  if(sort==4)cmp=Comparator.<Entry>comparingInt(e->e.blocked?0:1).thenComparing(byName);
  if(sort==0)cmp=Comparator.<Entry>comparingInt(e->e.blocked?1:0).thenComparing(byName);
  all.sort(cmp);
 }
 static void bulk(Collection<Entry> rows,Set<String> set,boolean system,int mode){
  for(Entry e:rows){
   if(e.blocked||e.sys&&!system)continue;
   if(mode==0||mode==2&&set.contains(e.id))set.remove(e.id);else set.add(e.id);
  }
 }
 void filter(){
  String term=search.getText().toString().trim().toLowerCase(Locale.ROOT);shown.clear();
  for(Entry e:all)if((tab==2?selection.contains(e.id):e.sys==(tab==1))&&(e.name+" "+e.id).toLowerCase(Locale.ROOT).contains(term))shown.add(e);
  for(int i=0;i<3;i++){
   tabs[i].setTextColor(tab==i?h.blue:h.muted);tabs[i].setBackground(tab==i?h.shape(h.card,10):null);tabs[i].setSelected(tab==i);
  }
  tabs[2].setText("נבחרו ("+selection.size()+")");
  count.setText(selection.size()+" נבחרו");adapter.notifyDataSetChanged();
 }
 TextView link(String name,int color,Runnable r){
  TextView t=h.centered(name,13,color,true);t.setMinimumHeight(h.dp(42));h.pad(t,4,1);h.click(t,r);return t;
 }
 void show(){
  dialog=new Dialog(h,h.dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
  LinearLayout root=h.box(false);root.setGravity(Gravity.TOP);root.setLayoutDirection(1);root.setBackgroundColor(h.bg);h.pad(root,14,2);
  LinearLayout title=h.box(true);h.share(title,h.label("בחירת יישומים",19,h.ink,true));title.addView(link("מיון",h.blue,()->h.choose("מיון לפי",new String[]{"שם","שימוש אחרון","גודל קובץ התקנה","פעילות מזוהה","מוגנים תחילה"},i->{sort=i;order();filter();list.setSelection(0);})));
  title.addView(link("ביטול",h.muted,dialog::dismiss));h.add(root,title,-2,0);
  search=new EditText(h);search.setSingleLine();search.setTextSize(14);search.setHint("חיפוש שם או חבילה");search.setHintTextColor(h.muted);search.setTextColor(h.ink);search.setBackground(h.shape(h.soft,12));h.pad(search,10,5);h.add(root,search,40,1);
  LinearLayout group=h.box(true);group.setBackground(h.shape(h.soft,12));h.pad(group,3,3);h.add(root,group,-2,7);
  for(int i=0;i<3;i++){int n=i;tabs[i]=link(new String[]{"משתמש","מערכת","נבחרו"}[i],h.blue,()->{tab=n;scope.setVisibility(tab==1?0:8);filter();list.setSelection(0);});tabs[i].setMinimumHeight(h.dp(35));h.share(group,tabs[i]);}
  scope=link("",h.blue,()->{
   if(system){system=false;for(Entry e:all)if(e.sys&&!fixed.contains(e.id))selection.remove(e.id);scopeText();filter();}
   else h.confirm("לכלול יישומי מערכת?","ניתן לסמן יישומים אופציונליים בלבד. עצירה עשויה לשבש התראות וסנכרון. רכיבי מערכת חיוניים נשארים מוגנים.",()->{system=true;scopeText();filter();});
  });scopeText();scope.setVisibility(8);h.add(root,scope,-2,0);
  LinearLayout bulk=h.box(true);h.add(root,bulk,-2,0);
  for(int i=0;i<3;i++){int mode=i;TextView action=link(new String[]{"ניקוי בחירה","בחירת הכול","היפוך בחירה"}[i],h.blue,()->{
   if(tab==1&&!system){h.toast("הפעילו בחירת יישומי מערכת תחילה");return;}
   bulk(shown,selection,system,mode);filter();
  });h.share(bulk,action);}
  list=new ListView(h);list.setDivider(null);list.setCacheColorHint(Color.TRANSPARENT);
  adapter=new BaseAdapter(){
   public int getCount(){return shown.size();}
   public Object getItem(int i){return shown.get(i);}
   public long getItemId(int i){return i;}
   public View getView(int i,View old,ViewGroup parent){
    Entry e=shown.get(i);boolean disabled=e.blocked||e.sys&&!system;
    LinearLayout row=h.box(true);h.pad(row,3,4);row.setMinimumHeight(h.dp(51));
    ImageView image=new ImageView(h);row.addView(image,h.dp(32),h.dp(32));
    AppIndex.bind(image,e.id);
    LinearLayout words=h.box(false);h.pad(words,9,0);h.share(row,words);
    TextView label=h.label(e.name,14,disabled?h.muted:h.ink,true);label.setMaxLines(2);h.add(words,label,-2,0);
    String desc=forced.contains(e.id)?"תמיד לסגור":e.blocked?"מוגן · לא ניתן לסמן":live.containsKey(e.id)?"פעילות מזוהה":e.sys?"יישום מערכת אופציונלי":e.id;
    if(sort==1&&!e.blocked)desc=recent.containsKey(e.id)?h.date(recent.get(e.id)):"אין נתוני שימוש";
    if(sort==2&&!e.blocked)desc=h.size(e.bytes);
    TextView detail=h.label(desc,11,h.muted,false);detail.setSingleLine();detail.setEllipsize(TextUtils.TruncateAt.END);h.add(words,detail,-2,0);
    if(e.blocked)row.addView(h.new Glyph("safe",h.muted),h.dp(21),h.dp(21));
    else{
     CheckBox cb=new CheckBox(h);cb.setChecked(selection.contains(e.id));cb.setButtonTintList(ColorStateList.valueOf(disabled?h.muted:h.blue));cb.setClickable(false);cb.setFocusable(false);cb.setEnabled(!disabled);row.addView(cb);
    }
    row.setContentDescription(e.name+" · "+desc+(e.blocked?"":selection.contains(e.id)?" · נבחר":" · לא נבחר"));return row;
   }
  };
  list.setAdapter(adapter);list.setOnItemClickListener((p,v,i,id)->{Entry e=shown.get(i);if(e.blocked){h.toast(forced.contains(e.id)?"תמיד לסגור · ניתן לשנות בכללים":"יישום מוגן");return;}if(e.sys&&!system){h.toast("יש להפעיל בחירת יישומי מערכת");return;}if(!selection.add(e.id))selection.remove(e.id);filter();});
  root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  TextView empty=h.centered("אין יישומים להצגה",14,h.muted,false);root.addView(empty,new LinearLayout.LayoutParams(-1,0,1));list.setEmptyView(empty);
  LinearLayout foot=h.box(true);count=h.label("",14,h.ink,true);h.share(foot,count);foot.addView(h.btn("שמירת הבחירה",true,this::save));h.add(root,foot,-2,4);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){filter();}public void afterTextChanged(Editable e){}});
  filter();dialog.setContentView(root);Window w=dialog.getWindow();w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);dialog.show();w.setLayout(-1,-1);
 }
 void scopeText(){scope.setText(system?"✓ יישומי מערכת מותרים · כיבוי":"הפעלת בחירת יישומי מערכת");}
 void persist(){
  SharedPreferences.Editor ed=h.p.edit();
  if(RamProfiles.kind(h,plan)!=0){
   for(String id:prior)if(!selection.contains(id))ed.remove(key+"in:"+id).putBoolean(key+"out:"+id,true);
   for(String id:selection)if(!prior.contains(id))ed.remove(key+"out:"+id).putBoolean(key+"in:"+id,true);
   prior.clear();prior.addAll(selection);
   ed.putBoolean(key+"system",system).putBoolean(key+"fast",false).apply();return;
  }
  for(String k:h.p.getAll().keySet())if((k.startsWith(key+"in:")||k.startsWith(key+"out:"))&&!fixed.contains(k.substring(k.lastIndexOf(':')+1)))ed.remove(k);
  for(String id:selection)if(!fixed.contains(id))ed.putBoolean(key+"in:"+id,true);
  ed.putBoolean(key+"manual",true).putBoolean(key+"system",system).putBoolean(key+"fast",false).apply();
 }
 void save(){persist();dialog.dismiss();h.editPlan(plan);h.toast("נשמרה הבחירה · "+selection.size()+" יישומים");
 }
}
