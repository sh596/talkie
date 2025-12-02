package com.windnsoft.smartwalkietalkie.Common;

import android.annotation.TargetApi;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;

import com.windnsoft.smartwalkietalkie.Bluetooth.BluetoothManager;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Receiver.WtCallReceiver;

import java.util.HashMap;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class TTSClass implements TextToSpeech.OnInitListener {
    int status = TextToSpeech.STOPPED;

    TextToSpeech tts;
    static TTSClass instence = new TTSClass();

    public static TTSClass ttsInstecne() {
        return instence;
    }

    public TTSClass() {
        initialize(this);
    }

    private void initialize(TextToSpeech.OnInitListener listener) {
        this.tts = new TextToSpeech(BaseApplication.getApplication(), listener);

    }

    public void initialize() {
        return;
    }

    @Override
    public void onInit(int i) {

        status = i;
        WsLog.w("status" + i);
        if (status != TextToSpeech.ERROR) {
//            tts.setLanguage(Locale.KOREAN);
        }
    }

    public void speech(final String text) {
        if (WtCallReceiver.isOnCall()) return;
//        if (status != TextToSpeech.SUCCESS && tts!=null) {
//            init(new TextToSpeech.OnInitListener() {
//                @Override
//                public void onInit(int i) {
//                    status = i;
//                    WsLog.w("status"+i);
//                    if (i == TextToSpeech.SUCCESS)
//                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
//                            ttsGreater21(text);
//                        } else {
//                            ttsUnder20(text);
//                        }
//                }
//            });
//        } else {

        //http://stackoverflow.com/a/29777304
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ttsGreater21(text);
        } else {
            ttsUnder20(text);
        }
//        }
    }

    public void stop() {
        tts.stop();
    }

    public void release() {
        tts.shutdown();
        tts = null;
    }

    @SuppressWarnings("deprecation")
    private void ttsUnder20(String text) {
        PreferenceEntity pref = SharedPreferencesCache.getPreference();
        int maxVolume = SharedPreferencesCache.MaxTTSVolume;
        int currVolume = SharedPreferencesCache.getPreference().ttsVolume;
        float log1 = (float) (Math.log(maxVolume - currVolume) / Math.log(maxVolume));
        float vol = 1 - log1;

        if (!pref.useMediaVolume) {
            HashMap<String, String> myHashRender = new HashMap<String, String>();
            myHashRender.put(TextToSpeech.Engine.KEY_PARAM_STREAM, String.valueOf(AudioManager.STREAM_VOICE_CALL));
            myHashRender.put(TextToSpeech.Engine.KEY_PARAM_VOLUME, vol+"");
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, myHashRender);
        } else {
            HashMap<String, String> map = new HashMap<>();
            map.put(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "MessageId");
            map.put(TextToSpeech.Engine.KEY_PARAM_VOLUME, vol+"");
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, map);
        }
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    private void ttsGreater21(String text) {
        PreferenceEntity pref = SharedPreferencesCache.getPreference();
        int maxVolume = SharedPreferencesCache.MaxTTSVolume;
        int currVolume = SharedPreferencesCache.getPreference().ttsVolume;
        float log1 = (float) (Math.log(maxVolume - currVolume) / Math.log(maxVolume));
        float vol = 1 - log1;

        if (!pref.useMediaVolume) {
            HashMap<String, String> myHashRender = new HashMap<String, String>();
            myHashRender.put(TextToSpeech.Engine.KEY_PARAM_STREAM, String.valueOf(AudioManager.STREAM_VOICE_CALL));
            myHashRender.put(TextToSpeech.Engine.KEY_PARAM_VOLUME, vol+"");
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, myHashRender);
        } else {
            String utteranceId = this.hashCode() + "";
            Bundle bundle = new Bundle();
            bundle.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, vol);
//            HashMap<String, String> myHashRender = new HashMap<String, String>();
//            myHashRender.put(TextToSpeech.Engine.KEY_PARAM_VOLUME, vol+"");
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, bundle, utteranceId);
        }
    }
}
