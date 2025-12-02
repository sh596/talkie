package com.windnsoft.smartwalkietalkie.MediaControl;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaRecorder;
import android.os.Process;
import android.util.Log;

import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.SocketControl.OperaterCode;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class AacMediaController implements AudioRecorder, AudioPlayer {
    private String Tag = "Windn-AacClass";

    private AudioRecord audioRecord;
    private AudioTrack audioTrack;

    private MediaCodec encoder;
    private MediaCodec decoder;

    private int recorderState;
    private int playerState;

    private boolean isRecording = false;
    private boolean isPlaying = false;

    static final int PcmSamplerate = 44100;
    double volume =1;

    EncodeConfig config;

    public static AacMediaController instence = new AacMediaController();

    public static AacMediaController instence() {
        return instence;
    }


    private AacMediaController() {
        config = new EncodeConfig();
    }

    // 스레드에서 실행하자.
    public void startRecord(final OutputStream outputStream) {
        if (isRecording) {
            stopRecord();
        }

        if (encoder == null) {
            try {
                setEncoder();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (config == null) config = new EncodeConfig();

        isRecording = true;
        new Thread() {
            public void run() {
                try {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);

                    final int minBufferSize = AudioRecord.getMinBufferSize(44100, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);

                    audioRecord = new AudioRecord(
                            MediaRecorder.AudioSource.MIC, PcmSamplerate,
                            AudioFormat.CHANNEL_IN_MONO,
                            AudioFormat.ENCODING_PCM_16BIT, minBufferSize+200);

                    int read;
                    byte[] micBuffer = new byte[minBufferSize];

                    ByteBuffer[] inputBuffers;
                    ByteBuffer[] outputBuffers;

                    ByteBuffer inputBuffer;
                    ByteBuffer outputBuffer;

                    MediaCodec.BufferInfo bufferInfo;
                    int inputBufferIndex;
                    int outputBufferIndex;

                    byte[] encodedData;
                    encoder.start();
                    audioRecord.startRecording();

                    byte[] delimiter = OperaterCode.Delimiter.getBytes();

                    while (isRecording) {

                        read = audioRecord.read(micBuffer, 0, minBufferSize);
                        WsLog.i("AudioRecoder:" + read + " bytes read");
                        //------------------------

                        inputBuffers = encoder.getInputBuffers();
                        outputBuffers = encoder.getOutputBuffers();
                        inputBufferIndex = encoder.dequeueInputBuffer(-1);
                        if (inputBufferIndex >= 0) {
                            inputBuffer = inputBuffers[inputBufferIndex];
                            inputBuffer.clear();
                            inputBuffer.put(micBuffer);
                            encoder.queueInputBuffer(inputBufferIndex, 0, read, 0, 0);
                        }

                        bufferInfo = new MediaCodec.BufferInfo();
                        outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, 0);

                        while (outputBufferIndex >= 0) {
                            outputBuffer = outputBuffers[outputBufferIndex];

//                            outputBuffer.position(bufferInfo.offset);
//                            outputBuffer.limit(bufferInfo.offset + bufferInfo.size);

                            encodedData = new byte[bufferInfo.size];
                            outputBuffer.get(encodedData);


                            WsLog.i("AudioEncoder:" + bufferInfo.size + " bytes encoded");
                            byte[] comBuffer = new byte[encodedData.length + delimiter.length];
                            System.arraycopy(encodedData, 0, comBuffer, 0, encodedData.length);
                            System.arraycopy(delimiter, 0, comBuffer, encodedData.length, delimiter.length);
                            outputStream.write(comBuffer, 0, comBuffer.length);
                            outputStream.flush();

                            Log.e("Windn", "send:" + encodedData.length);

                            encoder.releaseOutputBuffer(outputBufferIndex, false);
                            outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, 0);

                        }
                        // ----------------------;

                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    if (encoder != null) {
                        encoder.stop();
                        encoder.release();
                        encoder = null;
                    }
                    if (audioRecord != null) {
                        audioRecord.stop();
                        audioRecord.release();
                        audioRecord = null;
                    }
                    isRecording = false;
                }
            }
        }.start();

    }

    public void stopRecord() {
        isRecording = false;
    }

    @Override
    public AudioRecord getRecorder() {
        return audioRecord;
    }

    @Override
    public boolean isRecording() {
        return isRecording;
    }

    boolean started = false;

    public void startPlay(final InputStream inputStream) {
        if (isPlaying) {
            audioTrack.play();
            return;
        }
        if (decoder == null || audioTrack == null) {
            try {
                setPlayer();
                setDecoder();
            } catch (IOException e) {
                e.printStackTrace();
                return;
            }
        }

        new Thread() {
            public void run() {

                int len = 1024;
                byte[] recieveBuffer = new byte[len];
                byte[] data;

                ByteBuffer[] inputBuffers;
                ByteBuffer[] outputBuffers;

                ByteBuffer inputBuffer;
                ByteBuffer outputBuffer;

                MediaCodec.BufferInfo bufferInfo;
                int inputBufferIndex;
                int outputBufferIndex;
                byte[] decodedData;
                try {
                    isPlaying = true;
                    audioTrack.play();
                    decoder.start();

                    inputBuffers = decoder.getInputBuffers();
                    outputBuffers = decoder.getOutputBuffers();

//                    BufferedInputStream bis = null;

                    while (isPlaying) {
                        try {

//                            if (bis == null)
//                                bis = new BufferedInputStream(inputStream);
                            int bytesRead = inputStream.read(recieveBuffer);
                            if (bytesRead == -1) {
                                WsLog.e("bytesRead:-1");
                                inputStream.close();
                                stopPlay();
                                break;
                            }

                            WsLog.w("recieved:" + len + "//\n" + java.util.Arrays.toString(recieveBuffer).replace("\r", ""));

                            if (!started) {
                                started = true;
                            }


//                            data = new byte[recieveBuffer.length];
//                            System.arraycopy(recieveBuffer, 0, data, 0, recieveBuffer.length);
//                            //===========
//                            inputBufferIndex = decoder.dequeueInputBuffer(-1);
//                            if (inputBufferIndex >= 0) {
//
//                                inputBuffer = inputBuffers[inputBufferIndex];
//                                inputBuffer.clear();
//
//                                inputBuffer.put(data);
//
//                                decoder.queueInputBuffer(inputBufferIndex, 0, data.length, 0, 0);
//                            }
//
//                            bufferInfo = new MediaCodec.BufferInfo();
//                            outputBufferIndex = decoder.dequeueOutputBuffer(bufferInfo, 0);
//
//                            while (outputBufferIndex >= 0) {
//                                outputBuffer = outputBuffers[outputBufferIndex];
//
//                                outputBuffer.position(bufferInfo.offset);
//                                outputBuffer.limit(bufferInfo.offset + bufferInfo.size);
//
//                                decodedData = new byte[bufferInfo.size];
//                                outputBuffer.get(decodedData);
//
//                                //  Log.d("AudioDecoder", outData.length + " bytes decoded");
//
////                                writePCMData(decodedData, decodedData.length);
//                                WsLog.v("input:" + len + "//\n" + java.util.Arrays.toString(decodedData).replace("\r", ""));
//                                synchronized (this) {
//                                    audioTrack.write(decodedData, 0, decodedData.length);
//                                }
//                                decoder.releaseOutputBuffer(outputBufferIndex, false);
//                                outputBufferIndex = decoder.dequeueOutputBuffer(bufferInfo, 0);
//
//                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    decoder.stop();
//                    decoder.flush();
                    audioTrack.stop();
                    isPlaying = false;
                }
            }
        }.start();

    }

    public synchronized void writePCMData(short[] pcmData, int amountToRead) {
        //If we received data and are playing, write to the audio track
//        if (audioTrack.getState() != AudioTrack.PLAYSTATE_PLAYING) {
//            initAudioTrack();
//        }
        if (pcmData != null && amountToRead > 0 && audioTrack != null && isPlaying()) {
            audioTrack.write(pcmData, 0, amountToRead);
        }
    }

    public void stopPlay() {
        isPlaying = false;
    }

    @Override
    public void releasePlayer() {

    }

    protected void finish() {

        audioRecord.release();
        audioTrack.release();
        encoder.release();
        decoder.release();
    }

    private boolean setPlayer() {
        try {
            int sampleRate = config.sampleRate;
            int minBufferSize = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
            );

            // 🎯 통화용 오디오 경로 지정 (Bluetooth SCO 지원)
            boolean useMediaVolume = SharedPreferencesCache.getPreference().useMediaVolume;
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(useMediaVolume ? AudioAttributes.USAGE_MEDIA : AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(useMediaVolume ? AudioAttributes.CONTENT_TYPE_MUSIC : AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build();
            AudioManager am = (AudioManager) BaseApplication.getApplication().getSystemService(BaseApplication.getApplication().AUDIO_SERVICE);
            Log.d("AUDIO_DEBUG", "mode=" + am.getMode());
            AudioFormat format = new AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build();

            audioTrack = new AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(minBufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();

            if (audioTrack.getState() == AudioTrack.STATE_INITIALIZED) {
                return true;
            } else {
                Log.e("AudioTrack", "Failed to initialize AudioTrack");
                return false;
            }

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }


    private boolean setEncoder() throws IOException {
        encoder = MediaCodec.createEncoderByType("audio/mp4a-latm");
        MediaFormat format = new MediaFormat();
        format.setString(MediaFormat.KEY_MIME, "audio/mp4a-latm");
        format.setInteger(MediaFormat.KEY_CHANNEL_COUNT, config.channels);
        format.setInteger(MediaFormat.KEY_SAMPLE_RATE, config.sampleRate);
        format.setInteger(MediaFormat.KEY_BIT_RATE, config.bitrate * 1024);//AAC-HE kbps
        format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);

        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        return true;
    }

    private boolean setDecoder() throws IOException {
        decoder = MediaCodec.createDecoderByType("audio/mp4a-latm");
        MediaFormat format = new MediaFormat();
        format.setString(MediaFormat.KEY_MIME, "audio/mp4a-latm");
        format.setInteger(MediaFormat.KEY_CHANNEL_COUNT, config.channels);
        format.setInteger(MediaFormat.KEY_SAMPLE_RATE, config.sampleRate);
        format.setInteger(MediaFormat.KEY_BIT_RATE, config.bitrate * 1024);//AAC-HE kbps
        format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
//        byte[] bytes = new byte[]{(byte) 0x12, (byte)0x12};
//        ByteBuffer bb = ByteBuffer.wrap(bytes);
//        format.setByteBuffer("csd-0", bb);
        decoder.configure(format, null, null, 0);

        return true;
    }

    int findAudioRecorder() {
        int bufferSize;
        for (int rate : new int[]{44100}) {
            try {
                Log.v("=====Attempting rate ", rate + "Hz, bits: " + config.audioFormat + ", channel: " + config.channelConfig);
                bufferSize = AudioRecord.getMinBufferSize(rate, config.channelConfig, config.audioFormat) + 512;
                if (bufferSize != AudioRecord.ERROR_BAD_VALUE) {
                    // check if we can instantiate and have a success
                    audioRecord = new AudioRecord(MediaRecorder.AudioSource.MIC, rate, config.channelConfig, config.audioFormat, bufferSize);
                    if (audioRecord.getState() == AudioRecord.STATE_INITIALIZED) {
                        Log.v("===========final rate ", rate + "Hz, bits: " + config.audioFormat + ", channel: " + config.channelConfig);
                        return rate;
                    }
                }
            } catch (Exception e) {
                Log.v("error", "" + rate);
            }
        }
        return -1;
    }


    @Override
    public AudioTrack getPlayer() {
        return audioTrack;
    }

    @Override
    public boolean isPlaying() {
        return isPlaying;
    }

    public void setVolume(double volume) {
        this.volume = volume;
    }

    public void pauseRecord(){
        recorderState = AudioRecorder.State_Paused;
//        stopRecord();
    }

    public void pausePlay(){
        playerState = AudioPlayer.State_Paused;

//        stopPlay();
    }

//    public void init(InputStream in, OutputStream out) throws IOException {
//        this.inputStream = in;
//        this.outputStream = out;
//
//        int rate = setRecorder();
//        if (rate != -1) {
//            Log.v("=========media ", "ready: " + config.sampleRate);
//            Log.v("=========media channel ", "ready: " + config.channelConfig);
//
//            boolean encoderReady = setEncoder();
//            Log.v("=========encoder ", "ready: " + encoderReady);
//            if (encoderReady) {
//                boolean decoderReady = setDecoder();
//                Log.v("=========decoder ", "ready: " + decoderReady);
//                if (decoderReady) {
//                    Log.d("=======bufferSize======", "" + bufferSize);
//                    try {
//                        setPlayer(rate);
//
//                    } catch (Exception e) {
//                        e.printStackTrace();
//                    }
//
//
//                }
//
//            }
//        }
//    }


}