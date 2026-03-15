package com.windnsoft.smartwalkietalkie.Common;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.Application;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Handler;
import android.os.Message;
import android.util.DisplayMetrics;

import androidx.annotation.NonNull;

import com.naver.maps.map.NaverMapSdk;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.IntroActivity;
import com.windnsoft.smartwalkietalkie.service.ForegroundNotiService;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class BaseApplication extends Application {

    private static Application instance;

    static Activity UiActivity;
    static boolean activityVisible;
    static AlarmManager mgr;

    final public static int MainHandler_Destroy = 404;
    final public static int MainHandler_Restart = 400;
    final public static int MainHandler_Dialog_Restart = 101;
    final public static int MainHandler_Dialog_Dismiss = 102;
    private static Handler MainHandler;

    private static PendingIntent mPendingIntent;

    public static void setMainHandler(Handler handler) {
        MainHandler = handler;
    }
    public class App extends Application {
        @Override
        public void onConfigurationChanged(@NonNull Configuration newConfig) {
            super.onConfigurationChanged(newConfig);
            boolean changed = false;
            if (newConfig.fontScale != 1.0f) { newConfig.fontScale = 1.0f; changed = true; }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                if (newConfig.densityDpi != DisplayMetrics.DENSITY_DEVICE_STABLE) {
                    newConfig.densityDpi = DisplayMetrics.DENSITY_DEVICE_STABLE; changed = true;
                }
            } else {
                if (newConfig.densityDpi != DisplayMetrics.DENSITY_DEFAULT) {
                    newConfig.densityDpi = DisplayMetrics.DENSITY_DEFAULT; changed = true;
                }
            }
            if (changed) getResources().updateConfiguration(newConfig, getResources().getDisplayMetrics());
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();

        NaverMapSdk.getInstance(this).setClient(
                new NaverMapSdk.NcpKeyClient("xj7m4gief6"));
        if (instance == null) instance = this;
        WsLog.init(this);
    }

    public static Application getApplication() {
        return instance;
    }

    public static Activity getUiActivity() {
        return UiActivity;
    }

    public static void setUiActivity(Activity uiActivity) {
        UiActivity = uiActivity;
    }

    public static boolean isActivityVisible() {
        return activityVisible;
    }

    public static void activityResumed() {
        activityVisible = true;
    }

    public static void activityPaused() {
        activityVisible = false;
    }

    public static void restartApp() {
        WsLog.i("restartApp");

        cancelIntent();
        if (MainHandler != null) {
            MainHandler.sendEmptyMessage(MainHandler_Restart);
//            MainHandler.removeCallbacksAndMessages(null);
//            MainHandler = null;
            return;
        } else {
            // IntroActivity부터 다시 시작하도록 수정
            Intent mStartActivity = new Intent(instance, IntroActivity.class);
            int mPendingIntentId = 123456;
            mPendingIntent = PendingIntent.getActivity(instance, mPendingIntentId, mStartActivity, PendingIntent.FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            mgr = (AlarmManager) instance.getSystemService(Context.ALARM_SERVICE);
            mgr.set(AlarmManager.RTC, System.currentTimeMillis() + 500, mPendingIntent);
            if (UiActivity != null) {
//                UiActivity.moveTaskToBack(true);
                UiActivity.finish();
            }
            android.os.Process.killProcess(android.os.Process.myPid());
//            System.exit(0);
        }
//        UiActivity = null;
    }

    public static void destroy() {
//        System.exit(0);
//        if (UiActivity != null)
//            UiActivity.finish();

        if (instance != null) {
            Intent stopIntent = new Intent(instance, ForegroundNotiService.class);
            instance.stopService(stopIntent);  // 서비스 종료
        }


        if (MainHandler != null) {
            cancelIntent();
            MainHandler.sendEmptyMessage(MainHandler_Destroy);
//            MainHandler.removeCallbacksAndMessages(null);
//            MainHandler = null;
            return;

        } else {
            if (UiActivity != null) {
//                UiActivity.moveTaskToBack(true);
                UiActivity.finish();
            }
            android.os.Process.killProcess(android.os.Process.myPid());
        }
//        UiActivity = null;
    }

    public static void showRestartDialog(String text) {
        if (MainHandler != null) {
            Message msg = Message.obtain();
            msg.what = MainHandler_Dialog_Restart;
            msg.obj = text;
            MainHandler.sendMessage(msg);
        }
    }

    public static void hideRestartDialog() {
        if (MainHandler != null) {
            MainHandler.sendEmptyMessage(MainHandler_Dialog_Dismiss);
        }
    }

    static public void cancelIntent() {
        if (mgr != null && mPendingIntent != null)
            mgr.cancel(mPendingIntent);
    }


}
