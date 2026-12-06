package com.londkirs.emergencylight;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.widget.*;

public class LightActivity extends Activity {
    private final BroadcastReceiver changes=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){if(!Monitor.lit)finishAndRemoveTask();}
    };
    static View panel(Context c){
        FrameLayout page=new FrameLayout(c);
        page.setBackgroundColor(Color.WHITE);
        Button off=new Button(c);
        off.setText("כיבוי התאורה");
        off.setContentDescription("כיבוי תאורת החירום");
        off.setOnClickListener(v->Monitor.command(c,Monitor.DARK));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
        lp.bottomMargin=(int)(48*c.getResources().getDisplayMetrics().density);
        page.addView(off,lp);
        return page;
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON|
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_FULLSCREEN);
        WindowManager.LayoutParams lp=getWindow().getAttributes();lp.screenBrightness=1f;getWindow().setAttributes(lp);
        setContentView(panel(this));
        IntentFilter filter=new IntentFilter(getPackageName()+".STATE");
        if(Build.VERSION.SDK_INT>=33)registerReceiver(changes,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(changes,filter);
        if(!Monitor.lit)finishAndRemoveTask();
    }
    @Override public void onBackPressed(){Monitor.command(this,Monitor.DARK);finishAndRemoveTask();}
    @Override public void onDestroy(){unregisterReceiver(changes);super.onDestroy();}
}
