package com.windnsoft.smartwalkietalkie.Talkie;

import android.app.DialogFragment;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;

import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.R;


public class BluetoothSettingFragment extends DialogFragment implements View.OnClickListener {
    public static final String TAG = "BluetoothSettingFragment";

    OnCompleteListener onCompleteListener;

    public static BluetoothSettingFragment newInstance() {
        BluetoothSettingFragment fragment = new BluetoothSettingFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NORMAL, android.R.style.Theme_Holo);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_bluetooth_setting, container, false);
        view.findViewById(R.id.btSetBt).setOnClickListener(this);
        view.findViewById(R.id.btHomebt).setOnClickListener(this);
        view.findViewById(R.id.btClosebt).setOnClickListener(this);

        return view;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onDetach() {
        super.onDetach();
    }

    public BluetoothSettingFragment setOnCompleteListener(OnCompleteListener onCompleteListener) {
        this.onCompleteListener = onCompleteListener;
        return this;
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.btHomebt:
            case R.id.btClosebt:
                dismiss();
                break;
            case R.id.btSetBt:
                onClickSetButton();
                break;
        }
    }

    void onClickSetButton(){
        RadioGroup radioGroupBluetooths = (RadioGroup) getView().findViewById(R.id.radioGroupBluetooths);

        int radioButtonId = radioGroupBluetooths.getCheckedRadioButtonId();

        switch (radioButtonId){
            case R.id.btSeecodeRb:
//            LocalSettingProperties.getInstance().Write(LocalSettingProperties.KEY_ENV_BLUETOOTH_KEY, LocalSettingProperties.VALUE_BLUETOOTH_SEECODE);
//            if ( app.MyInfo() != null ) {
//                MemberInfo info = app.MyInfo();
//                info.MemberBluetoothKey(LocalSettingProperties.VALUE_BLUETOOTH_SEECODE);
//                app.RequestMyInfoChange(info);
//            }
//            startActivity(new Intent(context, ActivityBluetoothFind.class));
//            destroy();
                break;
            case R.id.btCODAWheelRb:
//            LocalSettingProperties.getInstance().Write(LocalSettingProperties.KEY_ENV_BLUETOOTH_KEY
//                    , LocalSettingProperties.VALUE_BLUETOOTH_CODAWHEEL);
//            if ( app.MyInfo() != null ) {
//                MemberInfo info = app.MyInfo();
//                info.MemberBluetoothKey(LocalSettingProperties.VALUE_BLUETOOTH_CODAWHEEL);
//                app.RequestMyInfoChange(info);
//            }
            case R.id.btRemoteShutterRb:
//            LocalSettingProperties.getInstance().Write(LocalSettingProperties.KEY_ENV_BLUETOOTH_KEY
//                    , LocalSettingProperties.VALUE_BLUETOOTH_REMOTE_SHUTTER);
//            if ( app.MyInfo() != null ) {
//                MemberInfo info = app.MyInfo();
//                info.MemberBluetoothKey(LocalSettingProperties.VALUE_BLUETOOTH_REMOTE_SHUTTER);
//                app.RequestMyInfoChange(info);
//            }
            default:
                Intent settingsIntent = new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS);
                startActivity(settingsIntent);
                break;
        }
    }
}
