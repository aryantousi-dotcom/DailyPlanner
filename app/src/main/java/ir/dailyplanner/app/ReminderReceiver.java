package ir.dailyplanner.app;

import android.app.*;
import android.content.*;
import android.graphics.drawable.Icon;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
    public static final String CHANNEL = "task_reminders";
    public static final String ACTION_DONE = "ir.dailyplanner.app.ALARM_DONE";
    public static final String ACTION_SNOOZE = "ir.dailyplanner.app.ALARM_SNOOZE";
    public static final String ACTION_SNOOZE_TRIGGER = "ir.dailyplanner.app.ALARM_SNOOZE_TRIGGER";
    public static final String ACTION_DISMISS = "ir.dailyplanner.app.ALARM_DISMISS";

    @Override
    public void onReceive(Context context, Intent intent) {
        long taskId = intent.getLongExtra("task_id", -1);
        if (taskId < 0) return;

        String action = intent.getAction();
        DatabaseHelper db = new DatabaseHelper(context);
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        int notificationId = (int) (taskId & 0x7fffffff);

        if (ACTION_DONE.equals(action)) {
            Task task = db.get(taskId);
            if (task != null && !task.done) {
                long next = db.completeAndRepeat(taskId);
                ReminderScheduler.cancel(context, taskId);
                if (next > 0) ReminderScheduler.schedule(context, db.get(next));
            }
            stopAlarmAudio(context);
            if (manager != null) manager.cancel(notificationId);
            db.close();
            return;
        }

        if (ACTION_SNOOZE.equals(action)) {
            Task task = db.get(taskId);
            if (task != null && !task.done) {
                ReminderScheduler.scheduleAt(context, taskId,
                        System.currentTimeMillis() + 5 * 60 * 1000L);
            }
            stopAlarmAudio(context);
            if (manager != null) manager.cancel(notificationId);
            db.close();
            return;
        }

        if (ACTION_DISMISS.equals(action)) {
            stopAlarmAudio(context);
            if (manager != null) manager.cancel(notificationId);
            db.close();
            return;
        }

        Task task = db.get(taskId);
        db.close();
        if (task == null || task.done) return;

        boolean notificationsEnabled = context.getSharedPreferences("settings", 0)
                .getBoolean("notifications_enabled", true);

        Intent open = new Intent(context, AlarmActivity.class);
        open.putExtra("task_id", taskId);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context, notificationId, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (manager != null && Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL, "آلارم فعالیت‌ها", NotificationManager.IMPORTANCE_HIGH));
        }

        String message = task.alarmMessage == null || task.alarmMessage.trim().isEmpty()
                ? "زمان انجام فعالیت فرا رسیده است" : task.alarmMessage.trim();

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL)
                : new Notification.Builder(context);

        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(task.title)
                .setContentText(message)
                .setStyle(new Notification.BigTextStyle().bigText(message))
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(contentIntent)
                .setPriority(Notification.PRIORITY_MAX);

        builder.addAction(new Notification.Action.Builder(
                Icon.createWithResource(context, android.R.drawable.checkbox_on_background),
                "انجام شد", action(context, taskId, ACTION_DONE, 1)).build());
        builder.addAction(new Notification.Action.Builder(
                Icon.createWithResource(context, android.R.drawable.ic_lock_idle_alarm),
                "۵ دقیقه تأخیر", action(context, taskId, ACTION_SNOOZE, 2)).build());
        builder.addAction(new Notification.Action.Builder(
                Icon.createWithResource(context, android.R.drawable.ic_menu_close_clear_cancel),
                "خاموش", action(context, taskId, ACTION_DISMISS, 3)).build());

        if (notificationsEnabled && manager != null) {
            try {
                manager.notify(notificationId, builder.build());
            } catch (SecurityException ignored) {
                // Audio still runs; Android may have denied notification access.
            }
        }

        String sound = task.alarmSoundUri;
        if (sound == null || sound.isEmpty()) {
            sound = context.getSharedPreferences("settings", 0)
                    .getString("default_alarm_uri", "");
        }
        if (sound == null || sound.isEmpty()) {
            Uri fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (fallback == null) {
                fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }
            sound = fallback == null ? "" : fallback.toString();
        }

        if (!sound.isEmpty()) {
            Intent audio = new Intent(context, MusicPlaybackService.class);
            audio.setAction(MusicPlaybackService.ACTION_PLAY);
            audio.putExtra(MusicPlaybackService.EXTRA_URI, sound);
            audio.putExtra(MusicPlaybackService.EXTRA_LOOP, true);
            audio.putExtra("alarm_mode", true);
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(audio);
                else context.startService(audio);
            } catch (Exception ignored) {
                // Do not crash the alarm receiver if Android rejects background playback.
            }
        }
    }

    private void stopAlarmAudio(Context context) {
        Intent stop = new Intent(context, MusicPlaybackService.class);
        stop.setAction(MusicPlaybackService.ACTION_STOP);
        try {
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(stop);
            else context.startService(stop);
        } catch (Exception ignored) {
        }
    }

    private PendingIntent action(Context context, long id, String action, int request) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(action);
        intent.putExtra("task_id", id);
        return PendingIntent.getBroadcast(
                context, (int) (id * 10 + request), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
