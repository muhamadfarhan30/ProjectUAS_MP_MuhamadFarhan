package id.mfarhan.project_uas.reminder;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import id.mfarhan.project_uas.service.ReminderService;

import id.mfarhan.project_uas.MainActivity;
import id.mfarhan.project_uas.R;

public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        
        Intent mainIntent = new Intent(context, MainActivity.class);
        mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        mainIntent.putExtra("FROM_REMINDER", true);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(
                context, ReminderManager.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_mic)
                .setContentTitle("Cash Blow")
                .setContentText("Jangan lupa mencatat transaksi hari ini.")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Jangan lupa mencatat transaksi hari ini. Ketuk untuk membuka Cash Blow."))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat nm = NotificationManagerCompat.from(context);
            nm.notify(ReminderManager.NOTIFICATION_ID, builder.build());
        } catch (SecurityException e) {
            
        }

        ReminderService.rescheduleFromPrefs(context);
    }
}
