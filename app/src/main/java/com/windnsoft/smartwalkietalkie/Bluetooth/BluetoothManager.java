package com.windnsoft.smartwalkietalkie.Bluetooth;

import static com.windnsoft.smartwalkietalkie.service.TalkieService.ACTION_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieService.EARPHONE_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieService.EXTRA_MY_EARPHONE;
import static com.windnsoft.smartwalkietalkie.service.TalkieService.EXTRA_MY_EARPHONE_BT;
import static com.windnsoft.smartwalkietalkie.service.TalkieService.EXTRA_STATE;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.util.Log;
import android.widget.Toast;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.service.TalkieService;

public class BluetoothManager {
    final static String TAG = "BluetoothManager";
    private Context context;

    public interface OnBluetoothStatusListener {
        void onChange(boolean connected);
    }

    private boolean bBluetoothScoConnected = false;
    public boolean bBluetoothStateChanged = false;
    int headsetState;
    OnBluetoothStatusListener onBluetoothStatusListener;
    final String[] SeecodeDevices = {
            "SCP960",
            "SCP860"
    };

    static BluetoothManager instance;
    public long btSetTime;

    public static BluetoothManager btInstance() {
        if (instance == null) instance = new BluetoothManager();
        return instance;
    }

    public void setOnBluetoothStatusListener(OnBluetoothStatusListener listener) {
        this.onBluetoothStatusListener = listener;
    }

    public void checkBluetoothConnectionWithThread(final Context $context) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                checkBluetoothConnection($context);
            }
        }).start();
    }

    public void checkBluetoothConnection(final Context $context) {
        this.context = $context;

        if (BluetoothAdapter.getDefaultAdapter() == null ) {
            return;
        }
        // true == headset connected && connected headset is support hands free
        int state = BluetoothAdapter.getDefaultAdapter().getProfileConnectionState(BluetoothProfile.HEADSET);
        boolean connected;

        if (state == BluetoothProfile.STATE_CONNECTED) {
            WsLog.w("Bluetooth connected:" + state);
            connected = true;
        } else {

            WsLog.w("Bluetooth not connected:" + state);
            connected = false;

        }
        if (bBluetoothScoConnected != connected) {
            WsLog.e("Bluetooth changed: b:" + bBluetoothScoConnected + "/a:" + connected);
            bBluetoothStateChanged = true;
            bBluetoothScoConnected = connected;
        } else {
            bBluetoothStateChanged = false;
        }

        if (bBluetoothStateChanged && onBluetoothStatusListener != null) {
            onBluetoothStatusListener.onChange(bBluetoothScoConnected);
        }
/*
        AudioManager audioManager = (AudioManager) BaseApplication.getApplication().getSystemService(Context.AUDIO_SERVICE);
        boolean hConnected;
        if (audioManager.isWiredHeadsetOn()) {
            hConnected = true;
        } else hConnected = false;
        if (headphoneConnected != hConnected) headphoneConnected = hConnected;
*/

        checkBluetoothSco($context);
    }

    BluetoothProfile.ServiceListener bpServiceListener;

    public BluetoothProfile proxy2;
    private void checkBluetoothSco(final Context $context) {
        if (bpServiceListener == null) {
            bpServiceListener = new BluetoothProfile.ServiceListener() {
                int seecodeProfile;

                @Override
                public void onServiceDisconnected(int profile) {
                    proxy2 = null;
                    switch (profile) {
                        case BluetoothProfile.HEADSET:
                            bluetoothDisable();
                            WsLog.w("bluetooth disconnected:" + profile);
                            break;
                        case BluetoothProfile.A2DP:
                            WsLog.w("a2dp disconnected");
                            break;
                    }
                }

                @Override
                public void onServiceConnected(int profile, BluetoothProfile proxy) {
                    proxy2 = proxy;
                    switch (profile) {
                        case BluetoothProfile.HEADSET:
                            for (BluetoothDevice device : proxy.getConnectedDevices()) {
                                WsLog.w("|" + device.getName() + " | " + device.getAddress() + " | " + proxy.getConnectionState(device) + "(connected = " + BluetoothProfile.STATE_CONNECTED + ") profile=" + profile);
//                                for (String seecode : SeecodeDevices) {
//                                    if (seecode.equals(device.getName())) {
//                                        WsLog.e("Seecode connected:" + seecode);
//                                        SppClient.sppInstance().startSppSocket(device);
//                                        seecodeProfile = profile;
//                                    }
//                                }
                            }

//                            BluetoothAdapter.getDefaultAdapter().closeProfileProxy(profile, proxy);
                            try {
                                Thread.sleep(300);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }

                            if(proxy.getConnectedDevices().size() > 0) {
                                bluetoothEnable();
                            }

                            break;
                        case BluetoothProfile.A2DP:
                            WsLog.w("a2dp connected");
                            break;
                    }
                }
            };
        }
        try {
            BluetoothAdapter.getDefaultAdapter().getProfileProxy($context, bpServiceListener, BluetoothProfile.HEADSET);
//            BluetoothAdapter.getDefaultAdapter().getProfileProxy($context, serviceListener, BluetoothProfile.A2DP);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    void bluetoothEnable() {
        btSetTime = System.currentTimeMillis();
        AudioManager audioManager = (AudioManager) BaseApplication.getApplication().getSystemService(Context.AUDIO_SERVICE);
        boolean useMediaVolume = SharedPreferencesCache.getPreference().useMediaVolume;

        if(useMediaVolume){
            audioManager.setMode(AudioManager.MODE_NORMAL);
        }else {
//            audioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
            audioManager.setMode(AudioManager.MODE_NORMAL);

        }

        audioManager.setSpeakerphoneOn(false);
        //Todo Teo
//        audioManager.setSpeakerphoneOn(true);
        /**
         * BluetoothDevice.getAddress()' on a null object reference 대응
         * 16.10.08
         */
        try {
            if(useMediaVolume){
                audioManager.stopBluetoothSco();
            }else {
                /*audioManager.setBluetoothScoOn(true);
                audioManager.startBluetoothSco();*/
            }
        } catch (NullPointerException e) {
            Log.d(TAG, "startBluetoothSco() failed. no bluetooth device connected.");
            audioManager.setBluetoothScoOn(false);
            if (this.context != null)
                Toast.makeText(context, "블루투스에 연결할 수 없습니다.", Toast.LENGTH_SHORT).show();
        }
    }

    void bluetoothDisable() {
        btSetTime = System.currentTimeMillis();
        AudioManager audioManager = (AudioManager) BaseApplication.getApplication().getSystemService(Context.AUDIO_SERVICE);

        audioManager.setMode(AudioManager.MODE_NORMAL);
//        audioManager.setSpeakerphoneOn(true);
        audioManager.setBluetoothScoOn(false);
        if (audioManager.isBluetoothScoOn())
            audioManager.stopBluetoothSco();
    }

    HeadsetStateBroadcastReceiver headsetStateReceiver;
    BroadcastReceiver bluetoothReceiver;

    public void registerBluetoothReceiver(final Context context) {
        if (bluetoothReceiver == null) {
            bluetoothReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    checkBluetoothConnection(context);
                }
            };
        }
