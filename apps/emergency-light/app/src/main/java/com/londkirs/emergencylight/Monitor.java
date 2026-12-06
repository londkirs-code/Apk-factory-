package com.londkirs.emergencylight;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.hardware.camera2.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class Monitor extends Service {
    static final String ARM="ARM", TEST="TEST", DARK="DARK", STOP="STOP";
    static final String CHANNEL="power_monitor";
    static boolean running, lit, plugged;
    static String detail="";
    static boolean armed, cameraMode;
    private void enterForeground(){
        cameraMode=checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED;
        if(Build.VERSION.SDK_INT<29){startForeground(17,notification());return;}
        int monitorType=Build.VERSION.SDK_INT>=34?ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE:0;
        int types=cameraMode && Build.VERSION.SDK_INT>=30?monitorType|ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA:monitorType;
        try{startForeground(17,notification(),types);}
        catch(SecurityException e){
            if(!cameraMode)throw e;
            cameraMode=false;
            startForeground(17,notification(),monitorType);
        }
    }
    private boolean preview, known;
    private boolean listening;
    private String torch;
    private View white;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable endPreview=()->dark();
    private SharedPreferences state;
    private final BroadcastReceiver battery=new BroadcastReceiver(){
        @Override public void onReceive(Context c, Intent i){
            boolean next=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
            boolean lost=known && plugged && !next;
            boolean restored=known && !plugged && next;
            plugged=next;
            known=true;
            if(armed){
                if(restored) dark();
                else if(lost) light(false);
                state.edit().putBoolean("plugged",plugged).apply();
            }
            refresh();
        }
    };
    static void command(Context c,String action){
        Intent i=new Intent(c,Monitor.class).setAction(action);
        if(Build.VERSION.SDK_INT>=26 && (ARM.equals(action)||TEST.equals(action))) c.startForegroundService(i);
        else c.startService(i);
    }
    @Override public void onCreate(){
        super.onCreate();
        state=getSharedPreferences("power",0);
        armed=false;
        if(Build.VERSION.SDK_INT>=26)
            getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(CHANNEL,"ניטור אספקת חשמל",NotificationManager.IMPORTANCE_LOW));

    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        String action=intent==null?ARM:intent.getAction();
        if(intent==null && !state.getBoolean("armed",false)){disarm();return START_NOT_STICKY;}
        if(STOP.equals(action)){disarm();return START_NOT_STICKY;}
        if(DARK.equals(action)){dark();return armed?START_STICKY:START_NOT_STICKY;}
        try{enterForeground();}catch(RuntimeException e){disarm();return START_NOT_STICKY;}
        running=true;
        if(ARM.equals(action)){
            if(!listening){
                Intent initial=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                boolean wasPlugged=state.getBoolean("plugged",false);
                plugged=initial!=null && initial.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
                known=initial!=null;
                if(intent==null && wasPlugged && known && !plugged)state.edit().putBoolean("outage",true).apply();
                state.edit().putBoolean("plugged",plugged).apply();
                armed=true;
                listening=true;
                registerReceiver(battery,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            }
            state.edit().putBoolean("armed",true).apply();
            if(intent==null && state.getBoolean("outage",false) && !plugged) light(false);
        }else if(TEST.equals(action) && !lit) light(true);
        refresh();
        return armed?START_STICKY:START_NOT_STICKY;
    }
    private void disarm(){
        armed=false;
        state.edit().remove("plugged").putBoolean("armed",false).apply();
        dark();
    }
    private Notification notification(){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
        b.setSmallIcon(R.drawable.status).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open)
         .setContentTitle(lit?"תאורת החירום דולקת":"ניטור תאורת חירום פעיל")
         .setContentText(!detail.isEmpty()?detail:lit?"הפנס והמסך הלבן פעילים":(plugged?"מחובר לחשמל · מוכן לניתוק":"ממתין לחיבור למטען"));
        String action=lit?DARK:STOP;
        b.addAction(0,lit?"כיבוי התאורה":"הפסקת ניטור",PendingIntent.getService(this,lit?1:2,new Intent(this,Monitor.class).setAction(action),PendingIntent.FLAG_IMMUTABLE));
        return b.build();
    }
    private void refresh(){
        if(running) getSystemService(NotificationManager.class).notify(17,notification());
        ControlWidget.refresh(this);
        sendBroadcast(new Intent(getPackageName()+".STATE").setPackage(getPackageName()));
    }
    private void light(boolean test){
        if(lit && !preview)return;
        handler.removeCallbacks(endPreview);
        preview=test;
        if(!test)state.edit().putBoolean("outage",true).apply();
        if(!lit){
            lit=true;
            detail="";
            CameraManager camera=getSystemService(CameraManager.class);
            try{
                if(cameraMode)for(String id:camera.getCameraIdList()){
                    CameraCharacteristics c=camera.getCameraCharacteristics(id);
                    if(Boolean.TRUE.equals(c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE)) &&
                        Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK).equals(c.get(CameraCharacteristics.LENS_FACING))){
                        camera.setTorchMode(id,true);torch=id;break;
                    }
                }
            }catch(CameraAccessException|RuntimeException ignored){}
            if(torch==null)detail="הפנס האחורי אינו זמין";
            WindowManager wm=getSystemService(WindowManager.class);
            if(Settings.canDrawOverlays(this)){
                int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
                WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,type,
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_FULLSCREEN,PixelFormat.OPAQUE);
                lp.screenBrightness=1f;
                View v=LightActivity.panel(this);
                try{wm.addView(v,lp);white=v;}catch(RuntimeException ignored){}
            }
            PowerManager pm=getSystemService(PowerManager.class);
            if(white!=null && !pm.isInteractive()){
                PowerManager.WakeLock wake=pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK|PowerManager.ACQUIRE_CAUSES_WAKEUP,"EmergencyLight:screen");
                wake.acquire(3000);
            }
            if(white!=null && getSystemService(KeyguardManager.class).isKeyguardLocked()){
                try{startActivity(new Intent(this,LightActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
                catch(RuntimeException ignored){}
            }
            if(white==null){
                if(torch==null){lit=false;detail="זוהה אירוע · הפנס והמסך הלבן אינם זמינים";}
                else detail="הפנס דולק · המסך הלבן אינו זמין";
            }
        }
        if(test)handler.postDelayed(endPreview,10000);
        refresh();
    }
    private void releaseLight(){
        handler.removeCallbacks(endPreview);
        if(white!=null){getSystemService(WindowManager.class).removeViewImmediate(white);white=null;}
        if(torch!=null){
            try{getSystemService(CameraManager.class).setTorchMode(torch,false);}catch(CameraAccessException|RuntimeException ignored){}
            torch=null;
        }
        lit=false;preview=false;detail="";
    }
    private void dark(){
        releaseLight();
        state.edit().putBoolean("outage",false).apply();
        if(!armed){running=false;stopForeground(true);stopSelf();}
        refresh();
    }
    @Override public void onDestroy(){
        if(listening)unregisterReceiver(battery);
        armed=false;
        releaseLight();running=false;refresh();
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i){return null;}
}
