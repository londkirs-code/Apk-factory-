package il.co.londkirs.coinpocket;

import android.app.*;
import android.app.job.*;
import android.appwidget.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.widget.*;
import java.util.*;

final class Actions {
    static final String TAP="il.co.londkirs.coinpocket.COLLECT", MIDNIGHT="il.co.londkirs.coinpocket.DAY_CHANGED";
    static final String SHORTCUT="collect-now", CHANNEL="collection-results";
    static boolean done(Context c){return DailyTime.confirmedToday(Collector.prefs(c).getLong("confirmedAt",0),System.currentTimeMillis());}
    static String label(Context c){return done(c)?"נאסף היום":"אסוף עכשיו";}
    static void collect(Context c){
        if(done(c)){notify(c,"המטבעות כבר נאספו היום",false);refresh(c);return;}
        if(Collector.current!=null && !Collector.current.probe){notify(c,"האיסוף כבר מתבצע",false);return;}
        if(!DailyJob.manual(c)) notify(c,"לא ניתן לתזמן את האיסוף. נסו שוב.",false);
    }
    static ShortcutInfo shortcut(Context c){
        return new ShortcutInfo.Builder(c,SHORTCUT).setShortLabel(label(c))
            .setLongLabel("מטבעות אקספרס · "+label(c))
            .setIcon(Icon.createWithResource(c,done(c)?R.drawable.collect_done:R.drawable.collect_ready))
            .setIntent(new Intent(c,ShortcutTap.class).setAction(TAP)).build();
    }
    static void pinShortcut(Activity a){
        if(Build.VERSION.SDK_INT>=26){
            ShortcutManager m=a.getSystemService(ShortcutManager.class);
            if(m.isRequestPinShortcutSupported()){
                PendingIntent confirmed=PendingIntent.getBroadcast(a,8,new Intent(a,CoinWidget.class).setAction(MIDNIGHT),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
                if(m.requestPinShortcut(shortcut(a),confirmed.getIntentSender())) return;
            }
        }
        Toast.makeText(a,"אפשר להוסיף את הווידג׳ט ״אסוף עכשיו״ מתפריט הווידג׳טים במסך הבית",Toast.LENGTH_LONG).show();
    }
    static void refresh(Context c){
        ComponentName widget=new ComponentName(c,CoinWidget.class);
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        int[] ids=manager.getAppWidgetIds(widget);
        RemoteViews views=new RemoteViews(c.getPackageName(),R.layout.collect_widget);
        views.setImageViewResource(R.id.symbol,done(c)?R.drawable.collect_done:R.drawable.collect_ready);
        views.setTextViewText(R.id.caption,label(c));
        views.setOnClickPendingIntent(R.id.panel,PendingIntent.getBroadcast(c,6,new Intent(c,CoinWidget.class).setAction(TAP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        manager.updateAppWidget(ids,views);
        boolean pinned=false;
        if(Build.VERSION.SDK_INT>=26){
            ShortcutManager m=c.getSystemService(ShortcutManager.class);
            if(c.getSystemService(android.os.UserManager.class).isUserUnlocked()){
                for(ShortcutInfo info:m.getPinnedShortcuts()) if(SHORTCUT.equals(info.getId())){
                    pinned=true;
                    if(!label(c).contentEquals(info.getShortLabel())) m.updateShortcuts(Collections.singletonList(shortcut(c)));
                    break;
                }
            }
        }
        if(ids.length>0 || pinned){
            Calendar midnight=Calendar.getInstance();midnight.add(Calendar.DATE,1);
            midnight.set(Calendar.HOUR_OF_DAY,0);midnight.set(Calendar.MINUTE,0);midnight.set(Calendar.SECOND,0);midnight.set(Calendar.MILLISECOND,0);
            PendingIntent tick=PendingIntent.getBroadcast(c,7,new Intent(c,CoinWidget.class).setAction(MIDNIGHT),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            c.getSystemService(AlarmManager.class).set(AlarmManager.RTC,midnight.getTimeInMillis(),tick);
        }
    }
    static void notify(Context c,String text,boolean recover){
        if(!Collector.prefs(c).getBoolean("notify",true))return;
        if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        Notification.Builder builder;
        if(Build.VERSION.SDK_INT>=26){
            manager.createNotificationChannel(new NotificationChannel(CHANNEL,"עדכוני איסוף וחשבון",NotificationManager.IMPORTANCE_DEFAULT));
            builder=new Notification.Builder(c,CHANNEL);
        } else builder=new Notification.Builder(c);
        Intent open=new Intent(c,Home.class).setAction(recover?"coins.RECOVER":"coins.STATUS").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        builder.setSmallIcon(R.drawable.collect_glyph).setContentTitle("מטבעות אקספרס").setContentText(text).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c,recover?12:11,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        int seq=Collector.prefs(c).getInt("noticeSeq",0)+1;
        Collector.prefs(c).edit().putInt("noticeSeq",seq).apply();
        manager.notify(seq,builder.build());
    }
}
