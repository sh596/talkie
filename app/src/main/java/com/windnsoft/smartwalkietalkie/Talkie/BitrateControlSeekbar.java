package com.windnsoft.smartwalkietalkie.Talkie;

import android.annotation.TargetApi;
import android.content.Context;
import android.os.Build;
import android.util.AttributeSet;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class BitrateControlSeekbar extends SeekBar implements SeekBar.OnSeekBarChangeListener {
    final int min = 16;
    final int step = 8;
    int max = (96 - min) / step;
    int progress;
    TextView textView;

    public BitrateControlSeekbar(Context context) {
        super(context);
        super.setMax(max);
    }

    public BitrateControlSeekbar(Context context, AttributeSet attrs) {
        super(context, attrs);
        super.setMax(max);
    }

    public BitrateControlSeekbar(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        super.setMax(max);
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    public BitrateControlSeekbar(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public void setTextView(TextView view) {
        this.textView = view;
    }

    @Override
    public synchronized int getProgress() {
        super.getProgress();
        return progress;
    }

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        this.progress = progress * step + min;
        if (textView != null)
            textView.setText(this.progress + "bps");
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar) {

    }

    @Override
    public void onStopTrackingTouch(SeekBar seekBar) {

    }
}
