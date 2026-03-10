package com.windnsoft.smartwalkietalkie.Util;

import android.os.Handler;
import android.os.Looper;

import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.SocketControl.OnOpeaterListener;
import com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl;

import java.net.Socket;

public class SocketManager implements OnOpeaterListener {
    private final String TAG = "SocketReconnect";
    private SocketMediaControl socketControl;
    private Handler reconnectHandler = new Handler(Looper.getMainLooper());
    private boolean isReconnecting = false; // 중복 재연결 방지

    public SocketManager() {
        socketControl = SocketMediaControl.socketInstance();
        socketControl.setListener(this);
    }

    // [핵심] 연결 시도 메서드
    public void connect() {
        if (isReconnecting) return;
        isReconnecting = true;

        new Thread(() -> {
            try {
                WsLog.d("서버 연결 시도 중...");
                socketControl.checkSockets();
                // 연결 성공 시 (checkSockets 내부에서 예외가 안 나면 성공으로 간주)
                WsLog.i("서버 연결 성공!");
                isReconnecting = false;
            } catch (Exception e) {
                WsLog.e("연결 실패: " + e.getMessage());
                isReconnecting = false;
                onSocketError(null); // 에러 발생 시 재시도 로직 가동
            }
        }).start();
    }

    // [핵심] SocketMediaControl에서 호출하는 에러 콜백
    @Override
    public void onSocketError(Socket socket) {
        WsLog.d("소켓 에러 발생! 5초 후 재시도합니다.");
        reconnectHandler.removeCallbacksAndMessages(null);
        reconnectHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                connect();
            }
        }, 5000);
    }

    @Override
    public void onOperaterCame(String str) {
        // 메시지 수신 로직 (JSON 파싱 등)

    }

    @Override
    public void onChannelClosed() {

    }

}