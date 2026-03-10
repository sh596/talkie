package com.windnsoft.smartwalkietalkie.Talkie;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.app.Fragment;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.nostra13.universalimageloader.core.ImageLoader;
import com.windnsoft.smartwalkietalkie.Bluetooth.SppClient;
import com.windnsoft.smartwalkietalkie.CallSms.CallSmsListFragment;
import com.windnsoft.smartwalkietalkie.Channels.ChannelCreationFragment;
import com.windnsoft.smartwalkietalkie.Channels.ChannelListFragment;
import com.windnsoft.smartwalkietalkie.Channels.ChannelsEntity;
import com.windnsoft.smartwalkietalkie.Channels.OnClickCallSmsListener;
import com.windnsoft.smartwalkietalkie.Channels.OnClickChannelChangeListener;
import com.windnsoft.smartwalkietalkie.Channels.OnClickCreateChannelListener;
import com.windnsoft.smartwalkietalkie.Channels.OnClickShareListener;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.ImageLoaderInit;
import com.windnsoft.smartwalkietalkie.Common.LocationSpeed;
import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Common.VolumeClass;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.General.CreateProgressDialog;
import com.windnsoft.smartwalkietalkie.General.PhonebookReader;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.General.WsTraffic;
import com.windnsoft.smartwalkietalkie.General.WsUtils;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestParams;
import com.windnsoft.smartwalkietalkie.Individual.IndividualClass;
import com.windnsoft.smartwalkietalkie.Individual.IndividualFragment;
import com.windnsoft.smartwalkietalkie.Individual.OnClickIndividualUserListener;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Units.MicView;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;
import com.windnsoft.smartwalkietalkie.Users.UsersInChannelFragment;
import com.windnsoft.smartwalkietalkie.Util.Utils;
import com.windnsoft.smartwalkietalkie.service.FloatingButtonService;
import com.windnsoft.smartwalkietalkie.service.ForegroundNotiService;
import com.windnsoft.smartwalkietalkie.service.TalkieService;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.socketInstance;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.HEARING;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.REQUEST;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.TALKING;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.WAIT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.ACTION_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.DIALOG_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EARPHONE_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_CHANNEL_BUTTON;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_CHANNEL_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_CHANNEL_USER_INFO;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_DIALOG_MESSAGE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_DIALOG_TYPE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_EMERGENCY_BLINK;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_INDIVIDUAL_USER_INFO;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_MY_EARPHONE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_MY_EARPHONE_BT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_MY_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_REMAIN;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_ADDRESS;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_EARPHONE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_EARPHONE_BT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_PICTURE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_SPEED;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_COUNT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.TALKER_EARPHONE_STATE;

public class TalkieBigFragment extends Fragment implements View.OnClickListener, View.OnTouchListener {
    final int RequestPermission = 48;
    MicView micView;
    private OnCompleteListener onCompleteListener;

    public TalkieBigFragment setOnCompleteListener(OnCompleteListener listener) {
        this.onCompleteListener = listener;
        return this;
    }

    private TalkieService service;
    private boolean bound = false;
    private TextView tvMyName;
    private LinearLayout tkSoundBar;
    private TextView tkClock;

    private Handler clockHandler = new Handler();
    private Runnable clockRunnable = new Runnable() {
        @Override
        public void run() {
            if (tkClock != null) {
                long now = System.currentTimeMillis();
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
                String timeString = sdf.format(new Date(now));
                tkClock.setText(timeString);
            }
            clockHandler.postDelayed(this, 1000);
        }
    };

