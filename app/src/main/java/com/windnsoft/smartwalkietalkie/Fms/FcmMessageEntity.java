package com.windnsoft.smartwalkietalkie.Fms;

import java.io.Serializable;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class FcmMessageEntity implements Serializable{

    public String to;
    //	public FcmNotification notification;
    public FcmData data;

    public FcmMessageEntity(){
//		notification = new FcmNotification();
        data = new FcmData();
    }

    public class FcmNotification{
        public String body;
        public String title;
        public String icon;
    }

    public class FcmData{
        public long userid;
        public String username;
        public String channel;
        public int counter;
        public String speed;
        public String pic;

    }

}
