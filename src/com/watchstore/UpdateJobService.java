package com.watchstore;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/** 后台定期检查更新（6 小时一次），有可更新应用就发系统通知。 */
public class UpdateJobService extends JobService {

    public static final int JOB_ID = 1001;

    /** 按设置里的间隔（小时）重排周期任务；0 表示关闭。 */
    public static void schedule(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) return;
            int hours = Prefs.intervalHours(c);
            if (hours <= 0 || !Notifier.enabled(c)) {
                js.cancel(JOB_ID);
                return;
            }
            JobInfo.Builder b = new JobInfo.Builder(JOB_ID, new ComponentName(c, UpdateJobService.class));
            b.setPeriodic(hours * 3600L * 1000L);
            b.setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
            b.setPersisted(true);
            js.schedule(b.build());
        } catch (Exception e) {
            // 部分定制系统不允许周期任务，忽略即可
        }
    }

    @Override
    public boolean onStartJob(final JobParameters params) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (Notifier.enabled(UpdateJobService.this)) {
                        StoreIndex idx = StoreIndex.fetch(UpdateJobService.this);
                        Notifier.notifyUpdates(UpdateJobService.this, idx, false);
                    }
                } catch (Exception e) {
                    // 网络失败下次再试
                }
                jobFinished(params, false);
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
