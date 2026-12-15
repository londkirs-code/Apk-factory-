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
 public static class Ram extends Widgets {}
 public static class Disk extends Widgets {}
 public static class Both extends Widgets {}
 static void refresh(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(Widgets w:new Widgets[]{new Ram(),new Disk(),new Both()})w.onUpdate(c,m,m.getAppWidgetIds(new ComponentName(c,w.getClass())));}
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){
  if(ids.length==0)return;
  ActivityManager.MemoryInfo info=ram(c);boolean disk=this instanceof Disk;int n=disk?percent(root().getUsableSpace(),root().getTotalSpace()):percent(info.availMem,info.totalMem);
  Bitmap bitmap=Bitmap.createBitmap(160,160,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);Paint a=new Paint(3);a.setStrokeWidth(12);a.setStyle(Paint.Style.STROKE);a.setColor(0xff365481);canvas.drawCircle(80,80,68,a);a.setColor(Pulse.tone(n,false,true));a.setStrokeCap(Paint.Cap.ROUND);canvas.drawArc(12,12,148,148,-90,n*3.6f,false,a);a.setStyle(Paint.Style.FILL);a.setTextSize(38);a.setTextAlign(Paint.Align.CENTER);a.setColor(-1);canvas.drawText(n+"%",80,94,a);
  for(int id:ids){
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
   boolean large=m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,90)>=100;
   v.setImageViewBitmap(R.id.ring,bitmap);
   v.setContentDescription(R.id.ring,(disk?"אחסון":"RAM")+" בשימוש "+n+"%");
   v.setTextViewText(R.id.value,disk?"אחסון":"זיכרון RAM");
   v.setTextViewText(R.id.detail,this instanceof Both?"אחסון פנוי ⁦"+size(root().getUsableSpace())+"⁩ · סוללה "+level(battery(c))+"%":"פנוי ⁦"+size(disk?root().getUsableSpace():info.availMem)+"⁩");
   v.setViewVisibility(R.id.detail,large||this instanceof Both?0:8);
   v.setOnClickPendingIntent(R.id.widget,tap(c,disk?"scan":"boost"));if(this instanceof Both)v.setOnClickPendingIntent(R.id.detail,tap(c,"scan"));
   m.updateAppWidget(id,v);
  }
 }
 public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){onUpdate(c,m,new int[]{id});}
}
