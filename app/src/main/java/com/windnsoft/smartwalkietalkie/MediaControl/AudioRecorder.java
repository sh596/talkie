package com.windnsoft.smartwalkietalkie.MediaControl;

import android.media.AudioRecord;

import java.io.OutputStream;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public interface AudioRecorder {
    int State_Recording = 3;
    int State_Paused = 2;
    int State_Stopped = 1;

    void startRecord(OutputStream outputStream);
    void stopRecord();
    AudioRecord getRecorder();
    boolean isRecording();
}
