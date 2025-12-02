package com.windnsoft.smartwalkietalkie.MediaControl;

import android.media.AudioFormat;

import com.windnsoft.smartwalkietalkie.Common.GlobalVars;

public class EncodeConfig {

    String host;
    String mount;
    String username;
    String password;
    int port;
    int sampleRate = GlobalVars.EncodeSamplerate;
    int bitrate = GlobalVars.EncodeBitrate;
    float quiality = GlobalVars.EncodeQuiality;
    int channels = 1;
    int channelSamples = 1152; // 1152 576 384
    int channelConfig = AudioFormat.CHANNEL_IN_STEREO;
    int audioFormat = AudioFormat.ENCODING_PCM_16BIT;

    public int getAudioFormat() {
        return audioFormat;
    }

    public EncodeConfig setAudioFormat(int audioFormat) {
        this.audioFormat = audioFormat;
        return this;
    }

    public int getChannelConfig() {
        return channelConfig;
    }

    public EncodeConfig setChannelConfig(int channelConfig) {
        this.channelConfig = channelConfig;
        return this;
    }

    public EncodeConfig host(String host) {
        this.host = host;
        return this;
    }

    public EncodeConfig port(int port) {
        this.port = port;
        return this;
    }

    public EncodeConfig mount(String mount) {
        this.mount = mount;
        return this;
    }

    public EncodeConfig username(String username) {
        this.username = username;
        return this;
    }

    public EncodeConfig password(String password) {
        this.password = password;
        return this;
    }

    public EncodeConfig sampleRate(int sampleRate) {
        this.sampleRate = sampleRate;
        return this;
    }

    public EncodeConfig bitrate(int bitrate) {
        this.bitrate = bitrate;
        return this;
    }

    public EncodeConfig channels(int channels){
        this.channels = channels;
        return this;
    }
}
