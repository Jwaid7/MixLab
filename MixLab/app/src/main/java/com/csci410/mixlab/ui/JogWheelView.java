package com.csci410.mixlab.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.csci410.mixlab.R;

/** DJ jog wheel drawn with Canvas. Spins while its deck is playing. */
public class JogWheelView extends View {

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;

    private int accent;
    private String label = "";
    private float angle;
    private ValueAnimator spinner;

    public JogWheelView(Context context) { this(context, null); }

    public JogWheelView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        accent = ContextCompat.getColor(context, R.color.deck_a);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(5 * density);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(ContextCompat.getColor(context, R.color.surface_variant));
        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        tickPaint.setStrokeWidth(2.5f * density);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(28 * density);
        labelPaint.setFakeBoldText(true);
    }

    public void setAccent(int color) {
        accent = color;
        invalidate();
    }

    public void setLabel(String text) {
        label = text;
        invalidate();
    }

    public void setSpinning(boolean spinning) {
        if (spinning) {
            if (spinner != null && spinner.isRunning()) return;
            spinner = ValueAnimator.ofFloat(0f, 360f);
            spinner.setDuration(1800);
            spinner.setRepeatCount(ValueAnimator.INFINITE);
            spinner.setInterpolator(new LinearInterpolator());
            spinner.addUpdateListener(a -> {
                angle = (float) a.getAnimatedValue();
                invalidate();
            });
            spinner.start();
        } else if (spinner != null) {
            spinner.cancel();
            spinner = null;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float outer = Math.min(cx, cy) - ringPaint.getStrokeWidth();

        // platter + coloured rim
        canvas.drawCircle(cx, cy, outer, fillPaint);
        ringPaint.setColor(accent);
        canvas.drawCircle(cx, cy, outer, ringPaint);

        // rotating part: grooves + position marker
        canvas.save();
        canvas.rotate(angle, cx, cy);
        tickPaint.setColor(ContextCompat.getColor(getContext(), R.color.divider));
        for (int i = 0; i < 24; i++) {
            canvas.drawLine(cx, cy - outer * 0.90f, cx, cy - outer * 0.80f, tickPaint);
            canvas.rotate(15, cx, cy);
        }
        tickPaint.setColor(accent);
        canvas.drawLine(cx, cy - outer * 0.78f, cx, cy - outer * 0.45f, tickPaint);
        canvas.restore();

        // centre label (stays upright)
        fillPaint.setColor(ContextCompat.getColor(getContext(), R.color.bg));
        canvas.drawCircle(cx, cy, outer * 0.38f, fillPaint);
        fillPaint.setColor(ContextCompat.getColor(getContext(), R.color.surface_variant));
        labelPaint.setColor(accent);
        float textY = cy - (labelPaint.descent() + labelPaint.ascent()) / 2f;
        canvas.drawText(label, cx, textY, labelPaint);
    }

    @Override
    protected void onDetachedFromWindow() {
        setSpinning(false);
        super.onDetachedFromWindow();
    }
}
