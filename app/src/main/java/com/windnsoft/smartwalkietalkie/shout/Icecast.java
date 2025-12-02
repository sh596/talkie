package com.windnsoft.smartwalkietalkie.shout;

import android.util.Base64;

import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.mp3agic.ID3v1;
import com.windnsoft.smartwalkietalkie.mp3agic.ID3v2;
import com.windnsoft.smartwalkietalkie.mp3agic.Mp3File;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */

public class Icecast extends SourceClient {

    public boolean connect(String host, int port, String mount, String user, String password) {
        this.host = host;
        this.port = port;
        this.path = mount;
        this.username = user;
        this.password = password;

        WsLog.w("icecast::"+host+"/"+port+"/"+mount+"?"+user+"?"+password);
        try {
            this.sock = new Socket();
            this.sock.connect(new InetSocketAddress(this.host, this.port), 5000);
            this.sock.setSendBufferSize(65536);
            this.out = this.sock.getOutputStream();
            PrintWriter writer = new PrintWriter(this.out);
            String auth = Base64.encodeToString((this.username + ":" + this.password).getBytes(), 2);
            writer.println("SOURCE " + this.path + " HTTP/1.0");
            writer.println("Authorization: Basic " + auth);
            Iterator iterator = this.headers.entrySet().iterator();
            if (iterator != null) {
                while (iterator.hasNext()) {
                    Map.Entry entry = (Map.Entry) iterator.next();
                    writer.println(entry.getKey() + ": " + entry.getValue());
                }
            }
            writer.println("");
            writer.flush();
            String res = new BufferedReader(new InputStreamReader(this.sock.getInputStream())).readLine();
            WsLog.e(res);
            if ((res.contains("HTTP")) && (res.contains("OK"))) {
                this.connected = true;
                if (this.listener != null) {
                    this.listener.onConnected();
                }
                return true;
            } else {
                if (this.listener != null) {
                    this.listener.onError("Authentification error, please check username/password");
                }
                if (this.sock != null) {
                    this.sock.close();
                }
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            try {
                if (this.sock != null) {
                    this.sock.close();
                }
            } catch (IOException e1) {
                e1.printStackTrace();
            }
            if (this.listener != null) {
                this.listener.onError("Connection error, please check hostname/port");
            }
            return false;
        }
    }

    public void updateMetaData(final String file, final String songTitle, final String songArtist) {
        if (!this.connected) {
            return;
        }
//        final DefaultHttpClient localDefaultHttpClient = new DefaultHttpClient();
//        final HttpParams httpParams = localDefaultHttpClient.getParams();
//        HttpConnectionParams.setConnectionTimeout(httpParams, 60000);
//        HttpConnectionParams.setSoTimeout(httpParams, 60000);

        new Thread() {
            public void run() {
                try {
                    List params = new ArrayList();
//                    params.add(new BasicNameValuePair("mode", "updinfo"));
//                    params.add(new BasicNameValuePair("charset", "UTF-8"));
//                    params.add(new BasicNameValuePair("mount", path));
                    String artist = songArtist;
                    String title = songTitle;
                    Mp3File localMp3File;
                    if (title == null) {
                        localMp3File = new Mp3File(file);
                        if (localMp3File.hasId3v1Tag()) {
                            ID3v1 id3v1 = localMp3File.getId3v1Tag();
                            title = id3v1.getTitle();
                            artist = id3v1.getArtist();
                        } else if (localMp3File.hasId3v2Tag()) {
                            ID3v2 id3v2 = localMp3File.getId3v2Tag();
                            title = id3v2.getTitle();
                            artist = id3v2.getArtist();
                        }
                    }
                    String songinfo = Icecast.this.metadataTemplate.replace("_song_", title).replace("_artist_", artist);
//                    params.add(new BasicNameValuePair("song", songinfo));
                    try {
//                        URI uri = URIUtils.createURI("http", Icecast.this.host, Icecast.this.port, "/admin/metadata", URLEncodedUtils.format(params, "UTF-8"), null);
//                        String auth = Base64.encodeToString((Icecast.this.username + ":" + Icecast.this.password).getBytes(), 2);
//                        HttpUriRequest httpGet = new HttpGet(uri);
//                        httpGet.setHeader("Authorization", "Basic " + auth);
//                        httpGet.setHeader("User-Agent", "Windnsoft/1.0");
//                        localDefaultHttpClient.execute(httpGet);
                        return;
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                } catch (Exception e2) {
                    e2.printStackTrace();
                }
            }
        }.start();
    }
}
