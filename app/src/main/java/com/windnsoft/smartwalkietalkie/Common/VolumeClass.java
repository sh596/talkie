package com.windnsoft.smartwalkietalkie.Common;

import android.content.Context;
import android.media.AudioManager;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.SeekBar;

import com.windnsoft.smartwalkietalkie.Bluetooth.BluetoothManager;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.MediaControl.AACPlayer;

import java.lang.ref.WeakReference;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2018.
 */

public class VolumeClass {
    private int max = 0;
    private int min = 0;
    private int current;

    private SeekBar volumeSeekBar;
    private AudioManager am;

    private static VolumeClass instance;


    public static VolumeClass getInstance() {
        if (instance == null) instance = new VolumeClass();
        return instance;
    }
    private int streamType = AudioManager.STREAM_VOICE_CALL;

    public void setup(Context context, SeekBar volumeSeekBar) {
        this.volumeSeekBar = volumeSeekBar;

        am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);

        if (SharedPreferencesCache.getPreference().useMediaVolume) {
            streamType = AudioManager.STREAM_VOICE_CALL;
        } else {
            streamType = AudioManager.STREAM_MUSIC;
        }

        max = am.getStreamMaxVolume(streamType);
        if (SharedPreferencesCache.getMediaVolume() == -1) {
            current = max;
            SharedPreferencesCache.setMediaVolume(current);
        }

        volumeSeekBar.setMax(max);
        WsLog.i("max volume:" + max);
        volumeSeekBar.setProgress(SharedPreferencesCache.getMediaVolume());
        volumeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                WsLog.d("seekbar changed fromUser:" + fromUser);
                if (fromUser) {
                    current = progress;
                    SharedPreferencesCache.setMediaVolume(current);
                    if (seekBar.getMax() > 0) {
                        AACPlayer.instence().setVolume((float) progress / seekBar.getMax());
                    }

//                    am.setStreamVolume(streamType, progress, AudioManager.FLAG_PLAY_SOUND);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });
    }

    public void setVolume(int volume) {
        current = volume;
        if (volume > max) current = max;
        if (volume < min) current = min;

        SharedPreferencesCache.setMediaVolume(current);
        if (am != null)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, current, AudioManager.FLAG_PLAY_SOUND);
//            am.setStreamVolume(AudioManager.STREAM_VOICE_CALL, volume, AudioManager.FLAG_PLAY_SOUND);
        if (volumeSeekBar != null)
            volumeSeekBar.setProgress(volume);

    }

    public void increaseVolume(){
        setVolume(current+1);
    }

    public void decreaseVolume(){
        setVolume(current-1);
    }


    public void resetVolume() {
        if (am != null)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, SharedPreferencesCache.getMediaVolume(), AudioManager.FLAG_PLAY_SOUND);
        if (volumeSeekBar != null)
            volumeSeekBar.setProgress(SharedPreferencesCache.getMediaVolume());

    }
}
