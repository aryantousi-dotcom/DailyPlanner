package ir.dailyplanner.app;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class CalendarActivity extends BaseActivity {
    private DatabaseHelper db;
    private LinearLayout root, taskContainer;
    private TextView monthTitle, selectedTitle, taskCount;
    private GridView calendarGrid;
    private Button viewToggle;
    private int year, month, selectedDay;
    private boolean dark, weeklyView;
    private ArrayList<Task> allTasks = new ArrayList<>();
    private CalendarAdapter calendarAdapter;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        db = new DatabaseHelper(this);
        int[] today = JalaliDate.todayParts();
        year = today[0]; month = today[1]; selectedDay = today[2];
        buildScreen();
        reloadTasks();
        renderMonth();
        renderSelectedDay();
        ThemeUtils.apply(this,root);
    }

    private void buildScreen() {
        dark = ThemeUtils.dark(this);
        int bg = dark ? 0xFF151824 : 0xFFF5F6FA;
        int fg = dark ? 0xFFF1F2F7 : 0xFF20284A;
        int muted = dark ? 0xFFB5B9C8 : 0xFF78809A;
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(14),dp(16),dp(14));
        root.setBackgroundColor(bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView back = new TextView(this);
        back.setText("← بازگشت"); back.setTextSize(14); back.setTextColor(fg);
        back.setPadding(dp(10),dp(10),dp(10),dp(10));
        back.setOnClickListener(v -> finish());
        header.addView(back,new LinearLayout.LayoutParams(-2,-2));
        TextView title = new TextView(this);
        title.setText("تقویم شمسی"); title.setTextSize(23); title.setTypeface(null,Typeface.BOLD); title.setTextColor(fg);
        title.setGravity(Gravity.CENTER);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(header);

        LinearLayout monthRow = new LinearLayout(this);
        monthRow.setGravity(Gravity.CENTER);
        monthRow.setPadding(0,dp(8),0,dp(4));
        Button next = navButton("‹");
        Button prev = navButton("›");
        monthTitle = new TextView(this);
        monthTitle.setTextColor(fg); monthTitle.setTextSize(18); monthTitle.setTypeface(null,Typeface.BOLD);
        monthTitle.setGravity(Gravity.CENTER);
        monthRow.addView(next,new LinearLayout.LayoutParams(dp(48),dp(42)));
        monthRow.addView(monthTitle,new LinearLayout.LayoutParams(0,dp(42),1));
        monthRow.addView(prev,new LinearLayout.LayoutParams(dp(48),dp(42)));
        root.addView(monthRow);
        next.setOnClickListener(v -> changeMonth(1));
        prev.setOnClickListener(v -> changeMonth(-1));

        viewToggle = navButton("نمایش هفتگی");
        viewToggle.setTextSize(13);
        LinearLayout.LayoutParams toggleParams = new LinearLayout.LayoutParams(-1,dp(38));
        toggleParams.setMargins(0,dp(2),0,dp(4));
        root.addView(viewToggle,toggleParams);
        viewToggle.setOnClickListener(v -> {
            weeklyView = !weeklyView;
            viewToggle.setText(weeklyView ? "نمایش ماهانه" : "نمایش هفتگی");
            renderMonth();
        });

        LinearLayout weekdays = new LinearLayout(this);
        String[] names={"ش","ی","د","س","چ","پ","ج"};
        for(String name:names) {
            TextView day = new TextView(this);
            day.setText(name); day.setTextColor(muted); day.setTextSize(13); day.setTypeface(null,Typeface.BOLD);
            day.setGravity(Gravity.CENTER);
            weekdays.addView(day,new LinearLayout.LayoutParams(0,dp(32),1));
        }
        root.addView(weekdays);

        calendarGrid = new GridView(this);
        calendarGrid.setNumColumns(7);
        calendarGrid.setVerticalSpacing(dp(2));
        calendarGrid.setHorizontalSpacing(dp(2));
        calendarGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        calendarGrid.setSelector(android.R.color.transparent);
        calendarGrid.setVerticalScrollBarEnabled(false);
        calendarGrid.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(calendarGrid,new LinearLayout.LayoutParams(-1,dp(270)));
        calendarGrid.setOnItemClickListener((parent,view,position,id)->{
            if(calendarAdapter==null)return;
            int[] date=calendarAdapter.dateAt(position);
            if(date!=null) {
                year=date[0];month=date[1];selectedDay=date[2];
                reloadTasks();
                renderMonth();
                renderSelectedDay();
            }
        });

        selectedTitle = new TextView(this);
        selectedTitle.setTextColor(fg); selectedTitle.setTextSize(17); selectedTitle.setTypeface(null,Typeface.BOLD);
        selectedTitle.setPadding(0,dp(12),0,dp(4));
        root.addView(selectedTitle);
        taskCount = new TextView(this);
        taskCount.setTextColor(muted); taskCount.setTextSize(12);
        root.addView(taskCount);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        taskContainer = new LinearLayout(this); taskContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(taskContainer);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    }

    private Button navButton(String text) {
        Button b = new Button(this); b.setText(text); b.setTextSize(22);
        b.setMinWidth(0); b.setMinimumWidth(0); b.setPadding(0,0,0,0);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(dark?0xFF30364A:0xFFE6EAF8));
        b.setTextColor(dark?Color.WHITE:0xFF394B91);
        return b;
    }

    private void changeMonth(int amount) {
        month += amount;
        if(month < 1){month=12;year--;}
        if(month > 12){month=1;year++;}
        selectedDay=Math.min(selectedDay,JalaliDate.daysInMonth(year,month));
        reloadTasks();renderMonth();renderSelectedDay();
    }

    private void reloadTasks() { allTasks=db.all(); }

    private int[] parseJalali(String gregorian) {
        try {
            String shown=JalaliDate.display(gregorian).replace('۰','0').replace('۱','1').replace('۲','2').replace('۳','3').replace('۴','4').replace('۵','5').replace('۶','6').replace('۷','7').replace('۸','8').replace('۹','9');
            String[] p=shown.split("/");
            return new int[]{Integer.parseInt(p[0]),Integer.parseInt(p[1]),Integer.parseInt(p[2])};
        } catch(Exception e){return null;}
    }

    private void renderMonth() {
        monthTitle.setText(JalaliDate.monthName(month)+" "+digits(String.valueOf(year)));
        calendarAdapter=new CalendarAdapter(weeklyView);
        calendarGrid.setAdapter(calendarAdapter);
        ViewGroup.LayoutParams params=calendarGrid.getLayoutParams();
        params.height=dp(weeklyView?48:270);
        calendarGrid.setLayoutParams(params);
    }

    private void renderSelectedDay() {
        String date=JalaliDate.toGregorian(year,month,selectedDay);
        ArrayList<Task> selected=new ArrayList<>();
        for(Task task:allTasks) if(task.date.replace('-','/').equals(date)) selected.add(task);
        selectedTitle.setText("فعالیت‌های "+digits(String.format(Locale.US,"%04d/%02d/%02d",year,month,selectedDay)));
        taskCount.setText(selected.size()+" فعالیت برای این روز");
        taskContainer.removeAllViews();
        if(selected.isEmpty()) {
            TextView empty=new TextView(this);empty.setText("برای این روز فعالیتی ثبت نشده است.");
            empty.setTextColor(dark?0xFFB5B9C8:0xFF9299AD);empty.setGravity(Gravity.CENTER);
            empty.setPadding(0,dp(28),0,dp(28));taskContainer.addView(empty);
            return;
        }
        for(Task task:selected) {
            LinearLayout card=new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(10),dp(14),dp(10));
            card.setBackground(round(dark?0xFF262A38:Color.WHITE,dp(12)));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,dp(5),0,dp(5));
            taskContainer.addView(card,cp);
            TextView name=new TextView(this);name.setText(task.title);name.setTextColor(dark?0xFFF1F2F7:0xFF252B45);
            name.setTextSize(15);name.setTypeface(null,Typeface.BOLD);card.addView(name);
            TextView info=new TextView(this);
            info.setText(task.time+"  •  "+task.category+"  •  "+(task.done?"انجام‌شده":"انجام‌نشده"));
            info.setTextColor(dark?0xFFB5B9C8:0xFF78809A);info.setTextSize(12);
            LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.topMargin=dp(5);card.addView(info,ip);
            card.setOnClickListener(v->{Intent i=new Intent(this,TaskDetailActivity.class);i.putExtra("id",task.id);startActivity(i);});
        }
    }

    private GradientDrawable round(int color,int radius) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;
    }
    private int dp(int value){return (int)(value*getResources().getDisplayMetrics().density+0.5f);}
    private String digits(String value) {
        StringBuilder b=new StringBuilder();
        for(char c:value.toCharArray())b.append(c>='0'&&c<='9'?(char)('۰'+c-'0'):c);
        return b.toString();
    }

    private class CalendarAdapter extends BaseAdapter {
        private final boolean weekly;
        private final int offset=JalaliDate.firstWeekdayOffset(year,month);
        private final int days=JalaliDate.daysInMonth(year,month);
        private final int[][] weekDates=new int[7][];
        CalendarAdapter(boolean weekly) {
            this.weekly=weekly;
            if(weekly) {
                int startDay=selectedDay-((offset+selectedDay-1)%7);
                for(int i=0;i<7;i++) {
                    int day=startDay+i, y=year, m=month;
                    if(day<1) {
                        m--;if(m<1){m=12;y--;}
                        day+=JalaliDate.daysInMonth(y,m);
                    } else if(day>days) {
                        day-=days;m++;if(m>12){m=1;y++;}
                    }
                    weekDates[i]=new int[]{y,m,day};
                }
            }
        }
        int[] dateAt(int position) {
            if(position<0||position>=getCount())return null;
            if(weekly)return weekDates[position];
            int day=position-offset+1;
            return day>=1&&day<=days?new int[]{year,month,day}:null;
        }
        @Override public int getCount(){return weekly?7:42;}
        @Override public Object getItem(int position){return dateAt(position);}
        @Override public long getItemId(int position){return position;}
        @Override public View getView(int position,View convertView,ViewGroup parent) {
            TextView cell=convertView instanceof TextView?(TextView)convertView:new TextView(CalendarActivity.this);
            int[] date=dateAt(position);
            cell.setGravity(Gravity.CENTER);cell.setTextSize(14);cell.setPadding(0,dp(3),0,dp(3));
            cell.setLayoutParams(new GridView.LayoutParams(-1,dp(43)));
            if(date==null){cell.setText("");cell.setBackgroundColor(Color.TRANSPARENT);return cell;}
            int count=0;
            String gDate=JalaliDate.toGregorian(date[0],date[1],date[2]);
            for(Task task:allTasks)if(task.date.replace('-','/').equals(gDate))count++;
            boolean selected=date[0]==year&&date[1]==month&&date[2]==selectedDay;
            boolean sameMonth=date[0]==year&&date[1]==month;
            cell.setText(digits(String.valueOf(date[2]))+(count>0?"\n•":""));
            cell.setTextColor(selected?Color.WHITE:(count>0?(dark?0xFF73D7C8:0xFF008F80):(dark?0xFFE7E9F0:(sameMonth?0xFF30364D:0xFF9AA1B4))));
            cell.setBackground(round(selected?0xFF4557A5:(dark?0xFF222737:0xFFFFFFFF),dp(9)));
            return cell;
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if(db!=null){dark=ThemeUtils.dark(this);reloadTasks();renderMonth();renderSelectedDay();ThemeUtils.apply(this,root);}
    }
    @Override protected void onDestroy(){if(db!=null)db.close();super.onDestroy();}
}
