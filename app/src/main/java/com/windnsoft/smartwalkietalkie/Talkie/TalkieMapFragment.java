package com.windnsoft.smartwalkietalkie.Talkie;

import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.HEARING;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.REQUEST;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.TALKING;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.WAIT;
import static com.windnsoft.smartwalkietalkie.Util.Utils.resolveNickname;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.ACTION_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EARPHONE_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_CHANNEL_USER_INFO;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_EMERGENCY_BLINK;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_MY_EARPHONE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_MY_EARPHONE_BT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_MY_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_REMAIN;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_STATE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_ADDRESS;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_NAME;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_PICTURE;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_TALKER_SPEED;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_ID;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_LAT;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_LNG;
import static com.windnsoft.smartwalkietalkie.service.TalkieContract.EXTRA_USER_NAME;

import android.Manifest;
import android.app.AlertDialog;
import android.app.DialogFragment;
import android.app.Fragment;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.gson.Gson;
import com.naver.maps.geometry.LatLng;
import com.naver.maps.map.CameraUpdate;
import com.naver.maps.map.MapView;
import com.naver.maps.map.NaverMap;
import com.naver.maps.map.NaverMapSdk;
import com.naver.maps.map.OnMapReadyCallback;
import com.naver.maps.map.overlay.Marker;
import com.naver.maps.map.overlay.Overlay;
import com.naver.maps.map.overlay.OverlayImage;
import com.nostra13.universalimageloader.core.ImageLoader;
import com.nostra13.universalimageloader.core.listener.SimpleImageLoadingListener;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.ImageLoaderInit;
import com.windnsoft.smartwalkietalkie.Common.LocationSpeed;
import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.Entities.TrafficInfoResponse;
import com.windnsoft.smartwalkietalkie.Entities.UserMarker;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequest;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Units.MicViewInFloating;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;
import com.windnsoft.smartwalkietalkie.Users.UsersInChannelFragment;
import com.windnsoft.smartwalkietalkie.service.TalkieService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.sentry.protocol.User;

public class TalkieMapFragment extends Fragment implements View.OnClickListener, View.OnTouchListener, OnMapReadyCallback {

    private MapView mapView;
    private UserMarker myMarker;
    private NaverMap map;
    private List<Marker> accMarkers = new ArrayList<>();
    private List<UserMarker> userMarkers = new ArrayList<>();
    private Map<Long, Long> lastUserMarkerUpdate = new HashMap<>();
    private long lastMarkerClickTime = 0;
    private long lastRequestUserListClickTime = 0;
    private long lastSendLocationTime = 0;

    public static final String TAG = "MapFragment";

    private TalkieService service;
    private boolean bound;
    private MicViewInFloating micView;
    private String initialRemain;
    private String initialTalkerName;
    private String initialTalkerAddress;
    private boolean isShowProfile = true;
    private boolean isRefreshMode = false;

    private Handler locationHandler = new Handler();
    private Handler accHandler = new Handler();
    private Handler autoRefreshHandler = new Handler();
    private Runnable locationRunnable;
    private Runnable accRunnable;
    private Runnable autoRefreshRunnable = new Runnable() {
        @Override
        public void run() {
            if (service != null && !GlobalVars.ChannelId.isEmpty()) {
                isRefreshMode = true;
                service.openUserInfo();
            }
            autoRefreshHandler.postDelayed(this, 180000); // 3분마다 실행
        }
    };

