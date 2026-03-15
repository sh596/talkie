package com.windnsoft.smartwalkietalkie.service;

import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeChannelIsFull;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeOk;
import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.buildOpStr;
import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.socketInstance;
import static com.windnsoft.smartwalkietalkie.Util.Utils.delay;
import static com.windnsoft.smartwalkietalkie.Util.Utils.resolveNickname;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.ACTION_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.DIALOG_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EARPHONE_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_CHANNEL_BUTTON;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_CHANNEL_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_CHANNEL_USER_INFO;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_DIALOG_MESSAGE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_DIALOG_TYPE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_EMERGENCY_BLINK;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_INDIVIDUAL_USER_INFO;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_MY_EARPHONE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_MY_EARPHONE_BT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_MY_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_REMAIN;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_ADDRESS;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_EARPHONE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_EARPHONE_BT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_PICTURE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_SPEED;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_COUNT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_ID;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_LAT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_LNG;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.TALKER_EARPHONE_STATE;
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
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.wifi.WifiManager;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.util.Log;
import android.view.KeyEvent;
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
import com.windnsoft.smartwalkietalkie.MediaControl.SilentPlayer;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Receiver.NetworkStateReceiver;
import com.windnsoft.smartwalkietalkie.Receiver.WtCallReceiver;
import com.windnsoft.smartwalkietalkie.SocketControl.OnOpeaterListener;
import com.windnsoft.smartwalkietalkie.SocketControl.OperaterCode;
import com.windnsoft.smartwalkietalkie.SocketControl.OperatorEntity;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;


