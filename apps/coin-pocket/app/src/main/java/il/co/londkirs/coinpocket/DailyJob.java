package il.co.londkirs.coinpocket;

import android.app.job.*;
import android.content.*;

public class DailyJob extends JobService {
    static final int ID = 4721;
    Collector run;
    static void enqueue(Context c) {
        JobInfo job=new JobInfo.Builder(ID,new ComponentName(c,DailyJob.class))
            .setRequiredNetworkType(Collector.prefs(c).getBoolean("wifi",false)?JobInfo.NETWORK_TYPE_UNMETERED:JobInfo.NETWORK_TYPE_ANY)
            .setPersisted(true).setMinimumLatency(0).build();
        c.getSystemService(JobScheduler.class).schedule(job);
    }
    public boolean onStartJob(JobParameters p) {
        if (!Collector.prefs(this).getBoolean("auto", false) || Collector.day().equals(Collector.prefs(this).getString("day","")) || Collector.current != null) return false;
        run = new Collector(this, () -> { if (run != null) { run = null; jobFinished(p,false); } });
        run.start();
        return true;
    }
    public boolean onStopJob(JobParameters p) {
        Collector stopped = run; run = null;
        if (stopped != null) stopped.finish("בדיקת הרקע הופסקה", false);
        return true;
    }
}
