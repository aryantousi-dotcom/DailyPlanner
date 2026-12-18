package ir.dailyplanner.app;

/**
 * Mutable task model shared by the database layer and existing UI components.
 *
 * <p>Fields remain public for compatibility with the current Java/XML application.
 * New code should prefer constructing and updating tasks through the constructor
 * and database operations rather than adding more direct field mutations.</p>
 */
public class Task {
    public long id;
    public String title;
    public String description;
    public String date;
    public String time;
    public String category;
    public String recurrence;
    public String alarmMessage;
    public String alarmSoundUri;
    public boolean done;
    public boolean reminderEnabled;
    public int priority;

    public Task(long id, String title, String description, String date,
                String time, boolean done) {
        this(id, title, description, date, time, done,
                "عمومی", 1, "none", false, "", "");
    }

    public Task(long id, String title, String description, String date,
                String time, boolean done, String category, int priority,
                String recurrence) {
        this(id, title, description, date, time, done,
                category, priority, recurrence, false, "", "");
    }

    public Task(long id, String title, String description, String date,
                String time, boolean done, String category, int priority,
                String recurrence, boolean reminderEnabled) {
        this(id, title, description, date, time, done,
                category, priority, recurrence, reminderEnabled, "", "");
    }

    public Task(long id, String title, String description, String date,
                String time, boolean done, String category, int priority,
                String recurrence, boolean reminderEnabled, String alarmMessage) {
        this(id, title, description, date, time, done,
                category, priority, recurrence, reminderEnabled, alarmMessage, "");
    }

    public Task(long id, String title, String description, String date,
                String time, boolean done, String category, int priority,
                String recurrence, boolean reminderEnabled,
                String alarmMessage, String alarmSoundUri) {
        this.id = id;
        this.title = title == null ? "" : title;
        this.description = description == null ? "" : description;
        this.date = date == null ? "" : date;
        this.time = time == null ? "" : time;
        this.done = done;
        this.category = category == null ? "عمومی" : category;
        this.priority = priority;
        this.recurrence = recurrence == null ? "none" : recurrence;
        this.reminderEnabled = reminderEnabled;
        this.alarmMessage = alarmMessage == null ? "" : alarmMessage;
        this.alarmSoundUri = alarmSoundUri == null ? "" : alarmSoundUri;
    }
}
