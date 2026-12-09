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
    static final String SHORTCUT="collect-now", CHANNEL="collection-silent";
    static boolean done(Context c){return DailyTime.confirmedToday(Collector.prefs(c).getLong("confirmedAt",0),System.currentTimeMillis());}
    static String label(Context c){return CollectionState.read(c).title;}
    static PendingIntent loginIntent(Context c){
        Intent open=new Intent(c,Home.class).setAction("coins.RECOVER").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c,15,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static void collect(Context c,String source){
        CollectionState state=CollectionState.read(c);
        if(state.needsAccount()){
            c.startActivity(new Intent(c,Home.class).setAction("coins.RECOVER").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));return;
        }
        if(state.mode==CollectionState.Mode.RUNNING){
            c.startActivity(new Intent(c,Home.class).setAction("coins.ATTEMPT").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
            return;
        }
        if(!DailyJob.manual(c,source)) localResult(c,source,"לא ניתן לתזמן את האיסוף. נסו שוב.");
    }
    static void localResult(Context c,String source,String status){
        SharedPreferences prefs=Collector.prefs(c);SharedPreferences.Editor edit=prefs.edit();
        History.add(prefs,edit,System.currentTimeMillis(),source,status,-1,-1);edit.apply();notify(c,status,false);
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
        boolean dark=Collector.prefs(c).getBoolean("nightMode",(c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES);
        views.setInt(R.id.panel,"setBackgroundResource",dark?R.drawable.widget_dark:R.drawable.widget_bg);
        int color=dark?0xfff6e5e7:0xff86182d;
        for(int view:new int[]{R.id.caption,R.id.next_time,R.id.countdown})views.setTextColor(view,color);
        views.setImageViewResource(R.id.symbol,done(c)?R.drawable.collect_done:R.drawable.collect_ready);
        CollectionState state=CollectionState.read(c);
        views.setTextViewText(R.id.caption,state.title+(state.mode==CollectionState.Mode.PENDING_WALLET?" · "+state.detail:""));
        long due=Collector.prefs(c).getLong("next",0);
        boolean scheduled=Collector.prefs(c).getBoolean("auto",false) && due>0;
        String next=scheduled?android.text.format.DateFormat.format("dd/MM HH:mm",due).toString():"תזמון כבוי";
        if(state.retryAt>0){
            due=state.retryAt;scheduled=true;
            next="ניסיון חוזר · "+android.text.format.DateFormat.format("HH:mm",due);
        }
        views.setTextViewText(R.id.next_time,next);
        boolean ticking=scheduled && Build.VERSION.SDK_INT>=24 && due>System.currentTimeMillis();
        views.setViewVisibility(R.id.countdown,ticking?android.view.View.VISIBLE:android.view.View.GONE);
        if(ticking){views.setChronometerCountDown(R.id.countdown,true);
            views.setChronometer(R.id.countdown,android.os.SystemClock.elapsedRealtime()+due-System.currentTimeMillis(),"%s",true);}
        views.setOnClickPendingIntent(R.id.panel,CollectionState.read(c).needsAccount()?loginIntent(c):PendingIntent.getBroadcast(c,6,new Intent(c,CoinWidget.class).setAction(TAP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        manager.updateAppWidget(ids,views);
        boolean pinned=false;
        if(Build.VERSION.SDK_INT>=26){
            ShortcutManager m=c.getSystemService(ShortcutManager.class);
            if(c.getSystemService(android.os.UserManager.class).isUserUnlocked()){
                for(ShortcutInfo info:m.getPinnedShortcuts()) if(SHORTCUT.equals(info.getId())){
                    pinned=true;
                    if(!label(c).contentEquals(info.getShortLabel()) || !Collector.prefs(c).getBoolean("redShortcut",false))
                        if(m.updateShortcuts(Collections.singletonList(shortcut(c))))Collector.prefs(c).edit().putBoolean("redShortcut",true).apply();
                    break;
                }
            }
        }
        if(ids.length>0 || pinned){
            PendingIntent tick=PendingIntent.getBroadcast(c,7,new Intent(c,CoinWidget.class).setAction(MIDNIGHT),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            c.getSystemService(AlarmManager.class).set(AlarmManager.RTC,DailyTime.nextBoundary(System.currentTimeMillis()),tick);
        }
    }
    static void notify(Context c,String text,boolean recover){notify(c,text,recover,null,System.currentTimeMillis());}
    static void collectionNotice(Context c,int reward,long at,String details){
        notify(c,reward>=0?"נאספו "+reward+" מטבעות":"האיסוף היומי אושר",false,details,at);
    }
    static void notify(Context c,String text,boolean recover,String details,long now){
        if(!Collector.prefs(c).getBoolean("notify",true))return;
        if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        Notification.Builder builder;
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel channel=new NotificationChannel(CHANNEL,"עדכונים שקטים",NotificationManager.IMPORTANCE_LOW);
            channel.setSound(null,null);channel.enableVibration(false);
            manager.createNotificationChannel(channel);
            builder=new Notification.Builder(c,CHANNEL);
        } else builder=new Notification.Builder(c);
        Intent open=new Intent(c,Home.class).setAction(recover?"coins.RECOVER":"coins.STATUS").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        builder.setDefaults(0).setSound(null).setVibrate(null).setPriority(Notification.PRIORITY_LOW);
        builder.setOnlyAlertOnce(details!=null);
        String time=android.text.format.DateFormat.getTimeFormat(c).format(new Date(now));
        builder.setWhen(now).setShowWhen(true);
        builder.setSmallIcon(R.drawable.collect_glyph).setContentTitle("מטבעות אקספרס").setContentText(time+" · "+text).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c,recover?12:11,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        if(details!=null){
            String summary=time+" · "+text;
            builder.setContentText(summary+" · "+details.split("\n",2)[0]);
            builder.setStyle(new Notification.BigTextStyle().bigText(summary+"\n"+details));
        }
        manager.notify(details==null?4720:4724,builder.build());
    }
}
