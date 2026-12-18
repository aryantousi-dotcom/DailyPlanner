package ir.dailyplanner.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** SQLite persistence for tasks, habits, and completed focus sessions. */
public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "daily_planner.db";
    private static final int DATABASE_VERSION = 9;

    public DatabaseHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE tasks (id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,description TEXT,date TEXT,time TEXT,done INTEGER DEFAULT 0,category TEXT NOT NULL DEFAULT 'عمومی',priority INTEGER NOT NULL DEFAULT 1,recurrence TEXT NOT NULL DEFAULT 'none',reminder_enabled INTEGER NOT NULL DEFAULT 0,recurrence_generated INTEGER NOT NULL DEFAULT 0,alarm_message TEXT NOT NULL DEFAULT '',alarm_sound_uri TEXT NOT NULL DEFAULT '')");
        createHabitTables(db);
        createFocusTable(db);
    }
    private void createHabitTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS habits (id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,days TEXT NOT NULL DEFAULT '1,2,3,4,5,6,7',created_at TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS habit_logs (id INTEGER PRIMARY KEY AUTOINCREMENT,habit_id INTEGER NOT NULL,log_date TEXT NOT NULL,done INTEGER NOT NULL DEFAULT 1,UNIQUE(habit_id,log_date),FOREIGN KEY(habit_id) REFERENCES habits(id) ON DELETE CASCADE)");
    }
    private void createFocusTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS focus_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT,duration_seconds INTEGER NOT NULL,completed_at TEXT NOT NULL)");
    }
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Keep migrations incremental: each version adds only the schema it owns.
        // Never drop or recreate user tables here; existing planner data must survive upgrades.
        if (oldVersion < 3) {
            addColumnIfMissing(db,"category","TEXT NOT NULL DEFAULT 'عمومی'");
            addColumnIfMissing(db,"priority","INTEGER NOT NULL DEFAULT 1");
            addColumnIfMissing(db,"recurrence","TEXT NOT NULL DEFAULT 'none'");
        }
        if (oldVersion < 4) createHabitTables(db);
        if (oldVersion < 5) addColumnIfMissing(db,"reminder_enabled","INTEGER NOT NULL DEFAULT 0");
        if (oldVersion < 6) addColumnIfMissing(db,"recurrence_generated","INTEGER NOT NULL DEFAULT 0");
        if (oldVersion < 7) addColumnIfMissing(db,"alarm_message","TEXT NOT NULL DEFAULT ''");
        if (oldVersion < 8) addColumnIfMissing(db,"alarm_sound_uri","TEXT NOT NULL DEFAULT ''");
        if (oldVersion < 9) createFocusTable(db);
    }
    private void addColumnIfMissing(SQLiteDatabase db,String column,String definition) {
        boolean exists=false;
        try(Cursor c=db.rawQuery("PRAGMA table_info(tasks)",null)) {
            int index=c.getColumnIndexOrThrow("name");
            while(c.moveToNext()) if(column.equalsIgnoreCase(c.getString(index))){exists=true;break;}
        }
        if(!exists) db.execSQL("ALTER TABLE tasks ADD COLUMN "+column+" "+definition);
    }
    public long insert(Task t){return getWritableDatabase().insert("tasks",null,values(t));}
    public int update(Task t){return getWritableDatabase().update("tasks",values(t),"id=?",new String[]{String.valueOf(t.id)});}
    public int delete(long id){return getWritableDatabase().delete("tasks","id=?",new String[]{String.valueOf(id)});}
    public int setDone(long id,boolean done){
        ContentValues v=new ContentValues();v.put("done",done?1:0);
        return getWritableDatabase().update("tasks",v,"id=?",new String[]{String.valueOf(id)});
    }
    public long completeAndRepeat(long id) {
        SQLiteDatabase database=getWritableDatabase();
        long nextId=-1;
        database.beginTransaction();
        try {
            Task task=get(id);
            if(task==null || task.done) { database.setTransactionSuccessful(); return -1; }
            ContentValues completed=new ContentValues();completed.put("done",1);
            database.update("tasks",completed,"id=?",new String[]{String.valueOf(id)});
            if(task.recurrence!=null && !task.recurrence.equals("none")) {
                boolean generated=false;
                try(Cursor c=database.rawQuery("SELECT recurrence_generated FROM tasks WHERE id=?",new String[]{String.valueOf(id)})) {
                    if(c.moveToFirst()) generated=c.getInt(0)==1;
                }
                if(!generated) {
                    String nextDate=nextDate(task.date,task.recurrence);
                    if(nextDate!=null) {
                        Task next=new Task(-1,task.title,task.description,nextDate,task.time,false,task.category,task.priority,task.recurrence,task.reminderEnabled,task.alarmMessage,task.alarmSoundUri);
                        nextId=database.insert("tasks",null,values(next));
                        ContentValues mark=new ContentValues();mark.put("recurrence_generated",1);
                        database.update("tasks",mark,"id=?",new String[]{String.valueOf(id)});
                    }
                }
            }
            database.setTransactionSuccessful();
        } finally { database.endTransaction(); }
        return nextId;
    }
    private String nextDate(String date,String recurrence) {
        try {
            SimpleDateFormat format=new SimpleDateFormat("yyyy/MM/dd",Locale.US);
            format.setLenient(false);
            Date parsed=format.parse(date.replace('-','/'));
            if(parsed==null)return null;
            Calendar c=Calendar.getInstance();c.setTime(parsed);
            if("daily".equals(recurrence))c.add(Calendar.DAY_OF_YEAR,1);
            else if("weekly".equals(recurrence))c.add(Calendar.WEEK_OF_YEAR,1);
            else if("monthly".equals(recurrence))c.add(Calendar.MONTH,1);
            else return null;
            return format.format(c.getTime());
        } catch(Exception e){return null;}
    }
    public Task get(long id) {
        try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM tasks WHERE id=?",new String[]{String.valueOf(id)})){if(c.moveToFirst())return from(c);}
        return null;
    }
    public ArrayList<Task> all() {
        ArrayList<Task> a=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM tasks ORDER BY done ASC,date ASC,time ASC,priority DESC,id DESC",null)){while(c.moveToNext())a.add(from(c));}
        return a;
    }
    private ContentValues values(Task t) {
        ContentValues v=new ContentValues();v.put("title",t.title);v.put("description",t.description);v.put("date",t.date);v.put("time",t.time);v.put("done",t.done?1:0);v.put("category",t.category);v.put("priority",t.priority);v.put("recurrence",t.recurrence);v.put("reminder_enabled",t.reminderEnabled?1:0);v.put("alarm_message",t.alarmMessage);v.put("alarm_sound_uri",t.alarmSoundUri);return v;
    }
    private Task from(Cursor c) {
        return new Task(c.getLong(c.getColumnIndexOrThrow("id")),c.getString(c.getColumnIndexOrThrow("title")),c.getString(c.getColumnIndexOrThrow("description")),c.getString(c.getColumnIndexOrThrow("date")),c.getString(c.getColumnIndexOrThrow("time")),c.getInt(c.getColumnIndexOrThrow("done"))==1,c.getString(c.getColumnIndexOrThrow("category")),c.getInt(c.getColumnIndexOrThrow("priority")),c.getString(c.getColumnIndexOrThrow("recurrence")),c.getInt(c.getColumnIndexOrThrow("reminder_enabled"))==1,c.getString(c.getColumnIndexOrThrow("alarm_message")),c.getString(c.getColumnIndexOrThrow("alarm_sound_uri")));
    }
    public void addFocusSession(int durationSeconds) {
        ContentValues v=new ContentValues();v.put("duration_seconds",durationSeconds);
        v.put("completed_at",new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(new Date()));
        getWritableDatabase().insert("focus_sessions",null,v);
    }
    public int todayFocusSeconds() {
        String date=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());
        try(Cursor c=getReadableDatabase().rawQuery("SELECT COALESCE(SUM(duration_seconds),0) FROM focus_sessions WHERE completed_at LIKE ?",new String[]{date+"%"})) {
            return c.moveToFirst()?c.getInt(0):0;
        }
    }
    public int[] taskStats() {
        int total=0,done=0;
        try(Cursor c=getReadableDatabase().rawQuery("SELECT COUNT(*),COALESCE(SUM(done),0) FROM tasks",null)) {
            if(c.moveToFirst()){total=c.getInt(0);done=c.getInt(1);}
        }
        return new int[]{total,done};
    }
    public int[] habitStats() {
        int total=0,done=0;
        try(Cursor c=getReadableDatabase().rawQuery("SELECT COUNT(*),(SELECT COUNT(*) FROM habit_logs WHERE log_date=? AND done=1) FROM habits",new String[]{today()})) {
            if(c.moveToFirst()){total=c.getInt(0);done=c.getInt(1);}
        }
        return new int[]{total,done};
    }
    public int focusSecondsForDate(String date) {
        try(Cursor c=getReadableDatabase().rawQuery("SELECT COALESCE(SUM(duration_seconds),0) FROM focus_sessions WHERE completed_at LIKE ?",new String[]{date+"%"})) {
            return c.moveToFirst()?c.getInt(0):0;
        }
    }
    public int[] weeklyFocusSeconds() {
        int[] values=new int[7];Calendar c=Calendar.getInstance();c.add(Calendar.DAY_OF_YEAR,-6);
        for(int i=0;i<7;i++){
            String date=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(c.getTime());
            values[i]=focusSecondsForDate(date);c.add(Calendar.DAY_OF_YEAR,1);
        }
        return values;
    }
    public int[] monthlyTaskStats() {
        String month=new SimpleDateFormat("yyyy/MM",Locale.US).format(new Date());
        int total=0,done=0;
        try(Cursor c=getReadableDatabase().rawQuery("SELECT COUNT(*),COALESCE(SUM(done),0) FROM tasks WHERE replace(date,'-','/') LIKE ?",new String[]{month+"%"})) {
            if(c.moveToFirst()){total=c.getInt(0);done=c.getInt(1);}
        }
        return new int[]{total,done};
    }
    public int monthlyFocusSeconds() {
        try(Cursor c=getReadableDatabase().rawQuery("SELECT COALESCE(SUM(duration_seconds),0) FROM focus_sessions WHERE completed_at >= date('now','-29 days')",null)) {
            return c.moveToFirst()?c.getInt(0):0;
        }
    }
    public int[] weeklyHabitRates() {
        int[] rates=new int[7];
        Calendar day=Calendar.getInstance();day.add(Calendar.DAY_OF_YEAR,-6);
        for(int i=0;i<7;i++) {
            int weekday=day.get(Calendar.DAY_OF_WEEK);
            String date=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(day.getTime());
            int scheduled=0,done=0;
            try(Cursor c=getReadableDatabase().rawQuery("SELECT COUNT(*),(SELECT COUNT(*) FROM habit_logs l JOIN habits h2 ON h2.id=l.habit_id WHERE l.log_date=? AND l.done=1 AND (','||h2.days||',') LIKE ?) FROM habits WHERE (','||days||',') LIKE ?",new String[]{date,"%,"+weekday+",%","%,"+weekday+",%"})) {
                if(c.moveToFirst()){scheduled=c.getInt(0);done=c.getInt(1);}
            }
            rates[i]=scheduled==0?0:done*100/scheduled;
            day.add(Calendar.DAY_OF_YEAR,1);
        }
        return rates;
    }
    private String today(){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
    public long addHabit(String title,String days) {
        ContentValues v=new ContentValues();v.put("title",title);v.put("days",days);v.put("created_at",today());
        return getWritableDatabase().insert("habits",null,v);
    }
    public ArrayList<Habit> allHabits() {
        ArrayList<Habit> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT id,title,days FROM habits ORDER BY id DESC",null)) {
            while(c.moveToNext()) {
                long id=c.getLong(0);String days=c.getString(2);String date=today();
                boolean done=isHabitDone(id,date);
                result.add(new Habit(id,c.getString(1),days,done,habitStreak(id,days)));
            }
        }
        return result;
    }
    public void setHabitDone(long habitId,boolean done) {
        SQLiteDatabase db=getWritableDatabase();String date=today();
        if(done) {
            ContentValues v=new ContentValues();v.put("habit_id",habitId);v.put("log_date",date);v.put("done",1);
            db.insertWithOnConflict("habit_logs",null,v,SQLiteDatabase.CONFLICT_REPLACE);
        } else db.delete("habit_logs","habit_id=? AND log_date=?",new String[]{String.valueOf(habitId),date});
    }
    public void deleteHabit(long id) {
        SQLiteDatabase db=getWritableDatabase();db.delete("habit_logs","habit_id=?",new String[]{String.valueOf(id)});
        db.delete("habits","id=?",new String[]{String.valueOf(id)});
    }
    private boolean isHabitDone(long id,String date) {
        try(Cursor c=getReadableDatabase().rawQuery("SELECT 1 FROM habit_logs WHERE habit_id=? AND log_date=? AND done=1",new String[]{String.valueOf(id),date})){return c.moveToFirst();}
    }
    private boolean scheduledOn(String days,int calendarDay){return days!=null && (","+days+",").contains(","+calendarDay+",");}
    private int habitStreak(long id,String days) {
        Calendar day=Calendar.getInstance();int todayValue=day.get(Calendar.DAY_OF_WEEK);
        if(!scheduledOn(days,todayValue)||!isHabitDone(id,today()))day.add(Calendar.DAY_OF_YEAR,-1);
        int streak=0;
        for(int i=0;i<366;i++) {
            if(scheduledOn(days,day.get(Calendar.DAY_OF_WEEK))) {
                String date=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(day.getTime());
                if(!isHabitDone(id,date))break;streak++;
            }
            day.add(Calendar.DAY_OF_YEAR,-1);
        }
        return streak;
    }
}

