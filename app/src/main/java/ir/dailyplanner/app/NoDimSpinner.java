package ir.dailyplanner.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.ColorDrawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.ListAdapter;
import android.widget.PopupWindow;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;

/**
 * Spinner with a lightweight anchored popup. The platform dropdown can leave
 * the activity visually dimmed on some Android builds after dismissal.
 * This popup deliberately does not apply any dim-behind window effect.
 */
public class NoDimSpinner extends Spinner {
    private PopupWindow popupWindow;

    public NoDimSpinner(Context context) {
        super(context, Spinner.MODE_DROPDOWN);
        initArrow();
    }

    public NoDimSpinner(Context context, AttributeSet attrs) {
        super(context, attrs);
        initArrow();
    }

    public NoDimSpinner(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initArrow();
    }

    public NoDimSpinner(Context context, int mode) {
        super(context, mode);
        initArrow();
    }

    private void initArrow() {
        setWillNotDraw(false);
        setPadding(dp(30), getPaddingTop(), getPaddingRight(), getPaddingBottom());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(ThemeUtils.dark(getContext()) ? Color.rgb(210, 216, 232) : Color.rgb(91, 101, 130));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        float x = dp(17), y = getHeight() / 2f;
        Path arrow = new Path();
        arrow.moveTo(x - dp(5), y - dp(2));
        arrow.lineTo(x, y + dp(3));
        arrow.lineTo(x + dp(5), y - dp(2));
        canvas.drawPath(arrow, paint);
    }

    @Override
    public boolean performClick() {
        SpinnerAdapter spinnerAdapter = getAdapter();
        if (spinnerAdapter == null || spinnerAdapter.getCount() == 0) {
            return true;
        }

        if (popupWindow != null && popupWindow.isShowing()) {
            popupWindow.dismiss();
            return true;
        }

        final int background = ThemeUtils.dark(getContext())
                ? Color.rgb(37, 42, 57) : Color.WHITE;

        ListView list = new ListView(getContext());
        list.setAdapter(new DropDownAdapter(spinnerAdapter));
        list.setBackgroundColor(background);
        list.setDivider(new ColorDrawable(ThemeUtils.dark(getContext())
                ? Color.rgb(57, 63, 80) : Color.rgb(225, 228, 238)));
        list.setDividerHeight(dp(1));
        list.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        list.setSelection(getSelectedItemPosition());
        list.setPadding(0, dp(4), 0, dp(4));

        int width = Math.max(getWidth(), dp(220));
        int height = dp( Math.min(320, Math.max(72, spinnerAdapter.getCount() * 52)) );

        PopupWindow popup = new PopupWindow(list, width, height, true);
        popup.setBackgroundDrawable(new ColorDrawable(background));
        popup.setOutsideTouchable(true);
        popup.setFocusable(true);
        popup.setTouchable(true);
        popup.setElevation(dp(8));
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setOnDismissListener(() -> {
            if (popupWindow == popup) popupWindow = null;
        });

        list.setOnItemClickListener((parent, view, position, itemId) -> {
            setSelection(position);
            popup.dismiss();
        });

        popupWindow = popup;
        popup.showAsDropDown(this);
        return true;
    }

    @Override
    protected void onDetachedFromWindow() {
        if (popupWindow != null) {
            popupWindow.dismiss();
            popupWindow = null;
        }
        super.onDetachedFromWindow();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static final class DropDownAdapter extends BaseAdapter {
        private final SpinnerAdapter delegate;

        DropDownAdapter(SpinnerAdapter delegate) {
            this.delegate = delegate;
        }

        @Override public int getCount() { return delegate.getCount(); }
        @Override public Object getItem(int position) { return delegate.getItem(position); }
        @Override public long getItemId(int position) { return delegate.getItemId(position); }
        @Override public boolean hasStableIds() { return delegate.hasStableIds(); }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            return delegate.getDropDownView(position, convertView, parent);
        }

        @Override
        public boolean isEnabled(int position) {
            return !(delegate instanceof ListAdapter) || ((ListAdapter) delegate).isEnabled(position);
        }
    }
}
