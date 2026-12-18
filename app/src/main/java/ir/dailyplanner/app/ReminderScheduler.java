package ir.dailyplanner.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Creates and cancels task reminder alarms. */
public final class ReminderScheduler {
    private static final String EXTRA_TASK_ID = "task_id";
    private static final long MINIMUM_TRIGGER_DELAY_MS = 1_500L;
    private static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm";

    private ReminderScheduler() {
        // Utility class.
    }

    private static PendingIntent createPendingIntent(Context context, long taskId) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(EXTRA_TASK_ID, taskId);

        return PendingIntent.getBroadcast(
                context,
                (int) taskId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void cancel(Context context, long taskId) {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        PendingIntent pendingIntent = createPendingIntent(context, taskId);
        alarmManager.cancel(pendingIntent);
        pendingIntent.cancel();
    }

    public static void schedule(Context context, Task task) {
        if (task == null) {
            return;
        }

        // Always remove the previous alarm first so edits cannot leave stale reminders.
        cancel(context, task.id);
        if (!task.reminderEnabled || task.done
                || task.date == null || task.date.isEmpty()
                || task.time == null || task.time.isEmpty()) {
            return;
        }

        try {
            String normalizedDate = task.date.replace('/', '-');
            SimpleDateFormat formatter =
                    new SimpleDateFormat(DATE_TIME_PATTERN, Locale.US);
            formatter.setLenient(false);

            Date reminderDate = formatter.parse(normalizedDate + " " + task.time);
            if (reminderDate == null) {
                return;
            }

            long triggerAtMillis = reminderDate.getTime();
            if (triggerAtMillis > System.currentTimeMillis() + MINIMUM_TRIGGER_DELAY_MS) {
                scheduleAt(context, task.id, triggerAtMillis);
            }
        } catch (java.text.ParseException ignored) {
            // Invalid or incomplete dates must not create an alarm.
        }
    }

    public static void scheduleAt(Context context, long taskId, long triggerAtMillis) {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        PendingIntent pendingIntent = createPendingIntent(context, taskId);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }
    }
}
