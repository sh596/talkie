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
import android.location.Location;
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

import com.naver.maps.geometry.LatLng;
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

public class TalkieFragment extends Fragment implements View.OnClickListener, View.OnTouchListener {
    final int RequestPermission = 48;
    MicView micView;

    private TalkieService service;
    private boolean bound = false;
    private TextView tvMyName;
    private LinearLayout tkTrafficTipBt;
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

            TextView talkerEarPhoneTv = getView().findViewById(R.id.tkTalkerEarphoneTxt);
            ImageView talkerBTImage = getView().findViewById(R.id.tkTalkerBluetoothImg);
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
            boolean myEar = intent.getBooleanExtra(EXTRA_MY_EARPHONE, false);
            boolean myBt = intent.getBooleanExtra(EXTRA_MY_EARPHONE_BT, false);

            TextView earPhoneTv = getView().findViewById(R.id.tkMyEarphoneTxt);
            ImageView earphoneBTImage = getView().findViewById(R.id.tkBluetoothImg);

            if (earphoneBTImage != null) {
                if (myBt ) {
                    earphoneBTImage.setVisibility(View.VISIBLE);
                } else {
                    earphoneBTImage.setVisibility(View.GONE);
                }
            }
            if (earPhoneTv != null) {
                if (myEar) {
                    earPhoneTv.setVisibility(View.VISIBLE);
                } else {
                    earPhoneTv.setVisibility(View.GONE);
                }
            }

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
            String channel_button = intent.getStringExtra(EXTRA_CHANNEL_BUTTON);
            String picUrl = intent.getStringExtra(EXTRA_TALKER_PICTURE);

            List<UserEntity> channelUserInfo = intent.getParcelableArrayListExtra(EXTRA_CHANNEL_USER_INFO);
            List<UserEntity> individualUserInfo = intent.getParcelableArrayListExtra(EXTRA_INDIVIDUAL_USER_INFO);

            boolean emerBlink = intent.getBooleanExtra(EXTRA_EMERGENCY_BLINK, false);

            getView().findViewById(R.id.tkCallerInfoLL).setVisibility(View.GONE);
            if ("TALKING".equals(s))
                micView.setState(TALKING, true);
            else if ("HEARING".equals(s)) {
                micView.setState(HEARING, true);
                getView().findViewById(R.id.tkCallerInfoLL).setVisibility(View.VISIBLE);
            } else if ("REQUEST".equals(s))
                micView.setState(REQUEST, true);
            else if ("WAIT".equals(s))
                micView.setState(WAIT, true);

            Button timesRemainBt = getView().findViewById(R.id.tkTimeRemainsBt);
            if(remain > -1){
                setReceivedDataInView(timesRemainBt, (remain < 61) ? String.valueOf(remain) : "--");
            }

            TextView talkerTv = getView().findViewById(R.id.tkTalkerName);
            TextView talkerAddressTv = getView().findViewById(R.id.tkTalkerAddress);

            setReceivedDataInView(talkerAddressTv, talkerAddress);
            setReceivedDataInView(talkerTv, talker);
            setReceivedDataInView(talkerTv, myName);

            TextView talkerSpeedTv = getView().findViewById(R.id.tkTalkerSpeedTxt);
            if (talkerSpeedTv != null && spd != null){
                talkerSpeedTv.setVisibility(spd.isEmpty() ? View.INVISIBLE : View.VISIBLE);
            }
            setReceivedDataInView(talkerSpeedTv, spd);


