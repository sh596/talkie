package com.windnsoft.smartwalkietalkie.service;

import static android.app.NotificationManager.IMPORTANCE_LOW;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeChannelIsFull;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeOk;
import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.buildOpStr;
import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.socketInstance;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.HEARING;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.REQUEST;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.TALKING;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.WAIT;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.DialogFragment;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.graphics.drawable.BitmapDrawable;
import android.location.LocationManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.stream.JsonReader;
import com.nostra13.universalimageloader.core.ImageLoader;
import com.nostra13.universalimageloader.core.listener.SimpleImageLoadingListener;
import com.windnsoft.smartwalkietalkie.Bluetooth.BluetoothManager;
import com.windnsoft.smartwalkietalkie.Bluetooth.SppClient;
import com.windnsoft.smartwalkietalkie.Channels.ChannelsEntity;
import com.windnsoft.smartwalkietalkie.Channels.ChannelsOperator;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.BeepSoundOperator;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.LocationSpeed;
import com.windnsoft.smartwalkietalkie.Common.MediaButtonIntentReceiver;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Common.TTSClass;
import com.windnsoft.smartwalkietalkie.Common.VolumeClass;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.General.CreateProgressDialog;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.General.WsTraffic;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.ResponseCodes;
import com.windnsoft.smartwalkietalkie.Http.ResponseMessageEntity;
import com.windnsoft.smartwalkietalkie.Individual.IndividualClass;
import com.windnsoft.smartwalkietalkie.Individual.IndividualFragment;
import com.windnsoft.smartwalkietalkie.Individual.OnClickIndividualUserListener;
import com.windnsoft.smartwalkietalkie.MainActivity;
import com.windnsoft.smartwalkietalkie.MediaControl.AACRecorder;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Receiver.EarphoneIntentReceiver;
import com.windnsoft.smartwalkietalkie.Receiver.NetworkStateReceiver;
import com.windnsoft.smartwalkietalkie.Receiver.WtCallReceiver;
import com.windnsoft.smartwalkietalkie.SocketControl.OnOpeaterListener;
import com.windnsoft.smartwalkietalkie.SocketControl.OperaterCode;
import com.windnsoft.smartwalkietalkie.SocketControl.OperatorEntity;
import com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl;
import com.windnsoft.smartwalkietalkie.Talkie.ShopFragment;
import com.windnsoft.smartwalkietalkie.Units.MicViewInFloating;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;

import java.io.IOException;
import java.io.StringReader;
import java.net.Socket;

public class FloatingService extends Service implements View.OnTouchListener , View.OnClickListener {
/*    private final IBinder binder = new LocalBinder();
    public class LocalBinder extends Binder {
        public FloatingService getService() { return FloatingService.this; }
    }*/

    private WindowManager windowManager;
    private View floatingButton;
    private View dialog;
    private boolean isShowDialog = false;

    private WindowManager.LayoutParams params;
    private WindowManager.LayoutParams dialogParams;
    private static final String FGS_CHANNEL_ID = "fgs_channel_id";
    private static final int FGS_NOTIFICATION_ID = 1;
    private void ensureFgsChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            NotificationChannel ch = nm.getNotificationChannel(FGS_CHANNEL_ID);
            if (ch == null) {
                ch = new NotificationChannel(
                        FGS_CHANNEL_ID,
                        "Foreground Service",
                        IMPORTANCE_LOW // ★ NONE 금지
                );
                ch.setDescription("워키토키 연결/오디오 처리 알림");
                nm.createNotificationChannel(ch);
            }
        }
    }
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        ensureFgsChannel();
        // 2) 안전한 PendingIntent (알림 눌렀을 때 앱 열기)
        PendingIntent pi = PendingIntent.getActivity(
                this,
                0,
                new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                Build.VERSION.SDK_INT >= 31
                        ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                        : PendingIntent.FLAG_UPDATE_CURRENT
        );

        // 3) 유효한 smallIcon 사용 (단색/알파 마스크 되는 드로어블)
        Notification notification = new NotificationCompat.Builder(this, FGS_CHANNEL_ID)
                .setSmallIcon(R.drawable.icon_app) // ★ 작은 아이콘 전용으로 하나 두세요
                .setContentTitle("워키토키 실행 중")
                .setContentText("BLE 연결 유지 및 오디오 처리")
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();

        // 4) 5초 내 startForeground
        startForeground(FGS_NOTIFICATION_ID, notification);

        // ... 나머지 로직 (소켓/오디오/오버레이 추가 등)
        return START_STICKY;
    }
    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        floatingButton = LayoutInflater.from(this).inflate(R.layout.button_floating, null);
        dialog = LayoutInflater.from(this).inflate(R.layout.floating_pref_dialog, null);

        LinearLayout btn = floatingButton.findViewById(R.id.btnFloat);
        btn.setOnClickListener(v ->
                Toast.makeText(this, "눌림!", Toast.LENGTH_SHORT).show()
        );

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        dialogParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        dialogParams.gravity =Gravity.END | Gravity.CENTER_VERTICAL;
        params.x = 32;
        params.y = 0;
        dialogParams.x = 32;
        dialogParams.y = 0;

        floatingButton.setOnTouchListener(new View.OnTouchListener() {
            private int lastX, lastY;
            private float touchX, touchY;
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        lastX = params.x; lastY = params.y;
                        touchX = e.getRawX(); touchY = e.getRawY();
                        return false; // 클릭도 동작하게 false 유지
                    case MotionEvent.ACTION_MOVE:
                        params.x = lastX - (int)(e.getRawX() - touchX);
                        params.y = lastY + (int)(e.getRawY() - touchY);
                        windowManager.updateViewLayout(floatingButton, params);
                        return true;
                }
                return false;
            }
        });
        dialog.setOnTouchListener(new View.OnTouchListener(){
            private int lastX, lastY;
            private float touchX, touchY;
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        lastX = dialogParams.x; lastY = dialogParams.y;
                        touchX = e.getRawX(); touchY = e.getRawY();
                        return false; // 클릭도 동작하게 false 유지
                    case MotionEvent.ACTION_MOVE:
                        dialogParams.x = lastX - (int)(e.getRawX() - touchX);
                        dialogParams.y = lastY + (int)(e.getRawY() - touchY);
                        windowManager.updateViewLayout(dialog, dialogParams);
                        return true;
                }
                return false;
            }
        });
        windowManager.addView(floatingButton, params);
