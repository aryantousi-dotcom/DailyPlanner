package ir.dailyplanner.app;

import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class StatsActivity extends BaseActivity {
    private DatabaseHelper db;
    private LinearLayout content;
    private int bg,fg,muted,accent,card;
    private final NumberFormat numbers=NumberFormat.getInstance(Locale.forLanguageTag("fa-IR"));
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        db=new DatabaseHelper(this);
        boolean dark=ThemeUtils.dark(this);
        bg=dark?Color.rgb(18,20,29):Color.rgb(246,247,251);
        fg=dark?Color.WHITE:Color.rgb(37,43,69);
        muted=dark?Color.LTGRAY:Color.rgb(105,112,135);
        accent=Color.rgb(69,87,165);
        card=dark?Color.rgb(32,35,48):Color.WHITE;
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(bg);root.setPadding(dp(18),dp(16),dp(18),dp(20));root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(root);
        TextView back=text("← بازگشت",16,accent,true);root.addView(back);back.setOnClickListener(v->finish());
        ScrollView scroll=new ScrollView(this);LinearLayout.LayoutParams scrollP=new LinearLayout.LayoutParams(-1,0,1);scrollP.topMargin=dp(12);root.addView(scroll,scrollP);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);scroll.addView(content);
        refresh();
        ThemeUtils.apply(this,root);
    }
    private void refresh(){
        content.removeAllViews();
        addTitle("گزارش عملکرد");
        addSubtitle("خلاصه‌ای از فعالیت‌ها، عادت‌ها و زمان تمرکزت");
        int[] tasks=db.taskStats();int[] habits=db.habitStats();
        int percent=tasks[0]==0?0:(tasks[1]*100/tasks[0]);
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);content.addView(row);
        addMetric(row,"فعالیت‌ها",numbers.format(tasks[0]),"تکمیل‌شده: "+numbers.format(tasks[1]));
        addMetric(row,"درصد انجام",numbers.format(percent)+"٪","از کل فعالیت‌ها");
        LinearLayout row2=new LinearLayout(this);row2.setOrientation(LinearLayout.HORIZONTAL);content.addView(row2);
        addMetric(row2,"عادت‌ها",numbers.format(habits[0]),"امروز انجام‌شده: "+numbers.format(habits[1]));
        int focus=db.todayFocusSeconds();
        addMetric(row2,"تمرکز امروز",duration(focus),"زمان ثبت‌شده");
        int[] monthlyTasks=db.monthlyTaskStats();
        LinearLayout row3=new LinearLayout(this);row3.setOrientation(LinearLayout.HORIZONTAL);content.addView(row3);
        addMetric(row3,"فعالیت‌های این ماه",numbers.format(monthlyTasks[0]),"انجام‌شده: "+numbers.format(monthlyTasks[1]));
        addMetric(row3,"تمرکز ۳۰ روز اخیر",duration(db.monthlyFocusSeconds()),"مجموع جلسات کامل‌شده");
        addSection("تمرکز در هفت روز اخیر");
        int[] week=db.weeklyFocusSeconds();int max=1;for(int v:week)if(v>max)max=v;
        Calendar day=Calendar.getInstance();day.add(Calendar.DAY_OF_YEAR,-6);
        for(int i=0;i<7;i++){
            String label=new SimpleDateFormat("EEEE",Locale.forLanguageTag("fa")).format(day.getTime());
            addBar(label,week[i],max);
            day.add(Calendar.DAY_OF_YEAR,1);
        }
        addSection("پیشرفت عادت‌ها در هفت روز اخیر");
        int[] habitRates=db.weeklyHabitRates();
        day=Calendar.getInstance();day.add(Calendar.DAY_OF_YEAR,-6);
        for(int i=0;i<7;i++){
            String label=new SimpleDateFormat("EEEE",Locale.forLanguageTag("fa")).format(day.getTime());
            addPercentBar(label,habitRates[i]);
            day.add(Calendar.DAY_OF_YEAR,1);
        }
        addSection("راهنمای گزارش");
        addParagraph("زمان تمرکز فقط پس از تکمیل یک بازه ۲۵ دقیقه‌ای ثبت می‌شود. توقف موقت یا صفر کردن تایمر به‌عنوان جلسه کامل محاسبه نمی‌شود.");
        addParagraph("گزارش فعالیت‌ها و عادت‌ها از اطلاعات ذخیره‌شده فعلی برنامه محاسبه می‌شود.");
    }
    private void addMetric(LinearLayout row,String title,String value,String detail){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(13),dp(15),dp(13),dp(15));box.setBackgroundColor(card);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(4),dp(10),dp(4),dp(4));row.addView(box,p);
        TextView t=text(title,13,muted,false);box.addView(t);
        TextView v=text(value,24,fg,true);LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,-2);vp.topMargin=dp(7);box.addView(v,vp);
        TextView d=text(detail,11,muted,false);LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(-1,-2);dp.topMargin=dp(5);box.addView(d,dp);
    }
    private void addBar(String label,int seconds,int max){
        LinearLayout line=new LinearLayout(this);line.setOrientation(LinearLayout.VERTICAL);line.setPadding(dp(12),dp(9),dp(12),dp(9));line.setBackgroundColor(card);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(5);content.addView(line,lp);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);line.addView(top);
        TextView name=text(label,13,fg,false);top.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        top.addView(text(duration(seconds),13,muted,true));
        ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(seconds*100/max);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(8));bp.topMargin=dp(8);line.addView(bar,bp);
    }
    private void addPercentBar(String label,int percent){
        LinearLayout line=new LinearLayout(this);line.setOrientation(LinearLayout.VERTICAL);line.setPadding(dp(12),dp(9),dp(12),dp(9));line.setBackgroundColor(card);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(5);content.addView(line,lp);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);line.addView(top);
        TextView name=text(label,13,fg,false);top.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        top.addView(text(numbers.format(percent)+"٪",13,muted,true));
        ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(percent);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(8));bp.topMargin=dp(8);line.addView(bar,bp);
    }
    private void addTitle(String s){TextView t=text(s,25,fg,true);content.addView(t);}
    private void addSubtitle(String s){TextView t=text(s,13,muted,false);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(5);content.addView(t,p);}
    private void addSection(String s){TextView t=text(s,17,fg,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(22);p.bottomMargin=dp(7);content.addView(t,p);}
    private void addParagraph(String s){TextView t=text(s,13,muted,false);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setBackgroundColor(card);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(5);content.addView(t,p);}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,1);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    private String duration(int sec){return numbers.format(sec/3600)+" ساعت و "+numbers.format((sec%3600)/60)+" دقیقه";}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    @Override protected void onResume(){super.onResume();if(content!=null){refresh();ThemeUtils.apply(this,findViewById(android.R.id.content));}}
    @Override protected void onDestroy(){if(db!=null)db.close();super.onDestroy();}
}