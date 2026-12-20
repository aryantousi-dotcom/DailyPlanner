package ir.dailyplanner.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.AlarmManager;

import android.app.TimePickerDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.Calendar;
import java.util.Locale;

public class TaskFormActivity extends BaseActivity {
    private static final int PICK_AUDIO=702;
    private static final String STATE_ACTION="ir.dailyplanner.app.MUSIC_STATE";
    private EditText title, description, alarmMessageInput;
    private Button alarmSoundButton, previewButton;
    private String alarmSoundUri = "";
    private TextView dateText, timeText, musicName, musicTime;
    private SeekBar musicProgress;
    private Spinner categorySpinner, prioritySpinner, recurrenceSpinner, messagePresetSpinner;
    private CheckBox reminderCheck;
    private DatabaseHelper db;
    private long id = -1;
    private String date, time;
    private final Calendar cal = Calendar.getInstance();
    private Task old;
    private boolean dark = false, previewPlaying = false, userSeeking = false;
    private boolean resumeSaveAfterAlarmPermission = false;
    private int musicDuration = 0;
    private static final String[] CATEGORIES ={"عمومی","شخصی","دانشگاه","کار","سلامتی","ورزش","مطالعه"};
    private static final String[] PRIORITIES={"کم","متوسط","زیاد","فوری"};
    private static final String[] RECURRENCES={"بدون تکرار","روزانه","هفتگی","ماهانه"};
    private static final String[] RECURRENCE_VALUES={"none","daily","weekly","monthly"};
    private static final String[] MESSAGE_PRESETS={"پیام آماده را انتخاب کنید","وقتشه با انرژی شروع کنی!","یادت نره به هدفت نزدیک‌تر بشی.","چند دقیقه تمرکز کن؛ از پسش برمیای!","زمان انجام کاریه که براش برنامه‌ریزی کردی."};
    private static final String[] MUSIC_NAMES={"پیانو و گیتار آرام","مدیتیشن","پیانوی خواب‌آور","غروب آرام"};
    private static final int[] MUSIC_RESOURCES={R.raw.focus_long_trail,R.raw.focus_meditation,R.raw.calm_sleep_piano,R.raw.warm_sunset};

