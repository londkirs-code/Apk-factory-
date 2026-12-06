package com.londkirs.emergencylight;

import android.content.*;
import android.os.Build;
import android.service.quicksettings.*;

public class ControlTile extends TileService {
    private final BroadcastReceiver state=new BroadcastReceiver(){
        public void onReceive(Context c, Intent i){update();}
    };
    private boolean registered;
    public void onStartListening(){
        super.onStartListening();
        if(!registered){
            IntentFilter filter=new IntentFilter(getPackageName()+".STATE");
            if(Build.VERSION.SDK_INT>=33)registerReceiver(state,filter,Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(state,filter);
            registered=true;
        }
        update();
    }
    public void onStopListening(){
        if(registered){unregisterReceiver(state);registered=false;}
        super.onStopListening();
    }
    private void update(){
        Tile tile=getQsTile();
        if(tile==null)return;
        tile.setState(Monitor.armed?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE);
        tile.setContentDescription(Monitor.armed?"תאורת חירום, ניטור פעיל":"תאורת חירום, ניטור כבוי");
        if(Build.VERSION.SDK_INT>=29)tile.setSubtitle(Monitor.armed?"ניטור פעיל":"ניטור כבוי");
        tile.updateTile();
    }
    public void onClick(){
        super.onClick();
        Runnable open=()->{
            if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(ControlActivity.tap(this));
            else startActivityAndCollapse(ControlActivity.intent(this));
        };
        if(isLocked())unlockAndRun(open);else open.run();
    }
}
