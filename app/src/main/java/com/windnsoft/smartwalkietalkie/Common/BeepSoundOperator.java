package com.windnsoft.smartwalkietalkie.Common;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.net.Uri;

import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Receiver.WtCallReceiver;

import java.io.IOException;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class BeepSoundOperator {
    SoundPool spChannel;
    int spKeyOnId, spKeyOffId;
    SoundPool spVoiceChannel;
    int spVoiceKeyOnId, spVoiceKeyOffId;
    MediaPlayer mpOn, mpOff, mediaPlayer;

    static BeepSoundOperator instance;

    public static BeepSoundOperator getInstance() {
        if (instance == null)
            instance = new BeepSoundOperator();
        return instance;
    }
    public static void newInstance() {
        instance = new BeepSoundOperator();
    }

    BeepSoundOperator() {
        Context context = BaseApplication.getApplication().getApplicationContext();
/*
//        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
//            AudioAttributes attributes = new AudioAttributes.Builder()
//                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
//                    .setFlags(AudioAttributes.FLAG_AUDIBILITY_ENFORCED)
//                    .setUsage(AudioAttributes.USAGE_MEDIA)
//                    .build();
//            spChannel = new SoundPool.Builder().setAudioAttributes(attributes).setMaxStreams(2).build();
//            spVoiceChannel = new SoundPool.Builder().setAudioAttributes(attributes).setMaxStreams(2).build();
//
//        } else {
        spChannel = new SoundPool(1, AudioManager.STREAM_MUSIC, 0);
        spVoiceChannel = new SoundPool(1, AudioManager.STREAM_VOICE_CALL, 0);
//        }
        spKeyOnId = spChannel.load(context, R.raw.dd, 1);
        spKeyOffId = spChannel.load(context, R.raw.tt, 1);
        spVoiceKeyOnId = spVoiceChannel.load(context, R.raw.dd, 1);
        spVoiceKeyOffId = spVoiceChannel.load(context, R.raw.tt, 1);
*/

//        mpOn = MediaPlayer.create(context, R.raw.dd);
//        mpOff = MediaPlayer.create(context, R.raw.tt);

        mediaPlayer = new MediaPlayer();

/*
        mpOn = new MediaPlayer();
        mpOff = new MediaPlayer();
        try {
            AssetFileDescriptor afd = BaseApplication.getApplication().getResources().openRawResourceFd(R.raw.dd);
            mpOn.reset();
            mpOn.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getDeclaredLength());
            mpOn.setAudioStreamType(AudioManager.STREAM_MUSIC);
            mpOn.prepare();
            afd.close();

            afd = BaseApplication.getApplication().getResources().openRawResourceFd(R.raw.tt);
            mpOff.reset();
            mpOff.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getDeclaredLength());
            mpOff.setAudioStreamType(AudioManager.STREAM_VOICE_CALL);
            mpOff.prepare();
            afd.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
*/
    }

    public void SoundPoolKeyOnPlayById(Context context, Uri notiificationUri){
        int currVolume = SharedPreferencesCache.getPreference().beepStartVolume;
        SoundPoolKeyPlayById(context,notiificationUri, currVolume);
    }
    public void SoundPoolKeyOffPlayById(Context context, Uri notiificationUri){
        int currVolume = SharedPreferencesCache.getPreference().beepFinishVolume;
        SoundPoolKeyPlayById(context,notiificationUri, currVolume);
    }

    public void SoundPoolKeyPlayById(Context context, Uri notiificationUri, int currVolume){
        try {
            mediaPlayer.reset();
            mediaPlayer.setDataSource(context,notiificationUri);
            int streamType;

            boolean useMediaVolume = SharedPreferencesCache.getPreference().useMediaVolume;
            if (!useMediaVolume) {
                streamType = AudioManager.STREAM_VOICE_CALL;
            } else {
                streamType = AudioManager.STREAM_MUSIC;
            }
            mediaPlayer.setAudioStreamType(streamType);
            int maxVolume = SharedPreferencesCache.MaxBeepVolume;
            WsLog.i("MaxVol:" + maxVolume + ",curVol:" + currVolume);

            float log1 = (float) (Math.log(maxVolume - currVolume) / Math.log(maxVolume));
            mediaPlayer.setVolume(1 - log1, 1 - log1);
            mediaPlayer.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mediaPlayer) {
                    mediaPlayer.start();
                }
            });

            mediaPlayer.prepare();
        } catch (IllegalArgumentException e) {
        } catch (IllegalStateException e) {
        } catch (IOException e) {
        }

    }

    public void SoundPoolKeyOnPlay() {
        if (WtCallReceiver.isOnCall()) return;
//        Context context = BaseApplication.getApplication().getApplicationContext();
//        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);

//        if (BluetoothManager.btInstance().isBluetoothScoConnected())
//            spVoiceChannel.play(spVoiceKeyOnId, 0.10f, 0.10f, 0, 0, 1.0f);
//        else
//            spChannel.play(spKeyOnId, 0.10f, 0.10f, 0, 0, 1.0f);

//        mpOn.start();
        int currVolume = SharedPreferencesCache.getPreference().beepStartVolume;

        playSample(R.raw.dd,currVolume);
    }

    public void SoundPoolKeyOffPlay() {
        if (WtCallReceiver.isOnCall()) return;
//        if (BluetoothManager.btInstance().isBluetoothScoConnected())
//            spVoiceChannel.play(spVoiceKeyOffId, 0.10f, 0.10f, 0, 0, 1.0f);
//        else
//            spChannel.play(spKeyOffId, 0.10f, 0.10f, 0, 0, 1.0f);
//        mpOff.start();
        int currVolume = SharedPreferencesCache.getPreference().beepFinishVolume;

        playSample(R.raw.tt,currVolume);
    }

    private void playSample(int resid, int currVolume) {
        AssetFileDescriptor afd = BaseApplication.getApplication().getResources().openRawResourceFd(resid);
        final AudioManager am = (AudioManager) BaseApplication.getApplication().getSystemService(Context.AUDIO_SERVICE);
        int streamType;

        try {
            mediaPlayer.reset();
            mediaPlayer.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getDeclaredLength());
            boolean useMediaVolume = SharedPreferencesCache.getPreference().useMediaVolume;
            if (!useMediaVolume) {
                streamType = AudioManager.STREAM_VOICE_CALL;
            } else {
                streamType = AudioManager.STREAM_MUSIC;
            }
            mediaPlayer.setAudioStreamType(streamType);
//            int maxVolume = am.getStreamMaxVolume(streamType) * 4;
//            int currVolume = am.getStreamVolume(streamType);
            int maxVolume = SharedPreferencesCache.MaxBeepVolume;
            WsLog.i("MaxVol:" + maxVolume + ",curVol:" + currVolume);

            float log1 = (float) (Math.log(maxVolume - currVolume) / Math.log(maxVolume));
            mediaPlayer.setVolume(1 - log1, 1 - log1);
            mediaPlayer.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mediaPlayer) {
                    mediaPlayer.start();
                }
            });
            mediaPlayer.prepare();
            afd.close();
        } catch (IllegalArgumentException e) {
        } catch (IllegalStateException e) {
        } catch (IOException e) {
        }
    }

}
