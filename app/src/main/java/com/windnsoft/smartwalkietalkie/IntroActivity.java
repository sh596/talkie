package com.windnsoft.smartwalkietalkie;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DialogFragment;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;

import androidx.core.app.ActivityCompat;

import android.os.Handler;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import com.windnsoft.smartwalkietalkie.Channels.ChannelsEntity;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.BeepSoundOperator;
import com.windnsoft.smartwalkietalkie.Common.OnGeneralResultListener;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.DialogDismissListener;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.General.WsStringUtil;
import com.windnsoft.smartwalkietalkie.Receiver.NetworkStateReceiver;
import com.windnsoft.smartwalkietalkie.Users.PrivacyAgreementFragment;
import com.windnsoft.smartwalkietalkie.service.FloatingService;
import com.windnsoft.smartwalkietalkie.stt.WakeWordManager;

import org.jsoup.Jsoup;
import io.sentry.Sentry;


/**
 * Created by Windn(Windnsoft@gmail.com) on 2019.
 */

public class IntroActivity extends Activity {
    final int RequestPermission = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    // waiting for view to draw to better represent a captured error with a screenshot
    findViewById(android.R.id.content).getViewTreeObserver().addOnGlobalLayoutListener(() -> {
      try {
        throw new Exception("This app uses Sentry! :)");
      } catch (Exception e) {
        Sentry.captureException(e);
      }
    });

        setContentView(R.layout.activity_intro);

        final OnGeneralResultListener versionListener = new OnGeneralResultListener() {
            @Override
            public void onTrue() {
                checkPermission();
            }

            @Override
            public void onFalse() {
                Toast.makeText(IntroActivity.this, "인터넷에 연결할 수 없습니다.", Toast.LENGTH_SHORT).show();
                finish();
            }
        };

        final OnGeneralResultListener networkListener = new OnGeneralResultListener() {
            @Override
            public void onTrue() {
                checkVersion(versionListener);
            }

            @Override
            public void onFalse() {
                // checkNetwork에서 다이얼로그를 띄우므로 여기서는 별도 처리를 하지 않거나 종료합니다.
                finish();
            }
        };

