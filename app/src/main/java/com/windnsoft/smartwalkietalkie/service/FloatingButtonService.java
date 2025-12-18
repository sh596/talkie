package com.windnsoft.smartwalkietalkie.service;

import static android.app.NotificationManager.IMPORTANCE_LOW;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.HEARING;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.REQUEST;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.TALKING;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.WAIT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.ACTION_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_CHANNEL_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_EMERGENCY_BLINK;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_MY_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_REMAIN;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_PICTURE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_COUNT;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.graphics.PixelFormat;
import android.location.LocationManager;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.nostra13.universalimageloader.core.ImageLoader;
import com.nostra13.universalimageloader.core.ImageLoaderConfiguration;
import com.windnsoft.smartwalkietalkie.Bluetooth.SppClient;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.LocationSpeed;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.MainActivity;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Units.MicViewInFloating;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;
import com.windnsoft.smartwalkietalkie.Util.Utils;


public class FloatingButtonService extends Service implements View.OnTouchListener , View.OnClickListener {

    private class DraggableTouchListener implements View.OnTouchListener{
        private final View viewToMove;
        private final WindowManager.LayoutParams layoutParams;

        private int lastX, lastY;
        private float touchX, touchY;

        private DraggableTouchListener(View viewToMove, WindowManager.LayoutParams layoutParams) {
            this.viewToMove = viewToMove;
            this.layoutParams = layoutParams;
        }

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    lastX = layoutParams.x; lastY = layoutParams.y;
                    touchX = e.getRawX(); touchY = e.getRawY();
                    return false; // 클릭도 동작하게 false 유지
                case MotionEvent.ACTION_MOVE:
                    layoutParams.x = lastX - (int)(e.getRawX() - touchX);
                    layoutParams.y = lastY + (int)(e.getRawY() - touchY);
                    windowManager.updateViewLayout(viewToMove, layoutParams);

