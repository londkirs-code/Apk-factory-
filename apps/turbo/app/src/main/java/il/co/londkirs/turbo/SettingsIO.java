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
import org.json.JSONObject;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import static il.co.londkirs.turbo.Fileset.version;
final class SettingsIO {
 static final String URL_BASE="https://raw.githubusercontent.com/londkirs-code/Apk-factory-/main/downloads/turbo/";
 static final Map<String,Integer> limit=new HashMap<>();
 static final Set<String> flags=new HashSet<>(Arrays.asList("lite","warm","slow","watch","cacheBoost","float"));
 static{
  for(String k:Monitor.keys){flags.add(k);limit.put(k+"Act",Monitor.actions.length-1);}
  String[] params={"font","theme","accent","mode","offM","lowB","free","ram","time","temp","target","expiry","age","mb","recent","wait"};
  int[] limits={130,2,3,3,60,100,100,100,1439,80,100,365,3650,5000,1440,1440};
  for(int j=0;j<params.length;j++)limit.put(params[j],limits[j]);
 }
 static boolean option(String k){return flags.contains(k)||limit.containsKey(k)||k.matches("(pick|lock|always):[a-zA-Z0-9._]+");}
 static String backup(SharedPreferences p)throws Exception{
  JSONObject data=new JSONObject();data.put("schema","turbo-2");
  for(Map.Entry<String,?> e:p.getAll().entrySet())if(option(e.getKey()))data.put(e.getKey(),e.getValue());return data.toString(2);
 }
 static String readText(InputStream in)throws IOException{
  ByteArrayOutputStream o=new ByteArrayOutputStream();pump(in,o,512*1024);return o.toString("UTF-8");
 }
 static Map<String,Object> read(InputStream in)throws Exception{
  JSONObject obj=new JSONObject(readText(in));if(!"turbo-2".equals(obj.getString("schema")))throw new IOException();
  Map<String,Object> result=new HashMap<>();Iterator<String> it=obj.keys();
  while(it.hasNext()){
   String k=it.next();if(!option(k))continue;Object v=obj.get(k);
   if(limit.containsKey(k)){
    if(!(v instanceof Integer)||(Integer)v<0||(Integer)v>limit.get(k)||k.equals("font")&&(Integer)v<80||k.equals("wait")&&(Integer)v<5)throw new IOException();
   }else if(!(v instanceof Boolean))throw new IOException();
   result.put(k,v);
  }return result;
 }
 static void pump(InputStream in,OutputStream out,long limit)throws IOException{
  byte[] buf=new byte[32768];int n;long len=0;
  while((n=in.read(buf))!=-1){len+=n;if(len>limit||Thread.currentThread().isInterrupted())throw new IOException();out.write(buf,0,n);}
 }
 static InputStream get(String file)throws IOException{
  HttpsURLConnection c=(HttpsURLConnection)new URL(URL_BASE+file).openConnection();
  c.setUseCaches(false);c.setConnectTimeout(15000);c.setReadTimeout(25000);c.setInstanceFollowRedirects(false);
  if(c.getResponseCode()!=200)throw new IOException();return c.getInputStream();
 }
 static String latest(Context c)throws Exception{
  try(InputStream in=get("README.md")){
   java.util.regex.Matcher m=java.util.regex.Pattern.compile("versionName ([^,]+), versionCode ([0-9]+)").matcher(readText(in));if(!m.find())throw new IOException();
   return Long.parseLong(m.group(2))>version(c.getPackageManager().getPackageInfo(c.getPackageName(),0))?m.group(1):null;
  }
 }
 static File download(Home h)throws Exception{
  File f=h.shareFile("update-"+UUID.randomUUID()+".apk");boolean ok=false;
  try{
   try(InputStream in=get("app.apk");OutputStream out=new FileOutputStream(f)){pump(in,out,100L*1024*1024);}
   PackageManager pm=h.getPackageManager();PackageInfo current=pm.getPackageInfo(h.getPackageName(),64),next=pm.getPackageArchiveInfo(f.getPath(),64);
   if(next==null||!current.packageName.equals(next.packageName)||version(next)<=version(current)||next.signatures==null||next.signatures.length==0||!Arrays.equals(current.signatures,next.signatures))throw new SecurityException();
   ok=true;return f;
  }finally{if(!ok)f.delete();}
 }
}
