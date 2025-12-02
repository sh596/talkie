package com.windnsoft.smartwalkietalkie.stt;

import android.content.Context;

import com.windnsoft.smartwalkietalkie.General.WsLog;

import java.util.HashMap;
import java.util.Map;

public class WakeWordManager implements VoskSttManager.OnSttResultListener {

    public interface OnWakeWordListener {
        void onWakeWord(String keyword, String fullText);
    }

    private static WakeWordManager instance;
    private final VoskSttManager sttManager;
    private OnWakeWordListener wakeWordListener;

    private WakeWordManager(Context context) {
        sttManager = VoskSttManager.getInstance(context);
        sttManager.setOnSttResultListener(this);
    }

    public static synchronized WakeWordManager getInstance(Context context) {
        if (instance == null) {
            instance = new WakeWordManager(context.getApplicationContext());
        }
        return instance;
    }

    public void setOnWakeWordListener(OnWakeWordListener l) {
        this.wakeWordListener = l;
    }

    public void init() {
        sttManager.init();
    }

    public void start() {
        sttManager.startListening();
    }

    public void stop() {
        sttManager.stopListening();
    }

    @Override
    public void onPartialResult(String text) {
        checkWakeWord(text);
    }

    @Override
    public void onFinalResult(String text) {
        WsLog.d(text);
        checkWakeWord(text);
    }

    @Override
    public void onError(String error) {
        // 필요하면 로그/처리
    }

    private void checkWakeWord(String text) {
        if (text == null) return;

        String normalized = text.toLowerCase().replace(" ", "")
                .replace(".", "")
                .replace("-", "");

        // 🔥 1) 키워드별 alias 리스트 정의
        //    - 원하는 만큼 쉽게 추가 가능
        Map<String, String[]> wakeWordMap = new HashMap<>();
        wakeWordMap.put("피티티", new String[]{
                "피티티", "피티티이", "피티디", "피티다",
                "ptt", "p t t", "피티트"
        });

        wakeWordMap.put("하이빅스비", new String[]{
                "하이빅스비", "하이빅스삐", "하이빅스비이",
                "하이빅시비", "hi bixby", "hibixby", "hi bigsby"
        });

        // 🔥 2) 전체 키워드 순회하면서 하나라도 포함되면 발동
        for (String keyword : wakeWordMap.keySet()) {

            for (String alias : wakeWordMap.get(keyword)) {

                String aliasNormalized = alias.toLowerCase().replace(" ", "");

                if (normalized.contains(aliasNormalized)) {
                    if (wakeWordListener != null) {
                        wakeWordListener.onWakeWord(keyword, text);
                    }
                    return; // 한 번만 호출
                }
            }
        }
    }

}
