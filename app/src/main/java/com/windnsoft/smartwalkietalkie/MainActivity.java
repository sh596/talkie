package com.windnsoft.smartwalkietalkie;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.DialogFragment;
import android.app.Fragment;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.database.Cursor;
import android.graphics.Color;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.os.ParcelUuid;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.View;
import android.view.WindowManager;
import android.widget.RemoteViews;
import android.widget.Toast;

import com.google.android.gms.common.GoogleApiAvailability;
import com.google.gson.Gson;
import com.canhub.cropper.CropImage;

import com.windnsoft.smartwalkietalkie.Bluetooth.BleClient;
import com.windnsoft.smartwalkietalkie.Bluetooth.BluetoothData;
import com.windnsoft.smartwalkietalkie.Channels.ChannelsEntity;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.MediaButtonIntentReceiver;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.DialogDismissListener;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.ResponseCodes;
import com.windnsoft.smartwalkietalkie.Http.ResponseMessageEntity;
import com.windnsoft.smartwalkietalkie.Receiver.NetworkStateReceiver;
import com.windnsoft.smartwalkietalkie.Receiver.SettingsContentObserver;
import com.windnsoft.smartwalkietalkie.Receiver.WtCallReceiver;
import com.windnsoft.smartwalkietalkie.Talkie.PreferenceFragment;
import com.windnsoft.smartwalkietalkie.Talkie.TalkieFragment;
import com.windnsoft.smartwalkietalkie.Talkie.TalkieBigFragment;
import com.windnsoft.smartwalkietalkie.Talkie.MainScreenController;
import com.windnsoft.smartwalkietalkie.Users.LoginFragment;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;
import com.windnsoft.smartwalkietalkie.Users.UsersOperator;
import com.windnsoft.smartwalkietalkie.Util.OneStoreUpdateChecker;
import com.windnsoft.smartwalkietalkie.service.FloatingButtonService;
import com.windnsoft.smartwalkietalkie.service.FloatingService;
import com.windnsoft.smartwalkietalkie.service.ForegroundNotiService;
import com.windnsoft.smartwalkietalkie.service.TalkieService;
import com.windnsoft.smartwalkietalkie.stt.WakeWordManager;

