package com.windnsoft.smartwalkietalkie.Bluetooth;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;
import android.content.pm.PackageManager;

import androidx.core.app.ActivityCompat;

import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.General.WsLog;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class SppClient {
    final static UUID sppUuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    final static byte[][] SeecodePressList = {
//        {60, 0, 0, 7, 0, 0, 62},
            "+PTT=P".getBytes()
    };

    final static byte[][] SeecodeReleaseList = {
            {60, 2, 0, 7, 0, 0, 62}, //scp960
            "+PTT=R".getBytes() //SCP860 등
    };

    final String[] SppList = {
            "SHP-612",
//            "SHP612",
            "SCP960",
            "SCP860"
    };

    private ExecutorService executorService;
    private BluetoothSocket btSocket;
    private boolean isRunning = false;

    private static SppClient instance;

    public static SppClient sppInstance() {
        if (instance == null)
            instance = new SppClient();
        return instance;
    }

    public void startSppSocket(final BluetoothDevice device) {

        if (isRunning && btSocket != null && btSocket.isConnected()) return;

        final BluetoothAdapter btAdapter = BluetoothAdapter.getDefaultAdapter();

        if (btAdapter == null) {
            WsLog.e("Bluetooth adapter is not available.");
            return;
        }

        if (!btAdapter.isEnabled()) {
            WsLog.e("Bluetooth is disabled. Check configuration.");
            return;
        }

        stopSppSocket();

        executorService = Executors.newFixedThreadPool(1);
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                // btAdapter가 null일 가능성도 체크하면 좋지만, 호출부에서 보장된다고 가정합니다.
                if (btAdapter == null) {
                    WsLog.e("BluetoothAdapter is null");
                    return;
                }

                // 이 반환값은 사용되지 않지만, 상태 갱신 목적이라면 유지합니다.
                btAdapter.getProfileConnectionState(1);

                // 1. 장치 탐색 및 연결 단계
                if (device == null) {
                    BluetoothDevice targetDevice = null;
                    Set<BluetoothDevice> bondedDevices = btAdapter.getBondedDevices();

                    // 방어코드: bondedDevices가 null일 수 있음
                    if (bondedDevices != null && !bondedDevices.isEmpty()) {
                        outerloop:
                        for (BluetoothDevice dev : bondedDevices) {
                            String devName = dev.getName();
                            String devAddress = dev.getAddress();

                            // 방어코드: 이름이 null인 장치는 로그만 남기고 스킵 (NPE 방지 핵심)
                            if (devName == null) {
                                WsLog.w("Skip device with null name. Address: " + devAddress);
                                continue;
                            }

                            WsLog.i("Paired device: " + devName + " (" + devAddress + ")");

                            for (String spp : SppList) {
                                if (devName.startsWith(spp)) {
                                    // UUID 확인 (Null 체크 포함)
                                    if (dev.getUuids() != null) {
                                        WsLog.i(Arrays.toString(dev.getUuids()));
                                    }

                                    try {
                                        btSocket = dev.createRfcommSocketToServiceRecord(sppUuid);
                                        btSocket.connect();
                                        // 연결 성공 시
                                        targetDevice = dev;
                                        WsLog.i("Connected to the bluetooth socket: " + spp);
                                        break outerloop;
                                    } catch (IOException ex) {
                                        WsLog.e("Failed to create/connect RfComm socket: " + spp + " : " + ex.toString());
                                        // 연결 실패 시 소켓 닫기 시도 (리소스 누수 방지)
                                        try {
                                            if(btSocket != null) btSocket.close();
                                        } catch (IOException ignored) {}
                                        btSocket = null;
                                        continue outerloop; // 다음 장치 시도
                                    }
                                }
                            }
                        }
                    } else {
                        WsLog.e("No bonded devices found.");
                    }

                    if (targetDevice == null) {
                        WsLog.e("Target Bluetooth device is not found.");
                        return;
                    }

                } else {
                    // 특정 device가 지정된 경우
                    try {
                        btSocket = device.createRfcommSocketToServiceRecord(sppUuid);
                        WsLog.i("Created a bluetooth socket.");
                        btSocket.connect();
                        WsLog.i("Connected to the bluetooth socket.");
                    } catch (IOException ex) {
                        WsLog.e("Failed to connect to specific device: " + ex.toString());
                        try {
                            if (btSocket != null) btSocket.close();
                        } catch (IOException ignored) {}
                        btSocket = null;
                        return;
                    }
                }

                // 2. 데이터 수신 단계 (Socket 통신)
                // 여기서부터는 소켓이 연결된 상태여야 합니다.
                if (btSocket == null) {
                    WsLog.e("Bluetooth socket is null after connection attempt.");
                    return;
                }

                InputStream inputStream = null;
                try {
                    inputStream = btSocket.getInputStream();
                    isRunning = true;

                    byte[] buf = new byte[128];

                    while (isRunning) {
                        // read는 블로킹 함수입니다.
                        int len = inputStream.read(buf);

                        if (len == -1) {
                            WsLog.e("Input stream read -1 (Connection closed by remote)");
                            break;
                        }

                        // 유효한 데이터만 복사
                        byte[] inCode = Arrays.copyOf(buf, len);

                        // 로그 출력 시 예외 방지 (UTF-8 변환 등)
                        try {
                            WsLog.i("SPP input:" + len + "//\n" + Arrays.toString(inCode) + " :: " + new String(inCode, "UTF-8"));
                        } catch (Exception e) {
                            WsLog.e("Log printing error: " + e.getMessage());
                        }

                        // 버튼 눌림/뗌 처리
                        checkAndSendBroadcast(inCode, SeecodePressList, GlobalVars.IntentKeySeecodeBtnPress);
                        checkAndSendBroadcast(inCode, SeecodeReleaseList, GlobalVars.IntentKeySeecodeBtnRelease);
                    }

                } catch (IOException ex) {
                    WsLog.e("Connection lost or failed to read: " + ex.toString());
                } finally {
                    isRunning = false;
                    if (btSocket != null) {
                        try {
                            btSocket.close();
                            WsLog.i("Bluetooth socket closed in finally block.");
                        } catch (IOException ex) {
                            WsLog.e("Failed to close the bluetooth socket: " + ex.toString());
                        }
                        btSocket = null;
                    }
                    if (inputStream != null) {
                        try { inputStream.close(); } catch (IOException ignored) {}
                    }
                }
            }

            private void checkAndSendBroadcast(byte[] inCode, byte[][] checkList, String action) {
                for (byte[] seecode : checkList) {
                    if (Arrays.equals(seecode, inCode)) {
                        Intent i = new Intent(action);
                        i.setPackage(BaseApplication.getApplication().getPackageName());
                        BaseApplication.getApplication().sendBroadcast(i);
                        break;
                    }
                }
            }
        });;
    }

    class BtSocketRead implements Runnable {
        BluetoothDevice btDevice;

        BtSocketRead(BluetoothDevice device) {
            this.btDevice = device;
        }

        @Override
        public void run() {
            if (btDevice == null) {
                WsLog.e("Target Bluetooth device is not found.");
                return;
            }
            WsLog.e("Target Bluetooth device is found.");

            try {
                btSocket = btDevice.createRfcommSocketToServiceRecord(sppUuid);
            } catch (IOException ex) {
                WsLog.e("Failed to create RfComm socket: " + ex.toString());
                return;
            }
            WsLog.e("Created a bluetooth socket.");


            try {
                btSocket.connect();
            } catch (IOException ex) {

                WsLog.e("Failed to connect: " + ex.toString());
                return;
            }

            WsLog.e("Connected to the bluetooth socket.");

            String output;
            InputStream inputStream;
            try {
                inputStream = btSocket.getInputStream();
            } catch (IOException e) {
                e.printStackTrace();
                return;
            }

            isRunning = true;
            while (isRunning) {
                byte[] buf = new byte[128];
                try {
                    int len = inputStream.read(buf);
                    if (len == -1) {
                        WsLog.e("output null");
                        break;
                    }
                    byte[] inCode = Arrays.copyOf(buf, len);
//                                WsLog.i("input:" + len + "//\n" + java.util.Arrays.toString(inCode));
//                                WsLog.i("input:" + len + "//\n" + java.util.Arrays.toString("+PTT=R".getBytes()));
                    for (byte[] seecode : SeecodeReleaseList) {
                        if (Arrays.equals(seecode, inCode)) {
                            WsLog.e("+PTT=R");
                            BaseApplication.getApplication().sendBroadcast(new Intent(GlobalVars.IntentKeySeecodeBtnRelease));
                            break;
                        }
                    }
                } catch (IOException ex) {
                    WsLog.e("Failed to write a command: " + ex.toString());
                    return;
                }

            }
            try {
                btSocket.close();
            } catch (IOException ex) {
                WsLog.e("Failed to close the bluetooth socket.");
                return;
            }
            btSocket = null;
            WsLog.e("Closed the bluetooth socket.");
        }
    }

    public void stopSppSocket() {
        isRunning = false;
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
            executorService = null;
        }
        if (btSocket != null && btSocket.isConnected()) {
            try {
                btSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
            btSocket = null;
        }

    }

    public boolean isRunning() {
        return isRunning;
    }
}
