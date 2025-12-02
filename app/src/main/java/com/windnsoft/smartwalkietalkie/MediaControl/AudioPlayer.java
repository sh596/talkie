package com.windnsoft.smartwalkietalkie.MediaControl;

import android.media.AudioTrack;

import java.io.InputStream;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public interface AudioPlayer {
    int State_Recording = 3;
    int State_Playing = 3;
    int State_Paused = 2;
    int State_Stopped = 1;

    void startPlay(InputStream inputStream);
    void stopPlay();
    void releasePlayer();
    AudioTrack getPlayer();
    boolean isPlaying();
    void setVolume(double volume);
}
