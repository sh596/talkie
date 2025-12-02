package com.windnsoft.smartwalkietalkie.Receiver;

import android.content.Context;
import android.database.ContentObserver;
import android.media.AudioManager;
import android.os.Handler;

import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Common.VolumeClass;
import com.windnsoft.smartwalkietalkie.General.WsLog;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2018.
 */

public class SettingsContentObserver extends ContentObserver {
    private AudioManager audioManager;

    public SettingsContentObserver(Context context, Handler handler) {
        super(handler);
        audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
//        int streamType = AudioManager.STREAM_MUSIC;
////        if (BluetoothManager.btInstance().isBluetoothScoConnected()) {
////            streamType = AudioManager.STREAM_VOICE_CALL;
////        } else {
////            streamType = AudioManager.STREAM_MUSIC;
////        }
//        int previousVolume = audioManager.getStreamVolume(streamType);
//        SharedPreferencesCache.setMediaVolumeMax(audioManager.getStreamMaxVolume(streamType));
//        SharedPreferencesCache.setMediaVolume(previousVolume);
    }

    @Override
    public boolean deliverSelfNotifications() {
        return super.deliverSelfNotifications();
    }

    @Override
    public void onChange(boolean selfChange) {
        int currentVolume = audioManager.getStreamVolume(AudioManager.MODE_IN_COMMUNICATION);

        WsLog.w("--- Volume1: " + currentVolume + " // self:" + selfChange);
        int delta = SharedPreferencesCache.getMediaVolume() - currentVolume;

        if (delta != 0) {
            VolumeClass.getInstance().resetVolume();
            currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
            WsLog.i("--- Volume2: " + currentVolume);
        }
    }
}
