package com.windnsoft.smartwalkietalkie.MediaControl;

import android.media.AudioFormat;
import android.media.AudioTrack;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2017.
 */

public class AudioConfig {
    public final int samplerate = 44100;
    public final int inChannels = AudioFormat.CHANNEL_IN_MONO;
    public final int outChannels = AudioFormat.CHANNEL_OUT_MONO;
    public final int encording = AudioFormat.ENCODING_PCM_16BIT;
    public final int outputMode = AudioTrack.MODE_STREAM;
}
