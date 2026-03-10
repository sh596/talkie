package com.windnsoft.smartwalkietalkie.Talkie;

public class TrafficTipData {
    private String region;
    private String number;
    private String radio;

    public TrafficTipData(String region, String number, String radio) {
        this.region = region;
        this.number = number;
        this.radio = radio;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public String getRadio() {
        return radio;
    }

    public void setRadio(String radio) {
        this.radio = radio;
    }
}
