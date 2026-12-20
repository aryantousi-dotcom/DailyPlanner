package ir.dailyplanner.app;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.content.res.AssetFileDescriptor;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import java.util.Random;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MusicPlaybackService extends Service {
    public static final String ACTION_PLAY="ir.dailyplanner.app.MUSIC_PLAY",ACTION_PAUSE="ir.dailyplanner.app.MUSIC_PAUSE",ACTION_RESUME="ir.dailyplanner.app.MUSIC_RESUME",ACTION_STOP="ir.dailyplanner.app.MUSIC_STOP",ACTION_VOLUME="ir.dailyplanner.app.MUSIC_VOLUME",ACTION_TIMER="ir.dailyplanner.app.MUSIC_TIMER",ACTION_RAIN="ir.dailyplanner.app.MUSIC_RAIN",ACTION_FOCUS="ir.dailyplanner.app.MUSIC_FOCUS",ACTION_SEEK="ir.dailyplanner.app.MUSIC_SEEK",ACTION_STATE="ir.dailyplanner.app.MUSIC_GET_STATE";
    public static final String EXTRA_URI="audio_uri",EXTRA_LOOP="loop_audio";
    private static final String CHANNEL="music_playback",TAG="MusicPlaybackService",STATE_ACTION="ir.dailyplanner.app.MUSIC_STATE";
    private MediaPlayer player;
    private AudioManager audioManager;
    private AudioManager.OnAudioFocusChangeListener focusListener;
    private AudioFocusRequest focusRequest;
    private boolean focusPaused=false;
    private AudioTrack ambientTrack;
    private Thread ambientThread;
    private volatile boolean ambientRunning=false;
    private Handler handler;
    private Runnable stopRunnable,stateRunnable;
    private float volume=0.8f;
    private boolean alarmMode=false;
    private String trackTitle="";
    private String currentUri="";
    private int resumePosition=0;
    private boolean prepared=false;

    @Override public void onCreate(){
        super.onCreate();handler=new Handler(Looper.getMainLooper());volume=getSharedPreferences("settings",0).getInt("music_volume",80)/100f;
        audioManager=(AudioManager)getSystemService(AUDIO_SERVICE);
        focusListener=change->{
            if(change==AudioManager.AUDIOFOCUS_GAIN){
                if(focusPaused){focusPaused=false;if(player!=null&&prepared)player.start();if(ambientTrack!=null&&ambientTrack.getPlayState()!=AudioTrack.PLAYSTATE_PLAYING)ambientTrack.play();updateNotification(alarmMode?"صدای آلارم در حال پخش":"موسیقی در حال پخش");}
            }else if(change==AudioManager.AUDIOFOCUS_LOSS||change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT||change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK){
                if(player!=null&&prepared&&player.isPlaying()){player.pause();focusPaused=true;}
                if(ambientTrack!=null&&ambientTrack.getPlayState()==AudioTrack.PLAYSTATE_PLAYING){ambientTrack.pause();focusPaused=true;}
                broadcastState();
            }
        };
        currentUri=getSharedPreferences("music_state",0).getString("uri","");
        resumePosition=getSharedPreferences("music_state",0).getInt("position",0);
        stateRunnable=new Runnable(){public void run(){broadcastState();if(player!=null&&prepared)handler.postDelayed(this,500);}};
    }
    // Legacy focus API is retained only for Android 6/7 compatibility.
    @SuppressWarnings("deprecation")
    private boolean requestAudioFocus(AudioAttributes attributes){
        try{
            if(Build.VERSION.SDK_INT>=26){
                focusRequest=new AudioFocusRequest.Builder(alarmMode?AudioManager.AUDIOFOCUS_GAIN_TRANSIENT:AudioManager.AUDIOFOCUS_GAIN)
                        .setAudioAttributes(attributes).setOnAudioFocusChangeListener(focusListener,handler).setWillPauseWhenDucked(true).build();
                return audioManager.requestAudioFocus(focusRequest)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
            }
            return audioManager.requestAudioFocus(focusListener,AudioManager.STREAM_MUSIC,alarmMode?AudioManager.AUDIOFOCUS_GAIN_TRANSIENT:AudioManager.AUDIOFOCUS_GAIN)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        }catch(Exception e){Log.w(TAG,"Audio focus request failed",e);return false;}
    }
    // Legacy focus release is required on devices below API 26.
    @SuppressWarnings("deprecation")
    private void abandonAudioFocus(){
        try{if(Build.VERSION.SDK_INT>=26&&focusRequest!=null)audioManager.abandonAudioFocusRequest(focusRequest);else if(audioManager!=null&&focusListener!=null)audioManager.abandonAudioFocus(focusListener);}catch(IllegalStateException ignored){}
        focusPaused=false;
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null)return START_NOT_STICKY;
        String action=intent.getAction();Log.i(TAG,"onStartCommand action="+action);
        // ACTION_RESUME may arrive through startForegroundService after Android recreated the service.
        // Promote it immediately so the system never kills playback for missing the foreground deadline.
        if(ACTION_RESUME.equals(action)){createChannel();startAsForeground("در حال آماده‌سازی موسیقی");}
        if(ACTION_PLAY.equals(action)){
            String uri=intent.getStringExtra(EXTRA_URI);alarmMode=intent.getBooleanExtra("alarm_mode",false);
            trackTitle=intent.getStringExtra("track_title");if(trackTitle==null)trackTitle="";
            Log.i(TAG,"play requested uri="+uri);
            if(uri!=null&&!uri.isEmpty()){currentUri=uri;resumePosition=0;getSharedPreferences("music_state",0).edit().putString("uri",uri).putInt("position",0).apply();play(uri,intent.getBooleanExtra(EXTRA_LOOP,false));}else showPlaybackError("آدرس فایل موسیقی دریافت نشد.");
        }else if(ACTION_RAIN.equals(action))playAmbient(true);
        else if(ACTION_FOCUS.equals(action))playAmbient(false);
        else if(ACTION_PAUSE.equals(action)){if(player!=null&&prepared){resumePosition=player.getCurrentPosition();getSharedPreferences("music_state",0).edit().putInt("position",resumePosition).apply();}if(player!=null&&player.isPlaying())player.pause();if(ambientTrack!=null&&ambientTrack.getPlayState()==AudioTrack.PLAYSTATE_PLAYING)ambientTrack.pause();abandonAudioFocus();updateNotification("مکث شده");broadcastState();}
        else if(ACTION_RESUME.equals(action)){String requested=intent.getStringExtra(EXTRA_URI);if(requested!=null&&!requested.isEmpty()&&!requested.equals(currentUri)){currentUri=requested;resumePosition=0;getSharedPreferences("music_state",0).edit().putString("uri",currentUri).putInt("position",0).apply();play(currentUri,false);}else if(player!=null&&prepared&&!player.isPlaying()){AudioAttributes attrs=new AudioAttributes.Builder().setUsage(alarmMode?AudioAttributes.USAGE_ALARM:AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();requestAudioFocus(attrs);player.start();updateNotification(alarmMode?"صدای آلارم در حال پخش":"موسیقی در حال پخش");}else if(player==null&&!currentUri.isEmpty()){play(currentUri,false);}else if(ambientTrack!=null&&ambientTrack.getPlayState()!=AudioTrack.PLAYSTATE_PLAYING){AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();requestAudioFocus(attrs);ambientTrack.play();updateNotification("موسیقی در حال پخش");}broadcastState();}
        else if(ACTION_SEEK.equals(action)){if(player!=null&&prepared){int p=Math.max(0,Math.min(intent.getIntExtra("position",0),player.getDuration()));player.seekTo(p);broadcastState();}}
        else if(ACTION_STATE.equals(action)){broadcastState();if(player==null&&ambientTrack==null)stopSelf(startId);}
        else if(ACTION_STOP.equals(action)){stopPlayback();stopSelf();}
        else if(ACTION_VOLUME.equals(action)){volume=Math.max(0f,Math.min(1f,intent.getFloatExtra("volume",0.8f)));if(player!=null)player.setVolume(volume,volume);if(ambientTrack!=null)ambientTrack.setVolume(volume);if(player==null&&ambientTrack==null)stopSelf(startId);}
        else if(ACTION_TIMER.equals(action)){int minutes=intent.getIntExtra("minutes",0);if(stopRunnable!=null)handler.removeCallbacks(stopRunnable);if(minutes>0){stopRunnable=()->{stopPlayback();stopSelf();};handler.postDelayed(stopRunnable,minutes*60_000L);}}
        return START_NOT_STICKY;
    }
    private void play(String value,boolean loop){
        stopPlayerOnly();createChannel();startAsForeground(alarmMode?"در حال آماده‌سازی صدای آلارم":"در حال آماده‌سازی موسیقی");
        try{
            player=new MediaPlayer();prepared=false;
            AudioAttributes playbackAttributes=new AudioAttributes.Builder().setUsage(alarmMode?AudioAttributes.USAGE_ALARM:AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
            requestAudioFocus(playbackAttributes);
            player.setAudioAttributes(playbackAttributes);
            Uri uri=Uri.parse(value);
            if("android.resource".equals(uri.getScheme())){
                int resourceId=0;
                if(uri.getPathSegments().size()==1){try{resourceId=Integer.parseInt(uri.getLastPathSegment());}catch(NumberFormatException ignored){}}
                else if(uri.getPathSegments().size()>=2){String type=uri.getPathSegments().get(0),name=uri.getPathSegments().get(1);resourceId=getResources().getIdentifier(name,type,getPackageName());}
                if(resourceId==0)throw new IllegalArgumentException("منبع صوتی داخل برنامه پیدا نشد: "+value);
                File cached=new File(getCacheDir(),"music_"+resourceId+".ogg");
                try(InputStream in=getResources().openRawResource(resourceId);FileOutputStream out=new FileOutputStream(cached)){byte[] buffer=new byte[8192];int count;while((count=in.read(buffer))!=-1)out.write(buffer,0,count);out.flush();}
                player.setDataSource(cached.getAbsolutePath());
            }else player.setDataSource(this,uri);
            player.setLooping(loop);player.setVolume(volume,volume);
            player.setOnPreparedListener(mp->{prepared=true;Log.i(TAG,"MediaPlayer prepared; duration="+mp.getDuration());if(resumePosition>0&&resumePosition<mp.getDuration()){mp.seekTo(resumePosition);}mp.start();resumePosition=0;updateNotification(alarmMode?"صدای آلارم در حال پخش":"موسیقی در حال پخش");handler.removeCallbacks(stateRunnable);handler.post(stateRunnable);broadcastState();});
            player.setOnCompletionListener(mp->{Log.i(TAG,"playback completed");stopPlayback();stopSelf();});
            player.setOnErrorListener((mp,what,extra)->{Log.e(TAG,"MediaPlayer error what="+what+" extra="+extra);showPlaybackError("پخش این فایل با خطا مواجه شد. فایل صوتی دیگری را امتحان کن.");stopPlayerOnly();stopForegroundCompat();stopSelf();broadcastState();return true;});
            player.prepareAsync();
        }catch(Exception e){Log.e(TAG,"Unable to start playback: "+value,e);showPlaybackError("پخش موسیقی ناموفق بود: "+(e.getMessage()==null?"خطای ناشناخته":e.getMessage()));stopPlayerOnly();stopForegroundCompat();stopSelf();broadcastState();}
    }
    private void broadcastState(){
        Intent i=new Intent(STATE_ACTION);i.setPackage(getPackageName());
        int position=0,duration=0;boolean isPlaying=false;
        if(player!=null&&prepared){try{position=player.getCurrentPosition();duration=player.getDuration();isPlaying=player.isPlaying();}catch(IllegalStateException ignored){}}
        i.putExtra("position",position);i.putExtra("duration",duration);i.putExtra("playing",isPlaying);i.putExtra("title",trackTitle);sendBroadcast(i);
    }
    // The pre-channel notification constructor is used only below API 26.
    @SuppressWarnings("deprecation")
    private void showPlaybackError(String text){createChannel();NotificationManager nm=getSystemService(NotificationManager.class);Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);b.setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle("مشکل در پخش موسیقی").setContentText(text).setAutoCancel(true);nm.notify(4104,b.build());}
    private void playAmbient(boolean rain){
        alarmMode=false;trackTitle=rain?"صدای باران":"صدای تمرکز";stopPlayerOnly();createChannel();startAsForeground(rain?"صدای باران در حال پخش":"صدای تمرکز در حال پخش");
        int rate=22050,buffer=AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);if(buffer<1024)buffer=4096;
        AudioAttributes ambientAttributes=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();requestAudioFocus(ambientAttributes);
        ambientTrack=new AudioTrack.Builder().setAudioAttributes(ambientAttributes).setAudioFormat(new AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setBufferSizeInBytes(buffer*2).setTransferMode(AudioTrack.MODE_STREAM).build();
        ambientTrack.setVolume(volume);ambientTrack.play();ambientRunning=true;final AudioTrack track=ambientTrack;
        ambientThread=new Thread(()->{Random random=new Random();short[] samples=new short[1024];double phase=0;float filtered=0;while(ambientRunning){for(int i=0;i<samples.length;i++){float noise=(random.nextFloat()*2f-1f);double value;if(rain){filtered=filtered*0.965f+noise*0.035f;float drops=random.nextFloat()>0.997f?(random.nextFloat()*0.8f):0f;value=(filtered*0.72f+drops)*0.20f;}else{phase+=2*Math.PI*174.0/rate;if(phase>2*Math.PI)phase-=2*Math.PI;value=(Math.sin(phase)*0.10+noise*0.012);}samples[i]=(short)(Math.max(-1,Math.min(1,value))*Short.MAX_VALUE);}if(track.write(samples,0,samples.length)<0)break;}}, "AmbientAudio");
        ambientThread.setDaemon(true);ambientThread.start();broadcastState();
    }
    private void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel(CHANNEL,"پخش موسیقی",NotificationManager.IMPORTANCE_LOW));}}
    private void startAsForeground(String text){Notification n=buildNotification(text);if(Build.VERSION.SDK_INT>=29)startForeground(4102,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);else startForeground(4102,n);}
    private void updateNotification(String text){NotificationManager nm=getSystemService(NotificationManager.class);nm.notify(4102,buildNotification(text));}
    // The legacy builder and priority are intentionally limited to API < 26.
    @SuppressWarnings("deprecation")
    private Notification buildNotification(String text){
        Intent stop=new Intent(this,MusicPlaybackService.class);stop.setAction(ACTION_STOP);
        PendingIntent stopPi=PendingIntent.getService(this,4103,stop,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        boolean paused=text.contains("مکث");
        Intent control=new Intent(this,MusicPlaybackService.class);control.setAction(paused?ACTION_RESUME:ACTION_PAUSE);
        PendingIntent controlPi=PendingIntent.getService(this,4104,control,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(trackTitle.isEmpty()?"موسیقی برنامه‌ریز روزانه":trackTitle).setContentText(text).setOngoing(true)
                .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,paused?android.R.drawable.ic_media_play:android.R.drawable.ic_media_pause),paused?"ادامه":"مکث",controlPi).build())
                .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,android.R.drawable.ic_menu_close_clear_cancel),"توقف",stopPi).build());
        if(Build.VERSION.SDK_INT<26)b.setPriority(Notification.PRIORITY_LOW);return b.build();
    }
    private void stopPlayerOnly(){
        abandonAudioFocus();handler.removeCallbacks(stateRunnable);ambientRunning=false;
        if(ambientTrack!=null){try{ambientTrack.pause();ambientTrack.flush();ambientTrack.stop();}catch(IllegalStateException ignored){}ambientTrack.release();ambientTrack=null;}
        if(player!=null){try{if(player.isPlaying())player.stop();}catch(IllegalStateException ignored){}player.release();player=null;}prepared=false;
    }
    // stopForeground(boolean) is the compatibility path for API 23.
    @SuppressWarnings("deprecation")
    private void stopForegroundCompat(){
        if(Build.VERSION.SDK_INT>=24)stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
    }
    private void stopPlayback(){if(stopRunnable!=null)handler.removeCallbacks(stopRunnable);stopPlayerOnly();currentUri="";resumePosition=0;getSharedPreferences("music_state",0).edit().remove("uri").remove("position").apply();stopForegroundCompat();broadcastState();}
    @Override public void onDestroy(){if(stopRunnable!=null)handler.removeCallbacks(stopRunnable);stopPlayerOnly();stopForegroundCompat();super.onDestroy();}
    @Override public android.os.IBinder onBind(Intent intent){return null;}
}

