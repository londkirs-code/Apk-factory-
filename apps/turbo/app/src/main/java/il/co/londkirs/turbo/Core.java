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
class Core {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("turbo",0);}
 static boolean on(Context c,String k){return prefs(c).getBoolean(k,false);}
 static void set(Context c,String k,boolean v){prefs(c).edit().putBoolean(k,v).apply();}
 static int num(Context c,String k,int d){return prefs(c).getInt(k,d);}
 static long now(){return System.currentTimeMillis();}
 static String date(long t){return t<=0?"—":new SimpleDateFormat("dd/MM · HH:mm",Locale.US).format(new Date(t));}
 static String size(long b){if(b<0)return "—";double v=b;int i=0;while(v>=1024&&i<4){v/=1024;i++;}return String.format(Locale.US,i<2?"%.0f %s":"%.1f %s",v,new String[]{"B","KB","MB","GB","TB"}[i]);}
 static File root(){return Environment.getExternalStorageDirectory();}
 static boolean storage(Context c){
  // A user profile can temporarily have no attached primary volume.
  try{
   if(SDK_INT>=30)return Environment.isExternalStorageManager();
   return c.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE")==PackageManager.PERMISSION_GRANTED;
  }catch(IndexOutOfBoundsException | SecurityException | IllegalStateException unavailable){
   return false;
  }
 }
 static boolean usage(Context c){return c.getSystemService(AppOpsManager.class).checkOpNoThrow("android:get_usage_stats",android.os.Process.myUid(),c.getPackageName())==0;}
 static ActivityManager.MemoryInfo ram(Context c){ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();c.getSystemService(ActivityManager.class).getMemoryInfo(m);return m;}
 static int percent(long free,long total){return total<=0?0:(int)(100-100*free/total);}
 static Intent battery(Context c){Intent i=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));return i==null?new Intent():i;}
 static int level(Intent b){return b.getIntExtra("level",-1)*100/Math.max(1,b.getIntExtra("scale",100));}
 static String heat(Intent b){int t=b.getIntExtra("temperature",0);return t==0?"—":(t/10f)+"°";}
 static PendingIntent trusted(Context c,String action){
  SharedPreferences p=prefs(c);
  synchronized(Core.class){
   if(!p.contains("localToken"))p.edit().putString("localToken",UUID.randomUUID().toString()).apply();
  }
  return PendingIntent.getActivity(c,101,home(c,action).putExtra("localToken",p.getString("localToken","")),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static Intent home(Context c,String a){return new Intent(c,Home.class).setAction(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);}
 static PendingIntent tap(Context c,String a){return PendingIntent.getActivity(c,0,home(c,a),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static volatile IWorker shell;
 static boolean authorized(){try{return rikka.shizuku.Shizuku.pingBinder()&&rikka.shizuku.Shizuku.checkSelfPermission()==0;}catch(Throwable e){return false;}}
 static void bind(Context c){
  if(!authorized()||shell!=null&&shell.asBinder().isBinderAlive())return;
  try{rikka.shizuku.Shizuku.bindUserService(new rikka.shizuku.Shizuku.UserServiceArgs(new ComponentName(c,Worker.class)).daemon(false).processNameSuffix("turbo").version(2),connection);}catch(Throwable ignored){}
 }
 static final ServiceConnection connection=new ServiceConnection(){
 public void onServiceConnected(ComponentName c,IBinder b){shell=IWorker.Stub.asInterface(b);}
 public void onServiceDisconnected(ComponentName c){shell=null;}};
 static boolean locked(Context c,String p){return locked(c,p,false);}
 static boolean systemApp(ApplicationInfo a){return (a.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;}
 static boolean optionalApp(String id){
  switch(id){
   case "com.android.calculator2":case "com.google.android.calculator":case "com.android.calculator":
   case "com.android.gallery3d":case "com.google.android.apps.photos":case "com.android.fmradio":
   case "com.android.music":case "com.google.android.apps.youtube.music":case "com.google.android.youtube":
   case "com.android.soundrecorder":case "com.google.android.apps.books":case "com.android.dreams.basic":
   case "com.android.browser":case "com.android.chrome":case "com.android.email":case "com.google.android.gm":
   case "com.android.calendar":case "com.google.android.calendar":case "com.google.android.apps.maps":return true;
   default:return false;
  }
 }
 static boolean locked(Context c,String p,boolean allowOptional){
  if(p.equals(c.getPackageName())||p.equals("moe.shizuku.privileged.api")||on(c,"lock:"+p))return true;
  try{PackageManager pm=c.getPackageManager();ApplicationInfo a=pm.getApplicationInfo(p,0);
   if(a.uid%100000<10000||(a.flags&ApplicationInfo.FLAG_PERSISTENT)!=0)return true;
   if(systemApp(a)&&(!allowOptional||!optionalApp(p)||pm.getLaunchIntentForPackage(p)==null))return true;
   if(c.getSystemService(android.app.admin.DevicePolicyManager.class).isDeviceOwnerApp(p)||c.getSystemService(android.app.admin.DevicePolicyManager.class).isProfileOwnerApp(p))return true;
   if(prefs(c).getLong("until:"+p,0)>now())return true;
   String services=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
   if(services!=null)for(String service:services.split(":"))if(service.startsWith(p+"/"))return true;
   String ime=Settings.Secure.getString(c.getContentResolver(),"default_input_method");
   ResolveInfo launcher=pm.resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),65536);
   return (ime!=null&&ime.startsWith(p+"/"))||(launcher!=null&&launcher.activityInfo.packageName.equals(p))||p.equals(android.provider.Telephony.Sms.getDefaultSmsPackage(c))||p.equals(c.getSystemService(android.telecom.TelecomManager.class).getDefaultDialerPackage());
  }catch(Exception e){return true;}
 }
 static String boost(Context c,Collection<String> targets,boolean hard){return Engine.run(c,targets,hard,false,false,"בוסט").text();}
 static List<String> selected(Context c){
  List<String> a=new ArrayList<>();for(String k:prefs(c).getAll().keySet())if(k.startsWith("pick:")&&on(c,k))a.add(k.substring(5));return a;
 }
}
