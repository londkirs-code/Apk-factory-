package il.co.londkirs.coinpocket;

import android.app.*;
import android.app.job.*;
import android.appwidget.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Icon;
import android.graphics.drawable.LayerDrawable;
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
    // Pinned shortcuts use an adaptive image so launchers can apply their own
    // mask without adding a white backing plate to the widget artwork.
    @android.annotation.TargetApi(26)
    static Icon shortcutIcon(Context c,int resource){
        int side=324; // 108dp at 3x
        Bitmap image=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(image);
        canvas.drawColor(c.getColor(R.color.launcher_crimson));
        LayerDrawable layers=(LayerDrawable)c.getDrawable(resource).mutate();
        // Preserve the 15% inset used by the main app icon. Keep the status
        // badge within the central 66dp safe circle even on circular launchers.
        layers.getDrawable(0).setBounds(49,49,275,275);
        layers.getDrawable(0).draw(canvas);
        // Small upper-right badge, clear of the coin's central diamond.
        if(resource==R.drawable.coin_ready)layers.getDrawable(1).setBounds(138,46,238,146);
        else layers.getDrawable(1).setBounds(99,7,239,147);
        layers.getDrawable(1).draw(canvas);
        return Icon.createWithAdaptiveBitmap(image);
    }
    static final String SHORTCUT_LABEL="איסוף";
    static ShortcutInfo shortcut(Context c,WidgetDisplay display){
        return new ShortcutInfo.Builder(c,SHORTCUT).setShortLabel(SHORTCUT_LABEL)
            .setLongLabel(SHORTCUT_LABEL)
            .setIcon(shortcutIcon(c,display.icon))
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
        boolean widgets=display.publish(),pinned=false,retryIcon=false;
        boolean reminders=pendingNotice(c,display.pending);
        if(Build.VERSION.SDK_INT>=26 && c.getSystemService(android.os.UserManager.class).isUserUnlocked()){
            ShortcutManager m=c.getSystemService(ShortcutManager.class);
            try{
                for(ShortcutInfo info:m.getPinnedShortcuts())if(SHORTCUT.equals(info.getId())){
                    pinned=true;
                    String status="578-"+display.icon;
                    if(!SHORTCUT_LABEL.contentEquals(info.getShortLabel()) ||
                            !status.equals(Collector.prefs(c).getString("shortcutState",""))){
                        if(m.updateShortcuts(Collections.singletonList(shortcut(c,display))))
                            Collector.prefs(c).edit().putString("shortcutState",status).apply();
                        else retryIcon=true;
                    }
                    break;
                }
            }catch(IllegalStateException unavailable){pinned=true;retryIcon=true;}
        }
        if(widgets || pinned || reminders){
            PendingIntent tick=PendingIntent.getBroadcast(c,7,new Intent(c,CoinWidget.class).setAction(MIDNIGHT),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            long now=System.currentTimeMillis();
            Calendar midnight=Calendar.getInstance();
            midnight.add(Calendar.DATE,1);midnight.set(Calendar.HOUR_OF_DAY,0);midnight.set(Calendar.MINUTE,0);
            midnight.set(Calendar.SECOND,0);midnight.set(Calendar.MILLISECOND,0);
            long due=Math.min(midnight.getTimeInMillis(),DailyTime.nextBoundary(now));
            if(retryIcon)due=Math.min(due,now+5*60000L);
            AlarmManager am=c.getSystemService(AlarmManager.class);
            if(Collector.prefs(c).getBoolean("exact",true) && Schedule.permitted(c)){
                try{am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,due,tick);return;}
                catch(SecurityException ignored){}
            }
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,due,tick);
        }
    }
    private static final int PENDING_ID=4726;
    private static final String PENDING_CHANNEL="daily-pending";
    private static boolean pendingNotice(Context c,boolean pending){
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        boolean enabled=Collector.prefs(c).getBoolean("notify",true) &&
            (Build.VERSION.SDK_INT<33 || c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED);
        if(!enabled || !pending){manager.cancel(PENDING_ID);return enabled;}
        for(android.service.notification.StatusBarNotification entry:manager.getActiveNotifications())
            if(entry.getId()==PENDING_ID && DailyTime.confirmedToday(entry.getPostTime(),System.currentTimeMillis()))return true;
        Notification.Builder b;
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel channel=new NotificationChannel(PENDING_CHANNEL,"ממתין לאיסוף יומי",NotificationManager.IMPORTANCE_LOW);
            channel.setShowBadge(true);channel.setSound(null,null);channel.enableVibration(false);
            manager.createNotificationChannel(channel);
            b=new Notification.Builder(c,PENDING_CHANNEL).setBadgeIconType(Notification.BADGE_ICON_SMALL);
        }else b=new Notification.Builder(c);
        PendingIntent tap=PendingIntent.getBroadcast(c,47,new Intent(c,CoinWidget.class).setAction(TAP),
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        b.setSmallIcon(R.drawable.collect_glyph).setNumber(1).setContentTitle("האיסוף היומי טרם אושר")
            .setContentText("לחיצה לאיסוף המטבעות היומיים").setContentIntent(tap)
            .setPriority(Notification.PRIORITY_LOW).setOnlyAlertOnce(true).setDefaults(0).setSound(null).setVibrate(null);
        manager.notify(PENDING_ID,b.build());
        return true;
    }
    static final int CHECK_ID=4730, CONNECTION_ID=4720;
    static boolean allowed(Context c){
        return Collector.prefs(c).getBoolean("notify",true) &&
            (Build.VERSION.SDK_INT<33 || c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED);
    }
    static void clearProgress(Context c){c.getSystemService(NotificationManager.class).cancel(CHECK_ID);}
    static void progress(Context c,String title,String detail,long started){
        progress(c,title,detail,started,null,detail);
    }
    static void progress(Context c,String title,String detail,long started,Collector task,String expanded){
        if(!allowed(c)){clearProgress(c);return;}
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        Notification.Builder b;
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel channel=new NotificationChannel("coin_checks","בדיקה בתהליך",NotificationManager.IMPORTANCE_LOW);
            channel.setSound(null,null);channel.enableVibration(false);channel.setShowBadge(false);
            manager.createNotificationChannel(channel);
            b=new Notification.Builder(c,"coin_checks").setTimeoutAfter(180000L);
        }else b=new Notification.Builder(c);
        Intent open=new Intent(c,Home.class).setAction("coins.ATTEMPT")
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        b.setSmallIcon(R.drawable.collect_glyph).setContentTitle(title).setContentText(detail)
            .setOngoing(true).setOnlyAlertOnce(true).setWhen(started).setUsesChronometer(true)
            .setProgress(0,0,true).setPriority(Notification.PRIORITY_LOW).setDefaults(0).setSound(null).setVibrate(null)
            .setContentIntent(PendingIntent.getActivity(c,CHECK_ID,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        if(task!=null){
            String action=task.probe || task.accountCheck || task.diagnostic || task.claimSeen?"ביטול בדיקה":"ביטול איסוף";
            b.setStyle(new Notification.BigTextStyle().bigText(expanded))
                .addAction(android.R.drawable.ic_menu_close_clear_cancel,action,CancelOperation.button(c,task.cancelAction));
        }
        manager.notify(CHECK_ID,b.build());
    }
    static void connection(Context c,boolean connected,String issue,boolean login){
        if(issue!=null)notify(c,issue,login);
        else if(connected)c.getSystemService(NotificationManager.class).cancel(CONNECTION_ID);
    }
    static void changed(Context c,int before,int after,String worth){
        if(!WalletChange.showBadge(after,before))return;
        String delta=WalletChange.delta(0,after,before);
        String detail="יתרה: "+after+" מטבעות"+(worth==null || worth.isEmpty()?"":" · "+worth)+" · "+WalletChange.value(2,after);
        if(after>before && done(c)){
            walletNotice(c,after,worth,delta);
        }else notify(c,"שינוי ביתרה · ‎"+delta+" מטבעות",false,detail+"\nיתרה קודמת: "+before,System.currentTimeMillis());
    }
    static void notify(Context c,String text,boolean recover){notify(c,text,recover,null,System.currentTimeMillis());}
    static void collectionNotice(Context c,int reward,long at,String details){
        long now=System.currentTimeMillis();
        if(!DailyTime.confirmedToday(at,now))return;
        SharedPreferences p=Collector.prefs(c);
        int bonus=BonusJournal.roundEarned(p,now);
        int daily=reward>0?reward:p.getInt("reward",-1);
        long collected=WalletDays.collected(p,now,daily,bonus);
        String title=collected>0?"נאספו "+collected+" מטבעות בסבב":"האיסוף היומי אושר";
        String split=bonus>0?(daily>0?"איסוף יומי "+daily+" · ":"")+"בונוסים ‎+"+bonus:"";
        long extra=collected-Math.max(0,daily)-bonus;
        if(extra>0 && !split.isEmpty())split+=" · נוספים "+extra;
        String label=android.text.format.DateFormat.getTimeFormat(c).format(new Date(at));
        notify(c,title,false,details+(split.isEmpty()?"":"\n"+split)+"\nאיסוף יומי ב־"+label,now);
    }
    static void walletNotice(Context c,int count,String worth){walletNotice(c,count,worth,"");}
    static void walletNotice(Context c,int count,String worth,String delta){
        SharedPreferences p=Collector.prefs(c);
        long at=p.getLong("confirmedAt",0);
        if(!DailyTime.confirmedToday(at,System.currentTimeMillis()))return;
        String details=count<0?"ממתין לעדכון היתרה":"יתרה: "+count+" מטבעות"+
            (worth==null || worth.isEmpty()?"":" · "+worth)+" · "+WalletChange.value(2,count);
        if(!delta.isEmpty())details+=" · שינוי ‎"+delta;
        int streak=p.getInt("streak",-1);
        if(streak>=0)details+="\nרצף איסוף: "+streak+" ימים";
        int tomorrow=DailyTime.dayNumber(at)+1,slot=tomorrow%3;
        int forecast=p.getInt("forecastDate"+slot,-1)==tomorrow?p.getInt("forecastCoins"+slot,-1):-1;
        if(forecast>=0)details+="\nצפויים בסבב הבא: "+forecast+" מטבעות";
        collectionNotice(c,p.getInt("reward",-1),at,details);
    }
    static void notify(Context c,String text,boolean recover,String details,long now){
        if(!allowed(c))return;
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
        builder.setSmallIcon(R.drawable.collect_glyph).setContentTitle(text).setContentText(time).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c,recover?12:11,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        if(details!=null){
            builder.setContentTitle(text).setContentText(details.split("\n",2)[0]);
            builder.setStyle(new Notification.BigTextStyle().bigText(details));
        }
        manager.notify(details==null?CONNECTION_ID:4724,builder.build());
    }
}
