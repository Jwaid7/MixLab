package com.csci410.mixlab.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.csci410.mixlab.R;
import com.google.android.material.slider.Slider;

import java.util.Locale;

/**
 * Mixer console control: label + live value + slider (tempo, bass, reverb, echo).
 * Configured entirely from XML (paramLabel, paramMin, paramMax, paramStep, paramUnit...).
 */
public class ParamSliderView extends LinearLayout {

    public interface OnValueChangeListener {
        void onValueChanged(ParamSliderView view, float value, boolean fromUser);
    }

    private final TextView txtLabel;
    private final TextView txtValue;
    private final Slider slider;

    private float min = 0f;
    private float step = 1f;
    private String unit = "";
    private boolean signed;
    private OnValueChangeListener listener;

    public ParamSliderView(Context context) { this(context, null); }

    public ParamSliderView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        LayoutInflater.from(context).inflate(R.layout.view_param_slider, this, true);
        txtLabel = findViewById(R.id.txtParamLabel);
        txtValue = findViewById(R.id.txtParamValue);
        slider = findViewById(R.id.sliderParam);

        float max = 100f;
        float value = 0f;
        String label = "";
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.ParamSliderView);
            label = orEmpty(a.getString(R.styleable.ParamSliderView_paramLabel));
            min = a.getFloat(R.styleable.ParamSliderView_paramMin, 0f);
            max = a.getFloat(R.styleable.ParamSliderView_paramMax, 100f);
            step = a.getFloat(R.styleable.ParamSliderView_paramStep, 1f);
            value = a.getFloat(R.styleable.ParamSliderView_paramValue, min);
            unit = orEmpty(a.getString(R.styleable.ParamSliderView_paramUnit));
            signed = a.getBoolean(R.styleable.ParamSliderView_paramSigned, false);
            a.recycle();
        }
        txtLabel.setText(label);
        slider.setContentDescription(label);
        slider.setValueFrom(min);
        slider.setValueTo(max);
        slider.setStepSize(step);
        setValue(value);

        slider.addOnChangeListener((s, v, fromUser) -> {
            refreshText(v);
            if (listener != null) listener.onValueChanged(this, v, fromUser);
        });
    }

    public float getValue() { return slider.getValue(); }

    /** Snaps to the slider's step grid and clamps to its range before applying. */
    public void setValue(float v) {
        float snapped = step > 0 ? min + Math.round((v - min) / step) * step : v;
        float clamped = Math.max(slider.getValueFrom(), Math.min(slider.getValueTo(), snapped));
        slider.setValue(clamped);
        refreshText(clamped);
    }

    public void setOnValueChangeListener(OnValueChangeListener l) { listener = l; }

    private void refreshText(float v) {
        String number = (v == Math.rint(v))
                ? String.valueOf(Math.round(v))
                : String.format(Locale.US, "%.1f", v);
        if (signed && v > 0) number = "+" + number;
        String suffix = unit.isEmpty() ? "" : (unit.equals("%") ? unit : " " + unit);
        txtValue.setText(number + suffix);
    }

    private static String orEmpty(@Nullable String s) { return s == null ? "" : s; }

    // Several instances share the same child ids, so only save this view's own state.
    @Override
    protected void dispatchSaveInstanceState(SparseArray<Parcelable> container) {
        dispatchFreezeSelfOnly(container);
    }

    @Override
    protected void dispatchRestoreInstanceState(SparseArray<Parcelable> container) {
        dispatchThawSelfOnly(container);
    }
}
