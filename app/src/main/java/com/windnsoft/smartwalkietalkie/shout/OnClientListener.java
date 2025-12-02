package com.windnsoft.smartwalkietalkie.shout;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public abstract interface OnClientListener {
    public abstract void onConnected();

    public abstract void onDisconnected(boolean hasError);

    public abstract void onError(String paramString);
}
