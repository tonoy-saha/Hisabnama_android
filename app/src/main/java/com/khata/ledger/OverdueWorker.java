package com.khata.ledger;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class OverdueWorker extends Worker {

    public OverdueWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    public static void scheduleDailyCheck(Context context) {
        PeriodicWorkRequest workRequest = new PeriodicWorkRequest.Builder(
                OverdueWorker.class, 24, TimeUnit.HOURS)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "hisabnama_overdue_work",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest);
    }

    @NonNull
    @Override
    public Result doWork() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return Result.success(); // Do nothing if signed out
        }

        final CountDownLatch latch = new CountDownLatch(1);
        DataStore.get().load(user.getUid(), success -> {
            if (success) {
                OverdueNotificationReceiver.checkAndNotifyOverdue(getApplicationContext());
            }
            latch.countDown();
        });

        try {
            latch.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }

        return Result.success();
    }
}
