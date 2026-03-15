package com.windnsoft.smartwalkietalkie.Talkie;

import android.view.KeyEvent;
import com.windnsoft.smartwalkietalkie.Channels.ChannelsEntity;

public interface MainScreenController {
    void requestUserList();
    boolean dispatchKeyEvent(KeyEvent event);
    void stopThreads();
    void joinChannel(ChannelsEntity channel);
}