import java.io.IOException;
import java.io.StringReader;
import java.lang.reflect.Type;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class TalkieService extends Service {

    private static final int NOTIFICATION_ID = 1;
    private static final String NOTI_CHANNEL_ID = "talkie";

    private boolean legacyReceiversRegistered = false;

    private AudioManager audioManager;
    private BroadcastReceiver micKeyBroadcastReceiver;
    private MediaSession mediaSession;

    private volatile boolean isDestroyed = false;

    private static final long ADDRESS_UPDATE_INTERVAL_MS = 3000; // 3초

    private static final int NOTI_ID_PLAY    = 1002;


    enum ConnectionState { DISCONNECTED, CONNECTING, CONNECTED }
    private volatile ConnectionState connState = ConnectionState.DISCONNECTED;

    int countdownTime = 5;
    private final IBinder binder = new LocalBinder();
    private final AtomicBoolean isScoStarting = new AtomicBoolean(false);

    // 재접속 시 입장/퇴장 중복 알림 방지용 맵 (userId -> Runnable)
    private final Map<Long, Runnable> pendingLeaveTasks = new ConcurrentHashMap<>();
    private final Map<Long, Runnable> pendingEnterTasks = new ConcurrentHashMap<>();

    public void openUserInfo() {
        socketInstance().sendOpInThread(buildOpStr(OperaterCode.OpUsersInfoInChannel, false));
//        onCall(true);
    }

    public void openIndividualUser() {
        socketInstance().sendOpInThread(buildOpStr(OperaterCode.OpIndividualUserList, true));
    }

    public void requestIndividual(UserEntity destUser) {
        UserEntity curUser = SharedPreferencesCache.getCurrentUser();

        if (state == State.TALKING) {
            if (emergencyCall) {
                stopEmergencyCall();
            } else {
                stopPublishing();
            }
        }

        if (socketInstance().isPlaying()){
            stopSubscribe();
        }

        String cid = IndividualClass.buildChannelId(curUser.id, destUser.id);
        GlobalVars.ChannelId = cid;

        OperatorEntity op = new OperatorEntity(OperaterCode.OpIndividualRequest);
        op.cid = cid;
        op.indiUid = destUser.id;

        socketInstance().sendOpInThread(buildOpStr(op, true));

        if (!WtCallReceiver.isOnCall()) {
            delay(500);
            String nickname = resolveNickname();
            ttsSpeech(nickname);
            socketInstance().pausePlayer();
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
    private final int minMillsFinishedRecordDelay = millsFinishedSignalDelay + 300;

    // enableMic 토글용
    private final Handler micDelayHandler = new Handler(msg -> {
        switch (msg.what) {
            case 0: enableMic = true;  break;
            case 1: enableMic = false; break;
        }
        return true;
    });

    //송신 타이머
    private final Handler publishTimer = new Handler();
    //요청 타임아웃 핸들러
    private final Handler requestTimeout = new Handler();
    //수신 타이머
    private final Handler subscribeTimer = new Handler();
    //마이크 사용 가능여부
    private boolean enableMic = true;
    //송신 시간
    private int talkTimes = 0;
    //비동기용 워커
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
    public enum DialogType { NORMAL, DOUBLE }

    private volatile State state = State.WAIT;


    public void remainTimeExtension() {
        if(GlobalVars.PublishLimitTime - talkTimes <= 20){
            talkTimes = GlobalVars.PublishLimitTime - 60;
        }
    }
    //PTT 이벤트
    public void onPttEvent(int action){
        if (isReconnecting) return;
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
                    Intent i = createStateIntent(state);
                    i.putExtra("need_open_channel_list", true);
                    sendLocalBroadcast(i);
                    return;
                }
                switch (state) {
                    case WAIT:
                        if(WtCallReceiver.isOnCall()) return;
                        setState(State.REQUEST);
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

    Handler stopRecordHandler = new Handler(msg -> {
        final int msgStop = 1;
        if (msg.what == msgStop) {
            work.post(() -> {
                socketInstance().stopRecord();
                try {
                    socketInstance().sendOp(
                            buildOpStr(
                                    emergencyCall ? OperaterCode.OpEmergencyFinished : OperaterCode.OpPublishFinished,
                                    false
                            ));
                } catch (IOException e) {
                    WsLog.e(e.toString());
                }
            });
        }
        return false;
    });
    @Override
    public void onCreate() {
        super.onCreate();
        WsLog.i("[TalkieService] onCreate");

        initWakeLock();
        initWifiLock();
        initWorker();
        initMediaSession();

        createChannelIfNeeded();

        BeepSoundOperator.getInstance();
        TTSClass.ttsInstecne().initialize();

        ChannelsEntity channel = SharedPreferencesCache.getLastChannel();
        if(channel != null){
            joinChannel(channel);
        }

        registerReceiversLegacy();
        setupSocketInstanceInService();
        startAddressUpdates();
        LocationSpeed.getInstance().start();
    }

    private void initMediaSession() {
        ComponentName eventReceiver = new ComponentName(getPackageName(), MediaButtonIntentReceiver.class.getName());
        mediaSession = new MediaSession(this, "TalkieService");
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override
            public boolean onMediaButtonEvent(@NonNull Intent mediaButtonIntent) {
                KeyEvent keyEvent = mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                if (keyEvent != null) {
                    int action = keyEvent.getAction();
                    int keyCode = keyEvent.getKeyCode();

                    // PTT용으로 사용할 키코드 세분화 필터링
                    boolean isPttKey = (keyCode == KeyEvent.KEYCODE_HEADSETHOOK ||
                            keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                            keyCode == KeyEvent.KEYCODE_MEDIA_PLAY ||
                            keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE ||
                            keyCode == KeyEvent.KEYCODE_MEDIA_STOP ||
                            keyCode == KeyEvent.KEYCODE_CALL);

                    if (isPttKey) {
                        onPttEvent(action);
                    }
                }
                return true;
            }
        });

        PlaybackState state = new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_STOP)
                .setState(PlaybackState.STATE_PLAYING, 0, 1.0f)
                .build();
        mediaSession.setPlaybackState(state);
        mediaSession.setActive(true);
    }

    private void initWorker() {
        worker = new HandlerThread("TalkieWorker");
        worker.start();
        work = new Handler(worker.getLooper());
    }

    private void initWifiLock() {
        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Talkie::WifiHighPerf");
        wifiLock.setReferenceCounted(false);
        wifiLock.acquire();
    }

    private void initWakeLock() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Talkie::SocketWake");
        wakeLock.setReferenceCounted(false); // 중복 acquire 방지에 유용
        if (wakeLock != null) {
            wakeLock.acquire(3600*1000L);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        Notification idle = buildNotification("워키토키 대기 중", "네트워크 연결 유지");

        try{
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                int serviceTypes = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK | ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                        |ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC;

                startForeground(NOTIFICATION_ID, idle, serviceTypes);
            }
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                int serviceTypes = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK |
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;

                startForeground(NOTIFICATION_ID, idle, serviceTypes);
            }
            else {
                startForeground(NOTI_ID_PLAY, idle);
            }
        }catch (Exception e){
            WsLog.e(e.toString());
        }

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        LocationSpeed.getInstance().stop();
        SilentPlayer.getInstance().stop();
        HotWordManager.getInstance(this).stopListening();
        isDestroyed = true;
        WsLog.i("[TalkieService] onDestroy");

        if (mediaSession != null) {
            mediaSession.setActive(false);
            mediaSession.release();
        }

        publishTimer.removeCallbacksAndMessages(null);
        requestTimeout.removeCallbacksAndMessages(null);
        subscribeTimer.removeCallbacksAndMessages(null);

        if (work != null) work.removeCallbacksAndMessages(null);
        safeRun(() -> {
            if(socketInstance().isPlaying()) socketInstance().pausePlayer();
            if(socketInstance().isRecording()) socketInstance().pauseRecord();
            socketInstance().stopOpReader();
            socketInstance().stopKeepConnection();
            socketInstance().releasePlayer();

        });

        unregisterReceiversLegacy();
        stopAddressUpdates();

        if(worker != null)worker.quitSafely();

        try{
            stopForeground(true);
        }catch (Exception e){
            WsLog.e(e.toString());
        }
        try { if (wifiLock != null && wifiLock.isHeld()) wifiLock.release(); } catch (Throwable t) { WsLog.e(t.toString()); }
        try { if (wakeLock != null && wakeLock.isHeld()) wakeLock.release(); } catch (Throwable t) { WsLog.e(t.toString()); }
    }

    void startSocket() {
        if(isDestroyed) return;
        safeRun(() -> new Thread(() -> {
            try {
                socketInstance().startPlaySocket();
                socketInstance().startChatSocket();
                socketInstance().startKeepConnection();

                WsLog.w("[startSocket] playerSocket=" + socketInstance().getMediaSocket()
                        + ", chatSocket=" + socketInstance().getChatSocket());
                connState = ConnectionState.CONNECTED;

            } catch (IOException e) {
                WsLog.e(e.toString());
                Intent i = new Intent(DIALOG_STATE);
                i.putExtra(EXTRA_DIALOG_MESSAGE, getString(R.string.network_cannot_access));
                i.putExtra(EXTRA_DIALOG_TYPE, DOUBLE.name());
                i.setPackage(getPackageName());
                LocalBroadcastManager.getInstance(getApplicationContext()).sendBroadcast(i);

                if (connState == ConnectionState.CONNECTING) {
                    connState = ConnectionState.DISCONNECTED;
                }
            }
        }).start());
    }
    private void showNormalDialog(String msg){
        Intent i = new Intent(DIALOG_STATE);
        i.putExtra(EXTRA_DIALOG_MESSAGE, msg);
        i.putExtra(EXTRA_DIALOG_TYPE, NORMAL.name());
        i.setPackage(getPackageName());
        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }
    Handler reconnectHandler = new Handler(Looper.getMainLooper());
    boolean isReconnecting = false; // 중복 재연결 방지
    private void setupSocketInstanceInService() {


        socketInstance().setHandler(null);
        socketInstance().setListener(new OnOpeaterListener() {
            final int whatServiceCheckMsg = 1;
            final int whatRestartApp = 404;

            final Handler handler = new Handler(msg -> {
                switch (msg.what) {
                    case whatServiceCheckMsg:
                        safeRun(() -> {
                            if (state.equals(State.TALKING) || state.equals(State.REQUEST)) stopPublishing();
                            if (state.equals(State.HEARING)) stopSubscribe();
                        });
                        postSimpleState("네트워크 불안정");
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
                    op = convertJsonToOp(msg);
                }catch (Exception e){
                    WsLog.e(e.toString());
                    return;
                }
                if(op == null){
                    WsLog.e("Operater Not Found");
                    return;
                }
                WsLog.d(op.toString());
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
                        GlobalVars.alreadyLeaveUserList.remove(op.user.id);
                        if (SharedPreferencesCache.getPreference().useJoinChannelTTS)
                            TTSClass.ttsInstecne().speech(op.user.user_nickname + "입장");
                        broadcastChannelUser(state, op);
                        break;
                    case OperaterCode.OpUserLeaveChannel:
                        if(SharedPreferencesCache.getPreference().useJoinChannelTTS){
                            TTSClass.ttsInstecne().speech(op.user.user_nickname + "퇴장");
                        }
                        broadcastLocationRemove(state, op.user);
                        broadcastChannelUser(state, op);
                        break;
                    case OperaterCode.OpUserNumbersInChannel:
                        broadcastChannelUser(state, op);
                        break;
                    case OperaterCode.OpPublishStarted:
                    case OperaterCode.OpPublicationUnderway:
                        if(op.user.id != SharedPreferencesCache.getCurrentUser().id)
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
                    case OperaterCode.OpUserOnCallReceive:
                        if (op.user.id == SharedPreferencesCache.getCurrentUser().id) {
                            break;
                        }
                        if (WtCallReceiver.isOnCall()) {
                            break;
                        }
                        if(op.user.onCall){
                            if(SharedPreferencesCache.getPreference().useOnCallStartNoti)
                                TTSClass.ttsInstecne().speech(op.user.user_nickname +" 전화 중");
                        }else{
                            if(SharedPreferencesCache.getPreference().useOnCallEndNoti)
                                TTSClass.ttsInstecne().speech(op.user.user_nickname +" 전화 종료");
                        }
                        break;
                    case OperaterCode.OpUserLocation:
                        if(op.user.id == SharedPreferencesCache.getCurrentUser().id)
                            break;
                        broadcastLocation(state, op.user);


                        break;
                }
            }

            @Override
            public void onChannelClosed() {
                connState = ConnectionState.DISCONNECTED;
                handler.sendEmptyMessage(whatServiceCheckMsg);
                connect();
            }

            @Override
            public void onSocketError(Socket socket) {
                handler.sendEmptyMessage(whatServiceCheckMsg);
                WsLog.d("소켓 에러 발생! 5초 후 재시도합니다.");
                connect();
            }
            private void scheduleNextRetry() {
                reconnectHandler.removeCallbacksAndMessages(null);
                reconnectHandler.postDelayed(this::connect, 5000); // 5초 대기
            }
            private void connect() {
                if (isReconnecting) return;
                isReconnecting = true;
                new Thread(() -> {
                    try {
                        WsLog.d("서버 연결 시도 중...");
                        socketInstance().checkSockets();
                        WsLog.i("서버 연결 성공!");
                        isReconnecting = false;
                    } catch (Exception e) {
                        WsLog.e("연결 실패: " + e.getMessage());
                        scheduleNextRetry();
                        isReconnecting = false;
                    }
                }).start();
            }
        });

    }



    private static OperatorEntity convertJsonToOp(String msg) {
        final OperatorEntity op;
        Gson gson = new GsonBuilder().create();
        JsonReader reader = new JsonReader(new StringReader(msg));
        reader.setLenient(true);
        op = gson.fromJson(reader, OperatorEntity.class);
        return op;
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
        Intent i = createStateIntent(State.HEARING);
        i.putExtra(EXTRA_EMERGENCY_BLINK, true);
        sendLocalBroadcast(i);
    }
    private void onCall(boolean isCall){
        OperatorEntity op = new OperatorEntity();
        op.code =OperaterCode.OpOnCallUser;
        op.cid = GlobalVars.ChannelId;
        op.user = SharedPreferencesCache.getCurrentUser();
        op.user.user_nickname = resolveNickname() ;
        op.user.onCall = isCall;


        try {
            socketInstance().sendOpInThread(buildOpStr(op));
        } catch (Exception e) {
            WsLog.e(e.toString());
        }
    }

    public void sendLocationData(float lat, float lng){
        OperatorEntity op = new OperatorEntity();
        op.code =OperaterCode.OpSendLocation;
        op.cid = GlobalVars.ChannelId;
        op.user = SharedPreferencesCache.getCurrentUser();
        op.user.user_nickname = resolveNickname() ;
        op.user.lat = lat;
        op.user.lng = lng;
        op.user.onCall = isPhoneCall;
        try {
//            socketInstance().sendOpInThread(buildOpStr(op));
        } catch (Exception e) {
            WsLog.e(e.toString());
        }
    }

    public void requestEmergency(){
        if(emergencyCall) return;
        emergencyCall = true;
        if (state == State.HEARING) {
            socketInstance().pausePlayer();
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
                op.address = address;
            }
            op.ear = myEar;
            op.blu = myBlu;
            op.code = OperaterCode.OpEmergencyCall;
            safeRun(() -> {
                try {
                    socketInstance().sendOp(buildOpStr(op));
                } catch (IOException e) {
                    WsLog.e(e.toString());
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

    private void handleJoinError() {
        if (connState == ConnectionState.CONNECTING) {
            connState = ConnectionState.DISCONNECTED;
        }
    }

    public void joinChannel(final ChannelsEntity channel){
        if (isDestroyed) return;
        stopActiveMediaSessions();

        HttpRequestParams params = HttpRequestParams.getInstance().buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathChannelList);

        HttpRequestAsync.excute(params,
                new HttpRequestAsync.OnCompleteListener() {
                    @Override
                    public void onFail(String result) {
                        Toast.makeText(getApplicationContext(), getString(R.string.network_failure), Toast.LENGTH_SHORT).show();
                        handleJoinError();
                    }

                    @Override
                    public void onError(int code, String result) {
                        Toast.makeText(getApplicationContext(), getString(R.string.network_error), Toast.LENGTH_SHORT).show();
                        handleJoinError();
                    }

                    @Override
                    public void onSuccess(String result) {
                        try {
                            Gson gson = new GsonBuilder().create();
                            Type listType = new TypeToken<ArrayList<ChannelsEntity>>() {
                            }.getType();
                            ArrayList<ChannelsEntity> list = gson.fromJson(result, listType);
                            ChannelsEntity channelsEntity = list.stream().filter(c -> c.id == channel.id).findFirst().orElse(null);
                            if(channelsEntity == null){
                                handleJoinError();
                                return;
                            }
                            ChannelsOperator.join(channelsEntity, new HttpRequestAsync.OnCompleteListener() {
                                @Override
                                public void onSuccess(String result) {
                                    connState = ConnectionState.CONNECTED;
                                    if (result == null || result.isEmpty()) {
                                        onError(ResponseCodes.CodeUnknownException, result);
                                        return;
                                    }

                                    Gson gson = new Gson();
                                    ResponseMessageEntity res = gson.fromJson(result, ResponseMessageEntity.class);
                                    if (res == null) {
                                        onError(ResponseCodes.CodeUnknownException, result);
                                        return;
                                    }
                                    switch (res.code) {
                                        case CodeOk:

                                            SilentPlayer.getInstance().play();
                                            GlobalVars.ChannelId = channelsEntity.id + "";
                                            GlobalVars.ChannelTitle = channelsEntity.channel_title;
                                            if(channelsEntity.channel_duration == 0){
                                                GlobalVars.PublishLimitTime = Integer.MAX_VALUE;
                                            }else{
                                                GlobalVars.PublishLimitTime = (int) channelsEntity.channel_duration;
                                            }

                                            setState(State.WAIT);

                                            startSocket();
                                            broadcastCallerInfo(state,channelsEntity);

                                            SharedPreferencesCache.setLastChannel(channelsEntity);
                                            if (channelsEntity.channel_pw != null && !channelsEntity.channel_pw.isEmpty())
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
                                    handleJoinError();
                                }

                                @Override
                                public void onError(int code, String result) {
                                    showNormalDialog(getString(R.string.network_error));
                                    handleJoinError();
                                }
                            });
                        } catch (Exception e) {
                            WsLog.e(e.toString());
                            Toast.makeText(getApplicationContext(), getString(R.string.network_error) + "(e200)", Toast.LENGTH_SHORT).show();
                            handleJoinError();
                        }
                    }
                });


    }
    public void requestPublishing(boolean emergency ){
        stopRecordHandler.removeCallbacksAndMessages(null);
        socketInstance().stopRecord();

        emergencyCall = emergency;
        setState(State.REQUEST);
        work.post(() -> {
            OperatorEntity op = new OperatorEntity();
            op.code = emergency ? OperaterCode.OpEmergencyCall : OperaterCode.OpPublishRequest;

            if(SharedPreferencesCache.getPreference().showMySpeed){
                op.spd = LocationSpeed.getInstance().getSpeed()+ "";
            }
            if(SharedPreferencesCache.getPreference().showAddress) {
                op.address = address;
            }

            op.ear = myEar;
            op.blu = myBlu;
            safeRun(() -> {
                try {
                    socketInstance().sendOp(buildOpStr(op, !emergency));
                } catch (IOException e) {
                    WsLog.e(e.toString());
                }
            });
            scheduleRequestTimeout();
        });
    }

    public void startSubscribe(@Nullable OperatorEntity op){
        publishTimer.removeCallbacksAndMessages(null);
        if(state == State.TALKING){
            if (emergencyCall) stopEmergencyCall();
            else stopPublishing();
        }
        setState(State.HEARING);
        startForegroundWithPlayback("무전 수신 중", "재생 중");
        if (WtCallReceiver.isOnCall()) {
            WsLog.w("OnCall");
            if (socketInstance().isPlaying()) socketInstance().pausePlayer();
        } else {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    checkSpeakerPhone();

                    if (SharedPreferencesCache.getPreference().beepOnStartTalk) {
                        new Thread(() -> playBeepStartAsync()).start();
                    }

                    try {
                        socketInstance().clearPlayerInputStream();
                        socketInstance().startPlay();
                    } catch (IOException e) {
                        WsLog.e(e.toString());
                    }

                }
            }).start();


        }
        startSubscribeRemain(op);
        if(op != null && op.user != null){
            Intent i = createStateIntent(State.HEARING);
            Intent earphoneIntent = new Intent(TALKER_EARPHONE_STATE);
            i.putExtra(EXTRA_TALKER_NAME, op.user.user_nickname);
            if(op.address != null){
                i.putExtra(EXTRA_TALKER_ADDRESS, op.address);
            }else{
                i.putExtra(EXTRA_TALKER_ADDRESS, "위치정보 표시 OFF");
            }
            if(op.spd != null) {i.putExtra(EXTRA_TALKER_SPEED, op.spd + " Km/h");}else{
                i.putExtra(EXTRA_TALKER_SPEED, "속도표시OFF");
            }
            i.putExtra(EXTRA_EMERGENCY_BLINK, (op.code == OperaterCode.OpEmergencyCall));
            if (Boolean.TRUE.equals(op.ear)) {
                earphoneIntent.putExtra(EXTRA_TALKER_EARPHONE, true);
            }else {
                earphoneIntent.putExtra(EXTRA_TALKER_EARPHONE, false);
            }
            if (Boolean.TRUE.equals(op.blu)) {
                earphoneIntent.putExtra(EXTRA_TALKER_EARPHONE_BT, true);
            }else {
                earphoneIntent.putExtra(EXTRA_TALKER_EARPHONE_BT, false);
            }

            String picUrl = buildUserPictureUrl(op.user.user_picture);
            if(picUrl != null) i.putExtra(EXTRA_TALKER_PICTURE, picUrl);
            sendLocalBroadcast(i);
            earphoneIntent.setPackage(getPackageName());
            sendLocalBroadcast(earphoneIntent);
        }
    }

    private void playBeepStartAsync() {
        String startSound = SharedPreferencesCache.getPreference().startSound;
        if(WtCallReceiver.isOnCall()){
            return;
        }
        if (startSound.equals("기본")) {
            BeepSoundOperator.getInstance().SoundPoolKeyOnPlay();
        } else {
            playNotificationSound(true);
        }
    }

    private void playBeepStopAsync() {
        PreferenceEntity preference = SharedPreferencesCache.getPreference();
        String finishSound = preference.finishSound;
        if(!preference.beepOnFinishTalk) {
            return;
        }
        if(WtCallReceiver.isOnCall()){
            return;
        }
        if (finishSound.equals("기본")) {
            BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
        } else {
            playNotificationSound( false);
        }
    }

    void checkSpeakerPhone(){
        if(myBlu || myEar){
            audioManager.setSpeakerphoneOn(false);
            return;
        }
        if(!SharedPreferencesCache.getPreference().useMediaVolume){
            audioManager.setSpeakerphoneOn(true);
        }
    }

    public void startPublishing() {
        checkSpeakerPhone();
        enableMic = false;
        micDelayHandler.removeMessages(0);
        setState(State.TALKING);
        int minMillsStartRecordDelay = 1000;
        micDelayHandler.sendEmptyMessage(1);
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsStartRecordDelay);
//        startForegroundWithMic("무전 통신 중", "마이크 사용 중");

        work.post(() -> safeRun(() -> socketInstance().pausePlayer()));

        if (emergencyCall && SharedPreferencesCache.getPreference().tts) {
            try {
                Thread.sleep(0);
            } catch (InterruptedException ignored) {
            }
            String nickname = resolveNickname();

            TTSClass.ttsInstecne().speech(nickname + " " + getString(R.string.emergency));
        }
        boolean playBeep = SharedPreferencesCache.getPreference().beepOnStartTalk;

        if (playBeep){
            playBeepStartAsync();
        }

        // [핵심 수정] 비프음이 있으면 딜레이를 주어 소리가 묻히지 않게 함
        long recordStartDelay = playBeep ? 600L : 0L;

        // Handler를 사용하여 startRecord 시점을 뒤로 미룸
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            runAfterScoReady(() -> safeRun(() -> {
                try {
                    // 비프음이 어느정도 재생된 후 마이크 개방
                    socketInstance().startRecord();
                } catch (IOException e) {
                    WsLog.e(e.toString());
                }
            }));
        }, recordStartDelay);

        talkTimes = 0;
        startPublishCountDown();

    }

    public void stopSubscribe(){
        micDelayHandler.removeCallbacksAndMessages(null);
        enableMic = false;
        subscribeRemain = -1;
        subscribeTimer.removeCallbacksAndMessages(null);
        playBeepStopAsync();

        work.post(() -> {
            safeRun(() -> socketInstance().releasePlayer());
        });
        setState(State.WAIT);
        Intent i = createStateIntent(State.WAIT);
        i.putExtra(EXTRA_TALKER_PICTURE, ""); // 빈값 = 클리어
        sendLocalBroadcast(i);
        subscribeTimer.removeCallbacksAndMessages(null);

        emergencyReceived = false;
        int minMillsFinishedPlayDelay = 500;
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedPlayDelay);
        broadcastResetCallerInfo();

        maybeStopForeground();
        AACPlayer.instence().initAudio();

    }
    public void stopPublishing(){

        playBeepStopAsync();

        work.post(() -> safeRun(() -> {
            stopRecordHandler.sendEmptyMessageDelayed(1, 900);
        }));
        micDelayHandler.removeMessages(0);
        publishTimer.removeCallbacksAndMessages(null);
        requestTimeout.removeCallbacksAndMessages(null);
        setState(State.WAIT);
        broadcastResetCallerInfo();
        enableMic = false;
        emergencyCall = false;
        maybeStopForeground();
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);

    }



    private void maybeStopForeground() {
        try {
            if(!isRecording && !isPlaying){
                stopForeground(false);
            }
        }catch (Exception e){
            WsLog.e(e.toString());
        }
    }

    private void startPublishCountDown(){
        publishTimer.removeCallbacksAndMessages(null);
        publishTimer.postDelayed(new Runnable() {
            @Override
            public void run() {
                talkTimes++;
                int remain = GlobalVars.PublishLimitTime - talkTimes;
                broadcastPublishRemain(remain);
                if( remain <= 0){
                    stopPublishing();
                }else {
                    OperatorEntity op = new OperatorEntity();
                    op.code = OperaterCode.OpPublishTimeRemain;
                    op.time = remain;
                    op.cid = GlobalVars.ChannelId;
                    op.ear = myEar;
                    op.blu = myBlu;
                    if(SharedPreferencesCache.getPreference().showMySpeed){
                        op.spd = LocationSpeed.getInstance().getSpeed()+ "";
                    }
                    if(SharedPreferencesCache.getPreference().showAddress){
                        op.address= address;
                        WsLog.d(op.address);
                    }
                    socketInstance().sendOpInThread(buildOpStr(op));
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

                if (op != null) {
                    broadcastSubscribeStart(State.HEARING, op, remain);
                }

                if (remain <= COUNTDOWN_TIME_SEC && remain > 0 && SharedPreferencesCache.getPreference().tts) {
                    try {
                        TTSClass.ttsInstecne().speech(String.valueOf(remain));
                    } catch (Throwable ignore) { /* TTS 실패 무시 */ }
                }
                if (remain <= 0) {
                    stopSubscribe();
                } else {
                    subscribeTimer.postDelayed(this, 1000);
                }

            }
        },1000);
    }
    private void scheduleRequestTimeout(){
        requestTimeout.removeCallbacksAndMessages(null);
        requestTimeout.postDelayed(() -> safeRun(() -> {
            try{
                socketInstance().sendOp(buildOpStr(emergencyCall ? OperaterCode.OpEmergencyRejected : OperaterCode.OpPublishRejected, false));
            }catch (Exception e){
                WsLog.e(e.toString());
            }
        }),5000);
    }
    private void cancelRequestTimeout(){
        requestTimeout.removeCallbacksAndMessages(null);
    }

    private void broadcastPublishRemain(int remain){
        Intent i = createStateIntent(State.TALKING);
        i.putExtra(EXTRA_REMAIN, remain);

        PreferenceEntity pref = SharedPreferencesCache.getPreference();

        String nickname = resolveNickname();
        if(pref.showAddress){
            i.putExtra(EXTRA_MY_NAME, nickname);
            i.putExtra(EXTRA_TALKER_ADDRESS, address);
        }else {
            i.putExtra(EXTRA_MY_NAME, nickname);
        }

        sendLocalBroadcast(i);
    }
    private void broadcastSubscribeStart(State s, OperatorEntity op, int remain){
        Intent i = createStateIntent(s);
        i.putExtra(EXTRA_REMAIN, remain);
        if(op.user != null){
            String picUrl = buildUserPictureUrl(op.user.user_picture);
            i.putExtra(EXTRA_TALKER_PICTURE, picUrl);
            i.putExtra(EXTRA_TALKER_NAME, op.user.user_nickname);
        }
        if (emergencyReceived) {
            i.putExtra(EXTRA_EMERGENCY_BLINK, remain % 2 == 0);
        }

        sendLocalBroadcast(i);
    }
    private void broadcastSubscribeRemain(State s, OperatorEntity op, int remain){
        Intent i = createStateIntent(s);
        if(op.address != null){
            i.putExtra(EXTRA_TALKER_ADDRESS, op.address);
        }
        if(op.spd != null){
            i.putExtra(EXTRA_TALKER_SPEED, op.spd + " Km/h");
        }else {
            i.putExtra(EXTRA_TALKER_SPEED, "속도표시OFF");
        }
        if (emergencyReceived) {
            i.putExtra(EXTRA_EMERGENCY_BLINK, remain % 2 == 0);
        }

        sendLocalBroadcast(i);
    }
    private void broadcastLocation(State s, UserEntity user){
        Intent i = createStateIntent(s);
        i.putExtra(EXTRA_TALKER_PICTURE, user.user_picture);
        i.putExtra(EXTRA_USER_ID, user.id);
        i.putExtra(EXTRA_USER_NAME, user.user_nickname);
        i.putExtra(EXTRA_USER_LAT, user.lat);
        i.putExtra(EXTRA_USER_LNG, user.lng);
        sendLocalBroadcast(i);
    }
    private void broadcastLocationRemove(State s, UserEntity user){
        Intent i = createStateIntent(s);
        i.putExtra(EXTRA_TALKER_PICTURE, user.user_picture);
        i.putExtra(EXTRA_USER_ID, user.id);
        i.putExtra(EXTRA_USER_NAME, user.user_nickname);
        i.putExtra(EXTRA_USER_LAT, 0.0f);
        i.putExtra(EXTRA_USER_LNG, 0.0f);
        sendLocalBroadcast(i);
    }

    private void broadcastOp(State s, OperatorEntity op, int remain){
        Intent i = createStateIntent(s);
        if(remain >= 0 ) i.putExtra(EXTRA_REMAIN, remain);
        if(op != null){
            if(op.user != null) {
                i.putExtra(EXTRA_TALKER_NAME, op.user.user_nickname);
                String picUrl = buildUserPictureUrl(op.user.user_picture);
                if (picUrl != null) i.putExtra(EXTRA_TALKER_PICTURE, picUrl);
                if (op.address != null) i.putExtra(EXTRA_TALKER_ADDRESS, op.address);
            }
            if(op.code == OperaterCode.OpEmergencyCall) i.putExtra(EXTRA_EMERGENCY_BLINK, true);
        }

        sendLocalBroadcast(i);
    }
    private volatile String address;

    private final Runnable addressUpdateRunnable = new Runnable() {
        @Override
        public void run() {
            if(SharedPreferencesCache.getPreference().showAddress){
                address = LocationSpeed.getInstance().getRoadAddressSync();
                if(state.equals(State.WAIT)){
                    broadcastResetCallerInfo();
                }
            }
            work.postDelayed(this, ADDRESS_UPDATE_INTERVAL_MS);
        }
    };


    private void startAddressUpdates() {
        work.removeCallbacks(addressUpdateRunnable);
        work.post(addressUpdateRunnable);
    }

    private void stopAddressUpdates() {
        work.removeCallbacks(addressUpdateRunnable);
    }

    private void broadcastResetCallerInfo(){
        Intent i = createStateIntent(null);
        i.putExtra(EXTRA_MY_NAME, resolveNickname());
        if (SharedPreferencesCache.getPreference().showAddress) {
            i.putExtra(EXTRA_TALKER_ADDRESS, address);
        }else {
            i.putExtra(EXTRA_TALKER_ADDRESS, "위치정보 표시 OFF");
        }
        if(SharedPreferencesCache.getPreference().showMySpeed){
            i.putExtra(EXTRA_TALKER_SPEED, LocationSpeed.getInstance().getSpeed()+" Km/h");
        }else{
            i.putExtra(EXTRA_TALKER_SPEED, "속도표시OFF");
        }
        i.putExtra(EXTRA_REMAIN, GlobalVars.PublishLimitTime);

        sendLocalBroadcast(i);
    }

    private void broadcastCallerInfo(State s, ChannelsEntity channel){
        Intent i = createStateIntent(s);
        i.putExtra(EXTRA_CHANNEL_BUTTON, getString(R.string.channel));
        i.putExtra(EXTRA_CHANNEL_NAME, channel.channel_title);
        i.putExtra(EXTRA_REMAIN, GlobalVars.PublishLimitTime);
        i.putExtra(EXTRA_USER_COUNT, GlobalVars.ChannelUserCount);

        i.putExtra(EXTRA_MY_NAME, resolveNickname());

        sendLocalBroadcast(i);
    }
    private void broadcastIndividualUser(String channel){
        Intent i = createStateIntent(state);
        i.putExtra(EXTRA_CHANNEL_NAME, channel);
        sendLocalBroadcast(i);
    }

    private void broadcastChannelUser(State s, OperatorEntity op){
        Intent i = createStateIntent(s);
        if(op != null){
            i.putExtra(EXTRA_USER_COUNT, op.chUs);
            GlobalVars.ChannelUserCount = op.chUs;
        }

        sendLocalBroadcast(i);
    }

    private void postSimpleState(String msg){
        Intent i = createStateIntent(state);

        sendLocalBroadcast(i);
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


    private void startForegroundWithPlayback(String title, String text){
        Notification n = buildNotification(title, text);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIFICATION_ID, n);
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

        BeepSoundOperator.getInstance();

        registerBluetoothEarphoneReceiver();
        registerAudioCallbacks();
        IntentFilter netFilter = new IntentFilter("android.net.conn.CONNECTIVITY_CHANGE");
        registerReceiver(NetworkStateReceiver.getInstance(), netFilter);

        legacyReceiversRegistered =true;
    }

    private void unregisterReceiversLegacy(){
        if(!legacyReceiversRegistered) return;

        unregisterBluetoothCallback();
        unregisterAudioCallbacks();
        unregisterMicKeyBroadcastReceiver();

        try{
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            ComponentName comp = new ComponentName(getApplicationContext(), MediaButtonIntentReceiver.class);
            if(am != null){
                am.unregisterMediaButtonEventReceiver(comp);
            }
        }catch (Exception e){
            WsLog.e(e.toString());
        }
        legacyReceiversRegistered = false;
    }

    private boolean phoneCallRegistered = false;
    private boolean isPhoneCall = false;
    private void registerPhoneCall(){
        if(phoneCallRegistered) return;
        WtCallReceiver.setCallEventHandler(new Handler(Looper.getMainLooper(), (Message msg) -> {
            switch (msg.what){
                case WtCallReceiver.CallEvent_CallStarted:
                    WsLog.d("CallStart :" + WtCallReceiver.isOnCall);
                    if(!isPhoneCall){
                        onCall(true);
                        isPhoneCall = true;
                    }
                    switch (state){
                        case TALKING:
                            WsLog.v("stop talking");
                            work.post(() -> safeRun(() -> {
                                try{
                                    socketInstance().sendOp(
                                            buildOpStr(OperaterCode.OpPublishInterrupted, false));
                                }catch (IOException e){
                                    WsLog.e(e.toString());
                                }
                            }));
                            if(emergencyCall) stopEmergencyCall();
                            else stopPublishing();
                            break;
                        case HEARING:
                            WsLog.v("stop Playing");
                            work.post(() -> safeRun(() -> socketInstance().pausePlayer()));
                            break;
                        default :
                            break;
                    }
                    break;
                case WtCallReceiver.CallEvent_CallEnded: {
                    WsLog.d("CallEnd");

                    if(state != State.TALKING){
                        if(isPhoneCall){
                            onCall(false);
                            isPhoneCall = false;
                        }
                    }

                    if(state == State.HEARING){
                        WsLog.v("start hearing");
                        new Thread() {
                            @Override
                            public void run() {
                                try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
                                try {
                                    socketInstance().clearPlayerInputStream();
                                    socketInstance().startPlay();
                                } catch (Exception e) {
                                    WsLog.e(e.toString());
                                }
                            }
                        }.start();
                    }
                    break;
                }
            }
            return true;
        }));

        IntentFilter filter = new IntentFilter("android.intent.action.PHONE_STATE");
        filter.addAction("android.intent.action.NEW_OUTGOING_CALL");
        getApplicationContext().registerReceiver(WtCallReceiver.getInstance(), filter);

        phoneCallRegistered = true;
    }

    private void registerMicKeyBroadcastReceiver(){
        if(micKeyBroadcastReceiver != null) return;
        micKeyBroadcastReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {

                String a = intent.getAction();
                try{
                    if(GlobalVars.IntentKeyMediaButton.equals(a)){
                        onPttEvent(MotionEvent.ACTION_DOWN);
                    } else if(GlobalVars.IntentKeyMediaButtonDown.equals(a)){
                        onPttEvent(MotionEvent.ACTION_DOWN);
                    } else if(GlobalVars.IntentKeySeecodeBtnPress.equals(a)){
                        onPttEvent(MotionEvent.ACTION_DOWN);
                    }else if(GlobalVars.IntentKeySeecodeBtnRelease.equals(a)){
                        onPttEvent(MotionEvent.ACTION_UP);
                    }
//                    abortBroadcast();
                } catch (RuntimeException e) {
                    WsLog.e(e.toString());
                }
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(GlobalVars.IntentKeyMediaButton);
        f.addAction(GlobalVars.IntentKeyMediaButtonDown);
        f.addAction(GlobalVars.IntentKeySeecodeBtnPress);
        f.addAction(GlobalVars.IntentKeySeecodeBtnRelease);
        f.setPriority(1000);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(micKeyBroadcastReceiver, f,Context.RECEIVER_NOT_EXPORTED);
        }else {
            registerReceiver(micKeyBroadcastReceiver, f);
        }
    }

    private void unregisterMicKeyBroadcastReceiver(){
        if(micKeyBroadcastReceiver != null){
            try {unregisterReceiver(micKeyBroadcastReceiver);} catch (Exception e) {
                WsLog.e(e.toString());
            }
            micKeyBroadcastReceiver = null;
        }
    }

    private void unregisterBluetoothCallback(){
        try{
            BluetoothManager.btInstance().unregisterBluetoothReceiver(this);
        }catch (Exception e){
            WsLog.e(e.toString());
        }
    }

    private void registerBluetoothEarphoneReceiver(){
        BroadcastReceiver bluetoothEarphoneReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED.equals(intent.getAction())) {
                    int state = intent.getIntExtra(AudioManager.EXTRA_SCO_AUDIO_STATE, -1);

                    if (state == AudioManager.SCO_AUDIO_STATE_CONNECTED) {
                        Log.d("SCO", "SCO CONNECTED!");
                        GlobalVars.SCOConnected = true;
                        isScoStarting.set(false);
                    }

                    if (state == AudioManager.SCO_AUDIO_STATE_DISCONNECTED) {
                        Log.d("SCO", "SCO DISCONNECTED");
                    }
                }
            }
        };
        IntentFilter filter = new IntentFilter(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(bluetoothEarphoneReceiver, filter, RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(bluetoothEarphoneReceiver, filter);
        }

    }

    public static boolean myEar = false;
    public static boolean myBlu = false;

    AudioDeviceCallback audioDeviceCallback;
    private void registerAudioCallbacks(){
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        audioDeviceCallback = new AudioDeviceCallback() {
            @Override
            public void onAudioDevicesAdded(AudioDeviceInfo[] addedDevices) {
                Log.d("AUDIO_CALLBACK", "Device Added");
                Intent i = new Intent(EARPHONE_STATE);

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
                                }catch (Exception e){
                                    WsLog.e(e.toString());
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
                                    audioManager.setSpeakerphoneOn(false);
                                    audioManager.setCommunicationDevice(a);
                                }catch (Exception e){
                                    WsLog.e(e.toString());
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
        if(audioManager != null && audioDeviceCallback != null){
            audioManager.unregisterAudioDeviceCallback(audioDeviceCallback);
        }
    }
    private boolean detectWiredHeadsetConnected() {
        if (audioManager == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            for (AudioDeviceInfo d : audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                int t = d.getType();
                if (t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                        || t == AudioDeviceInfo.TYPE_WIRED_HEADSET
                        || t == AudioDeviceInfo.TYPE_USB_HEADSET) return true;
            }
            for (AudioDeviceInfo d : audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)) {
                int t = d.getType();
                if (t == AudioDeviceInfo.TYPE_WIRED_HEADSET
                        || t == AudioDeviceInfo.TYPE_USB_HEADSET) return true;
            }
            return false;
        } else {
            return audioManager.isWiredHeadsetOn();
        }
    }

    private Intent createStateIntent(@Nullable State state) {
        Intent intent = new Intent(ACTION_STATE);
        if (state != null) {
            intent.putExtra(EXTRA_STATE, state.name());
        }
        intent.setPackage(getPackageName());
        return intent;
    }

    private void sendLocalBroadcast(@NonNull Intent intent) {
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
    }


    private void playFinishToneIfEnabled() {
        PreferenceEntity pref = SharedPreferencesCache.getPreference();
        if (!pref.beepOnFinishTalk) return;

        if ("기본".equals(pref.finishSound)) {
            BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
        } else {
            playNotificationSound(false);
        }
    }

    private void stopActiveMediaSessions() {
        switch (state) {
            case HEARING:
                stopSubscribe();
                break;
            case TALKING:
                if (emergencyCall) {
                    stopEmergencyCall();
                } else {
                    stopPublishing();
                }
                break;
            default:
                break;
        }
    }


    private void setState(State s) {
        state = s;
        isRecording = (s == State.TALKING);
        isPlaying = (s == State.HEARING);

        Intent i = createStateIntent(s);
        sendLocalBroadcast(i);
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
            WsLog.e(t.toString());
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
        Intent i = createStateIntent(null);
        if (op.chUserInfo != null) {
            i.putParcelableArrayListExtra(EXTRA_INDIVIDUAL_USER_INFO, new ArrayList<>(op.chUserInfo));
            sendLocalBroadcast(i);
        }
    }
    private void onIndividualRequest(OperatorEntity op){
        stopActiveMediaSessions();

        String channelTitle = IndividualClass.buildChannelTitle(op.user);
        GlobalVars.ChannelId = op.cid;
        GlobalVars.ChannelTitle = channelTitle;

        new Thread(() -> {
            OperatorEntity mediaOp = new OperatorEntity(OperaterCode.OpRecieverInfo);
            mediaOp.cid = op.cid;

            try {
                socketInstance().sendOp(socketInstance().getMediaSocket(), buildOpStr(mediaOp, true));
            } catch (IOException e) {
                WsLog.e(e.toString());
            }

            if (SharedPreferencesCache.getPreference().tts && !WtCallReceiver.isOnCall()) {
                try {
                    Thread.sleep(500);
                } catch (Exception e) {
                    WsLog.e(e.toString());
                }

                TTSClass.ttsInstecne().speech(op.user.user_nickname + getString(R.string.indi_text));
            }

        }).start();

        OperatorEntity chatOp = new OperatorEntity(OperaterCode.OpUserInfo);
        chatOp.cid = op.cid;
        socketInstance().sendOpInThread(buildOpStr(chatOp, true));
        broadcastIndividualUser(channelTitle);
    }
    private void onUsersInfoReceived(OperatorEntity op){
        Intent i = createStateIntent(null);
        if (op.chUserInfo != null) {
            i.putParcelableArrayListExtra(EXTRA_CHANNEL_USER_INFO, new ArrayList<>(op.chUserInfo));
            sendLocalBroadcast(i);
        }
    }

    private void runAfterScoReady(Runnable action) {
        if (!myBlu || audioManager.isBluetoothScoOn()) {
            action.run();
            return;
        }

        if (isScoStarting.compareAndSet(false, true)) {
            audioManager.startBluetoothSco();
        }

        work.postDelayed(() -> runAfterScoReady(action), 50);
    }


    private void playNotificationSound(boolean isStart){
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

    private void ttsSpeech(String text) {
        if(SharedPreferencesCache.getPreference().tts)
            TTSClass.ttsInstecne().speech(text + getString(R.string.indi_text));
    }

}
