package ir.dailyplanner.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Creates, schedules, and cancels task reminder alarms. */
public final class ReminderScheduler {
    private static final String EXTRA_TASK_ID = "task_id";
    private static final long MINIMUM_TRIGGER_DELAY_MS = 1_500L;
    private static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm";

    private ReminderScheduler() {
    }

    private static PendingIntent createPendingIntent(Context context, long taskId) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        return PendingIntent.getBroadcast(
                context, (int) taskId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent createSnoozePendingIntent(Context context, long taskId) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ReminderReceiver.ACTION_SNOOZE_TRIGGER);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        // A distinct action gives snooze its own PendingIntent, separate from the original alarm.
        return PendingIntent.getBroadcast(
                context, (int) taskId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void cancelOriginal(Context context, long taskId) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) return;
        PendingIntent pending = createPendingIntent(context, taskId);
        manager.cancel(pending);
        pending.cancel();
    }

    public static void cancel(Context context, long taskId) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) return;

        PendingIntent original = createPendingIntent(context, taskId);
        manager.cancel(original);
        original.cancel();

        PendingIntent snooze = createSnoozePendingIntent(context, taskId);
        manager.cancel(snooze);
        snooze.cancel();
    }

    public static void schedule(Context context, Task task) {
        if (task == null) return;

        // Refresh only the original reminder; do not erase an active five-minute snooze.
        cancelOriginal(context, task.id);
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
            if (reminderDate == null) return;

            long triggerAtMillis = reminderDate.getTime();
            if (triggerAtMillis > System.currentTimeMillis() + MINIMUM_TRIGGER_DELAY_MS) {
                schedulePendingIntent(context, createPendingIntent(context, task.id), triggerAtMillis);
            }
        } catch (java.text.ParseException ignored) {
            // Invalid or incomplete dates must not create an alarm.
        }
    }

    /** Schedules a five-minute snooze independently from the task's original reminder. */
    public static void scheduleAt(Context context, long taskId, long triggerAtMillis) {
        schedulePendingIntent(
                context, createSnoozePendingIntent(context, taskId), triggerAtMillis);
    }

    private static void schedulePendingIntent(
            Context context, PendingIntent pendingIntent, long triggerAtMillis) {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Inexact fallback is used only when Android has not granted exact-alarm access.
                alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else {
                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        } catch (SecurityException denied) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else {
                alarmManager.set(
                        AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        }
    }
}
