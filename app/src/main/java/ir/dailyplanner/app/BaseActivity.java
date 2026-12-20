package ir.dailyplanner.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

/** Shared theme handling, safe system-bar insets and Telegram-style left-edge back gesture. */
public class BaseActivity extends Activity {
    private static final float EDGE_SIZE_DP = 32f;
    private static final float BACK_SWIPE_DISTANCE_DP = 105f;
    private static final float BACK_SWIPE_MAX_VERTICAL_DP = 90f;

    private float downX;
    private float downY;
    private boolean edgeGesture;
    private int edgeSize;
    private Object systemBackCallback;
    private View insetRoot;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        edgeSize = dp(EDGE_SIZE_DP);

        // A themed window background prevents the default black frame during Activity changes.
        getWindow().setBackgroundDrawable(ThemeUtils.backgroundDrawable(this));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            systemBackCallback = Api33Back.register(this);
        }
    }

    @Override
    protected void onDestroy() {
        if (systemBackCallback != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Api33Back.unregister(this, systemBackCallback);
            systemBackCallback = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        installSafeSystemInsets();
        applyThemeToContent();
    }

    /**
     * Android 15 enforces edge-to-edge for apps targeting API 35+.
     * Add the real system-bar insets to the root's existing padding so bottom
     * navigation never sits underneath the phone's gesture/button navigation area.
     */
    private void installSafeSystemInsets() {
        if (Build.VERSION.SDK_INT < 35) return;

        View content = findViewById(android.R.id.content);
        if (!(content instanceof ViewGroup) || ((ViewGroup) content).getChildCount() == 0) return;
        View root = ((ViewGroup) content).getChildAt(0);
        if (root == insetRoot) return;
        insetRoot = root;

        int[] basePadding = new int[] {
                root.getPaddingLeft(), root.getPaddingTop(),
                root.getPaddingRight(), root.getPaddingBottom()
        };
        Api35Insets.install(root, basePadding);
    }

    /** Applies the selected theme to the activity's actual content root. */
    private void applyThemeToContent() {
        View content = findViewById(android.R.id.content);
        if (content == null) return;

        View root = content;
        if (content instanceof ViewGroup && ((ViewGroup) content).getChildCount() > 0) {
            root = ((ViewGroup) content).getChildAt(0);
        }
        ThemeUtils.apply(this, root);
    }

    /** API-isolated access keeps older Android releases free of newer API references. */
    private static final class Api33Back {
        static Object register(Activity activity) {
            OnBackInvokedCallback callback = activity::finish;
            activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
            return callback;
        }

        static void unregister(Activity activity, Object callback) {
            activity.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                    (OnBackInvokedCallback) callback);
        }
    }

    /** API 35 inset calls are isolated from the minimum supported Android versions. */
    private static final class Api35Insets {
        static void install(View root, int[] base) {
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(
                        base[0] + bars.left,
                        base[1] + bars.top,
                        base[2] + bars.right,
                        base[3] + bars.bottom);
                return insets;
            });
            root.requestApplyInsets();
        }
    }

    private int dp(float value) {
        return (int) (getResources().getDisplayMetrics().density * value + 0.5f);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        final float density = getResources().getDisplayMetrics().density;
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                // Telegram-style: start at the left edge and swipe inward to the right.
                edgeGesture = downX <= edgeSize;
                break;

            case MotionEvent.ACTION_UP:
                if (edgeGesture) {
                    float deltaX = event.getX() - downX;
                    float deltaY = event.getY() - downY;
                    edgeGesture = false;

                    boolean swipedInward = deltaX > BACK_SWIPE_DISTANCE_DP * density;
                    boolean mostlyHorizontal =
                            Math.abs(deltaY) < BACK_SWIPE_MAX_VERTICAL_DP * density;
                    if (swipedInward && mostlyHorizontal) {
                        finish();
                        return true;
                    }
                }
                break;

            case MotionEvent.ACTION_CANCEL:
                edgeGesture = false;
                break;

            default:
                break;
        }

        return super.dispatchTouchEvent(event);
    }
}
