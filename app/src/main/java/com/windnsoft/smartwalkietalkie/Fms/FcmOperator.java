package com.windnsoft.smartwalkietalkie.Fms;

import android.content.Context;
import android.widget.Toast;

import com.google.gson.Gson;
import com.windnsoft.smartwalkietalkie.Common.LocationSpeed;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestParams;
import com.windnsoft.smartwalkietalkie.Http.ResponseCodes;
import com.windnsoft.smartwalkietalkie.Http.ResponseMessageEntity;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;

import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeOk;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class FcmOperator {

    public static void notifyPublishing(final Context context) {
        UserEntity user = SharedPreferencesCache.getCurrentUser();
        String channelId = GlobalVars.ChannelId;

        if (user.id <= 0 || channelId.isEmpty()) {
            WsLog.e("invalid// uid cid ");
            return;
        }

        HttpRequestParams params = HttpRequestParams.getInstance();
        params.buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathSendfcmPublish);
        params.setMethods(HttpRequestParams.Methods.Post);
        params.addParam("uid", user.id);
        params.addParam("cid", channelId);
        params.addParam("username", user.user_nickname);
        params.addParam("picture",user.user_picture);
        if(SharedPreferencesCache.getPreference().showMySpeed)
            params.addParam("speed", LocationSpeed.getInstance().getSpeed());
        else
            params.addParam("speed", 0);

        HttpRequestAsync.excute(params, new HttpRequestAsync.OnCompleteListener() {
            @Override
            public void onSuccess(String result) {

                WsLog.w("code:" + " /// result:" + result);

                if (result == null || result.equals("")) {
                    onError(ResponseCodes.CodeUnknownException, result);
                    return;
                }

                Gson gson = new Gson();
                ResponseMessageEntity res = gson.fromJson(result, ResponseMessageEntity.class);
                if (res == null || res.code != ResponseCodes.CodeOk) {
                    onError(res.code, result);
                    return;
                }
                switch (res.code) {
                    case CodeOk:
//                        Toast.makeText(context, "음성 전송 시작", Toast.LENGTH_SHORT).show();
                        break;
                    default:
                        onError(res.code, result);
                        return;
                }
            }

            @Override
            public void onFail(String result) {
                Toast.makeText(context, "네트워크 연결이 원활하지 않습니다.", Toast.LENGTH_SHORT).show();

            }

            @Override
            public void onError(int code, String result) {
                Toast.makeText(context, "네트워크 연결이 원활하지 않습니다.", Toast.LENGTH_SHORT).show();

            }
        });
    }


}
