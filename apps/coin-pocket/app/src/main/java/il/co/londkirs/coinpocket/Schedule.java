package il.co.londkirs.coinpocket;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.Build;
import java.util.Calendar;

public class Schedule extends BroadcastReceiver {
    static final String TICK = "il.co.londkirs.coinpocket.TICK";
    static long next(Context c,long now) {
        SharedPreferences p=Collector.prefs(c);
        int hours=p.getInt("hours",0);
        if(hours>0) return now+hours*3600000L;
        Calendar at=Calendar.getInstance(); at.setTimeInMillis(now);
        int minute=p.getInt("minute",600);
        at.set(Calendar.HOUR_OF_DAY,minute/60); at.set(Calendar.MINUTE,minute%60);
        at.set(Calendar.SECOND,0); at.set(Calendar.MILLISECOND,0);
        if(at.getTimeInMillis()<=now) at.add(Calendar.DATE,1);
        return at.getTimeInMillis();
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
        if(!p.getBoolean("alarmV2",false)) {
            c.getSystemService(JobScheduler.class).cancel(DailyJob.ID);
            // Existing installs retain the original four-hour cadence.
            SharedPreferences.Editor e=p.edit().putBoolean("alarmV2",true);
            if(p.getBoolean("auto",false) && !p.contains("hours")) e.putInt("hours",4);
            e.apply();
        }
        if(!p.getBoolean("auto",false)) {
            am.cancel(tick(c,1,0));am.cancel(tick(c,2,0));
            c.getSystemService(JobScheduler.class).cancel(DailyJob.ID);
            if(p.contains("next"))p.edit().remove("next").apply();
            return;
        }
        long now=System.currentTimeMillis(), due=p.getLong("next",0);
        if(reset || due==0) due=next(c,now);
        p.edit().putLong("next",due).apply();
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
        if(TICK.equals(i.getAction())) {
            if(!p.getBoolean("auto",false) || i.getLongExtra("due",-1)!=p.getLong("next",0)) return;
            arm(c,true);
            if(!Collector.day().equals(p.getString("day",""))) {
                JobScheduler js=c.getSystemService(JobScheduler.class);
                boolean pending=false;
                for(JobInfo job:js.getAllPendingJobs()) if(job.getId()==DailyJob.ID) pending=true;
                if(!pending) DailyJob.enqueue(c);
            }
        } else arm(c,Intent.ACTION_TIME_CHANGED.equals(i.getAction()) || Intent.ACTION_TIMEZONE_CHANGED.equals(i.getAction()));
    }
}
