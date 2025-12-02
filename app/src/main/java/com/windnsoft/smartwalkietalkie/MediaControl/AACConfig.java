package com.windnsoft.smartwalkietalkie.MediaControl;

import android.media.AudioFormat;
import android.media.MediaCodecInfo;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2017.
 */

public class AACConfig {
    public final String encoderType = "audio/mp4a-latm";
//        public final String encoderType = MediaFormat.MIMETYPE_AUDIO_AMR_NB;
    public final int bitrate = 1024 * 24;
//        public final int bitrate = 8*1024;
//    public final int samplerate = 44100;
        public final int samplerate = 8000;
//        public final int samplerate = 11025;

    public final String mime = encoderType;
    public final int channels = 1;
    public final int profile = MediaCodecInfo.CodecProfileLevel.AACObjectLC;
//    public final int profile = MediaCodecInfo.CodecProfileLevel.AACObjectHE_PS;

    public final int audioInChannels = AudioFormat.CHANNEL_IN_MONO;
//    public final int audioInChannels = AudioFormat.CHANNEL_IN_STEREO;
    public final int audioOutChannels = AudioFormat.CHANNEL_OUT_MONO;
//    public final int audioOutChannels = AudioFormat.CHANNEL_OUT_STEREO;
    public final int auidoEncording = AudioFormat.ENCODING_PCM_16BIT;

}
