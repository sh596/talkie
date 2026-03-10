package com.windnsoft.smartwalkietalkie.Util;

import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;

public class Utils {
    public static void delay(int delay){
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    public static String getChannelNickname(){
        String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
        if(nickname.isEmpty())
            nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
        if(nickname !=null){
            return nickname;
        }else {
            return "";

        }
    }
    public static String resolveNickname() {
        String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
        if (nickname.isEmpty()) {
            nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
        }
        return nickname;
    }
}