    private final ServiceConnection conn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder ib) {
            service = ((TalkieService.LocalBinder) ib).getService();
            bound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            service = null;
            bound = false;
        }
    };
    private final BroadcastReceiver talkerEarphoneReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {

            boolean talkerEar = intent.getBooleanExtra(EXTRA_TALKER_EARPHONE, false);
            boolean talkerBt = intent.getBooleanExtra(EXTRA_TALKER_EARPHONE_BT, false);

            TextView talkerEarPhoneTv = getView().findViewById(R.id.tkBigTalkerEarphoneTxt);
            ImageView talkerBTImage = getView().findViewById(R.id.tkBigTalkerBluetoothImg);
            if (talkerBTImage != null) {
                if (talkerBt) {
                    talkerBTImage.setVisibility(View.VISIBLE);
                } else {
                    talkerBTImage.setVisibility(View.GONE);
                }
            }
            if (talkerEarPhoneTv != null) {
                if (talkerEar) {
                    talkerEarPhoneTv.setVisibility(View.VISIBLE);
                } else {
                    talkerEarPhoneTv.setVisibility(View.GONE);
                }
            }

        }
    };

    private final BroadcastReceiver myEarphoneReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            // My Earphone functionality may not be in big fragment layout but keeping logic safe
        }
    };

    private Handler volumeHandler= new Handler();
    private Runnable volumeRunnable = new Runnable() {
        @Override
        public void run() {
            if (tkSoundBar != null) tkSoundBar.setVisibility(View.GONE);
        }
    };

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (isHidden()) return;

            int remain = intent.getIntExtra(EXTRA_REMAIN, -1);
            int chus = intent.getIntExtra(EXTRA_USER_COUNT, -1);

            String s = intent.getStringExtra(EXTRA_STATE);
            String myName = intent.getStringExtra(EXTRA_MY_NAME);
            String talker = intent.getStringExtra(EXTRA_TALKER_NAME);
            String talkerAddress = intent.getStringExtra(EXTRA_TALKER_ADDRESS);
            String spd = intent.getStringExtra(EXTRA_TALKER_SPEED);
            String channel_title = intent.getStringExtra(EXTRA_CHANNEL_NAME);
            String picUrl = intent.getStringExtra(EXTRA_TALKER_PICTURE);

            List<UserEntity> channelUserInfo = intent.getParcelableArrayListExtra(EXTRA_CHANNEL_USER_INFO);
            List<UserEntity> individualUserInfo = intent.getParcelableArrayListExtra(EXTRA_INDIVIDUAL_USER_INFO);

            boolean emerBlink = intent.getBooleanExtra(EXTRA_EMERGENCY_BLINK, false);

            if (getView().findViewById(R.id.tkBigCallerInfoLL) != null) {
                getView().findViewById(R.id.tkBigCallerInfoLL).setVisibility(View.GONE);
            }
            if ("TALKING".equals(s)) {
                micView.setState(TALKING, true);
                if (SharedPreferencesCache.getPreference().showMySpeed) {
                    TextView mySpeedTxt = getView().findViewById(R.id.tkBigMySpeedTxt);
                    if (mySpeedTxt != null) {
                        mySpeedTxt.setVisibility(View.VISIBLE);
                        mySpeedTxt.setText(LocationSpeed.getInstance().getSpeed() + " Km/h");
                    }
                }
            } else if ("HEARING".equals(s)) {
                micView.setState(HEARING, true);
                if (getView().findViewById(R.id.tkBigCallerInfoLL) != null) {
                    getView().findViewById(R.id.tkBigCallerInfoLL).setVisibility(View.VISIBLE);
                }
            } else if ("REQUEST".equals(s)) {
                micView.setState(REQUEST, true);
            } else if ("WAIT".equals(s)) {
                micView.setState(WAIT, true);
                if (SharedPreferencesCache.getPreference().showMySpeed) {
                    TextView mySpeedTxt = getView().findViewById(R.id.tkBigMySpeedTxt);
                    if (mySpeedTxt != null) {
                        mySpeedTxt.setVisibility(View.VISIBLE);
                        mySpeedTxt.setText(LocationSpeed.getInstance().getSpeed() + " Km/h");
                    }
                } else {
                    TextView mySpeedTxt = getView().findViewById(R.id.tkBigMySpeedTxt);
                    if (mySpeedTxt != null) {
                        mySpeedTxt.setText("속도표시OFF");
                    }
                }
            }

            Button timesRemainBt = getView().findViewById(R.id.tkBigTimeRemainsBt);
            if(remain > -1){
                setReceivedDataInView(timesRemainBt, (remain < 61) ? String.valueOf(remain) : "--");
            }

            TextView talkerTv = getView().findViewById(R.id.tkBigTalkerName);
            TextView talkerAddressTv = getView().findViewById(R.id.tkBigTalkerAddress);

            setReceivedDataInView(talkerAddressTv, talkerAddress);
            setReceivedDataInView(talkerTv, talker);
            setReceivedDataInView(talkerTv, myName);

            TextView talkerSpeedTv = getView().findViewById(R.id.tkBigMySpeedTxt);
            if (micView.getState() == HEARING) {
                if (talkerSpeedTv != null && spd != null) {
                    talkerSpeedTv.setVisibility(spd.isEmpty() ? View.INVISIBLE : View.VISIBLE);
                }
                setReceivedDataInView(talkerSpeedTv, spd);
            }

            View tkUsersCounterBt = getView().findViewById(R.id.tkBigUsersCounterBt);
            if (chus > -1){
                GlobalVars.ChannelUserCount = chus;
                TextView mapUsersCounterBt = getView().findViewById(R.id.tkBigMapUsersCounterBt);
                if (mapUsersCounterBt != null) {
                    mapUsersCounterBt.setText(String.valueOf(chus));
                }
            }

            setReceivedDataInView(getView().findViewById(R.id.tkBigChannelNameTv), channel_title);

            if (channelUserInfo != null) {
                Fragment fragment = getFragmentManager().findFragmentById(R.id.container_main);
                if (!(fragment instanceof TalkieMapFragment)) {
                    if (getFragmentManager().findFragmentByTag(UsersInChannelFragment.TAG) == null) {
                        UsersInChannelFragment usersInChannelFragment = new UsersInChannelFragment();
                        usersInChannelFragment.setUserList(channelUserInfo);
                        usersInChannelFragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
                        usersInChannelFragment.show(getFragmentManager(), UsersInChannelFragment.TAG);
                    }
                }
            }

            if (individualUserInfo != null) {
                if (getFragmentManager().findFragmentByTag(IndividualFragment.TAG) == null) {
                    final IndividualFragment individualFragment = IndividualFragment.newInstance(individualUserInfo);
                    OnClickIndividualUserListener listener = new OnClickIndividualUserListener() {
                        @Override
                        public void onClick(UserEntity user) {
                            requestIndividual(user);
                            individualFragment.dismiss();
                        }
                    };
                    individualFragment.setListener(listener);
                    individualFragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
                    individualFragment.show(getFragmentManager(), IndividualFragment.TAG);
                }
            }


            if (emerBlink && micView != null) micView.showEmergency(true);
            else if (micView != null) micView.showEmergency(false);

            if(remain > 0){
                if (remain <= 5) {
                    micView.setCountDown(true, String.valueOf(remain));
                } else {
                    micView.setCountDown(false, "");
                }
            }
            if (intent.getBooleanExtra("need_open_channel_list", false)) {
                openChannelList();
            }
            if (picUrl != null) {
                if (picUrl.isEmpty()) {
                    micView.setTalkerPicture(null);
                } else {
                    ImageLoader
                            .getInstance()
                            .loadImage(picUrl, new com.nostra13.universalimageloader.core.listener.SimpleImageLoadingListener() {
                                @Override
                                public void onLoadingComplete(String imageUri, View v, android.graphics.Bitmap bmp) {
                                    if (bmp != null && micView != null) {
                                        micView.setTalkerPicture(new android.graphics.drawable.BitmapDrawable(getResources(), bmp));
                                    }
                                }
                            });

                }
            }
            micView.showEmergency(emerBlink);
            micView.invalidate();

            if(SharedPreferencesCache.getPreference().useTimeExtension){
                WsLog.d(remain+"");
                if(remain > 0){
                    if(remain <= 20){
                        if(micView.getState() == TALKING) {
                            if (getView().findViewById(R.id.tkBigTimeExtensionBt) != null)
                                getView().findViewById(R.id.tkBigTimeExtensionBt).setVisibility(View.VISIBLE);
                        }
                    } else{
                        if (getView().findViewById(R.id.tkBigTimeExtensionBt) != null)
                            getView().findViewById(R.id.tkBigTimeExtensionBt).setVisibility(View.GONE);
                    }
                }
            }else{
                if (getView().findViewById(R.id.tkBigTimeExtensionBt) != null)
                    getView().findViewById(R.id.tkBigTimeExtensionBt).setVisibility(View.GONE);

            }

        }
    };

    private void setReceivedDataInView(TextView view, String data){
        if (view != null && data != null){

            if(!view.getText().equals(data)){
                view.setText(data);
            }
        }
    }

    private final BroadcastReceiver dialogReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String msg = intent.getStringExtra(EXTRA_DIALOG_MESSAGE);
            String type = intent.getStringExtra(EXTRA_DIALOG_TYPE);

            AlertDialog.Builder dialog = new AlertDialog.Builder(getActivity());
            dialog.setMessage(msg);
            dialog.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (Objects.equals(type, TalkieService.DialogType.DOUBLE.name())) {
                        BaseApplication.restartApp();
                    }
                    dialog.dismiss();
                }
            });
            if (Objects.equals(type, TalkieService.DialogType.DOUBLE.name())) {
                dialog.setNegativeButton(getString(R.string.btn_cancel), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        BaseApplication.destroy();
                        dialogInterface.dismiss();
                    }
                });
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                    dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                        @Override
                        public void onDismiss(DialogInterface dialogInterface) {
                            BaseApplication.restartApp();
                        }
                    });
                }
            }
            dialog.show();
        }
    };

    Handler trafficHandler;
    boolean ready = false;

    //버튼 클릭 할당
    @Override
    public void onClick(View v) {
        if (service == null) {
            Toast.makeText(getActivity(), "서비스 연결 중입니다.", Toast.LENGTH_SHORT).show();
            return;
        }
        switch (v.getId()) {
            case R.id.tkBigShutdownBt:
                BaseApplication.destroy();
                break;
            case R.id.tkBigEmergencyBt:
                onClickEmergency();
                break;
            case R.id.tkBigUsersCounterBt:
                requestUserList();
                break;
            case R.id.tkBigTimeExtensionBt:
                remainTimeExtension();
                break;
            case R.id.tkBigMapBt:
                openMapScreenDialog();
                break;
        }
    }

    private void remainTimeExtension(){
        getView().findViewById(R.id.tkBigTimeExtensionBt).setVisibility(View.INVISIBLE);
        service.remainTimeExtension();
    }


    @Override
    public boolean onTouch(View v, MotionEvent motionEvent) {
        if (v.getId() == R.id.tkBigLayoutMic && service != null) {
            service.onPttEvent(motionEvent.getAction());
            return true;
        }
        return false;
    }

    private void onClickEmergency() {
        if (service.isRequestableEmergency()) return;

        final EmergencyFragment fragment = EmergencyFragment.newInstance();
        fragment.setOnCompleteListener(new OnCompleteListener() {
            @Override
            public void onComplete(Object obj) {
                fragment.dismiss();
                service.requestEmergency();
            }
        });
        fragment.show(getFragmentManager(), EmergencyFragment.TAG);
    }

    void setupTrafficCalc() {
        final WsTraffic traffic = new WsTraffic(getActivity());
        if (trafficHandler == null) {
            trafficHandler = new Handler(new Handler.Callback() {
                @Override
                public boolean handleMessage(Message message) {
                    trafficHandler.sendEmptyMessageDelayed(1, 1000);

                    return false;
                }
            });
        }
        if (!trafficHandler.hasMessages(1))
            trafficHandler.sendEmptyMessageDelayed(1, 1000);
    }



    void setupVolumeControl(View view) {
        if (view.findViewById(R.id.tkBigVolumeSeek) != null) {
            VolumeClass.getInstance().setup(getActivity(), view.findViewById(R.id.tkBigVolumeSeek));
        }
    }

    private float lastLat = -1f;
    private float lastLng = -1f;

    void startLocationSpeed() {

        if (locationRunnable != null) {
            locationHandler.removeCallbacks(locationRunnable);
        }

        locationRunnable = new Runnable() {
            @Override
            public void run() {
                LocationSpeed locationSpeed = LocationSpeed.getInstance();
                WsLog.d("locationSpeed : " + locationSpeed);
                if (locationSpeed != null){
                    try {
                        float lat = (float) locationSpeed.getLastLocation().getLatitude();
                        float lon = (float) locationSpeed.getLastLocation().getLongitude();
                        if(service != null && SharedPreferencesCache.getPreference().showAddress) {
                            if(lastLat != lat || lastLng != lon){
                                service.sendLocationData(lat, lon);
                                lastLat = lat;
                                lastLng = lon;
                            }
                        }
                    }catch (Exception e){
                        WsLog.e(e.toString());
                    }
                }
                locationHandler.postDelayed(this, 30000);
            }
        };
        locationHandler.post(locationRunnable);
        if (getActivity() == null)
            return;
        if (ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(getActivity(), new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION}, RequestPermission);
            if (ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return;
            } else
                startLocationSpeed();
            return;
        }

        final PreferenceEntity pref = SharedPreferencesCache.getPreference();
        LocationManager locationManager = (LocationManager) getActivity().getSystemService(Context.LOCATION_SERVICE);

        final LocationSpeed locationSpeed = LocationSpeed.getInstance();
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 10, locationSpeed);
        if (getView() != null && micView.getState() != HEARING) {
            final TextView mySpeedTxt = (TextView) getView().findViewById(R.id.tkBigMySpeedTxt);
            if (mySpeedTxt != null) {
                if (pref.showMySpeed) {
                    mySpeedTxt.setVisibility(View.VISIBLE);
                    if (mySpeedTxt.getText().toString().equals("속도표시OFF") || mySpeedTxt.getText().toString().equals(""))
                        mySpeedTxt.setText("0 Km/h");
                } else {
                    mySpeedTxt.setText("속도표시OFF");
                }
            }
        }
        
        locationSpeed.setOnChangeSpeedListener(new LocationSpeed.OnChangeSpeedListener() {
            @Override
            public void onChangeSpeed(int speed) {
                if (getView() != null && micView.getState() != HEARING) {
                    if (pref.showMySpeed) {
                        TextView mySpeedTxt = (TextView) getView().findViewById(R.id.tkBigMySpeedTxt);
                        if (mySpeedTxt != null) {
                            mySpeedTxt.setVisibility(View.VISIBLE);
                            mySpeedTxt.setText(speed + " Km/h");
                        }
                    } else {
                        TextView mySpeedTxt = (TextView) getView().findViewById(R.id.tkBigMySpeedTxt);
                        if (mySpeedTxt != null) {
                            mySpeedTxt.setText("속도표시OFF");
                        }
                    }
                }
            }
        });
        locationSpeed.start();
    }

    void stopLocationSpeed() {
        if (locationHandler != null && locationRunnable != null) {
            locationHandler.removeCallbacks(locationRunnable);
        }
        if (getView() != null) {
            TextView speedTv = (TextView) getView().findViewById(R.id.tkBigMySpeedTxt);
            if (speedTv != null)
                speedTv.setText("속도표시OFF");
            if (micView.getState() != HEARING && !SharedPreferencesCache.getPreference().showAddress) {
                String address = "";
                TextView tkTalkerTxt = ((TextView) getView().findViewById(R.id.tkBigTalkerAddress));
                if (tkTalkerTxt != null) {
                    if(!tkTalkerTxt.getText().equals(address)){
                        tkTalkerTxt.setText(address);
                    }
                }
            }
        }
        final LocationSpeed locationSpeed = LocationSpeed.getInstance();
        locationSpeed.setOnChangeSpeedListener(null);
        locationSpeed.stop();
    }

    public boolean dispatchKeyEvent(KeyEvent event) {
        WsLog.w(event.getAction() + "//" + event.getKeyCode());
        PreferenceEntity pref = SharedPreferencesCache.getPreference();

        int keyAction = event.getAction();
        WsLog.d(event.toString());
        if (keyAction == KeyEvent.ACTION_UP) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_VOLUME_DOWN:
                case KeyEvent.KEYCODE_VOLUME_UP:
                    if (!pref.useVolumeBtnPtt) return true;
                case KeyEvent.KEYCODE_MEDIA_PLAY:
                case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_CAMERA:
                case KeyEvent.KEYCODE_MEDIA_STOP:
                case KeyEvent.KEYCODE_CALL:
                case KeyEvent.KEYCODE_MEDIA_NEXT:
                case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                case KeyEvent.KEYCODE_VOICE_ASSIST:
                case KeyEvent.KEYCODE_HEADSETHOOK:
                    service.onPttEvent(keyAction);
                    return true;
            }
        } else if (keyAction == KeyEvent.ACTION_DOWN) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_VOLUME_DOWN:
                    if (!pref.useVolumeBtnPtt) {
                        return false;
                    }
                case KeyEvent.KEYCODE_VOLUME_UP:
                    if (!pref.useVolumeBtnPtt) {
                        return false;
                    }
                case KeyEvent.KEYCODE_MEDIA_PLAY:
                case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                case KeyEvent.KEYCODE_MEDIA_STOP:
                case KeyEvent.KEYCODE_HEADSETHOOK:
                    service.onPttEvent(keyAction);
                    return true;

            }
        }
        return false;
    }


    public void stopThreads() {
        socketInstance().stopOpReader();
        socketInstance().stopKeepConnection();
        socketInstance().releasePlayer();
        socketInstance().stopRecord();
    }

    private void openMapFragment(){
        stopLocationSpeed();
        Button remainText = getView().findViewById(R.id.tkBigTimeRemainsBt);
        TextView talkerText = getView().findViewById(R.id.tkBigTalkerName);
        TextView addressText = getView().findViewById(R.id.tkBigTalkerAddress);

        TalkieMapFragment talkieMapFragment = TalkieMapFragment.newInstance(
                remainText != null ? remainText.getText().toString() : "",
                talkerText != null ? talkerText.getText().toString() : "",
                addressText != null ? addressText.getText().toString() : "",
                false,
                false
        ).setOnCompleteListener(new OnCompleteListener() {
            @Override
            public void onComplete(Object obj) {
                startLocationSpeed();
            }
        });
        getFragmentManager().beginTransaction().add(R.id.container_main, talkieMapFragment).addToBackStack(null).commit();
    }

    private void openMapScreenDialog() {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View dialogView = inflater.inflate(R.layout.dialog_window, null);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), R.style.TransparentDialogTheme);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }

        dialogView.findViewById(R.id.btnMainScreen).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getFragmentManager().popBackStack();
                dialog.dismiss();
            }
        });

        dialogView.findViewById(R.id.btnBigScreen).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        dialogView.findViewById(R.id.btnTrafficMapScreen).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openMapFragment();
                dialog.dismiss();
            }
        });

        dialogView.findViewById(R.id.btnCancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private void openChannelList() {

        Fragment f = getFragmentManager().findFragmentByTag(ChannelListFragment.TAG);

        if (f instanceof ChannelListFragment) {
            getFragmentManager().popBackStackImmediate(f.getClass().getName(), 0);
        } else {

            ChannelListFragment fragment = ChannelListFragment.newInstance();
            fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
            fragment.setOnClickChannelChangeListener(new OnClickChannelChangeListener() {
                @Override
                public void changeChannel(ChannelsEntity channel) {
                    service.joinChannel(channel);

                }
            });
            fragment.show(getFragmentManager(), ChannelListFragment.TAG);
        }
    }

    public void requestUserList() {
        if (GlobalVars.ChannelId.isEmpty()) {
            Toast.makeText(getActivity(), "채널에 입장해주세요", Toast.LENGTH_SHORT).show();
            return;
        }
        service.openUserInfo();
    }

    void requestIndividual(UserEntity destUser) {
        UserEntity curUser = SharedPreferencesCache.getCurrentUser();
        if (curUser.id == destUser.id) {
            Toast.makeText(getActivity(), "본인입니다", Toast.LENGTH_SHORT).show();
            return;
        }
        service.requestIndividual(destUser);
        String cid = IndividualClass.buildChannelId(curUser.id, destUser.id);

        if (getView().findViewById(R.id.tkBigChannelNameTv) != null)
            ((TextView) getView().findViewById(R.id.tkBigChannelNameTv)).setText(IndividualClass.buildChannelTitle(curUser));
    }


    private void openSoundPicker(){
        if (tkSoundBar == null) return;
        if(tkSoundBar.getVisibility() != View.VISIBLE){
            tkSoundBar.setVisibility(View.VISIBLE);
            volumeHandler.removeCallbacks(volumeRunnable);
            volumeHandler.postDelayed(volumeRunnable, 5000);
        }else{
            volumeHandler.removeCallbacks(volumeRunnable);
            tkSoundBar.setVisibility(View.GONE);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        WsLog.d("onResume");
        getActivity().stopService(new Intent(getActivity(), FloatingButtonService.class));
        clockHandler.post(clockRunnable);
    }

    @Override
    public void onPause() {
        super.onPause();
        getActivity().startService(new Intent(getActivity(), FloatingButtonService.class));
        clockHandler.removeCallbacks(clockRunnable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        micView = null;
        tvMyName = null;
        tkClock = null;
    }

    @Override
    public void onStop() {
        WsLog.d("onStop");
        super.onStop();

    }

    @Override
    public void onDestroy() {
        WsLog.d("onDestroy");
        super.onDestroy();
        if (bound && getActivity() != null) {
            getActivity().unbindService(conn);
            bound = false;
        }

        if (locationHandler != null && locationRunnable != null) {
            locationHandler.removeCallbacks(locationRunnable);
        }

        try {
            unregisterReceivers(myEarphoneReceiver, talkerEarphoneReceiver, stateReceiver, dialogReceiver);
            getActivity().stopService(new Intent(getActivity(), TalkieService.class));
            getActivity().stopService(new Intent(getActivity(), FloatingButtonService.class));
        } catch (Exception e) {
            WsLog.e(e.toString());
        }
        if (onCompleteListener != null) {
            onCompleteListener.onComplete(null);
        }
    }

    @Override
    public void onAttach(Activity activity) {
        super.onAttach(activity);
        final Dialog dialog = CreateProgressDialog.show(activity, null, null);
        new Handler(new Handler.Callback() {
            @Override
            public boolean handleMessage(Message message) {
                ready = true;
                dialog.dismiss();
                return false;
            }
        }).sendEmptyMessageDelayed(0, 2000);

    }
    private Handler locationHandler = new Handler();
    private Runnable locationRunnable;


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ImageLoaderInit.initIfNeeded(getActivity());

        Intent intent = new Intent(getActivity(), TalkieService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getActivity().startForegroundService(intent);
        } else {
            getActivity().startService(intent);
        }
        getActivity().bindService(intent, conn, Context.BIND_AUTO_CREATE);

        registerReceiverInTalkieFragment(stateReceiver, ACTION_STATE);
        registerReceiverInTalkieFragment(myEarphoneReceiver, EARPHONE_STATE);
        registerReceiverInTalkieFragment(talkerEarphoneReceiver, TALKER_EARPHONE_STATE);
        registerReceiverInTalkieFragment(dialogReceiver, DIALOG_STATE);

        if(SharedPreferencesCache.getLastChannel() == null){
            openChannelList();
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        final View view = inflater.inflate(R.layout.fragment_talkie_big, container, false);

        tvMyName = view.findViewById(R.id.tkBigMyNameTv);
        tkSoundBar = view.findViewById(R.id.tkBigSoundBar);
        tkClock = view.findViewById(R.id.tkBigClock);

        bindOnClickListener(view,R.id.tkBigShutdownBt);
        bindOnClickListener(view,R.id.tkBigUsersCounterBt);
        bindOnClickListener(view,R.id.tkBigEmergencyBt);
        bindOnClickListener(view,R.id.tkBigTimeRemainsBt);
        bindOnClickListener(view,R.id.tkBigTimeExtensionBt);
        bindOnClickListener(view,R.id.tkBigMapBt);

        if (view.findViewById(R.id.tkBigBtnShare) != null) {
            view.findViewById(R.id.tkBigBtnShare).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    clickShareBtn();
                }
            });
        }

        Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(this::startForegroundNotification, 3000);

        if (tvMyName != null) tvMyName.setText(Utils.getChannelNickname());

        if (!GlobalVars.ChannelId.isEmpty() && !GlobalVars.ChannelTitle.isEmpty()) {
            if (view.findViewById(R.id.tkBigChannelNameTv) != null)
                ((TextView) view.findViewById(R.id.tkBigChannelNameTv)).setText(GlobalVars.ChannelTitle);
            if (view.findViewById(R.id.tkBigMapUsersCounterBt) != null)
                ((TextView) view.findViewById(R.id.tkBigMapUsersCounterBt)).setText(String.valueOf(GlobalVars.ChannelUserCount));
        }

        LinearLayout layoutMic = view.findViewById(R.id.tkBigLayoutMic);
        if (layoutMic != null) {
            micView = new MicView(getActivity());
            layoutMic.addView(micView);
            layoutMic.setOnTouchListener(this);
            layoutMic.requestFocus();
        }

        setupVolumeControl(view);
        SeekBar volumeSeek = view.findViewById(R.id.tkBigVolumeSeek);
        if (volumeSeek != null) {
            volumeSeek.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            volumeHandler.removeCallbacks(volumeRunnable);
                            break;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            volumeHandler.postDelayed(volumeRunnable, 5000);
                            break;
                    }
                    return false;
                }
            });
        }

        return view;
    }

    private void clickShareBtn() {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View dialogView = inflater.inflate(R.layout.dialog_share, null);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), R.style.TransparentDialogTheme);

        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }

        dialogView.findViewById(R.id.btnShareApp).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Uri uri = getAppLink(v);
                    if (uri == null) return;

                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType("text/plain");
                    shareIntent.putExtra(Intent.EXTRA_TEXT, uri.toString());

                    v.getContext().startActivity(Intent.createChooser(shareIntent, getString(R.string.title_share)));
                } catch (Exception e) {
                    e.printStackTrace();
                }

                dialog.dismiss();
            }
        });

        dialogView.findViewById(R.id.btnCopyLink).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Uri uri = getAppLink(v);
                if (uri == null) return;

                ClipboardManager clipboard = (ClipboardManager) v.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText(getString(R.string.title_share), uri.toString());
                clipboard.setPrimaryClip(clip);

                Toast.makeText(v.getContext(), R.string.msg_copy, Toast.LENGTH_SHORT).show();

                dialog.dismiss();
            }
        });

        dialogView.findViewById(R.id.btnClose).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private void bindOnClickListener(View view, int id) {
        View target = view.findViewById(id);
        if (target != null) {
            target.setOnClickListener(this);
        }
    }

    private void startForegroundNotification() {
        Intent serviceIntent = new Intent(getContext(), ForegroundNotiService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(getContext(), serviceIntent);
        } else {
            getContext().startService(serviceIntent);
        }
    }

    private Uri getAppLink(View v) {

        ChannelsEntity entity = SharedPreferencesCache.getLastChannel();

        if (entity == null) {
            Toast.makeText(v.getContext(), "채널 정보가 없습니다.", Toast.LENGTH_SHORT).show();
            return null;
        }

        return Uri.parse("https://gangguenhee.github.io/land/index.html")
                .buildUpon()
                .appendQueryParameter("id", String.valueOf(entity.id))
                .appendQueryParameter("channel_number", String.valueOf(entity.channel_number))
                .appendQueryParameter("channel_title", entity.channel_title)
                .appendQueryParameter("channel_pw", entity.channel_pw == null ? "" : entity.channel_pw)
                .build();
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        WsLog.i("onActivityCreated");

        setupTrafficCalc();
        startLocationSpeed();
        SppClient.sppInstance().startSppSocket(null);
    }
    private void registerReceiverInTalkieFragment(BroadcastReceiver stateReceiver, String actionState) {
        LocalBroadcastManager.getInstance(getActivity())
                .registerReceiver(stateReceiver, new IntentFilter(actionState));
    }
    private void unregisterReceiverInTalkieFragment(BroadcastReceiver stateReceiver) {
        LocalBroadcastManager.getInstance(getActivity()).unregisterReceiver(stateReceiver);
    }
    private void unregisterReceivers(BroadcastReceiver... broadcastReceivers ){
        for(BroadcastReceiver b : broadcastReceivers){
            unregisterReceiverInTalkieFragment(b);
        }
    }

}