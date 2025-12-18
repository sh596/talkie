package com.windnsoft.smartwalkietalkie.Bluetooth;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.*;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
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

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int reconnectAttempts = 0;
    private static final int MAX_RECONNECT = 5;
    private static final long RECONNECT_DELAY_MS = 3000L; // 3초 간격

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

        reconnectAttempts = 0;
        if (dev == null) {
            WsLog.e("BLE: device null");
            return;
        }
        this.device = dev;
        WsLog.i("BLE: connectGatt to " + dev.getAddress());

        if (gatt != null) {
            try {
                gatt.disconnect();
                gatt.close();
            } catch (Exception ignored) {}
            gatt = null;
        }
        gatt = dev.connectGatt(BaseApplication.getApplication(), false, gattCallback);
        dev.getAddress();

        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences("Preference", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("macAddress", dev.getAddress());
        editor.apply();
    }
    @SuppressLint("MissingPermission")
    private void cleanupGattOnly() {
        if (gatt != null) {
            try {
                gatt.disconnect();
                gatt.close();
            } catch (Exception ignored) {}
        }
        gatt = null;
        WsLog.i("BLE: gatt cleaned");
    }
    @SuppressLint("MissingPermission")
    public void stopBle() {


        cleanupGattOnly();
        device = null;
        isRunning.set(false);

        reconnectAttempts = 0;
        WsLog.i("BLE: stopped");

        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences("Preference", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("macAddress", "");
        editor.apply();
    }
    private void scheduleReconnect() {
        if (device == null) {
            WsLog.e("BLE: no device to reconnect");
            return;
        }

        if (!isRunning.get()) {
            // 사용자가 stopBle() 해서 더 이상 유지 원치 않는 상태
            WsLog.i("BLE: isRunning == false, skip reconnect");
            return;
        }

        if (reconnectAttempts >= MAX_RECONNECT) {
            WsLog.e("BLE: max reconnect attempts reached");
            // 여기서 완전히 정리할지, 조용히 포기할지 선택
            cleanupGattOnly();
            return;
        }

        reconnectAttempts++;
        WsLog.i("BLE: schedule reconnect #" + reconnectAttempts);

        handler.postDelayed(() -> {
            // 딜레이 동안 사용자가 stopBle() 눌렀을 수도 있으니 다시 체크
            if (!isRunning.get()) {
                WsLog.i("BLE: user stopped, cancel reconnect");
                return;
            }

            WsLog.i("BLE: trying reconnect to " + device.getAddress());
            // 여기서 startBle()는 isRunning 중복 체크가 있으니
            // 직접 gatt만 연결하도록 별도 메서드로 빼도 됨
            cleanupGattOnly(); // 혹시 남아있을지 모르니 한 번 더 정리
            gatt = device.connectGatt(BaseApplication.getApplication(), false, gattCallback);
        }, RECONNECT_DELAY_MS);
    }

    public boolean isRunning() { return isRunning.get(); }

    // ========== GATT 콜백 ==========
    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {

        @SuppressLint("MissingPermission")
        @Override
        public void onConnectionStateChange(BluetoothGatt g, int status, int newState) {
            Context context = BaseApplication.getApplication().getApplicationContext();

            WsLog.i("BLE state=" + newState + " status=" + status);

            if (newState == BluetoothProfile.STATE_CONNECTED) {
                // 연결 성공 → 재시도 카운트 리셋
                reconnectAttempts = 0;
                new Handler(Looper.getMainLooper()).post(() -> {
                    BluetoothDevice device = g.getDevice();
                    if (device != null) {
                        String deviceName = device.getName();
                        if (deviceName == null || deviceName.isEmpty()) {
                            deviceName = device.getAddress();
                        }
                        Toast.makeText(context, deviceName + "에 연결되었습니다.", Toast.LENGTH_SHORT).show();
                    }
                });
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                        Toast.makeText(context, "BLE 권한이 없습니다.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    g.requestMtu(185);
                } else if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(context, "BLE 권한이 없습니다.", Toast.LENGTH_SHORT).show();
                    return;
                }
                g.discoverServices();

            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                WsLog.i("BLE: DISCONNECTED (status=" + status + ")");

                // status == GATT_SUCCESS 이면서 사용자가 직접 disconnect를 호출한 경우도 있을 수 있음.
                // 여기서는 isRunning 플래그로 "사용자가 계속 유지하고 싶은 상태"인지 판별.
                cleanupGattOnly();

                if (isRunning.get()) {
                    // 우리가 유지하고 싶었는데 끊긴 경우 → 재연결 시도
                    scheduleReconnect();
                } else {
                    // 이미 stopBle()가 호출된 상태라면 그냥 정리만
                    WsLog.i("BLE: user stopped, no reconnect");
                }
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
