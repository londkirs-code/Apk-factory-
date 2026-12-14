package il.co.londkirs.coinpocket;

import android.service.quicksettings.*;
import android.content.SharedPreferences;
import android.os.Build;

public class CoinTile extends TileService implements SharedPreferences.OnSharedPreferenceChangeListener {
    public void onStartListening(){super.onStartListening();Collector.prefs(this).registerOnSharedPreferenceChangeListener(this);draw();}
    public void onStopListening(){Collector.prefs(this).unregisterOnSharedPreferenceChangeListener(this);super.onStopListening();}
    public void onSharedPreferenceChanged(SharedPreferences p,String key){draw();}
    public void onClick(){super.onClick();if(CollectionState.read(this).needsAccount()){
        if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(Actions.loginIntent(this));
        else startActivityAndCollapse(new android.content.Intent(this,Home.class).setAction("coins.RECOVER").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
        return;
    }Actions.collect(this,"אריח");draw();}
    void draw(){
        Tile tile=getQsTile();if(tile==null)return;
        WidgetDisplay display=new WidgetDisplay(this);
        android.text.SpannableString label=new android.text.SpannableString(display.caption);
        if(display.status==WidgetStatus.UNKNOWN)label.setSpan(new android.text.style.ForegroundColorSpan(0xffef7600),
            0,label.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tile.setLabel(label);
        tile.setIcon(android.graphics.drawable.Icon.createWithResource(this,
            display.status==WidgetStatus.UNKNOWN?R.drawable.quick_warning:R.drawable.collect_glyph));
        tile.setState(display.status==WidgetStatus.DONE?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE);
        if(Build.VERSION.SDK_INT>=29)tile.setSubtitle(null);
        tile.updateTile();
    }
}
