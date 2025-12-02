package com.windnsoft.smartwalkietalkie.Bluetooth;

import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHeadset;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.util.Log;

import com.windnsoft.smartwalkietalkie.General.WsLog;

/**
 * 헤드셋의 연결 상태와 연결에 대한 감지를 함.
 *
 * @author PPSOne
 */
public class HeadsetStateBroadcastReceiver extends BroadcastReceiver {

    public interface HeadsetStateListener {
        void ConnectStates(int connectState, int connectDevice);
    }

    HeadsetStateListener listener;
    boolean bWiredHeadset = false;
    boolean bBTHeadSet = false;
    int connectDevice = DEVICE_EMPTY;
    int connectState = STATE_UNPLUGGED;

    final public static int STATE_UNPLUGGED = 0;
    final public static int STATE_PLUGGED = 1;

    final public static int DEVICE_EMPTY = 0;
    final public static int DEVICE_BT_HEADSET = 1;
    final public static int DEVICE_EARPHONE = 2;
    final public static int DEVICE_MICROPHONE = 3;
    final public static int DEVICE_UNKNOWN = 4;

    int IS_PLUGGED = 1;  // State - 0 for unplugged, 1 for plugged.
    int IS_MICROPHONE = 1; // microphone - 1 if headset has a microphone, 0 otherwise
    int IS_CONNECTED = 2; // State of the profile connection. STATE_CONNECTED == 2

    public static final String[] HEADSET_ACTIONS = {
            Intent.ACTION_HEADSET_PLUG,
            BluetoothDevice.ACTION_ACL_CONNECTED,
            BluetoothDevice.ACTION_ACL_DISCONNECTED,
            BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED
    };

    public HeadsetStateBroadcastReceiver() {
    }

    public HeadsetStateBroadcastReceiver HeadsetStateListener(HeadsetStateListener listener) {
        this.listener = listener;
        return this;
    }

    @Override
    public void onReceive(Context context, Intent intent) {

        String action = intent.getAction();

        boolean broadcast = false;

        // 1) 유선 헤드셋
        if (Intent.ACTION_HEADSET_PLUG.equals(action)) {
            int state = intent.getIntExtra("state", 0);       // Key는 소문자
            int mic = intent.getIntExtra("microphone", 0);

            bWiredHeadset = (state == 1);

            if (bWiredHeadset) {
                connectDevice = (mic == 1) ? DEVICE_MICROPHONE : DEVICE_EARPHONE;
            } else {
                connectDevice = DEVICE_EMPTY;
            }

            broadcast = true;
        }

        // 2) Bluetooth 연결됨
        else if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) {
            bBTHeadSet = true;
            connectDevice = DEVICE_BT_HEADSET;
            broadcast = true;
        }

        // 3) Bluetooth 끊김
        else if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) {
            bBTHeadSet = false;
            connectDevice = DEVICE_EMPTY;
            broadcast = true;
        }

        // 4) Bluetooth Adapter 상태
        else if (BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED.equals(action)) {
            int state = intent.getIntExtra(
                    BluetoothAdapter.EXTRA_CONNECTION_STATE,
                    BluetoothAdapter.ERROR);

            bBTHeadSet = (state == BluetoothAdapter.STATE_CONNECTED);

            if (!bBTHeadSet) connectDevice = DEVICE_EMPTY;

            broadcast = true;
        }

        if (broadcast && listener != null) {
            listener.ConnectStates(ConnectState(), ConnectDevice());
        }
    }


    /**
     * 연결 상태.
     *
     * @return
     */
    public int ConnectState() {
        if (bWiredHeadset || bBTHeadSet) {
            return STATE_PLUGGED;
        }
        return STATE_UNPLUGGED;
    }

    /**
     * 접속중인 이어폰 종류
     *
     * @return
     */
    public int ConnectDevice() {
        if (bWiredHeadset) {
            return connectDevice;
        } else if (bBTHeadSet) {
            return DEVICE_BT_HEADSET;
        }
        return DEVICE_EMPTY;
    }

    /**
     * 해드셋 필터
     *
     * @return
     */
    public static IntentFilter Filter() {
        IntentFilter filter = new IntentFilter();
        for (String action : HEADSET_ACTIONS) {
            filter.addAction(action);
        }
        return filter;
    }

    public String ConnectedDevice(int device) {
        String connetedDevice = "";
        if (device == DEVICE_EMPTY) {
            connetedDevice = "";
        } else if (device == DEVICE_BT_HEADSET) {
            connetedDevice = "";
        } else if (device == DEVICE_EARPHONE) {
            connetedDevice = "이어폰";
        } else if (device == DEVICE_MICROPHONE) {
            //connetedDevice = "마이크 이어폰";
            connetedDevice = "이어폰";        // 그냥 이어폰으로 표시해달라고 함
        } else if (device == DEVICE_UNKNOWN) {
            connetedDevice = "알수 없는 장치";
        }

        return connetedDevice;
    }
}
