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
    static ShortcutInfo shortcut(Context c,WidgetDisplay display){
        return new ShortcutInfo.Builder(c,SHORTCUT).setShortLabel("איסוף")
            .setLongLabel("איסוף · "+display.caption)
            .setIcon(Icon.createWithResource(c,display.icon))
            .setIntent(new Intent(c,ShortcutTap.class).setAction(TAP)).build();
    }
    static void pinShortcut(Activity a){
        if(Build.VERSION.SDK_INT>=26){
            ShortcutManager m=a.getSystemService(ShortcutManager.class);
            if(m.isRequestPinShortcutSupported()){
                PendingIntent confirmed=PendingIntent.getBroadcast(a,8,new Intent(a,CoinWidget.class).setAction(MIDNIGHT),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
                if(m.requestPinShortcut(shortcut(a,new WidgetDisplay(a)),confirmed.getIntentSender())) return;
            }
        }
        Toast.makeText(a,"אפשר להוסיף את הווידג׳ט ״איסוף קטן״ מתפריט הווידג׳טים במסך הבית",Toast.LENGTH_LONG).show();
    }
    static void refresh(Context c){
        WidgetDisplay display=new WidgetDisplay(c);
        boolean widgets=display.publish(),pinned=false;
        if(Build.VERSION.SDK_INT>=26 && c.getSystemService(android.os.UserManager.class).isUserUnlocked()){
            ShortcutManager m=c.getSystemService(ShortcutManager.class);
            try{
                for(ShortcutInfo info:m.getPinnedShortcuts())if(SHORTCUT.equals(info.getId())){
                    pinned=true;
                    String status="572-"+display.status.name();
                    if(!"איסוף".contentEquals(info.getShortLabel()) ||
                            !status.equals(Collector.prefs(c).getString("shortcutState",""))){
                        if(m.updateShortcuts(Collections.singletonList(shortcut(c,display))))
                            Collector.prefs(c).edit().putString("shortcutState",status).apply();
                    }
                    break;
                }
            }catch(IllegalStateException unavailable){pinned=true;}
        }
        if(widgets || pinned){
            PendingIntent tick=PendingIntent.getBroadcast(c,7,new Intent(c,CoinWidget.class).setAction(MIDNIGHT),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            long now=System.currentTimeMillis();
            Calendar midnight=Calendar.getInstance();
            midnight.add(Calendar.DATE,1);midnight.set(Calendar.HOUR_OF_DAY,0);midnight.set(Calendar.MINUTE,0);
            midnight.set(Calendar.SECOND,0);midnight.set(Calendar.MILLISECOND,0);
            long due=Math.min(midnight.getTimeInMillis(),DailyTime.nextBoundary(now));
            AlarmManager am=c.getSystemService(AlarmManager.class);
            if(Collector.prefs(c).getBoolean("exact",true) && Schedule.permitted(c)){
                try{am.setExactAndAllowWhileIdle(AlarmManager.RTC,due,tick);return;}
                catch(SecurityException ignored){}
            }
            am.setAndAllowWhileIdle(AlarmManager.RTC,due,tick);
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
        String time=LocalDates.stamp(now);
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
