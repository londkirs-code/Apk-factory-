package il.co.londkirs.amud;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.view.View;
import android.widget.RemoteViews;
import org.json.*;
import java.util.*;
import static il.co.londkirs.amud.Study.*;

public class DailyWidget extends AppWidgetProvider {
 static final String NEXT="il.co.londkirs.amud.NEXT", OPEN="il.co.londkirs.amud.OPEN";
 static class Entry {
  final Study.Schedule plan;
  final int track,first;
  final boolean route;
  final String name,origin;
  Entry(Study s,int b,int t,boolean r,JSONObject cfg,long day){
   track=t;route=r;first=r?0:cfg.optInt("first");
   plan=s.new Schedule(b,r,day,cfg);
   origin=label(s.ref(b,first/2));
   String custom=cfg.optString("title","").trim();
   name=r?"מסלול רציף":s.name(b)+(custom.isEmpty()?"":" · "+custom);
  }
  String status(){
   int n=plan.to-plan.from,k=plan.progress();
   if(n==0)return plan.from<plan.total?"מתחילים בקרוב":"סוף התכנון";
   if(k==n)return "הושלם להיום";
   return k==0?"טרם נלמד היום":"הושלמו "+(k*100/n)+"% מהיעד היומי";
  }
 }
 static List<Entry> entries(Study s){
  List<Entry> out=new ArrayList<>();long now=today();
  JSONArray t=s.state.optJSONArray("tracks"),q=s.state.optJSONArray("route");
  if(t!=null)for(int i=0;i<t.length();i++){
   JSONObject c=t.optJSONObject(i);out.add(new Entry(s,c.optInt("trackBook"),i,false,c,now));
  }
  for(int i=0;i<N;i++)if(s.cfg(i).has("start"))out.add(new Entry(s,i,-1,false,s.cfg(i),now));
  if(q!=null&&q.length()>0&&s.state.has("day"))out.add(new Entry(s,0,-1,true,s.state,now));
  return out;
 }
 static RemoteViews render(Context c,List<Entry> list,int id,int index){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.daily);
  int flags=PendingIntent.FLAG_UPDATE_CURRENT|0x04000000;
  Intent open=new Intent(c,Main.class).setAction(OPEN).putExtra("position",index).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  v.setOnClickPendingIntent(R.id.open_daily,PendingIntent.getActivity(c,id,open,flags));
  v.setViewVisibility(R.id.cycle,list.size()>1?View.VISIBLE:View.GONE);
  if(list.size()>1){
   Intent next=new Intent(c,DailyWidget.class).setAction(NEXT).putExtra("widget",id);
   v.setOnClickPendingIntent(R.id.cycle,PendingIntent.getBroadcast(c,id,next,flags));
   v.setTextViewText(R.id.cycle,"‹  "+(index+1)+" / "+list.size());
  }
  Entry e=list.isEmpty()?null:list.get(index);
  v.setTextViewText(R.id.name,e==null?"עמוד יומי":e.name+(e.track>=0?" · מ־"+e.origin:""));
  v.setTextViewText(R.id.range,e==null?"לחצו ליצירת מסלול לימוד":"היום · "+e.plan.range());
  v.setTextViewText(R.id.status,jewish(today())+(e==null?"":"  ·  "+e.status()));
  v.setProgressBar(R.id.bar,e==null?1:Math.max(1,e.plan.to-e.plan.from),e==null?0:e.plan.progress(),false);
  return v;
 }
 static void sync(Context c,Study current,int next){
  try{
   AppWidgetManager manager=AppWidgetManager.getInstance(c);
   int[] ids=manager.getAppWidgetIds(new ComponentName(c,DailyWidget.class));
   if(ids.length==0)return;
   SharedPreferences prefs=c.getSharedPreferences("amud",0);
   if(current==null)current=new Study(read(c.getAssets().open("index.json")),new JSONObject(prefs.getString("db","{}")));
   List<Entry> list=entries(current);
   for(int id:ids){
    String key="widget-"+id;
    int pos=(prefs.getInt(key,0)+(id==next?1:0))%Math.max(1,list.size());
    if(pos!=prefs.getInt(key,0))prefs.edit().putInt(key,pos).apply();
    manager.updateAppWidget(id,render(c,list,id,pos));
   }
  }catch(Exception ex){android.util.Log.e("Amud","Widget update failed",ex);}
 }
 public void onReceive(Context c,Intent i){
  super.onReceive(c,i);
  String action=i.getAction();
  if(NEXT.equals(action)||Intent.ACTION_DATE_CHANGED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action))
   sync(c,null,NEXT.equals(action)?i.getIntExtra("widget",-1):-1);
 }
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){sync(c,null,-1);}
 public void onDeleted(Context c,int[] ids){for(int id:ids)c.getSharedPreferences("amud",0).edit().remove("widget-"+id).apply();}
}