import static com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync.TAG;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeForbidden;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeOk;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeSelectNone;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    boolean initialized;
    Thread.UncaughtExceptionHandler mUEHandler;

    SettingsContentObserver mSettingsContentObserver;

    private Handler mainHandler;
    private boolean isDestroying = false;
    private boolean isRestarting = false;
    private AlertDialog mRestartDialog;

    @Override
    protected void attachBaseContext(Context base) {
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        // 1) 글꼴 배율 고정
        cfg.fontScale = 1.0f;
        // 2) 디스플레이 크기(밀도)도 기기 기본값으로 고정
        //    사용자 Display Size 변경 무시
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            cfg.densityDpi = DisplayMetrics.DENSITY_DEVICE_STABLE; // 기기 출고 기본 밀도
        } else {
            cfg.densityDpi = DisplayMetrics.DENSITY_DEFAULT;       // 대체
        }
        super.attachBaseContext(base.createConfigurationContext(cfg));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = getSystemService(PowerManager.class);
            if (!pm.isIgnoringBatteryOptimizations(getPackageName())) {
                try {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                } catch (Exception e) {
                    Intent fallbackIntent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                    fallbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(fallbackIntent);
                }
            }
        }
        BluetoothManager bm = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            bm = getSystemService( BluetoothManager.class);
        }
        adapter = bm.getAdapter();
        startScan();
        BaseApplication.setUiActivity(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        ((AudioManager) getSystemService(AUDIO_SERVICE)).registerMediaButtonEventReceiver(new ComponentName(this, MediaButtonIntentReceiver.class));

        WsLog.i("onStart");

        if(getIntent()!=null && getIntent().getData()!=null) {
            handleDeepLink(getIntent().getData());
        }
        initAudioManager();
        initialize();
        
        // OneStore Update Check
        OneStoreUpdateChecker.checkUpdate(this);

/*
        mUEHandler = new Thread.UncaughtExceptionHandler() {

            @Override
            public void uncaughtException(Thread t, Throwable e) {
                e.printStackTrace();
                Toast.makeText(MainActivity.this, "인터넷 연결이 끊어져서 다시 연결합니다.", Toast.LENGTH_SHORT).show();
                try {

                    PrintWriter pw = new PrintWriter(new OutputStreamWriter(openFileOutput(DMP_FILENAME, 0)));
                    e.printStackTrace(pw);
                    pw.flush();
                    pw.close();
                } catch (FileNotFoundException e1) {
                    // do nothing
                }
                restartApp();
            }
        };

        Thread.setDefaultUncaughtExceptionHandler(mUEHandler);
*/
    }

    private MainScreenController getMainFragment() {
        Fragment current = getFragmentManager().findFragmentById(R.id.container_main);
        if (current instanceof MainScreenController) {
            return (MainScreenController) current;
        }
        return null;
    }

    private void copyAssetFile(Context context, String assetPath, File outFile) throws IOException {
        InputStream in = context.getAssets().open(assetPath);
        outFile.getParentFile().mkdirs();
        FileOutputStream out = new FileOutputStream(outFile);

        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }

        in.close();
        out.flush();
        out.close();
    }

    private void initAudioManager(){
        /*boolean isMediaVolume = SharedPreferencesCache.getPreference().useMediaVolume;
        AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        audioManager.setMode(isMediaVolume ? AudioManager.MODE_NORMAL : AudioManager.MODE_IN_COMMUNICATION);
//        audioManager.setMode(  AudioManager.MODE_NORMAL);

        if(isMediaVolume){
            audioManager.stopBluetoothSco();
            audioManager.setBluetoothScoOn(false);
        }else {
            audioManager.startBluetoothSco();
            audioManager.setBluetoothScoOn(true);

        }
        setVolumeControlStream(isMediaVolume? AudioManager.STREAM_MUSIC:AudioManager.STREAM_VOICE_CALL);*/
        boolean isMediaVolume = SharedPreferencesCache.getPreference().useMediaVolume;
        AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        audioManager.setMode(isMediaVolume ? AudioManager.MODE_NORMAL :AudioManager.MODE_IN_COMMUNICATION);
//        audioManager.setSpeakerphoneOn(!isMediaVolume);
        setVolumeControlStream(isMediaVolume? AudioManager.STREAM_MUSIC:AudioManager.STREAM_VOICE_CALL);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        Uri data = intent.getData();
        if(data != null) {
            handleDeepLink(data);
            MainScreenController mainFragment = getMainFragment();
            if (mainFragment != null) {
                mainFragment.joinChannel(SharedPreferencesCache.getLastChannel());
            }
        }
    }

    private void handleDeepLink(Uri data) {
        String id = data.getQueryParameter("id");
        String channelNumber = data.getQueryParameter("channel_number");
        String channelTitle = data.getQueryParameter("channel_title");
        String channelPw = data.getQueryParameter("channel_pw");

        try {
            ChannelsEntity channel = new ChannelsEntity();

            channel.id = Long.parseLong(id);
            channel.channel_number = Long.parseLong(channelNumber);
            channel.channel_title = channelTitle;
            channel.channel_pw = channelPw;

            SharedPreferencesCache.setLastChannel(channel);

            if (channel.channel_pw != null && !channel.channel_pw.equals(""))
                SharedPreferencesCache.putChannelPassword(channel.id, channel.channel_pw);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }



    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return true;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        WsLog.e("mainactivity::" + requestCode + "::" + resultCode);

//        if(null!=mFaceEditFragment && mFaceEditFragment.isVisible() && mFaceEditFragment.isOwnRequest(requestCode)){
//            mFaceEditFragment.onActivityResult(requestCode, resultCode, data);
//        }

        switch (requestCode) {
            case 111:
                break;
/*
            case CropImage.CROP_IMAGE_ACTIVITY_REQUEST_CODE:
                break;*/
        }
    }

    @Override
    public Resources getResources() {
        Resources res = super.getResources();
        Configuration cfg = new Configuration(res.getConfiguration());
        boolean changed = false;

        if (cfg.fontScale != 1.0f) { cfg.fontScale = 1.0f; changed = true; }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            if (cfg.densityDpi != DisplayMetrics.DENSITY_DEVICE_STABLE) {
                cfg.densityDpi = DisplayMetrics.DENSITY_DEVICE_STABLE; changed = true;
            }
        } else {
            if (cfg.densityDpi != DisplayMetrics.DENSITY_DEFAULT) {
                cfg.densityDpi = DisplayMetrics.DENSITY_DEFAULT; changed = true;
            }
        }
        if (changed) res.updateConfiguration(cfg, res.getDisplayMetrics());
        return res;
    }

    private static final int REQ_PERMS = 1001;

    private BluetoothAdapter adapter;
    private BluetoothLeScanner scanner;

    private boolean hasAllPerms() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                    && ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        } else {
            return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
    }
    private void requestAllPerms() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.BLUETOOTH_SCAN,
                            Manifest.permission.BLUETOOTH_CONNECT,
                            Manifest.permission.ACCESS_FINE_LOCATION
                    }, REQ_PERMS);
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{ Manifest.permission.ACCESS_FINE_LOCATION }, REQ_PERMS);
        }
    }

    private void startScan() {
        if (adapter == null || !adapter.isEnabled()) {
            return;
        }
        scanner = adapter.getBluetoothLeScanner();
        if (scanner == null) {
            return;
        }
        ScanSettings settings = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build();



        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        scanner.startScan(null, settings, scanCallback);
    }
    private void stopScan() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED) {
            scanner.stopScan(scanCallback);
        }
    }
    private final ScanCallback scanCallback = new ScanCallback() {
        @SuppressLint("MissingPermission")
        @Override public void onScanResult(int callbackType, ScanResult result) {
            if(BleClient.getInstance().isRunning()){
                stopScan();
            }
            BluetoothDevice device = result.getDevice();
            WsLog.d("Found: " + device.getName() + " / " + device.getAddress());
            String addr = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.BLUETOOTH_CONNECT)
                        == PackageManager.PERMISSION_GRANTED) {
                    addr = device.getAddress();
                }
            } else {
                addr = device.getAddress();
            }
            if (addr == null) return; // 주소 없으면 리스트 키로 쓰기 어려움

            SharedPreferences prefs = getApplicationContext().getSharedPreferences("Preference", Context.MODE_PRIVATE);
            String savedAddress= prefs.getString("macAddress","");
            WsLog.d(savedAddress);
            if(addr.equals(savedAddress)){
                BleClient.getInstance().startBle(result.getDevice());
            }

        }
        @Override public void onBatchScanResults(List<ScanResult> results) {}
        @Override public void onScanFailed(int errorCode) {
            WsLog.e("Scan failed: " + errorCode);
        }
    };

    @Override
    protected void onStart() {
        super.onStart();
        if (NetworkStateReceiver.isNetworkOfflined()) {
            NetworkStateReceiver.setNetworkOfflined(false);
            moveTaskToBack(true);
        }
        WtCallReceiver.initPhoneCallListener(this);
        WsLog.i("onResume: network offlined:" + NetworkStateReceiver.isNetworkOfflined());

//        if (initialized)
//            startFragment();
//        else
//            initialize();

//        LocalBroadcastManager.getInstance(this).registerReceiver(receiverFcm, new IntentFilter(WsFirebaseMessagingService.BroadcastFcmIdentifier));
    }

    @Override
    protected void onStop() {
        super.onStop();

    }

    @Override
    protected void onResume() {
        super.onResume();
        stopService(new Intent(this, FloatingButtonService.class));
        BaseApplication.setUiActivity(this);
        BaseApplication.activityResumed();
        WsLog.i("onResume: network offlined:" + NetworkStateReceiver.isNetworkOfflined());
//        if (BaseApplication.isNetworkOfflined()) {
//            BaseApplication.setNetworkOfflined(false);
//            Toast.makeText(MainActivity.this, "인터넷 연결이 끊어졌습니다.", Toast.LENGTH_SHORT).show();
//        BaseApplication.restartApp();
//        }

        Intent intent = getIntent();
        if (intent != null && intent.getBooleanExtra("openUserInfo", false)) {
            intent.removeExtra("openUserInfo"); // 한 번만 실행하도록 제거
            MainScreenController mainFragment = getMainFragment();
            if (mainFragment != null) {
                mainFragment.requestUserList();
            }
        }
    }

    //fo error::java.lang.IllegalStateException: Can not perform this action after onSaveInstanceState
    void startFragment() {
        if (!isFinishing()) {
            if (isDestroying) return;
            initialized = true;
            String lastScreen = SharedPreferencesCache.getLastUsedScreen();
            Fragment frag;
            if ("Big".equals(lastScreen)) {
                frag = new TalkieBigFragment();
            } else {
                frag = new TalkieFragment();
            }
            getFragmentManager().beginTransaction().replace(R.id.container_main, frag).commitAllowingStateLoss();
        }
    }


    @Override
    protected void onPause() {
        super.onPause();
        startService(new Intent(this, FloatingButtonService.class));
        BaseApplication.activityPaused();
    }

    void registerReceiver() {
        //todo 청력보호
//        mSettingsContentObserver = new SettingsContentObserver(MainActivity.this, new Handler());
//        getApplicationContext().getContentResolver().registerContentObserver(android.provider.Settings.System.CONTENT_URI, true, mSettingsContentObserver);

//        ComponentName component = new ComponentName(this, NetworkStateReceiver.class);
//        getPackageManager().setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
    }

    void unregisterReceiver() {
        if (mSettingsContentObserver != null)
            getApplicationContext().getContentResolver().unregisterContentObserver(mSettingsContentObserver);
//        ComponentName component = new ComponentName(this, NetworkStateReceiver.class);
//        getPackageManager().setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
//        int status = getPackageManager().getComponentEnabledSetting(component);
//        if(status == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
//            WsLog.d("receiver is enabled");
//        } else if(status == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
//            WsLog.d("receiver is disabled");
//        }
    }

    void checkGoogleApiAvailability() {
        if (isDestroying) return;

        GoogleApiAvailability availability = GoogleApiAvailability.getInstance();
        int errorCode = availability.getInstance().isGooglePlayServicesAvailable(this);

        if (errorCode != 0) {
            availability.showErrorDialogFragment(this, errorCode, 111, new DialogInterface.OnCancelListener() {

                @Override
                public void onCancel(DialogInterface dialogInterface) {
                    finish();
                }
            });
        }


    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        WsLog.i("MainActivity destroying");
        stopService(new Intent(this, FloatingService.class));
        hideNotiBar();
//        destroy();

//        System.exit(0);
        android.os.Process.killProcess(android.os.Process.myPid());

        stopService(new Intent(this, ForegroundNotiService.class));
    }

    public void destroy() {

//        unregisterReceiver();
//        ((AudioManager) getSystemService(AUDIO_SERVICE)).unregisterMediaButtonEventReceiver(new ComponentName(this, MediaButtonIntentReceiver.class));

        MainScreenController mainFragment = getMainFragment();
        if (mainFragment != null) {
//            mainFragment.stopThreads();
//            mainFragment.unregisterReceivers();
//            mainFragment.destroy();
        }

//        ChannelsOperator.out(null);
//        LocalBroadcastManager.getInstance(this).unregisterReceiver(receiverFcm);
//        getFragmentManager().beginTransaction().remove(mainFragment);

//        moveTaskToBack(true);
        finish();
    }

    public void restart() {
        unregisterReceiver();
        ((AudioManager) getSystemService(AUDIO_SERVICE)).unregisterMediaButtonEventReceiver(new ComponentName(MainActivity.this, MediaButtonIntentReceiver.class));

        MainScreenController mainFragment = getMainFragment();
        if (mainFragment != null) {
            mainFragment.stopThreads();
//                                mainFragment.destroy();
        }

        Intent mStartActivity = new Intent(MainActivity.this, MainActivity.class);
        int mPendingIntentId = 123456;
        if (mPendingIntent == null)
            mPendingIntent = PendingIntent.getActivity(MainActivity.this, mPendingIntentId, mStartActivity, PendingIntent.FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager mgr = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        mgr.cancel(mPendingIntent);
        mgr.set(AlarmManager.RTC, System.currentTimeMillis() + 100, mPendingIntent);

//        moveTaskToBack(true);
        finish();
//        android.os.Process.killProcess(android.os.Process.myPid());
    }


    void login() {

//        boolean autoLogin = Boolean.parseBoolean(SharedPreferencesCache.getStringData(SharedPreferencesCache.KeyAutoLogin));
        boolean autoLogin = true;
        final UserEntity user = SharedPreferencesCache.getCurrentUser();
        try {
//            WsLog.w(ObjectRecursivelyInfo.toStringRecursive(SharedPreferencesCache.getStringData(SharedPreferencesCache.KeyAutoLogin)));
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (autoLogin && user.id != 0 && user.user_phone_number != null && user.user_pw != null && user.ifkey != null) {
//            String refreshedToken = FirebaseInstanceId.getInstance().getToken();
//            UsersOperator.updateFmsToken(refreshedToken);

            UsersOperator.login(user, new HttpRequestAsync.OnCompleteListener() {
                @Override
                public void onSuccess(String result) {
                    if (isDestroying) return;

                    if (result == null || result.equals("")) {
                        onError(ResponseCodes.CodeUnknownException, result);
                        return;
                    }

                    Gson gson = new Gson();
                    ResponseMessageEntity res = gson.fromJson(result, ResponseMessageEntity.class);
                    if (res == null) {
                        onError(ResponseCodes.CodeUnknownException, result);
                        return;
                    }

                    AlertDialog.Builder alert;
                    switch (res.code) {
                        case CodeOk:
                            UserEntity resultUser = gson.fromJson(res.msg, UserEntity.class);
                            resultUser.user_pw = user.user_pw;
                            if (resultUser.id == 0) {
                                onError(ResponseCodes.CodeInsertionExist, result);
                                return;
                            }
                            SharedPreferencesCache.setCurrentUser(resultUser);
                            startFragment();
                            break;

                        case CodeSelectNone:
                            showLoginFragment();
                            break;
                        case CodeForbidden:
                            alert = new AlertDialog.Builder(MainActivity.this);
                            alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    dialog.dismiss();
                                    BaseApplication.destroy();
                                }
                            });
                            alert.setCancelable(false);
                            alert.setMessage("앱을 실행할 수 없습니다.");
                            alert.show();
                            break;

                        default:
                            onError(ResponseCodes.CodeUnknownException, result);
                            return;
                    }
                }

                @Override
                public void onFail(String result) {
                    Log.d(TAG, "onFail: "+result);
                    Toast.makeText(BaseApplication.getApplication().getApplicationContext(), getString(R.string.network_failure), Toast.LENGTH_LONG).show();
                }

                @Override
                public void onError(int code, String result) {
                    Toast.makeText(BaseApplication.getApplication().getApplicationContext(), getString(R.string.network_error), Toast.LENGTH_LONG).show();
                }
            });
        } else {
            showLoginFragment();
        }
    }

    private void showLoginFragment() {
        LoginFragment fragment = LoginFragment.newInstance();
        fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        fragment.setDismissListener(new DialogDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialogInterface) {
                if (getValueForBool(LoginFragment.KeyResultOk, false)) {
                    startFragment();
                } else {
                    Toast.makeText(MainActivity.this, "종료합니다.", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }
        });
        fragment.show(getFragmentManager(), LoginFragment.TAG);

    }

    public void externalViewToOpenURL(String url) {
        Uri uri = Uri.parse(url);
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        startActivity(intent);
    }

    PendingIntent mPendingIntent;
    private void initSoundUri(){
        RingtoneManager manager = new RingtoneManager(this);
        manager.setType(RingtoneManager.TYPE_NOTIFICATION);
        Cursor cursor = manager.getCursor();

        String startSound = SharedPreferencesCache.getPreference().startSound;
        String finishSound = SharedPreferencesCache.getPreference().finishSound;

        for(int i = 0; i < cursor.getCount(); i++) {
            String title = manager.getRingtone(i).getTitle(this);
            if(startSound.equals(title)){
                GlobalVars.startSoundUri = manager.getRingtoneUri(i);
            }
            if(finishSound.equals(title)){
                GlobalVars.finishSoundUri = manager.getRingtoneUri(i);
            }
        }
    }
    private void initMainHandler() {
        if (mainHandler == null)
            mainHandler = new Handler(new Handler.Callback() {
                @Override
                public boolean handleMessage(Message message) {
                    WsLog.i("mainHandler called: " + message.what);

                    switch (message.what) {
                        case BaseApplication.MainHandler_Restart:
                            WsLog.i("MainHandler_Restart");

                            if (isRestarting) {
                                Toast.makeText(MainActivity.this, "종료하는 중..", Toast.LENGTH_SHORT).show();
                                return true;
                            }
                            if (isDestroying) {
                                Toast.makeText(MainActivity.this, "재시작하는 중..", Toast.LENGTH_SHORT).show();
                                return true;
                            }
                            isRestarting = true;
                            restart();
                            return true;

                        case BaseApplication.MainHandler_Destroy:
                            if (isDestroying) {
                                Toast.makeText(MainActivity.this, "종료하는 중..", Toast.LENGTH_SHORT).show();
//                                return true;
                            }
                            isDestroying = true;
                            destroy();
                            return true;

                        case BaseApplication.MainHandler_Dialog_Restart:
                            if (mRestartDialog != null && mRestartDialog.isShowing()) {
                                mRestartDialog.dismiss();
                            }
                            AlertDialog.Builder alert = new AlertDialog.Builder(MainActivity.this);
                            alert.setTitle("네트워크 오류");
                            alert.setMessage((String) message.obj);
                            alert.setCancelable(false);
                            alert.setPositiveButton("앱 종료", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    BaseApplication.destroy();
                                    dialog.dismiss();
                                }
                            });
                            
                            mRestartDialog = alert.create();
                            mRestartDialog.show();
                            return true;

                        case BaseApplication.MainHandler_Dialog_Dismiss:
                            if (mRestartDialog != null && mRestartDialog.isShowing()) {
                                mRestartDialog.dismiss();
                                mRestartDialog = null;
                            }
                            return true;
                    }
                    return false;

                }
            });
        BaseApplication.setMainHandler(mainHandler);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        boolean ret = false;
        WsLog.w(event.getAction() + "//" + event.getKeyCode());

        MainScreenController mainFragment = getMainFragment();
        if (mainFragment != null) {
            ret = mainFragment.dispatchKeyEvent(event);
        }
        if (!ret)
            ret = super.dispatchKeyEvent(event);

        return ret;
    }

    @Override
    public void onBackPressed() {
        if (getFragmentManager().getBackStackEntryCount() > 0) {
            getFragmentManager().popBackStack();
        } else {
            moveTaskToBack(true);
        }
    }


    private void notificationSetup() {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        int notifyID = 4444;
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_UPDATE_CURRENT|  PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder;

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            String id = "Tbus_Channel";
            CharSequence name = "Tbus";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;

            NotificationChannel channel = new NotificationChannel(id, name, importance);
            channel.enableLights(true);
            channel.setLightColor(Color.RED);
            channel.enableVibration(false);
            channel.setShowBadge(false);
            manager.createNotificationChannel(channel);

            builder = new Notification.Builder(this, id);
        } else {
            builder = new Notification.Builder(this);
        }

        Notification notification = builder
                .setSmallIcon(R.drawable.icon_noti2)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.noti_text))
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .build();

        manager.notify(notifyID, notification);


