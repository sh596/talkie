package com.windnsoft.smartwalkietalkie.Users;

import static com.windnsoft.smartwalkietalkie.Users.RegisterFragment.TAG;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.WsNameValuePair;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestParams;
import com.windnsoft.smartwalkietalkie.Http.ResponseCodes;
import com.windnsoft.smartwalkietalkie.Http.ResponseMessageEntity;

import java.io.File;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class UsersOperator {

    public static void join(UserEntity user, final HttpRequestAsync.OnCompleteListener listener) {
        user.user_phone_number = SharedPreferencesCache.getRealPhoneNumber();
        user.user_device = SharedPreferencesCache.getDeviceUUID();

        HttpRequestParams params = HttpRequestParams.getInstance();
        params.buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathUserJoinUrl);
        params.setMethods(HttpRequestParams.Methods.Post);
        params.addParam("phone_number", user.user_phone_number);
        params.addParam("device", user.user_device);
        params.addParam("nickname",user.user_nickname);
        params.addParam("pw",user.user_pw);
//        params.addParam("token", FirebaseInstanceId.getInstance().getToken());
        params.addParam("name", user.user_name);
        HttpRequestAsync.excute(params, listener);
    }

    public static void login(UserEntity user, HttpRequestAsync.OnCompleteListener listener){

        HttpRequestParams params = HttpRequestParams.getInstance();
        params.buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathUserLoginUrl);
        params.setMethods(HttpRequestParams.Methods.Post);
        params.addParam("phone_number", user.user_phone_number);
        params.addParam("device", user.user_device);
        params.addParam("pw", user.user_pw);
//        params.addParam("token", FirebaseInstanceId.getInstance().getToken());

        HttpRequestAsync.excute(params, listener);
    }


    public static void updateFmsToken(String token) {
        UserEntity user = SharedPreferencesCache.getCurrentUser();
        if (user.id <= 0) return;

        HttpRequestParams params = HttpRequestParams.getInstance();
        params.buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathUpdateFmsToken);
        params.setMethods(HttpRequestParams.Methods.Post);
        params.addParam("id", user.id);
        params.addParam("fms_token", token);
        params.addParam("user_phone_number", user.user_phone_number);
        params.addParam("user_device", user.user_device);

        HttpRequestAsync.excute(params, new HttpRequestAsync.OnCompleteListener() {
            @Override
            public void onSuccess(String result) {
                if (result == null || result.equals("")) {
                    onError(ResponseCodes.CodeUnknownException, result);
                    return;
                }

                Gson gson = new Gson();
                ResponseMessageEntity res = gson.fromJson(result, ResponseMessageEntity.class);
                if (res == null || res.code != ResponseCodes.CodeOk) {
                    onError(ResponseCodes.CodeUnknownException, result);
                    return;
                }
            }

            @Override
            public void onFail(String result) {
            }

            @Override
            public void onError(int code, String result) {
            }
        });
    }

    public static void updateNickname(String nickname, final HttpRequestAsync.OnCompleteListener listener) {
        UserEntity user = SharedPreferencesCache.getCurrentUser();
        if (user.id <= 0) return;

        HttpRequestParams params = HttpRequestParams.getInstance();
        params.buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathUpdateNickname);
        params.setMethods(HttpRequestParams.Methods.Post);
        params.addParam("uid", user.id);
        params.addParam("nickname", nickname);
        params.addParam("ifkey", user.ifkey);

        HttpRequestAsync.excute(params, listener);
    }

    public static void uploadPicture(Context context, File file, final HttpRequestAsync.OnCompleteListener listener){
        UserEntity user = SharedPreferencesCache.getCurrentUser();
        if (user.id <= 0) return;

        HttpRequestParams params = HttpRequestParams.getInstance();
        params.buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathUploadUserPicture);
        params.setMethods(HttpRequestParams.Methods.Post);
        params.addPart("uid", ""+user.id);
        params.addPart("file", file);

        HttpRequestAsync.multipart(params, listener, context);
    }

}
