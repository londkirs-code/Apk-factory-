package com.londkirs.emergencylight;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    static final int NAVY=0xff162d47, BLUE=0xff244b70, MUTED=0xff526477, PAPER=0xfff2f5f7, GOLD=0xffffd385, WHITE=-1;
    private LinearLayout root,body;
    private TextView status;
    private Button arm;
    private int page;
    private boolean connected;
    private String pending;
    private final BroadcastReceiver changes=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            if(Intent.ACTION_BATTERY_CHANGED.equals(i.getAction()))connected=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
            updateStatus();
        }
    };
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        page=b!=null?b.getInt("page"):getPreferences(0).getBoolean("seen",false)?3:0;
        pending=b==null?null:b.getString("pending");
        render();
    }
    @Override public void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("page",page);b.putString("pending",pending);}
    @Override public void onStart(){
        super.onStart();
        IntentFilter filter=new IntentFilter(getPackageName()+".STATE");filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(changes,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(changes,filter);
    }
    @Override public void onStop(){unregisterReceiver(changes);super.onStop();}
    @Override public void onResume(){super.onResume();completeSetup();render();}
    private void completeSetup(){
        if(pending!=null && ready()){
            String action=pending;pending=null;page=3;Monitor.command(this,action);
        }
    }
    private boolean camera(){return checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED;}
    private boolean ready(){return camera() && Settings.canDrawOverlays(this);}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    private LinearLayout box(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private TextView label(LinearLayout parent,String s,int size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.START);
        v.setTextDirection(View.TEXT_DIRECTION_RTL);
        if(bold)v.setTypeface(Typeface.create("sans-serif-medium",0));v.setPadding(0,dp(4),0,dp(4));parent.addView(v);return v;
    }
    private Button button(LinearLayout parent,String title,boolean primary,Runnable run){
        Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextSize(16);b.setTextColor(primary?WHITE:NAVY);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x553E92BC),shape(primary?BLUE:0xffe2eaf0,14),null));
        b.setOnFocusChangeListener((v,focus)->{b.setAlpha(focus?.78f:1f);});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);
        parent.addView(b,lp);b.setMinHeight(dp(48));b.setOnClickListener(v->run.run());return b;
    }
    private LinearLayout card(int color){
        LinearLayout l=box();l.setBackground(shape(color,20));l.setPadding(dp(18),dp(14),dp(18),dp(16));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);body.addView(l,lp);return l;
    }
    private void hero(String title,String copy,boolean glow){
        LinearLayout l=card(NAVY);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff142941,0xff274963});
        bg.setCornerRadius(dp(20));l.setBackground(bg);
        l.addView(new BeaconArt(this,glow),new LinearLayout.LayoutParams(-1,dp(100)));
        label(l,title,26,WHITE,true);label(l,copy,16,0xffdeebf3,false);
    }
    private void render(){
        status=null;arm=null;root=box();root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackgroundColor(PAPER);
        setContentView(root);
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets inset=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(inset.left,inset.top,inset.right,inset.bottom);return i;
        });
        getWindow().setStatusBarColor(NAVY);getWindow().setNavigationBarColor(NAVY);
        LinearLayout top=box();top.setBackgroundColor(NAVY);top.setPadding(dp(18),dp(4),dp(18),dp(4));root.addView(top);
        label(top,page==3?"תאורת חירום":page==4?"הרשאות המכשיר":"היכרות   ·   "+(page+1)+" מתוך 3",16,WHITE,true);
        ScrollView scroll=new ScrollView(this);root.addView(scroll);body=box();body.setPadding(dp(14),dp(16),dp(14),dp(24));scroll.addView(body);
        if(page<3){
            String[] titles={"אור כשהחשמל נפסק","פנס מאחור, אור מלפנים","מכינים את המכשיר"};
            String[] descriptions={"מחברים את הטלפון למטען שמחובר לשקע ומפעילים ניטור. הטלפון ממתין לשינוי באספקת החשמל.","כשהמטען מפסיק לספק מתח, הפנס האחורי נדלק והמסך מאיר בלבן בבהירות מלאה.","מאשרים גישה לפנס ותצוגה מעל אפליקציות. אפשר גם להתאים את הגדרות הסוללה לניטור ממושך."};
            hero(titles[page],descriptions[page],page!=0);
            LinearLayout info=card(WHITE);
            String[] heads={"מה מפעיל את התאורה?","כשהחשמל חוזר","בדיקה ראשונה"};
            String[] tips={"גם ניתוק הכבל ביד יפעיל את התאורה. מטען נייד או אל־פסק שממשיך לספק מתח ימנע את זיהוי ההפסקה.","התאורה נכבית אוטומטית. אפשר גם לכבות אותה ידנית ולהשאיר את הניטור פעיל.","אחרי ההפעלה, נעל את המסך ונתק את המטען מהשקע. חבר אותו שוב כדי לוודא שהתאורה נכבית."};
            label(info,heads[page],18,NAVY,true);label(info,tips[page],16,MUTED,false);
            button(body,page==2?"סיום ומעבר ללוח הבקרה":"המשך",true,()->{page++;if(page==3)getPreferences(0).edit().putBoolean("seen",true).apply();render();});
            if(page>0)button(body,"חזרה",false,()->{page--;render();});
        }else if(page==4){
            LinearLayout p=card(WHITE);
            label(p,"הפנס והמסך הלבן",21,NAVY,true);
            label(p,"הרשאת המצלמה משמשת להפעלת הפנס בלבד. התצוגה מעל אפליקציות מאפשרת למסך הלבן להופיע בזמן הניתוק.",16,MUTED,false);
            button(p,camera()?"✓ גישה לפנס אושרה":"אישור גישה לפנס",false,()->{if(!camera())requestPermissions(new String[]{Manifest.permission.CAMERA},1);});
            button(p,Settings.canDrawOverlays(this)?"✓ תצוגה מעל אפליקציות אושרה":"אישור תצוגה מעל אפליקציות",false,()->system(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            LinearLayout opt=card(WHITE);label(opt,"ניטור ברקע",21,NAVY,true);
            boolean exempt=getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
            button(opt,exempt?"✓ אין הגבלת סוללה":"בקשת החרגה מחיסכון בסוללה",false,()->{if(!exempt)system(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);});
            if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
                button(opt,"הצגת מצב הניטור בהתראות",false,()->requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},2));
            button(body,"חזרה ללוח הבקרה",true,()->{pending=null;page=3;render();});
        }else{
            hero("תאורת חירום","הפעלה אוטומטית בניתוק מהחשמל",true);
            LinearLayout panel=card(WHITE);label(panel,"מצב הניטור",19,NAVY,true);status=label(panel,"",16,MUTED,false);
            arm=button(panel,"",true,()->{if(Monitor.running)Monitor.command(this,Monitor.STOP);else start(Monitor.ARM);});
            button(panel,"בדיקת תאורה ל־10 שניות",false,()->start(Monitor.TEST));
            LinearLayout settings=card(WHITE);button(settings,"הרשאות וניהול סוללה",false,()->{page=4;render();});
            button(settings,"מדריך ההפעלה",false,()->{page=0;render();});
            label(settings,"לאחר הפעלה מחדש של הטלפון יש לפתוח את האפליקציה ולהפעיל ניטור.",14,MUTED,false);
            updateStatus();
        }
    }
    private void start(String action){
        if(ready()){Monitor.command(this,action);return;}
        pending=action;page=4;render();
    }
    private void updateStatus(){
        if(status==null)return;
        String source=connected?"המטען מחובר":"המטען מנותק";
        status.setText(Monitor.lit?"התאורה דולקת  ·  "+Monitor.detail:Monitor.running?(connected?"מוכן להפסקת חשמל":"ממתין לחיבור מטען"):"הניטור כבוי  ·  "+source);
        arm.setText(Monitor.running?"הפסקת ניטור":"הפעלת ניטור");
    }
    private void system(String action){
        try{startActivity(new Intent(action,Uri.parse("package:"+getPackageName())));}
        catch(ActivityNotFoundException e){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request==1 && !camera() && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA))
            new AlertDialog.Builder(this).setMessage("אפשר לאשר את המצלמה בהגדרות האפליקציה כדי להפעיל את הפנס.")
                .setPositiveButton("פתיחת הגדרות",(d,w)->system(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)).setNegativeButton("סגירה",null).show();
        completeSetup();render();
    }
    @Override public void onBackPressed(){
        if(page==4 || (page<3 && getPreferences(0).getBoolean("seen",false))){pending=null;page=3;render();}
        else if(page>0 && page<3){page--;render();}else super.onBackPressed();
    }
}