/*
        Intent resultIntent = new Intent(getApplicationContext(), MainActivity.class);

        TaskStackBuilder stackBuilder = TaskStackBuilder.create(this);
        stackBuilder.addParentStack(MainActivity.class);
        stackBuilder.addNextIntent(resultIntent);

        PendingIntent resultPandingIntent = stackBuilder.getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT);

        mBuilder.setContentIntent(resultPandingIntent);

        startForeground(3452, mBuilder.build());
*/

    }


    private void hideNotiBar() {
        int notifyID = 4444;

        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        manager.cancel(notifyID);
    }

    void initialize() {
        checkGoogleApiAvailability();
        registerReceiver();
        notificationSetup();
        initSoundUri();
        initMainHandler();

        login();

/*
        new AsyncTask<Void, Void, Void>() {
            CreateProgressDialog dialog;
            String token;

            @Override
            protected void onPreExecute() {
                super.onPreExecute();
                this.dialog = CreateProgressDialog.show(MainActivity.this, null, null);
            }

            @Override
            protected Void doInBackground(Void... voids) {
                token = FirebaseInstanceId.getInstance().getToken();
                while (token == null || token.equals("")) {
                    try {
                        Thread.sleep(4000);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                    token = FirebaseInstanceId.getInstance().getToken();
                }
                return null;
            }

            @Override
            protected void onPostExecute(Void aVoid) {
                super.onPostExecute(aVoid);
                if (isDestroying) return;

                if (dialog != null) {
                    this.dialog.dismiss();
                    dialog = null;
                }
                login();
                WsLog.w("token length:" + token.length());
//                UsersOperator.updateFmsToken(token);

//                startFragment();
            }
        }.execute();
        */

    }
}
