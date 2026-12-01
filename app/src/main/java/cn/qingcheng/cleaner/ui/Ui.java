package cn.qingcheng.cleaner.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

final class Ui {
    static final int PAPER = Color.rgb(245, 247, 242);
    static final int WHITE = Color.rgb(255, 255, 255);
    static final int FOREST = Color.rgb(23, 63, 53);
    static final int TEXT = Color.rgb(29, 42, 37);
    static final int MUTED = Color.rgb(111, 125, 118);
    static final int MINT = Color.rgb(205, 232, 213);
    static final int PALE_MINT = Color.rgb(232, 242, 232);
    static final int LINE = Color.rgb(229, 234, 227);
    static final int AMBER = Color.rgb(183, 125, 36);
    static final int DANGER = Color.rgb(172, 62, 52);

    private Ui() {
    }

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context context, String value, float size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setLineSpacing(0, 1.12f);
        if (bold) {
            view.setTypeface(Typeface.create("sans", Typeface.BOLD));
        }
        return view;
    }

    static Button button(Context context, String label, boolean primary) {
        Button button = new Button(context);
        button.setText(label);
        button.setTextSize(15);
        button.setTypeface(Typeface.create("sans", Typeface.BOLD));
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(context, 50));
        button.setMinimumHeight(dp(context, 50));
        button.setPadding(dp(context, 18), 0, dp(context, 18), 0);
        button.setTextColor(primary ? WHITE : FOREST);
        button.setBackground(round(context, primary ? FOREST : PALE_MINT, 15));
        button.setStateListAnimator(null);
        return button;
    }

    static LinearLayout card(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(context, 18), dp(context, 18), dp(context, 18), dp(context, 18));
        card.setBackground(round(context, WHITE, 20));
        return card;
    }

    static GradientDrawable round(Context context, int color, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(context, radiusDp));
        return drawable;
    }

    static GradientDrawable outlined(Context context, int fill, int stroke, float radiusDp) {
        GradientDrawable drawable = round(context, fill, radiusDp);
        drawable.setStroke(dp(context, 1), stroke);
        return drawable;
    }

    static LinearLayout.LayoutParams margins(int width, int height, int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.setMargins(left, top, right, bottom);
        return params;
    }

    static View divider(Context context) {
        View divider = new View(context);
        divider.setBackgroundColor(LINE);
        divider.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 1)));
        return divider;
    }

    static Space space(Context context, int heightDp) {
        Space space = new Space(context);
        space.setLayoutParams(new LinearLayout.LayoutParams(1, dp(context, heightDp)));
        return space;
    }

    static void setEnabled(View view, boolean enabled) {
        view.setEnabled(enabled);
        view.setAlpha(enabled ? 1f : 0.45f);
    }

    static void setupWindow(Activity activity, View root) {
        Window window = activity.getWindow();
        window.setStatusBarColor(PAPER);
        window.setNavigationBarColor(PAPER);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        if (Build.VERSION.SDK_INT >= 27) {
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
        final int horizontal = root.getPaddingLeft();
        final int top = root.getPaddingTop();
        final int bottom = root.getPaddingBottom();
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(horizontal, top + insets.getSystemWindowInsetTop(),
                    horizontal, bottom + insets.getSystemWindowInsetBottom());
            return insets;
        });
    }

    static ColorStateList checkboxTint() {
        int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
        return new ColorStateList(states, new int[]{FOREST, MUTED});
    }
}
