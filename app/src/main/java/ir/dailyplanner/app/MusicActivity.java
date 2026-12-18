package ir.dailyplanner.app;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.graphics.Color;

public class MusicActivity extends BaseActivity {
    private static final int PICK_AUDIO=501;
    private static final String STATE_ACTION="ir.dailyplanner.app.MUSIC_STATE";
    private Uri selected;
    private TextView selectedText,status,trackTitle,timeText;
    private SeekBar volume,progress;
    private Button playPause;
    private boolean dark, userSeeking=false, playing=false;
    private int duration=0;
    private String currentTitle="";

    private final BroadcastReceiver stateReceiver=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            if(i==null||!STATE_ACTION.equals(i.getAction()))return;
            int pos=i.getIntExtra("position",0);
            duration=i.getIntExtra("duration",0);
            playing=i.getBooleanExtra("playing",false);
            String title=i.getStringExtra("title");
            if(title!=null&&!title.isEmpty()){currentTitle=title;trackTitle.setText("اکنون در حال پخش: "+title);}
            if(!userSeeking&&duration>0)progress.setProgress((int)(pos*1000.0/duration));
            timeText.setText(formatTime(pos)+" / "+formatTime(duration));
            playPause.setText(playing?"Ⅱ مکث":"▶ پخش");
            if(duration<=0&&pos<=0&&title==null){timeText.setText("00:00 / 00:00");}
        }
    };

    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);dark=ThemeUtils.dark(this);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(22),dp(20),dp(22),dp(24));root.setGravity(Gravity.TOP);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackgroundColor(dark?0xFF12141D:Color.WHITE);
        Button back=btn("← بازگشت");root.addView(back);back.setOnClickListener(v->finish());
        TextView title=label("موسیقی و صدا",25);title.setPadding(0,dp(22),0,dp(12));root.addView(title);
        root.addView(label("از موسیقی‌های آماده استفاده کن یا فایل دلخواهت را از حافظه انتخاب کن.",15));

        LinearLayout playerCard=new LinearLayout(this);playerCard.setOrientation(LinearLayout.VERTICAL);playerCard.setPadding(dp(12),dp(10),dp(12),dp(10));playerCard.setBackgroundColor(dark?0xFF252A39:0xFFF0F2FA);
        trackTitle=label("هنوز موسیقی‌ای انتخاب نشده است",15);playerCard.addView(trackTitle);
        progress=new SeekBar(this);progress.setMax(1000);playerCard.addView(progress);
        timeText=label("00:00 / 00:00",12);timeText.setGravity(Gravity.CENTER);playerCard.addView(timeText);
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int value,boolean fromUser){if(fromUser&&duration>0)timeText.setText(formatTime((int)(value/1000f*duration))+" / "+formatTime(duration));}
            public void onStartTrackingTouch(SeekBar s){userSeeking=true;}
            public void onStopTrackingTouch(SeekBar s){userSeeking=false;if(duration>0){int target=(int)(s.getProgress()/1000f*duration);sendSeek(target);}}
        });
        LinearLayout transport=new LinearLayout(this);transport.setGravity(Gravity.CENTER);transport.setOrientation(LinearLayout.HORIZONTAL);
        playPause=btn("▶ پخش");
        transport.addView(playPause,new LinearLayout.LayoutParams(-1,-2));playerCard.addView(transport);
        root.addView(playerCard,new LinearLayout.LayoutParams(-1,-2));
        playPause.setOnClickListener(v->{if(playing)send(MusicPlaybackService.ACTION_PAUSE,null);else if(selected!=null)send(MusicPlaybackService.ACTION_RESUME,selected.toString());else status.setText("ابتدا یکی از موسیقی‌ها را انتخاب کن.");});

        TextView defaultsTitle=label("موسیقی‌های پیش‌فرض",18);defaultsTitle.setPadding(0,dp(18),0,dp(8));root.addView(defaultsTitle);
        addDefaultTrack(root,"پیانو و گیتار آرام","مناسب مطالعه و تمرکز",R.raw.focus_long_trail);
        addDefaultTrack(root,"مدیتیشن","موسیقی ملایم برای آرامش",R.raw.focus_meditation);
        addDefaultTrack(root,"پیانوی خواب‌آور","فضای آرام و رویایی",R.raw.calm_sleep_piano);
        addDefaultTrack(root,"غروب آرام","گیتار، پیانو و سازهای زهی",R.raw.warm_sunset);
        TextView credits=label("اعتبار آثار: Long Trail — Kevin MacLeod (Public Domain)؛ Meditation Impromptu 01 — Kevin MacLeod (CC BY 3.0)؛ Sleep (Piano Only Mix) — Scott Buckley (CC BY 4.0)؛ Warm Sunset — MusicLFiles (CC BY 4.0). مجوزها: creativecommons.org/licenses/by/3.0 و creativecommons.org/licenses/by/4.0",11);
        credits.setPadding(0,dp(8),0,dp(12));root.addView(credits);
        Button choose=btn("انتخاب موسیقی از حافظه");root.addView(choose);choose.setOnClickListener(v->pickAudio());
        selectedText=label("هنوز فایلی از حافظه انتخاب نشده است",14);selectedText.setPadding(0,dp(12),0,dp(12));root.addView(selectedText);

        TextView ambientTitle=label("صداهای داخلی",16);ambientTitle.setPadding(0,dp(16),0,dp(4));root.addView(ambientTitle);
        LinearLayout ambient=new LinearLayout(this);ambient.setOrientation(LinearLayout.HORIZONTAL);root.addView(ambient);
        Button rain=btn("صدای باران"),focus=btn("صدای تمرکز");ambient.addView(rain,new LinearLayout.LayoutParams(0,-2,1));ambient.addView(focus,new LinearLayout.LayoutParams(0,-2,1));
        rain.setOnClickListener(v->{send(MusicPlaybackService.ACTION_RAIN,null);status.setText("صدای باران در حال پخش است.");});
        focus.setOnClickListener(v->{send(MusicPlaybackService.ACTION_FOCUS,null);status.setText("صدای تمرکز در حال پخش است.");});
        TextView volumeLabel=label("میزان صدا",16);volumeLabel.setPadding(0,dp(16),0,dp(4));root.addView(volumeLabel);
        volume=new SeekBar(this);volume.setMax(100);volume.setProgress(80);root.addView(volume);
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int value,boolean user){if(user){Intent i=new Intent(MusicActivity.this,MusicPlaybackService.class);i.setAction(MusicPlaybackService.ACTION_VOLUME);i.putExtra("volume",value/100f);startService(i);}}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        TextView timerLabel=label("توقف خودکار موسیقی",16);timerLabel.setPadding(0,dp(14),0,dp(4));root.addView(timerLabel);
        LinearLayout timers=new LinearLayout(this);timers.setOrientation(LinearLayout.HORIZONTAL);root.addView(timers);
        for(int min:new int[]{15,30,60}){Button t=btn(min+" دقیقه");timers.addView(t,new LinearLayout.LayoutParams(0,-2,1));t.setOnClickListener(v->{Intent i=new Intent(this,MusicPlaybackService.class);i.setAction(MusicPlaybackService.ACTION_TIMER);i.putExtra("minutes",min);startService(i);status.setText("توقف خودکار پس از "+min+" دقیقه تنظیم شد.");});}
        status=label("آماده",13);status.setPadding(0,dp(14),0,0);root.addView(status);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(root);setContentView(scroll);ThemeUtils.apply(this,scroll);
        String saved=getSharedPreferences("music_settings",0).getString("selected_uri","");
        if(!saved.isEmpty()){selected=Uri.parse(saved);selectedText.setText("فایل انتخاب‌شده: "+displayName(saved));}
    }

    private void addDefaultTrack(LinearLayout parent,String name,String detail,int resource){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.HORIZONTAL);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(10),dp(7),dp(10),dp(7));
        LinearLayout texts=new LinearLayout(this);texts.setOrientation(LinearLayout.VERTICAL);texts.addView(label(name,15));texts.addView(label(detail,12));
        card.addView(texts,new LinearLayout.LayoutParams(0,-2,1));
        Button play=btn("▶ پخش");card.addView(play);parent.addView(card,new LinearLayout.LayoutParams(-1,-2));
        play.setOnClickListener(v->{String uri="android.resource://"+getPackageName()+"/"+resource;selected=Uri.parse(uri);getSharedPreferences("music_settings",0).edit().putString("selected_uri",uri).apply();selectedText.setText("موسیقی پیش‌فرض انتخاب‌شده: "+name);startTrack(uri,name);});
    }
    private void startTrack(String uri,String name){currentTitle=name;trackTitle.setText("در حال آماده‌سازی: "+name);progress.setProgress(0);duration=0;send(MusicPlaybackService.ACTION_PLAY,uri,name);}
    private void sendSeek(int position){Intent i=new Intent(this,MusicPlaybackService.class);i.setAction(MusicPlaybackService.ACTION_SEEK);i.putExtra("position",position);startService(i);}
    private String formatTime(int ms){int sec=Math.max(0,ms/1000);return String.format(java.util.Locale.US,"%02d:%02d",sec/60,sec%60);}
    private TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(dark?Color.WHITE:0xFF252B45);t.setTextSize(size);return t;}
    private Button btn(String s){Button b=new Button(this);b.setText(s);b.setTextColor(dark?Color.WHITE:0xFF394B91);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(dark?0xFF383D50:0xFFE8EBFA));return b;}
    private void pickAudio(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("audio/*");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,PICK_AUDIO);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PICK_AUDIO&&result==RESULT_OK&&data!=null&&data.getData()!=null){selected=data.getData();try{getContentResolver().takePersistableUriPermission(selected,data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}getSharedPreferences("music_settings",0).edit().putString("selected_uri",selected.toString()).apply();selectedText.setText("فایل انتخاب‌شده: "+displayName(selected.toString()));startTrack(selected.toString(),displayName(selected.toString()));}}
    private String displayName(String uri){String path=uri;int slash=path.lastIndexOf('/');if(slash>=0&&slash<path.length()-1)path=path.substring(slash+1);return path;}
    private void send(String action,String uri){send(action,uri,currentTitle);}
    private void send(String action,String uri,String title){Intent i=new Intent(this,MusicPlaybackService.class);i.setAction(action);if(uri!=null)i.putExtra(MusicPlaybackService.EXTRA_URI,uri);if(title!=null)i.putExtra("track_title",title);if(Build.VERSION.SDK_INT>=26&&(MusicPlaybackService.ACTION_PLAY.equals(action)||MusicPlaybackService.ACTION_RESUME.equals(action)||MusicPlaybackService.ACTION_RAIN.equals(action)||MusicPlaybackService.ACTION_FOCUS.equals(action)))startForegroundService(i);else startService(i);}
    @Override protected void onResume(){super.onResume();ThemeUtils.apply(this,findViewById(android.R.id.content));if(Build.VERSION.SDK_INT>=33)registerReceiver(stateReceiver,new IntentFilter(STATE_ACTION),Context.RECEIVER_NOT_EXPORTED);else registerReceiver(stateReceiver,new IntentFilter(STATE_ACTION));Intent i=new Intent(this,MusicPlaybackService.class);i.setAction(MusicPlaybackService.ACTION_STATE);startService(i);}
    @Override protected void onPause(){try{unregisterReceiver(stateReceiver);}catch(Exception ignored){}super.onPause();}
}

