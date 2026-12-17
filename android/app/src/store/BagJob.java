package store.almasdar;

import android.app.job.*;
import android.content.*;

/** The offline bag: when the phone lands on Wi-Fi, everything in the bag is queued and downloaded. */
public class BagJob extends JobService {
  static final int JOB = 79;

  static void schedule(Context c) {
    try {
      JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
      for (JobInfo p : js.getAllPendingJobs()) if (p.getId() == JOB) return;
      js.schedule(new JobInfo.Builder(JOB, new ComponentName(c, BagJob.class))
          .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).setPeriodic(2L * 3600 * 1000).setPersisted(true).build());
    } catch (Exception e) { }
  }

  @Override public boolean onStartJob(final JobParameters p) {
    new Thread(() -> { try { LiteUI.enqueueBag(getApplicationContext()); } catch (Throwable e) { } jobFinished(p, false); }).start();
    return true;
  }
  @Override public boolean onStopJob(JobParameters p) { return true; }
}
