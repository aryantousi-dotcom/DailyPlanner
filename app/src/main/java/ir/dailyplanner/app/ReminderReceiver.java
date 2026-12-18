package ir.dailyplanner.app;

import android.app.*;
import android.content.*;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
    public static final String CHANNEL="task_reminders";
    public static final String ACTION_DONE="ir.dailyplanner.app.ALARM_DONE";
    public static final String ACTION_SNOOZE="ir.dailyplanner.app.ALARM_SNOOZE";
    public static final String ACTION_DISMISS="ir.dailyplanner.app.ALARM_DISMISS";

    // Legacy notification builder/priority are retained only for API < 26.
    @SuppressWarnings("deprecation")
    @Override public void onReceive(Context context,Intent intent) {
        long taskId=intent.getLongExtra("task_id",-1);
        if(taskId<0)return;
        String action=intent.getAction();
        DatabaseHelper db=new DatabaseHelper(context);
        NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        int notificationId=(int)(taskId & 0x7fffffff);
        if(ACTION_DONE.equals(action)) {
            Task task=db.get(taskId);
            if(task!=null && !task.done) {
                long next=db.completeAndRepeat(taskId);
                ReminderScheduler.cancel(context,taskId);
                if(next>0)ReminderScheduler.schedule(context,db.get(next));
            }
            stopAlarmAudio(context);manager.cancel(notificationId);db.close();return;
        }
        if(ACTION_SNOOZE.equals(action)) {
            Task task=db.get(taskId);
            if(task!=null && !task.done)ReminderScheduler.scheduleAt(context,taskId,System.currentTimeMillis()+5*60*1000L);
            stopAlarmAudio(context);manager.cancel(notificationId);db.close();return;
        }
        if(ACTION_DISMISS.equals(action)) {
            stopAlarmAudio(context);manager.cancel(notificationId);db.close();return;
        }
        Task task=db.get(taskId);
        db.close();
        if(task==null || task.done)return;
        boolean notificationsEnabled=context.getSharedPreferences("settings",0).getBoolean("notifications_enabled",true);
        if(notificationsEnabled && Build.VERSION.SDK_INT>=26) manager.createNotificationChannel(new NotificationChannel(CHANNEL,"یادآور فعالیت‌ها",NotificationManager.IMPORTANCE_HIGH));
        Intent open=new Intent(context,AlarmActivity.class);open.putExtra("task_id",taskId);
        PendingIntent content=PendingIntent.getActivity(context,(int)taskId,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder=Build.VERSION.SDK_INT>=26?new Notification.Builder(context,CHANNEL):new Notification.Builder(context);
        String message=task.alarmMessage.trim().isEmpty()?"زمان انجام فعالیت فرا رسیده است":task.alarmMessage;
        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(task.title).setContentText(message)
                .setStyle(new Notification.BigTextStyle().bigText(message)).setAutoCancel(false).setContentIntent(content);
        if(Build.VERSION.SDK_INT<26)builder.setPriority(Notification.PRIORITY_MAX);
        builder.addAction(new Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(context,android.R.drawable.checkbox_on_background),"انجام شد",
                action(context,taskId,ACTION_DONE,1)).build());
        builder.addAction(new Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(context,android.R.drawable.ic_lock_idle_alarm),"۵ دقیقه تعویق",
                action(context,taskId,ACTION_SNOOZE,2)).build());
        builder.addAction(new Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(context,android.R.drawable.ic_menu_close_clear_cancel),"خاموش",
                action(context,taskId,ACTION_DISMISS,3)).build());
        // Use a standard high-priority notification; full-screen intents are restricted
        // to eligible alarm/calling apps on modern Android versions.
        if(notificationsEnabled)try{manager.notify(notificationId,builder.build());}catch(SecurityException ignored){}
        String sound=task.alarmSoundUri;
        if(sound==null||sound.isEmpty())sound=context.getSharedPreferences("settings",0).getString("default_alarm_uri","");
        if(sound==null||sound.isEmpty()){Uri fallback=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);sound=fallback==null?RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION).toString():fallback.toString();}
        Intent audio=new Intent(context,MusicPlaybackService.class);audio.setAction(MusicPlaybackService.ACTION_PLAY);
        audio.putExtra(MusicPlaybackService.EXTRA_URI,sound);audio.putExtra(MusicPlaybackService.EXTRA_LOOP,true);audio.putExtra("alarm_mode",true);
        try{if(Build.VERSION.SDK_INT>=26)context.startForegroundService(audio);else context.startService(audio);}catch(Exception ignored){}
    }
    private void stopAlarmAudio(Context c){Intent stop=new Intent(c,MusicPlaybackService.class);stop.setAction(MusicPlaybackService.ACTION_STOP);try{c.startService(stop);}catch(Exception ignored){}}
    private PendingIntent action(Context c,long id,String action,int request) {
        Intent i=new Intent(c,ReminderReceiver.class);i.setAction(action);i.putExtra("task_id",id);
        return PendingIntent.getBroadcast(c,(int)(id*10+request),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
}
