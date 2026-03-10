package com.windnsoft.smartwalkietalkie.service;

public class TalkieContract {
    private TalkieContract() {}

    public static final String EARPHONE_STATE = "talkie.EARPHONE";
    public static final String TALKER_EARPHONE_STATE = "talkie.TALKER_EARPHONE";

    public static final String ACTION_STATE = "talkie.STATE";
    public static final String DIALOG_STATE = "talkie.DIALOG";

    public static final String EXTRA_STATE = "state"; // WAIT/REQUEST/TALKING/HEARING
    public static final String EXTRA_REMAIN = "remain"; // 남은 시간
    public static final String EXTRA_USER_COUNT = "user_count"; // 남은 시간
    public static final String EXTRA_MY_NAME    = "my_name";
    public static final String EXTRA_TALKER_NAME    = "talker";
    public static final String EXTRA_USER_ID    = "user_id";
    public static final String EXTRA_USER_NAME    = "user";
    public static final String EXTRA_USER_LAT    = "lat";
    public static final String EXTRA_USER_LNG    = "lng";
    public static final String EXTRA_TALKER_ADDRESS    = "talker_address";
    public static final String EXTRA_TALKER_SPEED   = "talker_speed";
    public static final String EXTRA_TALKER_PICTURE = "talker_picture";
    public static final String EXTRA_EMERGENCY_BLINK= "emergency";
    public static final String EXTRA_CHANNEL_BUTTON   = "channel_button";
    public static final String EXTRA_CHANNEL_NAME = "channel_name";
    public static final String EXTRA_CHANNEL_USER_INFO = "channel_user_info";
    public static final String EXTRA_INDIVIDUAL_USER_INFO = "individual_user_info";


    public static final String EXTRA_MY_EARPHONE = "my_earphone"; // 내 이어폰 연결 여부(화면 아이콘용)
    public static final String EXTRA_MY_EARPHONE_BT = "my_earphone_bt"; // 내 이어폰 연결 여부(화면 아이콘용)

    public static final String EXTRA_TALKER_EARPHONE = "talker_earphone"; // 상대(토커)의 이어폰 여부
    public static final String EXTRA_TALKER_EARPHONE_BT = "talker_earphone_bt";

    public static final String EXTRA_DIALOG_MESSAGE = "dialog_message";
    public static final String EXTRA_DIALOG_TYPE = "dialog_type";

}
