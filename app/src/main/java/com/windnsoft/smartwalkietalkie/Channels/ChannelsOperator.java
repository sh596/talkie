package com.windnsoft.smartwalkietalkie.Channels;

import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.ObjectRecursivelyInfo;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestParams;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class ChannelsOperator {

    public static void create(final ChannelsEntity channel, HttpRequestAsync.OnCompleteListener listener) {
        UserEntity user = SharedPreferencesCache.getCurrentUser();

        HttpRequestParams params = HttpRequestParams.getInstance();
        params.buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathChannelCreation);
        params.setMethods(HttpRequestParams.Methods.Post);

        params.addParam("uid", user.id);
        params.addParam("number", channel.channel_number);
        params.addParam("title",channel.channel_title);
        params.addParam("pass",channel.channel_pw);
        params.addParam("ifkey",user.ifkey);

        try {
            WsLog.e(ObjectRecursivelyInfo.toStringRecursive(channel));
            WsLog.w(ObjectRecursivelyInfo.toStringRecursive(user));

        } catch (Exception e) {
            e.printStackTrace();
        }
        HttpRequestAsync.excute(params, listener);
    }

    public static void join(final ChannelsEntity channel, HttpRequestAsync.OnCompleteListener listener) {
        UserEntity user = SharedPreferencesCache.getCurrentUser();

        HttpRequestParams params = HttpRequestParams.getInstance();
        params.buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathChannelJoin);
        params.setMethods(HttpRequestParams.Methods.Post);
        params.addParam("user_id", user.id);
        params.addParam("channel_id", channel.id);

        HttpRequestAsync.excute(params, listener);
    }

    public static void out(HttpRequestAsync.OnCompleteListener listener) {
        UserEntity user = SharedPreferencesCache.getCurrentUser();

        HttpRequestParams params = HttpRequestParams.getInstance();
        params.buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathChannelOut);
        params.setMethods(HttpRequestParams.Methods.Post);
        params.addParam("uid", user.id);
        params.addParam("ifkey", user.ifkey);

        HttpRequestAsync.excute(params, listener);
    }

}
