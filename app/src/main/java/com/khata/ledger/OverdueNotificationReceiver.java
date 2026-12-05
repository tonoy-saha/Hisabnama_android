package com.khata.ledger;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OverdueNotificationReceiver extends BroadcastReceiver {
    public static final String CHANNEL_ID = "hisabnama_overdue_channel";
    public static final int NOTIFICATION_ID = 1001;

    @Override
    public void onReceive(Context context, Intent intent) {
        checkAndNotifyOverdue(context);
    }

    public static void checkAndNotifyOverdue(Context context) {
        DataStore ds = DataStore.get();
        if (!ds.isLoaded()) return;

        int count = getOverdueCount(ds.entries);
        if (count <= 0) return;

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Payment Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Notifications for overdue customer balances");
            manager.createNotificationChannel(channel);
        }

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0)
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(context.getString(R.string.app_name) + " - " + context.getString(R.string.overdueHeading))
                .setContentText(count + " customer(s) have overdue payments (30+ days).")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        manager.notify(NOTIFICATION_ID, builder.build());
    }

    public static int getOverdueCount(List<Ledger> entries) {
        if (entries == null) return 0;
        java.util.Set<String> parties = new java.util.HashSet<>();
        for (Ledger e : entries) {
            if (!e.getParty().isEmpty()) {
                parties.add(e.getParty());
            }
        }
        int count = 0;
        for (String party : parties) {
            double due = Util.getPartyBalanceDue(entries, party);
            long days = Util.getPartyOverdueDays(entries, party);
            if (due > 0 && days >= 30) {
                count++;
            }
        }
        return count;
    }
}
