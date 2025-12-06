package com.windnsoft.smartwalkietalkie.Common;

import android.net.Uri;

import androidx.annotation.Nullable;

import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestParams;

import org.json.JSONArray;
import org.json.JSONObject;

public class VWorldApi {

    private static final String VWORLD_BASE_URL = "https://api.vworld.kr/req/address";
    private static final String VWORLD_API_KEY = "여기에_발급받은_API_KEY";

    public interface OnAddressResult {
        void onResult(@Nullable String roadAddress);
    }

    /**
     * lat, lng -> 도로명 주소 요청 (비동기)
     */
    public static void requestRoadAddress(double lat, double lng, OnAddressResult callback) {

        Uri baseUri = Uri.parse(VWORLD_BASE_URL);

        HttpRequestParams params = HttpRequestParams.getInstance()
                .setUrl(baseUri)
                .setMethods(HttpRequestParams.Methods.Get)
                .addParam("service", "address")
                .addParam("request", "getAddress")
                .addParam("format", "json")
                .addParam("crs", "epsg:4326")
                .addParam("type", "ROAD")            // 도로명 주소 위주
                .addParam("point", lng + "," + lat)  // ⚠ 경도,위도 순서
                .addParam("key", VWORLD_API_KEY);

        HttpRequestAsync.excute(params, new HttpRequestAsync.OnCompleteListener() {
            @Override
            public void onSuccess(String result) {
                // JSON 파싱해서 도로명 주소만 뽑기
                String addr = parseRoadAddress(result);
                if (callback != null) callback.onResult(addr);
            }

            @Override
            public void onFail(String result) {
                WsLog.e("VWorld fail: " + result);
                if (callback != null) callback.onResult(null);
            }

            @Override
            public void onError(int code, String result) {
                WsLog.e("VWorld error: " + code + " / " + result);
                if (callback != null) callback.onResult(null);
            }
        });
    }
    public static String parseRoadAddress(String json) {
        if(json == null) return null;
        WsLog.d(json);
        try {
            JSONObject root = new JSONObject(json);
            JSONObject response = root.optJSONObject("response");
            if (response == null) return null;

            JSONArray resultArray = response.optJSONArray("result");
            if (resultArray == null) return null;

            String roadAddress = null;
            String parcelAddress = null;

            for (int i = 0; i < resultArray.length(); i++) {
                JSONObject item = resultArray.getJSONObject(i);
                String type = item.optString("type", "");
                String text = item.optString("text", "");

                if ("road".equalsIgnoreCase(type)) {
                    // 도로명 주소 발견!
                    roadAddress = text;
                } else if ("parcel".equalsIgnoreCase(type)) {
                    parcelAddress = text;
                }
            }
            WsLog.d(roadAddress);
            WsLog.d(parcelAddress);

            // 도로명 주소 우선 반환
            if (roadAddress != null) return roadAddress;

            // 없으면 지번 주소 반환 (fallback)
            return parcelAddress;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }


}
