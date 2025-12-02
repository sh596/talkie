package com.windnsoft.smartwalkietalkie.Receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.windnsoft.smartwalkietalkie.General.WsLog;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class EarphoneIntentReceiver extends BroadcastReceiver {
    static boolean isConnected;
    OnStatusChangeListener listener;

    public interface OnStatusChangeListener {
        void onChange(boolean connected);
    }

    public void setOnstatusChangeListener(OnStatusChangeListener listener) {
        this.listener = listener;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent.getAction().equals(Intent.ACTION_HEADSET_PLUG)) {
            int state = intent.getIntExtra("state", -1);
            switch (state) {
                case 0:
                    WsLog.i("Headset is unplugged");
                    isConnected = false;
                    break;
                case 1:
                    isConnected = true;
                    WsLog.i("Headset is plugged");
                    break;
                default:
                    WsLog.i("I have no idea what the headset state is");
            }
            if (listener != null)
                listener.onChange(isConnected);
        }
    }

    public boolean isConnected() {
        return isConnected;
    }
}