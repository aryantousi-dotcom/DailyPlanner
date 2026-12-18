package ir.dailyplanner.app;

/** Represents a habit and its current completion/streak summary. */
public class Habit {
    public long id;
    public String title;
    public String days;
    public boolean doneToday;
    public int streak;

    public Habit(long id, String title, String days, boolean doneToday, int streak) {
        this.id = id;
        this.title = title;
        this.days = days;
        this.doneToday = doneToday;
        this.streak = streak;
    }
}