//        floatingButton.findViewById(R.id.btnFloat).setOnTouchListener(this);

        UserEntity user = SharedPreferencesCache.getCurrentUser();
        ((TextView) floatingButton.findViewById(R.id.tkNameBtInFloating)).setText(user.user_nickname);
        floatingButton.findViewById(R.id.setting_btn).setOnClickListener(this);
        dialog.findViewById(R.id.btn_close).setOnClickListener(this);
        dialog.findViewById(R.id.btnToApp).setOnClickListener(this);
        LinearLayout layoutMic = (LinearLayout) floatingButton.findViewById(R.id.btnFloat);
        FrameLayout micButton = (FrameLayout) floatingButton.findViewById(R.id.micBtn);
        int micButtonX = micButton.getLayoutParams().width;
        int micButtonY = micButton.getLayoutParams().height;

        PreferenceEntity preference = SharedPreferencesCache.getPreference();
        SeekBar buttonSizeSeekBar = (SeekBar) dialog.findViewById(R.id.floatingSeek);

        buttonSizeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                ViewGroup.LayoutParams params = micButton.getLayoutParams();

                params.width = (int) (micButtonX * (float)(progress/50.0));
                params.height = (int) (micButtonY * (float)(progress/50.0));
                micButton.setLayoutParams(params);
                micView.requestLayout();
                micView.invalidate();
                preference.buttonSize = progress;
                SharedPreferencesCache.setPreference(preference);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });


        if (GlobalVars.ChannelId != null && !GlobalVars.ChannelId.isEmpty() && !GlobalVars.ChannelTitle.equals("")) {
            ((TextView) floatingButton.findViewById(R.id.tkChannelNameTvInInfo)).setText(GlobalVars.ChannelTitle);
        }

        FrameLayout circle = floatingButton.findViewById(R.id.btnFloatClip);
        circle.setClipToOutline(true);
        circle.setOutlineProvider(ViewOutlineProvider.BACKGROUND);


        micView = new MicViewInFloating(getApplicationContext());
        layoutMic.addView(micView);
        micView.invalidate();
//        layoutMic.setOnClickListener(this);
        layoutMic.setOnTouchListener(this);
        //  shutter key code = 66 = enter key. 기본 포커스 주자.
        layoutMic.requestFocus();


        setupTrafficCalc();
//        setupVolumeControl();

        ChannelsEntity channel = SharedPreferencesCache.getLastChannel();
        if (channel != null) {
            joinChannel(channel);
        }

//        registerReceivers();
        startLocationSpeed();
        SppClient.sppInstance().startSppSocket(null);

        int progressInPref= preference.buttonSize;
        ViewGroup.LayoutParams params = micButton.getLayoutParams();

        params.width = (int) (micButtonX * (float)(progressInPref/50.0));
        params.height = (int) (micButtonY * (float)(progressInPref/50.0));
        micButton.setLayoutParams(params);
        micView.requestLayout();
        micView.invalidate();
        buttonSizeSeekBar.setProgress(progressInPref);

        setupSocketInstance();
        registerReceivers();
    }
    @Override
    public void onDestroy() {
        Runnable s = () -> {
//            try {
//                unregisterReceivers();
//            }catch (Exception e){
//                e.printStackTrace();
//            }
            super.onDestroy();
        };

        if(micView.getState() != TALKING){
//            try {
//                unregisterReceivers();
//            } catch (Exception e){
//                e.printStackTrace();
//            }
            super.onDestroy();
        }else{
            micDelayHandler.removeMessages(0);
            enableMic = false;
            publishRequestTimeoutHandler.removeMessages(0);
            //                if (talkTimes < minSecTalkTime) return;
            talkTimes = 0;

            new Thread(new Runnable() {
                @Override
                public void run() {
                    socketInstance().pauseRecord();
                    try {
                        //todo delay stop recording signal
                        Thread.sleep(millsFinishedSignalDelay);
                        socketInstance().sendOp(buildOpStr(emergencyCall ? OperaterCode.OpEmergencyFinished : OperaterCode.OpPublishFinished, false));
                        s.run();

                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    PreferenceEntity pref = SharedPreferencesCache.getPreference();
                    if (pref.beepOnStartTalk) {
                        BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
                    }

                }
            }).start();

            String address = "";
            if (SharedPreferencesCache.getPreference().showAddress)
//                address = LocationSpeed.getInstance().getAddress();
//        ((TextView) getView().findViewById(R.id.tkTalkerTxt)).setText(address);
            stopPublishTimeoutHandler();

            micView.setCountDown(false, "");
            micView.setState(WAIT, true);

            micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);
            emergencyCall = false;
        }

        if (floatingButton != null) windowManager.removeView(floatingButton);
    }
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;

    }


    final int RequestPermission = 48;
    MicViewInFloating micView;
    ImageView animMemberView;