            Button tkUsersCounterBt = getView().findViewById(R.id.tkUsersCounterBt);
            if (chus > -1){
                GlobalVars.ChannelUserCount = chus;
                setReceivedDataInView(tkUsersCounterBt, "접속자:" + chus);
            }

//            setReceivedDataInView(getView().findViewById(R.id.tkChannelsBt), channel_button);
            setReceivedDataInView(getView().findViewById(R.id.tkChannelNameTv), channel_title);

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
                        if(micView.getState() == TALKING)
                            getView().findViewById(R.id.tkTimeExtensionBt).setVisibility(View.VISIBLE);
                    } else{
                        getView().findViewById(R.id.tkTimeExtensionBt).setVisibility(View.GONE);
                    }
                }
            }else{
                getView().findViewById(R.id.tkTimeExtensionBt).setVisibility(View.GONE);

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
            case R.id.tkChannelsBt:
                openChannelList();
                break;
            case R.id.tkShutdownBt:
                BaseApplication.destroy();
                break;
            case R.id.tkIndividualChannelBt:
                requestIndividualUserList();
                break;
            case R.id.tkCallSmsBt:
                openCallSmsFragment();
                break;

            case R.id.tkBusLinkBt:
                WsUtils.runExternalAppOrMarket(getActivity(), GlobalVars.TBusPackageName);
                break;
            case R.id.tkCreateChannelBt:
                onClickChannelCreate();
                break;
            /*case R.id.tkTripBt:
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse("https://onesto.re/0000776638"));
                getActivity().startActivity(intent);
                break;*/
            case R.id.tkEmergencyBt:
                onClickEmergency();
                break;
            case R.id.tkPreferenceBt:
                openPreferenceFragment();
                break;
            case R.id.tkShopBt:
                openShopFragment();
                break;
            case R.id.tkShowSound:
                openSoundPicker();
                break;
            case R.id.tkTrafficTipBtn:
                openTrafficTipFragment();
                break;

            case R.id.tkUsersCounterBt:
                requestUserList();
                break;
            case R.id.tkTimeRemainsBt:
                break;
            case R.id.tkTimeExtensionBt:
                remainTimeExtension();
                break;
            case R.id.tkMapBt:
                openMapScreenDialog();
                break;
        }
    }

    private void remainTimeExtension(){
        getView().findViewById(R.id.tkTimeExtensionBt).setVisibility(View.INVISIBLE);
        service.remainTimeExtension();
    }


    @Override
    public boolean onTouch(View v, MotionEvent motionEvent) {
        if (v.getId() == R.id.tkLayoutMic && service != null) {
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

    private void onClickChannelCreate() {
        UserEntity user = SharedPreferencesCache.getCurrentUser();
        if (user.nochannel) {
            AlertDialog.Builder alert = new AlertDialog.Builder(getActivity());
            alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    dialog.dismiss();
                }
            });
            alert.setMessage("권한이 없습니다.");
            alert.show();
            return;
        }

        ChannelCreationFragment fragment = ChannelCreationFragment.newInstance();
        fragment.setOnCompleteLister(new OnClickChannelChangeListener() {
            @Override
            public void changeChannel(ChannelsEntity channel) {
                joinChannel(channel);

            }
        });
        fragment.show(getFragmentManager(), ChannelCreationFragment.TAG);

    }

    public void joinChannel(final ChannelsEntity channel) {
        service.joinChannel(channel);
    }

    void setupTrafficCalc() {
        final WsTraffic traffic = new WsTraffic(getActivity());
        final TextView trafficTx = (TextView) getView().findViewById(R.id.tkTrafficTx);
        if (trafficHandler == null) {
            trafficHandler = new Handler(new Handler.Callback() {
                @Override
                public boolean handleMessage(Message message) {
                    String amount = Math.round(traffic.getCalcTrafficBytes() / 1024) + "KB";
                    trafficTx.setText(amount);
                    trafficHandler.sendEmptyMessageDelayed(1, 1000);

                    return false;
                }
            });
        }
        if (!trafficHandler.hasMessages(1))
            trafficHandler.sendEmptyMessageDelayed(1, 1000);
    }



    void setupVolumeControl(View view) {
        VolumeClass.getInstance().setup(getActivity(), view.findViewById(R.id.tkVolumeSeek));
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
        if (getView() != null) {
            final TextView mySpeedTxt = (TextView) getView().findViewById(R.id.tkMySpeedTxt);
            if (pref.showMySpeed) {
                if (mySpeedTxt.getText().toString().equals("속도표시OFF") || mySpeedTxt.getText().toString().equals(""))
                    mySpeedTxt.setText("0 Km/h");
            } else {
                mySpeedTxt.setText("속도표시OFF");
            }
        }
        
        locationSpeed.setOnChangeSpeedListener(new LocationSpeed.OnChangeSpeedListener() {
            @Override
            public void onChangeSpeed(int speed) {
                if (getView() != null) {
                    if (pref.showMySpeed) {
                        TextView mySpeedTxt = (TextView) getView().findViewById(R.id.tkMySpeedTxt);
                        if (mySpeedTxt != null)
                            mySpeedTxt.setText(speed + " Km/h");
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
            TextView speedTv = (TextView) getView().findViewById(R.id.tkMySpeedTxt);
            if (speedTv != null)
                speedTv.setText("속도표시OFF");
            if (micView.getState() != HEARING && !SharedPreferencesCache.getPreference().showAddress) {
                String address = "";
                TextView tkTalkerTxt = ((TextView) getView().findViewById(R.id.tkTalkerAddress));
                if(!tkTalkerTxt.getText().equals(address)){
                    tkTalkerTxt.setText(address);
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

    private void openPreferenceFragment() {

        PreferenceFragment preferenceFragment = PreferenceFragment.newInstance().setOnCompleteListener(new OnCompleteListener() {
            @Override
            public void onComplete(Object obj) {
                PreferenceEntity pref = SharedPreferencesCache.getPreference();
                if (pref.showMySpeed || pref.showAddress)
                    startLocationSpeed();
                else
                    stopLocationSpeed();

                if(!pref.showAddress){
                    service.sendLocationData(0.0f,0.0f);
                }

                UserEntity user = SharedPreferencesCache.getCurrentUser();
                if (getView() != null) {
                    String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
                    if (nickname.isEmpty())
                        nickname = user.user_nickname;
                    ((TextView) getView().findViewById(R.id.tkTalkerName)).setText(nickname);
                    ((TextView) getView().findViewById(R.id.tkTalkerAddress)).setText(pref.showAddress ? LocationSpeed.getInstance().getAddress(): "위치정보 표시 OFF");
                }
                tkTrafficTipBt.setVisibility(SharedPreferencesCache.getPreference().showTrafficTip ? View.VISIBLE : View.GONE);

            }
        });
        getFragmentManager().beginTransaction().add(R.id.container_main, preferenceFragment).addToBackStack(null).commit();

    }

    private void openMapFragment(){
        stopLocationSpeed();
        Button remainText = getView().findViewById(R.id.tkTimeRemainsBt);
        TextView talkerText = getView().findViewById(R.id.tkTalkerName);
        TextView addressText = getView().findViewById(R.id.tkTalkerAddress);
        TextView earTxt = getView().findViewById(R.id.tkMyEarphoneTxt);
        ImageView btTxt = getView().findViewById(R.id.tkBluetoothImg);

        TalkieMapFragment talkieMapFragment = TalkieMapFragment.newInstance(
                remainText.getText().toString(),
                talkerText.getText().toString(),
                addressText.getText().toString(),
                earTxt.getVisibility() == View.VISIBLE,
                btTxt.getVisibility() == View.VISIBLE
        ).setOnCompleteListener(new OnCompleteListener() {
            @Override
            public void onComplete(Object obj) {
                startLocationSpeed();
            }
        });
        getFragmentManager().beginTransaction().add(R.id.container_main, talkieMapFragment).addToBackStack(null).commit();
    }

    private void openTalkieBigFragment() {
        stopLocationSpeed();
        TalkieBigFragment fragment = new TalkieBigFragment();
        fragment.setOnCompleteListener(new OnCompleteListener() {
            @Override
            public void onComplete(Object obj) {
                startLocationSpeed();
            }
        });
        getFragmentManager().beginTransaction()
                .hide(TalkieFragment.this)
                .add(R.id.container_main, fragment)
                .addToBackStack(null)
                .commit();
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
                dialog.dismiss();
            }
        });

        dialogView.findViewById(R.id.btnBigScreen).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openTalkieBigFragment();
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

    private void openCallSmsFragment() {
        if (GlobalVars.ChannelId.isEmpty() || GlobalVars.ChannelTitle == null || GlobalVars.ChannelTitle.equals("")) {
            AlertDialog.Builder alert = new AlertDialog.Builder(getActivity());
            alert.setMessage("채널에 입장한 후에 사용할 수 있습니다.");
            alert.show();
            return;
        }

        HttpRequestParams params = HttpRequestParams.getInstance()
                .buildUrl("http", "kghparnter.com", "SmartelWebapp/api/v1/registrants")
                .addParam("cid", GlobalVars.ChannelId)
                .setMethods(HttpRequestParams.Methods.Get);
        
        HttpRequestAsync.excute(params, new HttpRequestAsync.OnCompleteListener() {
            @Override
            public void onSuccess(String result) {
                try {
                    JSONObject json = new JSONObject(result);
                    if (json.getInt("code") == 200) {
                        JSONArray msg = json.getJSONArray("msg");
                        List<PhonebookReader.Member> list = new ArrayList<>();
                        for (int i = 0; i < msg.length(); i++) {
                            JSONObject obj = msg.getJSONObject(i);
                            PhonebookReader.Member member = new PhonebookReader.Member();
                            member.id = obj.optInt("id");
                            member.name = obj.optString("user_nickname");
                            member.mobilePhone = obj.optString("user_phone_number");
                            list.add(member);
                        }

                        Fragment f = getFragmentManager().findFragmentByTag(CallSmsListFragment.TAG);
                        if (f instanceof CallSmsListFragment) {
                            getFragmentManager().popBackStackImmediate(f.getClass().getName(), 0);
                        } else {
                            CallSmsListFragment fragment = CallSmsListFragment.newInstance();
                            fragment.setMemberList(list);
                            fragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
                            fragment.show(getFragmentManager(), CallSmsListFragment.TAG);
                        }
                    } else {
                        Toast.makeText(getActivity(), "Failed to load list", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(getActivity(), "Error parsing list", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFail(String result) {
                Toast.makeText(getActivity(), "Network Error", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(int code, String result) {
                Toast.makeText(getActivity(), "Server Error: " + code, Toast.LENGTH_SHORT).show();
            }
        });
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
                    joinChannel(channel);

                }
            });
            fragment.setOnClickCreateChannelListener(new OnClickCreateChannelListener() {
                @Override
                public void createChannel() {
                    onClickChannelCreate();
                }
            });
            fragment.setOnClickCallSmsListener(new OnClickCallSmsListener() {
                @Override
                public void callSms() {
                    openCallSmsFragment();
                }
            });
            fragment.setOnClickShareListener(new OnClickShareListener() {
                @Override
                public void share() {
                    clickShareBtn();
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

    void requestIndividualUserList() {
        if (GlobalVars.ChannelId.isEmpty()) {
            Toast.makeText(getActivity(), "채널에 입장해주세요", Toast.LENGTH_SHORT).show();
            return;
        }
        service.openIndividualUser();
    }

    void requestIndividual(UserEntity destUser) {
        UserEntity curUser = SharedPreferencesCache.getCurrentUser();
        if (curUser.id == destUser.id) {
            Toast.makeText(getActivity(), "본인입니다", Toast.LENGTH_SHORT).show();
            return;
        }
        service.requestIndividual(destUser);
        String cid = IndividualClass.buildChannelId(curUser.id, destUser.id);

        ((TextView) getView().findViewById(R.id.tkChannelNameTv)).setText(IndividualClass.buildChannelTitle(curUser));
        ((TextView) getView().findViewById(R.id.tkUsersCounterBt)).setText("");
    }

    private void openShopFragment() {
        ShopFragment fragment = ShopFragment.newInstance();
        fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        fragment.show(getFragmentManager(), ShopFragment.TAG);
    }

    private void openSoundPicker(){
        if(tkSoundBar.getVisibility() != View.VISIBLE){
            tkSoundBar.setVisibility(View.VISIBLE);
            volumeHandler.removeCallbacks(volumeRunnable);
            volumeHandler.postDelayed(volumeRunnable, 5000);
        }else{
            volumeHandler.removeCallbacks(volumeRunnable);
            tkSoundBar.setVisibility(View.GONE);
        }
    }

    private void openTrafficTipFragment(){
        TrafficTipFragment fragment = TrafficTipFragment.newInstance();
        fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        fragment.show(getFragmentManager(), TrafficTipFragment.TAG);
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
        final View view = inflater.inflate(R.layout.fragment_talkie, container, false);

        tvMyName = view.findViewById(R.id.tkMyNameTv);
        tkSoundBar = view.findViewById(R.id.tkSoundBar);
        tkTrafficTipBt = view.findViewById(R.id.tkTrafficTipBtn);
        tkClock = view.findViewById(R.id.tkClock);

        bindOnClickListener(view,R.id.tkChannelsBt);
        bindOnClickListener(view,R.id.tkCallSmsBt);
        bindOnClickListener(view,R.id.tkShutdownBt);
//        bindOnClickListener(view,R.id.tkTripBt);
        bindOnClickListener(view,R.id.tkBusLinkBt);
        bindOnClickListener(view,R.id.tkCreateChannelBt);
        bindOnClickListener(view,R.id.tkUsersCounterBt);
        bindOnClickListener(view,R.id.tkEmergencyBt);
        bindOnClickListener(view,R.id.tkPreferenceBt);
        bindOnClickListener(view,R.id.tkTimeRemainsBt);
        bindOnClickListener(view,R.id.tkTimeExtensionBt);
        bindOnClickListener(view,R.id.tkMapBt);
        bindOnClickListener(view,R.id.tkIndividualChannelBt);
        bindOnClickListener(view,R.id.tkShopBt);
        bindOnClickListener(view,R.id.tkShowSound);
        bindOnClickListener(view,R.id.tkTrafficTipBtn);

        view.findViewById(R.id.tkTrafficTipBtn).setVisibility(SharedPreferencesCache.getPreference().showTrafficTip ? View.VISIBLE : View.GONE);

        view.findViewById(R.id.btnShare).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                clickShareBtn();
            }
        });

        Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(this::startForegroundNotification, 3000);

        if (tvMyName != null) tvMyName.setText(Utils.getChannelNickname());

        if (!GlobalVars.ChannelId.isEmpty() && !GlobalVars.ChannelTitle.isEmpty()) {
            ((TextView) view.findViewById(R.id.tkChannelNameTv)).setText(GlobalVars.ChannelTitle);
            ((Button) view.findViewById(R.id.tkUsersCounterBt)).setText("접속자:"+GlobalVars.ChannelUserCount);
        }

        LinearLayout layoutMic = view.findViewById(R.id.tkLayoutMic);
        micView = new MicView(getActivity());
        layoutMic.addView(micView);
        layoutMic.setOnTouchListener(this);
        layoutMic.requestFocus();

        setupVolumeControl(view);
        SeekBar volumeSeek = view.findViewById(R.id.tkVolumeSeek);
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
        view.findViewById(id).setOnClickListener(this);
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