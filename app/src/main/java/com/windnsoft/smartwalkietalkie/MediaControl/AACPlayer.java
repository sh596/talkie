package com.windnsoft.smartwalkietalkie.MediaControl;

import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaFormat;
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
import java.util.concurrent.atomic.AtomicReference;

public class AACPlayer implements AudioPlayer {

    // AtomicReference로 변경 - 락 없이 안전한 참조
    private final AtomicReference<AudioTrack> audioTrackRef = new AtomicReference<>();
    public AudioTrack callAudioTrack;
    private final AtomicReference<MediaCodec> decoderRef = new AtomicReference<>();
    private volatile PlayerState state;  // volatile로 변경
    InputStream inputStream;

    float audioTrackVolume = 1;
    PlayThread playThread;
    int pcmErrorCounter = 0;

    // 초기화 중인지 표시 (중복 초기화 방지)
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

    public void initAudioTrack() {
        // 중복 초기화 방지
        if (isInitializingAudioTrack) {
            return;
        }

        isInitializingAudioTrack = true;
        try {
            AudioTrack oldTrack = audioTrackRef.get();
            if (oldTrack != null) {
                try {
                    if (oldTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                        oldTrack.stop();
                    }
                    oldTrack.release();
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

            // 버퍼 크기 최소화 (딜레이 감소)
            AudioTrack newTrack = new AudioTrack(
                    streamType,
                    config.samplerate,
                    config.outChannels,
                    config.encording,
                    minSize,  // 최소 버퍼만 사용
                    AudioTrack.MODE_STREAM
            );


            if (newTrack.getState() != AudioTrack.STATE_INITIALIZED) {
                WsLog.e("AudioTrack initialization failed");
                newTrack.release();
                return;
            }

            newTrack.play();
            audioTrackRef.set(newTrack);
            setVolume(audioTrackVolume);

        } catch (Exception e) {
            WsLog.e("Exception in initAudioTrack: " + e.getMessage());
            e.printStackTrace();
        } finally {
            isInitializingAudioTrack = false;
        }
    }

    private boolean initDecoder() throws IOException {
        if (isInitializingDecoder) {
            return false;
        }

        isInitializingDecoder = true;
        try {
            MediaCodec oldDecoder = decoderRef.get();
            if (oldDecoder != null) {
                try {
                    oldDecoder.stop();
                } catch (Exception e) {
                    // Ignore
                }
                oldDecoder.release();
            }

            AACConfig config = new AACConfig();
            MediaFormat format = makeAACCodecSpecificData(config.profile, config.samplerate, config.channels);

            if (format == null) {
                WsLog.e("Failed to create MediaFormat");
                return false;
            }

            format.setInteger(MediaFormat.KEY_IS_ADTS, 0);
            // 낮은 지연시간 모드 활성화
            format.setInteger(MediaFormat.KEY_PRIORITY, 0);  // 최고 우선순위

            MediaCodec newDecoder = MediaCodec.createDecoderByType(config.mime);
            newDecoder.configure(format, null, null, 0);
            decoderRef.set(newDecoder);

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
                AudioTrack track = audioTrackRef.get();
                if (track != null) {
                    WsLog.i("///audiotrack state:" + track.getState());
                }
            }
        }.start();
    }

    public void writePCMData(short[] pcmData, int amountToRead) {
        if (pcmData != null && amountToRead > 0 && isPlaying()) {
            AudioTrack track = audioTrackRef.get();
            if (track != null) {
                try {
                    if (track.getState() == AudioTrack.STATE_INITIALIZED) {
                        int written = track.write(pcmData, 0, amountToRead);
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

    public synchronized boolean isPlaying() {
        return state == PlayerState.PLAYING;
    }

    public void setVolume(double volume) {
        setVolume((float) volume);
    }

    public void setVolume(float volume) {
        boolean useMediaVolume = SharedPreferencesCache.getPreference().useMediaVolume;
        if (useMediaVolume)
            this.audioTrackVolume = 4 * volume;
        else
            this.audioTrackVolume = 2 * volume;

        AudioTrack track = audioTrackRef.get();
        if (track == null) {
            initAudioTrack();
        } else {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    track.setVolume(audioTrackVolume);
                } else {
                    track.setStereoVolume(audioTrackVolume, audioTrackVolume);
                }
            } catch (Exception e) {
                WsLog.e("Exception in setVolume: " + e.getMessage());
            }
        }
    }

    public void startPlay(final InputStream inputStream) {
        MediaCodec decoder = decoderRef.get();
        if (decoder == null) {
            try {
                AACConfig config = new AACConfig();
                int minSize = AudioTrack.getMinBufferSize(config.samplerate, config.audioOutChannels, config.auidoEncording);

                initDecoder();
                decoder = decoderRef.get();

                try {
                    if (decoder != null) {
                        decoder.start();
                    }
                } catch (IllegalStateException e) {
                    ExecutorService executor = Executors.newSingleThreadExecutor();
                    executor.execute(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                TimeUnit.SECONDS.sleep(1);
                                MediaCodec dec = decoderRef.get();
                                if (dec != null) {
                                    dec.start();
                                }
                            } catch (Exception e1) {
                                e1.printStackTrace();
                            }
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
            if (audioTrackRef.get() != null || playThread != null)
                releasePlayer();
            initAudioTrack();
        }

        if (playThread != null && playThread.isRunning()) {
            if (state == PlayerState.PAUSED) {
                playThread.resumePlay();
                return;
            } else {
                AudioTrack track = audioTrackRef.get();
                if (track != null && track.getState() == AudioTrack.STATE_INITIALIZED) {
                    track.play();
                }
                state = PlayerState.PLAYING;
                return;
            }
        }

        this.inputStream = inputStream;
        WsLog.w("start Player");

        AudioTrack track = audioTrackRef.get();
        if (track == null) {
            initAudioTrack();
        } else if (track.getState() == AudioTrack.STATE_INITIALIZED) {
            track.play();
        }

        state = PlayerState.PLAYING;

        playThread = new PlayThread();
        playThread.setPriority(Thread.MAX_PRIORITY - 1);
        playThread.setDaemon(true);
        playThread.start();
    }

    public void stopPlay() {
        state = PlayerState.STOPPED;

        if (playThread != null) {
            playThread.stopRun();
            playThread = null;
        }

        AudioTrack track = audioTrackRef.get();
        if (track != null) {
            try {
                if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop();
                }
            } catch (Exception e) {
                WsLog.e("Exception in stopPlay: " + e.getMessage());
            }
        }

        MediaCodec decoder = decoderRef.get();
        if (decoder != null) {
            try {
                decoder.stop();
            } catch (Exception e) {
                // Ignore
            }
            decoder.release();
            decoderRef.set(null);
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
        state = PlayerState.STOPPED;

        if (playThread != null) {
            playThread.stopRun();
            playThread = null;
        }

        AudioTrack track = audioTrackRef.getAndSet(null);
        if (track != null) {
            try {
                if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop();
                }
                track.release();
            } catch (Exception e) {
                WsLog.e("Exception in releasePlayer audioTrack: " + e.getMessage());
            }
        }

        MediaCodec decoder = decoderRef.getAndSet(null);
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
        }
    }

    @Override
    public AudioTrack getPlayer() {
        return audioTrackRef.get();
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

            MediaCodec decoder = decoderRef.get();
            if (decoder == null) {
                WsLog.e("Decoder is null in PlayThread");
                return;
            }

            inputBuffers = decoder.getInputBuffers();
            outputBuffers = decoder.getOutputBuffers();

            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int timeoutUs = 0;  // 타임아웃 제거 (즉시 처리)

            isRunning = true;

            while (isRunning && !interrupted()) {
                try {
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

                    decoder = decoderRef.get();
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
                                AudioTrack track = audioTrackRef.get();
                                if (track != null && track.getState() == AudioTrack.STATE_INITIALIZED) {
                                    track.setPlaybackRate(format.getInteger(MediaFormat.KEY_SAMPLE_RATE));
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

                                        // 락 없이 빠르게 처리
                                        AudioTrack audioTrack = audioTrackRef.get();
                                        if (audioTrack != null && audioTrack.getState() == AudioTrack.STATE_INITIALIZED) {
                                            try {
                                                // *** 수정된 write 호출 ***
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

                                    try {
                                        decoder = decoderRef.get();
                                        if (decoder != null) {
                                            decoder.releaseOutputBuffer(outIndex, false);
                                        }
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                    }

                                    decoder = decoderRef.get();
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
                        MediaCodec dec = decoderRef.get();
                        if (dec != null) {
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

                MediaCodec decoder = decoderRef.get();
                if (decoder != null) {
                    try {
                        decoder.reset();
                        decoder.release();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    decoderRef.set(null);
                }

                try {
                    Thread.sleep(500);
                    initDecoder();

                    decoder = decoderRef.get();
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
                MediaCodec decoder = decoderRef.get();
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

            AudioTrack track = audioTrackRef.get();
            if (track != null) {
                try {
                    track.flush();
                } catch (Exception e) {
                    WsLog.e("Exception in pausePlay: " + e.getMessage());
                }
            }
        }

        public void resumePlay() {
            try {
                MediaCodec decoder = decoderRef.get();
                if (decoder == null) {
                    initDecoder();
                    decoder = decoderRef.get();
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