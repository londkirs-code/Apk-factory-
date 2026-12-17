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
public class Guide extends android.accessibilityservice.AccessibilityService {
 RamDisplay overlay;
 static volatile Guide active; private StopSession pending;
 protected void onServiceConnected(){active=this;}
 public void onDestroy(){disconnect();super.onDestroy();}
 void clearRecentCards(){
  if(!performGlobalAction(GLOBAL_ACTION_RECENTS)){message("מסך האחרונים אינו זמין");return;}
  new Handler(Looper.getMainLooper()).postDelayed(()->{
   android.view.accessibility.AccessibilityNodeInfo root=getRootInActiveWindow();
   if(root==null){message("יש לסגור ידנית");return;}
   String pkg=String.valueOf(root.getPackageName());
   ResolveInfo home=getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);
   if(!pkg.equals("com.android.systemui")&&(home==null||!pkg.equals(home.activityInfo.packageName))){message("יש לסגור ידנית");return;}
   for(String text:new String[]{"סגירת הכול","סגור הכול","ניקוי הכול","נקה הכל","נקה הכול","סגור הכל","Clear all","Close all"}){
    for(android.view.accessibility.AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByText(text)){
     if(!text.equalsIgnoreCase(String.valueOf(node.getText()))&&!text.equalsIgnoreCase(String.valueOf(node.getContentDescription())))continue;
     String id=node.getViewIdResourceName();
     if(id==null||!(id.contains("clear_all")||id.contains("close_all")||id.contains("dismiss_all")))continue;
     if(node.isVisibleToUser()&&node.isEnabled()&&node.performAction(16)){message("נשלחה בקשת סגירה");return;}
    }
   }
   message("לא זוהה כפתור מתאים. אפשר לסגור ידנית");
  },900);
 }
 void message(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void disconnect(){
  if(active==this)active=null;
  if(overlay!=null){if(overlay.demo)overlay.close();else overlay.hide();}
  StopSession s=pending;pending=null;if(s!=null)s.detached(this);
 }
 void arm(StopSession s){if(pending!=null&&pending!=s)pending.cancel();pending=s;s.poll(this);}
 void disarm(StopSession s){if(pending==s)pending=null;}
 public void onInterrupt(){if(pending!=null)pending.cancel();}
 public boolean onUnbind(Intent i){disconnect();return super.onUnbind(i);}
 public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent e){
  if(pending!=null)pending.poll(this);
 }
}
