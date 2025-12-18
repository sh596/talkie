package com.windnsoft.smartwalkietalkie.service;

import static com.windnsoft.smartwalkietalkie.service.TalkieContract.ACTION_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_STATE;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.ForegroundServiceStartNotAllowedException;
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
import android.content.ServiceConnection;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import android.view.MotionEvent;
import android.widget.RemoteViews;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;


import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.MainActivity;
import com.windnsoft.smartwalkietalkie.R;

public class ForegroundNotiService extends Service {

    private static final int NOTIFY_ID = 4445;
    private static final String CHANNEL_ID = "Tbus_Channel2";
    private static final CharSequence CHANNEL_NAME = "Tbus2";
    public static final String ACTION_TALK_CLICK = "talkie.ACTION_TALK_CLICK";
    private RemoteViews customView;
    private String socketState;
    private TalkieService service;
    private boolean bound;

    private final BroadcastReceiver clickReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            onMicButtonClicked();
        }
    };

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {

            Notification notification = getNotification();

            if(customView == null) return;
            if(notification == null) return;

            socketState = intent.getStringExtra(EXTRA_STATE);

            if ("TALKING".equals(socketState)) {
                customView.setImageViewResource(R.id.ivTalk, R.drawable.mike_talking_floating);
                customView.setTextViewText(R.id.tvTitle, getString(R.string.msg_standby) + " ↗");
            } else if( "HEARING".equals(socketState)) {
                customView.setImageViewResource(R.id.ivTalk, R.drawable.mike_talking_floating);
                customView.setTextViewText(R.id.tvTitle, getString(R.string.msg_standby) + " ↙");
            } else {
                customView.setImageViewResource(R.id.ivTalk, R.drawable.mike_wait_floating);
            }

            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            manager.notify(NOTIFY_ID, notification);
        }
    };

    @RequiresApi(api = Build.VERSION_CODES.S)
    private void showCustomNotification() {
        Notification notification = getNotification();
        if(notification != null) {
            try {
                // Android 14 (UPSIDE_DOWN_CAKE) 이상 대응
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    // 타입 명시 필요
                    startForeground(NOTIFY_ID, notification,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
                } else {
                    startForeground(NOTIFY_ID, notification);
                }
            } catch (ForegroundServiceStartNotAllowedException e) {
                // Android 12+ (API 31+) 예외: 백그라운드에서 FGS 시작 불가
                WsLog.e("백그라운드 상태라 마이크 서비스 시작 불가"+e);
                stopSelf();
            } catch (SecurityException e) {
                WsLog.e("FGS 시작 중 보안 예외 발생"+e);
            }
            startForeground(NOTIFY_ID, notification);
        }
    }

    private Notification getNotification() {
        // 1) Android 13 이상: 알림 퍼미션 체크
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == android.content.pm.PackageManager.PERMISSION_DENIED) {
                return null;
            }
        }

        // 2) NotificationManager 가져오기
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return null;

        // 3) 클릭 시 MainActivity로 이동
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 4) Notification.Builder 생성 및 채널 설정
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            int importance = NotificationManager.IMPORTANCE_LOW;

            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance);
            channel.enableVibration(false);
            channel.enableLights(true);
            channel.setLightColor(Color.RED);
            channel.setShowBadge(false);
            channel.setSound(null, null);
            manager.createNotificationChannel(channel);

            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }

        // 5) 커스텀 RemoteViews 적용
        customView = new RemoteViews(getPackageName(), R.layout.custom_notification);
        builder.setContent(customView);

        // 6) Notification 생성
        Intent deleteIntent = new Intent(this, NotiDeleteReceiver.class);
        deleteIntent.setAction("ACTION_FOREGROUND_NOTI_DELETED");
        PendingIntent deletePendingIntent = PendingIntent.getBroadcast(
                this,
                0,
                deleteIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 7) 기타 속성 설정 및 빌드
        Intent micClickIntent = new Intent(ACTION_TALK_CLICK);
        micClickIntent.setPackage(getPackageName()); // 같은 앱 내로만
        PendingIntent micClickPendingIntent = PendingIntent.getBroadcast(
                this,
                0,
                micClickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // RemoteViews에 클릭 이벤트 연결
        customView.setOnClickPendingIntent(R.id.ivTalk, micClickPendingIntent);

        return builder
                .setSmallIcon(R.drawable.icon_noti)
                .setDeleteIntent(deletePendingIntent)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.noti_text))
                .setSound(null)
                .setVibrate(new long[] {0})
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .build();
    }

    private void onMicButtonClicked() {
        // 여기에 실제 동작 (예: 소켓 전송, 상태 변경 등)
        if (socketState == null || "WAIT".equals(socketState)) {
            service.onPttEvent(MotionEvent.ACTION_DOWN);
        } else if( "TALKING".equals(socketState)) {
            service.onPttEvent(MotionEvent.ACTION_UP);
        } else {
            //Do nothing
        }
    }

    private final ServiceConnection conn = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName n, IBinder b) {
            service = ((TalkieService.LocalBinder) b).getService();
            bound = true;
        }
        @Override public void onServiceDisconnected(ComponentName n) {
            bound = false; service = null;
        }
    };

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        showCustomNotification();

        LocalBroadcastManager.getInstance(this)
                .registerReceiver(stateReceiver, new IntentFilter(ACTION_STATE));

        if (Build.VERSION.SDK_INT >= 34) {
            registerReceiver(clickReceiver, new IntentFilter(ACTION_TALK_CLICK), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(clickReceiver, new IntentFilter(ACTION_TALK_CLICK));
        }

        // TalkieService 바인드
        Intent talkieIntent = new Intent(this, TalkieService.class);
        bindService(talkieIntent, conn, Context.BIND_AUTO_CREATE);

        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(stateReceiver);
        try {
            unregisterReceiver(clickReceiver);
        } catch (IllegalArgumentException e) {
            Log.w("App", "clickReceiver already unregistered");
        }
        stopForeground(true);
        if (bound) { unbindService(conn); bound = false; }
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        stopForeground(true);
        stopSelf();
    }
}