//    SettingsContentObserver mSettingsContentObserver;

    Handler trafficHandler;
    Handler publishCountdownHandler = new Handler(new Handler.Callback() {
        int remain = GlobalVars.PublishLimitTime;
        final static int msgStart = 1;
        final static int msgGoOn = 2;
        final static int msgEnd = -1;
        final static int msgUpdateVoiceTime = 11;
        long startTime = 0;
        long lastVoiceTimeMills = 0;

        @Override
        public boolean handleMessage(Message message) {
            switch (message.what) {
                case msgStart:
                    lastVoiceTimeMills = startTime = System.currentTimeMillis();
                    break;
                case msgUpdateVoiceTime:
                    lastVoiceTimeMills = System.currentTimeMillis();
                    return true;
                case msgGoOn:
                    break;
                case msgEnd:
                    break;
                case AACRecorder.MSG_ERROR_AUDIO_RECORD:
                    Toast.makeText(getApplicationContext(), "마이크를 사용할 수 없습니다.", Toast.LENGTH_SHORT).show();
                    WsLog.e("!!! Mike Error !!!!!");
                    stopPublishing();
                    return true;
                default:
                    return false;
            }

            final TextView timesRemainBt = (TextView) floatingButton.findViewById(R.id.tkTimeRemainsBtInFloating);
            remain = GlobalVars.PublishLimitTime - talkTimes - 1;
            talkTimes++;
            if (remain <= 0) {
                if (emergencyCall) stopEmergencyCall();
                else stopPublishing();
                remain = GlobalVars.PublishLimitTime;
                stopPublishTimeoutHandler();
                return false;
            } else {
                if (remain < 55) {
                    OperatorEntity op = new OperatorEntity();
                    op.code = OperaterCode.OpPublishTimeRemain;
                    op.time = remain;
                    op.cid = GlobalVars.ChannelId + "";
                    socketInstance().sendOpInThread(buildOpStr(op));
                }
                publishCountdownHandler.sendEmptyMessageDelayed(2, 1000);

                if (remain <= countdownTime) {
                    micView.setCountDown(true, remain + "");
                    micView.invalidate();
                    if (SharedPreferencesCache.getPreference().tts)
                        TTSClass.ttsInstecne().speech(remain + "");
                }

                if (talkTimes * 1000 > minMillsStartRecordDelay) {
                    enableMic = true;
                }

            }
            timesRemainBt.setText(remain + "");
            return true;
        }

    });
    Handler subscribeCountdownHandler;
    Handler publishRequestTimeoutHandler = new Handler(new Handler.Callback() {
        @Override
        public boolean handleMessage(Message message) {
            if (micView.getState() == MicViewInFloating.StateEnum.REQUEST) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (emergencyCall)
                                socketInstance().sendOp(buildOpStr(OperaterCode.OpEmergencyFinished, false));
                            else
                                socketInstance().sendOp(buildOpStr(OperaterCode.OpPublishFinished, false));
                        } catch (IOException e) {
                            e.printStackTrace();
                            WsLog.e("publishRequestTimeoutHandler:" + e.getMessage());
                        }
                    }
                }).start();

                Toast.makeText(getApplicationContext(), "네트워크가 원활하지 않습니다", Toast.LENGTH_SHORT).show();
                micView.setState(WAIT, true);
            }
            return false;
        }
    });

    BroadcastReceiver receiverFcm;
    BroadcastReceiver micKeyBroadcastReceiver;
    EarphoneIntentReceiver earphoneIntentReceiver;
    boolean flagMicKeyReceiverRegistered;

    //publish 한 시간.
    public int talkTimes = 0;
    int minTalkTimeSec = 2;
    int countdownTime = 5;

    int millsFinishedSignalDelay = 700;
    int minMillsFinishedPlayDelay = 500;
    int minMillsFinishedRecordDelay = millsFinishedSignalDelay + 300;
    int minMillsStartRecordDelay = 2000;

    int NetworkTimeoutOnRequest = 5000;
    boolean enableMic = true;
    boolean ready = false;
    boolean emergencyCall = false;
    boolean emergencyReceived = false;



    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.tkChannelsBt:
                if (micView.getState() == MicViewInFloating.StateEnum.TALKING) {
                    if (emergencyCall) stopEmergencyCall();
                    else stopPublishing();
                }
                openChannelList();
                break;

            case R.id.tkUsersCounterBt:
                requestUserList();
                break;
            case R.id.tkTimeRemainsBt:
                //todo test here
            case R.id.setting_btn:
                if(!isShowDialog){
                    isShowDialog = true;
                    windowManager.addView(dialog, dialogParams);
                }
                break;
            case R.id.btnToApp:
                Intent intent = new Intent(getApplicationContext(), MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP); // 이미 열려있으면 재사용
                getApplicationContext().startActivity(intent);

                if(dialog != null) {
                    windowManager.removeView(dialog);
                    isShowDialog = false;
                }
                break;
            case R.id.btn_close:
                if(dialog != null) {
                    windowManager.removeView(dialog);
                    isShowDialog = false;
                }
                break;
        }
    }


    @Override
    public boolean onTouch(View v, MotionEvent motionEvent) {
        int action = motionEvent.getAction();
        if (v.getId() == R.id.btnFloat) {
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_UP:
                    onMicTouch(action);
                    return true;
                case MotionEvent.ACTION_MOVE:
//                    if (micView.getState().equals(MicViewInFloating.StateEnum.WAIT)) {
//                        onMicTouch(MotionEvent.ACTION_DOWN);
//                        return true;
//                    }
                    break;
            }

        }
        return false;
    }

    Handler onOperatorListenHandler = new Handler() {
        @Override
        public void dispatchMessage(Message msg) {
            super.dispatchMessage(msg);

            final OperatorEntity op = (OperatorEntity) msg.obj;
            switch (op.code) {
                case OperaterCode.OpUsersInfoInChannel:
                    onUsersInfoReceived(op);
                    break;
                case OperaterCode.OpIndividualUserList:
                    onIndividualUserListReceived(op);
                    break;
                case OperaterCode.OpIndividualRequest:
                    onIndividualRequest(op);
                    break;
                case OperaterCode.OpPublishStarted:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    startSubscribe(op);
                    break;
                case OperaterCode.OpPublishFinished:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    stopSubscribe();
                    break;
                case OperaterCode.OpPublicationUnderway:
                    if(op.user.id != SharedPreferencesCache.getUserIndex()){
                        startSubscribe(op);
                    }
                    break;
                case OperaterCode.OpPublishPermitted:
//                        if (emergencyCall) startEmergencyCall();
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    startPublishing();
                    break;
                case OperaterCode.OpPublishRejected:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    onPublishRejected();
                    break;
                case OperaterCode.OpPublishInterrupted:
                    onPublishInterruptReceived();
                    break;
                case OperaterCode.OpEmergencyPermitted:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    startEmergencyCall();
                    break;
                case OperaterCode.OpEmergencyRejected:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    onEmergencyRejected();
                    break;
                case OperaterCode.OpEmergencyCall:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    onEmergencyReceived(op);
                    break;
                case OperaterCode.OpEmergencyFinished:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    onEmergencyReceiveFinished(op);
                    break;
                case OperaterCode.OpPublishTimeRemain:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    onPublishTimeRemain(op);
                    break;
                case OperaterCode.OpUserNumbersInChannel:
//                    ((Button) getView().findViewById(R.id.tkUsersCounterBt)).setText(getString(R.string.UserCountInChannel) + op.chUs);
                    break;
                case OperaterCode.OpUserEnterChannel:
                case OperaterCode.OpUserLeaveChannel:
                    animationMember(op);
                    break;
            }
        }
    };

    void setupSocketInstance() {
        socketInstance().setHandler(publishCountdownHandler);
        socketInstance().setListener(new OnOpeaterListener() {
            Gson gson = new GsonBuilder().create();

            final int whatServerCheckMsg = 1;
            final int whatRestartApp = 404;

            Handler handler = new Handler(new Handler.Callback() {
                @Override
                public boolean handleMessage(Message message) {
                    switch (message.what) {
                        case whatServerCheckMsg:
                            socketInstance().stopKeepConnection();
                            if (micView.getState() == MicViewInFloating.StateEnum.TALKING) {
                                if (emergencyCall) stopEmergencyCall();
                                else stopPublishing();
                            }
                            if (socketInstance().isPlaying()) stopSubscribe();
//                            socketInstence().stopSockets();
                            return true;
                        case whatRestartApp:
                            BaseApplication.restartApp();
                            return true;

                    }
                    return false;
                }
            });

            @Override
            public void onOperaterCame(String msg) {
                WsLog.d("onOperaterCame:" + msg.trim());

                final OperatorEntity op;
                try {
                    JsonReader reader = new JsonReader(new StringReader(msg));
                    reader.setLenient(true);
                    op = gson.fromJson(reader, OperatorEntity.class);
                } catch (Exception e) {
                    e.printStackTrace();
                    return;
                }
                if (op == null) return;
                Message message = onOperatorListenHandler.obtainMessage();
                message.what = op.code;
                message.obj = op;
                onOperatorListenHandler.sendMessage(message);
            }

            @Override
            public void onChannelClosed() {
                handler.sendEmptyMessage(whatServerCheckMsg);

            }

            @Override
            public void onSocketError(Socket socket) {
                handler.sendEmptyMessage(whatServerCheckMsg);
            }

        });
        socketInstance().checkSockets();     // chat/player 재연결 시도
        socketInstance().startOpReader();    // 리더 쓰레드 보장
        socketInstance().startKeepConnection();

    }
    private void teardownSocketInstance() {
        try {
            SocketMediaControl smc = socketInstance();

            // 1) 이 서비스에 묶인 콜백/핸들러 끊기
            smc.setListener(null);
            smc.setHandler(null);

            // 2) 백그라운드 루프/스레드/연결 중지
            smc.stopKeepConnection();  // keep-alive 루프 중지
            smc.stopOpReader();        // operator 수신 스레드 중지

            // 3) 미디어 I/O 정지 및 릴리스
            smc.pausePlayer();
            smc.releasePlayer();       // AudioTrack 등 릴리스
            smc.pauseRecord();
            smc.stopRecord();          // AudioRecord 정지

            // 4) 소켓 완전히 닫기 (play/chat 등)
            smc.stopSockets();
            // smc.finish(); // 만약 존재하면 최종 정리용 메서드도 호출
        } catch (Exception ignored) {}
    }


    private void onPublishTimeRemain(OperatorEntity op) {
        WsLog.d("isRecord:" + socketInstance().isRecording() + "/isPlay:" + socketInstance().isPlaying());
        if (!GlobalVars.ChannelId.equals(op.cid)) return;

        if (micView.getState() == TALKING) {
            if (emergencyCall) stopEmergencyCall();
            else stopPublishing();
        }
//        if (!socketInstence().isPlaying())
        if (micView.getState() != HEARING)
            startSubscribe(op);

        if (subscribeCountdownHandler != null) {
            Message message = subscribeCountdownHandler.obtainMessage();
            message.what = OperaterCode.OpPublishTimeRemain;
            message.arg1 = op.time;
            subscribeCountdownHandler.sendMessage(message);
        }

    }

    private void onPublishRejected() {
        if (micView.getState() == MicViewInFloating.StateEnum.REQUEST) {
            micView.setState(MicViewInFloating.StateEnum.WAIT, true);
            Toast.makeText(getApplicationContext(), "이미 키 잡은 사람이 있습니다.", Toast.LENGTH_SHORT).show();
        }
    }

    private void onEmergencyRejected() {
        emergencyCall = false;
        onPublishRejected();
    }

    private void onPublishInterruptReceived() {
        if (SharedPreferencesCache.getPreference().tts)
            TTSClass.ttsInstecne().speech(getString(R.string.publisher_offhook));
        stopSubscribe();
    }

    private void onEmergencyReceived(final OperatorEntity op) {
        //todo emergency receive
        emergencyReceived = true;

        if (micView.getState() == TALKING) {
            talkTimes = 0;

            socketInstance().pauseRecord();
            stopPublishTimeoutHandler();

            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(500);
                        socketInstance().startPlay();
                    } catch (IOException e) {
                        e.printStackTrace();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }

                }
            }).start();

            if (SharedPreferencesCache.getPreference().beepOnStartTalk)
                BeepSoundOperator.getInstance().SoundPoolKeyOnPlay();

            micView.setState(MicViewInFloating.StateEnum.HEARING, true);
            if (op.user != null) {

                if (op.user.user_picture != null && !op.user.user_picture.equals(""))
                    ImageLoader.getInstance().loadImage(GlobalVars.GetUserPictureFullPath(op.user.user_picture), new SimpleImageLoadingListener() {
                        @Override
                        public void onLoadingComplete(String imageUri, View v, Bitmap loadedImage) {
                            super.onLoadingComplete(imageUri, v, loadedImage);
                            micView.setTalkerPicture(new BitmapDrawable(getResources(), loadedImage));

                        }
                    });
//                ((TextView) getView().findViewById(R.id.tkTalkerTxt)).setText(op.user.user_nickname);
                if (op.spd != null) {
//                    ((TextView) getView().findViewById(R.id.tkTalkerSpeedTxt)).setText(op.spd + "\nkm/h");
                }
                if (op.ear != null && op.ear) {
//                    getView().findViewById(R.id.tkTalkerEarphoneTxt).setVisibility(View.VISIBLE);
                }
                if (op.blu != null && op.blu){}
//                    getView().findViewById(R.id.tkTalkerBluetoothImg).setVisibility(View.VISIBLE);
            }
            startSubscribeTimeoutHandler(op);
        } else {
            emergencyReceived = true;
            startSubscribe(op);
            emergencyReceived = true;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                if (SharedPreferencesCache.getPreference().tts)
                    TTSClass.ttsInstecne().speech(op.user.user_nickname + " " + getString(R.string.emergency));
            }
        }).start();

    }

    private void onEmergencyReceiveFinished(OperatorEntity op) {
        emergencyReceived = false;
        stopSubscribe();
    }

    public void onMicTouch(int action) {
        //toso onMicTouch
        switch (action) {
            case MotionEvent.ACTION_UP:
                if (!enableMic) return;
                switch (micView.getState()) {
                    case TALKING:
                        enableMic = false;
                        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);
                        if (emergencyCall) stopEmergencyCall();
                        else stopPublishing();
                        break;
                    default:
                        break;
                }

                break;
            case MotionEvent.ACTION_DOWN:
            case -1:
                if (!enableMic) return;
                enableMic = false;
                micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);

                WsLog.d("OnMic Start !");
                if (GlobalVars.ChannelId.isEmpty()) {
                    openChannelList();
                    return;
                }

                switch (micView.getState()) {
                    case WAIT:
                        if (WtCallReceiver.isOnCall())
                            return;

                        micView.setState(REQUEST, false);
                        if (Build.VERSION.SDK_INT < 34) {
                            //    BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getApplicationContext());
                        }
                        // BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getApplicationContext());
                        if (emergencyCall) requestEmergency();
                        else {
                            requestPublish();
                        }
                        break;
                    case REQUEST:
                        // Do Nothing;
                        break;
                    case TALKING:
                        if (emergencyCall) stopEmergencyCall();
                        else stopPublishing();
                        break;
                    case HEARING:
                        // Do Nothing;
                        break;
                }
                break;
        }

    }

    public void requestPublish() {
        if (GlobalVars.ChannelId.isEmpty()) {
            openChannelList();
            return;
        }
        if (WtCallReceiver.isOnCall()) {
            WsLog.w("통화중 start publish");
            return;
        }

        micView.setState(REQUEST, false);

        new Thread(new Runnable() {
            @Override
            public void run() {
                OperatorEntity op = new OperatorEntity();
                op.code = OperaterCode.OpPublishRequest;

                if (SharedPreferencesCache.getPreference().showMySpeed) {
                    op.spd = LocationSpeed.getInstance().getSpeed() + "";

                    if (BluetoothManager.btInstance().isBluetoothScoConnected())
                        op.blu = BluetoothManager.btInstance().isBluetoothScoConnected();
                    if (earphoneIntentReceiver.isConnected())
                        op.ear = earphoneIntentReceiver.isConnected();
                }

                if (SharedPreferencesCache.getPreference().showAddress) {
//                    op.address = LocationSpeed.getInstance().getAddress();

                }

                try {
                    socketInstance().sendOp(buildOpStr(op, true));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }).start();

        publishRequestTimeoutHandler.sendEmptyMessageDelayed(0, NetworkTimeoutOnRequest);
    }

    public void requestEmergency() {
        if (GlobalVars.ChannelId.isEmpty()) {
            openChannelList();
            return;
        }
        if (WtCallReceiver.isOnCall()) {
            WsLog.w("통화중 start publish");
            return;
        }

        if (micView.getState() == HEARING) {
            socketInstance().pausePlayer();
            stopSubscribeTimeoutHandler();
            resetCallerInfoView();
            micView.setTalkerPicture(null);
            micView.setCountDown(false, "");
        }

        micView.setState(REQUEST, true);

        new Thread(new Runnable() {
            @Override
            public void run() {
                OperatorEntity op = new OperatorEntity();
                op.code = OperaterCode.OpEmergencyCall;
                if (SharedPreferencesCache.getPreference().showMySpeed) {
                    op.spd = LocationSpeed.getInstance().getSpeed() + "";
                    if (BluetoothManager.btInstance().isBluetoothScoConnected())
                        op.blu = BluetoothManager.btInstance().isBluetoothScoConnected();
                    if (earphoneIntentReceiver.isConnected())
                        op.ear = earphoneIntentReceiver.isConnected();
                }

                if (SharedPreferencesCache.getPreference().showAddress) {
//                    op.address = LocationSpeed.getInstance().getAddress();
                }

                try {
                    socketInstance().sendOp(buildOpStr(op));
                } catch (IOException e) {
                    e.printStackTrace();
                }

            }
        }).start();

        publishRequestTimeoutHandler.sendEmptyMessageDelayed(0, NetworkTimeoutOnRequest);

    }

    Handler micDelayHandler = new Handler() {
        CreateProgressDialog dialog;

        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            switch (msg.what) {
                case 0:
                    enableMic = true;
//                    if (dialog != null && dialog.isShowing())
//                        dialog.dismiss();
                    break;
                case 1:
                    enableMic = false;
//                    if (dialog == null) {
//                        dialog = new CreateProgressDialog(getApplicationContext());
//                    }
//                    dialog.show();
                    break;
            }
        }
    };

    void startPublishing() {
        enableMic = false;
        micDelayHandler.removeMessages(0);
        socketInstance().pausePlayer();

        if (WtCallReceiver.isOnCall()) {
            WsLog.w("통화중 start publish");
            if (micView.getState() == REQUEST || micView.getState() == TALKING) {
                micView.setState(WAIT, true);
                socketInstance().sendOpInThread(buildOpStr(OperaterCode.OpPublishInterrupted, false));
            }
            return;
        }
//        micView.setState(WAIT, true);
        startPublishTimeoutHandler();

        micView.setState(TALKING, true);

        micDelayHandler.sendEmptyMessage(1);
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsStartRecordDelay);

        new Thread() {
            public void run() {
                if (SharedPreferencesCache.getPreference().beepOnStartTalk)
                    BeepSoundOperator.getInstance().SoundPoolKeyOnPlay();

                try {

                    if (emergencyCall) {
                        if (SharedPreferencesCache.getPreference().tts) {
//                            socketInstence().startPlay();
                            try {
                                Thread.sleep(1000);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }

                            String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
                            if (nickname.isEmpty())
                                nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
                            TTSClass.ttsInstecne().speech(nickname + " " + getString(R.string.emergency));
//                            socketInstence().stopPlay();
                        } else {
                        }
                    }

                    socketInstance().startRecord();

//                    socketInstence().sendOp(buildOpStr(emergencyCall ? OperaterCode.OpEmergencyCall : OperaterCode.OpPublishStarted, false));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }.start();


    }

    void stopPublishing() {
        micDelayHandler.removeMessages(0);
        enableMic = false;
        publishRequestTimeoutHandler.removeMessages(0);
        //                if (talkTimes < minSecTalkTime) return;
        talkTimes = 0;

        new Thread(new Runnable() {
            @Override
            public void run() {
                socketInstance().pauseRecord();
                try {
                    //todo delay stop recording signal
                    Thread.sleep(millsFinishedSignalDelay);
                    socketInstance().sendOp(buildOpStr(emergencyCall ? OperaterCode.OpEmergencyFinished : OperaterCode.OpPublishFinished, false));
                } catch (Exception e) {
                    e.printStackTrace();
                }
                PreferenceEntity pref = SharedPreferencesCache.getPreference();
                if (pref.beepOnStartTalk) {
                    BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
                }

            }
        }).start();

        String address = "";
        if (SharedPreferencesCache.getPreference().showAddress)
//            address = LocationSpeed.getInstance().getAddress();
//        ((TextView) getView().findViewById(R.id.tkTalkerTxt)).setText(address);
        stopPublishTimeoutHandler();

        micView.setCountDown(false, "");
        micView.setState(WAIT, true);

        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);
        emergencyCall = false;
    }

    void startSubscribe(final OperatorEntity op) {
        publishRequestTimeoutHandler.removeMessages(0);

        if (micView.getState() == TALKING) {
            if (emergencyCall) stopEmergencyCall();
            else stopPublishing();
        }

        micView.setState(HEARING, true);

        if (WtCallReceiver.isOnCall()) {
            WsLog.w("OnCall");
            if (socketInstance().isPlaying()) socketInstance().pausePlayer();
        } else {
            if (Build.VERSION.SDK_INT < 34) {
                //    BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getApplicationContext());
            }
            new Thread(new Runnable() {
                @Override
                public void run() {
                    if (SharedPreferencesCache.getPreference().beepOnStartTalk)
                        BeepSoundOperator.getInstance().SoundPoolKeyOnPlay();
                    try {
                        socketInstance().clearPlayerInputStream();
                        socketInstance().startPlay();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }

                }
            }).start();
        }

        startSubscribeTimeoutHandler(op);

        if (op.user != null) {
            if (op.user.user_picture != null && !op.user.user_picture.equals(""))
                ImageLoader.getInstance().loadImage(GlobalVars.GetUserPictureFullPath(op.user.user_picture), new SimpleImageLoadingListener() {
                    @Override
                    public void onLoadingComplete(String imageUri, View v, Bitmap loadedImage) {
                        super.onLoadingComplete(imageUri, v, loadedImage);
                        micView.setTalkerPicture(new BitmapDrawable(getResources(), loadedImage));

                    }
                });
            ((TextView) floatingButton.findViewById(R.id.tkNameBtInFloating)).setText(op.user.user_nickname);
            //본인정보
        }
    }

    void stopSubscribe() {
        micDelayHandler.removeMessages(0);
        enableMic = false;
        resetCallerInfoView();

        micView.setTalkerPicture(null);
        micView.setCountDown(false, "");
        micView.setState(WAIT, true);
        stopSubscribeTimeoutHandler();

        socketInstance().pausePlayer();
        new Thread(new Runnable() {
            @Override
            public void run() {
//                socketInstence().stopPlay();
                if (SharedPreferencesCache.getPreference().beepOnStartTalk)
                    BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
            }
        }).start();

        emergencyReceived = false;
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedPlayDelay);
    }

    void startSubscribeTimeoutHandler(OperatorEntity op) {
        if (subscribeCountdownHandler == null) {
            subscribeCountdownHandler = new Handler(new Handler.Callback() {
                final int UpdateTime = 1;
                int remain = GlobalVars.PublishLimitTime;
                OperatorEntity op;
                int talkTimes = 0;

                @Override
                public boolean handleMessage(Message message) {
                    final TextView timesRemainBt = (TextView) floatingButton.findViewById(R.id.tkTimeRemainsBtInFloating);
                    talkTimes++;
                    switch (message.what) {
                        case OperaterCode.OpTalkerInfo:
                            this.op = (OperatorEntity) message.obj;
                            talkTimes = 0;
                            subscribeCountdownHandler.sendEmptyMessageDelayed(UpdateTime, 1000);
                            break;
                        case OperaterCode.OpPublishTimeRemain:
                            remain = message.arg1;
                            timesRemainBt.setText(remain + "");

                            if (remain <= countdownTime) {
                                micView.setCountDown(true, remain + "");
                                if (SharedPreferencesCache.getPreference().tts)
                                    TTSClass.ttsInstecne().speech(remain + "");
                            }
                            break;
                        case UpdateTime:
                            remain = GlobalVars.PublishLimitTime - talkTimes;
                            if (remain >= 55) {
                                timesRemainBt.setText(remain + "");
                                subscribeCountdownHandler.sendEmptyMessageDelayed(UpdateTime, 1000);
                            }
                    }

                    if (emergencyReceived) {
                        if (remain % 2 == 0) {
                            micView.showEmergency(true);
                        } else micView.showEmergency(false);
                    } else if (remain <= countdownTime) {
                        micView.invalidate();
                    }

                    if (op != null && op.user != null && op.address != null && !op.address.isEmpty()) {
                        TextView talkerTv = (TextView) floatingButton.findViewById(R.id.tkNameBtInFloating);
                        talkerTv.setText(op.user.user_nickname);

                    }
//                    if (remain <= 0) {
//                        remain = GlobalVars.PublishLimitTime;
//                        stopSubscribeTimeoutHandler();
////                        socketInstence().stopPlay();
//                    } else {
//                        subscribeCountdownHandler.sendEmptyMessageDelayed(1, 1000);
//                    }
//                    timesRemainBt.setText(remain + "");
                    return false;
                }

            }

            );
        }
        Message msg = subscribeCountdownHandler.obtainMessage();
        msg.what = OperaterCode.OpTalkerInfo;
        msg.obj = op;
        subscribeCountdownHandler.sendMessage(msg);
    }

    void stopSubscribeTimeoutHandler() {
        if (subscribeCountdownHandler != null)
            subscribeCountdownHandler.removeCallbacksAndMessages(null);
//        subscribeCountdownHandler = null;
        final TextView timesRemainBt = (TextView) floatingButton.findViewById(R.id.tkTimeRemainsBtInFloating);
        timesRemainBt.setText(GlobalVars.PublishLimitTime + "");
        micView.showEmergency(false);
    }

    void startEmergencyCall() {
        emergencyCall = true;
        startPublishing();

    }

    void stopEmergencyCall() {
        emergencyCall = false;
        stopPublishing();
        emergencyCall = false;
    }

    void resetCallerInfoView() {
        String address = "";
        /*if (SharedPreferencesCache.getPreference().showAddress)
            address = LocationSpeed.getInstance().getAddress();*/
    }


    private void onUsersInfoReceived(OperatorEntity op) {
//        UsersInChannelFragment usersInChannelFragment = new UsersInChannelFragment();
//        usersInChannelFragment.setUserList(op.chUserInfo);
//        usersInChannelFragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
//        usersInChannelFragment.show(getFragmentManager(), UsersInChannelFragment.TAG);
    }

    private void onIndividualUserListReceived(OperatorEntity op) {
        final IndividualFragment individualFragment = IndividualFragment.newInstance(op.chUserInfo);
        OnClickIndividualUserListener listener = new OnClickIndividualUserListener() {
            @Override
            public void onClick(UserEntity user) {
                requestIndividual(user);
                individualFragment.dismiss();
            }
        };
        individualFragment.setListener(listener);
        individualFragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
    }

    void joinChannel(final ChannelsEntity channel) {
        switch (micView.getState()) {
            case HEARING:
                stopSubscribe();
                break;
            case TALKING:
                if (emergencyCall) stopEmergencyCall();
                else stopPublishing();
                break;
        }

        ChannelsOperator.join(channel, new HttpRequestAsync.OnCompleteListener() {
            @Override
            public void onSuccess(String result) {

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

                        GlobalVars.ChannelId = channel.id + "";
                        GlobalVars.ChannelTitle = channel.channel_title;
                        resetCallerInfoView();
                        micView.setState(WAIT, true);

                        startSocket();

                        Toast.makeText(getApplicationContext(), channel.channel_number + ":" + channel.channel_title + "에 연결되었습니다.", Toast.LENGTH_SHORT).show();

                        ((TextView) floatingButton.findViewById(R.id.tkChannelNameTvInInfo)).setText(channel.channel_title);

                        break;

                    case CodeChannelIsFull:
                        AlertDialog.Builder alert = new AlertDialog.Builder(getApplicationContext());
                        alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                            }
                        });
                        alert.setMessage("허용인원을 초과했습니다.");
                        alert.show();
                        return;

                    default:
                        onError(res.code, result);
                        return;
                }
            }

            @Override
            public void onFail(String result) {

            }

            @Override
            public void onError(int code, String result) {

            }
        });
    }

    void startSocket() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    socketInstance().startPlaySocket();