    private final BroadcastReceiver musicReceiver=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            if(i==null||!STATE_ACTION.equals(i.getAction()))return;
            int pos=i.getIntExtra("position",0);musicDuration=i.getIntExtra("duration",0);previewPlaying=i.getBooleanExtra("playing",false);
            if(!userSeeking&&musicDuration>0)musicProgress.setProgress((int)(pos*1000.0/musicDuration));
            musicTime.setText(formatTime(pos)+" / "+formatTime(musicDuration));
            previewButton.setText(previewPlaying?"Ⅱ مکث":"▶ پخش");
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_form);
        dark=ThemeUtils.dark(this);
        db=new DatabaseHelper(this);
        title=findViewById(R.id.titleInput);description=findViewById(R.id.descriptionInput);
        dateText=findViewById(R.id.dateValue);timeText=findViewById(R.id.timeValue);
        categorySpinner=findViewById(R.id.categorySpinner);prioritySpinner=findViewById(R.id.prioritySpinner);
        recurrenceSpinner=findViewById(R.id.recurrenceSpinner);
        setSpinner(categorySpinner,CATEGORIES);setSpinner(prioritySpinner,PRIORITIES);setSpinner(recurrenceSpinner,RECURRENCES);
        LinearLayout root=(LinearLayout)findViewById(R.id.saveButton).getParent();

        addLabel(root,"پیام اختصاصی هنگام زنگ آلارم");
        messagePresetSpinner=new NoDimSpinner(this,Spinner.MODE_DROPDOWN);setSpinner(messagePresetSpinner,MESSAGE_PRESETS);insert(root,messagePresetSpinner);
        alarmMessageInput=new EditText(this);alarmMessageInput.setHint("پیام دلخواهت را بنویس...");alarmMessageInput.setTextSize(15);alarmMessageInput.setMinLines(2);alarmMessageInput.setGravity(Gravity.TOP|Gravity.RIGHT);alarmMessageInput.setPadding(12,10,12,10);insert(root,alarmMessageInput);
        messagePresetSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int position,long row){if(position>0)alarmMessageInput.setText(MESSAGE_PRESETS[position]);}
        });

        addLabel(root,"موسیقی اختصاصی آلارم");
        musicName=label("هنوز موسیقی‌ای انتخاب نشده است",14);insert(root,musicName);
        musicProgress=new SeekBar(this);musicProgress.setMax(1000);insert(root,musicProgress);
        musicTime=label("00:00 / 00:00",12);musicTime.setGravity(Gravity.CENTER);insert(root,musicTime);
        musicProgress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int value,boolean fromUser){if(fromUser&&musicDuration>0)musicTime.setText(formatTime((int)(value/1000f*musicDuration))+" / "+formatTime(musicDuration));}
            public void onStartTrackingTouch(SeekBar s){userSeeking=true;}
            public void onStopTrackingTouch(SeekBar s){userSeeking=false;if(musicDuration>0){Intent i=new Intent(TaskFormActivity.this,MusicPlaybackService.class);i.setAction(MusicPlaybackService.ACTION_SEEK);i.putExtra("position",(int)(s.getProgress()/1000f*musicDuration));startService(i);}}
        });
        LinearLayout transport=new LinearLayout(this);transport.setOrientation(LinearLayout.HORIZONTAL);transport.setGravity(Gravity.CENTER);
        previewButton=button("▶ پخش");Button pickMusic=button("انتخاب از حافظه");
        transport.addView(previewButton,new LinearLayout.LayoutParams(0,-2,1));transport.addView(pickMusic,new LinearLayout.LayoutParams(0,-2,1));insert(root,transport);
        previewButton.setOnClickListener(v->{if(previewPlaying){sendMusic(MusicPlaybackService.ACTION_PAUSE,null);}else if(!alarmSoundUri.isEmpty()){playSelectedMusic();}else Toast.makeText(this,"اول یک موسیقی انتخاب کن",Toast.LENGTH_SHORT).show();});
        pickMusic.setOnClickListener(v->pickAudio());
        addLabel(root,"یا یکی از موسیقی‌های آماده را انتخاب کن");
        for(int n=0;n<MUSIC_NAMES.length;n++)addMusicChoice(root,n);
        alarmSoundButton=button("انتخاب صدای اختصاصی از حافظه");
        LinearLayout.LayoutParams soundButtonParams=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        soundButtonParams.bottomMargin=dp(7);root.addView(alarmSoundButton,root.indexOfChild(findViewById(R.id.saveButton)),soundButtonParams);
        alarmSoundButton.setOnClickListener(v->pickAudio());

        addLabel(root,"میزان صدای موسیقی فعالیت");
        LinearLayout volumeRow=new LinearLayout(this);volumeRow.setOrientation(LinearLayout.HORIZONTAL);volumeRow.setGravity(Gravity.CENTER_VERTICAL);
        SeekBar activityVolume=new SeekBar(this);activityVolume.setMax(100);
        TextView activityVolumeValue=label(getSharedPreferences("settings",0).getInt("music_volume",75)+"٪",13);
        volumeRow.addView(activityVolume,new LinearLayout.LayoutParams(0,dp(42),1));
        volumeRow.addView(activityVolumeValue,new LinearLayout.LayoutParams(dp(48),-2));insert(root,volumeRow);
        activityVolume.setProgress(getSharedPreferences("settings",0).getInt("music_volume",75));
        activityVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int value,boolean fromUser){activityVolumeValue.setText(value+"٪");if(fromUser){getSharedPreferences("settings",0).edit().putInt("music_volume",value).apply();Intent vi=new Intent(TaskFormActivity.this,MusicPlaybackService.class);vi.setAction(MusicPlaybackService.ACTION_VOLUME);vi.putExtra("volume",value/100f);startService(vi);}}
            public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
        });

        reminderCheck=new CheckBox(this);reminderCheck.setText("یادآوری در زمان تعیین‌شده");reminderCheck.setTextSize(15);reminderCheck.setPadding(4,18,4,18);
        LinearLayout.LayoutParams reminderParams=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);reminderParams.topMargin=dp(7);insertWithParams(root,reminderCheck,reminderParams);
        findViewById(R.id.backButton).setOnClickListener(v->finish());
        date=String.format(Locale.US,"%04d/%02d/%02d",cal.get(Calendar.YEAR),cal.get(Calendar.MONTH)+1,cal.get(Calendar.DAY_OF_MONTH));
        time=String.format(Locale.US,"%02d:%02d",cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE));
        if(getIntent().hasExtra("id")) {
            id=getIntent().getLongExtra("id",-1);old=db.get(id);
            if(old!=null) {
                title.setText(old.title);description.setText(old.description);date=old.date;time=old.time;
                select(categorySpinner,CATEGORIES,old.category);prioritySpinner.setSelection(Math.max(0,Math.min(3,old.priority-1)));
                int ri=0;for(int i=0;i<RECURRENCE_VALUES.length;i++)if(RECURRENCE_VALUES[i].equals(old.recurrence))ri=i;
                recurrenceSpinner.setSelection(ri);reminderCheck.setChecked(old.reminderEnabled);alarmMessageInput.setText(old.alarmMessage);
                alarmSoundUri=old.alarmSoundUri;
                updateMusicName();
            }
        } else {
            alarmSoundUri="";
            updateMusicName();
        }
        refresh();
        findViewById(R.id.chooseDate).setOnClickListener(v->JalaliDate.showPicker(this,date,selected->{date=selected;refresh();}));
        findViewById(R.id.chooseTime).setOnClickListener(v->new TimePickerDialog(this,(view,h,m)->{time=String.format(Locale.US,"%02d:%02d",h,m);refresh();},cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),true).show());
        findViewById(R.id.saveButton).setOnClickListener(v->save());
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},701);
    }

    private void addMusicChoice(LinearLayout root,int index){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setOrientation(LinearLayout.HORIZONTAL);row.setPadding(4,2,4,2);
        TextView name=label(MUSIC_NAMES[index],14);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        Button select=button("انتخاب");row.addView(select);
        select.setOnClickListener(v->{alarmSoundUri=resourceUri(MUSIC_RESOURCES[index]);updateMusicName();});
        insert(root,row);
    }
    private String resourceUri(int res){return "android.resource://"+getPackageName()+"/"+res;}
    private void playSelectedMusic(){
        int volume=getSharedPreferences("settings",0).getInt("music_volume",75);
        Intent volumeIntent=new Intent(this,MusicPlaybackService.class);volumeIntent.setAction(MusicPlaybackService.ACTION_VOLUME);volumeIntent.putExtra("volume",volume/100f);startService(volumeIntent);
        sendMusic(MusicPlaybackService.ACTION_RESUME,alarmSoundUri);
    }
    private void sendMusic(String action,String uri){
        Intent i=new Intent(this,MusicPlaybackService.class);i.setAction(action);
        if(uri!=null){i.putExtra(MusicPlaybackService.EXTRA_URI,uri);i.putExtra("track_title",displayMusicName(uri));}
        if(Build.VERSION.SDK_INT>=26&&(MusicPlaybackService.ACTION_PLAY.equals(action)||MusicPlaybackService.ACTION_RESUME.equals(action)))startForegroundService(i);else startService(i);
    }
    private void updateMusicName(){musicName.setText(alarmSoundUri.isEmpty()?"هنوز موسیقی‌ای انتخاب نشده است":"موسیقی انتخاب‌شده: "+displayMusicName(alarmSoundUri));}
    private String displayMusicName(String uri){for(int i=0;i<MUSIC_RESOURCES.length;i++)if(uri.equals(resourceUri(MUSIC_RESOURCES[i])))return MUSIC_NAMES[i];int slash=uri.lastIndexOf('/');return slash>=0?uri.substring(slash+1):"فایل انتخاب‌شده";}
    private void pickAudio(){Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType("audio/*");pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(pick,PICK_AUDIO);}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==PICK_AUDIO&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            Uri uri=data.getData();alarmSoundUri=uri.toString();
            try{getContentResolver().takePersistableUriPermission(uri,data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(SecurityException ignored){}
            updateMusicName();
        }
    }
    private void addLabel(LinearLayout root,String value){TextView t=label(value,15);t.setPadding(4,18,4,5);insert(root,t);}
    private void insert(LinearLayout root,View view){root.addView(view,root.indexOfChild(findViewById(R.id.saveButton)),new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));}
    private void insertWithParams(LinearLayout root,View view,LinearLayout.LayoutParams params){root.addView(view,root.indexOfChild(findViewById(R.id.saveButton)),params);}
    private int dp(int value){return (int)(value*getResources().getDisplayMetrics().density+0.5f);}
    private TextView label(String value,int size){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(dark?0xFFFFFFFF:0xFF252B45);return t;}
    private Button button(String value){Button b=new Button(this);b.setText(value);return b;}
    private String formatTime(int ms){int s=Math.max(0,ms/1000);return String.format(Locale.US,"%02d:%02d",s/60,s%60);}
    @Override protected void onResume(){
        super.onResume();
        if(Build.VERSION.SDK_INT>=33)registerReceiver(musicReceiver,new IntentFilter(STATE_ACTION),Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(musicReceiver,new IntentFilter(STATE_ACTION));
        Intent i=new Intent(this,MusicPlaybackService.class);i.setAction(MusicPlaybackService.ACTION_STATE);startService(i);
        if(resumeSaveAfterAlarmPermission){resumeSaveAfterAlarmPermission=false;save();}
    }
    @Override protected void onPause(){try{unregisterReceiver(musicReceiver);}catch(SecurityException ignored){}super.onPause();}

    @Override
    protected void onDestroy() {
        if (db != null) {
            db.close();
            db = null;
        }
        super.onDestroy();
    }
    private void setSpinner(Spinner spinner,String[] values){spinner.setAdapter(ThemeUtils.spinnerAdapter(this,values));}
    private void select(Spinner spinner,String[] values,String value){for(int i=0;i<values.length;i++)if(values[i].equals(value)){spinner.setSelection(i);return;}}
    private void refresh(){dateText.setText(JalaliDate.display(date));timeText.setText(time);}
    private void save(){
        String name=title.getText().toString().trim();
        if(name.isEmpty()){title.setError("عنوان فعالیت را وارد کنید");title.requestFocus();return;}
        if(reminderCheck.isChecked() && requestAlarmAccessIfNeeded())return;
        saveTask();
    }

    /** Ask for Android's special alarm permissions only when the user enables an alarm. */
    private boolean requestAlarmAccessIfNeeded(){
        if(Build.VERSION.SDK_INT>=31){
            AlarmManager alarms=(AlarmManager)getSystemService(ALARM_SERVICE);
            if(alarms!=null&&!alarms.canScheduleExactAlarms()){
                new AlertDialog.Builder(this)
                        .setTitle("اجازه زمان‌بندی دقیق آلارم")
                        .setMessage("برای زنگ خوردن آلارم در ساعت دقیق، دسترسی «آلارم‌ها و یادآورها» را فعال کن. بدون آن، اندروید ممکن است یادآور را با کمی تأخیر اجرا کند.")
                        .setPositiveButton("فعال‌سازی",(dialog,which)->{
                            resumeSaveAfterAlarmPermission=true;
                            try{
                                Intent settings=new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:"+getPackageName()));
                                startActivity(settings);
                            }catch(Exception e){
                                resumeSaveAfterAlarmPermission=false;
                                Toast.makeText(this,"تنظیم این مجوز در دستگاه در دسترس نیست.",Toast.LENGTH_LONG).show();
                            }
                        })
                        .setNegativeButton("ادامه با زمان‌بندی معمولی",(dialog,which)->saveTask())
                        .show();
                return true;
            }
        }
        return false;
    }

    private void saveTask(){
        String name=title.getText().toString().trim();
        if(name.isEmpty()){title.setError("عنوان فعالیت را وارد کنید");title.requestFocus();return;}
        String recurrence=RECURRENCE_VALUES[recurrenceSpinner.getSelectedItemPosition()];
        Task task=new Task(id,name,description.getText().toString().trim(),date,time,
                old!=null&&old.done,CATEGORIES[categorySpinner.getSelectedItemPosition()],
                prioritySpinner.getSelectedItemPosition()+1,recurrence,reminderCheck.isChecked(),
                alarmMessageInput.getText().toString().trim(),alarmSoundUri);
        if(id==-1)task.id=db.insert(task);else db.update(task);
        ReminderScheduler.schedule(this,task);
        Toast.makeText(this,"فعالیت ذخیره شد",Toast.LENGTH_SHORT).show();
        finish();
    }
}
