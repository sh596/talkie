package com.windnsoft.smartwalkietalkie.Bluetooth;

public class BluetoothData {


    private int rssi;

    public BluetoothData(int rssi, String name, String id) {
        this.rssi = rssi;
        this.name = name;
        this.id = id;
    }

    private String name;
    private String id;
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }



    public int getRssi() {
        return rssi;
    }

    public void setRssi(int rssi) {
        this.rssi = rssi;
    }
}
