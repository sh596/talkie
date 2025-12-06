package com.windnsoft.smartwalkietalkie.MediaControl;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaCodec;
import android.media.MediaFormat;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.Process;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.SocketControl.OperaterCode;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class AACRecorder implements AudioRecorder {

    private int state;

    private Handler mHandler;
    public static final int MSG_REC_STARTED = 1000;
    public static final int MSG_REC_STOPPED = 1001;
    public static final int MSG_ERROR_GET_MIN_BUFFERSIZE = 1002;
    public static final int MSG_ERROR_REC_START = 1004;
    public static final int MSG_ERROR_AUDIO_RECORD = 1005;
    public static final int MSG_ERROR_AUDIO_ENCODE = 1006;
    public static final int MSG_ERROR_STREAM_INIT = 1007;
    public static final int MSG_ERROR_CLOSE_STREAM = 1008;

    AudioRecord audioRecord;
    RecordThread recordThread;
    private MediaCodec encoder;


    private static AACRecorder instence = new AACRecorder();

    static public AACRecorder instence() {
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

        recordThread = new RecordThread(outputStream);
        recordThread.setPriority(Thread.MAX_PRIORITY);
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
        if (audioRecord != null && audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING)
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

    private int initAudioRecord() {
        AACConfig config = new AACConfig();

        int minBufferSize = AudioRecord.getMinBufferSize(
                config.samplerate,
                config.audioInChannels,
                config.auidoEncording
        );

        if (minBufferSize < 0) {
            if (mHandler != null) {
                mHandler.sendEmptyMessage(MSG_ERROR_GET_MIN_BUFFERSIZE);
            }
            return -1;
        }

        try {
            initEncoder();
        } catch (IOException e) {
            e.printStackTrace();
            return -1;
        }

        int recordingSize = (int) (minBufferSize * GlobalVars.EncodeBuffersizeMultiplier);
        boolean useMediaVolume = SharedPreferencesCache.getPreference().useMediaVolume;

        AudioRecord.Builder builder = new AudioRecord.Builder()
                .setAudioSource(
                        useMediaVolume ? MediaRecorder.AudioSource.MIC : MediaRecorder.AudioSource.VOICE_COMMUNICATION) // 핵심 포인트!
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(config.auidoEncording)
                        .setSampleRate(config.samplerate)
                        .setChannelMask(config.audioInChannels)
                        .build())
                .setBufferSizeInBytes(recordingSize + 10);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            builder.setContext(BaseApplication.getApplication().getApplicationContext()); // API 33+에서 필요할 수 있음
        }

        if (ActivityCompat.checkSelfPermission(BaseApplication.getApplication().getApplicationContext(), Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return -1;
        }

        audioRecord = builder.build();

        try {
            audioRecord.startRecording();
        } catch (IllegalStateException e) {
            if (mHandler != null) {
                mHandler.sendEmptyMessage(MSG_ERROR_REC_START);
            }
            return -1;
        }

        return recordingSize;
    }

    private boolean initEncoder() throws IOException {
        AACConfig config = new AACConfig();
        encoder = MediaCodec.createEncoderByType(config.encoderType);

        MediaFormat format = new MediaFormat();
        format.setString(MediaFormat.KEY_MIME, config.mime);
        format.setInteger(MediaFormat.KEY_CHANNEL_COUNT, config.channels);
        format.setInteger(MediaFormat.KEY_SAMPLE_RATE, config.samplerate);
        format.setInteger(MediaFormat.KEY_BIT_RATE, config.bitrate);
        format.setInteger(MediaFormat.KEY_AAC_PROFILE, config.profile);

//        MediaFormat format = MediaFormat.createAudioFormat(config.encoderType, config.bitrate, config.channels);
//        format.setInteger(MediaFormat.KEY_BIT_RATE, config.bitrate);
//        format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, minBufSize);

        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        return true;
    }


    class RecordThread extends Thread {

        boolean isRun = false;
        OutputStream outputStream;
        byte[] packetData = new byte[1024];
        int maxPacketSize = 120;
        int packetSize = 0;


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
//            short[] recordBuffer = new short[(short) (PcmSamplerate * (16 / 8) * 1 * 1)]; // SampleRate[Hz] * 16bit * Mono * 5sec

            int recordingSize = initAudioRecord();
            if (recordingSize < 0) {
                WsLog.e("recordingSize error::" + recordingSize);
                if (mHandler != null)
                    mHandler.sendEmptyMessage(MSG_ERROR_STREAM_INIT);
            }

            byte[] micBuffer = new byte[recordingSize];

//            File f = new File(Environment.getExternalStorageDirectory(), "Download/audio_encoded.aac");
//            BufferedOutputStream fileOutputStream = null;

            try {
//                fileOutputStream = new BufferedOutputStream(new FileOutputStream(f));
//                Log.e("AudioEncoder", "outputStream initialized");

                state = AudioRecorder.State_Recording;
                isRun = true;
//                if (mHandler != null) {
//                    mHandler.sendEmptyMessage(MSG_REC_STARTED);
//                }

                int readSize;

                ByteBuffer inputBuffer;
                ByteBuffer outputBuffer;

                MediaCodec.BufferInfo bufferInfo;
                int inputBufferIndex;
                int outputBufferId;

                encoder.start();
                ByteBuffer[] inputBuffers = encoder.getInputBuffers();
                ByteBuffer[] outputBuffers = encoder.getOutputBuffers();


                while (isRun && !isInterrupted()) {
                    if (audioRecord == null || recordingSize < 0) {
                        recordingSize = initAudioRecord();
                        if (recordingSize < 0) {
                            WsLog.e("aacrecorder: recordingSize < 0");
                            if (mHandler != null)
                                mHandler.sendEmptyMessage(MSG_ERROR_REC_START);
                        }
                    }
                    if (state == AudioRecorder.State_Paused || audioRecord.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
                        try {
                            Thread.sleep(200);
                            int t = 5+2;
                        } catch (Exception e) {
                        }
                        continue;
                    }

//                    WsLog.v("audioRecord started");
                    readSize = audioRecord.read(micBuffer, 0, recordingSize);
                    if (readSize < 0) {
                        if (mHandler != null && isRun && state == State_Recording) {
                            mHandler.sendEmptyMessage(MSG_ERROR_AUDIO_RECORD);
                        }
                        //todo error audioRecord
                        WsLog.e("--- audio record end ---");
                        break;
                    } else if (readSize == 0) {
                        WsLog.w("audioRecord size:" + readSize);
                    } else {
                        //todo detect silence

/*
                        int maxAmplitude = 0;
                        int sumAmplitude = 0;
                        for (int i = 0; i < readSize; i++) {
                            maxAmplitude = Math.max(maxAmplitude, (int) micBuffer[i]);
                            sumAmplitude += Math.abs((int) micBuffer[i]);
                        }
                        int avrAmplitude = Math.round((float) sumAmplitude / (float) readSize);
                        WsLog.d("max::" + maxAmplitude + " //avr:" + avrAmplitude);
                        if (avrAmplitude > 30 && mHandler!=null) {
                            mHandler.sendEmptyMessage(11);
                        }
*/
                        try {

                            WsLog.v("AudioRecoder:" + readSize + " bytes read");
                            //------------------------

                            inputBufferIndex = encoder.dequeueInputBuffer(1000);
                            if (inputBufferIndex >= 0) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                                    inputBuffer = encoder.getInputBuffer(inputBufferIndex);
                                } else {
                                    inputBuffer = inputBuffers[inputBufferIndex];
                                }

                                inputBuffer.clear();
                                inputBuffer.put(micBuffer, 0, readSize);
                                inputBuffer.flip();
                                encoder.queueInputBuffer(inputBufferIndex, 0, readSize, 0, 0);
                            } else {
                                WsLog.e("Recoder::inputBufferIndex not ready");
//                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
//                                    encoder.reset();
//                                }
                                encoder.release();
                                encoder = null;
                                try {
//                                    Thread.sleep(500);
                                    initEncoder();
                                } catch (Exception e1) {
                                    e1.printStackTrace();
                                }
                                encoder.start();
                                continue;
                            }

                            bufferInfo = new MediaCodec.BufferInfo();
                            outputBufferId = encoder.dequeueOutputBuffer(bufferInfo, 100);
//                            WsLog.v("outputBufferId:" + outputBufferId);

                            if (outputBufferId == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED) {
                                outputBuffers = encoder.getOutputBuffers();
                            } else if (outputBufferId == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                                // Subsequent data will conform to new format.
//                            MediaFormat format = encoder.getOutputFormat();
                            }
                            while (outputBufferId >= 0 && isRun && state == State_Recording) {

                                byte[] delimiter = OperaterCode.Delimiter.getBytes();
                                int outBitsSize = bufferInfo.size;

                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                                    outputBuffer = encoder.getOutputBuffer(outputBufferId);
                                } else {
                                    outputBuffer = outputBuffers[outputBufferId];
                                }

                                outputBuffer.position(bufferInfo.offset);
                                outputBuffer.limit(bufferInfo.offset + bufferInfo.size);
                                outputBuffer.get(packetData, packetSize, outBitsSize);
                                WsLog.v("AudioEncoder:" + outBitsSize + " bytes encoded");
                                packetSize += outBitsSize;

//                                if (packetSize > maxPacketSize) {
                                try {
                                    System.arraycopy(delimiter, 0, packetData, packetSize, delimiter.length);
                                    outputStream.write(packetData, 0, packetSize + delimiter.length);
                                    outputStream.flush();
                                    WsLog.v("media send:" + (packetSize + delimiter.length));
                                } catch (Exception e) { //IOException
                                    e.printStackTrace();
                                    if (mHandler != null) {
                                        mHandler.sendEmptyMessage(MSG_ERROR_AUDIO_ENCODE);
                                    }
                                    continue;
                                }
                                packetSize = 0;
//                                }
                                outputBuffer.clear();
                                encoder.releaseOutputBuffer(outputBufferId, false);
                                outputBufferId = encoder.dequeueOutputBuffer(bufferInfo, 0);

                                /*
                                int outPacketSize = outBitsSize + 7;    // 7 is ADTS size
                                ByteBuffer outBuf = outputBuffers[outputBufferId];
                                outBuf.position(bufferInfo.offset);
                                outBuf.limit(bufferInfo.offset + outBitsSize);
                                byte[] data = new byte[outPacketSize + delimiter.length];  //space for ADTS header included
                                addADTStoPacket(data, outPacketSize);
                                outBuf.get(data, 7, outBitsSize);
                                outBuf.position(bufferInfo.offset);
                                System.arraycopy(delimiter, 0, data, outPacketSize, delimiter.length);
                                outputStream.write(data);
                                outputStream.flush();
                                WsLog.e("media send:" + (outPacketSize + delimiter.length));
                                outBuf.clear();
                                */

/*
                                // add ADTS header
                                int outBitsSize = bufferInfo.size;
                                int outPacketSize = outBitsSize + 7;    // 7 is ADTS size
                                ByteBuffer outBuf = outputBuffers[outputBufferId];
                                outBuf.position(bufferInfo.offset);
                                outBuf.limit(bufferInfo.offset + outBitsSize);
                                byte[] data = new byte[outPacketSize];  //space for ADTS header included
                                addADTStoPacket(data, outPacketSize);
                                outBuf.get(data, 7, outBitsSize);
                                outBuf.position(bufferInfo.offset);

                                fileOutputStream.write(data, 0, outPacketSize);
                                fileOutputStream.flush();
                                outBuf.clear();
*/
                            }
                        } catch (IllegalStateException e) {
                            WsLog.e("reset decoder");
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                                encoder.reset();
                            }
                            encoder.release();
                            encoder = null;
                            try {
                                Thread.sleep(500);
                                initEncoder();
                            } catch (Exception e1) {
                                e1.printStackTrace();
                            }
                            encoder.start();
                            try {
                                Thread.sleep(500);
                            } catch (Exception e2) {

                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                                inputBuffers = encoder.getInputBuffers();
                                outputBuffers = encoder.getOutputBuffers();
                            }

                        }
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            } finally {
//                if (fileOutputStream != null) {
//                    try {
//                        fileOutputStream.flush();
//                        fileOutputStream.close();
//                    } catch (IOException e) {
//                        e.printStackTrace();
//                    }
//                }

                isRun = false;

                if (encoder != null) {
                    encoder.release();
                    encoder = null;
                }
                if (audioRecord != null) {
                    audioRecord.release();
                    audioRecord = null;
                }

                state = AudioRecorder.State_Stopped;
            }

            if (mHandler != null) {
//                mHandler.sendEmptyMessage(MSG_REC_STOPPED);
            }
        }

        public void stopRun() {
            isRun = false;
            interrupt();
        }

        public void pause() {

        }
    }


    private void addADTStoPacket(byte[] packet, int packetLen) {
        int profile = 2;  //AAC LC
        //39=MediaCodecInfo.CodecProfileLevel.AACObjectELD;
        int freqIdx = 4;  //44.1KHz
        int chanCfg = 1;  //CPE

        // fill in ADTS data
        packet[0] = (byte) 0xFF;
        packet[1] = (byte) 0xF9;
        packet[2] = (byte) (((profile - 1) << 6) + (freqIdx << 2) + (chanCfg >> 2));
        packet[3] = (byte) (((chanCfg & 3) << 6) + (packetLen >> 11));
        packet[4] = (byte) ((packetLen & 0x7FF) >> 3);
        packet[5] = (byte) (((packetLen & 7) << 5) + 0x1F);
        packet[6] = (byte) 0xFC;
    }
}
