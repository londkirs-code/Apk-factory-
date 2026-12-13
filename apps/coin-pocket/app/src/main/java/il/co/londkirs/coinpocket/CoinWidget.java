package il.co.londkirs.coinpocket;

import android.appwidget.*;
import android.content.*;

public class CoinWidget extends AppWidgetProvider {
    public void onReceive(Context c,Intent i){
        if(Actions.TAP.equals(i.getAction())) Actions.collect(c,"וידג׳ט");
        else if(Actions.MIDNIGHT.equals(i.getAction())) Actions.refresh(c);
        else super.onReceive(c,i);
    }
    public void onUpdate(Context c,AppWidgetManager m,int[] ids){Schedule.catchUp(c);Actions.refresh(c);}
}
