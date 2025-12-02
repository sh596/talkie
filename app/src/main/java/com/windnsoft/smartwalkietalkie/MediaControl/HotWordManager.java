package com.windnsoft.smartwalkietalkie.MediaControl;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Log;

import java.util.ArrayList;

public class HotWordManager implements RecognitionListener {

    // ================== 콜백 인터페이스 ==================

    public interface OnHotWordListener {
        void onHotwordDetected(String text);
    }

    public interface OnSttResultListener {
        void onPartialResult(String text);
        void onFinalResult(String text);
        void onError(int errorCode, String message);
    }

    // ================== 싱글톤 ==================

    private static HotWordManager instance;

    public static synchronized HotWordManager getInstance(Context context) {
        if (instance == null) {
            instance = new HotWordManager(context.getApplicationContext());
        }
        return instance;
    }

    // ================== 필드 ==================

    private final Context appContext;
    private SpeechRecognizer speechRecognizer;

    private OnHotWordListener hotwordListener;
    private OnSttResultListener sttListener;

    private boolean isListening = false;   // 현재 한 번의 세션이 진행 중인지
    private boolean keepListening = false; // 상시 핫워드 모드 여부

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private static final String TAG = "HotWord";

    // ================== 생성자 ==================

    private HotWordManager(Context context) {
        this.appContext = context.getApplicationContext();

        // 가급적 메인 스레드에서 생성
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext);
                speechRecognizer.setRecognitionListener(HotWordManager.this);
            }
        });
    }

    // ================== 리스너 세터 ==================

    public void setOnHotWordListener(OnHotWordListener listener) {
        this.hotwordListener = listener;
    }

    public void setOnSttResultListener(OnSttResultListener listener) {
        this.sttListener = listener;
    }

    // ================== 외부에서 쓰는 API ==================

    /**
     * 한 번만 듣고 끝나는 STT (버튼 눌렀을 때 등)
     */
    public void startListeningOnce() {
        keepListening = false;
        startListeningInternal();
    }

    /**
     * 상시 핫워드 모드 시작 (빅스비 비슷하게 계속 듣는 모드)
     */
    public void startHotwordMode() {
        keepListening = true;
        startListeningInternal();
    }

    /**
     * 상시 핫워드 모드 중단
     */
    public void stopHotwordMode() {
        keepListening = false;
        stopListening();
    }

    /**
     * 현재 세션만 중단
     */
    public void stopListening() {
        if (!isListening) return;
        isListening = false;
        try {
            if (speechRecognizer != null) {
                speechRecognizer.stopListening();
            }
        } catch (Exception ignored) {}
    }

    /**
     * 완전 정리 (앱 종료 시 등)
     */
    public void destroy() {
        keepListening = false;
        isListening = false;

        try {
            if (speechRecognizer != null) {
                speechRecognizer.destroy();
                speechRecognizer = null;
            }
        } catch (Exception ignored) {}

        instance = null;
    }

    // ================== 내부 로직 ==================

    /**
     * 실제로 한 번의 세션을 시작하는 내부 함수
     */
    private void startListeningInternal() {
        if (isListening) {
            Log.d(TAG, "startListeningInternal: already listening, ignore");
            return;
        }

        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            if (sttListener != null) {
                sttListener.onError(-1, "음성 인식 기능을 사용할 수 없습니다.");
            }
            return;
        }

        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                Log.d(TAG, "startListeningInternal: startListening");
                Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ko-KR");
                intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
                intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE,
                        appContext.getPackageName());

                isListening = true;
                if (speechRecognizer != null) {
                    speechRecognizer.startListening(intent);
                }
            }
        });
    }

    /**
     * 한 세션이 끝났을 때, 상시 모드면 자동으로 다시 시작
     */
    private void restartIfNeeded() {
        isListening = false;
        if (keepListening) {
            Log.d(TAG, "restartIfNeeded: restarting after delay");
            mainHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    startListeningInternal();
                }
            }, 300); // 바로 재시작하면 에러 나는 기기도 있어서 약간 딜레이
        } else {
            Log.d(TAG, "restartIfNeeded: keepListening = false, not restarting");
        }
    }

    /**
     * 핫워드 문자열 검사
     */
    private void checkHotword(String text) {
        if (text == null) return;

        Log.d(TAG, "raw stt = " + text);

        // 소문자 + 공백 제거 + 특수문자 제거
        String normalized = text
                .toLowerCase()
                .replace(" ", "")                     // 띄어쓰기 제거
                .replaceAll("[^a-z0-9가-힣]", "");    // 한글/영어/숫자 외 제거

        Log.d(TAG, "normalized = " + normalized);

        // 원하는 핫워드를 여기 추가해서 쓰면 됨
        if (normalized.contains("피티티") || normalized.contains("ptt")) {
            Log.d(TAG, "Hotword detected!");
            if (hotwordListener != null) {
                hotwordListener.onHotwordDetected(text);
            }
        }
    }

    // ================== RecognitionListener 구현 ==================

    @Override
    public void onReadyForSpeech(Bundle params) {
        Log.d(TAG, "onReadyForSpeech");
    }

    @Override
    public void onBeginningOfSpeech() {
        Log.d(TAG, "onBeginningOfSpeech");
    }

    @Override
    public void onRmsChanged(float rmsdB) {
        // 필요하면 VU 미터 등으로 활용
        // Log.d(TAG, "onRmsChanged: " + rmsdB);
    }

    @Override
    public void onBufferReceived(byte[] buffer) {
        Log.d(TAG, "onBufferReceived, len=" + (buffer != null ? buffer.length : 0));
    }

    @Override
    public void onEndOfSpeech() {
        Log.d(TAG, "onEndOfSpeech");
        // 보통 onResults나 onError가 뒤에 이어서 옴
    }

    @Override
    public void onError(int error) {
        Log.d(TAG, "onError: " + error);

        String msg;
        switch (error) {
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                msg = "네트워크 오류";
                break;
            case SpeechRecognizer.ERROR_NO_MATCH:
                msg = "인식 결과 없음";
                break;
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                msg = "말이 감지되지 않음";
                break;
            default:
                msg = "알 수 없는 오류: " + error;
        }

        if (sttListener != null) {
            sttListener.onError(error, msg);
        }

        restartIfNeeded();
    }

    @Override
    public void onResults(Bundle results) {
        Log.d(TAG, "onResults");

        ArrayList<String> matches =
                results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);

        if (matches != null && !matches.isEmpty()) {
            String text = matches.get(0); // 가장 확률 높은 결과
            Log.d(TAG, "final result: " + text);

            if (sttListener != null) {
                sttListener.onFinalResult(text);
            }
            checkHotword(text);
        } else {
            if (sttListener != null) {
                sttListener.onFinalResult("");
            }
        }

        restartIfNeeded();
    }

    @Override
    public void onPartialResults(Bundle partialResults) {
        Log.d(TAG, "onPartialResults");

        ArrayList<String> matches =
                partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);

        if (matches != null && !matches.isEmpty()) {
            String text = matches.get(0);
            Log.d(TAG, "partial result: " + text);

            if (sttListener != null) {
                sttListener.onPartialResult(text);
            }
            checkHotword(text);
        }
    }

    @Override
    public void onEvent(int eventType, Bundle params) {
        Log.d(TAG, "onEvent: " + eventType);
    }
}
