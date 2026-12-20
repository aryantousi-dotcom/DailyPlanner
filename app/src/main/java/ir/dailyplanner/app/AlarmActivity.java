package ir.dailyplanner.app;

import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class AlarmActivity extends BaseActivity {
    private long taskId;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        taskId = getIntent().getLongExtra("task_id", -1);
        db = new DatabaseHelper(this);
        Task task = db.get(taskId);
        if (task == null) {
            finish();
            return;
        }

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(24);
        content.setPadding(pad, dp(30), pad, dp(28));
        content.setBackground(ThemeUtils.backgroundDrawable(this));

        TextView heading = text("⏰  زمان انجام فعالیت", 22, true);
        heading.setGravity(Gravity.CENTER);
        content.addView(heading, matchWrap());

        TextView title = text(task.title, 28, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(26), 0, dp(16));
        content.addView(title, matchWrap());

        String date = task.date == null ? "" : JalaliDate.display(task.date);
        String priority = priorityName(task.priority);
        String details = "تاریخ: " + date
                + "\nساعت: " + safe(task.time)
                + "\nدسته‌بندی: " + safe(task.category)
                + "\nاولویت: " + priority;
        TextView detailView = text(details, 16, false);
        detailView.setGravity(Gravity.CENTER);
        detailView.setLineSpacing(dp(7), 1f);
        detailView.setPadding(dp(8), dp(12), dp(8), dp(16));
        content.addView(detailView, matchWrap());

        if (task.description != null && !task.description.trim().isEmpty()) {
            TextView description = text("توضیحات فعالیت\n" + task.description.trim(), 15, false);
            description.setGravity(Gravity.CENTER);
            description.setPadding(dp(8), dp(8), dp(8), dp(16));
            content.addView(description, matchWrap());
        }

        String messageValue = task.alarmMessage == null ? "" : task.alarmMessage.trim();
        TextView message = text(messageValue.isEmpty()
                ? "وقتشه فعالیتت رو انجام بدی!" : messageValue, 18, true);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, dp(8), 0, dp(24));
        content.addView(message, matchWrap());

        Button snooze = button("۵ دقیقه تأخیر");
        Button dismiss = button("خاموش کردن آلارم");
        content.addView(snooze, buttonParams());
        content.addView(dismiss, buttonParams());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(content);
        setContentView(scroll);
        snooze.setOnClickListener(v -> finishAction(ReminderReceiver.ACTION_SNOOZE));
        dismiss.setOnClickListener(v -> finishAction(ReminderReceiver.ACTION_DISMISS));
    }

    private TextView text(String value, int size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(Color.WHITE);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(16);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ThemeUtils.accent(this)));
        button.setMinHeight(dp(54));
        return button;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(8);
        params.bottomMargin = dp(8);
        return params;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private String safe(String value) {
        return value == null || value.trim().isEmpty() ? "—" : value.trim();
    }

    private String priorityName(int value) {
        switch (value) {
            case 4: return "فوری";
            case 3: return "زیاد";
            case 2: return "متوسط";
            default: return "کم";
        }
    }

    private void finishAction(String action) {
        if (ReminderReceiver.ACTION_SNOOZE.equals(action)) {
            Task task = db.get(taskId);
            if (task != null && !task.done) {
                ReminderScheduler.scheduleAt(this, taskId,
                        System.currentTimeMillis() + 5 * 60 * 1000L);
            }
        }

        Intent stop = new Intent(this, MusicPlaybackService.class);
        stop.setAction(MusicPlaybackService.ACTION_STOP);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(stop);
            else startService(stop);
        } catch (Exception ignored) {
            // The alarm UI must still close if the playback service has already stopped.
        }

        NotificationManager manager =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel((int) (taskId & 0x7fffffff));
        finish();
    }

    @Override
    protected void onDestroy() {
        if (db != null) {
            db.close();
            db = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        // Keep the alarm visible until the user explicitly snoozes or dismisses it.
    }
}
