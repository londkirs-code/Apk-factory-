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
import android.appwidget.*;
public class Widgets extends AppWidgetProvider {
 public static class Mini extends Widgets{}
 public static class Strip extends Widgets{}
 public static class Ram extends Widgets{}
 public static class Wide extends Widgets{}
 public static class Both extends Widgets{}
 public static class Personal extends Widgets{}
 public static class Disk extends Widgets{}
 static final Class<?>[] types={Mini.class,Strip.class,Ram.class,Wide.class,Both.class,Personal.class,Disk.class};
 static final String[] names={"פינוי מהיר · 1×1","זיכרון זמין · 2×1","מצב זיכרון · 2×2","פס מדדים · 4×1","טורבו משולב · 4×2","תוכנית אישית · 1×1","אחסון"};
 static int plan(Context c,int id){return num(c,"plan.w"+id,Plans.current(c,"widget"));}
 static void refresh(Context c){refresh(c,ram(c));}
 static void refresh(Context c,ActivityManager.MemoryInfo m){
  AppWidgetManager manager=AppWidgetManager.getInstance(c);
  for(int i=0;i<types.length;i++)for(int id:manager.getAppWidgetIds(new ComponentName(c,types[i])))draw(c,manager,i,id,m);
 }
 static RemoteViews preview(Context c,int i){return render(c,i,-1,ram(c),i==1||i==3,i==0||i==5);}
 static void draw(Context c,AppWidgetManager manager,int i,int id,ActivityManager.MemoryInfo m){
  Bundle opts=manager.getAppWidgetOptions(id);
  int w=opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,100),h=opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,100);
  boolean wide=i==1||i==3||h<100&&w>=105;
  RemoteViews v=render(c,i,id,m,wide,!wide&&(h<92||w<72));
  manager.updateAppWidget(id,v);
 }
 static RemoteViews render(Context c,int i,int id,ActivityManager.MemoryInfo m,boolean wide,boolean mini){
  String k="w"+id;boolean disk=i==6;
  long available=disk?root().getUsableSpace():m.availMem;
  int pct=percent(available,disk?root().getTotalSpace():m.totalMem),mode=num(c,k+"bg",0);
  boolean light=mode==1;int fg=light?0xff102751:-1;
  Bitmap bitmap=Bitmap.createBitmap(160,160,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);Paint a=new Paint(3);
  a.setStrokeWidth(12);a.setStyle(Paint.Style.STROKE);a.setColor(light?0xffdae5fa:0xff365481);canvas.drawCircle(80,80,68,a);
  a.setColor(Pulse.tone(pct,false,!light));a.setStrokeCap(Paint.Cap.ROUND);canvas.drawArc(12,12,148,148,-90,pct*3.6f,false,a);
  a.setStyle(Paint.Style.FILL);a.setTextAlign(Paint.Align.CENTER);a.setColor(fg);a.setFakeBoldText(true);
  String metric=on(c,k+"free")?size(available):pct+"%";a.setTextSize(metric.length()>4?23:39);
  if(i==5){metric=Plans.title(c,plan(c,id));a.setTextSize(30);}
  if(a.measureText(metric)>116)a.setTextSize(116*a.getTextSize()/a.measureText(metric));
  canvas.drawText(metric,80,80-(a.descent()+a.ascent())/2,a);
  RemoteViews v=new RemoteViews(c.getPackageName(),wide?R.layout.strip:R.layout.widget);
  int alpha=num(c,k+"alpha",100)*255/100;
  v.setInt(R.id.widget,"setBackgroundColor",mode==2?0:((alpha<<24)|(light?0xeff5ff:0x122854)));
  v.setImageViewBitmap(R.id.ring,bitmap);
  String time=Plans.stamp(),title=(disk?"אחסון":i==5?Plans.title(c,plan(c,id)):"RAM")+" · "+size(available);
  String detail=i==3||i==4?"אחסון "+size(root().getUsableSpace())+" · סוללה "+level(battery(c))+"%":disk?"סריקה":Plans.title(c,plan(c,id));
  if(i==2&&prefs(c).contains("lastDelta"))detail+=" · "+prefs(c).getString("lastDelta","");
  v.setContentDescription(R.id.ring,title+" · "+pct+"% בשימוש · "+time);
  v.setTextViewText(R.id.value,title);v.setTextViewText(R.id.detail,detail+" · "+time);
  for(int view:new int[]{R.id.value,R.id.detail}){v.setViewVisibility(view,mini?8:0);v.setTextColor(view,view==R.id.value?fg:light?0xff415275:0xffc8daff);}
  if(id>=0){
   String act=new String[]{disk?"scan":"widget:"+id,"plans","home","refresh"}[num(c,k+"action",0)];
   v.setOnClickPendingIntent(R.id.widget,trusted(c,act));if(i==4)v.setOnClickPendingIntent(R.id.detail,tap(c,"plans"));
  }
  return v;
 }
 public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
  ActivityManager.MemoryInfo m=ram(c);for(int id:ids)draw(c,manager,Arrays.asList(types).indexOf(getClass()),id,m);
 }
 public void onDeleted(Context c,int[] ids){
  for(int id:ids){SharedPreferences.Editor e=prefs(c).edit().remove("plan.w"+id);for(String suffix:new String[]{"bg","alpha","action","free"})e.remove("w"+id+suffix);e.apply();}
 }
 public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){onUpdate(c,m,new int[]{id});}
}