//        IntentFilter filter = new IntentFilter();
//        filter.addAction(Intent.ACTION_HEADSET_PLUG);
//        //Broadcast Action: BluetoothA2dpOff Headset plugged in or unplugged.
//        filter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
//        filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
//        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        if (Build.VERSION.SDK_INT >= 34) {
            // Android 14+: 플래그 반드시 명시
            context.registerReceiver(bluetoothReceiver, HeadsetStateBroadcastReceiver.Filter(), /* flags */ Context.RECEIVER_NOT_EXPORTED);
            // 또는 API 26+ 오버로드를 쓰는 경우:
            // context.registerReceiver(bluetoothReceiver, filter, /* broadcastPermission */ null, /* scheduler */ null, /* flags */ Context.RECEIVER_NOT_EXPORTED);
        } else if (Build.VERSION.SDK_INT >= 26) {
            // 구버전 호환 오버로드
            context.registerReceiver(bluetoothReceiver, HeadsetStateBroadcastReceiver.Filter(), null, null);
        } else {
            context.registerReceiver(bluetoothReceiver, HeadsetStateBroadcastReceiver.Filter());
        }

//        if (headsetStateReceiver == null) {
//            headsetStateReceiver = new HeadsetStateBroadcastReceiver();
//            headsetStateReceiver.HeadsetStateListener(new HeadsetStateBroadcastReceiver.HeadsetStateListener() {
//                @Override
//                public void ConnectStates(int connectState, int connectDevice) {
//                    checkBluetoothConnection(context);
//                }
//            });
//        }
//        context.registerReceiver(headsetStateReceiver, headsetStateReceiver.Filter());
//        registerBluetoothReceiver2(context);
    }

    public void unregisterBluetoothReceiver(Context context) {
        try {
            context.unregisterReceiver(bluetoothReceiver);
//        context.unregisterReceiver(brScoReceiver);
//            context.unregisterReceiver(headsetStateReceiver);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setHeadsetState(int headsetState) {
        this.headsetState = headsetState;
    }

    public int getHeadsetState() {
        return headsetState;
    }

    public void startBluetoothSco() {
        if (isBluetoothScoConnected())
            stopBluetoothSco();
        final Context context = BaseApplication.getApplication();
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);

        if (am.isBluetoothScoAvailableOffCall()) {

            //if( !am.isBluetoothScoOn() ) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
                    am.setMode(AudioManager.MODE_IN_CALL);
                    //am.setMicrophoneMute(true);

                    am.setBluetoothScoOn(true);
                    BluetoothAdapter bta = BluetoothAdapter.getDefaultAdapter();
                    if (bta.isEnabled()) {
                        am.startBluetoothSco();
                    } else {
                        am.setBluetoothScoOn(false);
                        am.stopBluetoothSco();
                        am.setMode(AudioManager.MODE_NORMAL);
                    }

                }
            }, 3000);

            //}
        }
    }

    public void stopBluetoothSco() {
        Context context = BaseApplication.getApplication();
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        am.setBluetoothScoOn(false);
        am.stopBluetoothSco();
        am.setMode(AudioManager.MODE_NORMAL);
    }

    public int getAudioTrackStreamType() {
        int streamType;
        if (SharedPreferencesCache.getPreference().useMediaVolume) {
            streamType = AudioManager.STREAM_VOICE_CALL;
        } else {
            streamType = AudioManager.STREAM_MUSIC;
        }
        return streamType;
    }

    public void setBluetoothScoConnected(boolean bConnected) {
        this.bBluetoothScoConnected = bConnected;
        if (bConnected) {
        } else {
            stopBluetoothSco();
        }
    }

    public boolean isBluetoothScoConnected() {
        return bBluetoothScoConnected;
    }


    BroadcastReceiver brScoReceiver;

    public void registerBluetoothReceiver2(Context context) {
        if (brScoReceiver == null) {
            brScoReceiver = new BroadcastReceiver() {

                @Override
                public void onReceive(Context context, Intent intent) {
                    WsLog.i("[Bluetooth SCO] " + intent);

                    int status = intent.getIntExtra(AudioManager.EXTRA_SCO_AUDIO_STATE, -1);

                    if (status == AudioManager.SCO_AUDIO_STATE_CONNECTED) {
                        WsLog.i("[Bluetooth SCO] SCO_AUDIO_STATE_CONNECTED");
//                    app.BluetoothScoConnected(true);
                    } else if (status == AudioManager.SCO_AUDIO_STATE_CONNECTING) {
                        WsLog.i("[Bluetooth SCO] SCO_AUDIO_STATE_CONNECTING");
                        Thread th = new Thread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    Thread.sleep(5000);
                                    //Todo Teo
//                                    Thread.sleep(1000);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }

//                            if (!app.BluetoothScoConnected()) {
//                                WsLog.e("[Bluetooth SCO] TIME OUT");
//                                app.BluetoothScoStop();
//                            }
                            }
                        });
                        th.setName("BT SCO WAITING");
                        th.start();
                    } else if (status == AudioManager.SCO_AUDIO_STATE_DISCONNECTED) {
                        WsLog.i("[Bluetooth SCO] SCO_AUDIO_STATE_DISCONNECTED");
//                    app.BluetoothScoConnected(false);
                    } else if (status == AudioManager.SCO_AUDIO_STATE_ERROR) {
                        WsLog.e("[Bluetooth SCO] SCO_AUDIO_STATE_ERROR");
//                    app.BluetoothScoConnected(false);
                    }
                }
            };
        }
        IntentFilter filterSCO = new IntentFilter();
        filterSCO.addAction(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED);
        context.registerReceiver(brScoReceiver, filterSCO);
    }

    private void getHeadsetReceiver() {

        if (headsetStateReceiver == null)
            headsetStateReceiver = new HeadsetStateBroadcastReceiver();


        headsetStateReceiver.HeadsetStateListener(new HeadsetStateBroadcastReceiver.HeadsetStateListener() {
            @Override
            public void ConnectStates(int connectState, int connectDevice) {
                if (connectState == HeadsetStateBroadcastReceiver.STATE_PLUGGED) {
                    if (connectDevice == HeadsetStateBroadcastReceiver.DEVICE_EARPHONE) {
//                        app.HeadsetState(HeadsetStateBroadcastReceiver.DEVICE_EARPHONE);
//                        app.BluetoothScoStop();
                    } else if (connectDevice == HeadsetStateBroadcastReceiver.DEVICE_MICROPHONE) {
//                        app.HeadsetState(HeadsetStateBroadcastReceiver.DEVICE_MICROPHONE);
//                        app.BluetoothScoStop();
                    } else if (connectDevice == HeadsetStateBroadcastReceiver.DEVICE_BT_HEADSET) {
//                        app.HeadsetState(HeadsetStateBroadcastReceiver.DEVICE_BT_HEADSET);
//                        app.BluetoothScoStart();
                    } else {
//                        app.HeadsetState(HeadsetStateBroadcastReceiver.DEVICE_UNKNOWN);
//                        app.BluetoothScoStop();
                    }
                } else {
//                    app.HeadsetState(HeadsetStateBroadcastReceiver.DEVICE_EMPTY);
//                    app.BluetoothScoStop();
                }

//                if (app.MyInfo() != null) {
//                    MemberInfo info = app.MyInfo();
//                    info.MemberEarphone(headsetStateReceiver.ConnectedDevice(app.HeadsetState()));
//                    app.RequestMyInfoChange(info);
//                    UiUpdateMyInfo();
//                }
            }
        });
    }

    // ✅ 앱이 완전히 종료될 때만 호출 (예: Application.onTerminate() or Service.onDestroy())
    public void release() {
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (proxy2 != null) {
            adapter.closeProfileProxy(BluetoothProfile.HEADSET, proxy2);
            proxy2 = null;
        }
    }
}
