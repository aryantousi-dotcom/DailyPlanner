package ir.dailyplanner.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

public class TaskDetailActivity extends BaseActivity {
    private DatabaseHelper db;
    private Task task;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);setContentView(R.layout.activity_detail);
        ThemeUtils.apply(this,findViewById(android.R.id.content));db=new DatabaseHelper(this);
        findViewById(R.id.backButton).setOnClickListener(v->finish());
        long id=getIntent().getLongExtra("id",-1);task=db.get(id);
        if(task==null){finish();return;}
        ((TextView)findViewById(R.id.detailTitle)).setText(task.title);
        ((TextView)findViewById(R.id.detailDescription)).setText(task.description.isEmpty()?"توضیحی ثبت نشده است":task.description);
        ((TextView)findViewById(R.id.detailDate)).setText("تاریخ: "+JalaliDate.display(task.date));
        ((TextView)findViewById(R.id.detailTime)).setText("ساعت: "+task.time);
        String priority=task.priority==4?"فوری":task.priority==3?"زیاد":task.priority==2?"متوسط":"کم";
        String repeat=task.recurrence.equals("daily")?"روزانه":task.recurrence.equals("weekly")?"هفتگی":task.recurrence.equals("monthly")?"ماهانه":"بدون تکرار";
        ((TextView)findViewById(R.id.detailStatus)).setText((task.done?"وضعیت: انجام‌شده":"وضعیت: انجام‌نشده")+"\nدسته: "+task.category+"\nاولویت: "+priority+"\nتکرار: "+repeat);
        findViewById(R.id.editButton).setOnClickListener(v->{Intent i=new Intent(this,TaskFormActivity.class);i.putExtra("id",task.id);startActivity(i);finish();});
        findViewById(R.id.toggleButton).setOnClickListener(v->{
            if(!task.done) {
                long nextId=db.completeAndRepeat(task.id);
                ReminderScheduler.cancel(this,task.id);
                if(nextId>0) ReminderScheduler.schedule(this,db.get(nextId));
                if(nextId>0) Toast.makeText(this,"فعالیت بعدی هم ساخته شد",Toast.LENGTH_SHORT).show();
            } else db.setDone(task.id,false);
            finish();
        });
        findViewById(R.id.deleteButton).setOnClickListener(v->new AlertDialog.Builder(this).setTitle("حذف فعالیت").setMessage("از حذف این فعالیت مطمئن هستید؟").setNegativeButton("انصراف",null).setPositiveButton("حذف",(d,w)->{db.delete(task.id);ReminderScheduler.cancel(this,task.id);finish();}).show());
    }

    @Override
    protected void onDestroy() {
        if (db != null) {
            db.close();
            db = null;
        }
        super.onDestroy();
    }
}