//                    socketInstence().startRecordSocket();
                    socketInstance().startChatSocket();

                } catch (IOException e) {
                    e.printStackTrace();


                }
            }
        }).start();
        socketInstance().startKeepConnection();
    }



    void setupTrafficCalc() {
        final WsTraffic traffic = new WsTraffic(getApplicationContext());
//        final TextView trafficTx = (TextView) getView().findViewById(R.id.tkTrafficTx);
        if (trafficHandler == null) {
            trafficHandler = new Handler(new Handler.Callback() {
                @Override
                public boolean handleMessage(Message message) {
                    String amount = Math.round(traffic.getCalcTrafficBytes() / 1024) + "KB";
//                    trafficTx.setText(amount);
//                    WsLog.i("Traffic:" + amount);
                    trafficHandler.sendEmptyMessageDelayed(1, 1000);

                    return false;
                }
            });
        }
        if (!trafficHandler.hasMessages(1))
            trafficHandler.sendEmptyMessageDelayed(1, 1000);
    }

    void startPublishTimeoutHandler() {
        publishCountdownHandler.sendEmptyMessageDelayed(1, 1000);
    }

    void stopPublishTimeoutHandler() {
        if (publishCountdownHandler != null)
            publishCountdownHandler.removeCallbacksAndMessages(null);
//        publishCountdownHandler = null;
        final TextView timesRemainBt = (TextView) floatingButton.findViewById(R.id.tkTimeRemainsBtInFloating);
        timesRemainBt.setText(GlobalVars.PublishLimitTime + "");
        micView.setTalkerPicture(null);
        micView.setCountDown(false, "");
        micView.showEmergency(false);
    }

    void setupVolumeControl(View view) {
        SeekBar volumeSeekBar = (SeekBar) view.findViewById(R.id.tkVolumeSeek);
        VolumeClass.getInstance().setup(getApplicationContext(), volumeSeekBar);

    }

    void startLocationSpeed() {
        if (getApplicationContext() == null)
            return;
        if (ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
//            ActivityCompat.requestPermissions(getApplicationContext(), new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION}, RequestPermission);
            if (ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return;
            } else
                startLocationSpeed();
            return;
        }

        final PreferenceEntity pref = SharedPreferencesCache.getPreference();
        LocationManager locationManager = (LocationManager) getApplicationContext().getSystemService(Context.LOCATION_SERVICE);

        final LocationSpeed locationSpeed = LocationSpeed.getInstance();
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000, 10, locationSpeed);

        locationSpeed.start();
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    public void registerMicKeyBroadcastReceiver() {

        if (micKeyBroadcastReceiver == null)
            micKeyBroadcastReceiver = new BroadcastReceiver() {
                float volume;

                @Override
                public void onReceive(Context context, Intent intent) {
                    String action = intent.getAction();
                    WsLog.w(action + "??");
                    if (action.equals(GlobalVars.IntentKeyMediaButton)) {
                        onMicTouch(MotionEvent.ACTION_DOWN);
                    } else if ("android.media.VOLUME_CHANGED_ACTION".equals(action)) {
                        Integer changedVolume = (Integer) intent.getExtras().get("android.media.EXTRA_VOLUME_STREAM_VALUE");
                        WsLog.i("volume:" + changedVolume);


                    } else if (Intent.EXTRA_KEY_EVENT.equals(action)) {

                        WsLog.w("EXTRA_KEY_EVENT:");
                    } else if (GlobalVars.IntentKeySeecodeBtnPress.equals(action)) {
                        onMicTouch(MotionEvent.ACTION_DOWN);
                    } else if (GlobalVars.IntentKeySeecodeBtnRelease.equals(action)) {

                        onMicTouch(MotionEvent.ACTION_UP);
                    } else {

                        try {
                            this.abortBroadcast();
                        } catch (RuntimeException re) {

                        }
                    }
                }
            };

        if (flagMicKeyReceiverRegistered)
            unregisterMicKeyBroadcastReceiver();

        IntentFilter filter = new IntentFilter();
        filter.addAction(GlobalVars.IntentKeyMediaButton);
        filter.addAction(GlobalVars.IntentKeySeecodeBtnRelease);
        filter.addAction(GlobalVars.IntentKeySeecodeBtnPress);

        filter.setPriority(65535);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(micKeyBroadcastReceiver, filter,Context.RECEIVER_NOT_EXPORTED);
        }else {
            registerReceiver(micKeyBroadcastReceiver, filter);
        }
        flagMicKeyReceiverRegistered = true;
    }

    public void unregisterMicKeyBroadcastReceiver() {
        if (flagMicKeyReceiverRegistered)
            getApplicationContext().unregisterReceiver(micKeyBroadcastReceiver);
        flagMicKeyReceiverRegistered = false;
    }


    public void destroy() {

        if (socketInstance().isPlaying())
            socketInstance().stopPlay();
        if (socketInstance().isRecording())
            socketInstance().stopRecord();

        stopThreads();

        if (onOperatorListenHandler != null) {
            onOperatorListenHandler.removeCallbacksAndMessages(null);
            onOperatorListenHandler = null;
        }
        if (publishCountdownHandler != null) {
            publishCountdownHandler.removeCallbacksAndMessages(null);
            publishCountdownHandler = null;
        }
        if (subscribeCountdownHandler != null) {
            subscribeCountdownHandler.removeCallbacksAndMessages(null);
            subscribeCountdownHandler = null;
        }
        if (trafficHandler != null) {
            trafficHandler.removeCallbacksAndMessages(null);
            trafficHandler = null;
        }

        if (trafficHandler != null) {
            trafficHandler.removeCallbacksAndMessages(null);
            trafficHandler = null;
        }
    }

    public void stopThreads() {
        socketInstance().stopOpReader();
        socketInstance().stopKeepConnection();
        socketInstance().releasePlayer();
        socketInstance().stopRecord();
    }

    void registerEarphoneReceiver() {
        if (earphoneIntentReceiver == null) {
            earphoneIntentReceiver = new EarphoneIntentReceiver();
            earphoneIntentReceiver.setOnstatusChangeListener(new EarphoneIntentReceiver.OnStatusChangeListener() {
                @Override
                public void onChange(boolean connected) {
//                    TextView tkMyEarphoneTxt = (TextView) getView().findViewById(R.id.tkMyEarphoneTxt);
//                    if (tkMyEarphoneTxt == null) return;
//                    tkMyEarphoneTxt.setText(connected ? getString(R.string.earphonestate) : "");
                }
            });
        }
        IntentFilter filter = new IntentFilter(Intent.ACTION_HEADSET_PLUG);
        getApplicationContext().registerReceiver(earphoneIntentReceiver, filter);
    }

    void registerPhoneCall() {

        WtCallReceiver.setCallEventHandler(new Handler(new Handler.Callback() {
            @Override
            public boolean handleMessage(Message message) {
                switch (message.what) {
                    case WtCallReceiver.CallEvent_CallStarted:
                        if (micView == null) return true;

                        switch (micView.getState()) {
                            case TALKING:
                                WsLog.v("stop talking");
                                socketInstance().sendOpInThread(buildOpStr(OperaterCode.OpPublishInterrupted, false));
                                if (emergencyCall) stopEmergencyCall();
                                else stopPublishing();
                                break;
                            case HEARING:
                                WsLog.v("stop paying");
                                new Thread(new Runnable() {
                                    @Override
                                    public void run() {
                                        socketInstance().pausePlayer();
                                    }
                                }).start();
                                break;
                        }
                        break;

                    case WtCallReceiver.CallEvent_CallEnded:
                        BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getApplicationContext());

                        switch (micView.getState()) {
                            case HEARING:
                                WsLog.v("start hearing");

                                new Thread() {
                                    @Override
                                    public void run() {
                                        try {
                                            Thread.sleep(1000);
//                                            socketInstence().clearPlayerInputStream();
                                            socketInstance().startPlay();
                                        } catch (IOException e) {
                                            e.printStackTrace();
                                        } catch (InterruptedException e) {
                                            e.printStackTrace();
                                        }
                                    }
                                }.start();
                                break;
                        }

                        break;
                }
                return true;
            }
        }));

        IntentFilter filter = new IntentFilter("android.intent.action.PHONE_STATE");
        filter.addAction("android.intent.action.NEW_OUTGOING_CALL");
        getApplicationContext().registerReceiver(WtCallReceiver.getInstance(), filter);
    }

    void registerReceivers() {
        registerPhoneCall();
        registerMicKeyBroadcastReceiver();
        BluetoothManager.btInstance().registerBluetoothReceiver(getApplicationContext());
        BluetoothManager.btInstance().setOnBluetoothStatusListener(new BluetoothManager.OnBluetoothStatusListener() {
            @Override
            public void onChange(final boolean connected) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        socketInstance().releasePlayer();
                        WsLog.e("bluetooth changed:releasePlayer");
                    }
                }).start();
                /*getApplicationContext().runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        ((ImageView) getView().findViewById(R.id.tkBluetoothImg)).setImageResource(connected ? R.drawable.bluetooth_on : R.drawable.bluetooth_off);
//                        setupVolumeControl();
                    }
                });*/
            }
        });
        BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getApplicationContext());
        BeepSoundOperator.getInstance(); // init beep sound

        registerEarphoneReceiver();
        IntentFilter filter = new IntentFilter("android.net.conn.CONNECTIVITY_CHANGE");
        getApplicationContext().registerReceiver(NetworkStateReceiver.getInstance(), filter);

        AudioManager mAudioManager = (AudioManager) getApplicationContext().getSystemService(Context.AUDIO_SERVICE);
        ComponentName mReceiverComponent = new ComponentName(getApplicationContext(), MediaButtonIntentReceiver.class);
        mAudioManager.registerMediaButtonEventReceiver(mReceiverComponent);
    }

    public void unregisterReceivers() {
        try {
            getApplicationContext().unregisterReceiver(NetworkStateReceiver.getInstance());
        } catch (Exception e) {
        }
        unregisterMicKeyBroadcastReceiver();
        BluetoothManager.btInstance().unregisterBluetoothReceiver(getApplicationContext());
        if (earphoneIntentReceiver != null) {
            try {
                getApplicationContext().unregisterReceiver(earphoneIntentReceiver);
            } catch (Exception e) {
            }
        }
        if (receiverFcm != null)
            LocalBroadcastManager.getInstance(getApplicationContext()).unregisterReceiver(receiverFcm);
        try {
            getApplicationContext().unregisterReceiver(WtCallReceiver.getInstance());
        } catch (Exception e) {
        }
    }

    private void openPreferenceFragment() {
/*

        PreferenceFragment preferenceFragment = PreferenceFragment.newInstance().setOnCompleteListener(new OnCompleteListener() {
            @Override
            public void onComplete(Object obj) {
                PreferenceEntity pref = SharedPreferencesCache.getPreference();
                if (pref.showMySpeed || pref.showAddress)
                    startLocationSpeed();
                else
                    stopLocationSpeed();
                UserEntity user = SharedPreferencesCache.getCurrentUser();
                if (getView() != null) {
                    String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
                    if (nickname.isEmpty())
                        nickname = user.user_nickname;
                    ((TextView) getView().findViewById(R.id.tkMyNameTv)).setText(nickname);
                }
            }
        });
        getFragmentManager().beginTransaction().add(R.id.container_main, preferenceFragment).commit();
*/

    }

    private void openCallSmsFragment() {
        /*if (GlobalVars.ChannelId.isEmpty() || GlobalVars.ChannelTitle == null || GlobalVars.ChannelTitle.equals("")) {
            AlertDialog.Builder alert = new AlertDialog.Builder(getApplicationContext());
            alert.setMessage("채널에 입장한 후에 사용할 수 있습니다.");
            alert.show();
            return;
        }
        Fragment f = getFragmentManager().findFragmentByTag(CallSmsListFragment.TAG);
        if (f instanceof CallSmsListFragment) {
            getFragmentManager().popBackStackImmediate(f.getClass().getName(), 0);
        } else {

            CallSmsListFragment fragment = CallSmsListFragment.newInstance();
            fragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
            fragment.show(getFragmentManager(), CallSmsListFragment.TAG);
        }*/
    }

    private void openChannelList() {
        /*Fragment f = getFragmentManager().findFragmentByTag(ChannelListFragment.TAG);
        if (f instanceof ChannelListFragment) {
            getFragmentManager().popBackStackImmediate(f.getClass().getName(), 0);
        } else {

            ChannelListFragment fragment = ChannelListFragment.newInstance();
            fragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
            fragment.setOnClickChannelChangeListener(new OnClickChannelChangeListener() {
                @Override
                public void changeChannel(ChannelsEntity channel) {
                    joinChannel(channel);
                }
            });
            fragment.show(getFragmentManager(), ChannelListFragment.TAG);
        }*/
    }

    void requestUserList() {
        if (GlobalVars.ChannelId.isEmpty()) {
            Toast.makeText(getApplicationContext(), "채널에 입장해주세요", Toast.LENGTH_SHORT).show();
            return;
        }
        socketInstance().sendOpInThread(buildOpStr(OperaterCode.OpUsersInfoInChannel, false));
    }

    void requestIndividualUserList() {
        if (GlobalVars.ChannelId.isEmpty()) {
            Toast.makeText(getApplicationContext(), "채널에 입장해주세요", Toast.LENGTH_SHORT).show();
            return;
        }
        socketInstance().sendOpInThread(buildOpStr(OperaterCode.OpIndividualUserList, true));
    }

    void requestIndividual(UserEntity destUser) {
        UserEntity curUser = SharedPreferencesCache.getCurrentUser();
        if (curUser.id == destUser.id) {
            Toast.makeText(getApplicationContext(), "본인입니다", Toast.LENGTH_SHORT).show();
            return;
        }
        if (micView.getState() == TALKING) {
            if (emergencyCall) stopEmergencyCall();
            else stopPublishing();
        }
        if (socketInstance().isPlaying()) stopSubscribe();
        String cid = IndividualClass.buildChannelId(curUser.id, destUser.id);
        GlobalVars.ChannelId = cid;

        ((TextView) floatingButton.findViewById(R.id.tkChannelNameTvInInfo)).setText(IndividualClass.buildChannelTitle(curUser));
      /*  ((TextView) getView().findViewById(R.id.tkChannelsBt)).setText(getString(R.string.channel) + cid);
        ((TextView) getView().findViewById(R.id.tkUsersCounterBt)).setText("");
*/
        OperatorEntity op = new OperatorEntity(OperaterCode.OpIndividualRequest);
        op.cid = cid;
        op.indiUid = destUser.id;

        SocketMediaControl socketMediaControl = SocketMediaControl.socketInstance();
        socketMediaControl.sendOpInThread(SocketMediaControl.buildOpStr(op, true));

        if (SharedPreferencesCache.getPreference().tts && !WtCallReceiver.isOnCall()) {
            try {
//                socketInstence().startPlay();
                Thread.sleep(500);
            } catch (Exception e) {
                e.printStackTrace();
            }

            String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
            if (nickname.isEmpty())
                nickname = curUser.user_nickname;
            TTSClass.ttsInstecne().speech(nickname + getString(R.string.indi_text));
//            socketInstence().stopPlay();
            socketInstance().pausePlayer();
        } else {
        }

    }

    //개인 요청
    void onIndividualRequest(final OperatorEntity op) {

        switch (micView.getState()) {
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
                    socketInstance().sendOp(socketInstance().getMediaSocket(), buildOpStr(mediaOp, true));
                } catch (IOException e) {
                    e.printStackTrace();
                }

                if (SharedPreferencesCache.getPreference().tts && !WtCallReceiver.isOnCall()) {
                    try {
//                        socketInstence().startPlay();
                        Thread.sleep(500);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    TTSClass.ttsInstecne().speech(op.user.user_nickname + getString(R.string.indi_text));
//                    socketInstence().stopPlay();
                } else {
                }

            }
        }).start();

        OperatorEntity chatOp = new OperatorEntity(OperaterCode.OpUserInfo);
        chatOp.cid = op.cid;
        socketInstance().sendOpInThread(buildOpStr(chatOp, true));
/*

        ((Button) getView().findViewById(R.id.tkChannelsBt)).setText(getString(R.string.channel) + op.cid);
*/
        ((TextView) floatingButton.findViewById(R.id.tkChannelNameTvInInfo)).setText(channelTitle);


    }

    private void animationMember(final OperatorEntity op) {

    }

    private void openShopFragment() {

        ShopFragment fragment = ShopFragment.newInstance();
        fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
//        fragment.show(getFragmentManager(), ShopFragment.TAG);

    }
}
