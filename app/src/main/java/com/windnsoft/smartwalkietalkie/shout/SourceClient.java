package com.windnsoft.smartwalkietalkie.shout;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.util.HashMap;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */


public abstract class SourceClient {
    protected boolean connected = false;
    public HashMap<String, String> headers = new HashMap();
    protected String host;
    protected OnClientListener listener = null;
    protected volatile String metadataTemplate = "_song_ _artist";
    protected OutputStream out = null;
    protected String password;
    protected String path;
    protected int port;
    protected Socket sock = null;
    protected final String userAgent = "Windnsoft/1.0";
    protected String username;

    public SourceClient() {
        this.headers.put("User-Agent", userAgent);
        this.headers.put("Content-Type", "audio/mpeg");
        this.headers.put("icy-notice1", "Windnsoft/1.0");
//        this.headers.put("ice-bitrate", BaseApplication.getApplication().getResources().getInteger(R.integer.encode_bitrate)+"");
    }

    public abstract boolean connect(String host, int port, String mount, String user, String password);

    public void disconnect(boolean error) {
        if (this.out != null) {
            try {
                this.out.flush();
                this.out.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (this.sock == null) {
            try {
                this.sock.close();
                this.sock = null;
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        this.connected = false;
        if (this.listener != null) {
            this.listener.onDisconnected(error);
        }
        return;
    }

    public final String getMetadataTemplate() {
        return this.metadataTemplate;
    }

    public boolean isConnected() {
        return (this.sock != null) && (this.sock.isConnected()) && (this.connected);
    }

    public final void setMetadataTemplate(String paramString) {
        if (paramString == null) {
            this.metadataTemplate = "";
            return;
        }
        this.metadataTemplate = paramString;
    }

    public final void setOnClientListener(OnClientListener onClientListener) {
        this.listener = onClientListener;
    }

    public abstract void updateMetaData(String paramString1, String paramString2, String paramString3);

    public void write(byte[] data, int length) {
        if ((!this.connected) || (length <= 0)) {
            return;
        }
        try {
            this.out.write(data, 0, length);
            return;
        } catch (IOException e) {
            e.printStackTrace();
            disconnect(true);
        }
    }
}
