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
final class Shortcuts {
 static String[] options(Context c){
  String[] items=new String[5+Plans.count(c)];items[0]="פינוי RAM";items[1]="פינוי מרבי";items[2]="תוכניות פינוי";items[3]="ניקוי אחסון";
  for(int i=0;i<Plans.count(c);i++)items[4+i]=Plans.title(c,i);
  items[items.length-1]="הסתרה";return items;
 }
 static ShortcutInfo item(Context c,int n,int rank){
  String act=n<4?new String[]{"shortcut","plan:1","plans","scan"}[n]:"plan:"+(n-4);
  int color=n>=4?Plans.colors[num(c,Plans.key(n-4)+"color",0)]:Plans.colors[n];
  Bitmap b=Bitmap.createBitmap(144,144,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(b);Paint p=new Paint(3);
  p.setColor(color);canvas.drawCircle(72,72,69,p);p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(64);p.setFakeBoldText(true);
  canvas.drawText(n<4?new String[]{"ϟ","»","≡","⌕"}[n]:options(c)[n].substring(0,1),72,94,p);
  trusted(c,act);
  return new ShortcutInfo.Builder(c,"turbo3_"+n).setRank(rank).setShortLabel(options(c)[n]).setIcon(Icon.createWithBitmap(b)).setIntent(home(c,act).putExtra("localToken",prefs(c).getString("localToken",""))).build();
 }
 static void install(Context c){
  if(SDK_INT<25)return;
  try{
   ShortcutManager sm=c.getSystemService(ShortcutManager.class);
   List<ShortcutInfo> list=new ArrayList<>();int max=options(c).length-1;
   for(int i=0;i<4&&list.size()<sm.getMaxShortcutCountPerActivity();i++){int n=num(c,"slot"+i,i);if(n>=0&&n<max)list.add(item(c,n,i));}
   if(sm.setDynamicShortcuts(list))prefs(c).edit().putInt("shortcutBuild",BuildConfig.VERSION_CODE).apply();
  }catch(Exception ignored){}
 }
}
