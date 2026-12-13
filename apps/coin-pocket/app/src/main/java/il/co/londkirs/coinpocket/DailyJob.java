package il.co.londkirs.coinpocket;

import android.app.job.*;
import android.content.*;

public class DailyJob extends JobService {
    static final int ID = 4721, MANUAL = 4722, RECOVERY = 4723, TEST = 4725, BOOT = 4727;
    int activeId;
    Collector run;
    static void enqueue(Context c) {
        enqueue(c,"תזמון ברקע");
    }
    static void enqueue(Context c,String source){schedule(c,ID,source,false);}
    static boolean enqueueRecovery(Context c,boolean probe){return schedule(c,RECOVERY,"ניסיון חוזר לאחר חוסר רשת",probe);}
    static boolean schedule(Context c,int id,String source,boolean probe){
        android.os.PersistableBundle data=new android.os.PersistableBundle();
        if(id==BOOT)data.putLong("bootAt",System.currentTimeMillis());
        data.putString("source",source);data.putBoolean("probe",probe);
        JobInfo job=new JobInfo.Builder(id,new ComponentName(c,DailyJob.class)).setExtras(data)
            .setRequiredNetworkType(Collector.prefs(c).getBoolean("wifi",false)?JobInfo.NETWORK_TYPE_UNMETERED:JobInfo.NETWORK_TYPE_ANY)
            .setBackoffCriteria(5 * 60_000L, JobInfo.BACKOFF_POLICY_LINEAR)
            .setPersisted(id!=BOOT).build();
        return c.getSystemService(JobScheduler.class).schedule(job)==JobScheduler.RESULT_SUCCESS;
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
    static boolean test(Context c){
        JobScheduler scheduler=c.getSystemService(JobScheduler.class);
        for(JobInfo job:scheduler.getAllPendingJobs())if(job.getId()==TEST)return true;
        long delay=120000L;
        android.os.PersistableBundle extras=new android.os.PersistableBundle();
        extras.putLong("due",System.currentTimeMillis()+delay);
        return scheduler.schedule(new JobInfo.Builder(TEST,new ComponentName(c,DailyJob.class))
            .setExtras(extras).setMinimumLatency(delay).setOverrideDeadline(delay+1000).build())==JobScheduler.RESULT_SUCCESS;
    }
    public boolean onStartJob(JobParameters p) {
        boolean test=p.getJobId()==TEST;
        if(test){
            if(Collector.current!=null){jobFinished(p,true);return true;}
            activeId=TEST;
            run=Collector.inspect(this,()->{if(run!=null){run=null;jobFinished(p,false);}});
            run.diagnostic=true;run.testDue=p.getExtras().getLong("due");run.source="בדיקת רקע יזומה";
            android.content.SharedPreferences prefs=Collector.prefs(this);
            android.content.SharedPreferences.Editor log=prefs.edit();
            History.add(prefs,log,System.currentTimeMillis(),run.source,"אנדרואיד הפעילה את הבדיקה",-1,-1);
            log.apply();
            Collector testRun=run;
            new android.os.Handler(getMainLooper()).post(()->{if(run==testRun)testRun.start();});
            return true;
        }
        boolean manual=p.getJobId()==MANUAL;
        boolean boot=p.getJobId()==BOOT;
        if(boot || Schedule.BOOT_SOURCE.equals(p.getExtras().getString("source"))){
            long now=System.currentTimeMillis();
            if(!boot || !Schedule.bootEnabled(Collector.prefs(this)) ||
                !DailyTime.confirmedToday(p.getExtras().getLong("bootAt",0),now) ||
                !DailyTime.collectionDue(now,Collector.prefs(this).getLong("confirmedAt",0)))return false;
        }
        boolean recovery=p.getJobId()==RECOVERY;
        boolean probe=(manual || recovery) && !DailyTime.collectionDue(System.currentTimeMillis(),
            Collector.prefs(this).getLong("confirmedAt",0));
        if(recovery && Collector.prefs(this).getInt("offlineHours",2)==0)return false;
        if(!manual)Collector.prefs(this).edit().putLong("scheduledAt",System.currentTimeMillis()).putString("scheduledResult",Actions.done(this)?"דולג · האיסוף כבר אושר":Collector.current!=null?"בדיקה אחרת מתבצעת":"הבדיקה התחילה").apply();
        if ((!manual && !boot && !Collector.prefs(this).getBoolean("auto",false)) || (!probe && Actions.done(this)))return false;
        if(Collector.current!=null){
            if(!manual){jobFinished(p,true);return true;}
            return false;
        }
        if(!manual)Collector.prefs(this).edit().putBoolean("missedSchedule","השלמת תזמון שפוספס".equals(p.getExtras().getString("source"))).apply();
        activeId=p.getJobId();
        run = new Collector(this, () -> {
            if (run == null) return;
            boolean retry = !manual && run.retryableConnectionFailure && !Actions.done(this)
                && (boot ? Schedule.bootEnabled(Collector.prefs(this)) : Collector.prefs(this).getBoolean("auto", false));
            run = null;
            if (retry) {
                Collector.prefs(this).edit().putString("scheduledResult",
                    "החיבור לאתר נכשל · ממתין לניסיון נוסף ברקע").apply();
                Actions.refresh(this);
            }
            jobFinished(p, retry);
        });
        run.probe=probe;
        run.source=p.getExtras().getString("source",manual?"גישה מהירה":"תזמון ברקע");
        run.start();
        return true;
    }
    public boolean onStopJob(JobParameters p) {
        if(activeId!=p.getJobId())return false;
        Collector stopped = run; run = null;
        if(stopped!=null && stopped.diagnostic){stopped.finish("אנדרואיד הפסיקה את בדיקת הרקע",false);return false;}
        String offline=OfflineRetry.reason(this);
        if (stopped != null && !stopped.claimSeen && offline!=null){
            stopped.finish(offline,false);return false;
        }
        if (stopped != null) stopped.finish("בדיקת הרקע הופסקה", false);
        return true;
    }
}