    private final BroadcastReceiver myEarphoneReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {

            boolean myEar = intent.getBooleanExtra(EXTRA_MY_EARPHONE, false);
            boolean myBt = intent.getBooleanExtra(EXTRA_MY_EARPHONE_BT, false);
            WsLog.d("ble" +myBt +"ear" + myEar);

            ImageView mapEarIconImg = getView().findViewById(R.id.mapEarIconImg);

            setEarphoneImg(myBt, mapEarIconImg, myEar);
        }
    };

    private static void setEarphoneImg(boolean myBt, ImageView mapEarIconImg, boolean myEar) {
        if (myBt) {
            mapEarIconImg.setImageResource(R.drawable.bluetooth);
        } else if(myEar){
            mapEarIconImg.setImageResource(R.drawable.ear);
        }else {
            mapEarIconImg.setImageResource(R.drawable.phone_sound);
        }
    }

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int remain = intent.getIntExtra(EXTRA_REMAIN, -1);

            String s = intent.getStringExtra(EXTRA_STATE);
            String myName = intent.getStringExtra(EXTRA_MY_NAME);
            String talker = intent.getStringExtra(EXTRA_TALKER_NAME);
            String talkerAddress = intent.getStringExtra(EXTRA_TALKER_ADDRESS);
            String spd = intent.getStringExtra(EXTRA_TALKER_SPEED);
            String picUrl = intent.getStringExtra(EXTRA_TALKER_PICTURE);


            List<UserEntity> channelUserInfo = intent.getParcelableArrayListExtra(EXTRA_CHANNEL_USER_INFO);

            if (channelUserInfo != null) {
                if (!isRefreshMode) {
                    UsersInChannelFragment usersInChannelFragment = new UsersInChannelFragment();
                    usersInChannelFragment.setUserList(channelUserInfo);
                    usersInChannelFragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
                    usersInChannelFragment.show(getFragmentManager(), UsersInChannelFragment.TAG);
                } else {
                    for (UserEntity user : channelUserInfo) {
                        if(user.id != SharedPreferencesCache.getCurrentUser().id)
                            updateUserMarker(user.id, user.user_nickname, user.lat, user.lng, user.user_picture);
                    }
                    isRefreshMode = false;
                }
            }

            boolean emerBlink = intent.getBooleanExtra(EXTRA_EMERGENCY_BLINK, false);

            if ("TALKING".equals(s)){
                micView.setState(TALKING, true);
                if(myMarker != null){
                    myMarker.setMarkerColor(UserMarker.MarkerType.Talking);
                    if(isShowProfile && SharedPreferencesCache.getPreference().showAddress){
                        myMarker.showMarker(map);
                    }
                }

            } else if ("HEARING".equals(s)) {
                micView.setState(HEARING, true);
                for (UserMarker userMarker : userMarkers){
                    String markerName = ((TextView)userMarker.getView().findViewById(R.id.markerName)).getText().toString();
                    if(markerName.equals(talker)){
                        WsLog.d(talker);
                        userMarker.setMarkerColor(UserMarker.MarkerType.Talking);
                        userMarker.showMarker(map);
                    }
                }
            } else if ("REQUEST".equals(s))
                micView.setState(REQUEST, true);
            else if ("WAIT".equals(s)){
                micView.setState(WAIT, true);
                if(myMarker != null) {
                    myMarker.setMarkerColor(UserMarker.MarkerType.My);
                    if(isShowProfile && SharedPreferencesCache.getPreference().showAddress){
                        myMarker.showMarker(map);
                    }
                }
                for (UserMarker userMarker : userMarkers){
                    userMarker.setMarkerColor(UserMarker.MarkerType.Other);
                    userMarker.showMarker(map);
                }
            }

            TextView timesRemainBt = getView().findViewById(R.id.mapTimerBtTxt);
            if(remain > -1){
                setReceivedDataInView(timesRemainBt, (remain < 61) ? String.valueOf(remain) : "--");
            }

            TextView talkerTv = getView().findViewById(R.id.mapTalkerTxt);
            TextView addressTv = getView().findViewById(R.id.mapAddressTxt);
            setReceivedDataInView(addressTv, talkerAddress);
            setReceivedDataInView(talkerTv, talker);
            setReceivedDataInView(talkerTv, myName);

            TextView talkerSpeedTv = getView().findViewById(R.id.mapTalkerSpeedTxt);
            CardView talkerSpeedTvCard = getView().findViewById(R.id.mapTalkerSpeedCard);
            if (talkerSpeedTvCard != null && spd != null) {
                talkerSpeedTvCard.setVisibility(spd.isEmpty() ? View.INVISIBLE : View.VISIBLE);
            }
            setReceivedDataInView(talkerSpeedTv, spd);

            TextView tkUsersCounterBt = getView().findViewById(R.id.mapUsersCounterBt);
            setReceivedDataInView(tkUsersCounterBt, ""+ GlobalVars.ChannelUserCount);


