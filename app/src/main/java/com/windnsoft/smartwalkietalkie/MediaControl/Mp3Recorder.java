package com.windnsoft.smartwalkietalkie.MediaControl;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Process;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.SocketControl.OperaterCode;
import com.windnsoft.smartwalkietalkie.Util.Lame;

import java.io.OutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class Mp3Recorder implements AudioRecorder {
    static {
        System.loadLibrary("lamemp3");
    }

    private int state;

    private Handler mHandler;
    public static final int MSG_REC_STARTED = 0;
    public static final int MSG_REC_STOPPED = 1;
    public static final int MSG_ERROR_GET_MIN_BUFFERSIZE = 2;
    public static final int MSG_ERROR_REC_START = 4;
    public static final int MSG_ERROR_AUDIO_RECORD = 5;
    public static final int MSG_ERROR_AUDIO_ENCODE = 6;
    public static final int MSG_ERROR_STREAM_INIT = 7;
    public static final int MSG_ERROR_CLOSE_STREAM = 8;

    static final int PcmSamplerate = 44100;

    EncodeConfig config;
    AudioRecord audioRecord;
    RecordThread recordThread;

    private static Mp3Recorder instence = new Mp3Recorder();

    static public Mp3Recorder instence() {
        return instence;
    }

    public AudioRecord getRecorder() {
        return audioRecord;
    }


    public void startRecord(final OutputStream outputStream) {
        if (recordThread != null && recordThread.isRun && isRecording()) {
//            stopRecord();
            return;
        }
        if (state == AudioRecorder.State_Paused) {
            if (audioRecord == null)
                initAudioRecord();
            if (audioRecord.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING)
                audioRecord.startRecording();
            state = AudioRecorder.State_Recording;
            return;
        }

        if (config == null) config = new EncodeConfig();

        recordThread = new RecordThread(outputStream);
        recordThread.setDaemon(true);
        recordThread.start();
    }

    public void stopRecord() {
        state = AudioRecorder.State_Stopped;
        if (recordThread != null) {
            recordThread.stopRun();
        }
    }

    public void pauseRecord() {
        state = AudioRecorder.State_Paused;
        if (recordThread != null) {
            recordThread.pause();
        }
        if (audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING)
            audioRecord.stop();
//        if (audioRecord != null) {
//            audioRecord.release();
//            audioRecord = null;
//        }
    }

    public boolean isRecording() {
        return state == AudioRecorder.State_Recording;
    }

    /**
     * @param handler
     */
    public void setHandle(Handler handler) {
        this.mHandler = handler;
    }

    public void destroy() {
        stopRecord();
        if (mHandler != null)
            mHandler.removeCallbacksAndMessages(null);
        mHandler = null;
    }

    @SuppressLint("MissingPermission")
    private int initAudioRecord() {

        int sampleRate = 44100;
        int minBufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
        );

        if (minBufferSize <= 0) {
            if (mHandler != null) {
                mHandler.sendEmptyMessage(MSG_ERROR_GET_MIN_BUFFERSIZE);
            }
            return -1;
        }

        int recordingSize = (int) (minBufferSize * GlobalVars.EncodeBuffersizeMultiplier);

        // 이미 존재하는 경우 다시 시작만
        if (audioRecord != null) {
            if (audioRecord.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
                audioRecord.startRecording();
            }
            return recordingSize;
        }

        try {
            AudioFormat format = new AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                    .build();


            audioRecord = new AudioRecord.Builder()
                    .setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION) // ✅ 핵심
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(recordingSize + 100)
                    .build();

            // Android 14+에서는 SCO 연결 보장용
            AudioManager audioManager = (AudioManager) BaseApplication.getApplication().getApplicationContext().getSystemService(Context.AUDIO_SERVICE);
            if (audioManager == null) return -1;

            waitForBluetoothSco(audioManager);

            audioRecord.startRecording();

        } catch (Exception e) {
            e.printStackTrace();
            if (mHandler != null) {
                mHandler.sendEmptyMessage(MSG_ERROR_REC_START);
            }
            return -1;
        }

        return recordingSize;
    }

    // 블루투스 SCO가 실제로 연결된 뒤에 녹음을 시작해 라우팅 전환 노이즈를 줄인다.
    private void waitForBluetoothSco(AudioManager audioManager) {
        if (audioManager == null) return;

        // 이미 켜져 있으면 바로 진행
        if (audioManager.isBluetoothScoOn()) return;

        Context ctx = BaseApplication.getApplication().getApplicationContext();
        AtomicBoolean connected = new AtomicBoolean(false);
        CountDownLatch latch = new CountDownLatch(1);
        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                int state = intent.getIntExtra(AudioManager.EXTRA_SCO_AUDIO_STATE, -1);
                if (state == AudioManager.SCO_AUDIO_STATE_CONNECTED) {
                    connected.set(true);
                    latch.countDown();
                } else if (state == AudioManager.SCO_AUDIO_STATE_DISCONNECTED
                        || state == AudioManager.SCO_AUDIO_STATE_ERROR) {
                    latch.countDown();
                }
            }
        };

        boolean registered = false;
        try {
            ctx.registerReceiver(receiver, new IntentFilter(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED));
            registered = true;
        } catch (Exception e) {
            // 등록 실패 시 바로 진행 (대기 불가)
        }

