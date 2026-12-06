package com.csci410.mixlab.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.csci410.mixlab.R;

import java.util.Random;

/**
 * Custom View that draws an audio waveform as rounded bars.
 * - single colour (deck cards) or two colours split at a point (result screen: A then B)
 * - optional play-head: bars after the play-head are dimmed
 * Member B feeds it real amplitudes (0..1) through setAmplitudes().
 */
public class WaveformView extends View {

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float barWidthPx;
    private final float gapPx;
    private final float minBarPx;

    private float[] amplitudes = new float[0];
    private int colorA;
    private int colorB;
    private float split = -1f;     // 0..1, -1 = no second colour
    private float progress = -1f;  // 0..1, -1 = no play-head

    public WaveformView(Context context) { this(context, null); }

    public WaveformView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float d = context.getResources().getDisplayMetrics().density;
        barWidthPx = 3 * d;
        gapPx = 2.5f * d;
        minBarPx = 3 * d;

        colorA = ContextCompat.getColor(context, R.color.deck_a);
        colorB = ContextCompat.getColor(context, R.color.deck_b);
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.WaveformView);
            colorA = a.getColor(R.styleable.WaveformView_waveColor, colorA);
            colorB = a.getColor(R.styleable.WaveformView_waveColorB, colorB);
            a.recycle();
        }
        barPaint.setStrokeCap(Paint.Cap.ROUND);
        barPaint.setStrokeWidth(barWidthPx);
    }

    public void setAmplitudes(@Nullable float[] values) {
        amplitudes = values == null ? new float[0] : values;
        invalidate();
    }

    public void setColors(int primary, int secondary) {
        colorA = primary;
        colorB = secondary;
        invalidate();
    }

    /** Where the colour changes from A to B (0..1). Use -1 for a single-colour waveform. */
    public void setSplit(float fraction) {
        split = fraction;
        invalidate();
    }

    /** Play-head position (0..1). Use -1 to hide. */
    public void setProgress(float fraction) {
        progress = fraction;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        float cy = h / 2f;
        float step = barWidthPx + gapPx;
        int bars = Math.max(1, (int) (w / step));

        if (amplitudes.length == 0) {          // empty state: flat dotted line
            barPaint.setColor(colorA);
            barPaint.setAlpha(70);
            for (int i = 0; i < bars; i++) {
                float x = i * step + barWidthPx / 2f;
                canvas.drawLine(x, cy - minBarPx / 2f, x, cy + minBarPx / 2f, barPaint);
            }
            return;
        }

        for (int i = 0; i < bars; i++) {
            float pos = i / (float) bars;
            float amp = amplitudes[Math.min(amplitudes.length - 1, (int) (pos * amplitudes.length))];
            float half = Math.max(minBarPx, amp * h * 0.9f) / 2f;
            float x = i * step + barWidthPx / 2f;

            barPaint.setColor(split >= 0 && pos >= split ? colorB : colorA);
            barPaint.setAlpha(progress >= 0 && pos > progress ? 90 : 255);
            canvas.drawLine(x, cy - half, x, cy + half, barPaint);
        }
    }

    /** Smooth pseudo-random amplitudes so the UI looks realistic before real audio data exists. */
    public static float[] demoAmplitudes(long seed, int count) {
        Random rnd = new Random(seed);
        float[] out = new float[count];
        double phase = rnd.nextDouble() * 6;
        for (int i = 0; i < count; i++) {
            double env = 0.35 + 0.35 * Math.abs(Math.sin(i * 0.17 + phase));
            out[i] = (float) Math.min(1.0, env + rnd.nextDouble() * 0.3);
        }
        return out;
    }
}