//            setReceivedDataInView(getView().findViewById(R.id.tkChannelsBt), channel_button);
//            setReceivedDataInView(getView().findViewById(R.id.tkChannelNameTv), channel_title);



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
                //openChannelList();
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
                if(remain >0){
                    if(remain <= 20){
                        if(micView.getState() == TALKING)
                            getView().findViewById(R.id.mapTimeExtensionBt).setVisibility(View.VISIBLE);
                    }else{
                        getView().findViewById(R.id.mapTimeExtensionBt).setVisibility(View.GONE);
                    }
                }
            }else{
                getView().findViewById(R.id.mapTimeExtensionBt).setVisibility(View.GONE);

            }

        }
    };

    private void updateUserMarker(long userId, String userName, float userLat, float userLng, String picUrl) {
        if(userLng > 0.1f && userLat > 0.1f){
            for(UserMarker userMarker : userMarkers){
                if(userMarker.getId().equals(userId)){
                    setMarkerLocation(userMarker.getMarker(), new LatLng(userLat, userLng));
                    if(isShowProfile){
                        userMarker.showMarker(map);
                    }
                    return;
                }
            }
            UserMarker userMarker = new UserMarker(userId, new Marker(), getLayoutInflater());
            userMarker.setMarkerColor(UserMarker.MarkerType.Other);
            setMarkerName(userMarker, userName, picUrl);
            userMarkers.add(userMarker);
            setMarkerLocation(userMarker.getMarker(), new LatLng(userLat, userLng));
            userMarker.showMarker(map);
        }else{
            userMarkers.removeIf(userMarker -> {
                if (userMarker.getId().equals(userId)) {
                    userMarker.hideMarker();
                    return true;
                }
                return false;
            });
        }
    }

    private final ServiceConnection conn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName n, IBinder b) {
            service = ((TalkieService.LocalBinder) b).getService();
            bound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName n) {
            bound = false;
            service = null;
        }
    };
    private boolean isUseEar;
    private boolean isUseBle;

    public static TalkieMapFragment newInstance(String initialRemain, String initialTalkerName, String initialTalkerAddress,
                                                boolean isUseEar,boolean isUseBle) {
        TalkieMapFragment fragment = new TalkieMapFragment();
        Bundle args = new Bundle();
        args.putString("initialRemain" , initialRemain);
        args.putString("initialTalkerName" , initialTalkerName);
        args.putString("initialTalkerAddress" , initialTalkerAddress);
        args.putBoolean("isUseEar", isUseEar);
        args.putBoolean("isUseBle", isUseBle);

        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = new Intent(getActivity(), TalkieService.class);
        getActivity().bindService(intent, conn, Context.BIND_AUTO_CREATE);
        if (getArguments() != null) {
            initialRemain = getArguments().getString("initialRemain");
            initialTalkerName = getArguments().getString("initialTalkerName");
            initialTalkerAddress = getArguments().getString("initialTalkerAddress");
            isUseEar = getArguments().getBoolean("isUseEar");
            isUseBle = getArguments().getBoolean("isUseBle");
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_map, container, false);
        bindAllInitialData(view);
        bindOnClickListeners(view);

        LinearLayout layoutMic = (LinearLayout) view.findViewById(R.id.btnFloat);
        micView = new MicViewInFloating(view.getContext());
        layoutMic.addView(micView);
        layoutMic.setOnTouchListener(this);
        layoutMic.requestFocus();

        NaverMapSdk.getInstance(view.getContext()).setOnAuthFailedListener(new NaverMapSdk.OnAuthFailedListener() {

            @Override
            public void onAuthFailed(@NonNull NaverMapSdk.AuthFailedException e) {
                Toast.makeText(view.getContext(), e.toString(), Toast.LENGTH_SHORT).show();
            }
        });

        registerReceiverInTalkieFragment(stateReceiver, ACTION_STATE);
        registerReceiverInTalkieFragment(myEarphoneReceiver, EARPHONE_STATE);
        return view;
    }

    private void bindAllInitialData(View view) {
        bindInitialData(view.findViewById(R.id.mapUsersCounterBt), String.valueOf(GlobalVars.ChannelUserCount));
        bindInitialData(view.findViewById(R.id.mapTimerBtTxt), initialRemain);
        bindInitialData(view.findViewById(R.id.mapTalkerTxt), initialTalkerName);
        bindInitialData(view.findViewById(R.id.mapAddressTxt), initialTalkerAddress);
        CardView mapSpeedCard = (CardView) view.findViewById(R.id.mapTalkerSpeedCard);
        if(SharedPreferencesCache.getPreference().showMySpeed)
            mapSpeedCard.setVisibility(View.VISIBLE);
        bindInitialData(view.findViewById(R.id.mapTalkerSpeedTxt), LocationSpeed.getInstance().getSpeed()+" Km/h");
        setEarphoneImg(isUseBle, view.findViewById(R.id.mapEarIconImg), isUseEar);

    }

    private void bindOnClickListeners(View view) {
        bindOnClickListener(view, R.id.mapBackBt);
        bindOnClickListener(view, R.id.mapShutdownBt);
        bindOnClickListener(view, R.id.mapProfileShowBt);
        bindOnClickListener(view, R.id.mapTimeExtensionBt);
        bindOnClickListener(view, R.id.mapEmergencyBt);
        bindOnClickListener(view, R.id.mapUserBt);
        bindOnClickListener(view, R.id.mapRefreshBt);
        bindOnClickListener(view, R.id.mapMenuBt);
    }


    private void bindOnClickListener(View view, int id) {
        if (view.findViewById(id) != null) {
            view.findViewById(id).setOnClickListener(this);
        }
    }
    private void bindInitialData(TextView view, String data){
        view.setText(data);
    }
    private void toggleShowProfile() {
        ImageView view = getView().findViewById(R.id.mapProfileShowImg);
        if (isShowProfile) {
            view.setColorFilter(Color.parseColor("#30000000"));
            view.setImageResource(R.drawable.not_people);
            if(myMarker != null)
                myMarker.getMarker().setMap(null);
            for (UserMarker userMarker : userMarkers)
                userMarker.getMarker().setMap(null);
        } else {
            view.setColorFilter(Color.parseColor("#ffffff"));
            view.setImageResource(R.drawable.people);
            if(myMarker != null && SharedPreferencesCache.getPreference().showAddress)
                myMarker.showMarker(map);

            for (UserMarker userMarker : userMarkers)
                userMarker.showMarker(map);
        }
        isShowProfile = !isShowProfile;
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.mapBackBt:
                getActivity().getFragmentManager().beginTransaction().remove(this).commit();
                break;
            case R.id.mapShutdownBt:
                BaseApplication.destroy();
                break;
            case R.id.mapTimeExtensionBt:
                remainTimeExtension();
                break;
            case R.id.mapEmergencyBt:
                onClickEmergency();
                break;
            case R.id.mapProfileShowBt:
                toggleShowProfile();
                break;
            case R.id.mapUserBt:
                isRefreshMode = false;
                requestUserList();
                break;
            case R.id.mapRefreshBt:
                isRefreshMode = true;
                requestUserList();
                fetchEventInfo();
                break;
            case R.id.mapMenuBt:
                openMapScreenDialog();
                break;
        }
    }

    private void openMapScreenDialog() {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View dialogView = inflater.inflate(R.layout.dialog_window, null);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }

        dialogView.findViewById(R.id.btnMainScreen).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openTalkieFragment();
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

    private void openTalkieFragment() {
        SharedPreferencesCache.setLastUsedScreen("Normal");
        getActivity().getFragmentManager().popBackStack(null, android.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
        TalkieFragment fragment = new TalkieFragment();
        getActivity().getFragmentManager().beginTransaction()
                .replace(R.id.container_main, fragment)
                .commit();
    }

    private void openTalkieBigFragment() {
        SharedPreferencesCache.setLastUsedScreen("Big");
        getActivity().getFragmentManager().popBackStack(null, android.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
        TalkieBigFragment fragment = new TalkieBigFragment();
        getActivity().getFragmentManager().beginTransaction()
                .replace(R.id.container_main, fragment)
                .commit();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        unregisterReceivers(stateReceiver, myEarphoneReceiver);
        mapView.onDestroy();
        if (onCompleteListener != null) {
            onCompleteListener.onComplete(null);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        unregisterReceivers(stateReceiver);
        if (bound) {
            getActivity().unbindService(conn);
            bound = false;
        }
        if (locationHandler != null && locationRunnable != null) {
            locationHandler.removeCallbacks(locationRunnable);
        }
        if (accHandler != null && accRunnable != null) {
            accHandler.removeCallbacks(accRunnable);
        }
        if (autoRefreshHandler != null && autoRefreshRunnable != null) {
            autoRefreshHandler.removeCallbacks(autoRefreshRunnable);
        }

    }

    @Override
    public boolean onTouch(View v, MotionEvent event) {
        if (v.getId() == R.id.btnFloat && service != null) {
            service.onPttEvent(event.getAction());
            return true;
        }
        return false;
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

    private void setReceivedDataInView(TextView view, String data){
        if (view != null && data != null){

            if(!view.getText().equals(data)){
                view.setText(data);
            }
        }
    }
    private void remainTimeExtension(){
        getView().findViewById(R.id.mapTimeExtensionBt).setVisibility(View.INVISIBLE);
        service.remainTimeExtension();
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

    public void requestUserList() {
        if (System.currentTimeMillis() - lastMarkerClickTime < 300) {
            return;
        }
        lastMarkerClickTime = System.currentTimeMillis();

        if (GlobalVars.ChannelId.isEmpty()) {
            Toast.makeText(getActivity(), "채널에 입장해주세요", Toast.LENGTH_SHORT).show();
            return;
        }
        service.openUserInfo();
    }

    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mapView = view.findViewById(R.id.map_view);
        mapView.onCreate(savedInstanceState);

        mapView.getMapAsync(this);

        startLocationSpeed();
    }

    @Override
    public void onStart() {
        super.onStart();
        mapView.onStart();
    }
    @Override
    public void onResume() {
        super.onResume();
        mapView.onResume();
        if (accRunnable != null) {
            accHandler.removeCallbacks(accRunnable);
            accHandler.post(accRunnable);
        }
        startAutoRefresh();
    }

    @Override
    public void onPause() {
        super.onPause();
        mapView.onPause();
        if (accRunnable != null) {
            accHandler.removeCallbacks(accRunnable);
        }
        stopAutoRefresh();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        mapView.onSaveInstanceState(outState);
    }

    @Override
    public void onStop() {
        super.onStop();
        mapView.onStop();
    }


    @Override
    public void onLowMemory() {
        super.onLowMemory();
        mapView.onLowMemory();
    }

    private float lastLat = -1f;
    private float lastLng = -1f;

    @Override
    public void onMapReady(@NonNull NaverMap naverMap) {
        double lat = 36.34;
        double lng = 127.77;
        map = naverMap;

        // NaverMap SDK does not support custom TileOverlays like Google Maps.
        // Instead, we enable the built-in traffic layer.
        map.setLayerGroupEnabled(NaverMap.LAYER_GROUP_TRAFFIC, true);

        Location lastLoc = LocationSpeed.getInstance().getLastLocation();
        if(lastLoc != null) {
            lat = lastLoc.getLatitude();
            lng = lastLoc.getLongitude();
        }

        CameraUpdate cameraUpdate = CameraUpdate.scrollTo(new LatLng(lat, lng));
        CameraUpdate cameraZoomUpdate = CameraUpdate.zoomTo(6.5f);
        map.moveCamera(cameraUpdate);
        map.moveCamera(cameraZoomUpdate);
        myMarker = new UserMarker(0L, new Marker(), getLayoutInflater());
        if(SharedPreferencesCache.getPreference().showAddress)
            setUserMarker(myMarker.getMarker(),map,new LatLng(lat,lng));

        locationRunnable = new Runnable() {
            @Override
            public void run() {
                Location loc = LocationSpeed.getInstance().getLastLocation();
                if(loc != null){
                    try {
                        if(myMarker != null){
                            setMarkerLocation(myMarker.getMarker(), new LatLng(loc.getLatitude(), loc.getLongitude()));
                        }
                        if(service != null && SharedPreferencesCache.getPreference().showAddress){
                            long currentTime = System.currentTimeMillis();
                            if (currentTime - lastSendLocationTime >= 30000) {
                                if (lastLat != (float) loc.getLatitude() || lastLng != (float) loc.getLongitude()) {
                                    service.sendLocationData((float) loc.getLatitude(), (float) loc.getLongitude());
                                    lastLat = (float) loc.getLatitude();
                                    lastLng = (float) loc.getLongitude();
                                    lastSendLocationTime = currentTime;
                                }
                            }
                        }

                        WsLog.d(loc.toString());
                    }catch (Exception e){
                        WsLog.e(e.toString());
                    }

                }
                locationHandler.postDelayed(this, 1000);
            }
        };
        locationHandler.post(locationRunnable);
        accRunnable = new Runnable() {
            @Override
            public void run() {
                fetchEventInfo();
                accHandler.postDelayed(this, 180000);
            }
        };
        isRefreshMode = true;
        service.openUserInfo();
        if (isResumed()) {
            accHandler.post(accRunnable);
        }
    }
    private void setMarker(Marker marker,NaverMap naverMap,LatLng latLng){
        marker.setPosition(latLng);
        marker.setMap(naverMap);
    }
    private void setUserMarker(Marker marker,NaverMap naverMap,LatLng latLng){
        setMarker(marker,naverMap,latLng);
        setMarkerName(myMarker, resolveNickname(), SharedPreferencesCache.getCurrentUser().user_picture);
    }

    private void setAccMarker(Marker marker,TrafficInfoResponse.Item item){
        setMarker(marker, map,  new LatLng(Float.parseFloat(item.coordY), Float.parseFloat(item.coordX)));
        View markerView = getLayoutInflater().inflate(R.layout.marker_acc, null);
        marker.setIcon(OverlayImage.fromView(markerView));
        marker.setOnClickListener(new Overlay.OnClickListener() {
            @Override
            public boolean onClick(@NonNull Overlay overlay) {
                if (System.currentTimeMillis() - lastMarkerClickTime < 300) {
                    return true;
                }
                lastMarkerClickTime = System.currentTimeMillis();

                AccDialogFragment fragment = AccDialogFragment.newInstance(item);
                fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
                fragment.show(getFragmentManager(), AccDialogFragment.TAG);

                return false;
            }
        });
    }

    private void setMarkerLocation(Marker marker,LatLng latLng){
        marker.setPosition(latLng);
    }
    private void setMarkerName(UserMarker marker, String name,String img ){
        TextView textView = marker.getView().findViewById(R.id.markerName);
        textView.setText(name);
        ImageLoaderInit.initIfNeeded(getActivity());
        ImageLoader.getInstance().loadImage(GlobalVars.GetUserPictureFullPath(img), new SimpleImageLoadingListener() {
            @Override
            public void onLoadingComplete(String imageUri, View v, Bitmap loadedImage) {
                super.onLoadingComplete(imageUri, v, loadedImage);
                if (loadedImage != null) {
                    RoundedBitmapDrawable roundedBitmapDrawable = RoundedBitmapDrawableFactory.create(getResources(), loadedImage);
                    roundedBitmapDrawable.setCircular(true);
                    ((ImageView)marker.getView().findViewById(R.id.markerImg)).setImageDrawable(roundedBitmapDrawable);
                    marker.getMarker().setIcon(OverlayImage.fromView(marker.getView()));
                }
            }
        });


        marker.getMarker().setIcon(OverlayImage.fromView(marker.getView()));
    }

    private void fetchEventInfo() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // getType=json 변경
                    String url = "https://openapi.its.go.kr:9443/eventInfo?apiKey=75b28451d91142cea2d3476123832507&type=all&eventType=acc&getType=json";
                    HttpRequest request = HttpRequest.get(url).trustAllCerts().trustAllHosts();

                    if (request.ok()) {
                        String body = request.body();
                        WsLog.d("API Body: " + body);

                        Gson gson = new Gson();
                        TrafficInfoResponse response = gson.fromJson(body, TrafficInfoResponse.class);

                        if (response != null && response.body != null && response.body.items != null) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        for (Marker marker : accMarkers) {
                                            marker.setMap(null);
                                        }
                                        accMarkers.clear();

                                        for (TrafficInfoResponse.Item item : response.body.items) {
                                            WsLog.w("Traffic Info: " + item.eventType + " / " + item.roadName + " / " + item.message);
                                            Marker marker = new Marker();
                                            setAccMarker(marker, item);
                                            accMarkers.add(marker);
                                        }
                                    }
                                });
                            }
                        }
                    } else {
                        WsLog.e("API Request Failed: " + request.code());
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private void fetchTrafficInfo() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // getType=json 변경
                    String url = "https://openapi.its.go.kr:9443/trafficInfo?apiKey=75b28451d91142cea2d3476123832507&type=all&routeNo=all&drcType=all&minX=124.800000&maxX=131.890000&minY=33.300000&maxY=43.100000&getType=json";
                    HttpRequest request = HttpRequest.get(url).trustAllCerts().trustAllHosts();

                    if (request.ok()) {
                        String body = request.body();
                        WsLog.d("API Body: " + body);

                        Gson gson = new Gson();
                        TrafficInfoResponse response = gson.fromJson(body, TrafficInfoResponse.class);

                        if (response != null && response.body != null && response.body.items != null) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        for (TrafficInfoResponse.Item item : response.body.items) {
                                            WsLog.w("Traffic Info: " + item.eventType + " / " + item.roadName + " / " + item.message);
                                            setAccMarker(new Marker(), item);
                                        }
                                    }
                                });
                            }
                        }
                    } else {
                        WsLog.e("API Request Failed: " + request.code());
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }
    final int RequestPermission = 48;

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == RequestPermission) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationSpeed();
            }
        }
    }

    private void startLocationSpeed() {
        if (getActivity() == null)
            return;
        if (ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION}, RequestPermission);
            }
            return;
        }

        final PreferenceEntity pref = SharedPreferencesCache.getPreference();
        LocationManager locationManager = (LocationManager) getActivity().getSystemService(Context.LOCATION_SERVICE);

        final LocationSpeed locationSpeed = LocationSpeed.getInstance();
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 10, locationSpeed);
        if (getView() != null && micView.getState() != HEARING) {
            final TextView mySpeedTxt = (TextView) getView().findViewById(R.id.mapTalkerSpeedTxt);
            if (pref.showMySpeed) {
                if (mySpeedTxt.getText().toString().equals(""))
                    mySpeedTxt.setText("0 Km/h");
            } else {
                mySpeedTxt.setText("속도표시OFF");
            }
        }
        
        locationSpeed.setOnChangeSpeedListener(new LocationSpeed.OnChangeSpeedListener() {
            @Override
            public void onChangeSpeed(int speed) {
                if (getView() != null && micView.getState() != HEARING) {
                    CardView mapSpeedCard = (CardView) getView().findViewById(R.id.mapTalkerSpeedCard);
                    TextView mySpeedTxt = (TextView) getView().findViewById(R.id.mapTalkerSpeedTxt);
                    if (pref.showMySpeed) {
                        if (mySpeedTxt != null){
                            mapSpeedCard.setVisibility(View.VISIBLE);
                            mySpeedTxt.setText(speed + " Km/h");
                        }
                    }else{
                        mapSpeedCard.setVisibility(View.VISIBLE);
                        mySpeedTxt.setText("속도표시OFF");
                    }
                }
            }
        });
        locationSpeed.start();
    }

    void stopLocationSpeed() {
        if (getView() != null) {
            TextView speedTv = (TextView) getView().findViewById(R.id.tkMySpeedTxt);
            if (speedTv != null)
                speedTv.setText("");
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

    private void startAutoRefresh() {
        if (autoRefreshHandler != null && autoRefreshRunnable != null) {
            autoRefreshHandler.removeCallbacks(autoRefreshRunnable);
            autoRefreshHandler.postDelayed(autoRefreshRunnable, 180000);
        }
    }

    private void stopAutoRefresh() {
        if (autoRefreshHandler != null && autoRefreshRunnable != null) {
            autoRefreshHandler.removeCallbacks(autoRefreshRunnable);
        }
    }

    private OnCompleteListener onCompleteListener;
    public TalkieMapFragment setOnCompleteListener(OnCompleteListener onCompleteListener) {
        this.onCompleteListener = onCompleteListener;
        return this;
    }
}
