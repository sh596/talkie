package com.windnsoft.smartwalkietalkie.MediaControl;

import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaFormat;
import android.media.audiofx.LoudnessEnhancer;
import android.os.Build;
import android.os.Process;
import android.util.Log;

import com.windnsoft.smartwalkietalkie.Bluetooth.BluetoothManager;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.WsLog;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class AACPlayer implements AudioPlayer {

    private final Object audioTrackLock = new Object();
    private AudioTrack audioTrack;
    public AudioTrack callAudioTrack;
    private MediaCodec decoder;
    private volatile PlayerState state;
    InputStream inputStream;
    private LoudnessEnhancer loudnessEnhancer;
    float audioTrackVolume = 1;
    PlayThread playThread;
    int pcmErrorCounter = 0;
    private volatile boolean isInitializingAudioTrack = false;
    private volatile boolean isInitializingDecoder = false;

    public enum PlayerState {
        PLAYING, STOPPED, READING_HEADER, BUFFERING, PAUSED
    }

    static AACPlayer instence;

    public static AACPlayer instence() {
        if (instence == null)
            instence = new AACPlayer();
        return instence;
    }
    public void initAudio(){
        if (AACPlayer.instence().getPlayer() == null) {
            AACPlayer.instence().initAudioTrack();
        }
        if (!AACPlayer.instence().isPlaying()) {
            AACPlayer.instence().stopPlay();
        }
        if (AACPlayer.instence().getPlayer() == null) {
            Log.e("AACPlayer", "AudioTrack initialization failed!");
        }
    }
    public void initAudioTrack() {
        if (isInitializingAudioTrack) {
            return;
        }

        synchronized (audioTrackLock) {
            isInitializingAudioTrack = true;
            try {
                if (audioTrack != null) {
                    try {
                        if (audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                            audioTrack.stop();
                        }
                        audioTrack.release();
                    } catch (Exception e) {
                        WsLog.e("Error releasing old audioTrack: " + e.getMessage());
                    }
                }

                AudioConfig config = new AudioConfig();
                int minSize = AudioTrack.getMinBufferSize(config.samplerate, config.outChannels, config.encording);

                if (minSize == AudioTrack.ERROR_BAD_VALUE || minSize == AudioTrack.ERROR) {
                    WsLog.e("Invalid AudioTrack parameters");
                    return;
                }

                int streamType = SharedPreferencesCache.getPreference().useMediaVolume
                        ? AudioManager.STREAM_MUSIC
                        : AudioManager.STREAM_VOICE_CALL;

                audioTrack = new AudioTrack(
                        streamType,
                        config.samplerate,
                        config.outChannels,
                        config.encording,
                        minSize,
                        AudioTrack.MODE_STREAM
                );
                loudnessEnhancer = new LoudnessEnhancer(audioTrack.getAudioSessionId());
                loudnessEnhancer.setTargetGain(600);
                loudnessEnhancer.setEnabled(true);


                if (audioTrack.getState() != AudioTrack.STATE_INITIALIZED) {
                    WsLog.e("AudioTrack initialization failed");
                    audioTrack.release();
                    audioTrack = null;
                    return;
                }

                audioTrack.play();
                setVolume(audioTrackVolume);

            } catch (Exception e) {
                WsLog.e("Exception in initAudioTrack: " + e.getMessage());
                e.printStackTrace();
            } finally {
                isInitializingAudioTrack = false;
            }
        }
    }

    private boolean initDecoder() throws IOException {
        if (isInitializingDecoder) {
            return false;
        }

        isInitializingDecoder = true;
        try {
            if (decoder != null) {
                try {
                    decoder.stop();
                } catch (Exception e) {
                    // Ignore
                }
                decoder.release();
            }

            AACConfig config = new AACConfig();
            MediaFormat format = makeAACCodecSpecificData(config.profile, config.samplerate, config.channels);

            if (format == null) {
                WsLog.e("Failed to create MediaFormat");
                return false;
            }

            format.setInteger(MediaFormat.KEY_IS_ADTS, 0);
            format.setInteger(MediaFormat.KEY_PRIORITY, 0);

            decoder = MediaCodec.createDecoderByType(config.mime);
            decoder.configure(format, null, null, 0);

            return true;
        } catch (Exception e) {
            WsLog.e("Exception in initDecoder: " + e.getMessage());
            e.printStackTrace();
            return false;
        } finally {
            isInitializingDecoder = false;
        }
    }

    private MediaFormat makeAACCodecSpecificData(int audioProfile, int sampleRate, int channelConfig) {
        MediaFormat format = new MediaFormat();
        format.setString(MediaFormat.KEY_MIME, "audio/mp4a-latm");
        format.setInteger(MediaFormat.KEY_SAMPLE_RATE, sampleRate);
        format.setInteger(MediaFormat.KEY_CHANNEL_COUNT, channelConfig);

        int samplingFreq[] = {
                96000, 88200, 64000, 48000, 44100, 32000, 24000, 22050,
                16000, 12000, 11025, 8000
        };

        int sampleIndex = -1;
        for (int i = 0; i < samplingFreq.length; ++i) {
            if (samplingFreq[i] == sampleRate) {
                Log.d("TAG", "kSamplingFreq " + samplingFreq[i] + " i : " + i);
                sampleIndex = i;
            }
        }

        if (sampleIndex == -1) {
            return null;
        }

        ByteBuffer csd = ByteBuffer.allocate(2);
        csd.put((byte) ((audioProfile << 3) | (sampleIndex >> 1)));
        csd.position(1);
        csd.put((byte) ((byte) ((sampleIndex << 7) & 0x80) | (channelConfig << 3)));
        csd.flip();
        format.setByteBuffer("csd-0", csd);

        for (int k = 0; k < csd.capacity(); ++k) {
            Log.e("TAG", "csd : " + csd.array()[k]);
        }

        return format;
    }

    public void whatchAudioTreakState() {
        new Thread() {
            public void run() {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                synchronized (audioTrackLock) {
                    if (audioTrack != null) {
                        WsLog.i("///audiotrack state:" + audioTrack.getState());
                    }
                }
            }
        }.start();
    }

    public void writePCMData(short[] pcmData, int amountToRead) {
        if (pcmData != null && amountToRead > 0 && isPlaying()) {
            synchronized (audioTrackLock) {
                if (audioTrack != null) {
                    try {
                        if (audioTrack.getState() == AudioTrack.STATE_INITIALIZED) {
                            int written = audioTrack.write(pcmData, 0, amountToRead);
                            if (written < 0) {
                                WsLog.e("AudioTrack write error: " + written);
                            }
                        }
                    } catch (Exception e) {
                        WsLog.e("Exception in writePCMData: " + e.getMessage());
                    }
                }
            }
        }
    }

    public synchronized boolean isPlaying() {
        return state == PlayerState.PLAYING;
    }

    public void setVolume(double volume) {
        setVolume((float) volume);
    }

    public void setVolume(float volume) {
        synchronized (audioTrackLock) {
            this.audioTrackVolume = volume;

            if (audioTrack == null) {
                initAudioTrack();
            } else {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        audioTrack.setVolume(audioTrackVolume);
                    } else {
                        audioTrack.setStereoVolume(audioTrackVolume, audioTrackVolume);
                    }
                } catch (Exception e) {
                    WsLog.e("Exception in setVolume: " + e.getMessage());
                }
            }
        }
    }

    public void startPlay(final InputStream inputStream) {
        synchronized (audioTrackLock) {
            if (decoder == null) {
                try {
                    initDecoder();
                    try {
                        if (decoder != null) {
                            decoder.start();
                        }
                    } catch (IllegalStateException e) {
                        ExecutorService executor = Executors.newSingleThreadExecutor();
                        executor.execute(() -> {
                            try {
                                TimeUnit.SECONDS.sleep(1);
                                if (decoder != null) {
                                    decoder.start();
                                }
                            } catch (Exception e1) {
                                e1.printStackTrace();
                            }
                        });
                        e.printStackTrace();
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }

            if (BluetoothManager.btInstance().bBluetoothStateChanged) {
                BluetoothManager.btInstance().bBluetoothStateChanged = false;
                if (audioTrack != null || playThread != null)
                    releasePlayer();
                initAudioTrack();
            }

            if (playThread != null && playThread.isRunning()) {
                if (state == PlayerState.PAUSED) {
                    playThread.resumePlay();
                    return;
                } else {
                    if (audioTrack != null && audioTrack.getState() == AudioTrack.STATE_INITIALIZED) {
                        audioTrack.play();
                    }
                    state = PlayerState.PLAYING;
                    return;
                }
            }

            this.inputStream = inputStream;
            WsLog.w("start Player");

            if (audioTrack == null) {
                initAudioTrack();
            } else if (audioTrack.getState() == AudioTrack.STATE_INITIALIZED) {
                audioTrack.play();
            }

            state = PlayerState.PLAYING;

            playThread = new PlayThread();
            playThread.setPriority(Thread.MAX_PRIORITY - 1);
            playThread.setDaemon(true);
            playThread.start();
        }
    }

    public void stopPlay() {
        synchronized (audioTrackLock) {
            state = PlayerState.STOPPED;

            if (playThread != null) {
                playThread.stopRun();
                try {
                    playThread.join(500); // Wait for thread to finish
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                playThread = null;
            }

            if (audioTrack != null) {
                try {
                    if (audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                        audioTrack.stop();
                    }
                } catch (Exception e) {
                    WsLog.e("Exception in stopPlay: " + e.getMessage());
                }
            }

            if (decoder != null) {
                try {
                    decoder.stop();
                } catch (Exception e) {
                    // Ignore
                }
                decoder.release();
                decoder = null;
            }
        }
    }

    public void pausePlay() {
        if (playThread != null)
            playThread.pausePlay();
    }

    public synchronized boolean isStopped() {
        return state == PlayerState.STOPPED;
    }

    @Override
    public void releasePlayer() {
        synchronized (audioTrackLock) {

            state = PlayerState.STOPPED;

            if (playThread != null) {
                playThread.stopRun();
                try {
                    playThread.join(500); // Wait for thread to finish
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                playThread = null;
            }

            if (loudnessEnhancer != null) {
                try {
                    loudnessEnhancer.setEnabled(false);
                    loudnessEnhancer.release();
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    loudnessEnhancer = null;
                }
            }
            if (audioTrack != null) {
                try {
                    if (audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                        audioTrack.stop();
                    }
                    audioTrack.release();
                } catch (Exception e) {
                    WsLog.e("Exception in releasePlayer audioTrack: " + e.getMessage());
                }
                audioTrack = null;
            }

            if (decoder != null) {
                try {
                    decoder.stop();
                } catch (Exception e) {
                    // Ignore
                }
                try {
                    decoder.release();
                } catch (Exception e) {
                    WsLog.e("Exception in releasePlayer decoder: " + e.getMessage());
                }
                decoder = null;
            }
        }
    }

    @Override
    public AudioTrack getPlayer() {
        synchronized (audioTrackLock) {
            return audioTrack;
        }
    }

    class PlayThread extends Thread {
        volatile boolean isRunning = false;
        ByteBuffer[] inputBuffers;
        ByteBuffer[] outputBuffers;

        @Override
        public void run() {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);

            state = PlayerState.PLAYING;

            byte[] recieveBuffer = new byte[4096];

            ByteBuffer inputBuffer;
            ByteBuffer outputBuffer;

            MediaCodec currentDecoder = AACPlayer.this.decoder;

            if (currentDecoder == null) {
                WsLog.e("Decoder is null in PlayThread");
                return;
            }

            inputBuffers = currentDecoder.getInputBuffers();
            outputBuffers = currentDecoder.getOutputBuffers();

            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int timeoutUs = 0;

            isRunning = true;

            while (isRunning && !interrupted()) {
                try {
                    currentDecoder = AACPlayer.this.decoder;
                    if (currentDecoder == null) {
                        WsLog.e("Decoder became null via stopPlay");
                        break;
                    }
                    int bytesRead = inputStream.read(recieveBuffer);
                    if (bytesRead == -1) {
                        WsLog.e("bytesRead:-1");
                        inputStream.close();
                        stopPlay();
                        break;
                    }

                    if (state == PlayerState.PAUSED) {
                        try {
                            Thread.sleep(300);
                        } catch (InterruptedException e) {
                            // Ignore
                        }
                        continue;
                    }

                    WsLog.i("recieved:" + bytesRead);

                    if (decoder == null) {
                        WsLog.e("Decoder became null during playback");
                        break;
                    }

                    int inIndex = decoder.dequeueInputBuffer(timeoutUs);
                    if (inIndex >= 0) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            inputBuffer = decoder.getInputBuffer(inIndex);
                        } else {
                            inputBuffer = inputBuffers[inIndex];
                        }

                        if (inputBuffer != null) {
                            inputBuffer.clear();
                            inputBuffer.put(recieveBuffer, 0, bytesRead);
                            inputBuffer.flip();

                            if (bytesRead < 0) {
                                Log.d("DecodeActivity", "InputBuffer BUFFER_FLAG_END_OF_STREAM");
                                decoder.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            } else {
                                decoder.queueInputBuffer(inIndex, 0, bytesRead, 0, 0);
                            }
                        }

                        int outIndex = decoder.dequeueOutputBuffer(info, timeoutUs);

                        switch (outIndex) {
                            case MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED:
                                WsLog.d("INFO_OUTPUT_BUFFERS_CHANGED");
                                outputBuffers = decoder.getOutputBuffers();
                                break;

                            case MediaCodec.INFO_OUTPUT_FORMAT_CHANGED:
                                MediaFormat format = decoder.getOutputFormat();
                                WsLog.d("New format: " + format);
                                synchronized (audioTrackLock) {
                                    if (audioTrack != null && audioTrack.getState() == AudioTrack.STATE_INITIALIZED) {
                                        audioTrack.setPlaybackRate(format.getInteger(MediaFormat.KEY_SAMPLE_RATE));
                                    }
                                }
                                break;

                            case MediaCodec.INFO_TRY_AGAIN_LATER:
                                WsLog.w("dequeueOutputBuffer timed out!");
                                break;

                            default:
                                while (outIndex >= 0) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                                        outputBuffer = decoder.getOutputBuffer(outIndex);
                                    } else {
                                        outputBuffer = outputBuffers[outIndex];
                                    }

                                    if (outputBuffer != null) {
                                        final byte[] chunk = new byte[info.size];
                                        outputBuffer.get(chunk);
                                        outputBuffer.clear();

                                        synchronized (audioTrackLock) {
                                            if (audioTrack != null && audioTrack.getState() == AudioTrack.STATE_INITIALIZED) {
                                                try {
                                                    int written = audioTrack.write(chunk, 0, info.size, AudioTrack.WRITE_NON_BLOCKING);

                                                    if (written < 0) {
                                                        WsLog.e("AudioTrack write error: " + written);
                                                        if (written == AudioTrack.ERROR_DEAD_OBJECT) {
                                                            initAudioTrack();
                                                        }
                                                    }
                                                } catch (Exception e) {
                                                    WsLog.e("Exception writing to audioTrack: " + e.getMessage());
                                                }
                                            }
                                        }
                                    }

                                    try {
                                        if (decoder != null) {
                                            decoder.releaseOutputBuffer(outIndex, false);
                                        }
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                    }

                                    if (decoder != null) {
                                        outIndex = decoder.dequeueOutputBuffer(info, timeoutUs);
                                        WsLog.i("outIndex 2nd:" + outIndex);
                                    } else {
                                        break;
                                    }
                                }
                                break;
                        }

                        if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            Log.d("DecodeActivity", "OutputBuffer BUFFER_FLAG_END_OF_STREAM");
                            break;
                        }
                    }

                } catch (IllegalStateException e) {
                    e.printStackTrace();
                    if (isRunning) {
                        if (decoder != null) {
                            resetDecoder();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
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

        public void resetDecoder() {
            if (state != PlayerState.PLAYING)
                return;

            WsLog.e("reset decoder");

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                state = PlayerState.PAUSED;

                if (decoder != null) {
                    try {
                        decoder.reset();
                        decoder.release();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    decoder = null;
                }

                try {
                    Thread.sleep(500);
                    initDecoder();

                    if (decoder != null) {
                        decoder.start();
                    }

                    Thread.sleep(1000);
                } catch (InterruptedException ei) {
                    return;
                } catch (Exception e) {
                    e.printStackTrace();
                }

                state = PlayerState.PLAYING;
            } else {
                isRunning = false;
                BaseApplication.restartApp();
            }
        }

        public void clearBuffers() {
            try {
                if (decoder != null) {
                    decoder.flush();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        public void pausePlay() {
            state = PlayerState.PAUSED;
            clearBuffers();

            synchronized (audioTrackLock) {
                if (audioTrack != null) {
                    try {
                        audioTrack.flush();
                    } catch (Exception e) {
                        WsLog.e("Exception in pausePlay: " + e.getMessage());
                    }
                }
            }
        }

        public void resumePlay() {
            try {
                if (decoder == null) {
                    initDecoder();
                }
                if (decoder != null) {
                    decoder.start();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            state = PlayerState.PLAYING;
        }
    }
}
