package com.windnsoft.smartwalkietalkie.Bluetooth;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;

import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.General.WsLog;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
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
                btAdapter.getProfileConnectionState(1);

                if (device == null) {
                    BluetoothDevice btDevice = null;
                    Set<BluetoothDevice> bondedDevices = btAdapter.getBondedDevices();
                    outerloop:
                    for (BluetoothDevice dev : bondedDevices) {
                        WsLog.i("Paired device: " + dev.getName() + " (" + dev.getAddress() + ")");

                        for (String spp : SppList) {
                            if (dev.getName().startsWith(spp)) {
                                WsLog.i(dev.getUuids().toString());
                                try {
                                    btSocket = dev.createRfcommSocketToServiceRecord(sppUuid);
                                    btSocket.connect();
                                } catch (IOException ex) {
                                    WsLog.e("Failed to create RfComm socket:" + spp + " : " + ex.toString());
                                    continue outerloop;
                                }
                                btDevice = dev;
                                WsLog.i("Connected to the bluetooth socket:" + spp);
                                break outerloop;
                            }
                        }
                    }
                    if (btDevice == null) {
                        WsLog.e("Target Bluetooth device is not found.");
                        return;
                    }

                } else {
                    try {
                        btSocket = device.createRfcommSocketToServiceRecord(sppUuid);
                    } catch (IOException ex) {
                        WsLog.e("Failed to create RfComm socket: " + ex.toString());
                        return;
                    }
                    WsLog.i("Created a bluetooth socket.");

                    try {
                        btSocket.connect();
                    } catch (IOException ex) {

                        WsLog.e("Failed to connect: " + ex.toString());
                        return;
                    }

                    WsLog.i("Connected to the bluetooth socket.");
                }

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
                        WsLog.i("SPP input:" + len + "//\n" + java.util.Arrays.toString(inCode) + " :: " +new String(inCode, "UTF-8"));
                        for (byte[] seecode : SeecodePressList) {
                            if (Arrays.equals(seecode, inCode)) {
//                                WsLog.e(inCode.toString());
                                Intent i = new Intent(GlobalVars.IntentKeySeecodeBtnPress);
                                i.setPackage(BaseApplication.getApplication().getPackageName());
                                BaseApplication.getApplication().sendBroadcast(i);
                                break;
                            }
                        }
                        for (byte[] seecode : SeecodeReleaseList) {
                            if (Arrays.equals(seecode, inCode)) {
//                                WsLog.e(inCode.toString());

                                Intent i = new Intent(GlobalVars.IntentKeySeecodeBtnRelease);
                                i.setPackage(BaseApplication.getApplication().getPackageName());
                                BaseApplication.getApplication().sendBroadcast(i);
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
        });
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
