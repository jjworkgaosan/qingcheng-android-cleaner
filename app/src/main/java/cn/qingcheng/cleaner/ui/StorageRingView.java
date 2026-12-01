package cn.qingcheng.cleaner.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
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
        float stroke = Ui.dp(context, 9);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(stroke);
        track.setStrokeCap(Paint.Cap.ROUND);
        track.setColor(0x33FFFFFF);
        progress.setStyle(Paint.Style.STROKE);
        progress.setStrokeWidth(stroke);
        progress.setStrokeCap(Paint.Cap.ROUND);
        progress.setColor(Ui.MINT);
        value.setColor(Ui.WHITE);
        value.setTextAlign(Paint.Align.CENTER);
        value.setTypeface(android.graphics.Typeface.create("sans", android.graphics.Typeface.BOLD));
        value.setTextSize(24 * getResources().getDisplayMetrics().scaledDensity);
        caption.setColor(Ui.MINT);
        caption.setTextAlign(Paint.Align.CENTER);
        caption.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity);
    }

    void setFraction(float fraction) {
        this.fraction = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float inset = Ui.dp(getContext(), 12);
        arc.set(inset, inset, getWidth() - inset, getHeight() - inset);
        canvas.drawArc(arc, -90, 360, false, track);
        canvas.drawArc(arc, -90, 360 * fraction, false, progress);
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        canvas.drawText(String.format(Locale.CHINA, "%.0f%%", fraction * 100),
                centerX, centerY + Ui.dp(getContext(), 2), value);
        canvas.drawText("已使用", centerX, centerY + Ui.dp(getContext(), 22), caption);
    }
}
