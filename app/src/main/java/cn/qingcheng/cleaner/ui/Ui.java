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
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

final class Ui {
    static final int PAPER = Color.rgb(246, 247, 243);
    static final int WHITE = Color.rgb(255, 255, 255);
    static final int FOREST = Color.rgb(23, 69, 58);
    static final int FOREST_DEEP = Color.rgb(14, 46, 39);
    static final int FOREST_SOFT = Color.rgb(45, 104, 86);
    static final int TEXT = Color.rgb(26, 36, 32);
    static final int MUTED = Color.rgb(122, 134, 127);
    static final int FAINT = Color.rgb(156, 166, 160);
    static final int MINT = Color.rgb(186, 224, 201);
    static final int LIME = Color.rgb(226, 245, 200);
    static final int PALE_MINT = Color.rgb(233, 242, 234);
    static final int LINE = Color.rgb(232, 236, 230);
    static final int AMBER = Color.rgb(171, 113, 33);
    static final int PALE_AMBER = Color.rgb(250, 241, 224);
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
        view.setLineSpacing(dp(context, 2), 1.05f);
        view.setTypeface(Typeface.create("sans", bold ? Typeface.BOLD : Typeface.NORMAL));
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
        button.setBackground(round(context, primary ? FOREST : PALE_MINT, 16));
        button.setStateListAnimator(null);
        return button;
    }

    static TextView pill(Context context, String label, int background, int foreground) {
        TextView pill = text(context, label, 11, foreground, true);
        pill.setGravity(Gravity.CENTER);
        pill.setBackground(round(context, background, 20));
        pill.setPadding(dp(context, 9), dp(context, 4), dp(context, 9), dp(context, 4));
        return pill;
    }

    static LinearLayout card(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(context, 16), dp(context, 16), dp(context, 16), dp(context, 16));
        card.setBackground(round(context, WHITE, 22));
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

    static GradientDrawable gradient(Context context, int start, int end, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{start, end});
        drawable.setGradientType(GradientDrawable.LINEAR_GRADIENT);
        drawable.setCornerRadius(dp(context, radiusDp));
        return drawable;
    }

    /** Soft round corner badge that holds a category icon. */
    static FrameLayout iconBox(Context context, int drawableId, int tint, int background, int sizePx) {
        FrameLayout box = new FrameLayout(context);
        box.setBackground(round(context, background, 15));
        ImageView icon = new ImageView(context);
        icon.setImageResource(drawableId);
        icon.setColorFilter(tint);
        icon.setContentDescription(null);
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(
                Math.round(sizePx * 0.58f), Math.round(sizePx * 0.58f));
        iconParams.gravity = Gravity.CENTER;
        box.addView(icon, iconParams);
        return box;
    }

    static void elevate(View view, float dp) {
        view.setElevation(dp(view.getContext(), dp));
        view.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        view.setClipToOutline(false);
    }

    static LinearLayout.LayoutParams margins(int width, int height, int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.setMargins(left, top, right, bottom);
        return params;
    }

    static View divider(Context context) {
        return divider(context, 0);
    }

    static View divider(Context context, int insetLeft) {
        View divider = new View(context);
        divider.setBackgroundColor(LINE);
        divider.setLayoutParams(margins(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(context, 1), insetLeft, 0, 0, 0));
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
        return new ColorStateList(states, new int[]{FOREST, Color.rgb(190, 200, 194)});
    }
}
