package com.windnsoft.smartwalkietalkie.Bluetooth;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.*;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;

import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.General.WsLog;

import java.io.UnsupportedEncodingException;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public class BleClient {
    private static final UUID SERVICE_UUID = UUID.fromString("0000ffa0-0000-1000-8000-00805f9b34fb");
    private static final UUID CHAR_UUID    = UUID.fromString("0000ffa8-0000-1000-8000-00805f9b34fb");

    private static final UUID CCCD_UUID    = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    private static final int PRESS_BYTE   = 0x01; // PTT DOWN
    private static final int RELEASE_BYTE = 0x00; // PTT UP

    private static final byte[][] PressList   = { "+PTT=P".getBytes() };
    private static final byte[][] ReleaseList = { "+PTT=R".getBytes() };

    public BluetoothGatt getGatt() {
        return gatt;
    }

    public void setGatt(BluetoothGatt gatt) {
        this.gatt = gatt;
    }

    private BluetoothGatt gatt;
    private BluetoothDevice device;
    private final AtomicBoolean isRunning = new AtomicBoolean(false);

    private static BleClient instance;
    public static BleClient getInstance() {
        if (instance == null) instance = new BleClient();
        return instance;
    }

    private BleClient() {}

    @SuppressLint("MissingPermission")
    public void startBle(BluetoothDevice dev) {
        if (isRunning.get()) return;

        isRunning.set(true);
        if (dev == null) {
            WsLog.e("BLE: device null");
            return;
        }
        this.device = dev;
        WsLog.i("BLE: connectGatt to " + dev.getAddress());
        gatt = dev.connectGatt(BaseApplication.getApplication(), false, gattCallback);
        dev.getAddress();

        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences("Preference", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("macAddress", dev.getAddress());
        editor.apply();
    }

    @SuppressLint("MissingPermission")
    public void stopBle() {
        if (gatt != null) {
            try {
                gatt.disconnect();
                gatt.close();
            } catch (Exception ignored) {}
        }
        gatt = null;
        device = null;
        isRunning.set(false);
        WsLog.i("BLE: stopped");

        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences("Preference", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("macAddress", "");
        editor.apply();
    }

    public boolean isRunning() { return isRunning.get(); }

    // ========== GATT 콜백 ==========
    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {

        @Override
        public void onConnectionStateChange(BluetoothGatt g, int status, int newState) {
            Context context =BaseApplication.getApplication().getApplicationContext();

            WsLog.i("BLE state=" + newState + " status=" + status);
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP){
                    if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                        Toast.makeText(context, "BLE 권한이 없습니다.", Toast.LENGTH_SHORT).show();
                        return;
                    }g.requestMtu(185);
                }
                else if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(context, "BLE 권한이 없습니다.", Toast.LENGTH_SHORT).show();
                    return;
                }g.discoverServices();
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                stopBle();
            }
        }

        @SuppressLint("MissingPermission")
        @Override
        public void onMtuChanged(BluetoothGatt g, int mtu, int status) {
            Context context =BaseApplication.getApplication().getApplicationContext();
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(context, "BLE 권한이 없습니다.", Toast.LENGTH_SHORT).show();
                return;
            }
            g.discoverServices();
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt g, int status) {
            WsLog.i("onServicesDiscovered status=" + status);
            dumpGattTable(g);
            BluetoothGattService svc = g.getService(SERVICE_UUID);
            if (svc == null) {
                WsLog.e("BLE: service not found");
                return;
            }
            BluetoothGattCharacteristic ch = svc.getCharacteristic(CHAR_UUID);
            if (ch == null) {
                WsLog.e("BLE: char not found");
                return;
            }
            enableNotify(g, ch);
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            byte[] v = c.getValue();
            WsLog.d(c.toString());
            if (v == null || v.length == 0) return;
            handleInput(v);
        }
    };

    @SuppressLint("MissingPermission")
    private void enableNotify(BluetoothGatt g, BluetoothGattCharacteristic ch) {
        g.setCharacteristicNotification(ch, true);
        BluetoothGattDescriptor cccd = ch.getDescriptor(CCCD_UUID);
        if (cccd != null) {
            cccd.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
            boolean success = g.writeDescriptor(cccd);
            WsLog.i("BLE: Notify enabled, writeDescriptor success: " + success);
        }
    }

    private void handleInput(byte[] data) {
        int b0 = data[0] & 0xFF;
        WsLog.i("BLE: payload len=" + data.length + ", first=" + String.format("0x%02X", b0));

        if (b0 == PRESS_BYTE) {
            Intent i = new Intent(GlobalVars.IntentKeySeecodeBtnPress);
            i.setPackage(BaseApplication.getApplication().getPackageName());
            BaseApplication.getApplication().sendBroadcast(i);
            WsLog.i("BLE: PTT DOWN (0x01)");
            return;
        }
        if (b0 == RELEASE_BYTE) {

            Intent i = new Intent(GlobalVars.IntentKeySeecodeBtnRelease);
            i.setPackage(BaseApplication.getApplication().getPackageName());
            BaseApplication.getApplication()
                    .sendBroadcast(i);

            WsLog.i("BLE: PTT UP (0x00)");
            return;
        }
    }

    private boolean equalsAny(byte[] in, byte[][] patterns) {
        for (byte[] p : patterns) if (Arrays.equals(in, p)) return true;
        return false;
    }
    private static String propStr(int props) {
        StringBuilder sb = new StringBuilder();

        if ((props & BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) sb.append("NOTIFY ");

        if ((props & BluetoothGattCharacteristic.PROPERTY_READ) != 0) sb.append("READ ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) sb.append("WRITE ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) sb.append("WRITE_NR ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) sb.append("NOTIFY ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) sb.append("INDICATE ");
        return sb.toString().trim();
    }

    private void dumpGattTable(BluetoothGatt g) {
        for (BluetoothGattService s : g.getServices()) {
            WsLog.i("[GATT] Service " + s.getUuid());
            for (BluetoothGattCharacteristic c : s.getCharacteristics()) {
                WsLog.i("  Char " + c.getUuid() + " props=" + propStr(c.getProperties()));
                for (BluetoothGattDescriptor d : c.getDescriptors()) {
                    WsLog.i("    Desc " + d.getUuid());
                }
            }
        }
    }

}
