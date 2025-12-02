package com.windnsoft.smartwalkietalkie.Individual;

import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class IndividualClass {
    public static String buildChannelId(long uid, long destUid) {
        return "i" + uid + destUid;
    }

    public static String buildChannelTitle(UserEntity curUser) {
        String nick = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
        if (nick.isEmpty()) nick = curUser.user_nickname;
        return BaseApplication.getApplication().getString(R.string.indi_text) + " (" + nick + ")";
    }
}
