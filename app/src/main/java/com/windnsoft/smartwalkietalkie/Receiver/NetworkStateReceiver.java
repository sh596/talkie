package com.windnsoft.smartwalkietalkie.Receiver;

import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.socketInstance;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;

import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.TTSClass;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class NetworkStateReceiver extends BroadcastReceiver {
    private static final String TAG = "NetworkStateReceiver";

    static boolean isNetworkOfflined;

    private static NetworkStateReceiver instance;

    public static NetworkStateReceiver getInstance() {
        if (instance == null) instance = new NetworkStateReceiver();
        return instance;
    }

    @Override
    public void onReceive(final Context context, final Intent intent) {

        Log.d(TAG, "Network connectivity change");

        if (intent.getExtras() != null) {
            final ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            final NetworkInfo ni = connectivityManager.getActiveNetworkInfo();

            if (ni != null && ni.isConnectedOrConnecting()) {
                Log.i(TAG, "Network " + ni.getTypeName() + " connected");
                if (isNetworkOfflined) {
                    setNetworkOfflined(false);
                    TTSClass.ttsInstecne().speech("데이터 연결됨");
                    // 네트워크가 복구되면 다이얼로그를 닫습니다.
                    socketInstance().checkSockets();
                    BaseApplication.hideRestartDialog();
                }
            } else if (intent.getBooleanExtra(ConnectivityManager.EXTRA_NO_CONNECTIVITY, Boolean.FALSE) || (ni == null || !ni.isConnected())) {
                Log.d(TAG, "There's no network connectivity");

                if (!isNetworkOfflined) {
                    setNetworkOfflined(true);
                    TTSClass.ttsInstecne().speech("데이터 끊어짐   재접속 시도중");
                }

                if (!BaseApplication.isActivityVisible()) {
                    BaseApplication.destroy();
                    return;
                } else {
                    // 요청하신 텍스트로 수정: "재접속 시도 중입니다..."
                    BaseApplication.showRestartDialog("재접속 시도 중입니다...");
                }
            }
        }
    }

    public static boolean isNetworkOfflined() {
        return isNetworkOfflined;
    }

    public static void setNetworkOfflined(boolean networkOfflined) {
        isNetworkOfflined = networkOfflined;
    }

    public boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) BaseApplication.getApplication().getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }
}
