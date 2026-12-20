package ir.dailyplanner.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.content.res.ColorStateList;
import java.util.ArrayList;
import java.util.Calendar;

public class HabitActivity extends BaseActivity {
    private DatabaseHelper db;
    private LinearLayout list;
    private ScrollView pageScroll;
    private boolean dark;
    private static final String[] dayNames={"شنبه","یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه"};
    private static final int[] dayValues={7,1,2,3,4,5,6};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); db=new DatabaseHelper(this); dark=ThemeUtils.dark(this);
        ScrollView scroll=new ScrollView(this); pageScroll=scroll;
        scroll.setFillViewport(true);
        scroll.setBackground(ThemeUtils.backgroundDrawable(this));
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(20),dp(20),dp(20),dp(20));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); root.setBackgroundColor(Color.TRANSPARENT);
        scroll.addView(root);
        Button back=new Button(this);back.setText("← بازگشت");back.setOnClickListener(v->finish());root.addView(back);
        TextView title=new TextView(this);title.setText("عادت‌های من");title.setTextSize(26);title.setTypeface(null,1);title.setTextColor(dark?Color.WHITE:0xFF20284A);title.setPadding(0,dp(18),0,dp(10));root.addView(title);
        TextView desc=new TextView(this);desc.setText("هر روز قدم‌های کوچک و پیوسته بردار.");desc.setTextSize(14);desc.setTextColor(dark?Color.LTGRAY:0xFF78809A);root.addView(desc);
        Button add=new Button(this);add.setText("＋ افزودن عادت");add.setOnClickListener(v->showAddDialog());root.addView(add);
        list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);root.addView(list,lp);
        setContentView(scroll);render();
    }

    private void showAddDialog() {
        LinearLayout box=new LinearLayout(this);box.setPadding(dp(16),dp(8),dp(16),dp(8));box.setOrientation(LinearLayout.VERTICAL);
        EditText name=new EditText(this);name.setHint("مثلاً ۲۰ دقیقه مطالعه");box.addView(name);
        TextView label=new TextView(this);label.setText("روزهای هدف");label.setPadding(0,dp(8),0,dp(4));box.addView(label);
        CheckBox[] checks=new CheckBox[7];
        for(int i=0;i<7;i++){checks[i]=new CheckBox(this);checks[i].setText(dayNames[i]);checks[i].setChecked(true);box.addView(checks[i]);}
        new AlertDialog.Builder(this).setTitle("عادت جدید").setView(box)
                .setNegativeButton("انصراف",null).setPositiveButton("ذخیره",(d,w)->{
                    String title=name.getText().toString().trim();if(title.isEmpty())return;
                    StringBuilder days=new StringBuilder();for(int i=0;i<7;i++)if(checks[i].isChecked()){if(days.length()>0)days.append(",");days.append(dayValues[i]);}
                    if(days.length()==0){new AlertDialog.Builder(this).setMessage("حداقل یک روز را انتخاب کن.").setPositiveButton("باشه",null).show();return;}
                    db.addHabit(title,days.toString());render();
                }).show();
    }

    private boolean isScheduledToday(String days) {
        int today=Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        return days!=null && (","+days+",").contains(","+today+",");
    }

    private String formatDays(String days) {
        StringBuilder out=new StringBuilder();
        for(int i=0;i<dayValues.length;i++) {
            if(days!=null && (","+days+",").contains(","+dayValues[i]+",")) {
                if(out.length()>0)out.append("، ");
                out.append(dayNames[i]);
            }
        }
        return out.toString();
    }

    private void render() {
        list.removeAllViews();ArrayList<Habit> habits=db.allHabits();
        if(habits.isEmpty()){TextView empty=new TextView(this);empty.setText("هنوز عادتی ثبت نکرده‌ای.");empty.setTextColor(dark?Color.LTGRAY:0xFF78809A);empty.setGravity(Gravity.CENTER);empty.setPadding(0,dp(30),0,dp(30));list.addView(empty);}
        for(Habit h:habits){
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(16),dp(12),dp(16),dp(12));card.setBackground(ThemeUtils.cardBackground(this));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(10);list.addView(card,cp);
            TextView name=new TextView(this);name.setText(h.title);name.setTextSize(18);name.setTypeface(null,1);name.setTextColor(dark?Color.WHITE:0xFF252B45);card.addView(name);
            TextView schedule=new TextView(this);schedule.setText("روزهای هدف: "+formatDays(h.days));schedule.setTextColor(dark?Color.LTGRAY:0xFF78809A);schedule.setPadding(0,dp(5),0,0);card.addView(schedule);
            TextView streak=new TextView(this);streak.setText("زنجیره‌ی روزهای برنامه: "+h.streak+" روز");streak.setTextColor(dark?0xFF66D6C7:0xFF008F80);streak.setPadding(0,dp(6),0,dp(4));card.addView(streak);
            CheckBox done=new CheckBox(this);boolean scheduled=isScheduledToday(h.days);
            done.setText(scheduled?"امروز انجام شد":"امروز در برنامه نیست");done.setChecked(h.doneToday);done.setEnabled(scheduled);done.setTextColor(dark?Color.WHITE:0xFF39415F);
            done.setButtonTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{0xFF00A896,dark?0xFF9AA4B2:0xFF8791A8}));
            LinearLayout.LayoutParams doneParams=new LinearLayout.LayoutParams(-1,-2);doneParams.topMargin=dp(8);doneParams.bottomMargin=dp(8);card.addView(done,doneParams);
            done.setOnCheckedChangeListener((button,checked)->{db.setHabitDone(h.id,checked);render();});
            Button delete=new Button(this);delete.setText("حذف عادت");delete.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("این عادت حذف شود؟").setNegativeButton("انصراف",null).setPositiveButton("حذف",(dialog,which)->{db.deleteHabit(h.id);render();}).show());LinearLayout.LayoutParams deleteParams=new LinearLayout.LayoutParams(-1,-2);deleteParams.topMargin=dp(8);card.addView(delete,deleteParams);
        }

    }
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}

    @Override
    protected void onDestroy() {
        if (db != null) {
            db.close();
            db = null;
        }
        super.onDestroy();
    }
}
