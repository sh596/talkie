package com.windnsoft.smartwalkietalkie.service;

import static android.app.NotificationManager.IMPORTANCE_LOW;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeChannelIsFull;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeOk;
import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.buildOpStr;
import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.socketInstence;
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
import android.content.ServiceConnection;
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
import android.text.Layout;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.Button;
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

public class FloatingButtonService extends Service implements View.OnTouchListener , View.OnClickListener {
/*    private final IBinder binder = new LocalBinder();
    public class LocalBinder extends Binder {
        public FloatingService getService() { return FloatingService.this; }
    }*/

    private TalkieService service;

    private WindowManager windowManager;
    private View floatingButton;
    private int floatingButtonHeight = 0;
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
    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String s = intent.getStringExtra(TalkieService.EXTRA_STATE);
            int remain = intent.getIntExtra(TalkieService.EXTRA_REMAIN, GlobalVars.PublishLimitTime);
            String myName = intent.getStringExtra(TalkieService.EXTRA_MY_NAME);

            String talker = intent.getStringExtra(TalkieService.EXTRA_TALKER_NAME);

            String channel_title = intent.getStringExtra(TalkieService.EXTRA_CHANNEL_NAME);
            int chus = intent.getIntExtra(TalkieService.EXTRA_USER_COUNT, -1);

            boolean emerBlink = intent.getBooleanExtra(TalkieService.EXTRA_EMERGENCY_BLINK, false);
            TextView talkerTv = floatingButton.findViewById(R.id.tkNameBtInFloating);

            String picUrl = intent.getStringExtra(TalkieService.EXTRA_TALKER_PICTURE);
            if ("TALKING".equals(s)) micView.setState(TALKING, true);
            else if ("HEARING".equals(s)) micView.setState(HEARING, true);
            else if ("REQUEST".equals(s)) micView.setState(REQUEST, true);
            else if ("WAIT".equals(s)) {micView.setState(WAIT, true);

                talkerTv.setVisibility(View.INVISIBLE);}

            TextView timesRemainBt = floatingButton.findViewById(R.id.tkTimeRemainsBtInFloating);
            if (timesRemainBt != null) {
                if(remain < 61){
                    timesRemainBt.setText(String.valueOf(remain));
                }
            }

            if (talkerTv != null && talker != null) {
                talkerTv.setVisibility(View.VISIBLE);
                talkerTv.setText(talker);
            }
            if (talkerTv != null && myName != null) {
                talkerTv.setVisibility(View.INVISIBLE);
                talkerTv.setText(myName);
            }


            TextView tkChannelNameTv = floatingButton.findViewById(R.id.tkChannelNameTvInInfo);
            if(tkChannelNameTv != null && channel_title != null) tkChannelNameTv.setText(channel_title);

            TextView tkUsersCounterBt = floatingButton.findViewById(R.id.tkUsersCounterBtInFloating);
            if (tkUsersCounterBt != null && chus > -1) tkUsersCounterBt.setText(""+chus);

            if (emerBlink && micView != null) micView.showEmergency(true);
            else if (micView != null) micView.showEmergency(false);

