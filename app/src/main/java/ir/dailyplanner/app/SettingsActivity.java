package ir.dailyplanner.app;

import android.Manifest;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.*;

public class SettingsActivity extends BaseActivity {
    private static final int CREATE_BACKUP=8101, RESTORE_BACKUP=8102;
    private LinearLayout root;
    private boolean dark;
    private Switch notificationSwitch;
    private final int[] colors={0xFF4557A5,0xFF008F87,0xFF7B4FA3,0xFFD06A35,0xFFB23B58};
    private final String[] colorNames={"آبی","فیروزه‌ای","بنفش","نارنجی","زرشکی"};
    private final int[] tracks={R.raw.focus_long_trail,R.raw.focus_meditation,R.raw.calm_sleep_piano,R.raw.warm_sunset};
    private final String[] trackNames={"پیانو و گیتار آرام","مدیتیشن","پیانوی خواب‌آور","غروب آرام"};

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        build();
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private int bg(){return dark?0xFF12141D:Color.WHITE;}
    private int fg(){return dark?Color.WHITE:0xFF252B45;}
    private int muted(){return dark?0xFFADB3C5:0xFF6E768C;}
    private int card(){return dark?0xFF252A39:0xFFF0F2FA;}
    private void build(){
        dark=ThemeUtils.dark(this);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(16),dp(20),dp(24));root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackground(ThemeUtils.backgroundDrawable(this));
        Button back=button("← بازگشت");LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,dp(48));bp.gravity=Gravity.LEFT;bp.topMargin=dp(40);bp.bottomMargin=dp(12);root.addView(back,bp);back.setOnClickListener(v->finish());
        TextView title=label("تنظیمات",26,true);root.addView(title);
        TextView subtitle=label("برنامه‌ریز روزانه را مطابق نیازت شخصی‌سازی کن.",14,false);subtitle.setPadding(0,dp(5),0,dp(14));root.addView(subtitle);
        section("ظاهر برنامه");
        Switch theme=new Switch(this);theme.setText("حالت تاریک");theme.setTextColor(fg());theme.setTextSize(17);theme.setChecked(dark);addRow(theme);
        theme.setOnCheckedChangeListener((v,checked)->{getSharedPreferences("settings",0).edit().putBoolean("dark_mode",checked).apply();dark=checked;build();});
        TextView colorTitle=label("رنگ اصلی برنامه",15,true);colorTitle.setPadding(0,dp(14),0,dp(5));root.addView(colorTitle);
        RadioGroup palette=new RadioGroup(this);palette.setOrientation(LinearLayout.VERTICAL);int selected=getSharedPreferences("settings",0).getInt("accent_color",colors[0]);
        int selectedColorId=-1;
        for(int i=0;i<colors.length;i++){RadioButton rb=new RadioButton(this);rb.setId(View.generateViewId());rb.setText(colorNames[i]);rb.setTextColor(fg());rb.setButtonTintList(android.content.res.ColorStateList.valueOf(colors[i]));rb.setBackground(ThemeUtils.choiceBackground(this));rb.setPadding(dp(14),dp(8),dp(14),dp(8));rb.setMinHeight(dp(50));rb.setTag(colors[i]);RadioGroup.LayoutParams colorLp=new RadioGroup.LayoutParams(-1,-2);colorLp.bottomMargin=dp(7);palette.addView(rb,colorLp);if(selected==colors[i])selectedColorId=rb.getId();}
        if(selectedColorId!=-1)palette.check(selectedColorId);
        root.addView(palette);palette.setOnCheckedChangeListener((g,id)->{RadioButton r=findViewById(id);if(r!=null){getSharedPreferences("settings",0).edit().putInt("accent_color",(int)r.getTag()).apply();ThemeUtils.apply(this,root);Toast.makeText(this,"رنگ برنامه تغییر کرد.",Toast.LENGTH_SHORT).show();}});
        TextView backgroundTitle=label("تم پس‌زمینه",15,true);backgroundTitle.setPadding(0,dp(16),0,dp(5));root.addView(backgroundTitle);
        TextView backgroundHint=label("یکی از پس‌زمینه‌های گرادیانی را انتخاب کن؛ ظاهر انتخاب‌شده در بخش‌های مختلف برنامه استفاده می‌شود.",13,false);root.addView(backgroundHint);
        String[] backgroundNames={"کهکشان ارغوانی","تالاب استوایی","غروب آتشین","جنگل افسانه‌ای","رویای شکوفه‌ها"};
        RadioGroup backgrounds=new RadioGroup(this);backgrounds.setOrientation(LinearLayout.VERTICAL);
        int chosenBackground=ThemeUtils.backgroundTheme(this),chosenBackgroundId=-1;
        for(int i=0;i<backgroundNames.length;i++){RadioButton option=new RadioButton(this);option.setId(View.generateViewId());option.setText(backgroundNames[i]);option.setTextColor(fg());option.setButtonTintList(android.content.res.ColorStateList.valueOf(colors[i]));option.setBackground(ThemeUtils.choiceBackground(this));option.setPadding(dp(14),dp(8),dp(14),dp(8));option.setMinHeight(dp(50));option.setTag(i);RadioGroup.LayoutParams bgLp=new RadioGroup.LayoutParams(-1,-2);bgLp.bottomMargin=dp(7);backgrounds.addView(option,bgLp);if(i==chosenBackground)chosenBackgroundId=option.getId();}
        if(chosenBackgroundId!=-1)backgrounds.check(chosenBackgroundId);
        root.addView(backgrounds);
        backgrounds.setOnCheckedChangeListener((group,checkedId)->{RadioButton option=findViewById(checkedId);if(option!=null){getSharedPreferences("settings",0).edit().putInt("background_theme",(int)option.getTag()).apply();root.setBackground(ThemeUtils.backgroundDrawable(this));ThemeUtils.apply(this,root);Toast.makeText(this,"تم پس‌زمینه تغییر کرد.",Toast.LENGTH_SHORT).show();}});
        section("اعلان‌ها");
        notificationSwitch=new Switch(this);notificationSwitch.setText("فعال بودن اعلان‌های برنامه");notificationSwitch.setTextColor(fg());notificationSwitch.setChecked(getSharedPreferences("settings",0).getBoolean("notifications_enabled",true));addRow(notificationSwitch);
        notificationSwitch.setOnCheckedChangeListener((v,checked)->{getSharedPreferences("settings",0).edit().putBoolean("notifications_enabled",checked).apply();if(checked&&Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},701);});
        section("آلارم و موسیقی");
        TextView soundLabel=label("صدای پیش‌فرض یادآور (برای فعالیت‌هایی که صدای اختصاصی ندارند)",14,false);root.addView(soundLabel);
        Spinner sound=new NoDimSpinner(this,Spinner.MODE_DROPDOWN);String[] choices={"صدای پیش‌فرض دستگاه",trackNames[0],trackNames[1],trackNames[2],trackNames[3]};sound.setAdapter(ThemeUtils.spinnerAdapter(this,choices));root.addView(sound);
        String saved=getSharedPreferences("settings",0).getString("default_alarm_uri","");
        int selectedTrack=0;for(int i=0;i<tracks.length;i++)if(saved.equals(resourceUri(tracks[i])))selectedTrack=i+1;sound.setSelection(selectedTrack);
        sound.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long row){String uri=pos==0?"":resourceUri(tracks[pos-1]);getSharedPreferences("settings",0).edit().putString("default_alarm_uri",uri).apply();}});
        TextView volumeLabel=label("میزان صدای موسیقی",14,true);volumeLabel.setPadding(0,dp(12),0,dp(3));root.addView(volumeLabel);
        SeekBar volume=new SeekBar(this);volume.setMax(100);volume.setProgress(getSharedPreferences("settings",0).getInt("music_volume",80));root.addView(volume);
        TextView volumeValue=label(volume.getProgress()+"٪",13,false);root.addView(volumeValue);volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){volumeValue.setText(p+"٪");if(user){getSharedPreferences("settings",0).edit().putInt("music_volume",p).apply();Intent volumeIntent=new Intent(SettingsActivity.this,MusicPlaybackService.class);volumeIntent.setAction(MusicPlaybackService.ACTION_VOLUME);volumeIntent.putExtra("volume",p/100f);startService(volumeIntent);}}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        // Per-activity music can still be selected directly in the activity form.
        section("پشتیبان‌گیری و بازیابی");
        TextView backupInfo=label("از اطلاعات فعالیت‌ها، عادت‌ها و گزارش تمرکز یک نسخه پشتیبان تهیه کن. فایل پشتیبان را در جای امن نگه دار.",14,false);root.addView(backupInfo);
        Button backup=button("تهیه نسخه پشتیبان");LinearLayout.LayoutParams backupParams=new LinearLayout.LayoutParams(-1,-2);backupParams.bottomMargin=dp(7);root.addView(backup,backupParams);backup.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/octet-stream");i.putExtra(Intent.EXTRA_TITLE,"DailyPlanner-backup.db");startActivityForResult(i,CREATE_BACKUP);});
        Button restore=button("بازیابی نسخه پشتیبان");LinearLayout.LayoutParams restoreParams=new LinearLayout.LayoutParams(-1,-2);restoreParams.topMargin=dp(3);restoreParams.bottomMargin=dp(8);root.addView(restore,restoreParams);restore.setOnClickListener(v->{new AlertDialog.Builder(this).setTitle("بازیابی اطلاعات").setMessage("با بازیابی، اطلاعات فعلی برنامه با اطلاعات فایل پشتیبان جایگزین می‌شود. قبل از ادامه یک نسخه پشتیبان از اطلاعات فعلی تهیه کن.").setNegativeButton("انصراف",null).setPositiveButton("انتخاب فایل", (d,w)->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,RESTORE_BACKUP);}).show();});
        TextView note=label("پس از انتخاب فایل بازیابی، برنامه را یک‌بار ببند و دوباره باز کن تا اطلاعات بازیابی‌شده بارگذاری شوند.",12,false);note.setPadding(0,dp(8),0,dp(8));root.addView(note);
        section("درباره برنامه");
        Button statsButton=button("آمار و گزارش عملکرد");root.addView(statsButton);
        statsButton.setOnClickListener(v->startActivity(new Intent(this,StatsActivity.class)));
        Button updateButton=button("بررسی و دریافت به‌روزرسانی");root.addView(updateButton);updateButton.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/aryantousi-dotcom/DailyPlanner/releases/latest")));}catch(Exception e){Toast.makeText(this,"باز کردن صفحه به‌روزرسانی ممکن نیست.",Toast.LENGTH_SHORT).show();}});
        Button rateButton=button("امتیاز دادن به برنامه");LinearLayout.LayoutParams rateParams=new LinearLayout.LayoutParams(-1,-2);rateParams.topMargin=dp(6);root.addView(rateButton,rateParams);rateButton.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("market://details?id="+getPackageName())));}catch(Exception e){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/store/apps/details?id="+getPackageName())));}catch(ActivityNotFoundException ignored){Toast.makeText(this,"صفحه امتیازدهی در دسترس نیست.",Toast.LENGTH_SHORT).show();}}});
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(root);setContentView(scroll);
    }
    private void section(String text){TextView t=label(text,18,true);t.setPadding(0,dp(20),0,dp(8));root.addView(t);}
    private void addRow(View v){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(10),dp(14),dp(10));row.setBackgroundColor(card());row.addView(v);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(6);root.addView(row,p);}
    private TextView label(String text,int size,boolean bold){TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(fg());if(bold)t.setTypeface(null,1);return t;}
    private Button button(String text){Button b=new Button(this);b.setText(text);b.setTextColor(fg());b.setAllCaps(false);b.setMinHeight(dp(50));b.setBackground(ThemeUtils.choiceBackground(this));b.setPadding(dp(16),dp(8),dp(16),dp(8));return b;}
    private String resourceUri(int id){return "android.resource://"+getPackageName()+"/"+id;}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==701&&results.length>0&&results[0]!=PackageManager.PERMISSION_GRANTED){getSharedPreferences("settings",0).edit().putBoolean("notifications_enabled",false).apply();if(notificationSwitch!=null)notificationSwitch.setChecked(false);Toast.makeText(this,"مجوز اعلان داده نشد؛ اعلان‌های برنامه غیرفعال شدند.",Toast.LENGTH_LONG).show();}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();if(request==CREATE_BACKUP)exportDatabase(uri);else if(request==RESTORE_BACKUP)importDatabase(uri);}
    private void exportDatabase(Uri uri){
        try{
            DatabaseHelper helper=new DatabaseHelper(this);android.database.Cursor checkpoint=helper.getReadableDatabase().rawQuery("PRAGMA wal_checkpoint(FULL)",null);checkpoint.close();helper.close();
            File source=getDatabasePath("daily_planner.db");
            try(InputStream in=new FileInputStream(source);OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("امکان نوشتن فایل وجود ندارد");byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);out.flush();}
            Toast.makeText(this,"نسخه پشتیبان ذخیره شد.",Toast.LENGTH_LONG).show();
        }catch(Exception e){Toast.makeText(this,"تهیه نسخه پشتیبان ناموفق بود: "+e.getMessage(),Toast.LENGTH_LONG).show();}
    }
    private void importDatabase(Uri uri){
        try{
            File staged=new File(getFilesDir(),"restore_pending.db");
            try(InputStream raw=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(staged)){if(raw==null)throw new IOException("فایل قابل خواندن نیست");java.io.DataInputStream in=new java.io.DataInputStream(raw);byte[] head=new byte[16];in.readFully(head);if(!new String(head,"US-ASCII").equals("SQLite format 3\u0000"))throw new IOException("فایل انتخاب‌شده پشتیبان معتبر SQLite نیست");out.write(head);byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);}
            getSharedPreferences("settings",0).edit().putBoolean("restore_pending",true).apply();
            Toast.makeText(this,"فایل پشتیبان آماده شد. برنامه را کاملاً ببند و دوباره اجرا کن تا بازیابی انجام شود.",Toast.LENGTH_LONG).show();
        }catch(Exception e){Toast.makeText(this,"بازیابی ناموفق بود: "+e.getMessage(),Toast.LENGTH_LONG).show();}
    }
}