package ir.dailyplanner.app;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Binds task data to the reusable rows in the main task list. */
public class TaskAdapter extends BaseAdapter {
    public interface Listener {
        void onOpen(Task task);
        void onToggle(Task task, boolean done);
    }

    private static final class ViewHolder {
        final TextView title;
        final TextView when;
        final TextView status;
        final CheckBox checkBox;

        ViewHolder(View row) {
            title = row.findViewById(R.id.taskTitle);
            when = row.findViewById(R.id.taskWhen);
            status = row.findViewById(R.id.taskStatus);
            checkBox = row.findViewById(R.id.taskCheck);
        }
    }

    private final ArrayList<Task> items = new ArrayList<>();
    private final Listener listener;
    private final LayoutInflater inflater;
    private boolean dark;

    public TaskAdapter(Context context, Listener listener) {
        this.listener = listener;
        this.inflater = LayoutInflater.from(context);
        this.dark = ThemeUtils.dark(context);
    }

    public void setItems(List<Task> tasks) {
        items.clear();
        if (tasks != null) {
            items.addAll(tasks);
        }
        notifyDataSetChanged();
    }

    public void refreshTheme() {
        dark = ThemeUtils.dark(inflater.getContext());
        notifyDataSetChanged();
    }

    public void open(int position) {
        if (listener != null && position >= 0 && position < items.size()) {
            listener.onOpen(items.get(position));
        }
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Task getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).id;
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    @Override
    public View getView(int position, View recycledView, ViewGroup parent) {
        View row = recycledView;
        ViewHolder holder;

        if (row == null) {
            row = inflater.inflate(R.layout.item_task, parent, false);
            holder = new ViewHolder(row);
            row.setTag(holder);
        } else {
            holder = (ViewHolder) row.getTag();
        }

        bindTask(row, holder, getItem(position));
        return row;
    }

    private void bindTask(View row, ViewHolder holder, Task task) {
        Context context = row.getContext();
        holder.title.setText(task.title);
        holder.when.setText(
                JalaliDate.display(task.date) + "  •  " + task.time + "  •  " + task.category);

        String priority = priorityLabel(task.priority);
        String recurrence = recurrenceLabel(task.recurrence);
        holder.status.setText(task.done ? "انجام‌شده" : "اولویت " + priority + recurrence);

        int normalTitleColor = dark ? 0xFFF0F1F6 : 0xFF252B45;
        int mutedColor = dark ? 0xFFB5B9C8 : 0xFF7D8499;
        int statusColor = task.priority >= 3
                ? 0xFFE07848
                : (dark ? 0xFF66D6C7 : 0xFF008F80);

        holder.title.setTextColor(normalTitleColor);
        holder.when.setTextColor(mutedColor);
        holder.status.setTextColor(statusColor);
        holder.title.setPaintFlags(task.done
                ? holder.title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                : holder.title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);

        row.setBackground(ThemeUtils.cardBackground(context));
        row.setElevation(2f * context.getResources().getDisplayMetrics().density);

        // Clear the recycled listener before setting checked state to avoid false callbacks.
        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setChecked(task.done);
        holder.checkBox.setOnCheckedChangeListener((button, checked) -> {
            if (listener != null) {
                listener.onToggle(task, checked);
            }
        });
        row.setOnClickListener(view -> openTask(task));
    }

    private void openTask(Task task) {
        if (listener != null) {
            listener.onOpen(task);
        }
    }

    private String priorityLabel(int priority) {
        switch (priority) {
            case 4:
                return "فوری";
            case 3:
                return "زیاد";
            case 2:
                return "متوسط";
            default:
                return "کم";
        }
    }

    private String recurrenceLabel(String recurrence) {
        if ("daily".equals(recurrence)) {
            return " • روزانه";
        }
        if ("weekly".equals(recurrence)) {
            return " • هفتگی";
        }
        if ("monthly".equals(recurrence)) {
            return " • ماهانه";
        }
        return "";
    }
}
