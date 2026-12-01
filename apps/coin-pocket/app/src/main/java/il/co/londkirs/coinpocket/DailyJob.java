package il.co.londkirs.coinpocket;

import android.app.job.*;
import android.content.*;

public class DailyJob extends JobService {
    static final int ID = 4721;
    Collector run;
    static boolean schedule(Context c, boolean enable) {
        JobScheduler js = (JobScheduler)c.getSystemService(JOB_SCHEDULER_SERVICE);
        if (enable) {
            JobInfo job = new JobInfo.Builder(ID, new ComponentName(c, DailyJob.class))
                .setPeriodic(4L * 60 * 60 * 1000).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build();
            if (js.schedule(job) != JobScheduler.RESULT_SUCCESS) return false;
        } else js.cancel(ID);
        Collector.prefs(c).edit().putBoolean("auto", enable).apply();
        return true;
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
