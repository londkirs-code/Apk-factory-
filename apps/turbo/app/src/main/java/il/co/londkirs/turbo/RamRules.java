package il.co.londkirs.turbo;

import android.content.*;
import android.app.Dialog;
import android.view.*;
import android.widget.*;
import android.text.*;
import java.util.*;
import static il.co.londkirs.turbo.Core.*;

/** Global rules precede profile rules. Device and live activity protections remain independent. */
final class RamRules {
 static final int KEEP=-1,DEFAULT=0,INCLUDE=1;
 static String key(int p,int state){
  if(p<0)return state==KEEP?"lock:":"always:";
  return Plans.key(p)+(state==KEEP?"keep:":"force:");
 }
 static int local(Context c,int p,String id){
  return on(c,key(p,KEEP)+id)?KEEP:on(c,key(p,INCLUDE)+id)?INCLUDE:DEFAULT;
 }
 static int resolve(Context c,int p,String id){
  int g=local(c,-1,id);
  return g!=DEFAULT||p<0?g:local(c,p,id);
 }
 static void put(Context c,int p,String id,int state){
  SharedPreferences.Editor ed=prefs(c).edit();
  for(int v:new int[]{KEEP,INCLUDE}){
   String k=key(p,v)+id;if(state==v)ed.putBoolean(k,true);else ed.remove(k);
  }
  ed.apply();
 }
 static String counts(Context c,int p){
  int protect=0,include=0;
  String keep=key(p,KEEP),force=key(p,INCLUDE);
  for(Map.Entry<String,?> e:prefs(c).getAll().entrySet())if(Boolean.TRUE.equals(e.getValue())){
   if(e.getKey().startsWith(keep))protect++;
   if(e.getKey().startsWith(force))include++;
  }
  return "מוגנים "+protect+" · תמיד לסגור "+include;
 }
 static void apply(Context c,int plan,Set<String> ids){
  String local=key(plan,INCLUDE),global=key(-1,INCLUDE);
  for(Map.Entry<String,?> e:prefs(c).getAll().entrySet()){
   String k=e.getKey();if(!Boolean.TRUE.equals(e.getValue()))continue;
   if(k.startsWith(local))ids.add(k.substring(local.length()));
   if(k.startsWith(global))ids.add(k.substring(global.length()));
  }
  ids.removeIf(id->resolve(c,plan,id)==KEEP);
 }
 final Home h;final int scope;final Runnable back;
 final List<String> all=new ArrayList<>(),shown=new ArrayList<>();
 final Set<String> blocked=new HashSet<>();
 AppIndex index;
 EditText search;
 BaseAdapter adapter;
 int filter;
 final TextView[] tabs=new TextView[3];
 RamRules(Home h,int scope,Runnable back){this.h=h;this.scope=scope;this.back=back;}
 void open(){
  h.start(scope<0?"כללים כלליים":h.planName(scope),back);
  h.action("סיום",back);
  h.note(scope<0?"חל על כל הפרופילים, גם בווידג׳טים. הכלל הכללי קודם לכלל האישי.":"הבחירה חלה רק בפרופיל הזה. כללים כלליים קודמים לה.");
  h.note("תמיד לסגור גובר על שימוש אחרון. יישומים חיוניים ופעילות מוגנת נשארים מוגנים. הקשה חוזרת מבטלת כלל.");
  h.async("טוען יישומים…",()->{
   index=AppIndex.get(h);
   for(String id:index.labels.keySet()){
    if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
    boolean system=index.system.contains(id);
    if(system&&!optionalApp(id)&&local(h,scope,id)==DEFAULT)continue;
    if(locked(h,id,true))blocked.add(id);
    all.add(id);
   }
   java.text.Collator order=java.text.Collator.getInstance(new Locale("he"));
   all.sort((a,b)->order.compare(index.labels.get(a),index.labels.get(b)));
   return all;
  },ignored->show());
 }
 void show(){
  search=new EditText(h);search.setSingleLine();search.setHint("חיפוש יישום או חבילה");search.setTextColor(h.ink);search.setHintTextColor(h.muted);
  search.setTextSize(14);search.setBackground(h.shape(h.soft,12));h.pad(search,10,3);h.add(h.page,search,44,5);
  LinearLayout strip=h.box(true);h.add(h.page,strip,-2,3);
  for(int i=0;i<3;i++){
   int n=i;tabs[i]=h.btn("",false,()->{filter=n;refresh();});tabs[i].setTextSize(12);h.pad(tabs[i],1,2);h.share(strip,tabs[i]);
  }
  ListView list=new ListView(h);list.setDivider(null);list.setNestedScrollingEnabled(true);
  adapter=new BaseAdapter(){
   public int getCount(){return shown.size();}
   public Object getItem(int pos){return shown.get(pos);}
   public long getItemId(int pos){return pos;}
   public View getView(int pos,View old,ViewGroup parent){
    String id=shown.get(pos),name=index.labels.get(id);int rule=local(h,scope,id),global=local(h,-1,id);
    LinearLayout row=h.box(true);row.setMinimumHeight(h.dp(55));
    ImageView image=new ImageView(h);row.addView(image,h.dp(28),h.dp(28));AppIndex.bind(image,id);
    LinearLayout label=h.box(false);h.pad(label,6,2);h.share(row,label);
    h.add(label,h.label(name,14,h.ink,true),-2,0);
    boolean inherited=scope>=0&&global!=DEFAULT;
    if(inherited||blocked.contains(id)&&global!=KEEP){
     String text=inherited?(global==KEEP?"מוגן בכל הפרופילים":"סגירה בכל הפרופילים"):"מוגן במכשיר";
     h.add(label,h.label(text,12,h.muted,false),-2,0);
     if(inherited)row.addView(h.btn("כללי",false,()->new RamRules(h,-1,thisEditor()).open()));
     else if(rule!=DEFAULT)row.addView(h.btn("איפוס",false,()->{put(h,scope,id,DEFAULT);refresh();}));
     return row;
    }
    if(index.system.contains(id))h.add(label,h.label("יישום מערכת",11,h.muted,false),-2,0);
    for(int state:new int[]{KEEP,INCLUDE}){
     boolean selected=rule==state;
     String title=state==KEEP?"להגן":"לסגור";
     TextView btn=h.btn((selected?"✓ ":"")+title,false,()->{
      if(state==INCLUDE&&!selected&&locked(h,id,true)){h.toast("יש להסיר תחילה את ההגנה");return;}
      put(h,scope,id,selected?DEFAULT:state);if(scope<0&&selected&&state==KEEP&&!locked(h,id,true))blocked.remove(id);refresh();
     });
     btn.setTextSize(13);btn.setSelected(selected);btn.setContentDescription(name+" · "+(state==KEEP?"תמיד להגן":"תמיד לסגור")+(selected?" · נבחר":""));
     if(selected){btn.setBackground(h.shape(h.soft,13));btn.setTextColor(state==KEEP?h.green:h.blue);}
     row.addView(btn);
    }
    return row;
   }
  };
  list.setAdapter(adapter);
  h.add(h.page,list,Math.max(260,h.getResources().getConfiguration().screenHeightDp-265),0);
  TextView empty=h.centered("אין יישומים ברשימה",14,h.muted,false);h.add(h.page,empty,58,0);list.setEmptyView(empty);
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){refresh();list.setSelection(0);}
   public void afterTextChanged(Editable e){}
  });refresh();
 }
 Runnable thisEditor(){return ()->new RamRules(h,scope,back).open();}
 void refresh(){
  shown.clear();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
  int kept=0,forced=0;
  for(String id:all){
   int v=local(h,scope,id);
   if(v==KEEP)kept++;if(v==INCLUDE)forced++;
   if(filter==1&&v!=KEEP||filter==2&&v!=INCLUDE)continue;
   if((index.labels.get(id)+" "+id).toLowerCase(Locale.ROOT).contains(q))shown.add(id);
  }
  String[] names={"הכול","מוגנים "+kept,"לסגור "+forced};
  for(int i=0;i<3;i++){tabs[i].setText(names[i]);tabs[i].setBackground(i==filter?h.shape(h.soft,12):null);}
  adapter.notifyDataSetChanged();
 }
}
