package ir.dailyplanner.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Restores scheduled reminders and an active focus timer after device reboot. */
public class BootReceiver extends BroadcastReceiver {
    private static final String FOCUS_PREFERENCES = "pomodoro_state";
    private static final String KEY_TIMER_RUNNING = "running";
    private static final String KEY_TIMER_DEADLINE = "deadline";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }

        restoreTaskReminders(context);
        restoreFocusTimer(context);
    }

    private void restoreTaskReminders(Context context) {
        DatabaseHelper database = new DatabaseHelper(context);
        try {
            for (Task task : database.all()) {
                if (task.reminderEnabled && !task.done) {
                    ReminderScheduler.schedule(context, task);
                }
            }
        } finally {
            database.close();
        }
    }

    private void restoreFocusTimer(Context context) {
        SharedPreferences preferences =
                context.getSharedPreferences(FOCUS_PREFERENCES, Context.MODE_PRIVATE);
        if (!preferences.getBoolean(KEY_TIMER_RUNNING, false)) {
            return;
        }

        long deadline = preferences.getLong(KEY_TIMER_DEADLINE, 0L);
        if (deadline > System.currentTimeMillis()) {
            FocusTimerReceiver.schedule(context, deadline);
            return;
        }

        Intent finishIntent = new Intent(context, FocusTimerReceiver.class);
        finishIntent.setAction(FocusTimerReceiver.ACTION_FINISH);
        context.sendBroadcast(finishIntent);
    }
}
