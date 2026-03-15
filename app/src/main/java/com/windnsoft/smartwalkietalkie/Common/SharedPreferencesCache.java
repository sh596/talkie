package com.windnsoft.smartwalkietalkie.Common;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import androidx.annotation.NonNull;

import android.telephony.TelephonyManager;

import com.windnsoft.smartwalkietalkie.Channels.ChannelsEntity;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;

import java.io.UnsupportedEncodingException;
import java.util.UUID;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class SharedPreferencesCache {

    private final static String KeyUserInfo = "UserInfo";
    private final static String KeyUserName = "UserName";
    private final static String KeyDeviceUUID = "DeviceUUID";
    private final static String KeyUserIndex = "UserIndex";
    private final static String KeyUserNickname = "UserNickname";
    private final static String KeyUserPhone = "UserPhone";
    private final static String KeyUserPassword = "UserPassword";
    public final static String KeyUserAgreement = "UserAgreement";
    private final static String KeyUserPicture = "UserPicture";
    private final static String KeyIfKey = "IfKey";
    private final static String KeyUserNoChannel = "NoChannel";
    public final static String KeyPolicyAgreement = "PolicyAgreement";

    private final static String KeyEnvironments = "Environments";
    private final static String KeyChannelInfo = "ChannelInfo";
    private final static String KeyLastChannelId = "LastChannelId";
    private final static String KeyLastChannelNumber = "LastChannelNumber";
    private final static String KeyLastChannelTitle = "LastChannelTitle";
    private final static String KeyLastChannelPass = "LastChannelPass";
    private final static String KeyLastChannelDuration = "LastChannelDuration";
    private final static String KeyChannelNickname = "ChannelNickname";

    private final static String KeyPreference = "Preference";
    public final static String KeyAutoLogin = "AutoLogin";
    public final static String KeyFloating = "Floating";
    public final static String KeyTimeExtension = "TimeExtension";
    public final static String KeyTrafficTip = "TrafficTip";
    public final static String KeyFloatingButtonSize = "FloatingButtonSize";

    public final static String KeyStartSound = "StartSound";
    public final static String KeyFinishSound = "FinishSound";
    public final static String KeyLastUsedScreen = "LastUsedScreen";


    private final static String KeyTTS = "TTS";
    private final static String KeyPTTBtnToggle = "PTTBtnToggle";
    private final static String KeyUseVolumeBtnPTT = "UseVolumeButtonPTT";
    private final static String KeyUseVoicePTT = "UseVoicePTT";
    private final static String KeyUseMediaVolume = "UseMediaVolume";
    private final static String KeyUseJoinChannelTTS = "UseJoinChannelTTS";
    private final static String KeyUseOnCallStartNoti = "UseOnCallStartNoti";
    private final static String KeyUseOnCallEndNoti = "UseOnCallEndNoti";
    private final static String KeyShowMySpeed = "MySpeed";
    private final static String KeyBeepOnStartTalk = "BeepOnStartTalk";
    private final static String KeyBeepOnFinishTalk = "BeepOnFinishTalk";

    private final static String KeyJoinedChannel = "JoinedChannel";
    private final static String KeyShowPhotoAnimation = "ShowPhotoAnimation";
    private final static String KeyShowLocation = "ShowLocation";
    final static public String KeyTTSVolume = "TTSVolume";
    final static public String KeyBeepStartVolume = "BeepStartVolume";
    final static public String KeyBeepFinishVolume = "BeepFinishVolume";

    final static public String KeyMediaVolume = "MediaVolume";
    final static public String KeyNormVolume = "NormVolume";

    public final static String ValueTrue = "true";
    public final static String ValueFalse = "false";

    public final static int MaxVolume = 4000;
    public final static int MinVolume = -5000;
    public final static int MaxTTSVolume = 10;
    public final static int MaxBeepVolume = 10;

    private static UserEntity user = null;
    private static PreferenceEntity preference = null;
    private static ChannelsEntity lastChannel = null;

    private static VolumeClass MediaVolume;

    public static long getUserIndex() {
        Context context = BaseApplication.getApplication().getApplicationContext();

        SharedPreferences prefs = context.getSharedPreferences(KeyUserInfo, Context.MODE_PRIVATE);
        return prefs.getLong(KeyUserIndex, 0);
    }

    public static String getDeviceUUID() {
        Context context = BaseApplication.getApplication().getApplicationContext();

        UUID uuid = null;
        final String androidId = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
        try {
            if (!"9774d56d682e549c".equals(androidId)) {
                uuid = UUID.nameUUIDFromBytes(androidId.getBytes("utf8"));
            } else {
                final String deviceId = ((TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE)).getDeviceId();
                uuid = deviceId != null ? UUID.nameUUIDFromBytes(deviceId.getBytes("utf8")) : UUID.randomUUID();
            }
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
        return uuid.toString();
    }

    public static String getRealPhoneNumber() {
        Context context = BaseApplication.getApplication().getApplicationContext();
        TelephonyManager telManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        String phoneNum;
        try {
            phoneNum = telManager.getLine1Number();
        } catch (NullPointerException ex) {
            return null;
        }

//        if (phoneNum.equals("")) {
//            phoneNum = telManager.getSubscriberId();
//        }

        if (phoneNum != null && phoneNum.startsWith("+82")) {
            phoneNum = phoneNum.replace("+82", "0");
        }
        return phoneNum;
    }

    public static UserEntity getCurrentUser() {
        user = new UserEntity();
        user.user_device = getDeviceUUID();

        Context context = BaseApplication.getApplication().getApplicationContext();

        SharedPreferences prefs = context.getSharedPreferences(KeyUserInfo, Context.MODE_PRIVATE);
        user.id = prefs.getLong(KeyUserIndex, 0);
        String phoneNum = prefs.getString(KeyUserPhone, null);
        if (phoneNum == null || phoneNum.equals("")) phoneNum = getRealPhoneNumber();
        user.user_phone_number = phoneNum;
        user.user_device = prefs.getString(KeyDeviceUUID, null);
        if (user.user_device == null || user.user_device.equals(""))
            user.user_device = getDeviceUUID();
        user.user_nickname = prefs.getString(KeyUserNickname, null);
        user.user_pw = prefs.getString(KeyUserPassword, null);
        user.ifkey = prefs.getString(KeyIfKey, null);
        user.user_name = prefs.getString(KeyUserName, null);
        user.user_picture = prefs.getString(KeyUserPicture, null);
        user.nochannel = prefs.getBoolean(KeyUserNoChannel, false);

        return user;
    }

    public static void setCurrentUser(UserEntity user) {
        WsLog.e("setCurrentUser nochannel:" + user.nochannel);
        SharedPreferencesCache.user = user;
        Context context = BaseApplication.getApplication().getApplicationContext();

        SharedPreferences prefs = context.getSharedPreferences(KeyUserInfo, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        if (user.id > 0)
            editor.putLong(KeyUserIndex, user.id);
        if (user.user_phone_number != null && !user.user_phone_number.equals(""))
            editor.putString(KeyUserPhone, user.user_phone_number);
        if (user.user_device != null && !user.user_device.equals(""))
            editor.putString(KeyDeviceUUID, user.user_device);
        if (user.user_nickname != null && !user.user_nickname.equals(""))
            editor.putString(KeyUserNickname, user.user_nickname);
        if (user.user_pw != null && !user.user_pw.equals(""))
            editor.putString(KeyUserPassword, user.user_pw);
        if (user.user_name != null && !user.user_name.equals(""))
            editor.putString(KeyUserName, user.user_name);
        if (user.user_picture != null && !user.user_picture.equals(""))
            editor.putString(KeyUserPicture, user.user_picture);
        if (user.ifkey != null && !user.ifkey.equals(""))
            editor.putString(KeyIfKey, user.ifkey);
        if (user.nochannel != null)
            editor.putBoolean(KeyUserNoChannel, user.nochannel);
        editor.apply();
    }

    public static void setData(String key, String value) {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyEnvironments, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(key, value);
        editor.apply();
    }

    public static String getStringData(String key) {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyEnvironments, Context.MODE_PRIVATE);
        return prefs.getString(key, null);
    }

    public static void setData(String key, int value) {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyEnvironments, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(key, value);
        editor.apply();
    }

    public static int getIntData(String key) {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyEnvironments, Context.MODE_PRIVATE);
        return prefs.getInt(key, -1);
    }

    public static void setPreference(PreferenceEntity preference) {

        Context context = BaseApplication.getApplication().getApplicationContext();

        SharedPreferences prefs = context.getSharedPreferences(KeyPreference, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KeyBeepOnStartTalk, preference.beepOnStartTalk);
        editor.putBoolean(KeyBeepOnFinishTalk, preference.beepOnFinishTalk);

        editor.putBoolean(KeyPTTBtnToggle, preference.pttBtnToggle);
        editor.putBoolean(KeyUseVolumeBtnPTT, preference.useVolumeBtnPtt);
        editor.putBoolean(KeyUseVoicePTT, preference.useVoicePtt);

        editor.putBoolean(KeyUseMediaVolume, preference.useMediaVolume);
        editor.putBoolean(KeyUseJoinChannelTTS, preference.useJoinChannelTTS);

        editor.putBoolean(KeyUseOnCallStartNoti, preference.useOnCallStartNoti);
        editor.putBoolean(KeyUseOnCallEndNoti, preference.useOnCallEndNoti);

        editor.putBoolean(KeyTTS, preference.tts);
        editor.putBoolean(KeyShowMySpeed, preference.showMySpeed);
        editor.putBoolean(KeyJoinedChannel, preference.joinedChannel);
        editor.putBoolean(KeyShowPhotoAnimation, preference.showPhotoAnimation);
        editor.putBoolean(KeyShowLocation, preference.showAddress);
        editor.putBoolean(KeyFloating, preference.showFloating);
        editor.putBoolean(KeyTimeExtension, preference.useTimeExtension);
        editor.putBoolean(KeyTrafficTip, preference.showTrafficTip);

//        editor.putInt(KeyNormVolume, preference.normVolume);
        editor.putInt(KeyTTSVolume, preference.ttsVolume);
        editor.putInt(KeyBeepStartVolume, preference.beepStartVolume);
        editor.putInt(KeyBeepFinishVolume, preference.beepFinishVolume);
        editor.putInt(KeyFloatingButtonSize, preference.buttonSize);

        editor.putString(KeyStartSound, preference.startSound);
        editor.putString(KeyFinishSound, preference.finishSound);

        editor.apply();
    }

    public static PreferenceEntity getPreference() {
        if (preference == null) {
            preference = new PreferenceEntity();

            Context context = BaseApplication.getApplication().getApplicationContext();

            SharedPreferences prefs = context.getSharedPreferences(KeyPreference, Context.MODE_PRIVATE);
            preference.beepOnStartTalk = prefs.getBoolean(KeyBeepOnStartTalk, true);
            preference.beepOnFinishTalk = prefs.getBoolean(KeyBeepOnFinishTalk, true);

            preference.showMySpeed = prefs.getBoolean(KeyShowMySpeed, false);
            preference.pttBtnToggle = prefs.getBoolean(KeyPTTBtnToggle, false);
            preference.useVolumeBtnPtt = prefs.getBoolean(KeyUseVolumeBtnPTT, false);
            preference.useVoicePtt = prefs.getBoolean(KeyUseVoicePTT, false);
            preference.useMediaVolume = prefs.getBoolean(KeyUseMediaVolume, false);
            preference.useJoinChannelTTS = prefs.getBoolean(KeyUseJoinChannelTTS, false);
            preference.useOnCallStartNoti = prefs.getBoolean(KeyUseOnCallStartNoti, false);
            preference.useOnCallEndNoti = prefs.getBoolean(KeyUseOnCallEndNoti, false);

            preference.tts = prefs.getBoolean(KeyTTS, true);
            preference.joinedChannel = prefs.getBoolean(KeyJoinedChannel, false);
            preference.showAddress = prefs.getBoolean(KeyShowLocation, false);
            preference.showFloating = prefs.getBoolean(KeyFloating, false);
            preference.useTimeExtension = prefs.getBoolean(KeyTimeExtension, false);
            preference.showTrafficTip = prefs.getBoolean(KeyTrafficTip, false);
            preference.buttonSize = prefs.getInt(KeyFloatingButtonSize, 50);
            preference.showPhotoAnimation = prefs.getBoolean(KeyShowPhotoAnimation, false);


//            preference.normVolume = prefs.getInt(KeyNormVolume, 2000);
            preference.ttsVolume = prefs.getInt(KeyTTSVolume, 7); //max 10
            preference.beepStartVolume = prefs.getInt(KeyBeepStartVolume, 7); //max 10
            preference.beepFinishVolume = prefs.getInt(KeyBeepFinishVolume, 7); //max 10

            preference.startSound = prefs.getString(KeyStartSound, "기본");
            preference.finishSound = prefs.getString(KeyFinishSound, "기본");
        }

        return preference;
    }

    public static void setLastChannel(ChannelsEntity channel) {
        lastChannel = channel;
        Context context = BaseApplication.getApplication().getApplicationContext();

        SharedPreferences prefs = context.getSharedPreferences(KeyChannelInfo, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putLong(KeyLastChannelId, channel.id);
        editor.putLong(KeyLastChannelNumber, channel.channel_number);
        editor.putString(KeyLastChannelTitle, channel.channel_title);
        editor.putString(KeyLastChannelPass, channel.channel_pw);
        editor.putLong(KeyLastChannelDuration, channel.channel_duration);

        editor.apply();
    }

    public static ChannelsEntity getLastChannel() {
        if (lastChannel == null) {
            Context context = BaseApplication.getApplication().getApplicationContext();
            SharedPreferences prefs = context.getSharedPreferences(KeyChannelInfo, Context.MODE_PRIVATE);
            ChannelsEntity channel = new ChannelsEntity();
            channel.id = prefs.getLong(KeyLastChannelId, -1);
            if (channel.id <= 0) return null;
            channel.channel_number = prefs.getLong(KeyLastChannelNumber, -1);
            channel.channel_title = prefs.getString(KeyLastChannelTitle, "");
            channel.channel_pw = prefs.getString(KeyLastChannelPass, "");
            channel.channel_duration = prefs.getLong(KeyLastChannelDuration, 0);
            lastChannel = channel;
        }
        return lastChannel;
    }

    public static void putChannelPassword(long cid, String password) {
        Context context = BaseApplication.getApplication().getApplicationContext();

        SharedPreferences prefs = context.getSharedPreferences(KeyChannelInfo, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("cpw_" + cid, password);

        editor.apply();
    }

    public static @NonNull
    String getChannelPassword(long cid) {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyChannelInfo, Context.MODE_PRIVATE);
        return prefs.getString("cpw_" + cid, "");

    }

    public static void setChannelNickname(String cid, String nickname) {
        Context context = BaseApplication.getApplication().getApplicationContext();

        SharedPreferences prefs = context.getSharedPreferences(KeyChannelNickname, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("cn_" + cid, nickname);

        editor.apply();
    }

    public static @NonNull
    String getChannelNickname(String cid) {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyChannelNickname, Context.MODE_PRIVATE);
        return prefs.getString("cn_" + cid, "");
    }

    public static void setPolicyAgreement(boolean agreement) {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyEnvironments, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KeyPolicyAgreement, agreement);
        editor.apply();
    }

    public static boolean getPolicyAgreement() {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyEnvironments, Context.MODE_PRIVATE);
        return prefs.getBoolean(KeyPolicyAgreement, false);
    }

    public static void setMediaVolume(int volume) {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyEnvironments, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(KeyMediaVolume, volume);
        editor.apply();
    }

    public static int getMediaVolume() {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyEnvironments, Context.MODE_PRIVATE);
        return prefs.getInt(KeyMediaVolume, -1);
    }

    public static void setLastUsedScreen(String screenName) {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyEnvironments, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KeyLastUsedScreen, screenName);
        editor.apply();
    }

    public static String getLastUsedScreen() {
        Context context = BaseApplication.getApplication().getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(KeyEnvironments, Context.MODE_PRIVATE);
        return prefs.getString(KeyLastUsedScreen, "Main");
    }

}
