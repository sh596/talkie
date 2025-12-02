package com.windnsoft.smartwalkietalkie.SocketControl;

import java.net.Socket;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public interface OnOpeaterListener {
    void onOperaterCame(String msg);
    void onChannelClosed();
    void onSocketError(Socket socket);
}
