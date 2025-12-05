package com.windnsoft.smartwalkietalkie.service;

import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeChannelIsFull;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeOk;
import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.buildOpStr;
import static com.windnsoft.smartwalkietalkie.service.TalkieService.DialogType.DOUBLE;
import static com.windnsoft.smartwalkietalkie.service.TalkieService.DialogType.NORMAL;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.MediaPlayer;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.media.session.MediaSession;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.Parcelable;
import android.os.PowerManager;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.util.Log;
import android.view.MotionEvent;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.windnsoft.smartwalkietalkie.Bluetooth.BluetoothManager;
import com.windnsoft.smartwalkietalkie.Channels.ChannelsEntity;
import com.windnsoft.smartwalkietalkie.Channels.ChannelsOperator;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.BeepSoundOperator;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.LocationSpeed;
import com.windnsoft.smartwalkietalkie.Common.MediaButtonIntentReceiver;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Common.TTSClass;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestParams;
import com.windnsoft.smartwalkietalkie.Http.ResponseCodes;
import com.windnsoft.smartwalkietalkie.Http.ResponseMessageEntity;
import com.windnsoft.smartwalkietalkie.Individual.IndividualClass;
import com.windnsoft.smartwalkietalkie.MainActivity;
import com.windnsoft.smartwalkietalkie.MediaControl.AACPlayer;
import com.windnsoft.smartwalkietalkie.MediaControl.HotWordManager;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Receiver.EarphoneIntentReceiver;
import com.windnsoft.smartwalkietalkie.Receiver.NetworkStateReceiver;
import com.windnsoft.smartwalkietalkie.Receiver.WtCallReceiver;
import com.windnsoft.smartwalkietalkie.SocketControl.OnOpeaterListener;
import com.windnsoft.smartwalkietalkie.SocketControl.OperaterCode;
import com.windnsoft.smartwalkietalkie.SocketControl.OperatorEntity;
import com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;
import com.windnsoft.smartwalkietalkie.stt.VoskSttManager;
import com.windnsoft.smartwalkietalkie.stt.WakeWordManager;

