package com.windnsoft.smartwalkietalkie.Http;

import android.net.Uri;

import com.windnsoft.smartwalkietalkie.General.WsNameValuePair;

public class HttpSync {
    public static String getSync(HttpRequestParams params) {
        try {
            Uri uri = params.getUrl();
            Uri.Builder builder = uri.buildUpon();

            if (params.getParams() != null) {
                for (WsNameValuePair p : params.getParams()) {
                    builder.appendQueryParameter(p.getName(), p.getValue());
                }
            }

            Uri finalUri = builder.build();
            HttpRequest req = HttpRequest.get(finalUri.toString());
            return req.body();   // 동기 호출
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
