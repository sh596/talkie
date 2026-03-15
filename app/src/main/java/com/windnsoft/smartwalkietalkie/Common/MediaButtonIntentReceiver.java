package com.windnsoft.smartwalkietalkie.Common;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.view.KeyEvent;

import com.windnsoft.smartwalkietalkie.General.WsLog;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class MediaButtonIntentReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        WsLog.w("receive");

        KeyEvent key = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
//        if ( Intent.ACTION_MEDIA_BUTTON.equals(intent.getAction())) {
//            key = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);


        try {
            WsLog.w("media::" + intent.getAction() + "//" + key.getAction() + "//" + key.getKeyCode() + ":");
            if (key.getAction() == KeyEvent.ACTION_UP) {
                switch (key.getKeyCode()) {
                    case KeyEvent.KEYCODE_CALL:
                    case KeyEvent.KEYCODE_HEADSETHOOK:
                    case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                    case KeyEvent.KEYCODE_MEDIA_PLAY:
                    case KeyEvent.KEYCODE_MEDIA_PAUSE:
                    case KeyEvent.KEYCODE_MEDIA_STOP:
                        context.sendBroadcast(new Intent(GlobalVars.IntentKeyMediaButton));
                        break;
                }
            } else if (key.getAction() == KeyEvent.ACTION_DOWN) {
                 switch (key.getKeyCode()) {
                    case KeyEvent.KEYCODE_CALL:
                    case KeyEvent.KEYCODE_HEADSETHOOK:
                    case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                     case KeyEvent.KEYCODE_MEDIA_PAUSE:
                    case KeyEvent.KEYCODE_MEDIA_PLAY:
                    case KeyEvent.KEYCODE_MEDIA_STOP:
                        context.sendBroadcast(new Intent(GlobalVars.IntentKeyMediaButtonDown));

                        // You can also broadcast DOWN action if your TalkieService needs to distinguish
                        // Context.sendBroadcast(new Intent(GlobalVars.IntentKeyMediaButtonDown));
                        break;
                 }
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
        }
//        }
    }
}
