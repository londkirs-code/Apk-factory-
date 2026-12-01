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
            .setPersisted(true).setMinimumLatency(0).build();
        c.getSystemService(JobScheduler.class).schedule(job);
    }
    static boolean manual(Context c) {
        JobScheduler js=c.getSystemService(JobScheduler.class);
        for(JobInfo job:js.getAllPendingJobs()) if(job.getId()==MANUAL)return true;
        JobInfo.Builder b=new JobInfo.Builder(MANUAL,new ComponentName(c,DailyJob.class));
        if(android.os.Build.VERSION.SDK_INT>=31)b.setExpedited(true);else b.setOverrideDeadline(0);
        if(js.schedule(b.build())==JobScheduler.RESULT_SUCCESS)return true;
        return js.schedule(new JobInfo.Builder(MANUAL,new ComponentName(c,DailyJob.class)).setOverrideDeadline(0).build())==JobScheduler.RESULT_SUCCESS;
    }
    public boolean onStartJob(JobParameters p) {
        boolean manual=p.getJobId()==MANUAL;
        if ((!manual && !Collector.prefs(this).getBoolean("auto",false)) || Actions.done(this))return false;
        if(Collector.current!=null){
            if(Collector.current.probe){jobFinished(p,true);return true;}
            return false;
        }
        activeId=p.getJobId();
        run = new Collector(this, () -> { if (run != null) { run = null; jobFinished(p,false); } });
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