            if (remain <= 5 && remain >= 0) {
                if(micView != null){
                    micView.setCountDown(true, String.valueOf(remain));
                }
            } else {
                if(micView != null){
                    micView.setCountDown(false, "");
                }
            }
            if (picUrl != null) {
                if (picUrl.isEmpty()) {
                    micView.setTalkerPicture(null);
                } else {
                    ImageLoader.getInstance()
                            .loadImage(picUrl, new com.nostra13.universalimageloader.core.listener.SimpleImageLoadingListener() {
                                @Override
                                public void onLoadingComplete(String imageUri, View v, android.graphics.Bitmap bmp) {
                                    if (bmp != null && micView != null) {
                                        micView.setTalkerPicture(new android.graphics.drawable.BitmapDrawable(getResources(), bmp));
                                    }
                                }
                            });

                }
            }
            micView.showEmergency(emerBlink);
            micView.invalidate();
        }
    };
    private boolean bound;
    private final ServiceConnection conn = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName n, IBinder b) {
            service = ((TalkieService.LocalBinder) b).getService();
            bound = true;
            // 이제 my.doSomething() 호출 가능
        }
        @Override public void onServiceDisconnected(ComponentName n) {
            bound = false; service = null;
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        bindService(new Intent(this, TalkieService.class), conn, Context.BIND_AUTO_CREATE);
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        floatingButton = LayoutInflater.from(this).inflate(R.layout.button_floating, null);
        dialog = LayoutInflater.from(this).inflate(R.layout.floating_pref_dialog, null);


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
        PreferenceEntity pref = SharedPreferencesCache.getPreference();
        if(pref.showFloating){
            windowManager.addView(floatingButton, params);
            floatingButton.post(new Runnable() {
                @Override
                public void run() {
                    floatingButtonHeight = floatingButton.getHeight();
                }
            });
        }

        UserEntity user = SharedPreferencesCache.getCurrentUser();
        String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
        if(nickname.isEmpty())
            nickname = user.user_nickname;
        ((TextView) floatingButton.findViewById(R.id.tkNameBtInFloating)).setText(nickname);
        ((TextView) floatingButton.findViewById(R.id.tkUsersCounterBtInFloating)).setText(""+GlobalVars.ChannelUserCount);

        floatingButton.findViewById(R.id.setting_btn).setOnClickListener(this);
        floatingButton.findViewById(R.id.layoutUserCounterBtInFloating).setOnClickListener(this);

        dialog.findViewById(R.id.btn_close).setOnClickListener(this);
        dialog.findViewById(R.id.btnToApp).setOnClickListener(this);
        LinearLayout layoutMic = (LinearLayout) floatingButton.findViewById(R.id.btnFloat);
        FrameLayout micButton = (FrameLayout) floatingButton.findViewById(R.id.micBtn);
        LinearLayout timerLayout = floatingButton.findViewById(R.id.tkLayoutTimerInFloating);
        int micButtonX = micButton.getLayoutParams().width;
        int micButtonY = micButton.getLayoutParams().height;
        int timerLayoutY = timerLayout.getLayoutParams().height;

        PreferenceEntity preference = SharedPreferencesCache.getPreference();
        SeekBar buttonSizeSeekBar = (SeekBar) dialog.findViewById(R.id.floatingSeek);

        buttonSizeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                ViewGroup.LayoutParams params = micButton.getLayoutParams();
                params.width = (int) (micButtonX * (float)(progress/50.0));
                params.height = (int) (micButtonY * (float)(progress/50.0));

                ViewGroup.LayoutParams timerParams = timerLayout.getLayoutParams();
//                timerParams.height = (int) (timerLayoutY * (float)(progress/50.0));
                if(timerLayoutY / getResources().getDisplayMetrics().density > 72 ){
                }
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
        if(pref.showFloating){
            layoutMic.addView(micView);
        }
        micView.invalidate();
        layoutMic.setOnTouchListener(this);
        layoutMic.requestFocus();

        startLocationSpeed();
        SppClient.sppInstance().startSppSocket(null);

        TextView remainTime = (TextView) floatingButton.findViewById(R.id.tkTimeRemainsBtInFloating);
        if(GlobalVars.PublishLimitTime < 61){
            remainTime.setText(GlobalVars.PublishLimitTime+"");
        }else {
            remainTime.setText("--");
        }
        int progressInPref= preference.buttonSize;
        ViewGroup.LayoutParams params = micButton.getLayoutParams();
        ViewGroup.LayoutParams timerParams = timerLayout.getLayoutParams();

        params.width = (int) (micButtonX * (float)(progressInPref/50.0));
        params.height = (int) (micButtonY * (float)(progressInPref/50.0));

//        timerParams.height = (int) (timerLayoutY * (float)(progressInPref/50.0));

        micButton.setLayoutParams(params);
        micView.requestLayout();
        micView.invalidate();
        buttonSizeSeekBar.setProgress(progressInPref);

        LocalBroadcastManager.getInstance(this).registerReceiver(stateReceiver, new IntentFilter(TalkieService.ACTION_STATE));

    }
    @Override
    public void onDestroy() {
        super.onDestroy();

        try {
            if (floatingButton != null) windowManager.removeView(floatingButton);

            unregisterReceiver(stateReceiver);
        }catch (Exception e){
            e.printStackTrace();
        }
        if (bound) { unbindService(conn); bound = false; }

    }
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;

    }
    MicViewInFloating micView;

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.tkTimeRemainsBt:
                break;
            case R.id.setting_btn:
                if(!isShowDialog){
                    isShowDialog = true;
                    floatingButton.post(new Runnable() {
                        @Override
                        public void run() {
                            floatingButtonHeight = floatingButton.getHeight();

                            dialogParams.x = params.x;
                            dialogParams.y = params.y + floatingButtonHeight ;
                            windowManager.addView(dialog, dialogParams);
                        }
                    });
                }
                break;
            case R.id.layoutUserCounterBtInFloating:
                Intent userCountIntent = new Intent(getApplicationContext(), MainActivity.class);
                userCountIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                userCountIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
                userCountIntent.putExtra("openUserInfo", true);// 이미 열려있으면 재사용
                getApplicationContext().startActivity(userCountIntent);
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
        if (v.getId() == R.id.btnFloat && service != null) {
            service.onPttEvent(motionEvent.getAction());
            return true;
        }
        return false;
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
}
