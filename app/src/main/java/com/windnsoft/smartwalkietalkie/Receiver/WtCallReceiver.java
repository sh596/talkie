package com.windnsoft.smartwalkietalkie.Receiver;

import android.content.Context;
import android.os.Handler;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyManager;

import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.General.PhonecallReceiver;
import com.windnsoft.smartwalkietalkie.General.WsLog;

import java.util.Date;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class WtCallReceiver extends PhonecallReceiver {
//    public interface OnCallEventListener {
//        void onCallStarted();
//
//        void onCallEnded();
//    }

    private static Handler callEventHandler;
    private static WtCallReceiver instance;
    final public static int CallEvent_CallStarted = 1;
    final public static int CallEvent_CallEnded = 2;

    public static WtCallReceiver getInstance() {
        if (instance == null) instance = new WtCallReceiver();
        return instance;
    }

    public static boolean isOnCall = false;

    public static boolean isOnCall() {
        TelephonyManager manager = (TelephonyManager) BaseApplication.getApplication().getSystemService(Context.TELEPHONY_SERVICE);
        WsLog.v("0=idle:" + manager.getCallState());
        return manager.getCallState() != TelephonyManager.CALL_STATE_IDLE;
    }

    public static void setIsOnCall(boolean isOnCall) {
        WtCallReceiver.isOnCall = isOnCall;
    }

    public static void setCallEventHandler(Handler handler) {
        callEventHandler = handler;
    }

    @Override
    protected void onIncomingCallStarted(Context ctx, String number, Date start) {
        isOnCall = true;
        if (callEventHandler != null) callEventHandler.sendEmptyMessage(CallEvent_CallStarted);
        WsLog.i("onIncomingCallStarted");
    }

    @Override
    protected void onOutgoingCallStarted(Context ctx, String number, Date start) {
        isOnCall = true;
        if (callEventHandler != null) callEventHandler.sendEmptyMessage(CallEvent_CallStarted);
        WsLog.i("onOutgoingCallStarted");
    }

    @Override
    protected void onIncomingCallEnded(Context ctx, String number, Date start, Date end) {
        isOnCall = false;
        if (callEventHandler != null) callEventHandler.sendEmptyMessage(CallEvent_CallEnded);
        WsLog.i("onIncomingCallEnded");
    }

    @Override
    protected void onOutgoingCallEnded(Context ctx, String number, Date start, Date end) {
        isOnCall = false;
        if (callEventHandler != null) callEventHandler.sendEmptyMessage(CallEvent_CallEnded);
        WsLog.i("onOutgoingCallEnded");
    }

    @Override
    protected void onMissedCall(Context ctx, String number, Date start) {
        isOnCall = false;
        if (callEventHandler != null) callEventHandler.sendEmptyMessage(CallEvent_CallEnded);
        WsLog.i("onOutgoingCallEnded");
    }

    public int getCallState() {
        return ((TelephonyManager) BaseApplication.getApplication().getSystemService(Context.TELEPHONY_SERVICE)).getCallState();
    }

    private static PhoneStateListener phoneStateListener;
    public static void initPhoneCallListener(Context context) {
        if(phoneStateListener == null){
            phoneStateListener = new PhoneStateListener() {
                @Override
                public void onCallStateChanged(int state, String incomingNumber) {
                    switch (state) {
                        case TelephonyManager.CALL_STATE_IDLE:
                            isOnCall = false;
                            if (callEventHandler != null) callEventHandler.sendEmptyMessage(CallEvent_CallEnded);
                            WsLog.i("CALL_STATE_IDLE");
                            break;

                        case TelephonyManager.CALL_STATE_OFFHOOK:
                            WsLog.i("CALL_STATE_OFFHOOK");
                        case TelephonyManager.CALL_STATE_RINGING:
                            isOnCall = true;
                            if (callEventHandler != null) callEventHandler.sendEmptyMessage(CallEvent_CallStarted);
                            WsLog.i("CALL_STATE_RINGING");
                            break;
                    }
                    super.onCallStateChanged(state, incomingNumber);
                }

            };
        }
        TelephonyManager manager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        manager.listen(phoneStateListener, PhoneStateListener.LISTEN_CALL_STATE);
    }
}
