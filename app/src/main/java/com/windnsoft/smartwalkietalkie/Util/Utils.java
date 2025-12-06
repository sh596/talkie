package com.windnsoft.smartwalkietalkie.Util;

public class Utils {
    public static void delay(int delay){
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}
