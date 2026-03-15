package com.windnsoft.smartwalkietalkie.Common;

import android.database.Cursor;
import android.net.Uri;

import androidx.annotation.NonNull;

import com.windnsoft.smartwalkietalkie.General.WsLog;

import java.util.ArrayList;


/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class GlobalVars {
    public final static int TrueOn = 1;
    public final static int FalseOff = 0;

    public final static String Protocol = "http";
    public final static String Domain = "kghparnter.com";

    public final static int SocketChatPort = 9056;
    public final static int SocketRecievePort = 9076;
    public final static int SocketTalkPort = 9061;

    public final static String defaultSound = "기본";
    final static String PathRoot = "SmartelWebapp";
    public final static String PathUserLoginUrl = PathRoot+"/servlet/users/login";
    public final static String PathUserJoinUrl = PathRoot+"/servlet/users/join";
    public final static String PathUsersInChannelUrl = PathRoot+"/servlet/users/UserListInChannel";
    public final static String PathUpdateNickname = PathRoot+"/servlet/users/UpdateNickname";
    public final static String PathUploadUserPicture = PathRoot+"/servlet/users/UploadPicture";
    public final static String PathUserPicturePath = "userpicture";

    public final static String PathChannelList = PathRoot+"/servlet/channels/list";
    public final static String PathUpdateFmsToken = PathRoot+"/servlet/users/updatefmstoken";
    public final static String PathChannelJoin = PathRoot+"/servlet/channels/joinchannel";
    public final static String PathSendfcmPublish = PathRoot+"/servlet/sendfcmpublish";
    public final static String PathChannelCreation = PathRoot+"/servlet/channels/createchannel";
    public final static String PathChannelOut = PathRoot+"/servlet/channels/logout";

    public final static int EncodeBitrate = 64000; //mp3 encoder
    public final static float EncodeQuiality = -.1f; //mp3 encoder
    public final static int EncodeSamplerate = 16000; //mp3 encoder
    public final static float EncodeBuffersizeMultiplier = 1.f;

    public static int PublishLimitTime = 60;
    public static ArrayList<Long> alreadyLeaveUserList = new ArrayList<>();

    public final static String IntentKeyMediaButton = "windnsoft.smartwalkietalkie.mediabutton";
    public final static String IntentKeyMediaButtonDown = "windnsoft.smartwalkietalkie.mediabuttondown";

    public final static String IntentKeySeecodeBtnRelease = "windnsoft.smartwalkietalkie.seecoderelease";
    public final static String IntentKeySeecodeBtnPress = "windnsoft.smartwalkietalkie.seecodepress";


    @NonNull public static String ChannelId = "";
    public static String ChannelTitle = "";
    public static int ChannelUserCount = 0;

    public static boolean SCOConnected = false;


    public static String ChannelUnique() {
        return "" + ChannelId;
    }

    public static String GetUserPictureFullPath(String filename) {
        String url = Protocol + "://" + Domain + "/" + PathUserPicturePath + "/" + filename;
        return url;
    }

    public static final int GcmChannelPublished = 101;

    public final static String TBusPackageName = "com.windnsoft.tbus";
    public final static String ShopPackageName = "kr.happyrun.eightfiveslide&referrer=100000262";

    public static Uri startSoundUri = null;
    public static Uri finishSoundUri = null;
}
