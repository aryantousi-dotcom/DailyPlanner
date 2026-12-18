package ir.dailyplanner.app;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Build;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import java.util.Calendar;
import java.util.Locale;

public final class JalaliDate {
    private static final String[] MONTHS={"فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند"};
    private JalaliDate(){}
    private static android.icu.util.Calendar persian(long millis) {
        Locale locale=new Locale.Builder().setLocale(Locale.forLanguageTag("fa-IR")).setUnicodeLocaleKeyword("ca","persian").build();
        android.icu.util.Calendar p=android.icu.util.Calendar.getInstance(locale);
        p.setTimeInMillis(millis);return p;
    }
    public static String display(String gregorian) {
        if(gregorian==null||gregorian.trim().isEmpty())return "";
        try {
            String[] a=gregorian.replace('-','/').split("/");
            int gy=Integer.parseInt(a[0]),gm=Integer.parseInt(a[1]),gd=Integer.parseInt(a[2]);
            if(Build.VERSION.SDK_INT>=24) {
                Calendar g=Calendar.getInstance();g.clear();g.set(gy,gm-1,gd);
                android.icu.util.Calendar p=persian(g.getTimeInMillis());
                return digits(String.format(Locale.US,"%04d/%02d/%02d",p.get(android.icu.util.Calendar.YEAR),p.get(android.icu.util.Calendar.MONTH)+1,p.get(android.icu.util.Calendar.DAY_OF_MONTH)));
            }
            int[] j=gregorianToJalali(gy,gm,gd);
            return digits(String.format(Locale.US,"%04d/%02d/%02d",j[0],j[1],j[2]));
        }catch(Exception e){return gregorian;}
    }
    public static int[] todayParts() {
        if(Build.VERSION.SDK_INT>=24) {
            android.icu.util.Calendar p=persian(System.currentTimeMillis());
            return new int[]{p.get(android.icu.util.Calendar.YEAR),p.get(android.icu.util.Calendar.MONTH)+1,p.get(android.icu.util.Calendar.DAY_OF_MONTH)};
        }
        Calendar c=Calendar.getInstance();
        return gregorianToJalali(c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));
    }
    public static String monthName(int month){return month>=1&&month<=12?MONTHS[month-1]:"";}
    public static int daysInMonth(int year,int month) {
        if(Build.VERSION.SDK_INT>=24) {
            android.icu.util.Calendar p=persian(System.currentTimeMillis());p.clear();
            p.set(android.icu.util.Calendar.YEAR,year);p.set(android.icu.util.Calendar.MONTH,month-1);p.set(android.icu.util.Calendar.DAY_OF_MONTH,1);
            return p.getActualMaximum(android.icu.util.Calendar.DAY_OF_MONTH);
        }
        if(month<=6)return 31;
        if(month<=11)return 30;
        return isJalaliLeap(year)?30:29;
    }
    public static int firstWeekdayOffset(int year,int month) {
        String date=toGregorian(year,month,1);
        String[] a=date.split("/");
        Calendar c=Calendar.getInstance();c.clear();c.set(Integer.parseInt(a[0]),Integer.parseInt(a[1])-1,Integer.parseInt(a[2]));
        return c.get(Calendar.DAY_OF_WEEK)%7;
    }
    public static String toGregorian(int year,int month,int day) {
        if(Build.VERSION.SDK_INT>=24) {
            android.icu.util.Calendar p=persian(System.currentTimeMillis());p.clear();
            p.set(android.icu.util.Calendar.YEAR,year);p.set(android.icu.util.Calendar.MONTH,month-1);p.set(android.icu.util.Calendar.DAY_OF_MONTH,day);
            Calendar g=Calendar.getInstance();g.setTimeInMillis(p.getTimeInMillis());
            return String.format(Locale.US,"%04d/%02d/%02d",g.get(Calendar.YEAR),g.get(Calendar.MONTH)+1,g.get(Calendar.DAY_OF_MONTH));
        }
        int[] g=jalaliToGregorian(year,month,day);
        return String.format(Locale.US,"%04d/%02d/%02d",g[0],g[1],g[2]);
    }
    private static int[] gregorianToJalali(int gy,int gm,int gd) {
        int[] gdm={31,28,31,30,31,30,31,31,30,31,30,31};
        int gy2=gy-1600,gm2=gm-1,gd2=gd-1;
        int gDayNo=365*gy2+(gy2+3)/4-(gy2+99)/100+(gy2+399)/400;
        for(int i=0;i<gm2;i++)gDayNo+=gdm[i];
        if(gm2>1&&((gy%4==0&&gy%100!=0)||gy%400==0))gDayNo++;
        gDayNo+=gd2;
        int jDayNo=gDayNo-79,jNp=jDayNo/12053;jDayNo%=12053;
        int jy=979+33*jNp+4*(jDayNo/1461);jDayNo%=1461;
        if(jDayNo>=366){jy+=(jDayNo-1)/365;jDayNo=(jDayNo-1)%365;}
        int jm,jd;
        if(jDayNo<186){jm=1+jDayNo/31;jd=1+jDayNo%31;}
        else{jm=7+(jDayNo-186)/30;jd=1+(jDayNo-186)%30;}
        return new int[]{jy,jm,jd};
    }
    private static int[] jalaliToGregorian(int jy,int jm,int jd) {
        jy-=979;
        int days=365*jy+(jy/33)*8+((jy%33+3)/4)+78+jd+(jm<7?(jm-1)*31:((jm-7)*30+186));
        int gy=1600+400*(days/146097);days%=146097;
        if(days>36524){gy+=100*((days-1)/36524);days=(days-1)%36524;if(days>=365)days++;}
        gy+=4*(days/1461);days%=1461;
        if(days>365){gy+=(days-1)/365;days=(days-1)%365;}
        int gd=days+1;
        int[] md={31,((gy%4==0&&gy%100!=0)||gy%400==0)?29:28,31,30,31,30,31,31,30,31,30,31};
        int gm=0;while(gm<12&&gd>md[gm]){gd-=md[gm];gm++;}
        return new int[]{gy,gm+1,gd};
    }
    private static boolean isJalaliLeap(int year) {
        int[] g=jalaliToGregorian(year,12,30);
        int[] j=gregorianToJalali(g[0],g[1],g[2]);
        return j[0]==year && j[1]==12 && j[2]==30;
    }
    public static void showPicker(Context context,String current,Listener listener) {
        Calendar initial=Calendar.getInstance();
        try{String[] a=current.replace('-','/').split("/");initial.set(Integer.parseInt(a[0]),Integer.parseInt(a[1])-1,Integer.parseInt(a[2]));}catch(Exception ignored){}
        if(Build.VERSION.SDK_INT<24) {
            new android.app.DatePickerDialog(context,(v,y,m,d)->{Calendar c=Calendar.getInstance();c.clear();c.set(y,m,d);listener.onSelected(String.format(Locale.US,"%04d/%02d/%02d",y,m+1,d));},initial.get(Calendar.YEAR),initial.get(Calendar.MONTH),initial.get(Calendar.DAY_OF_MONTH)).show();return;
        }
        android.icu.util.Calendar p=persian(initial.getTimeInMillis());
        int jy=p.get(android.icu.util.Calendar.YEAR),jm=p.get(android.icu.util.Calendar.MONTH),jd=p.get(android.icu.util.Calendar.DAY_OF_MONTH);
        LinearLayout box=new LinearLayout(context);box.setOrientation(LinearLayout.HORIZONTAL);box.setPadding(20,12,20,4);box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        NumberPicker day=new NumberPicker(context),month=new NumberPicker(context),year=new NumberPicker(context);
        year.setMinValue(1300);year.setMaxValue(1500);year.setValue(jy);
        month.setMinValue(0);month.setMaxValue(11);month.setDisplayedValues(MONTHS);month.setValue(jm);
        day.setMinValue(1);day.setMaxValue(p.getActualMaximum(android.icu.util.Calendar.DAY_OF_MONTH));day.setValue(jd);
        box.addView(day,new LinearLayout.LayoutParams(0,-2,1));box.addView(month,new LinearLayout.LayoutParams(0,-2,1));box.addView(year,new LinearLayout.LayoutParams(0,-2,1));
        NumberPicker.OnValueChangeListener update=(picker,oldValue,newValue)->{
            android.icu.util.Calendar temp=persian(System.currentTimeMillis());temp.clear();
            temp.set(android.icu.util.Calendar.YEAR,year.getValue());temp.set(android.icu.util.Calendar.MONTH,month.getValue());temp.set(android.icu.util.Calendar.DAY_OF_MONTH,1);
            int max=temp.getActualMaximum(android.icu.util.Calendar.DAY_OF_MONTH);day.setMaxValue(max);if(day.getValue()>max)day.setValue(max);
        };
        year.setOnValueChangedListener(update);month.setOnValueChangedListener(update);
        new AlertDialog.Builder(context).setTitle("انتخاب تاریخ شمسی").setView(box).setNegativeButton("انصراف",null)
                .setPositiveButton("تأیید",(dialog,which)->{
                    android.icu.util.Calendar selected=persian(System.currentTimeMillis());selected.clear();
                    selected.set(android.icu.util.Calendar.YEAR,year.getValue());selected.set(android.icu.util.Calendar.MONTH,month.getValue());selected.set(android.icu.util.Calendar.DAY_OF_MONTH,day.getValue());
                    Calendar g=Calendar.getInstance();g.setTimeInMillis(selected.getTimeInMillis());
                    listener.onSelected(String.format(Locale.US,"%04d/%02d/%02d",g.get(Calendar.YEAR),g.get(Calendar.MONTH)+1,g.get(Calendar.DAY_OF_MONTH)));
                }).show();
    }
    public interface Listener{void onSelected(String gregorianDate);}
    private static String digits(String value){StringBuilder b=new StringBuilder();for(char c:value.toCharArray())b.append(c>='0'&&c<='9'?(char)('۰'+c-'0'):c);return b.toString();}
}
