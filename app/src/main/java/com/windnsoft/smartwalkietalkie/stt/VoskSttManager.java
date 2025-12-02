package com.windnsoft.smartwalkietalkie.stt;

import android.content.Context;
import android.util.Log;

import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;


public class VoskSttManager implements RecognitionListener {

    public interface OnSttResultListener {
        void onPartialResult(String text);
        void onFinalResult(String text);
        void onError(String error);
    }

    private static VoskSttManager instance;

    private final Context appContext;
    private Model model;
    private SpeechService speechService;
    private OnSttResultListener listener;

    private VoskSttManager(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public static synchronized VoskSttManager getInstance(Context context) {
        if (instance == null) {
            instance = new VoskSttManager(context);
        }
        return instance;
    }

    public void setOnSttResultListener(OnSttResultListener l) {
        this.listener = l;
    }

    public void init() {
        new Thread(() -> {
            try {
                // 1. assets → filesDir 복사
                String modelPath = VoskModelUtil.copyAssetsModelIfNeeded(appContext, "vosk-model-small-ko-0.22");
                // 2. Model 로드
                model = new Model(modelPath);
                Log.d("VoskSttManager", "Model loaded from " + modelPath);
                startListening();
            } catch (Exception e) {
                Log.e("VoskSttManager", "init error", e);
                if (listener != null) {
                    listener.onError("Model init error: " + e.getMessage());
                }
            }
        }).start();
    }

    public void startListening() {
        if (model == null) {
            if (listener != null) listener.onError("Model not initialized yet");
            return;
        }
        try {
            Recognizer rec = new Recognizer(model, 16000.0f);
            speechService = new SpeechService(rec, 16000.0f);
            speechService.startListening(this);
        } catch (Exception e) {
            Log.e("VoskSttManager", "startListening error", e);
            if (listener != null) listener.onError("startListening error: " + e.getMessage());
        }
    }

    public void stopListening() {
        if (speechService != null) {
            speechService.stop();
            speechService = null;
        }
    }

    public void release() {
        stopListening();
        if (model != null) {
            model.close();
            model = null;
        }
    }

    @Override
    public void onPartialResult(String hypothesis) {
        // hypothesis: {"partial": "인식된 단어"}
        String text = parseText(hypothesis, "partial");
        if (listener != null) listener.onPartialResult(text);
    }

    @Override
    public void onResult(String hypothesis) {
        // hypothesis: {"text": "최종 문장"}
        String text = parseText(hypothesis, "text");
        if (listener != null) listener.onFinalResult(text);
    }

    @Override
    public void onFinalResult(String hypothesis) {
        String text = parseText(hypothesis, "text");
        if (listener != null) listener.onFinalResult(text);
    }

    @Override
    public void onError(Exception e) {
        if (listener != null) listener.onError(e.getMessage());
    }

    @Override
    public void onTimeout() {
        // 필요하면 처리
    }

    // JSON에서 "text" or "partial" 값만 뽑는 아주 단순한 파서
    private String parseText(String json, String key) {
        if (json == null) return "";
        // 예: {"partial": "안녕"}에서 partial 값만 꺼내기
        int idx = json.indexOf("\"" + key + "\"");
        if (idx < 0) return "";
        int start = json.indexOf(":", idx);
        int quote1 = json.indexOf("\"", start);
        int quote2 = json.indexOf("\"", quote1 + 1);
        if (quote1 < 0 || quote2 < 0) return "";
        return json.substring(quote1 + 1, quote2);
    }
}
