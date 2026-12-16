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
import android.database.sqlite.*;
import android.database.Cursor;

final class Journal extends SQLiteOpenHelper {
 static final long DAY=86400000L;
 static volatile Journal instance;
 static synchronized Journal get(Context c){
  if(instance==null)instance=new Journal(c.getApplicationContext());return instance;
 }
 private Journal(Context c){super(c,"turbo-local.db",null,1);}
 public void onCreate(SQLiteDatabase db){
  db.execSQL("CREATE TABLE events(t INTEGER,kind TEXT,detail TEXT,amount INTEGER)");
  db.execSQL("CREATE TABLE samples(t INTEGER,battery INTEGER,ram INTEGER,disk INTEGER,temp INTEGER,plug INTEGER)");
 }
 public void onUpgrade(SQLiteDatabase db,int a,int b){}
 static void log(Context c,String kind,String detail,long n){
  try{
   SQLiteDatabase db=get(c).getWritableDatabase();
   db.execSQL("INSERT INTO events VALUES(?,?,?,?)",new Object[]{now(),kind,detail,n});
   db.execSQL("DELETE FROM events WHERE rowid <= (SELECT max(rowid)-5000 FROM events)");
  }catch(RuntimeException ignored){}
 }
 static void error(Context c,String stage,Throwable ex){log(c,"תקלה",stage+" · "+ex.getClass().getSimpleName(),0);}
 static void sample(Context c){
  sample(c,battery(c),ram(c));}
 static void sample(Context c,Intent b,ActivityManager.MemoryInfo m){long time=now();
  SQLiteDatabase db=get(c).getWritableDatabase();
  db.execSQL("INSERT INTO samples SELECT ?,?,?,?,?,? WHERE NOT EXISTS (SELECT 1 FROM samples WHERE t>?)",new Object[]{time,level(b),percent(m.availMem,m.totalMem),root().getUsableSpace(),b.getIntExtra("temperature",0),b.getIntExtra("plugged",0)>0?1:0,time-55000});
  db.delete("samples","t<? OR t>?",new String[]{""+(time-8*DAY),""+time});
 }
 List<long[]> samples(long duration){
  List<long[]> rows=new ArrayList<>();
  try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM samples WHERE t>=? ORDER BY t",new String[]{""+(now()-duration)})){
   while(c.moveToNext()){long[] a=new long[6];for(int j=0;j<6;j++)a[j]=c.getLong(j);rows.add(a);}
  }return rows;
 }
 static long estimate(List<long[]> rows,boolean charging){
  if(rows.size()<2)return -1;
  long[] end=rows.get(rows.size()-1),start=end;
  if(end[1]<0||end[1]>100||end[5]!=(charging?1:0)||now()-end[0]>600000)return -1;
  for(int i=rows.size()-2;i>=0;i--){long[] a=rows.get(i);
   if(a[5]!=end[5]||start[0]-a[0]>600000||end[0]-a[0]>3*3600000L||a[1]<0)break;start=a;
  }
  long delta=(end[1]-start[1])*(charging?1:-1);
  return delta<2||end[0]-start[0]<600000?-1:(end[0]-start[0])*(charging?100-end[1]:end[1])/delta;
 }
 long total(String kind,long since){
  try(Cursor c=getReadableDatabase().rawQuery("SELECT sum(amount) FROM events WHERE kind=? AND t>=?",new String[]{kind,""+since})){return c.moveToFirst()?c.getLong(0):0;}
 }
 List<String[]> events(boolean errors){
  List<String[]> result=new ArrayList<>();
  try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM events "+(errors?"WHERE kind='תקלה'":"")+" ORDER BY rowid DESC LIMIT 500",null)){
   while(c.moveToNext())result.add(new String[]{date(c.getLong(0)),c.getString(1),c.getString(2)});
  }return result;
 }
}