//        audioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
        audioManager.startBluetoothSco();
        audioManager.setBluetoothScoOn(true);

        if (registered) {
            try {
                latch.await(1500, TimeUnit.MILLISECONDS); // 최대 1.5초 대기
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                try {
                    ctx.unregisterReceiver(receiver);
                } catch (Exception ignored) {
                }
            }
        }

        // 대기 후에도 연결 안 되면 그대로 진행하도록 둔다.
    }


    class RecordThread extends Thread {

        boolean isRun = false;
        OutputStream outputStream;

        RecordThread(OutputStream outputStream) {
            this.outputStream = outputStream;
        }

        @Override
        public void run() {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);

//
//            final int minBufferSize = AudioRecord.getMinBufferSize(44100, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
//            if (minBufferSize < 0) {
//                if (mHandler != null) {
//                    mHandler.sendEmptyMessage(MSG_ERROR_GET_MIN_BUFFERSIZE);
//                }
//                return;
//            }

            // PCM buffer size (5sec)
            short[] recordBuffer = new short[(short) (PcmSamplerate * (16 / 8) * 1 * 1)]; // SampleRate[Hz] * 16bit * Mono * 5sec
            byte[] mp3buffer = new byte[(int) (7200 + recordBuffer.length * 2 * 1.25)];
//            int recordingSize = (int) (minBufferSize * GlobalVars.EncodeBuffersizeMultiplier);
            int recordingSize = initAudioRecord();
            if (recordingSize < 0)
                mHandler.sendEmptyMessage(MSG_ERROR_STREAM_INIT);

            WsLog.e("pcm buffer:" + recordBuffer.length + " / mp3buffer:" + mp3buffer.length);

            // Lame init
            Lame.init(config.sampleRate, config.channels, config.sampleRate, config.bitrate);


            try {
                state = AudioRecorder.State_Recording;
                isRun = true;
                if (mHandler != null) {
                    mHandler.sendEmptyMessage(MSG_REC_STARTED);
                }

                int readSize;
                while (isRun && !isInterrupted()) {
                    if (audioRecord == null || recordingSize < 0) {
                        recordingSize = initAudioRecord();
                        if (recordingSize < 0)
                            mHandler.sendEmptyMessage(MSG_ERROR_REC_START);
                    }
                    if (state == AudioRecorder.State_Paused || audioRecord.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
                        try {
                            Thread.sleep(100);
                        } catch (Exception e) {
                        }
                        continue;
                    }

                    readSize = audioRecord.read(recordBuffer, 0, recordingSize);
                    if (readSize < 0) {
                        if (mHandler != null) {
                            mHandler.sendEmptyMessage(MSG_ERROR_AUDIO_RECORD);
                        }
                        break;
                    } else if (readSize == 0) {
                        ;
                    } else {
                        //todo Lame Encode
                        int encResult = Lame.encode(recordBuffer, recordBuffer, readSize, mp3buffer);
                        if (encResult < 0) {
                            if (mHandler != null) {
                                mHandler.sendEmptyMessage(MSG_ERROR_AUDIO_ENCODE);
                            }
                            break;
                        }
                        if (encResult != 0) {
                            try {
                                //todo encoder delimiter
                                byte[] delimiter = OperaterCode.Delimiter.getBytes();
                                System.arraycopy(delimiter, 0, mp3buffer, encResult, delimiter.length);
                                outputStream.write(mp3buffer, 0, encResult + delimiter.length);
//                                        outputStream.write(mp3buffer, 0, encResult);
                                outputStream.flush();
                            } catch (Exception e) { //IOException
                                if (mHandler != null) {
                                    mHandler.sendEmptyMessage(MSG_ERROR_AUDIO_ENCODE);
                                }
                                break;
                            }
                        }
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                isRun = false;
                int flushResult = Lame.flush(mp3buffer);
                if (flushResult < 0) {
                    if (mHandler != null) {
                        mHandler.sendEmptyMessage(MSG_ERROR_AUDIO_ENCODE);
                    }
                }
                if (flushResult != 0) {
                    try {
//                        outputStream.write(mp3buffer, 0, flushResult);
//                        outputStream.flush();

                    } catch (Exception e) { //IOException
                        if (mHandler != null) {
                            mHandler.sendEmptyMessage(MSG_ERROR_AUDIO_ENCODE);
                        }
                    }
                }

                if (audioRecord != null) {
//                    audioRecord.stop();
                    audioRecord.release();
                    audioRecord = null;
                }

                Lame.close();
                state = AudioRecorder.State_Stopped;
            }

            if (mHandler != null) {
                mHandler.sendEmptyMessage(MSG_REC_STOPPED);
            }
        }

        public void stopRun() {
            isRun = false;
            interrupt();
        }

        public void pause() {

        }
    }

}
