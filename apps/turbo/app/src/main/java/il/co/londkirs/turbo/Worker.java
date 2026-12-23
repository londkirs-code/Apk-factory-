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
public class Worker extends IWorker.Stub {
 public Worker(){}
 public String profileStats(boolean tasks,int user){return ProfileStats.probe(tasks,user,false);}
 public void destroy(){System.exit(0);}
 public int perform(String pkg,int mode){
  if(pkg==null||!pkg.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")||pkg.equals("il.co.londkirs.turbo"))return -1;
  String[] args=mode==1?new String[]{"pm","clear","--cache-only","--user","current",pkg}:new String[]{"am","force-stop","--user","current",pkg};
  try{ProcessBuilder b=new ProcessBuilder(args).redirectErrorStream(true);
   java.lang.Process p=b.start(); BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream()));String line;boolean ok=mode==0;
   while((line=in.readLine())!=null){if(line.contains("Success"))ok=true;if(line.contains("Error")||line.contains("Exception"))return -1;}
   return p.waitFor()==0&&ok?0:-1;
  }catch(Exception e){return -1;}
 }
}
