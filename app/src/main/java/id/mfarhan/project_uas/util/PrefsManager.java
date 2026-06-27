package id.mfarhan.project_uas.util;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefsManager {

    private static final String PREF_NAME = "CashBlowPrefs";

    private static final String KEY_USERNAME         = "username";
    private static final String KEY_TTS_SPEED        = "tts_speed";
    private static final String KEY_TTS_PITCH        = "tts_pitch";
    private static final String KEY_REMINDER_ENABLED = "reminder_enabled";
    private static final String KEY_REMINDER_HOUR    = "reminder_hour";
    private static final String KEY_REMINDER_MINUTE  = "reminder_minute";
    private static final String KEY_FIRST_RUN        = "first_run";

    private static final String DEFAULT_USERNAME       = "";
    private static final float  DEFAULT_TTS_SPEED      = 1.0f;
    private static final float  DEFAULT_TTS_PITCH      = 1.0f;
    private static final boolean DEFAULT_REMINDER      = true;
    private static final int    DEFAULT_REMINDER_HOUR  = 20;
    private static final int    DEFAULT_REMINDER_MINUTE = 0;

    private final SharedPreferences prefs;
    private final SharedPreferences.Editor editor;

    public PrefsManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = prefs.edit();
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, DEFAULT_USERNAME);
    }
    public void setUsername(String name) {
        editor.putString(KEY_USERNAME, name).apply();
    }

    public float getTtsSpeed() {
        return prefs.getFloat(KEY_TTS_SPEED, DEFAULT_TTS_SPEED);
    }
    public void setTtsSpeed(float speed) {
        editor.putFloat(KEY_TTS_SPEED, speed).apply();
    }

    public float getTtsPitch() {
        return prefs.getFloat(KEY_TTS_PITCH, DEFAULT_TTS_PITCH);
    }
    public void setTtsPitch(float pitch) {
        editor.putFloat(KEY_TTS_PITCH, pitch).apply();
    }

    public boolean isReminderEnabled() {
        return prefs.getBoolean(KEY_REMINDER_ENABLED, DEFAULT_REMINDER);
    }
    public void setReminderEnabled(boolean enabled) {
        editor.putBoolean(KEY_REMINDER_ENABLED, enabled).apply();
    }

    public int getReminderHour() {
        return prefs.getInt(KEY_REMINDER_HOUR, DEFAULT_REMINDER_HOUR);
    }
    public void setReminderHour(int hour) {
        editor.putInt(KEY_REMINDER_HOUR, hour).apply();
    }

    public int getReminderMinute() {
        return prefs.getInt(KEY_REMINDER_MINUTE, DEFAULT_REMINDER_MINUTE);
    }
    public void setReminderMinute(int minute) {
        editor.putInt(KEY_REMINDER_MINUTE, minute).apply();
    }

    public String getReminderTimeString() {
        return String.format("%02d:%02d", getReminderHour(), getReminderMinute());
    }

    public boolean isFirstRun() {
        return prefs.getBoolean(KEY_FIRST_RUN, true);
    }
    public void setFirstRunDone() {
        editor.putBoolean(KEY_FIRST_RUN, false).apply();
    }
}
