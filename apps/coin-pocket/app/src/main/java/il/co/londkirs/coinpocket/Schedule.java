package il.co.londkirs.coinpocket;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.Build;
import java.util.Calendar;

public class Schedule extends BroadcastReceiver {
    static final String BOOT_SOURCE="איסוף לאחר הפעלת הטלפון";
    static final String TICK = "il.co.londkirs.coinpocket.TICK";
    static boolean bootEnabled(SharedPreferences p){return p.getBoolean("onBoot",p.getBoolean("auto",false));}
    static long next(Context c,long now) {
        SharedPreferences p=Collector.prefs(c);
        return DailyTime.next(now, p.getInt("minute", DailyTime.DEFAULT_MINUTE), p.getInt("retryHours",0), p.getLong("confirmedAt",0));
    }
    static boolean catchUp(Context c){
        SharedPreferences p=Collector.prefs(c);
        if(!p.getBoolean("auto",false) || Collector.current!=null || !DailyTime.missed(System.currentTimeMillis(),
                p.getInt("minute",DailyTime.DEFAULT_MINUTE),p.getLong("dailyAttempt",0),p.getLong("confirmedAt",0)))return false;
        dispatch(c,"השלמת תזמון שפוספס");
        return true;
    }
    static void dispatch(Context c,String source){
        if(Actions.done(c) || !DailyTime.open(System.currentTimeMillis()))return;
        boolean checking=Collector.current==null;
        if(checking)Actions.progress(c,"בודק את מצב האיסוף",source,System.currentTimeMillis());
        try{dispatchReady(c,source);}
        finally{if(checking && Collector.current==null)Actions.clearProgress(c);}
    }
    private static void dispatchReady(Context c,String source){
        SharedPreferences p=Collector.prefs(c);
        String offline=OfflineRetry.reason(c);
        long now=System.currentTimeMillis();
        if(offline!=null){
            SharedPreferences.Editor result=p.edit().putLong("dailyAttempt",now).putLong("scheduledAt",now).putString("scheduledResult",source+" · "+offline);
            History.add(p,result,now,source,offline,-1,-1);
            result.apply();
            OfflineRetry.record(c,false,offline);
            return;
        }
        for(JobInfo job:c.getSystemService(JobScheduler.class).getAllPendingJobs())if(job.getId()==DailyJob.ID)return;
        DailyJob.enqueue(c,source);
    }
    static boolean permitted(Context c) {
        return Build.VERSION.SDK_INT<31 || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }
    static PendingIntent tick(Context c,int id,long due) {
        Intent i=new Intent(c,Schedule.class).setAction(TICK).putExtra("due",due);
        return PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static void arm(Context c,boolean reset) {
        SharedPreferences p=Collector.prefs(c);
        AlarmManager am=c.getSystemService(AlarmManager.class);
        if(!p.getBoolean("dailyV3",false)) {
            c.getSystemService(JobScheduler.class).cancel(DailyJob.ID);
            SharedPreferences.Editor e=p.edit().putBoolean("dailyV3",true).remove("hours").remove("next");
            if(p.contains("hours")) e.putInt("retryHours",p.getInt("hours",0));
            if(!p.contains("auto")) e.putBoolean("auto",true);
            long last=p.getLong("last",0);
            if(last>0 && Collector.rewardDay(last).equals(p.getString("day",""))) e.putLong("confirmedAt",last);
            e.apply();
            reset=true;
        }
        if(!p.contains("onBoot"))p.edit().putBoolean("onBoot",bootEnabled(p)).apply();
        if(!p.getBoolean("auto",false)) {
            OfflineRetry.clear(c);c.getSystemService(JobScheduler.class).cancel(DailyJob.RECOVERY);
            am.cancel(tick(c,1,0));am.cancel(tick(c,2,0));
            c.getSystemService(JobScheduler.class).cancel(DailyJob.ID);
            if(p.contains("next")){p.edit().remove("next").apply();Actions.refresh(c);}
            return;
        }
        long now=System.currentTimeMillis(), due=p.getLong("next",0);
        if(reset || due==0) due=next(c,now);
        if(p.getLong("next",0)!=due){p.edit().putLong("next",due).apply();Actions.refresh(c);}
        // Keep a separate inexact alarm in case exact access is later revoked.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,due,tick(c,1,due));
        PendingIntent exact=tick(c,2,due);
        am.cancel(exact);
        if(p.getBoolean("exact",true) && permitted(c)) {
            try { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,due,exact); }
            catch(SecurityException ignored) { /* The inexact alarm remains scheduled. */ }
        }
    }
    public void onReceive(Context c,Intent i) {
        SharedPreferences p=Collector.prefs(c);
        if(OfflineRetry.ACTION.equals(i.getAction())){OfflineRetry.fire(c);return;}
        if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())){
            boolean checking=Collector.current==null && p.getBoolean("onBoot",p.getBoolean("auto",true));
            if(checking)Actions.progress(c,"בודק אם נדרש איסוף","הפעלת הטלפון",System.currentTimeMillis());
            try{
                arm(c,true);Actions.refresh(c);
                if(p.getBoolean("auto",false))OfflineRetry.restore(c);
                if(bootEnabled(p) && DailyTime.collectionDue(System.currentTimeMillis(),p.getLong("confirmedAt",0)))
                    DailyJob.schedule(c,DailyJob.BOOT,BOOT_SOURCE,false);
            }finally{
                if(checking && Collector.current==null)Actions.clearProgress(c);
            }
            return;
        }
        if(TICK.equals(i.getAction())) {
            if(!p.getBoolean("auto",false) || i.getLongExtra("due",-1)!=p.getLong("next",0)) return;
            boolean done=Actions.done(c);
            p.edit().putLong("scheduledAt",System.currentTimeMillis()).putString("scheduledResult",done?"דולג · האיסוף כבר אושר":"ממתין להרצת אנדרואיד ולרשת").apply();
            arm(c,true);
            if(!done)dispatch(c,"תזמון ברקע");
            Actions.refresh(c);
        } else { OfflineRetry.restore(c); catchUp(c); Actions.refresh(c); arm(c,Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction()) || Intent.ACTION_TIME_CHANGED.equals(i.getAction()) || Intent.ACTION_TIMEZONE_CHANGED.equals(i.getAction())); }
    }
}
