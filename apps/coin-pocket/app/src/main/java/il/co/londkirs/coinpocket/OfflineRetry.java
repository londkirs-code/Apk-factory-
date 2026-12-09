package il.co.londkirs.coinpocket;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobScheduler;
import android.content.*;
import android.net.*;

final class OfflineRetry {
    static final String ACTION="il.co.londkirs.coinpocket.NETWORK_RETRY";
    static String reason(Context c) {
        ConnectivityManager manager=c.getSystemService(ConnectivityManager.class);
        NetworkCapabilities caps=manager.getNetworkCapabilities(manager.getActiveNetwork());
        if(caps==null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))return "אין חיבור לרשת";
        if(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL))return "הרשת דורשת כניסה לפני גישה לאינטרנט";
        if(Collector.prefs(c).getBoolean("requireValidated",false) && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
            return "אנדרואיד טרם אימתה גישה לאינטרנט";
        return null;
    }
    static PendingIntent intent(Context c){
        return PendingIntent.getBroadcast(c,31,new Intent(c,Schedule.class).setAction(ACTION),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static void restore(Context c){
        long at=Collector.prefs(c).getLong("offlineNext",0);
        if(at>0)c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,intent(c));
    }
    static void clear(Context c){
        Collector.prefs(c).edit().remove("offlineNext").remove("offlineProbe").apply();
        c.getSystemService(AlarmManager.class).cancel(intent(c));
    }
    static void record(Context c,boolean probe,String reason){
        SharedPreferences p=Collector.prefs(c);
        boolean retry=p.getBoolean("auto",false) && p.getInt("offlineHours",2)>0 && (probe || !Actions.done(c));
        long now=System.currentTimeMillis(),at=p.getLong("offlineNext",0);
        SharedPreferences.Editor e=p.edit().putString("offlineReason",reason);
        if(retry){
            if(at<=now)e.putLong("offlineNext",now+p.getInt("offlineHours",2)*3600000L);
            e.putBoolean("offlineProbe",probe && (at==0 || p.getBoolean("offlineProbe",true)));
        }
        e.apply();
        if(retry)restore(c);
        if(p.getBoolean("offlineAlert",true))Actions.notify(c,"ממתין לרשת · "+reason+(retry?" · ניסיון חוזר "+android.text.format.DateFormat.format("HH:mm",p.getLong("offlineNext",0)):""),false);
    }
    static void fire(Context c){
        SharedPreferences p=Collector.prefs(c);
        long at=p.getLong("offlineNext",0);
        if(at==0)return;
        if(at>System.currentTimeMillis()){restore(c);return;}
        boolean probe=p.getBoolean("offlineProbe",false);
        if(!p.getBoolean("auto",false) || p.getInt("offlineHours",2)==0 || (!probe && Actions.done(c))){clear(c);return;}
        String reason=reason(c);
        if(reason!=null){
            long now=System.currentTimeMillis();
            SharedPreferences.Editor result=p.edit().putLong("scheduledAt",now).putString("scheduledResult","בדיקת רשת חוזרת · "+reason);
            History.add(p,result,now,"בדיקת רשת חוזרת",reason,-1,-1);
            result.apply();
            record(c,probe,reason);return;
        }
        // A separate job preserves account-only retries and survives a process restart.
        if(DailyJob.enqueueRecovery(c,probe))clear(c);
        else {p.edit().putLong("offlineNext",System.currentTimeMillis()+60000).apply();restore(c);}
    }
    static void configure(Context c,int hours){
        SharedPreferences p=Collector.prefs(c);
        p.edit().putInt("offlineHours",hours).apply();
        c.getSystemService(JobScheduler.class).cancel(DailyJob.RECOVERY);
        if(hours==0){clear(c);return;}
        if(p.contains("offlineNext")){
            p.edit().putLong("offlineNext",System.currentTimeMillis()+hours*3600000L).apply();
            restore(c);
        }
    }
}
