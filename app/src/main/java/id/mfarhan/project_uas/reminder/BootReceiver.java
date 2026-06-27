package id.mfarhan.project_uas.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import id.mfarhan.project_uas.service.ReminderService;
import id.mfarhan.project_uas.util.PrefsManager;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            ReminderService.rescheduleFromPrefs(context);
        }
    }
}
