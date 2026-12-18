package ir.dailyplanner.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.Context;
import android.content.Intent;
import android.app.NotificationManager;

public class AlarmActivity extends BaseActivity {
    private long taskId;
    private DatabaseHelper db;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);taskId=getIntent().getLongExtra("task_id",-1);db=new DatabaseHelper(this);
        Task task=db.get(taskId);if(task==null){finish();return;}
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);root.setPadding(28,36,28,36);root.setBackgroundColor(0xFF101522);
        TextView heading=new TextView(this);heading.setText("⏰  زمان انجام فعالیت");heading.setTextSize(22);heading.setTextColor(0xFFFFFFFF);heading.setGravity(Gravity.CENTER);
        TextView title=new TextView(this);title.setText(task.title);title.setTextSize(27);title.setTextColor(0xFFFFFFFF);title.setGravity(Gravity.CENTER);title.setPadding(0,30,0,20);
        TextView message=new TextView(this);message.setText(task.alarmMessage.trim().isEmpty()?"وقتشه فعالیتت رو انجام بدی!":task.alarmMessage);message.setTextSize(18);message.setTextColor(0xFFE1E6F5);message.setGravity(Gravity.CENTER);message.setPadding(0,0,0,38);
        root.addView(heading);root.addView(title);root.addView(message);
        Button done=button(this,"انجام شد",0xFF2E8B57),snooze=button(this,"۵ دقیقه دیگه یادآوری کن",0xFF4557A5),dismiss=button(this,"خاموش کردن آلارم",0xFF555B68);
        root.addView(done,params());root.addView(snooze,params());root.addView(dismiss,params());setContentView(root);ThemeUtils.apply(this,root);
        done.setOnClickListener(v->finishAction(ReminderReceiver.ACTION_DONE));snooze.setOnClickListener(v->finishAction(ReminderReceiver.ACTION_SNOOZE));dismiss.setOnClickListener(v->finishAction(ReminderReceiver.ACTION_DISMISS));
    }
    private Button button(Context c,String label,int color){Button b=new Button(c);b.setText(label);b.setTextColor(0xFFFFFFFF);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));return b;}
    private LinearLayout.LayoutParams params(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,8,0,8);return p;}
    private void finishAction(String action){
        if(ReminderReceiver.ACTION_DONE.equals(action)){Task t=db.get(taskId);if(t!=null&&!t.done){long next=db.completeAndRepeat(taskId);ReminderScheduler.cancel(this,taskId);if(next>0)ReminderScheduler.schedule(this,db.get(next));}}
        else if(ReminderReceiver.ACTION_SNOOZE.equals(action)){Task t=db.get(taskId);if(t!=null&&!t.done)ReminderScheduler.scheduleAt(this,taskId,System.currentTimeMillis()+5*60*1000L);}
        Intent stop=new Intent(this,MusicPlaybackService.class);stop.setAction(MusicPlaybackService.ACTION_STOP);startService(stop);
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);nm.cancel((int)(taskId&0x7fffffff));finish();
    }
    @Override protected void onDestroy(){if(db!=null)db.close();super.onDestroy();}
}
