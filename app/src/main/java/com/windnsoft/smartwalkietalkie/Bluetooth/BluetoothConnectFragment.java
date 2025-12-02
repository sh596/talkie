package com.windnsoft.smartwalkietalkie.Bluetooth;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DialogFragment;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.RequiresApi;
import android.bluetooth.BluetoothManager;

import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Handler;
import android.os.ParcelUuid;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@RequiresApi(api = Build.VERSION_CODES.M)
public class BluetoothConnectFragment extends DialogFragment {


    public static final String TAG = "BluetoothConnectFragment";


    public BluetoothConnectFragment( ) {

    }
    private static final String TAG_BLE = "BLE";

    private static final UUID SERVICE_UUID = UUID.fromString("0000ffa0-0000-1000-8000-00805f9b34fb");
    private static final UUID NOTIFY_CHAR_UUID = UUID.fromString("0000ffa8-0000-1000-8000-00805f9b34fb");
    private static final UUID CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    private static final int REQ_PERMS = 1001;

    private BluetoothAdapter adapter;
    private BluetoothLeScanner scanner;

    private BluetoothGatt gatt;
    private List<ScanFilter> scanFilters;
    private BluetoothConnectAdapter connectAdapter;
    private RecyclerView recyclerView;
    private ProgressBar loadingProgress;

    private ArrayList<BluetoothData> list = new ArrayList<>();
    private ArrayList<ScanResult> scanResults = new ArrayList<>();

