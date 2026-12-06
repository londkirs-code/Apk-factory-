package com.londkirs.emergencylight;

import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

public class ControlWidget extends AppWidgetProvider {
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids){
        draw(context,manager,ids);
    }
    static void refresh(Context c){
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        draw(c,m,m.getAppWidgetIds(new ComponentName(c,ControlWidget.class)));
    }
    private static void draw(Context c, AppWidgetManager m, int[] ids){
        if(ids.length==0)return;
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
        v.setTextViewText(R.id.state,Monitor.armed?"●  ניטור פעיל":"○  ניטור כבוי");
        v.setTextColor(R.id.state,Monitor.armed?0xffa6f6cd:0xffffd18c);
        v.setContentDescription(R.id.control,Monitor.armed?"השבתת ניטור תאורת חירום":"הפעלת ניטור תאורת חירום");
        v.setOnClickPendingIntent(R.id.control,ControlActivity.tap(c));
        m.updateAppWidget(ids,v);
    }
}
