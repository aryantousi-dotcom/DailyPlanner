package ir.dailyplanner.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class FocusTimerReceiver extends BroadcastReceiver {
    public static final String ACTION_FINISH="ir.dailyplanner.app.FOCUS_TIMER_FINISH";
    public static final String CHANNEL="focus_timer";
    public static void schedule(Context c,long deadline){
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        Intent i=new Intent(c,FocusTimerReceiver.class);i.setAction(ACTION_FINISH);
        PendingIntent pi=PendingIntent.getBroadcast(c,7001,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        if(am!=null)am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,deadline,pi);
    }
    public static void cancel(Context c){
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        Intent i=new Intent(c,FocusTimerReceiver.class);i.setAction(ACTION_FINISH);
        PendingIntent pi=PendingIntent.getBroadcast(c,7001,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        if(am!=null)am.cancel(pi);pi.cancel();
    }
    // Legacy notification builder/priority are retained only for API < 26.
    @SuppressWarnings("deprecation")
    @Override public void onReceive(Context c,Intent intent){
        android.content.SharedPreferences p=c.getSharedPreferences("pomodoro_state",0);
        boolean running=p.getBoolean("running",false);
        long deadline=p.getLong("deadline",0);
        if(!running||deadline>System.currentTimeMillis())return;
        String mode=p.getString("mode","focus");
        int completed=p.getInt("completed",0);
        if("focus".equals(mode)){
            DatabaseHelper db=new DatabaseHelper(c);db.addFocusSession(25*60);db.close();
            completed++;
            mode=(completed%4==0)?"long":"short";
        }else mode="focus";
        long next=("focus".equals(mode)?25:("short".equals(mode)?5:15))*60*1000L;
        p.edit().putString("mode",mode).putLong("remaining",next).putLong("deadline",0)
            .putBoolean("running",false).putInt("completed",completed).apply();
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel(CHANNEL,"تایمر تمرکز",NotificationManager.IMPORTANCE_HIGH));
        Intent open=new Intent(c,FocusActivity.class);open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content=PendingIntent.getActivity(c,7002,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CHANNEL):new Notification.Builder(c);
        String title="focus".equals(mode)?"زمان تمرکز شروع شد":("short".equals(mode)?"زمان استراحت کوتاه":"زمان استراحت بلند");
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("تایمر پومودورو")
            .setContentText(title).setStyle(new Notification.BigTextStyle().bigText("بازه قبلی به پایان رسید. "+title))
            .setAutoCancel(true).setContentIntent(content);
        if(Build.VERSION.SDK_INT<26)b.setPriority(Notification.PRIORITY_HIGH);
        try { nm.notify(7003, b.build()); } catch (SecurityException ignored) {
            // Notification permission may be disabled; timer state is already saved.
        }
    }
}