    private final Handler handler = new Handler();
    private boolean scanning = false;

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            getDialog().getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

    }


    public static BluetoothConnectFragment newInstance() {
        BluetoothConnectFragment fragment = new BluetoothConnectFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
    }


    private void startScan() {
        if (adapter == null || !adapter.isEnabled()) {
            Toast.makeText(getActivity(), "블루투스를 켜주세요.", Toast.LENGTH_SHORT).show();
            return;
        }
        scanner = adapter.getBluetoothLeScanner();
        if (scanner == null) {
            Toast.makeText(getActivity(), "BLE 스캐너를 사용할 수 없습니다.", Toast.LENGTH_SHORT).show();
            return;
        }

        scanFilters = Collections.singletonList(
                new ScanFilter.Builder()
                        .setServiceUuid(new ParcelUuid(SERVICE_UUID))
                        .build()
        );
        ScanSettings settings = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build();

        scanning = true;
        loadingProgress.setVisibility(View.VISIBLE);


        if (ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        scanner.startScan(scanFilters, settings, scanCallback);


        handler.postDelayed(this::stopScan, 10_000);
    }

    @SuppressLint("MissingPermission")
    private void stopScan() {
        if (!scanning || scanner == null) return;
        scanning = false;
        loadingProgress.setVisibility(View.GONE);
        scanner.stopScan(scanCallback);
    }

    private final Set<String> seen = new HashSet<>();
    private final ScanCallback scanCallback = new ScanCallback() {
        @SuppressLint("MissingPermission")
        @Override public void onScanResult(int callbackType, ScanResult result) {
            BluetoothDevice device = result.getDevice();
            WsLog.d("Found: " + device.getName() + " / " + device.getAddress());
            String name = null, addr = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    name = device.getName();
                    addr = device.getAddress();

            } else {
                name = device.getName();
                addr = device.getAddress();
            }
            if (name == null && result.getScanRecord() != null) {
                name = result.getScanRecord().getDeviceName();
            }
            if (addr == null) return; // 주소 없으면 리스트 키로 쓰기 어려움

            if (seen.add(addr)) {
                BluetoothData item = new BluetoothData( result.getRssi(), name, addr);
                list.add(item);
                scanResults.add(result);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> connectAdapter.notifyItemInserted(list.size()-1));
                }
            }
        }
        @Override public void onBatchScanResults(List<ScanResult> results) {}
        @Override public void onScanFailed(int errorCode) {
            WsLog.e("Scan failed: " + errorCode);
        }
    };

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        @Override public void onConnectionStateChange(BluetoothGatt g, int status, int newState) {
            Log.d(TAG_BLE, "onConnectionStateChange: " + status + " / " + newState);
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                dismiss();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    g.requestMtu(185);
                } else {
                    g.discoverServices();
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Toast.makeText(getActivity(), "연결 해제", Toast.LENGTH_SHORT).show();
                closeGatt();
            }
        }

        @SuppressLint("MissingPermission")
        @Override public void onMtuChanged(BluetoothGatt g, int mtu, int status) {
            Log.d(TAG_BLE, "onMtuChanged: " + mtu + " / " + status);
            g.discoverServices();
        }

        @SuppressLint("MissingPermission")
        @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
            BluetoothGattService svc = g.getService(SERVICE_UUID);
            if (svc == null) {
                Log.e(TAG_BLE, "서비스 없음: " + SERVICE_UUID);
                return;
            }
            BluetoothGattCharacteristic ch = svc.getCharacteristic(NOTIFY_CHAR_UUID);
            if (ch == null) {
                Log.e(TAG_BLE, "특성 없음: " + NOTIFY_CHAR_UUID);
                return;
            }
            enableNotify(g, ch);
        }

        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic characteristic) {
            byte[] data = characteristic.getValue();
            Log.d(TAG_BLE, "Notify: " + Arrays.toString(data));

            if (data != null && data.length > 0) {
                byte b = data[0];
                if ((b & 0xFF) == 0x01) {
                    handlePttDown();
                } else if ((b & 0xFF) == 0x00) {
                    handlePttUp();
                }
            }
        }

        @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic characteristic, int status) {}
        @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic characteristic, int status) {}
        @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor descriptor, int status) {}
    };
    @SuppressLint("MissingPermission")
    private void enableNotify(BluetoothGatt g, BluetoothGattCharacteristic ch) {
        boolean okLocal = g.setCharacteristicNotification(ch, true);
        Log.d(TAG_BLE, "setCharacteristicNotification: " + okLocal);

        BluetoothGattDescriptor cccd = ch.getDescriptor(CCCD_UUID);
        if (cccd == null) {
            Log.e(TAG_BLE, "CCCD(0x2902) 없음");
            return;
        }
        // Notification: 0x01,0x00  /  Indication: 0x02,0x00
        cccd.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
        g.writeDescriptor(cccd);
    }

    private void handlePttDown() {
        getActivity().runOnUiThread(() -> Toast.makeText(getActivity(), "PTT DOWN", Toast.LENGTH_SHORT).show());
    }

    private void handlePttUp() {
        getActivity().runOnUiThread(() -> Toast.makeText(getActivity(), "PTT UP", Toast.LENGTH_SHORT).show());
    }

    @SuppressLint("MissingPermission")
    private void connectTo(ScanResult result) {
        if (!hasAllPerms()) {
            requestAllPerms();
            return;
        }
        BluetoothDevice device = result.getDevice();

        // 스캔 멈추고 연결 시도
        stopScan();

        // API 레벨에 따라 TRANSPORT_LE 지정 (Lollipop MR1+ 에서 가능)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            gatt = device.connectGatt(getActivity(), /*autoConnect=*/false, gattCallback, BluetoothDevice.TRANSPORT_LE);
        } else {
            gatt = device.connectGatt(getActivity(), /*autoConnect=*/false, gattCallback);
        }

        WsLog.d("GATT " +
                " to: " + device.getAddress());
    }

    private void closeGatt() {
        if (gatt != null) {
            try {
                if (ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                gatt.close();
            } catch (Exception ignored) {}
            gatt = null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopScan();
        closeGatt();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_ble, container, false);


        view.findViewById(R.id.listsCloseBt).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });
        view.findViewById(R.id.findBleBt).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startScan();
            }
        });
        loadingProgress = view.findViewById(R.id.bleLoadingProgress);
        recyclerView = view.findViewById(R.id.bleListview);
        connectAdapter= new BluetoothConnectAdapter(list,
                new OnPositionClickListener() {
                    @Override
                    public void onClick(int position ) {
                        if(BleClient.getInstance().getGatt() != null){
                            if(position ==0){
                                BleClient.getInstance().stopBle();
                            }else {
                                BleClient.getInstance().startBle(scanResults.get(position+1).getDevice());
                            }
                        }else {
                            BleClient.getInstance().startBle(scanResults.get(position).getDevice());
                        }
                        dismiss();
                    }
                });

        recyclerView.setAdapter(connectAdapter);
        if(BleClient.getInstance().getGatt() != null){
            BluetoothDevice d = BleClient.getInstance().getGatt().getDevice();
            if (ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                list.add(new BluetoothData(0,d.getName(), d.getAddress()));
            }
        }

        BluetoothManager bm = getActivity().getSystemService( BluetoothManager.class);
        adapter = bm.getAdapter();

        if(!hasAllPerms()){
            requestAllPerms();
        } else{
            startScan();
        }
        return view;
    }


    private boolean hasAllPerms() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                    && ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        } else {
            return ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
    }
    private void requestAllPerms() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ActivityCompat.requestPermissions(getActivity(),
                    new String[]{
                            Manifest.permission.BLUETOOTH_SCAN,
                            Manifest.permission.BLUETOOTH_CONNECT,
                            Manifest.permission.ACCESS_FINE_LOCATION
                    }, REQ_PERMS);
        } else {
            ActivityCompat.requestPermissions(getActivity(),
                    new String[]{ Manifest.permission.ACCESS_FINE_LOCATION }, REQ_PERMS);
        }
    }

}