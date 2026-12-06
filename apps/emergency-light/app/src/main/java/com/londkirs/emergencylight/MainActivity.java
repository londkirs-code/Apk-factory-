package com.londkirs.emergencylight;

import android.Manifest;
import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import android.widget.Toast;
import org.json.*;

public class MainActivity extends Activity {
    private WebView web;
    private static final int HOME=2, CAMERA=3, OVERLAY=4, NOTICES=5, BATTERY=6, SETTINGS_PAGE=7, PROMPT=8;
    private int page;
    private String pending;
    private boolean firstTap,connected,loaded;
    private final BroadcastReceiver changes=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            if(Intent.ACTION_BATTERY_CHANGED.equals(i.getAction()))connected=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
            paint();
        }
    };
    public void onCreate(Bundle b){
        super.onCreate(b);
        page=getPreferences(0).getBoolean("guided11",false)?HOME:0;
        firstTap=this instanceof ControlActivity;
        if(b!=null){page=b.getInt("page");firstTap=b.getBoolean("tap");pending=b.getString("pending");}
        web=new WebView(this);
        web.setBackgroundColor(0xff0b222c);
        getWindow().setStatusBarColor(0xff0b222c);
        getWindow().setNavigationBarColor(0xff0b222c);
        if(Build.VERSION.SDK_INT>=35)web.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets s=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(s.left,s.top,s.right,s.bottom);return i;
        });
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient(){
            public void onPageFinished(WebView v,String url){loaded=true;paint();}
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                Uri uri=r.getUrl();
                if(r.isForMainFrame() && "control".equals(uri.getScheme()) && "local".equals(uri.getHost()))act(uri.getLastPathSegment());
                return true;
            }
        });
        setContentView(web);
        web.loadUrl("file:///android_asset/home.html");
    }
    protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putInt("page",page);b.putBoolean("tap",firstTap);b.putString("pending",pending);
    }
    protected void onStart(){
        super.onStart();
        IntentFilter filter=new IntentFilter(getPackageName()+".STATE");filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(changes,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(changes,filter);
    }
    protected void onStop(){unregisterReceiver(changes);super.onStop();}
    protected void onResume(){super.onResume();paint();}
    protected void onPostResume(){
        super.onPostResume();
        if(Monitor.armed && !Monitor.cameraMode && granted(CAMERA))Monitor.command(this,Monitor.ARM);
        if(firstTap){firstTap=false;page=HOME;toggle();}
    }
    private boolean granted(int step){
        switch(step){
            case CAMERA:return checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED;
            case OVERLAY:return Settings.canDrawOverlays(this);
            case NOTICES:
                NotificationManager manager=getSystemService(NotificationManager.class);
                if(!manager.areNotificationsEnabled())return false;
                if(Build.VERSION.SDK_INT>=26){
                    NotificationChannel channel=manager.getNotificationChannel(Monitor.CHANNEL);
                    return channel==null || channel.getImportance()!=NotificationManager.IMPORTANCE_NONE;
                }
                return true;
            case BATTERY:return getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
            default:return false;
        }
    }
    private void paint(){
        if(!loaded || isFinishing())return;
        JSONObject s=new JSONObject();
        try{
            JSONArray permissions=new JSONArray();
            for(int step=CAMERA;step<=BATTERY;step++)permissions.put(granted(step));
            s.put("permissions",permissions);
            s.put("page",page).put("armed",Monitor.armed).put("lit",Monitor.lit).put("plugged",connected)
             .put("granted",granted(page)).put("required",pending!=null)
             .put("oldNotices",Build.VERSION.SDK_INT<33).put("detail",Monitor.detail);
        }catch(JSONException e){throw new IllegalStateException(e);}
        web.evaluateJavascript("show("+s+")",null);
    }
    private void toggle(){
        if(Monitor.armed){dispatch(Monitor.STOP);return;}
        begin(Monitor.ARM);
    }
    private void begin(String action){
        pending=action;
        for(int step=CAMERA;step<=BATTERY;step++){
            if(!granted(step)){page=PROMPT;paint();return;}
        }
        proceed();
    }
    private void proceed(){
        String action=pending;
        pending=null;
        page=HOME;
        if(action!=null)dispatch(action);
        paint();
    }
    private void dispatch(String action){
        try{
            Monitor.command(this,action);
            if(this instanceof ControlActivity)finish();
        }catch(RuntimeException e){message("הפעולה לא הושלמה. יש לבדוק את הרשאות המכשיר ולנסות שוב.");}
    }
    private void next(){
        if(page==0){page=1;}
        else if(page==1){page=CAMERA;}
        else if(page==BATTERY){
            getPreferences(0).edit().putBoolean("guided11",true).apply();page=HOME;
        }else if(page>=CAMERA){page++;}
        paint();
    }
    private void act(String action){
        if(action==null)return;
        switch(action){
            case "toggle":toggle();break;
            case "test":begin(Monitor.TEST);break;
            case "next":next();break;
            case "permissions":page=SETTINGS_PAGE;break;
            case "proceed":proceed();break;
            case "camera":manage(CAMERA);break;
            case "overlay":manage(OVERLAY);break;
            case "notices":manage(NOTICES);break;
            case "battery":manage(BATTERY);break;
            case "guide":pending=null;page=0;break;
            case "grant":manage(page);break;
            case "cancel":cancel();break;
            case "widget":pinWidget();break;
            case "tile":pinTile();break;
        }
        paint();
    }
    private void cancel(){
        pending=null;
        if(this instanceof ControlActivity)finish();else page=HOME;
    }
    private void manage(int step){
        if(step==BATTERY && granted(step)){
            try{startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));}
            catch(ActivityNotFoundException e){settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);}
            return;
        }
        if(step==NOTICES && Build.VERSION.SDK_INT>=26 &&
                (Build.VERSION.SDK_INT<33 || granted(step) || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)){
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));return;
        }
        if(step==CAMERA && granted(step)){settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);return;}
        if(step==CAMERA){permission(Manifest.permission.CAMERA,1);return;}
        if(step==NOTICES && Build.VERSION.SDK_INT>=33){permission(Manifest.permission.POST_NOTIFICATIONS,2);return;}
        if(step==BATTERY)settings(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
        else if(step==OVERLAY)settings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
        else settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
    }
    private void permission(String name,int code){
        if(getPreferences(0).getBoolean(name,false) && !shouldShowRequestPermissionRationale(name)){
            settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);return;
        }
        getPreferences(0).edit().putBoolean(name,true).apply();
        requestPermissions(new String[]{name},code);
    }
    public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);paint();
    }
    private void settings(String action){
        try{startActivity(new Intent(action,Uri.parse("package:"+getPackageName())));}
        catch(ActivityNotFoundException e){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
    }
    private void pinWidget(){
        AppWidgetManager m=AppWidgetManager.getInstance(this);
        if(Build.VERSION.SDK_INT>=26 && m.isRequestPinAppWidgetSupported() &&
           m.requestPinAppWidget(new ComponentName(this,ControlWidget.class),null,null))return;
        help("הוספת וידג׳ט","לחיצה ארוכה במקום פנוי במסך הבית ← וידג׳טים ← תאורת חירום. גרור את הווידג׳ט למקום הרצוי.");
    }
    private void pinTile(){
        if(Build.VERSION.SDK_INT>=33){
            StatusBarManager m=getSystemService(StatusBarManager.class);
            if(m!=null){
                m.requestAddTileService(new ComponentName(this,ControlTile.class),"תאורת חירום",Icon.createWithResource(this,R.drawable.status),getMainExecutor(),result->{
                    if(result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED)message("האריח נוסף");
                    else if(result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)message("האריח כבר נמצא בהגדרות המהירות");
                    else if(result!=StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED)tileHelp();
                });return;
            }
        }
        tileHelp();
    }
    private void tileHelp(){help("הוספת אריח","משוך את וילון ההגדרות המהירות פעמיים, לחץ על עריכה וגרור את ״תאורת חירום״ אל האריחים הפעילים.");}
    private void help(String title,String body){new AlertDialog.Builder(this).setTitle(title).setMessage(body).setPositiveButton("הבנתי",null).show();}
    private void message(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
    public void onBackPressed(){
        if(page==HOME || page==0){super.onBackPressed();return;}
        if(pending!=null || page==SETTINGS_PAGE || page==PROMPT){cancel();}else if(page==CAMERA){page=getPreferences(0).getBoolean("guided11",false)?HOME:1;}else{page--;}
        paint();
    }
}
