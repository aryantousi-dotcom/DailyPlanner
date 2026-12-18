package ir.dailyplanner.app;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

public class FocusActivity extends BaseActivity {
    private static final String PREF="pomodoro_state";
    private final Handler handler=new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private TextView timer,status,todayTotal,sessionCount;
    private Button startPause,reset;
    private String mode="focus";
    private long remaining=25*60*1000L,deadline=0;
    private boolean running=false;
    private int completed=0;
    private DatabaseHelper db;
    private final Runnable ticker=new Runnable(){@Override public void run(){tick();}};

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        db=new DatabaseHelper(this);
        loadState();
        buildUi();
        if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},7004);
    }
    private void buildUi(){
        boolean dark=ThemeUtils.dark(this);
        int bg=dark?Color.rgb(18,20,29):Color.WHITE;
        int fg=dark?Color.WHITE:Color.rgb(37,43,69);
        int muted=dark?Color.LTGRAY:Color.rgb(105,112,135);
        int accent=Color.rgb(69,87,165);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);root.setPadding(dp(24),dp(22),dp(24),dp(24));
        root.setBackgroundColor(bg);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(root);

        Button back=new Button(this);back.setText("← بازگشت");back.setTextDirection(View.TEXT_DIRECTION_LTR);
        root.addView(back,new LinearLayout.LayoutParams(-2,dp(48)));
        back.setOnClickListener(v->finish());

        TextView heading=new TextView(this);heading.setText("تایمر تمرکز پومودورو");
        heading.setTextSize(24);heading.setTypeface(null,1);heading.setTextColor(fg);
        heading.setGravity(Gravity.CENTER);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(28);root.addView(heading,hp);

        TextView intro=new TextView(this);intro.setText("با بازه‌های کوتاه تمرکز، کارهایت را منظم‌تر انجام بده.");
        intro.setTextSize(14);intro.setTextColor(muted);intro.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.topMargin=dp(8);root.addView(intro,ip);

        LinearLayout modes=new LinearLayout(this);modes.setGravity(Gravity.CENTER);modes.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,-2);mp.topMargin=dp(28);root.addView(modes,mp);
        addMode(modes,"تمرکز","focus",accent);addMode(modes,"استراحت کوتاه","short",accent);addMode(modes,"استراحت بلند","long",accent);

        timer=new TextView(this);timer.setTextSize(58);timer.setTypeface(null,1);timer.setTextColor(accent);timer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=dp(42);root.addView(timer,tp);

        status=new TextView(this);status.setTextSize(16);status.setTextColor(muted);status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(12);root.addView(status,sp);

        LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(30);root.addView(controls,cp);
        startPause=new Button(this);startPause.setText("شروع");controls.addView(startPause);
        reset=new Button(this);reset.setText("از نو");LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-2,-2);rp.leftMargin=dp(12);controls.addView(reset,rp);
        startPause.setOnClickListener(v->{if(running)pauseTimer();else startTimer();});
        reset.setOnClickListener(v->resetTimer());

        sessionCount=new TextView(this);sessionCount.setTextColor(fg);sessionCount.setTextSize(16);sessionCount.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams scp=new LinearLayout.LayoutParams(-1,-2);scp.topMargin=dp(34);root.addView(sessionCount,scp);
        todayTotal=new TextView(this);todayTotal.setTextColor(muted);todayTotal.setTextSize(15);todayTotal.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ttp=new LinearLayout.LayoutParams(-1,-2);ttp.topMargin=dp(10);root.addView(todayTotal,ttp);
        updateUi();
        ThemeUtils.apply(this,root);
    }
    private void addMode(LinearLayout row,String label,String value,int accent){
        Button b=new Button(this);b.setText(label);b.setTextSize(12);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1);p.setMargins(dp(3),0,dp(3),0);row.addView(b,p);
        b.setOnClickListener(v->{if(running)return;mode=value;remaining=durationFor(mode);saveState();updateUi();});
    }
    private long durationFor(String m){return ("focus".equals(m)?25:("short".equals(m)?5:15))*60*1000L;}
    private void startTimer(){if(remaining<=0)remaining=durationFor(mode);running=true;deadline=System.currentTimeMillis()+remaining;saveState();FocusTimerReceiver.schedule(this,deadline);updateUi();handler.removeCallbacks(ticker);handler.post(ticker);}
    private void pauseTimer(){remaining=Math.max(0,deadline-System.currentTimeMillis());running=false;deadline=0;FocusTimerReceiver.cancel(this);handler.removeCallbacks(ticker);saveState();updateUi();}
    private void resetTimer(){handler.removeCallbacks(ticker);FocusTimerReceiver.cancel(this);running=false;deadline=0;remaining=durationFor(mode);saveState();updateUi();}
    private void tick(){
        if(!running)return;
        remaining=deadline-System.currentTimeMillis();
        if(remaining<=0){remaining=0;running=false;deadline=0;handler.removeCallbacks(ticker);onTimerFinished();return;}
        updateUi();handler.postDelayed(ticker,250);
    }
    private void onTimerFinished(){
        FocusTimerReceiver.cancel(this);
        if("focus".equals(mode)){
            db.addFocusSession(25*60);completed++;
            mode=(completed%4==0)?"long":"short";
        }else mode="focus";
        remaining=durationFor(mode);saveState();updateUi();
    }
    private void updateUi(){
        long ms=remaining;
        if(running)ms=Math.max(0,deadline-System.currentTimeMillis());
        long seconds=(ms+999)/1000;
        timer.setText(String.format(Locale.US,"%02d:%02d",seconds/60,seconds%60));
        status.setText("focus".equals(mode)?"زمان تمرکز":"short".equals(mode)?"زمان استراحت کوتاه":"زمان استراحت بلند");
        startPause.setText(running?"توقف موقت":"شروع");
        sessionCount.setText("جلسه‌های تکمیل‌شده: "+completed);
        int total=db==null?0:db.todayFocusSeconds();
        todayTotal.setText("تمرکز امروز: "+(total/3600)+" ساعت و "+((total%3600)/60)+" دقیقه");
    }
    private void loadState(){
        android.content.SharedPreferences p=getSharedPreferences(PREF,0);
        mode=p.getString("mode","focus");remaining=p.getLong("remaining",25*60*1000L);
        deadline=p.getLong("deadline",0);running=p.getBoolean("running",false);completed=p.getInt("completed",0);
        if(running) remaining=Math.max(0,deadline-System.currentTimeMillis());
    }
    private void saveState(){
        getSharedPreferences(PREF,0).edit().putString("mode",mode).putLong("remaining",remaining)
            .putLong("deadline",deadline).putBoolean("running",running).putInt("completed",completed).apply();
    }
    @Override protected void onResume(){super.onResume();loadState();ThemeUtils.apply(this,root);if(running){if(deadline<=System.currentTimeMillis())onTimerFinished();else {FocusTimerReceiver.schedule(this,deadline);handler.post(ticker);}}updateUi();}
    @Override protected void onPause(){super.onPause();if(running){remaining=Math.max(0,deadline-System.currentTimeMillis());saveState();}handler.removeCallbacks(ticker);}
    @Override protected void onDestroy(){
        handler.removeCallbacks(ticker);
        if (db != null) {
            db.close();
            db = null;
        }
        super.onDestroy();
    }
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
}