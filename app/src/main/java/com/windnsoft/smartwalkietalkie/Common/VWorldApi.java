package com.windnsoft.smartwalkietalkie.Common;

import android.net.Uri;

import androidx.annotation.Nullable;

import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestParams;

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
        if (json == null) return null;

        try {
            // org.json 기준
            org.json.JSONObject root = new org.json.JSONObject(json);
            org.json.JSONObject response = root.getJSONObject("response");

            String status = response.optString("status");
            if (!"OK".equalsIgnoreCase(status)) {
                return null;
            }

            org.json.JSONObject result = response.getJSONObject("result");
            // 실제 필드명은 응답 한 번 찍어서 맞추기
            // 공식 예제 기준으로는 "text"나 "structure" 안에 있음
            String text = result.optString("text", "");

            if (text == null || text.trim().isEmpty()) {
                return null;
            }

            return text.trim();

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