        final DialogDismissListener policyAgreementListener = new DialogDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialogInterface) {
                if (getValueForBool(PrivacyAgreementFragment.KeyResultOk, false)) {
                    checkNetwork(networkListener);

                } else {
                    Toast.makeText(IntroActivity.this, "종료합니다.", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }
        };

        if (SharedPreferencesCache.getPolicyAgreement()) {
            checkNetwork(networkListener);
        } else {
            showAgreementFragment(policyAgreementListener);
        }


    }

    private void showAgreementFragment(DialogDismissListener listener) {
        PrivacyAgreementFragment fragment = PrivacyAgreementFragment.newInstance();
        fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        fragment.setDismissListener(listener);
        fragment.show(getFragmentManager(), PrivacyAgreementFragment.TAG);
    }

    private boolean getValueForBool(String key, boolean defaultValue) {
        // PrivacyAgreementFragment에서 결과를 가져오는 로직이 필요할 수 있으나, 기존 코드 유지
        return SharedPreferencesCache.getPolicyAgreement(); 
    }

    private void checkNetwork(final OnGeneralResultListener listener) {
        if (!NetworkStateReceiver.getInstance().isNetworkAvailable()) {
            AlertDialog.Builder alert = new AlertDialog.Builder(IntroActivity.this);
            alert.setTitle("네트워크 오류");
            alert.setMessage("인터넷에 연결할 수 없습니다.\n재시도 하겠습니까?");
            alert.setCancelable(false);
            alert.setNegativeButton("종료", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialogInterface, int i) {
                    finish();
                }
            });
            alert.setPositiveButton("재시도", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    dialog.dismiss();
                    BaseApplication.restartApp();
                }
            });
            alert.show();
        } else {
            listener.onTrue();
        }
    }

    void checkVersion(final OnGeneralResultListener listener) {
        listener.onTrue();
/*        new AsyncTask<Void, String, String>() {
            String applicationId = "com.windnsoft.smartwalkietalkie";

            @Override
            protected String doInBackground(Void... voids) {
                String newVersion = null;
                try {
                    newVersion = Jsoup.connect("https://play.google.com/store/apps/details?id=" + applicationId + "&hl=it")
                            .timeout(30000)
                            .userAgent("Mozilla/5.0 (Windows; U; WindowsNT 5.1; en-US; rv1.8.1.6) Gecko/20070725 Firefox/2.0.0.6")
                            .referrer("http://www.google.com")
                            .get()
                            .select("div[itemprop=softwareVersion]")
                            .first()
                            .ownText();
                    return newVersion;
                } catch (Exception e) {
                    e.printStackTrace();
                    return newVersion;
                }
            }

            @Override
            protected void onPostExecute(String onlineVersion) {
                super.onPostExecute(onlineVersion);
                String currentVersion = null;
                try {
                    currentVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                    currentVersion = currentVersion.replaceAll("[^0-9.]", "");

                    if (onlineVersion != null && WsStringUtil.value(onlineVersion) > WsStringUtil.value(currentVersion)) {
                        AlertDialog.Builder alert = new AlertDialog.Builder(IntroActivity.this);
                        alert.setNegativeButton(getString(R.string.btn_cancel), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialogInterface, int i) {
                                dialogInterface.dismiss();
                                BaseApplication.destroy();
                            }
                        });
                        alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                try {
                                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + applicationId)));
                                } catch (android.content.ActivityNotFoundException anfe) {
                                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + applicationId)));
                                }
                                BaseApplication.destroy();
                            }
                        });
                        alert.setCancelable(false);
                        alert.setMessage(R.string.txtNeededUpdate);
                        alert.setTitle(R.string.txtUpdate);
                        alert.show();
                        listener.onFalse();
                    } else {
                        listener.onTrue();
                    }

                    WsLog.w("Current version " + currentVersion + ", playstore version " + onlineVersion);
                } catch (PackageManager.NameNotFoundException e) {
                    WsLog.w("current version:" + WsStringUtil.value(currentVersion) + ", online version:" + WsStringUtil.value(onlineVersion));
                    e.printStackTrace();
                    listener.onTrue();
                }
            }
        }.execute();*/

    }

    void checkPermission() {

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        == PackageManager.PERMISSION_DENIED) {
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.POST_NOTIFICATIONS},
                            RequestPermission);
                    return;
                }
            }
        } catch (Exception e) {
            WsLog.e(e.getMessage());
        }

        // 1) Storage: 33+는 READ_MEDIA_*, 32↓는 READ_EXTERNAL_STORAGE
        if (Build.VERSION.SDK_INT >= 33) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_DENIED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_MEDIA_IMAGES},
                        RequestPermission);
                return;
            }
        } else {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_DENIED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                        RequestPermission);
                return;
            }
        }

        // 2) Contacts
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_DENIED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_CONTACTS},
                    RequestPermission);
            return;
        }

        // 3) Phone state
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                == PackageManager.PERMISSION_DENIED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_PHONE_STATE},
                    RequestPermission);
            return;
        } else if (Build.VERSION.SDK_INT >= 26
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_NUMBERS)
                == PackageManager.PERMISSION_DENIED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_PHONE_NUMBERS},
                    RequestPermission);
            return;
        }

        // 4) Bluetooth: 31+는 BLUETOOTH_CONNECT, 30↓는 기존 권한
        if (Build.VERSION.SDK_INT >= 31) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                    == PackageManager.PERMISSION_DENIED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.BLUETOOTH_CONNECT},
                        RequestPermission);
                return;
            }
        } else {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH)
                    == PackageManager.PERMISSION_DENIED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.BLUETOOTH},
                        RequestPermission);
                return;
            } else if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADMIN)
                    == PackageManager.PERMISSION_DENIED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.BLUETOOTH_ADMIN},
                        RequestPermission);
                return;
            }
        }

        // 5) Audio
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_DENIED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    RequestPermission);
            return;
        }

        // 6) Location (필요한 경우에만 유지)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_DENIED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},
                    RequestPermission);
            return;
        } else if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_DENIED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    RequestPermission);
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                == PackageManager.PERMISSION_DENIED) {
            Toast.makeText(this, "위치 권한을 항상 허용해주세요", Toast.LENGTH_SHORT).show();
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},
                    RequestPermission);
            return;
        }

        if (!Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            );
            startActivityForResult(intent, RequestPermission);
            return;
        }

        // 모두 허용됨
        start();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == RequestPermission) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (Settings.canDrawOverlays(this)) {
                    // 권한 허용됨 → 서비스 시작 등
                    start();

                } else {
                    Toast.makeText(this, "오버레이 권한이 필요합니다.", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }
    public void onRequestPermissionsResult(int requestCode, String permissions[], int[] grantResults) {
        switch (requestCode) {
            case RequestPermission:
                if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    checkPermission();
                } else {
                    Toast.makeText(this, "권한이 거부되어 종료합니다", Toast.LENGTH_SHORT).show();
                    finish();
                }
                return;
        }
    }

    void start() {
        // 딥링크 데이터 받기
        Uri data = getIntent().getData();
        Intent intent = new Intent(IntroActivity.this, MainActivity.class);

        if (data != null) {
            intent.setData(data);
        }

        startActivity(intent);
        finish();
    }

}
