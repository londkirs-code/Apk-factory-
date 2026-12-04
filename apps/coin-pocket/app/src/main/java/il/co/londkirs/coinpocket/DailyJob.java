package il.co.londkirs.coinpocket;

import android.app.job.*;
import android.content.*;

public class DailyJob extends JobService {
    static final int ID = 4721, MANUAL = 4722;
    int activeId;
    Collector run;
    static void enqueue(Context c) {
        JobInfo job=new JobInfo.Builder(ID,new ComponentName(c,DailyJob.class))
            .setRequiredNetworkType(Collector.prefs(c).getBoolean("wifi",false)?JobInfo.NETWORK_TYPE_UNMETERED:JobInfo.NETWORK_TYPE_ANY)
            .setBackoffCriteria(5 * 60_000L, JobInfo.BACKOFF_POLICY_LINEAR)
            .setPersisted(true).build();
        c.getSystemService(JobScheduler.class).schedule(job);
    }
    static boolean manual(Context c,String source) {
        JobScheduler js=c.getSystemService(JobScheduler.class);
        for(JobInfo job:js.getAllPendingJobs()) if(job.getId()==MANUAL)return true;
        android.os.PersistableBundle extras=new android.os.PersistableBundle();
        extras.putString("source",source);
        JobInfo.Builder b=new JobInfo.Builder(MANUAL,new ComponentName(c,DailyJob.class)).setExtras(extras);
        if(android.os.Build.VERSION.SDK_INT>=31)b.setExpedited(true);else b.setOverrideDeadline(0);
        if(js.schedule(b.build())==JobScheduler.RESULT_SUCCESS)return true;
        return js.schedule(new JobInfo.Builder(MANUAL,new ComponentName(c,DailyJob.class)).setExtras(extras).setOverrideDeadline(0).build())==JobScheduler.RESULT_SUCCESS;
    }
    public boolean onStartJob(JobParameters p) {
        boolean manual=p.getJobId()==MANUAL;
        if(!manual)Collector.prefs(this).edit().putLong("scheduledAt",System.currentTimeMillis()).putString("scheduledResult",Actions.done(this)?"דולג · האיסוף כבר אושר":Collector.current!=null?"בדיקה אחרת מתבצעת":"הבדיקה התחילה").apply();
        if ((!manual && !Collector.prefs(this).getBoolean("auto",false)) || Actions.done(this))return false;
        if(Collector.current!=null){
            if(!manual || Collector.current.probe){jobFinished(p,true);return true;}
            return false;
        }
        activeId=p.getJobId();
        run = new Collector(this, () -> {
            if (run == null) return;
            boolean retry = !manual && run.retryableConnectionFailure && !Actions.done(this)
                && Collector.prefs(this).getBoolean("auto", false);
            run = null;
            if (retry) {
                Collector.prefs(this).edit().putString("scheduledResult",
                    "החיבור לאתר נכשל · ממתין לניסיון נוסף ברקע").apply();
                Actions.refresh(this);
            }
            jobFinished(p, retry);
        });
        run.source=manual?p.getExtras().getString("source","גישה מהירה"):"תזמון ברקע";
        run.start();
        return true;
    }
    public boolean onStopJob(JobParameters p) {
        if(activeId!=p.getJobId())return false;
        Collector stopped = run; run = null;
        if (stopped != null) stopped.finish("בדיקת הרקע הופסקה", false);
        return true;
    }
}
