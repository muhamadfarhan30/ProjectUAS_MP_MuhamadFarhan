package id.mfarhan.project_uas.service;

import android.content.Context;

import id.mfarhan.project_uas.reminder.ReminderManager;
import id.mfarhan.project_uas.util.PrefsManager;

public class ReminderService {

    private ReminderService() {}

    public static void enable(Context context) {
        PrefsManager prefs = new PrefsManager(context);
        prefs.setReminderEnabled(true);
        ReminderManager.schedule(context, prefs.getReminderHour(), prefs.getReminderMinute());
    }

    public static void disable(Context context) {
        PrefsManager prefs = new PrefsManager(context);
        prefs.setReminderEnabled(false);
        ReminderManager.cancel(context);
    }

    public static void updateTime(Context context, int hour, int minute) {
        PrefsManager prefs = new PrefsManager(context);
        prefs.setReminderHour(hour);
        prefs.setReminderMinute(minute);
        if (prefs.isReminderEnabled()) {
            ReminderManager.schedule(context, hour, minute);
        }
    }

    public static void rescheduleFromPrefs(Context context) {
        PrefsManager prefs = new PrefsManager(context);
        if (prefs.isReminderEnabled()) {
            ReminderManager.schedule(context, prefs.getReminderHour(), prefs.getReminderMinute());
        }
    }
}
