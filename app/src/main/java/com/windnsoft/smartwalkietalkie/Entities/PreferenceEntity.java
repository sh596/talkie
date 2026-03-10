package com.windnsoft.smartwalkietalkie.Entities;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class PreferenceEntity {
    public boolean pttBtnToggle = false;
    public boolean tts = false;
    public boolean showMySpeed = false;
    public boolean beepOnStartTalk = false;
    public boolean beepOnFinishTalk = false;
    public boolean joinedChannel = false;
    public boolean showPhotoAnimation = false;
    public boolean showAddress = false;
    public boolean showFloating = false;
    public boolean useTimeExtension = false;
    public boolean showTrafficTip = false;
    public boolean useVolumeBtnPtt = false;
    public boolean useVoicePtt = false;
    public boolean useMediaVolume = false;
    public boolean useJoinChannelTTS = false;
    public boolean useOnCallStartNoti = false;
    public boolean useOnCallEndNoti = false;
    public String startSound = "기본";
    public String finishSound = "기본";

    //    public int normVolume = 10;
    public int ttsVolume = 10;
    public int beepStartVolume = 10;
    public int beepFinishVolume = 10;
    public int buttonSize = 50;
}
