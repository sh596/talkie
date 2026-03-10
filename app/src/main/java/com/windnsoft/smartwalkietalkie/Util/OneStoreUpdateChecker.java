package com.windnsoft.smartwalkietalkie.Util;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.windnsoft.smartwalkietalkie.General.WsLog;

import org.json.JSONObject;
import org.jsoup.Jsoup;

public class OneStoreUpdateChecker {

    private static final String ONESTORE_API_URL = "https://oneapi.onestore.net/api/devcenter/getAppVersion/v1?pkgNm=com.windnsoft.smartwalkietalkie";
    private static final String TAG = "OneStoreUpdateChecker";

    public static void checkUpdate(final Activity activity) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // JSON 응답을 문자열로 가져옴
                    String jsonResponse = Jsoup.connect(ONESTORE_API_URL)
                            .ignoreContentType(true)
                            .timeout(5000)
                            .execute()
                            .body();

                    // 디버깅 로그
                    WsLog.d(TAG + ": Response = " + jsonResponse);

                    // JSON 파싱
                    JSONObject jsonObject = new JSONObject(jsonResponse);

                    // verNm과 prodId 추출
                    String serverVersionRaw = jsonObject.optString("verNm");
                    final String prodId = jsonObject.optString("prodId");

                    if (serverVersionRaw.isEmpty() || prodId.isEmpty()) {
                        WsLog.e(TAG + ": Required fields (verNm, prodId) not found in JSON.");
                        return;
                    }

                    // 현재 버전도 "-onestore" 같은 접미사가 붙어 있을 수 있으므로 cleanVersionString 적용
                    String currentVersion = cleanVersionString(getAppVersion(activity));
                    String serverVersion = cleanVersionString(serverVersionRaw);

                    WsLog.d(TAG + ": Current=" + currentVersion + ", Server=" + serverVersion + " (Raw: " + serverVersionRaw + ")");

                    if (isUpdateNeeded(currentVersion, serverVersion)) {
                        new Handler(Looper.getMainLooper()).post(new Runnable() {
                            @Override
                            public void run() {
                                showUpdateDialog(activity, prodId);
                            }
                        });
                    }

                } catch (Exception e) {
                    WsLog.e(TAG + ": Check failed - " + e.getMessage());
                }
            }
        }).start();
    }

    private static String getAppVersion(Context context) {
        try {
            PackageInfo pInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return pInfo.versionName;
        } catch (Exception e) {
            return "0.0.0";
        }
    }

    private static String cleanVersionString(String raw) {
        // "1.8.102-onestore" -> "1.8.102"
        if (raw != null && raw.contains("-")) {
            return raw.split("-")[0];
        }
        return raw;
    }

    private static boolean isUpdateNeeded(String current, String server) {
        if (current == null || server == null) return false;

        String[] currParts = current.split("\\.");
        String[] servParts = server.split("\\.");

        int length = Math.max(currParts.length, servParts.length);

        for (int i = 0; i < length; i++) {
            String currStr = i < currParts.length ? currParts[i].replaceAll("[^0-9]", "") : "0";
            String servStr = i < servParts.length ? servParts[i].replaceAll("[^0-9]", "") : "0";

            int currPart = currStr.isEmpty() ? 0 : Integer.parseInt(currStr);
            int servPart = servStr.isEmpty() ? 0 : Integer.parseInt(servStr);

            if (servPart > currPart) return true;
            if (servPart < currPart) return false;
        }

        return false;
    }

    private static void showUpdateDialog(final Activity activity, final String prodId) {
        if (activity == null || activity.isFinishing()) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle("업데이트 알림");
        builder.setMessage("새로운 버전이 있습니다. 업데이트 하시겠습니까?");
        builder.setPositiveButton("확인", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setData(Uri.parse("onestore://common/product/" + prodId));
                    activity.startActivity(intent);
                } catch (Exception e) {
                    WsLog.w(TAG + ": Failed to open app link, trying web link - " + e.getMessage());
                    Toast.makeText(activity, "원스토어를 설치해주세요", Toast.LENGTH_SHORT).show();
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW);
                        intent.setData(Uri.parse("https://onestore.co.kr/userpoc/apps/view?pid=" + prodId));
                        activity.startActivity(intent);
                    } catch (Exception e2) {
                        WsLog.e(TAG + ": Failed to open web link - " + e2.getMessage());
                    }
                }
                // 스토어로 이동 후 앱 종료
                activity.finishAffinity(); // 현재 액티비티뿐만 아니라 부모 액티비티까지 모두 종료
            }
        });
        builder.setNegativeButton("취소", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                activity.finish();
            }
        });
        builder.setCancelable(false);
        builder.show();
    }
}