import java.io.IOException;
import java.io.StringReader;
import java.lang.reflect.Type;
import java.net.Socket;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TalkieService extends Service {
    private static final int NOTIFICATION_ID = 1;
    private SocketMediaControl sockets;


    public static final String EARPHONE_STATE = "talkie.EARPHONE";
    public static final String TALKER_EARPHONE_STATE = "talkie.TALKER_EARPHONE";


    public static final String ACTION_STATE = "talkie.STATE";
    public static final String DIALOG_STATE = "talkie.DIALOG";

    public static final String EXTRA_STATE = "state"; // WAIT/REQUEST/TALKING/HEARING
    public static final String EXTRA_REMAIN = "remain"; // 남은 시간
    public static final String EXTRA_USER_COUNT = "user_count"; // 남은 시간
    public static final String EXTRA_OP = "op"; // OperatorEntity(optional)
    public static final String EXTRA_OPERATOR       = "operator";// OperatorEntity (optional 직렬화 X: 필드 일부만 덤프)
    public static final String EXTRA_MY_NAME    = "my_name";
    public static final String EXTRA_TALKER_NAME    = "talker";
    public static final String EXTRA_TALKER_ADDRESS    = "talker_address";
    public static final String EXTRA_TALKER_SPEED   = "talker_speed";
    public static final String EXTRA_TALKER_PICTURE = "talker_picture";
    public static final String EXTRA_EMERGENCY_BLINK= "emergency";
    public static final String EXTRA_CHANNEL_BUTTON   = "channel_button";
    public static final String EXTRA_CHANNEL_NAME = "channel_name";
    public static final String EXTRA_CHANNEL_NUMBER= "channel_number";
    public static final String EXTRA_CHANNEL_USER_INFO = "channel_user_info";
    public static final String EXTRA_INDIVIDUAL_USER_INFO = "individual_user_info";


    private static final String NOTI_CHANNEL_ID = "talkie";

    public static final String EXTRA_MY_BLUETOOTH = "my_bluetooth";
    public static final String EXTRA_MY_EARPHONE = "my_earphone"; // 내 이어폰 연결 여부(화면 아이콘용)
    public static final String EXTRA_MY_EARPHONE_BT = "my_earphone_bt"; // 내 이어폰 연결 여부(화면 아이콘용)

    public static final String EXTRA_TALKER_EARPHONE = "talker_earphone"; // 상대(토커)의 이어폰 여부
    public static final String EXTRA_TALKER_EARPHONE_BT = "talker_earphone_bt";

    public static final String EXTRA_DIALOG_MESSAGE = "dialog_message";
    public static final String EXTRA_DIALOG_TYPE = "dialog_type";

    private MediaSession mediaSession;
    private boolean legacyReceiversRegistered = false;
    private AudioManager audioManager;
    private EarphoneIntentReceiver earphoneIntentReceiver;
    private BroadcastReceiver bluetoothEarphoneReceiver;

    private BroadcastReceiver micKeyBroadcastReceiver;

    private AudioDeviceCallback audioDeviceCallback; // 이어폰
    private BroadcastReceiver headsetReceiver;       // 레거시/보강
    private ConnectivityManager.NetworkCallback netCallback; // 네트워크
    private boolean btConnected = false;

    private volatile boolean isDestroyed = false;
    private volatile boolean reconnecting = false;
    private int reconnectAttempt = 0;

    private static final int RECONNECT_BASE_DELAY_MS = 2000;   // 2초
    private static final int RECONNECT_MAX_DELAY_MS  = 30000;

    private static final int    NOTI_ID_PLAY    = 1002;
    int countdownTime = 5;
    enum ConnectionState { DISCONNECTED, CONNECTING, CONNECTED }
    private volatile ConnectionState connState = ConnectionState.DISCONNECTED;
    private final IBinder binder = new LocalBinder();

    public void openUserInfo() {
        sockets.sendOpInThread(buildOpStr(OperaterCode.OpUsersInfoInChannel, false));
    }
    public void openIndividualUser() {
        sockets.sendOpInThread(buildOpStr(OperaterCode.OpIndividualUserList, true));
    }
    public void requestIndividual(UserEntity destUser) {
        UserEntity curUser = SharedPreferencesCache.getCurrentUser();
        if (state == State.TALKING) {
            if (emergencyCall) stopEmergencyCall();
            else stopPublishing();
        }
        if (sockets.isPlaying()) stopSubscribe();
        String cid = IndividualClass.buildChannelId(curUser.id, destUser.id);
        GlobalVars.ChannelId = cid;

        OperatorEntity op = new OperatorEntity(OperaterCode.OpIndividualRequest);
        op.cid = cid;
        op.indiUid = destUser.id;

        sockets.sendOpInThread(buildOpStr(op, true));

        if (SharedPreferencesCache.getPreference().tts && !WtCallReceiver.isOnCall()) {
            try {
                Thread.sleep(500);
            } catch (Exception e) {
                e.printStackTrace();
            }

            String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
            if (nickname.isEmpty())
                nickname = curUser.user_nickname;
            if(SharedPreferencesCache.getPreference().tts)
                TTSClass.ttsInstecne().speech(nickname + getString(R.string.indi_text));
            sockets.pausePlayer();
        } else {
        }

    }

    public class LocalBinder extends Binder {
        public TalkieService getService() {
            return TalkieService.this;
        }
    }
    private volatile int subscribeRemain = -1;
    private static final int COUNTDOWN_TIME_SEC = 5;
    private final int millsFinishedSignalDelay = 700;
    private final int minMillsFinishedPlayDelay = 500;
    private final int minMillsFinishedRecordDelay = millsFinishedSignalDelay + 300-900;
    private final int minMillsStartRecordDelay = 200;

    // enableMic 토글용
    private final Handler micDelayHandler = new Handler(msg -> {
        switch (msg.what) {
            case 0: enableMic = true;  break;
            case 1: enableMic = false; break;
        }
        return true;
    });


    private final Handler publishTimer = new Handler();
    private final Handler requestTimeout = new Handler();
    private final Handler subscribeTimer = new Handler();
    private boolean enableMic = true;
    private int talkTimes = 0;
    private HandlerThread worker;
    private Handler work;
    private boolean isRecording;
    private boolean isPlaying;
    private boolean emergencyCall;
    private boolean emergencyReceived = false;

    public boolean isRequestableEmergency(){
        return  emergencyCall || emergencyReceived || state == State.TALKING;
    }

    public enum State {WAIT, REQUEST, TALKING, HEARING}
    public enum DialogType {NORMAL, DOUBLE}

    private volatile State state = State.WAIT;

    public void onPttEvent(int action){
        switch (action){
            case MotionEvent.ACTION_UP :
                if(!enableMic) return;

                if(state == State.TALKING){
                    enableMic =false;
//                    micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);

                    if (emergencyCall) stopEmergencyCall();
                    else stopPublishing();
                }
                break;
            case MotionEvent.ACTION_DOWN:
            case -1 :
                if(connState != ConnectionState.CONNECTED) return;
                if(!enableMic) return;
                enableMic = false;
                micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);

                WsLog.d("OnMic Start!");
                if(GlobalVars.ChannelId.isEmpty()){
                    Intent i = new Intent(ACTION_STATE);
                    i.putExtra(EXTRA_STATE, state.name());
                    i.putExtra("need_open_channel_list", true);
                    i.setPackage(getPackageName());
                    LocalBroadcastManager.getInstance(this).sendBroadcast(i);
                    return;
                }
                switch (state) {
                    case WAIT:
                        if(WtCallReceiver.isOnCall()) return;
                        setState(State.REQUEST);
                        if(Build.VERSION.SDK_INT < 34){

                        }
                        if (emergencyCall) {
                            requestEmergency();   // 아래 구현됨
                        } else {
                            requestPublishing(false); // 일반 송신 요청
                        }
                        break;
                    case REQUEST:
                        break;

                    case TALKING:
                        if(emergencyCall) stopEmergencyCall();
                        else stopPublishing();
                        break;
                    case HEARING:
                        break;
                }
                break;
        }
    }
    private PowerManager.WakeLock wakeLock;
    private WifiManager.WifiLock wifiLock;
    private void initHotword() {
        try {

        } catch (Exception e) {
            e.printStackTrace();
            // WsLog.e("Hotword init error: " + e.getMessage());
        }
    }
    @Override
    public void onCreate() {
        super.onCreate();
        WsLog.i("[TalkieService] onCreate");
        /*WakeWordManager wakeManager = WakeWordManager.getInstance(this);
        wakeManager.setOnWakeWordListener((keyword, fullText) -> {
            onPttEvent(MotionEvent.ACTION_DOWN);
        });
        wakeManager.init();*/
//        wakeManager.start();

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Talkie::SocketWake");
        wakeLock.setReferenceCounted(false); // 중복 acquire 방지에 유용
        wakeLock.acquire();                  // 통신 유지 전체 구간

        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Talkie::WifiHighPerf");
        wifiLock.setReferenceCounted(false);
        wifiLock.acquire();


        createChannelIfNeeded();

        worker = new HandlerThread("TalkieWorker");
        worker.start();
        work = new Handler(worker.getLooper());

        BeepSoundOperator.getInstance();
        TTSClass.ttsInstecne().initialize();

        ChannelsEntity channel = SharedPreferencesCache.getLastChannel();
        if(channel != null){
            joinChannel(channel);
        }

        AACPlayer.instence().setVolume((float) SharedPreferencesCache.getMediaVolume() /50);

        registerReceiversLegacy();
        setupsocketInstenceInService();

    }
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        Notification idle = buildNotification("워키토키 대기 중", "네트워크 연결 유지");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                    NOTIFICATION_ID,
                    idle,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            );
        } else {
            startForeground(NOTI_ID_PLAY, idle);
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        HotWordManager.getInstance(this).stopListening();
        isDestroyed = true;
        WsLog.i("[TalkieService] onDestroy");

        publishTimer.removeCallbacksAndMessages(null);
        requestTimeout.removeCallbacksAndMessages(null);
        subscribeTimer.removeCallbacksAndMessages(null);

        if (work != null) work.removeCallbacksAndMessages(null);
        safeRun(() -> {
            if(sockets.isPlaying()) sockets.pausePlayer();
            if(sockets.isRecording())sockets.pauseRecord();
            sockets.stopOpReader();
            sockets.stopKeepConnection();
            sockets.releasePlayer();

        });

        unregisterReceiversLegacy();

        if(worker != null)worker.quitSafely();

        try{
            stopForeground(true);
        }catch (Exception e){
            e.printStackTrace();
        }
        try { if (wifiLock != null && wifiLock.isHeld()) wifiLock.release(); } catch (Throwable ignore) {}
        try { if (wakeLock != null && wakeLock.isHeld()) wakeLock.release(); } catch (Throwable ignore) {}
//        HotWordManager.getInstance().release();
    }

    void startSocket() {
        safeRun(() ->{
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        sockets.startPlaySocket();
                        sockets.startChatSocket();
                        sockets.startKeepConnection();

                        WsLog.w("[startSocket] playerSocket=" + sockets.getMediaSocket()
                                + ", chatSocket=" + sockets.getChatSocket());
                        connState = ConnectionState.CONNECTED;

                    } catch (IOException e) {
                        e.printStackTrace();
                        Intent i = new Intent(DIALOG_STATE);
                        i.putExtra(EXTRA_DIALOG_MESSAGE, getString(R.string.network_cannot_access));
                        i.putExtra(EXTRA_DIALOG_TYPE, DOUBLE.name());
                        i.setPackage(getPackageName());
                        LocalBroadcastManager.getInstance(getApplicationContext()).sendBroadcast(i);
                    }
                }
            }).start();
        });
    }
    private void showNormalDialog(String msg){
        Intent i = new Intent(DIALOG_STATE);
        i.putExtra(EXTRA_DIALOG_MESSAGE, msg);
        i.putExtra(EXTRA_DIALOG_TYPE, NORMAL.name());
        i.setPackage(getPackageName());
        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }

    private void setupsocketInstenceInService() {
        sockets = SocketMediaControl.socketInstence();

        sockets.setHandler(null);
        sockets.setListener(new OnOpeaterListener() {
            final int whatServiceCheckMsg = 1;
            final int whatRestartApp = 404;

            final Handler handler = new Handler(msg -> {
                switch (msg.what) {
                    case whatServiceCheckMsg:
                        if (!reconnecting) {
                            safeRun(() -> {
                                sockets.stopKeepConnection();
                                if (state.equals(State.TALKING)) stopPublishing();
                                if (state.equals(State.HEARING)) stopSubscribe();
//                            sockets.stopSockets();
                            });
                            postSimpleState("네트워크 불안정");
                            scheduleReconnect();
                        }
                        return true;
                    case whatRestartApp:
                        BaseApplication.restartApp();
                }
                return false;
            });

            @Override
            public void onOperaterCame(String msg) {
                WsLog.d("[Service] onOperaterCame:" + (msg == null ? "null" : msg.trim()));
                final OperatorEntity op;
                try {
                    Gson gson = new GsonBuilder().create();
                    JsonReader reader = new JsonReader(new StringReader(msg));
                    reader.setLenient(true);
                    op = gson.fromJson(reader, OperatorEntity.class);
                }catch (Exception e){
                    e.printStackTrace();
                    return;
                }
                if(op == null) return;

                switch (op.code){
                    case OperaterCode.OpUsersInfoInChannel:
                        onUsersInfoReceived(op);
                        break;
                    case OperaterCode.OpIndividualUserList:
                        onIndividualUserListReceived(op);
                        break;
                    case OperaterCode.OpIndividualRequest:
                        onIndividualRequest(op);
                        break;
                    case OperaterCode.OpUserEnterChannel:
                        WsLog.d("입장");
                        if(SharedPreferencesCache.getPreference().useJoinChannelTTS)
                            TTSClass.ttsInstecne().speech(op.user.user_nickname + "입장");
                        broadcastChannelUser(state, op);
                        break;
                    case OperaterCode.OpUserLeaveChannel:
                        if(SharedPreferencesCache.getPreference().useJoinChannelTTS)
                            TTSClass.ttsInstecne().speech(op.user.user_nickname + "퇴장");
                        broadcastChannelUser(state, op);
                        break;
                    case OperaterCode.OpUserNumbersInChannel:
                        broadcastChannelUser(state, op);
                        break;
                    case OperaterCode.OpPublishStarted:
                    case OperaterCode.OpPublicationUnderway:
                        startSubscribe(op);
                        break;
                    case OperaterCode.OpPublishFinished:
                        cancelRequestTimeout();
                        stopSubscribe();
                        break;
                    case OperaterCode.OpPublishPermitted:
                        cancelRequestTimeout();
                        startPublishing();
                        break;
                    case OperaterCode.OpPublishRejected:
                        cancelRequestTimeout();
                        onPublishRejected(op);
                        break;
                    case OperaterCode.OpPublishInterrupted:
                        stopSubscribe();
                        if (SharedPreferencesCache.getPreference().tts)
                            TTSClass.ttsInstecne().speech(getString(R.string.publisher_offhook));
                        break;
                    case OperaterCode.OpEmergencyPermitted:
                        cancelRequestTimeout();
                        startEmergencyCall();
                        break;
                    case OperaterCode.OpEmergencyRejected:
                        cancelRequestTimeout();
                        emergencyCall = false;
                        onPublishRejected(op);
                        break;
                    case OperaterCode.OpEmergencyCall:
                        cancelRequestTimeout();
                        onEmergencyReceived(op);
                        break;
                    case OperaterCode.OpEmergencyFinished:
                        emergencyReceived = false;
                        stopSubscribe();
                        break;
                    case OperaterCode.OpPublishTimeRemain:
                        subscribeRemain = op.time;
                        broadcastSubscribeRemain(State.HEARING,op, op.time);
                        break;
                    case OperaterCode.OpTalkerInfo:
                        broadcastOp(State.HEARING,op,-1);
                        break;
                }
            }

            @Override
            public void onChannelClosed() {
                connState = ConnectionState.DISCONNECTED;
                handler.sendEmptyMessage(whatServiceCheckMsg);
            }

            @Override
            public void onSocketError(Socket socket) {
                connState = ConnectionState.DISCONNECTED;
                handler.sendEmptyMessage(whatServiceCheckMsg);

            }
        });
//        sockets.startOpReader();
  // 리더 쓰레드 보장
    }
    private void onPublishRejected(OperatorEntity op) {
        if (state == State.REQUEST) {
            setState(State.WAIT);
            broadcastOp(State.WAIT, op, -1);
            Toast.makeText(this, "이미 키 잡은 사람이 있습니다.", Toast.LENGTH_SHORT).show();
        }
    }

    public void onEmergencyReceived(OperatorEntity op){
        emergencyReceived = true;
        publishTimer.removeCallbacksAndMessages(null);
        if(state == State.TALKING){
            talkTimes = 0;
            stopPublishing();
        }
        if(op != null){
            if (SharedPreferencesCache.getPreference().tts)
                TTSClass.ttsInstecne().speech(op.user.user_nickname + " " + getString(R.string.emergency));
        }
        startSubscribe(op);
        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE, State.HEARING.name());
        i.putExtra(EXTRA_EMERGENCY_BLINK, true);
        i.setPackage(getPackageName());
        LocalBroadcastManager.getInstance(TalkieService.this).sendBroadcast(i);
    }
    public void requestEmergency(){
        if(emergencyCall) return;
        emergencyCall = true;
        if (state == State.HEARING) {
            sockets.pausePlayer();
            subscribeTimer.removeCallbacksAndMessages(null);
            broadcastResetCallerInfo();
        }
        setState(State.REQUEST);
        work.post(() -> {
            OperatorEntity op = new OperatorEntity();
            if(SharedPreferencesCache.getPreference().showMySpeed){
                op.spd = LocationSpeed.getInstance().getSpeed()+ "";
            }
            if(SharedPreferencesCache.getPreference().showAddress){
                op.address= LocationSpeed.getInstance().getAddress();
            }
            op.ear = myEar;
            op.blu = myBlu;
            op.code = OperaterCode.OpEmergencyCall;
            safeRun(() -> {
                try {
                    sockets.sendOp(buildOpStr(op));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
            scheduleRequestTimeout();
        });
    }
    private void startEmergencyCall() {
        emergencyCall = true;
        startPublishing(); // 내부에서 startForeground + startRecord
    }
    private void stopEmergencyCall() {
        emergencyCall = false;
        stopPublishing();
    }

    public void joinChannel(final ChannelsEntity channel){
        switch (state) {
            case HEARING:
                stopSubscribe();
                break;
            case TALKING:
                if (emergencyCall) stopEmergencyCall();
                else stopPublishing();
                break;
        }

        HttpRequestParams params = HttpRequestParams.getInstance().buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathChannelList);

        HttpRequestAsync.excute(params,
                new HttpRequestAsync.OnCompleteListener() {
                    @Override
                    public void onFail(String result) {
                        Toast.makeText(getApplicationContext(), getString(R.string.network_failure), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(int code, String result) {
                        Toast.makeText(getApplicationContext(), getString(R.string.network_error), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onSuccess(String result) {
                        try {
                            Gson gson = new GsonBuilder().create();
                            Type listType = new TypeToken<ArrayList<ChannelsEntity>>() {
                            }.getType();
                            ArrayList<ChannelsEntity> list = (ArrayList<ChannelsEntity>) gson.fromJson(result, listType);
                            ChannelsEntity channelsEntity = list.stream().filter(c -> c.id == channel.id).findFirst().orElse(null);
                            if(channelsEntity == null){
                                return;
                            }
                            ChannelsOperator.join(channelsEntity, new HttpRequestAsync.OnCompleteListener() {
                                @Override
                                public void onSuccess(String result) {
                                    connState = ConnectionState.CONNECTED;
                                    if (result == null || result.equals("")) {
                                        onError(ResponseCodes.CodeUnknownException, result);
                                        return;
                                    }

                                    Gson gson = new Gson();
                                    ResponseMessageEntity res = gson.fromJson(result, ResponseMessageEntity.class);
                                    if (res == null) {
                                        onError(res.code, result);
                                        return;
                                    }
                                    switch (res.code) {
                                        case CodeOk:

                                            GlobalVars.ChannelId = channelsEntity.id + "";
                                            GlobalVars.ChannelTitle = channelsEntity.channel_title;
                                            if(channelsEntity.channel_duration == 0){
                                                GlobalVars.PublishLimitTime = 2147483647;
                                            }else{
                                                GlobalVars.PublishLimitTime = (int) channelsEntity.channel_duration;
                                            }

                                            setState(State.WAIT);

                                            startSocket();
                                            broadcastCallerInfo(state,channelsEntity);

                                            SharedPreferencesCache.setLastChannel(channelsEntity);
                                            if (channelsEntity.channel_pw != null && !channelsEntity.channel_pw.equals(""))
                                                SharedPreferencesCache.putChannelPassword(channelsEntity.id, channelsEntity.channel_pw);
                                            break;

                                        case CodeChannelIsFull:

                                            showNormalDialog("허용인원을 초과했습니다.");
                                            return;

                                        default:
                                            onError(res.code, result);
                                            return;
                                    }
                                    broadcastResetCallerInfo();

                                }

                                @Override
                                public void onFail(String result) {
                                    showNormalDialog(getString(R.string.network_failure));
                                }

                                @Override
                                public void onError(int code, String result) {
                                    showNormalDialog(getString(R.string.network_error));
                                }
                            });
                        } catch (Exception e) {
                            WsLog.e(e.toString());
                            Toast.makeText(getApplicationContext(), getString(R.string.network_error) + "(e200)", Toast.LENGTH_SHORT).show();
                        }
                    }
                });


    }
    public void requestPublishing(boolean emergency ){

        emergencyCall = emergency;
        setState(State.REQUEST);
        work.post(() -> {
            OperatorEntity op = new OperatorEntity();
            op.code = emergency ? OperaterCode.OpEmergencyCall : OperaterCode.OpPublishRequest;

            if(SharedPreferencesCache.getPreference().showMySpeed){
                op.spd = LocationSpeed.getInstance().getSpeed()+ "";
            }
            if(SharedPreferencesCache.getPreference().showAddress){
                op.address= LocationSpeed.getInstance().getAddress();
            }
            op.ear = myEar;
            op.blu = myBlu;
            safeRun(() -> {
                try {
                    sockets.sendOp(buildOpStr(op, !emergency));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
            scheduleRequestTimeout();
        });
    }

    public void startSubscribe(@Nullable OperatorEntity op){
        initAudio();
        checkSpeakerPhone();
        reconnectAttempt = 0;
        reconnecting = false;
        publishTimer.removeCallbacksAndMessages(null);
        if(state == State.TALKING){
            if (emergencyCall) stopEmergencyCall();
            else stopPublishing();
        }
        setState(State.HEARING);
        startForegroundWithPlayback("무전 수신 중", "재생 중");
        if (WtCallReceiver.isOnCall()) {
            WsLog.w("OnCall");
            if (sockets.isPlaying()) sockets.pausePlayer();
        } else {
            sockets.clearPlayerInputStream();

            if (SharedPreferencesCache.getPreference().beepOnStartTalk) {
                playBeepAsync();
            }

            try {
                sockets.startPlay();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        startSubscribeRemain(op);
        if(op != null && op.user != null){
            Intent i = new Intent(ACTION_STATE);
            Intent earphoneIntent = new Intent(TALKER_EARPHONE_STATE);
            i.putExtra(EXTRA_STATE, State.HEARING.name());
            i.putExtra(EXTRA_TALKER_NAME, op.user.user_nickname);

            if(op.spd != null) i.putExtra(EXTRA_TALKER_SPEED, op.spd + " Km/h");
            i.putExtra(EXTRA_EMERGENCY_BLINK, (op.code == OperaterCode.OpEmergencyCall));
            if (op.ear != null && op.ear) {
                earphoneIntent.putExtra(EXTRA_TALKER_EARPHONE, true);
            }else {
                earphoneIntent.putExtra(EXTRA_TALKER_EARPHONE, false);
            }
            if (op.blu != null && op.blu) {
                earphoneIntent.putExtra(EXTRA_TALKER_EARPHONE_BT, true);
            }else {
                earphoneIntent.putExtra(EXTRA_TALKER_EARPHONE_BT, false);
            }

            String picUrl = buildUserPictureUrl(op.user.user_picture);
            if(picUrl != null) i.putExtra(EXTRA_TALKER_PICTURE, picUrl);
            i.setPackage(getPackageName());
            LocalBroadcastManager.getInstance(this).sendBroadcast(i);
            LocalBroadcastManager.getInstance(this).sendBroadcast(earphoneIntent);
        }
    }

    private void playBeepAsync() {
        new Thread(() -> {
            String startSound = SharedPreferencesCache.getPreference().startSound;
            if (startSound.equals("기본")) {
                BeepSoundOperator.getInstance().SoundPoolKeyOnPlay();
            } else {
                playNotificationSound(startSound, true);
            }
        }).start();
    }

    void initAudio(){
        if (AACPlayer.instence().getPlayer() == null) {
            // audioTrack이 null이면 초기화
            AACPlayer.instence().initAudioTrack();
        }
        if (!AACPlayer.instence().isPlaying()) {
            AACPlayer.instence().stopPlay();
        }
        // audioTrack이 제대로 초기화되지 않으면 호출하지 않도록 추가 체크
        if (AACPlayer.instence().getPlayer() == null) {
            Log.e("AACPlayer", "AudioTrack initialization failed!");
            return; // audioTrack이 null이면 더 이상 진행하지 않음
        }
    }
    void checkSpeakerPhone(){
        if(myBlu || myEar){
            audioManager.setSpeakerphoneOn(false);
            return;
        }else{
            if(!SharedPreferencesCache.getPreference().useMediaVolume){
                audioManager.setSpeakerphoneOn(true);
            }
        }
    }

    public void startPublishing() {
        checkSpeakerPhone();
        reconnectAttempt = 0;
        reconnecting = false;

        enableMic = false;
        micDelayHandler.removeMessages(0);

        setState(State.TALKING);

        micDelayHandler.sendEmptyMessage(1);
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsStartRecordDelay);
        startForegroundWithMic("무전 통신 중", "마이크 사용 중");

        work.post(() -> {
            safeRun(() -> sockets.pausePlayer());
        });

        if (emergencyCall && SharedPreferencesCache.getPreference().tts) {
            try {
                Thread.sleep(0);
            } catch (InterruptedException ignored) {
            }
            String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
            if (nickname == null || nickname.isEmpty())
                nickname = SharedPreferencesCache.getCurrentUser().user_nickname;

            if (SharedPreferencesCache.getPreference().tts)
                TTSClass.ttsInstecne().speech(nickname + " " + getString(R.string.emergency));
        }
        runAfterScoReady(() -> safeRun(() -> {

            if (SharedPreferencesCache.getPreference().beepOnStartTalk){
                String startSound = SharedPreferencesCache.getPreference().startSound;
                if(startSound.equals("기본")){
                    BeepSoundOperator.getInstance().SoundPoolKeyOnPlay();
                }else {
                    playNotificationSound(startSound,true);
                }
            }
            try {
                sockets.startRecord();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }));

        talkTimes = 0;
        startPublishCountDown();

    }

    public void stopSubscribe(){
        micDelayHandler.removeCallbacksAndMessages(null);
        enableMic = false;
        subscribeRemain = -1;
        subscribeTimer.removeCallbacksAndMessages(null);
        work.post(() -> {
            safeRun(() -> sockets.pausePlayer());
            if(SharedPreferencesCache.getPreference().beepOnFinishTalk){
                String finishSound = SharedPreferencesCache.getPreference().finishSound;

                if(finishSound.equals("기본")){
                    BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
                }else {
                    playNotificationSound(finishSound,false);
                }
            }
        });
        setState(State.WAIT);
        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE, State.WAIT.name());
        i.putExtra(EXTRA_TALKER_PICTURE, ""); // 빈값 = 클리어
        i.setPackage(getPackageName());
        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
        subscribeTimer.removeCallbacksAndMessages(null);

        emergencyReceived = false;
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedPlayDelay);
        broadcastResetCallerInfo();

        maybeStopForeground();
    }
    public void stopPublishing(){
        enableMic = false;
        micDelayHandler.removeMessages(0);

        publishTimer.removeCallbacksAndMessages(null);
        requestTimeout.removeCallbacksAndMessages(null);

        work.post(() -> {
            safeRun(() -> {
                PreferenceEntity pref = SharedPreferencesCache.getPreference();
                if (pref.beepOnFinishTalk) {
                    String finishSound = SharedPreferencesCache.getPreference().finishSound;
                    if(finishSound.equals("기본")){
                        BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
                    }else {
                        playNotificationSound(finishSound,false);
                    }
                }
                try {
                    Thread.sleep(1000);
                }catch (InterruptedException e){
                    e.printStackTrace();
                }

                sockets.stopRecord();
                try {
                    sockets.sendOp(
                            buildOpStr(
                                    emergencyCall ? OperaterCode.OpEmergencyFinished : OperaterCode.OpPublishFinished,
                                    false
                            ));
                } catch (IOException e) {
                    e.printStackTrace();
                }


            });

        });

        emergencyCall = false;
        setState(State.WAIT);
        maybeStopForeground();
        broadcastResetCallerInfo();
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);
        emergencyCall = false;

    }



    private void maybeStopForeground() {
        try {
            if(!isRecording && !isPlaying){
                stopForeground(false);
            }
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    private void startPublishCountDown(){
        publishTimer.removeCallbacksAndMessages(null);
        publishTimer.postDelayed(new Runnable() {
            @Override
            public void run() {
                talkTimes++;
                int remain = GlobalVars.PublishLimitTime - talkTimes;
                broadcastPublishRemain(State.TALKING, remain);
                if( remain <= 0){
                    stopPublishing();
                }else {
                    if (remain < 55) {
                        OperatorEntity op = new OperatorEntity();
                        op.code = OperaterCode.OpPublishTimeRemain;
                        op.time = remain;
                        op.cid = GlobalVars.ChannelId + "";
                        op.ear = myEar;
                        op.blu = myBlu;
                        if(SharedPreferencesCache.getPreference().showMySpeed){
                            op.spd = LocationSpeed.getInstance().getSpeed()+ "";
                        }
                        if(SharedPreferencesCache.getPreference().showAddress){
                            op.address= LocationSpeed.getInstance().getAddress();
                        }
                        sockets.sendOpInThread(buildOpStr(op));
                    }
                    if (remain <= countdownTime) {
                        if (SharedPreferencesCache.getPreference().tts)
                            TTSClass.ttsInstecne().speech(remain + "");
                    }
                    publishTimer.postDelayed(this, 1000);
                }
            }
        },1000);
    }
    private void startSubscribeRemain(@Nullable OperatorEntity op ){
        subscribeTimer.removeCallbacksAndMessages(null);
        talkTimes =0;
        subscribeTimer.postDelayed(new Runnable() {
            int elapsed = 0;
            @Override
            public void run() {
                int remain;
                if (subscribeRemain >= 0) {
                    remain = subscribeRemain;
                    subscribeRemain = remain - 1;
                } else {
                    elapsed++;
                    remain = Math.max(0, GlobalVars.PublishLimitTime - talkTimes - elapsed);

                }

                broadcastSubscribeRemain(State.HEARING, op, remain);

                if (remain <= COUNTDOWN_TIME_SEC && remain > 0 && SharedPreferencesCache.getPreference().tts) {
                    try {
                        TTSClass.ttsInstecne().speech(String.valueOf(remain));
                    } catch (Throwable ignore) { /* TTS 실패 무시 */ }
                }
                if (remain <= 0) {
                    stopSubscribe();
                    return;
                } else {
                    subscribeTimer.postDelayed(this, 1000);
                }
            }
        },1000);
    }
    private void scheduleRequestTimeout(){
        requestTimeout.removeCallbacksAndMessages(null);
        requestTimeout.postDelayed(() -> {
            safeRun(() -> {
                try{
                    sockets.sendOp(buildOpStr(emergencyCall ? OperaterCode.OpEmergencyRejected : OperaterCode.OpPublishRejected, false));
                }catch (Exception e){
                    e.printStackTrace();
                }
            });
        },5000);
    }
    private void cancelRequestTimeout(){
        requestTimeout.removeCallbacksAndMessages(null);
    }

    private void broadcastPublishRemain(State s, int remain){
        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE, s.name());
        i.putExtra(EXTRA_REMAIN, remain);

        LocationSpeed locationSpeed = LocationSpeed.getInstance();
        PreferenceEntity pref = SharedPreferencesCache.getPreference();

        String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
        if (nickname.isEmpty())
            nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
        if(pref.showAddress){
            if(remain/3 %2 ==0){
                i.putExtra(EXTRA_MY_NAME, nickname);
            }else {
                if(SharedPreferencesCache.getPreference().showAddress){
                    i.putExtra(EXTRA_TALKER_ADDRESS, locationSpeed.getAddress());
                }
            }
        }else {
            i.putExtra(EXTRA_MY_NAME, nickname);
        }
        if(pref.showMySpeed){
//            i.putExtra(EXTRA_TALKER_SPEED, locationSpeed.getSpeed());
        }
        i.setPackage(getPackageName());

        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }
    private void broadcastSubscribeRemain(State s, OperatorEntity op, int remain){
        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE, s.name());
        i.putExtra(EXTRA_REMAIN, remain);
        if(op.user != null){
            String picUrl = buildUserPictureUrl(op.user.user_picture);
            i.putExtra(EXTRA_TALKER_PICTURE, picUrl);
            if(op.address != null){
                if(remain/3 %2 ==0){
                    i.putExtra(EXTRA_TALKER_NAME, op.user.user_nickname);
                }else {
                    i.putExtra(EXTRA_TALKER_ADDRESS, op.address);
                }
            }else {
                i.putExtra(EXTRA_TALKER_NAME, op.user.user_nickname);
            }
        }else {
            if(op.spd != null){
                i.putExtra(EXTRA_TALKER_SPEED, op.spd + " Km/h");
            }
        }
        if (emergencyReceived) {
            if (remain % 2 == 0) {
                i.putExtra(EXTRA_EMERGENCY_BLINK, true);
            } else i.putExtra(EXTRA_EMERGENCY_BLINK, false);
        }
        i.setPackage(getPackageName());

        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }

    private void broadcastOp(State s, OperatorEntity op, int remain){
        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE, s.name());
        if(remain >= 0 ) i.putExtra(EXTRA_REMAIN, remain);
        if(op != null){
            if(op.user != null) {
                i.putExtra(EXTRA_TALKER_NAME, op.user.user_nickname);
                String picUrl = buildUserPictureUrl(op.user.user_picture);
                if (picUrl != null) i.putExtra(EXTRA_TALKER_PICTURE, picUrl);}
            if(op.spd != null) i.putExtra(EXTRA_TALKER_SPEED,op.spd+" Km/h");
            if(op.code == OperaterCode.OpEmergencyCall) i.putExtra(EXTRA_EMERGENCY_BLINK, true);
        }
        i.setPackage(getPackageName());

        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }
    private void broadcastResetCallerInfo(){
        Intent i = new Intent(ACTION_STATE);
        if (SharedPreferencesCache.getPreference().showAddress) {

            String address= LocationSpeed.getInstance().getAddress();
            i.putExtra(EXTRA_TALKER_ADDRESS, address);
        }else {
            String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
            if (nickname.isEmpty())
                nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
            i.putExtra(EXTRA_MY_NAME, nickname);
        }
        i.putExtra(EXTRA_REMAIN, GlobalVars.PublishLimitTime);

        i.putExtra(EXTRA_TALKER_SPEED, "0 Km/h");
        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }
    private void broadcastCallerInfo(State s, ChannelsEntity channel){
        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE, s.name());
        i.putExtra(EXTRA_CHANNEL_BUTTON, getString(R.string.channel));
        i.putExtra(EXTRA_CHANNEL_NAME, channel.channel_title);
        i.putExtra(EXTRA_REMAIN, GlobalVars.PublishLimitTime);
        i.putExtra(EXTRA_USER_COUNT, GlobalVars.ChannelUserCount);

        String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
        if (nickname.isEmpty())
            nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
        i.putExtra(EXTRA_MY_NAME, nickname);
        i.setPackage(getPackageName());

        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }
    private void broadcastOpenIndividual(State s, ChannelsEntity channel){
        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE, s.name());
        i.putExtra(EXTRA_CHANNEL_BUTTON, getString(R.string.channel));
        i.putExtra(EXTRA_CHANNEL_NAME, channel.channel_title);

        String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
        if (nickname.isEmpty())
            nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
        i.putExtra(EXTRA_MY_NAME, nickname);
        i.setPackage(getPackageName());

        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }
    private void broadcastIndividualUser(String channel){
        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE, state.name());
        i.putExtra(EXTRA_CHANNEL_NAME, channel);
        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }

    private void broadcastChannelUser(State s, OperatorEntity op){
        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE, s.name());
        if(op != null){
            i.putExtra(EXTRA_USER_COUNT, op.chUs);
            GlobalVars.ChannelUserCount = op.chUs;
        }
        i.setPackage(getPackageName());

        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }

    private void postSimpleState(String msg){
        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE,state.name());
        i.setPackage(getPackageName());

        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
        broadcastToast(msg);
    }
    private void broadcastToast(String msg) {
        Toast.makeText(BaseApplication.getApplication().getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
        WsLog.w("[TalkieService] " + msg);
    }
    private void createChannelIfNeeded(){
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if(nm.getNotificationChannel(NOTI_CHANNEL_ID) == null){
                NotificationChannel ch = new NotificationChannel(
                        NOTI_CHANNEL_ID, "Talkie", NotificationManager.IMPORTANCE_LOW);
                ch.enableVibration(false);
                nm.createNotificationChannel(ch);
            }
        }
    }


    private void startForegroundWithMic(String title, String text) {
        Notification n = buildNotification(title, text);
        if(Build.VERSION.SDK_INT >= 34){
//            startForeground(NOTI_ID_PLAY, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        }else {
//            startForeground(NOTI_ID_PLAY, n);

        }
    }

    private void startForegroundWithPlayback(String title, String text){
        Notification n = buildNotification(title, text);
        if(Build.VERSION.SDK_INT >= 34){
//            startForeground(NOTI_ID_RECORD, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        }else{
//            startForeground(NOTI_ID_RECORD, n);
        }
    }

    private Notification buildNotification(String title, String text) {
        Intent launch = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, NOTI_CHANNEL_ID)
                .setVibrate(new long[]{0})
                .setSmallIcon(R.drawable.icon_app)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(true)
                .setContentIntent(pi)
                .build();

    }
    private void registerReceiversLegacy(){
        if(legacyReceiversRegistered) return;

        registerPhoneCall();

        registerMicKeyBroadcastReceiver();
//        registerBluetoothCallbacks();

        BeepSoundOperator.getInstance();

//        registerEarphoneReceiver();
        registerBluetoothEarphoneReceiver();
        registerAudioCallbacks();
        IntentFilter netFilter = new IntentFilter("android.net.conn.CONNECTIVITY_CHANGE");
        registerReceiver(NetworkStateReceiver.getInstance(), netFilter);

//        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        ComponentName comp = new ComponentName(getApplicationContext(), MediaButtonIntentReceiver.class);
        /*if(am != null){
            am.registerMediaButtonEventReceiver(comp);

            WsLog.i("Set Audio Mode to MODE_IN_COMMUNICATION for BT Headset");
            if(BluetoothManager.btInstance().proxy2 != null && BluetoothManager.btInstance().proxy2.getConnectedDevices().size() > 0){
                Log.d("Taro", "#1");
                am.setMode(AudioManager.MODE_IN_COMMUNICATION);
            } else {
                Log.d("Taro", "#2");
                am.setMode(AudioManager.MODE_NORMAL);
            }
        }*/

        legacyReceiversRegistered =true;
    }

    private void unregisterReceiversLegacy(){
        if(!legacyReceiversRegistered) return;

        unregisterBluetoothCallback();
//        unregisterEarphoneReceiver();
        unregisterAudioCallbacks();
        unregisterMicKeyBroadcastReceiver();

        try{
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            ComponentName comp = new ComponentName(getApplicationContext(), MediaButtonIntentReceiver.class);
            if(am != null){
                am.unregisterMediaButtonEventReceiver(comp);
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        legacyReceiversRegistered = false;
    }

    private boolean phoneCallRegistered = false;
    private void registerPhoneCall(){
        if(phoneCallRegistered) return;
        WtCallReceiver.setCallEventHandler(new Handler(new Handler.Callback(){
            @Override
            public boolean handleMessage(@NonNull Message msg) {
                switch (msg.what){
                    case WtCallReceiver.CallEvent_CallStarted:
                        switch (state){
                            case TALKING:
                                WsLog.v("stop talking");
                                work.post(() -> safeRun(() -> {
                                    try{
                                        sockets.sendOp(
                                                buildOpStr(OperaterCode.OpPublishInterrupted, false));
                                    }catch (IOException e){
                                        e.printStackTrace();
                                    }
                                }));
                                if(emergencyCall) stopEmergencyCall();
                                else stopPublishing();
                                break;
                            case HEARING:
                                WsLog.v("stop Playing");
                                work.post(() -> safeRun(() -> sockets.pausePlayer()));
                                break;
                            default :
                                break;
                        }
                        break;
                    case WtCallReceiver.CallEvent_CallEnded: {
                        /*BluetoothManager.btInstance()
                                .checkBluetoothConnectionWithThread(getApplicationContext());*/

                        if(state == State.HEARING){
                            WsLog.v("start hearing");
                            work.post(() ->
                                safeRun(() ->
                                {
                                    try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
                                    try { sockets.startPlay(); } catch (IOException ignored) {}
                                }));
                        }
                        break;
                    }
                }
                return true;
            }
        }));

        IntentFilter filter = new IntentFilter("android.intent.action.PHONE_STATE");
        filter.addAction("android.intent.action.NEW_OUTGOING_CALL");
        getApplicationContext().registerReceiver(WtCallReceiver.getInstance(), filter);

        phoneCallRegistered = true;
    }

    private void unregisterPhoneCall(){
        if(!phoneCallRegistered) return;
        try{
            getApplicationContext().unregisterReceiver(WtCallReceiver.getInstance());
        }catch (Exception e){
            e.printStackTrace();
        }
        phoneCallRegistered = true;
    }

    private boolean flagMicKeyReceiverRegistered = false;
    private void registerMicKeyBroadcastReceiver(){
        if(micKeyBroadcastReceiver != null) return;
        micKeyBroadcastReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {

                String a = intent.getAction();
                try{
                    if(GlobalVars.IntentKeyMediaButton.equals(a)){
                        onPttEvent(MotionEvent.ACTION_DOWN);
                    } else if(GlobalVars.IntentKeySeecodeBtnPress.equals(a)){
                        onPttEvent(MotionEvent.ACTION_DOWN);
                    }else if(GlobalVars.IntentKeySeecodeBtnRelease.equals(a)){
                        onPttEvent(MotionEvent.ACTION_UP);
                    }
                    abortBroadcast();
                } catch (RuntimeException e) {
                    e.printStackTrace();
                }
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(GlobalVars.IntentKeyMediaButton);
        f.addAction(GlobalVars.IntentKeySeecodeBtnPress);
        f.addAction(GlobalVars.IntentKeySeecodeBtnRelease);
        f.setPriority(1000);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(micKeyBroadcastReceiver, f,Context.RECEIVER_NOT_EXPORTED);
        }else {
            registerReceiver(micKeyBroadcastReceiver, f);
        }
        flagMicKeyReceiverRegistered = true;
    }

    private void unregisterMicKeyBroadcastReceiver(){
        if(micKeyBroadcastReceiver != null){
            try {unregisterReceiver(micKeyBroadcastReceiver);} catch (Exception e) {
                e.printStackTrace();
            }
            micKeyBroadcastReceiver = null;
        }
    }

    private void registerBluetoothCallbacks(){
        BluetoothManager.btInstance()
                .registerBluetoothReceiver(getApplicationContext());
        BluetoothManager.btInstance()
                .setOnBluetoothStatusListener(connected -> {
                    work.post(() -> {
                        try { sockets.releasePlayer();}catch (Exception e){
                            e.printStackTrace();
                        }
                        WsLog.e("bluetooth changed: releasePlayer");
                    });
                    Intent i = new Intent(ACTION_STATE);
                    i.putExtra(EXTRA_STATE, state.name());
                    i.putExtra(EXTRA_MY_BLUETOOTH, connected);
                    i.setPackage(getPackageName());
                    LocalBroadcastManager.getInstance(this).sendBroadcast(i);
                });
        BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getApplicationContext());
    }
    private void unregisterBluetoothCallback(){
        try{
            BluetoothManager.btInstance().unregisterBluetoothReceiver(this);
        }catch (Exception e){
            e.printStackTrace();
        }
    }
    void registerEarphoneReceiver() {
        if (earphoneIntentReceiver == null) {
            earphoneIntentReceiver = new EarphoneIntentReceiver();
            earphoneIntentReceiver.setOnstatusChangeListener(new EarphoneIntentReceiver.OnStatusChangeListener() {
                @Override
                public void onChange(boolean connected) {
                    Intent i = new Intent(EARPHONE_STATE);
                    i.putExtra(EXTRA_MY_EARPHONE, connected);
                    i.putExtra(EXTRA_MY_EARPHONE_BT, false);
                    i.setPackage(getPackageName());
                    LocalBroadcastManager.getInstance(TalkieService.this).sendBroadcast(i);
                }
            });
        }
        IntentFilter filter = new IntentFilter(Intent.ACTION_HEADSET_PLUG);
        registerReceiver(earphoneIntentReceiver, filter);
    }


    private void unregisterEarphoneReceiver(){
        if (earphoneIntentReceiver != null) {
            try {
                getApplicationContext().unregisterReceiver(earphoneIntentReceiver);
            } catch (Exception e) {
            }
        }
    }

    private void registerBluetoothEarphoneReceiver(){
        bluetoothEarphoneReceiver = new BroadcastReceiver(){
            @Override
            public void onReceive(Context context, Intent intent) {
                if (AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED.equals(intent.getAction())) {
                    int state = intent.getIntExtra(AudioManager.EXTRA_SCO_AUDIO_STATE, -1);

                    if (state == AudioManager.SCO_AUDIO_STATE_CONNECTED) {
                        Log.d("SCO", "SCO CONNECTED!");
                        GlobalVars.SCOConnected = true;
                    }

                    if (state == AudioManager.SCO_AUDIO_STATE_DISCONNECTED) {
                        Log.d("SCO", "SCO DISCONNECTED");
                    }
                }
            }
        };
        IntentFilter filter = new IntentFilter(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED);
        registerReceiver(bluetoothEarphoneReceiver, filter);

    }
    private void registerNetworkStateReceiver(){
        IntentFilter filter = new IntentFilter("android.net.conn.CONNECTIVITY_CHANGE");
        getApplicationContext().registerReceiver(NetworkStateReceiver.getInstance(), filter);
    }

    public static boolean myEar = false;
    public static boolean myBlu = false;

    private void registerAudioCallbacks(){
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        AudioDeviceCallback audioDeviceCallback = new AudioDeviceCallback() {
            @Override
            public void onAudioDevicesAdded(AudioDeviceInfo[] addedDevices) {
                Log.d("AUDIO_CALLBACK", "Device Added");
                Intent i = new Intent(EARPHONE_STATE);
/*
                i.putExtra(EXTRA_MY_EARPHONE, true);
                i.putExtra(EXTRA_MY_EARPHONE_BT, true);*/


                for( AudioDeviceInfo a : addedDevices){
                    switch (a.getType()){
                        case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
                            i.putExtra(EXTRA_MY_EARPHONE_BT, true);
                            i.putExtra(EXTRA_MY_EARPHONE, false);
                            myBlu = true;
                            LocalBroadcastManager.getInstance(BaseApplication.getApplication()).sendBroadcast(i);
                            break;
                        case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
                            i.putExtra(EXTRA_MY_EARPHONE_BT, true);
                            i.putExtra(EXTRA_MY_EARPHONE, false);
                            myBlu = true;
                            LocalBroadcastManager.getInstance(BaseApplication.getApplication()).sendBroadcast(i);
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                try {
                                    audioManager.setSpeakerphoneOn(false);
                                    audioManager.setCommunicationDevice(a);
//                                        audioManager.startBluetoothSco();

                                }catch (Exception e){
                                    e.printStackTrace();
                                }
                            }else {
                                audioManager.startBluetoothSco();
                            }

                            break;
                        case AudioDeviceInfo.TYPE_USB_HEADSET:
                        case AudioDeviceInfo.TYPE_WIRED_HEADSET:
                        case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
                            i.putExtra(EXTRA_MY_EARPHONE, true);
                            i.putExtra(EXTRA_MY_EARPHONE_BT, false);
                            myEar = true;
                            LocalBroadcastManager.getInstance(BaseApplication.getApplication()).sendBroadcast(i);
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                try {
                                    audioManager.setCommunicationDevice(a);
                                }catch (Exception e){
                                    e.printStackTrace();
                                }
                            }else {
                                audioManager.startBluetoothSco();
                            }
                            audioManager.setSpeakerphoneOn(false);
                            break;
                    }
                }

            }

            @Override
            public void onAudioDevicesRemoved(AudioDeviceInfo[] removedDevices) {
                Intent i = new Intent(EARPHONE_STATE);

                i.putExtra(EXTRA_MY_EARPHONE, false);
                i.putExtra(EXTRA_MY_EARPHONE_BT, false);
                LocalBroadcastManager.getInstance(BaseApplication.getApplication()).sendBroadcast(i);
                for(AudioDeviceInfo a : removedDevices){
                    switch (a.getType()){
                        case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
                        case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                audioManager.clearCommunicationDevice();
                                myBlu = false;
                                if(!SharedPreferencesCache.getPreference().useMediaVolume){
                                    audioManager.setSpeakerphoneOn(true);
                                }
                            }else {
                                audioManager.stopBluetoothSco();
                            }
                            break;
                        case AudioDeviceInfo.TYPE_USB_HEADSET:
                        case AudioDeviceInfo.TYPE_WIRED_HEADSET:
                        case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
                            myEar = false;
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                audioManager.clearCommunicationDevice();

                                myBlu = false;
                                if(!SharedPreferencesCache.getPreference().useMediaVolume){
                                    audioManager.setSpeakerphoneOn(true);
                                }
                            }else {
                                audioManager.stopBluetoothSco();
                            }
                            break;
                    }
                }
            }
        };
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, null);
    }
    private void unregisterAudioCallbacks(){
        if(audioManager != null && audioDeviceCallback != null && Build.VERSION.SDK_INT>= Build.VERSION_CODES.M){
            audioManager.unregisterAudioDeviceCallback(audioDeviceCallback);
        }
    }
    private void registerHeadsetBroadcasts(){
        headsetReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String a = intent.getAction();
                if(AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(a)){
                    checkEarphones();
                }else if(AudioManager.ACTION_HEADSET_PLUG.equals(a)){
                    checkEarphones();
                }
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        f.addAction(AudioManager.ACTION_HEADSET_PLUG);
        registerReceiver(headsetReceiver, f);
    }
    private void unregisterHeadsetBroadcasts(){
        try {unregisterReceiver(headsetReceiver);} catch(Exception e){
            e.printStackTrace();
        }
    }
    private void checkEarphones(){
        boolean now = detectWiredHeadsetConnected();
    }
    private boolean detectWiredHeadsetConnected(){
        if (audioManager == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            for (AudioDeviceInfo d : audioManager.getDevices(AudioManager.GET_DEVICES_ALL)) {
                int t = d.getType();
                if (t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                        || t == AudioDeviceInfo.TYPE_WIRED_HEADSET
                        || t == AudioDeviceInfo.TYPE_USB_HEADSET) return true;
            }
            return false;
        } else {
            return audioManager.isWiredHeadsetOn();
        }
    }


    private void setState(State s) {
        state = s;
        isRecording = (s == State.TALKING);
        isPlaying = (s == State.HEARING);

        Intent i = new Intent(ACTION_STATE);
        i.putExtra(EXTRA_STATE, s.name());
        i.setPackage(getPackageName());
        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }


    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    private void safeRun(Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }
    @Nullable
    private String buildUserPictureUrl(@Nullable String userPic) {
        if (userPic == null || userPic.trim().isEmpty()) return null;
        // 기존 유틸이 있으면 그걸 사용:
        // return GlobalVars.GetUserPictureFullPath(userPic);
        // 없으면 서버 베이스 URL과 조합:
        return GlobalVars.GetUserPictureFullPath(userPic);
    }

    private void onIndividualUserListReceived(OperatorEntity op){
        Intent i = new Intent(ACTION_STATE);
        i.putParcelableArrayListExtra(EXTRA_INDIVIDUAL_USER_INFO, (ArrayList<? extends Parcelable>) op.chUserInfo);
        LocalBroadcastManager.getInstance(this).sendBroadcast(i);

    }
    private void onIndividualRequest(OperatorEntity op){
        switch (state) {
            case HEARING:
                stopSubscribe();
                break;
            case TALKING:
                if (emergencyCall) stopEmergencyCall();
                else stopPublishing();
                break;
        }

        String channelTitle = IndividualClass.buildChannelTitle(op.user);
        GlobalVars.ChannelId = op.cid;
        GlobalVars.ChannelTitle = channelTitle;

        new Thread(new Runnable() {
            @Override
            public void run() {
                OperatorEntity mediaOp = new OperatorEntity(OperaterCode.OpRecieverInfo);
                mediaOp.cid = op.cid;

                try {
                    sockets.sendOp(sockets.getMediaSocket(), buildOpStr(mediaOp, true));
                } catch (IOException e) {
                    e.printStackTrace();
                }

                if (SharedPreferencesCache.getPreference().tts && !WtCallReceiver.isOnCall()) {
                    try {
                        Thread.sleep(500);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    TTSClass.ttsInstecne().speech(op.user.user_nickname + getString(R.string.indi_text));
                } else {
                }

            }
        }).start();

        OperatorEntity chatOp = new OperatorEntity(OperaterCode.OpUserInfo);
        chatOp.cid = op.cid;
        sockets.sendOpInThread(buildOpStr(chatOp, true));
        broadcastIndividualUser(channelTitle);
    }
    private void onUsersInfoReceived(OperatorEntity op){
        Intent i = new Intent(ACTION_STATE);
        i.putParcelableArrayListExtra(EXTRA_CHANNEL_USER_INFO, (ArrayList<? extends Parcelable>) op.chUserInfo);
        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }

    private void scheduleReconnect(){
        connState = ConnectionState.CONNECTING;
        if (isDestroyed) return;
        if (reconnecting) return;
        reconnecting = true;
        work.post(() -> {
            try {
                sockets.stopKeepConnection();
                sockets.stopOpReader();    // OperatorReader 종료
                sockets.stopSockets();     // playerSocket/chatSocket/recorderSocket close
            } catch (Throwable t) {
                t.printStackTrace();
            }
        });
        int delay = Math.min(RECONNECT_BASE_DELAY_MS * Math.max(1, reconnectAttempt + 1), RECONNECT_MAX_DELAY_MS);

        work.postDelayed(reconnectRunnable, 0);
    }

    private final Runnable reconnectRunnable = new Runnable(){
        @Override
        public void run() {
            if(isDestroyed) return;

            if(!isNetworkAvailable()){
                reconnecting = false;
                reconnectAttempt = Math.min(reconnectAttempt + 1, 15);
                scheduleReconnect();
                return;
            }
            try {
                reconnectAttempt = Math.min(reconnectAttempt + 1, 15);
                WsLog.w("[Reconnect] attempt" + reconnectAttempt);
                Toast.makeText(getApplicationContext(), "연결 재시도 중", Toast.LENGTH_SHORT).show();
                safeRun(() -> {
                    sockets.stopPlay();
                    sockets.stopRecord();
                    sockets.stopSockets();
                    sockets.stopOpReader();
                    sockets.stopKeepConnection();
                    sockets.releasePlayer();
                });
                ChannelsEntity channel = SharedPreferencesCache.getLastChannel();
                if(channel != null){
                    new Handler().postDelayed(
                            () ->{

                                joinChannel(channel);
                            },
                            3000
                    );
                }

            }catch (Throwable t){
                t.printStackTrace();
                reconnecting = false;
                scheduleReconnect();
            }

            reconnecting = false;
        }
    };
    private boolean isNetworkAvailable() {

        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Network nw = cm.getActiveNetwork();
                if (nw == null) return false;
                NetworkCapabilities caps = cm.getNetworkCapabilities(nw);
                return caps != null && (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                        || caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                        || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
            } else {
                NetworkInfo ni = cm.getActiveNetworkInfo();
                return ni != null && ni.isConnected();
            }
        } catch (Throwable ignore) {
            return false;
        }
    }

    private void runAfterScoReady(Runnable action) {
        action.run();
    }



    private void playNotificationSound(String sound, boolean isStart){
        if(isStart){
            if(GlobalVars.startSoundUri != null){
                BeepSoundOperator.getInstance().SoundPoolKeyOnPlayById(this, GlobalVars.startSoundUri);
            }else{
                BeepSoundOperator.getInstance().SoundPoolKeyOnPlay();
            }
        }else{
            if(GlobalVars.finishSoundUri != null){
                BeepSoundOperator.getInstance().SoundPoolKeyOffPlayById(this, GlobalVars.finishSoundUri);
            }else{
                BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
            }
        }
    }

}