                    return true;
            }
            return false;
        }
    }

    private TalkieService service;

    private WindowManager windowManager;
    private View floatingButton;
    private int floatingButtonHeight = 0;
    private View dialog;
    private boolean isShowDialog = false;

    private WindowManager.LayoutParams params;
    private WindowManager.LayoutParams dialogParams;

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int remain = intent.getIntExtra(EXTRA_REMAIN, -1);
            int chus = intent.getIntExtra(EXTRA_USER_COUNT, -1);

            String s = intent.getStringExtra(EXTRA_STATE);
            String myName = intent.getStringExtra(EXTRA_MY_NAME);
            String talker = intent.getStringExtra(EXTRA_TALKER_NAME);
            String channel_title = intent.getStringExtra(EXTRA_CHANNEL_NAME);
            String picUrl = intent.getStringExtra(EXTRA_TALKER_PICTURE);

            boolean emerBlink = intent.getBooleanExtra(EXTRA_EMERGENCY_BLINK, false);


            TextView talkerTv = floatingButton.findViewById(R.id.tkNameBtInFloating);
            if ("TALKING".equals(s))
                micView.setState(TALKING, true);
            else if ("HEARING".equals(s))
                micView.setState(HEARING, true);
            else if ("REQUEST".equals(s))
                micView.setState(REQUEST, true);
            else if ("WAIT".equals(s)) {
                micView.setState(WAIT, true);
                talkerTv.setVisibility(View.INVISIBLE);
            }

            if (talkerTv != null && talker != null) {
                talkerTv.setVisibility(View.VISIBLE);
                talkerTv.setText(talker);
            }
            if (talkerTv != null && myName != null) {
                talkerTv.setVisibility(View.INVISIBLE);
                talkerTv.setText(myName);
            }


            if (remain != -1) {
                setReceivedDataInView(floatingButton.findViewById(R.id.tkTimeRemainsBtInFloating), (remain < 61) ? String.valueOf(remain) : "--");
            }
            setReceivedDataInView(floatingButton.findViewById(R.id.tkChannelNameTvInInfo), channel_title);

            if(chus > -1)
                setReceivedDataInView(floatingButton.findViewById(R.id.tkUsersCounterBtInFloating), ""+chus);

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
                    // Defensive code: Ensure ImageLoader is initialized
                    if (!ImageLoader.getInstance().isInited()) {
                        ImageLoaderConfiguration config = new ImageLoaderConfiguration.Builder(context).build();
                        ImageLoader.getInstance().init(config);
                    }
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

        floatingButton = initNewInflate(R.layout.button_floating);
        dialog = initNewInflate(R.layout.floating_pref_dialog);

        params = initNewParams();
        dialogParams = initNewParams();

        dialogParams.gravity = params.gravity = Gravity.END | Gravity.CENTER_VERTICAL;

        dialogParams.x = params.x = 32;
        params.y = dialogParams.y = 0;

        floatingButton.setOnTouchListener(new DraggableTouchListener(floatingButton,params));
        dialog.setOnTouchListener(new DraggableTouchListener(dialog,dialogParams));

        final LinearLayout layoutMic = (LinearLayout) floatingButton.findViewById(R.id.btnFloat);
        micView = new MicViewInFloating(getApplicationContext());

        PreferenceEntity pref = SharedPreferencesCache.getPreference();
        if (pref.showFloating) {
            // Check for overlay permission before adding the view
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
//                Toast.makeText(this, "플로팅 버튼을 사용하려면 '다른 앱 위에 표시' 권한이 필요합니다.", Toast.LENGTH_LONG).show();
            } else {
                try {
                    windowManager.addView(floatingButton, params);
                    // Post a runnable to the view's message queue to run after it's attached.
                    floatingButton.post(new Runnable() {
                        @Override
                        public void run() {
                            floatingButtonHeight = floatingButton.getHeight();
                            if (micView.getParent() == null) {
                                layoutMic.addView(micView);
                            }
                        }
                    });
                } catch (Exception e) {
                    WsLog.e("Failed to add floating button view: " + e.getMessage());
                }
            }
        }

        ((TextView) floatingButton.findViewById(R.id.tkNameBtInFloating)).setText(Utils.getChannelNickname());
        ((TextView) floatingButton.findViewById(R.id.tkUsersCounterBtInFloating)).setText(""+GlobalVars.ChannelUserCount);
        if (!GlobalVars.ChannelId.isEmpty() && !GlobalVars.ChannelTitle.isEmpty()) {
            ((TextView) floatingButton.findViewById(R.id.tkChannelNameTvInInfo)).setText(GlobalVars.ChannelTitle);
        }


        floatingButton.findViewById(R.id.setting_btn).setOnClickListener(this);
        floatingButton.findViewById(R.id.layoutUserCounterBtInFloating).setOnClickListener(this);
        dialog.findViewById(R.id.btn_close).setOnClickListener(this);
        dialog.findViewById(R.id.btnToApp).setOnClickListener(this);

        FrameLayout micButton = (FrameLayout) floatingButton.findViewById(R.id.micBtn);
        LinearLayout timerLayout = floatingButton.findViewById(R.id.tkLayoutTimerInFloating);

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



        FrameLayout circle = floatingButton.findViewById(R.id.btnFloatClip);
        circle.setClipToOutline(true);
        circle.setOutlineProvider(ViewOutlineProvider.BACKGROUND);

        micView.invalidate();
        layoutMic.setOnTouchListener(this);
        layoutMic.requestFocus();

        startLocationSpeed();
        SppClient.sppInstance().startSppSocket(null);

        TextView remainTime = (TextView) floatingButton.findViewById(R.id.tkTimeRemainsBtInFloating);
        remainTime.setText((GlobalVars.PublishLimitTime < 61) ? GlobalVars.PublishLimitTime+"" : "--");

        int progressInPref= preference.buttonSize;
        ViewGroup.LayoutParams params = micButton.getLayoutParams();

        params.width = (int) (micButtonX * (float)(progressInPref/50.0));
        params.height = (int) (micButtonY * (float)(progressInPref/50.0));

        micButton.setLayoutParams(params);
        micView.requestLayout();
        micView.invalidate();
        buttonSizeSeekBar.setProgress(progressInPref);

        LocalBroadcastManager.getInstance(this).registerReceiver(stateReceiver, new IntentFilter(ACTION_STATE));
    }

    private View initNewInflate(int id) {
        return LayoutInflater.from(this).inflate(id, null);
    }

    private static WindowManager.LayoutParams initNewParams() {

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        return new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        try {
            removeViewInWindowManager(floatingButton);
            removeViewInWindowManager(dialog);
            unregisterReceiver(stateReceiver);
        }catch (Exception e){
            e.printStackTrace();
        }
        if (bound) { unbindService(conn); bound = false; }

    }

    private void removeViewInWindowManager(View view) {
        if (view != null && view.isAttachedToWindow()) {
            windowManager.removeView(view);
        }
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
            case R.id.setting_btn:
                if(!isShowDialog){
                    isShowDialog = true;
                    floatingButton.post(new Runnable() {
                        @Override
                        public void run() {
                            floatingButtonHeight = floatingButton.getHeight();
                            dialogParams.x = params.x;
                            dialogParams.y = params.y + floatingButtonHeight;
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

                if(dialog != null && dialog.isAttachedToWindow()) {
                    windowManager.removeView(dialog);
                    isShowDialog = false;
                }
                break;
            case R.id.btn_close:
                if(dialog != null && dialog.isAttachedToWindow()) {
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
            if (ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return;
            } else
                startLocationSpeed();
            return;
        }

        LocationManager locationManager = (LocationManager) getApplicationContext().getSystemService(Context.LOCATION_SERVICE);

        final LocationSpeed locationSpeed = LocationSpeed.getInstance();
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000, 10, locationSpeed);

        locationSpeed.start();
    }

    private void setReceivedDataInView(TextView view, String data){
        if (view != null && data != null)
            view.setText(data);
    }
}
