package cn.qingcheng.cleaner.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.view.View;

import java.util.Locale;

final class StorageRingView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progress = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint value = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint caption = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc = new RectF();
    private float fraction;

    StorageRingView(Context context) {
        super(context);
        float stroke = Ui.dp(context, 8);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(stroke);
        track.setStrokeCap(Paint.Cap.ROUND);
        track.setColor(0x26FFFFFF);
        progress.setStyle(Paint.Style.STROKE);
        progress.setStrokeWidth(stroke);
        progress.setStrokeCap(Paint.Cap.ROUND);
        value.setColor(Ui.WHITE);
        value.setTextAlign(Paint.Align.CENTER);
        value.setTypeface(android.graphics.Typeface.create("sans", android.graphics.Typeface.BOLD));
        value.setTextSize(25 * getResources().getDisplayMetrics().scaledDensity);
        caption.setColor(Ui.MINT);
        caption.setTextAlign(Paint.Align.CENTER);
        caption.setTextSize(10 * getResources().getDisplayMetrics().scaledDensity);
    }

    void setFraction(float fraction) {
        this.fraction = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        progress.setShader(new SweepGradient(width / 2f, height / 2f,
                new int[]{0xFFE9F8CE, 0xFF9CDCB7, 0xFF6FC6A3},
                new float[]{0f, 0.62f, 1f}));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float inset = Ui.dp(getContext(), 10);
        arc.set(inset, inset, getWidth() - inset, getHeight() - inset);
        canvas.drawArc(arc, -90, 360, false, track);
        if (fraction > 0.001f) {
            // SweepGradient starts at 3 o'clock; rotate the canvas so the arc starts on top.
            canvas.save();
            canvas.rotate(-90, getWidth() / 2f, getHeight() / 2f);
            canvas.drawArc(arc, 0, 360 * fraction, false, progress);
            canvas.restore();
        }
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        canvas.drawText(String.format(Locale.CHINA, "%.0f%%", fraction * 100),
                centerX, centerY + Ui.dp(getContext(), 4), value);
        canvas.drawText("已用", centerX, centerY + Ui.dp(getContext(), 21), caption);
    }
}
