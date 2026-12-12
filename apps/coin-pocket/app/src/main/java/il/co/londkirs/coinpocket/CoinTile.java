package il.co.londkirs.coinpocket;

import android.service.quicksettings.*;
import android.content.SharedPreferences;
import android.os.Build;

public class CoinTile extends TileService implements SharedPreferences.OnSharedPreferenceChangeListener {
    public void onStartListening(){super.onStartListening();Collector.prefs(this).registerOnSharedPreferenceChangeListener(this);draw();}
    public void onStopListening(){Collector.prefs(this).unregisterOnSharedPreferenceChangeListener(this);super.onStopListening();}
    public void onSharedPreferenceChanged(SharedPreferences p,String key){draw();}
    public void onClick(){super.onClick();if("out".equals(Collector.prefs(this).getString("account","unknown"))){
        if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(Actions.loginIntent(this));
        else startActivityAndCollapse(new android.content.Intent(this,Home.class).setAction("coins.RECOVER").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
        return;
    }Actions.collect(this,"אריח");draw();}
    void draw(){
        Tile tile=getQsTile();if(tile==null)return;
        boolean done=Actions.done(this);
        tile.setLabel(Actions.label(this));
        tile.setState(done?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE);
        if(Build.VERSION.SDK_INT>=29)tile.setSubtitle("מטבעות אקספרס");
        tile.updateTile();
    }
}
