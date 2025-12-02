package com.windnsoft.smartwalkietalkie.MediaControl;

import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Process;

import com.windnsoft.smartwalkietalkie.Bluetooth.BluetoothManager;
import com.windnsoft.smartwalkietalkie.General.WsLog;

import net.sourceforge.lame.Lame;

import java.io.IOException;
import java.io.InputStream;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class Mp3Player implements AudioPlayer {
    static {
        System.loadLibrary("lame");
    }

    public AudioTrack audioTrack;
    int Pcm_SAMPLE_RATE = 44100;
    PlayerState state;
    InputStream inputStream;
    float audioTrackVolume = 1;
    PlayThread playThread;
    int pcmErrorCounter = 0;

    public enum PlayerState {
        PLAYING, STOPPED, READING_HEADER, BUFFERING, PAUSED
    }

    static Mp3Player instence;

    public static Mp3Player instence() {
        if (instence == null)
            instence = new Mp3Player();
        return instence;
    }

    void initAudioTrack() {
        int minSize = AudioTrack.getMinBufferSize(Pcm_SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT);
        audioTrack = new AudioTrack(BluetoothManager.btInstance().getAudioTrackStreamType(),
                Pcm_SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT, minSize,
                AudioTrack.MODE_STREAM);
        audioTrack.play();
        setVolume(audioTrackVolume);
    }

    public void whatchAudioTreakState() {
        new Thread() {
            public void run() {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                WsLog.i("///audiotrack state:" + audioTrack.getState());

            }
        }.start();
    }

    public void writePCMData(short[] pcmData, int amountToRead) {
        //If we received data and are playing, write to the audio track
//        if (audioTrack.getState() != AudioTrack.PLAYSTATE_PLAYING) {
//            initAudioTrack();
//        }
        if (pcmData != null && amountToRead > 0 && audioTrack != null && isPlaying()) {
            audioTrack.write(pcmData, 0, amountToRead);
        }
    }

/*
    public void writePCMData(short[] pcmData, int amountToRead) {
        //If we received data and are playing, write to the audio track
        Log.d(TAG, "Writing data to track");
        if (pcmData != null && amountToRead > 0 && audioTrack != null && (isPlaying() || isBuffering())) {
            audioTrack.write(pcmData, 0, amountToRead);
            writtenPCMData += amountToRead;
            if (writtenPCMData >= bufferSize && isPlaying()) {
                audioTrack.play();
                state = PlayerState.PLAYING;
            }
        }
    }
*/


    public synchronized boolean isPlaying() {
        return state == PlayerState.PLAYING;
    }

    public void setVolume(double volume) {
        setVolume((float) volume);
    }

    public void setVolume(float volume) {
        this.audioTrackVolume = volume;
        if (audioTrack == null)
            initAudioTrack();
        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            audioTrack.setVolume(audioTrackVolume);
        } else {
            audioTrack.setStereoVolume(audioTrackVolume, audioTrackVolume);
        }
    }

    public void startPlay(final InputStream inputStream) {
        if (BluetoothManager.btInstance().bBluetoothStateChanged) {
            BluetoothManager.btInstance().bBluetoothStateChanged = false;
            if (audioTrack != null || playThread != null)
                releasePlayer();
            initAudioTrack();
        }
        if (playThread != null && playThread.isRunning()) {
            if (state == PlayerState.PAUSED) {
                state = PlayerState.PLAYING;
                Lame.initializeDecoder();
                Lame.playerState = PlayerState.PLAYING;
                return;
            }
            audioTrack.play();
            state = PlayerState.PLAYING;
//            SocketMediaControl.cleanInputStream(inputStream);
            return;
        }
        Lame.playerState = PlayerState.PLAYING;
        this.inputStream = inputStream;
        WsLog.w("startPlay mp3 player");
        if (audioTrack == null) {
            initAudioTrack();
        }
        state = PlayerState.PLAYING;

        playThread = new PlayThread();
        playThread.setDaemon(true);
//        SocketMediaControl.cleanInputStreamInThread(inputStream);
        playThread.start();
    }

    public void stopPlay() {
        if (audioTrack != null && audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
            audioTrack.stop();
        }

        state = PlayerState.STOPPED;
//        Lame.closeDecoder();
/*
        try {
            if (inputStream != null && inputStream.available() > 0) {
                WsLog.e("inputStream available:" + inputStream.available());
                inputStream.skip(inputStream.available());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
*/

    }

    public void pausePlay() {
        state = PlayerState.PAUSED;
        Lame.playerState = PlayerState.PAUSED;
        if (audioTrack != null)
            audioTrack.flush();
        Lame.closeDecoder();
    }

    public synchronized boolean isStopped() {
        return state == PlayerState.STOPPED;
    }

    @Override
    public void releasePlayer() {
        if (playThread != null) {
            playThread.stopRun();
            playThread = null;
        }
        stopPlay();
//        Lame.closeDecoder();
        state = PlayerState.STOPPED;
        if (audioTrack != null) {
//            audioTrack.stop();
            audioTrack.release();
            audioTrack = null;
        }
    }

    @Override
    public AudioTrack getPlayer() {
        return audioTrack;
    }

    class PlayThread extends Thread {
        boolean isRunning = false;

        @Override
        public void run() {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
            short[] pcmLeft = new short[4096];
            short[] pcmRight = new short[4096];
            short[] pcmMerge = new short[4096];
//            try {
//                Lame.configureDecoder(inputStream);
//            } catch (IOException e) {
//                e.printStackTrace();
//            }
            Lame.initializeDecoder();

            isRunning = true;
            outerloop:
            while (isRunning && !interrupted()) {
                int read = 0;
                try {
                    WsLog.v("ready listen");
                    read = Lame.decodeFrame(inputStream, pcmLeft, pcmRight);
                    WsLog.v("decoded:" + read);
                    int errorsum = 0;
                    int errorsum10 = 0;
                    for (int i = 0; i < read - 1; i++) {
                        if (pcmRight[i] > 32760 || pcmRight[i] < -32760) {
                            errorsum++;
                            if (i < 10) errorsum10++;
//                            if(i<20) {
//                                pcmErrorCounter++;
//                                WsLog.e("PCM error:decoder reinitialized:" + errorsum + pcmErrorCounter);
//                                Lame.closeDecoder();
//                                Lame.initializeDecoder();
//                                SocketMediaControl.cleanInputStream(inputStream);
//                                continue outerloop;
//                            }
                            pcmRight[i] += pcmRight[i] > 0 ? -1000 : +1000;
                        }
                    }
                    if (errorsum10 > 3 || errorsum > read / 5) {
                        pcmErrorCounter++;
                        WsLog.e("PCM error:decoder reinitialize:" + errorsum + ":total:" + pcmErrorCounter);
                        Lame.closeDecoder();
//                        try {
//                            Lame.configureDecoder(inputStream);
//                        } catch (IOException e) {
//                            e.printStackTrace();
//                        }
                        Lame.initializeDecoder();
//                        SocketMediaControl.cleanInputStream(inputStream);
                        continue;
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
                WsLog.v("pcm left:" + read + "///" + pcmLeft.length);
                WsLog.v("pcm right:" + read + "///" + pcmRight.length);
//                    for (int i = 0; i < read; i++) {
//                        pcmMerge[i] = (short) ((pcmLeft[i] + pcmRight[i]) * decorderVolume);
//                    }

                if (state == PlayerState.PAUSED) {
                    pcmLeft = new short[4096];
                    pcmRight = new short[4096];
                    audioTrack.flush();
                    continue;
                }
                writePCMData(pcmRight, read);
                if (!Lame.isPlaying()) {
                    releasePlayer();
                    break;
                }
            }
        }

        public void stopRun() {
            isRunning = false;
            interrupt();
        }

        public boolean isRunning() {
            return isRunning;
        }
    }

}

