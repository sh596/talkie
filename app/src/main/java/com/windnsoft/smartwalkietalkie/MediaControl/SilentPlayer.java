package com.windnsoft.smartwalkietalkie.MediaControl;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.util.Log;

import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;

/**
 * Bluetooth SCO 연결 유지를 위한 무음(Silence) 재생 싱글톤 클래스
 * 사용법: SilentPlayer.getInstance().play();
 */
public class SilentPlayer {
    private static final String TAG = "SilentPlayer";

    // 1. volatile 키워드로 멀티스레드 가시성 확보
    private static volatile SilentPlayer instance;

    // 인스턴스 멤버 변수
    private AudioTrack audioTrack;
    private Thread workerThread;
    private volatile boolean isRunning = false;

    // 2. 생성자를 private으로 막아 외부에서 new 못하게 함
    private SilentPlayer() {
    }

    // 3. 인스턴스 반환 메서드 (Double-Checked Locking)
    public static SilentPlayer getInstance() {
        if (instance == null) {
            synchronized (SilentPlayer.class) {
                if (instance == null) {
                    instance = new SilentPlayer();
                }
            }
        }
        return instance;
    }

    /**
     * 무음 재생 시작
     */
    public synchronized void refresh(){
        stop();
        play();
    }

    public synchronized void play() {
        if (isRunning) {
            Log.w(TAG, "SilentPlayer is already running.");
            return;
        }

        Log.d(TAG, "Starting SilentPlayer (Singleton)...");
        isRunning = true;

        try {
            // SCO 표준 설정 (16kHz, Mono, 16bit)
            int sampleRate = 16000;
            int channelConfig = AudioFormat.CHANNEL_OUT_MONO;
            int encoding = AudioFormat.ENCODING_PCM_16BIT;

            int minBufferSize = AudioTrack.getMinBufferSize(sampleRate, channelConfig, encoding);
            // 버퍼가 너무 작으면 끊길 수 있으므로 약간 여유를 둠 (약 100ms)
            int bufferSize = Math.max(minBufferSize, sampleRate / 10);

            // AudioAttributes (통화용 설정)
            int usage = SharedPreferencesCache.getPreference().useMediaVolume ? AudioAttributes.USAGE_MEDIA : AudioAttributes.USAGE_VOICE_COMMUNICATION;
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build();

            AudioFormat format = new AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelConfig)
                    .setEncoding(encoding)
                    .build();

            // AudioTrack 생성
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                audioTrack = new AudioTrack.Builder()
                        .setAudioAttributes(attributes)
                        .setAudioFormat(format)
                        .setBufferSizeInBytes(bufferSize)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build();
            } else {
                // 구형 API 대응
                audioTrack = new AudioTrack(
                        android.media.AudioManager.STREAM_VOICE_CALL,
                        sampleRate,
                        channelConfig,
                        encoding,
                        bufferSize,
                        AudioTrack.MODE_STREAM
                );
            }

            // 재생 시작
            audioTrack.play();

            // 무음 데이터 전송 스레드 시작
            workerThread = new Thread(() -> {
                byte[] silentData = new byte[bufferSize]; // 0으로 초기화됨

                while (isRunning && audioTrack != null) {
                    try {
                        // blocking write
                        int ret = audioTrack.write(silentData, 0, silentData.length);
                        if (ret < 0) {
                            Log.e(TAG, "AudioTrack write error: " + ret);
                            break;
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Worker thread error", e);
                        break;
                    }
                }
            });
            workerThread.start();

        } catch (Exception e) {
            Log.e(TAG, "Failed to start SilentPlayer", e);
            stop(); // 실패 시 자원 정리
        }
    }

    /**
     * 무음 재생 중지 및 자원 해제
     */
    public synchronized void stop() {
        if (!isRunning) return;

        Log.d(TAG, "Stopping SilentPlayer...");
        isRunning = false;

        // 스레드 종료 대기
        if (workerThread != null) {
            try {
                workerThread.join(500);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            workerThread = null;
        }

        // AudioTrack 해제
        if (audioTrack != null) {
            try {
                if (audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                    audioTrack.stop();
                }
                audioTrack.release();
            } catch (Exception e) {
                Log.e(TAG, "Error releasing AudioTrack", e);
            }
            audioTrack = null;
        }
    }

    /**
     * 실행 상태 확인
     */
    public boolean isPlaying() {
        return isRunning;
    }
}