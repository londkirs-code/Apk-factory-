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
 static volatile Guide active; static long until;
 protected void onServiceConnected(){active=this;}
 public void onDestroy(){active=null;super.onDestroy();}
 public void onInterrupt(){until=0;}
 public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent e){
  if(SystemClock.elapsedRealtime()>until)return;
  android.view.accessibility.AccessibilityNodeInfo root=getRootInActiveWindow();
  if(root==null)return;
  for(String label:new String[]{"אלץ עצירה","אילוץ עצירה","כפה עצירה","Force stop"})
   for(android.view.accessibility.AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByText(label))
    if(n.isEnabled()&&label.equalsIgnoreCase(String.valueOf(n.getText()))){until=0;n.performAction(64);return;}
 }
}
