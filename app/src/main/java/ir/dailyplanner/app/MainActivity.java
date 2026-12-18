package ir.dailyplanner.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends BaseActivity {
    private DatabaseHelper db;
    private TaskAdapter adapter;
    private TextView empty, summary;
    private EditText searchInput;
    private Spinner filterSpinner;
    private final ArrayList<Task> allTasks = new ArrayList<>();
    private static final String[] FILTERS = {"همه فعالیت‌ها", "انجام‌نشده", "انجام‌شده", "اولویت زیاد و فوری"};

    @Override protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.activity_main);
        View themedRoot=findViewById(R.id.mainRoot);
        ThemeUtils.apply(this,themedRoot);
        applyPendingRestore();
        db = new DatabaseHelper(this);
        // Clear stale overdue alarms on launch; only future reminders should ring.
        for (Task task : db.all()) ReminderScheduler.schedule(this, task);
        ListView list = findViewById(R.id.taskList);
        empty = findViewById(R.id.emptyText);
        summary = findViewById(R.id.summaryText);
        searchInput = findViewById(R.id.searchInput);
        filterSpinner = findViewById(R.id.filterSpinner);
        ArrayAdapter<String> filtersAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, FILTERS);
        filtersAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        filterSpinner.setAdapter(filtersAdapter);

        adapter = new TaskAdapter(this, new TaskAdapter.Listener() {
            @Override public void onOpen(Task task) {
                Intent intent = new Intent(MainActivity.this, TaskDetailActivity.class);
                intent.putExtra("id", task.id); startActivity(intent);
            }
            @Override public void onToggle(Task task, boolean done) {
                if(done) {
                    long nextId=db.completeAndRepeat(task.id);
                    ReminderScheduler.cancel(MainActivity.this,task.id);
                    if(nextId>0) ReminderScheduler.schedule(MainActivity.this,db.get(nextId));
                } else db.setDone(task.id,false);
                load();
            }
        });
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, rowId) -> adapter.open(position));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int st,int count,int after) {}
            @Override public void onTextChanged(CharSequence s,int st,int before,int count) { applyFilters(); }
            @Override public void afterTextChanged(Editable e) {}
        });
        filterSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long row) { applyFilters(); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) {}
        });
        findViewById(R.id.addButton).setOnClickListener(v -> startActivity(new Intent(this, TaskFormActivity.class)));
        findViewById(R.id.navHome).setOnClickListener(v -> { });
        findViewById(R.id.navSettings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.navCalendar).setOnClickListener(v -> startActivity(new Intent(this, CalendarActivity.class)));
        findViewById(R.id.navHabits).setOnClickListener(v -> startActivity(new Intent(this, HabitActivity.class)));
        findViewById(R.id.navTimer).setOnClickListener(v -> startActivity(new Intent(this, FocusActivity.class)));
    }
    private void applyPendingRestore() {
        android.content.SharedPreferences prefs=getSharedPreferences("settings",0);
        if(!prefs.getBoolean("restore_pending",false))return;
        java.io.File staged=new java.io.File(getFilesDir(),"restore_pending.db");
        if(!staged.exists())return;
        try {
            java.io.File dbFile=getDatabasePath("daily_planner.db");
            java.io.File parent=dbFile.getParentFile();if(parent!=null&&!parent.exists())parent.mkdirs();
            for(String suffix:new String[]{"-wal","-shm"})new java.io.File(dbFile.getPath()+suffix).delete();
            try(java.io.InputStream in=new java.io.FileInputStream(staged);java.io.OutputStream out=new java.io.FileOutputStream(dbFile)){
                byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))>0)out.write(buffer,0,n);out.flush();
            }
            staged.delete();prefs.edit().remove("restore_pending").apply();
            android.widget.Toast.makeText(this,"اطلاعات پشتیبان با موفقیت بازیابی شد.",android.widget.Toast.LENGTH_LONG).show();
        }catch(Exception e){android.widget.Toast.makeText(this,"بازیابی اطلاعات انجام نشد: "+e.getMessage(),android.widget.Toast.LENGTH_LONG).show();}
    }

    @Override protected void onResume() {
        super.onResume();
        if (adapter != null) adapter.refreshTheme();
        if (db != null) load();
    }
    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && adapter != null) adapter.refreshTheme();
    }

    @Override
    protected void onDestroy() {
        if (db != null) {
            db.close();
            db = null;
        }
        super.onDestroy();
    }

    private void load() {
        allTasks.clear();
        allTasks.addAll(db.all());
        int done = 0;
        for (Task t : allTasks) if (t.done) done++;
        summary.setText(allTasks.size() + " فعالیت  •  " + done + " انجام‌شده");
        applyFilters();
    }
    private void applyFilters() {
        if (adapter == null) return;
        String query = searchInput.getText().toString().trim().toLowerCase(Locale.forLanguageTag("fa"));
        int filter = filterSpinner.getSelectedItemPosition();
        ArrayList<Task> visible = new ArrayList<>();
        for (Task t : allTasks) {
            boolean matchesText = t.title.toLowerCase(Locale.forLanguageTag("fa")).contains(query)
                    || t.description.toLowerCase(Locale.forLanguageTag("fa")).contains(query)
                    || t.category.toLowerCase(Locale.forLanguageTag("fa")).contains(query);
            boolean matchesFilter = filter == 0 || (filter == 1 && !t.done)
                    || (filter == 2 && t.done) || (filter == 3 && t.priority >= 3);
            if (matchesText && matchesFilter) visible.add(t);
        }
        adapter.setItems(visible);
        empty.setText(visible.isEmpty() ? (allTasks.isEmpty()
                ? "هنوز فعالیتی ثبت نکرده‌ای.\nبا دکمه زیر اولین کار خودت را اضافه کن."
                : "فعالیتی با این جست‌وجو یا فیلتر پیدا نشد.") : "");
        empty.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
