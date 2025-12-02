package com.windnsoft.smartwalkietalkie.shout;

public class Config {

    String host;
    String mount;
    String username;
    String password;
    int port;
    int sampleRate;
    int bitrate;
    int channels = 1;

    public Config host(String host) {
        this.host = host;
        return this;
    }

    public Config port(int port) {
        this.port = port;
        return this;
    }

    public Config mount(String mount) {
        this.mount = mount;
        return this;
    }

    public Config username(String username) {
        this.username = username;
        return this;
    }

    public Config password(String password) {
        this.password = password;
        return this;
    }

    public Config sampleRate(int sampleRate) {
        this.sampleRate = sampleRate;
        return this;
    }

    public Config bitrate(int bitrate) {
        this.bitrate = bitrate;
        return this;
    }

    public Config channels(int channels){
        this.channels = channels;
        return this;
    }
}
