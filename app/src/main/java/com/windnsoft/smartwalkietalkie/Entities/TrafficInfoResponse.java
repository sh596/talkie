package com.windnsoft.smartwalkietalkie.Entities;

import java.io.Serializable;
import java.util.List;

public class TrafficInfoResponse {
    public Header header;
    public Body body;

    public static class Header {
        public int resultCode;
        public String resultMsg;
    }

    public static class Body {
        public int totalCount;
        public List<Item> items;
    }

    public static class Item implements Serializable {
        public String type;
        public String eventType;
        public String eventDetailType;
        public String startDate;
        public String coordX;
        public String coordY;
        public String linkId;
        public String roadName;
        public String roadNo;
        public String roadDrcType;
        public String lanesBlockType;
        public String lanesBlocked;
        public String message;
        public String endDate;
    }
}
