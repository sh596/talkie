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
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import android.provider.Settings;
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

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.stream.JsonReader;
import com.nostra13.universalimageloader.core.ImageLoader;
import com.nostra13.universalimageloader.core.listener.SimpleImageLoadingListener;
import com.windnsoft.smartwalkietalkie.Bluetooth.BluetoothManager;
import com.windnsoft.smartwalkietalkie.Bluetooth.SppClient;
import com.windnsoft.smartwalkietalkie.CallSms.CallSmsListFragment;
import com.windnsoft.smartwalkietalkie.Channels.ChannelCreationFragment;
import com.windnsoft.smartwalkietalkie.Channels.ChannelListFragment;
import com.windnsoft.smartwalkietalkie.Channels.ChannelsEntity;
import com.windnsoft.smartwalkietalkie.Channels.OnClickChannelChangeListener;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.BeepSoundOperator;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.ImageLoaderInit;
import com.windnsoft.smartwalkietalkie.Common.LocationSpeed;
import com.windnsoft.smartwalkietalkie.Common.MediaButtonIntentReceiver;
import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Common.TTSClass;
import com.windnsoft.smartwalkietalkie.Common.VolumeClass;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.General.CreateProgressDialog;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.General.WsTraffic;
import com.windnsoft.smartwalkietalkie.General.WsUtils;
import com.windnsoft.smartwalkietalkie.Individual.IndividualClass;
import com.windnsoft.smartwalkietalkie.Individual.IndividualFragment;
import com.windnsoft.smartwalkietalkie.Individual.OnClickIndividualUserListener;
import com.windnsoft.smartwalkietalkie.MediaControl.AACRecorder;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Receiver.EarphoneIntentReceiver;
import com.windnsoft.smartwalkietalkie.Receiver.NetworkStateReceiver;
import com.windnsoft.smartwalkietalkie.Receiver.WtCallReceiver;
import com.windnsoft.smartwalkietalkie.SocketControl.OnOpeaterListener;
import com.windnsoft.smartwalkietalkie.SocketControl.OperaterCode;
import com.windnsoft.smartwalkietalkie.SocketControl.OperatorEntity;
import com.windnsoft.smartwalkietalkie.Units.MicView;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;
import com.windnsoft.smartwalkietalkie.Users.UsersInChannelFragment;
import com.windnsoft.smartwalkietalkie.service.FloatingButtonService;
import com.windnsoft.smartwalkietalkie.service.FloatingService;
import com.windnsoft.smartwalkietalkie.service.ForegroundNotiService;
import com.windnsoft.smartwalkietalkie.service.TalkieService;

import java.io.IOException;
import java.io.StringReader;
import java.net.Socket;
import java.util.List;
import java.util.Objects;

import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.buildOpStr;
import static com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl.socketInstence;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.HEARING;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.REQUEST;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.TALKING;
import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.WAIT;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class TalkieFragment extends Fragment implements View.OnClickListener, View.OnTouchListener {
    final int RequestPermission = 48;
    MicView micView;
    private boolean isPaused = false;

    private TalkieService service;
    private boolean bound;
    private TextView tvTalker;
    private TextView tvTalkerSpeed;
    private TextView tvChannelName;
    private TextView tvMyName;
    private Button btRemain;
    private final ServiceConnection conn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder ib) {
            service = ((TalkieService.LocalBinder) ib).getService();
            bound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            bound = false;
            service = null;
        }
    };
    private final BroadcastReceiver talkerEarphoneReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {

            boolean talkerEar = intent.getBooleanExtra(TalkieService.EXTRA_TALKER_EARPHONE, false);
            boolean talkerBt = intent.getBooleanExtra(TalkieService.EXTRA_TALKER_EARPHONE_BT, false);

            TextView talkerEarPhoneTv = getView().findViewById(R.id.tkTalkerEarphoneTxt);
            ImageView talkerBTImage = getView().findViewById(R.id.tkTalkerBluetoothImg);
            if (talkerBTImage != null) {
                if (talkerBt) {
                    talkerBTImage.setVisibility(View.VISIBLE);
                } else {
                    talkerBTImage.setVisibility(View.INVISIBLE);
                }
            }
            if (talkerEarPhoneTv != null) {
                if (talkerEar) {
                    talkerEarPhoneTv.setVisibility(View.VISIBLE);
                } else {
                    talkerEarPhoneTv.setVisibility(View.INVISIBLE);
                }
            }

        }
    };

    private final BroadcastReceiver myEarphoneReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            boolean myEar = intent.getBooleanExtra(TalkieService.EXTRA_MY_EARPHONE, false);
            boolean myBt = intent.getBooleanExtra(TalkieService.EXTRA_MY_EARPHONE_BT, false);

            TextView earPhoneTv = getView().findViewById(R.id.tkMyEarphoneTxt);
            ImageView earphoneBTImage = getView().findViewById(R.id.tkBluetoothImg);

            if (earphoneBTImage != null) {
                if (myBt ) {
                    earphoneBTImage.setVisibility(View.VISIBLE);
                } else {
                    earphoneBTImage.setVisibility(View.INVISIBLE);
                }
            }
            if (earPhoneTv != null) {
                if (myEar) {
                    earPhoneTv.setVisibility(View.VISIBLE);
                } else {
                    earPhoneTv.setVisibility(View.INVISIBLE);
                }
            }

        }
    };
    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String s = intent.getStringExtra(TalkieService.EXTRA_STATE);
            int remain = intent.getIntExtra(TalkieService.EXTRA_REMAIN, -1);
            String myName = intent.getStringExtra(TalkieService.EXTRA_MY_NAME);
            String talker = intent.getStringExtra(TalkieService.EXTRA_TALKER_NAME);
            String talkerAddress = intent.getStringExtra(TalkieService.EXTRA_TALKER_ADDRESS);
            String spd = intent.getStringExtra(TalkieService.EXTRA_TALKER_SPEED);
            int chus = intent.getIntExtra(TalkieService.EXTRA_USER_COUNT, -1);
            String channel_button = intent.getStringExtra(TalkieService.EXTRA_CHANNEL_BUTTON);
            List<UserEntity> channelUserInfo = intent.getParcelableArrayListExtra(TalkieService.EXTRA_CHANNEL_USER_INFO);
            List<UserEntity> individualUserInfo = intent.getParcelableArrayListExtra(TalkieService.EXTRA_INDIVIDUAL_USER_INFO);

            String channel_title = intent.getStringExtra(TalkieService.EXTRA_CHANNEL_NAME);

            boolean emerBlink = intent.getBooleanExtra(TalkieService.EXTRA_EMERGENCY_BLINK, false);

            String picUrl = intent.getStringExtra(TalkieService.EXTRA_TALKER_PICTURE);
            getView().findViewById(R.id.tkCallerInfoLL).setVisibility(View.GONE);
            if ("TALKING".equals(s)) micView.setState(TALKING, true);
            else if ("HEARING".equals(s)) {
                micView.setState(HEARING, true);
                getView().findViewById(R.id.tkCallerInfoLL).setVisibility(View.VISIBLE);

            } else if ("REQUEST".equals(s)) micView.setState(REQUEST, true);
            else if ("WAIT".equals(s)) micView.setState(WAIT, true);

            Button timesRemainBt = getView().findViewById(R.id.tkTimeRemainsBt);
            if (timesRemainBt != null && remain > -1) {
                if (remain < 61) {
                    timesRemainBt.setText(String.valueOf(remain));
                }else {
                    timesRemainBt.setText("--");
                }
            }

            TextView talkerTv = getView().findViewById(R.id.tkTalkerTxt);
            if (talkerTv != null) {
                if (talkerAddress != null) {
                    talkerTv.setText(talkerAddress);
                }
                if (talker != null) {
                    talkerTv.setText(talker);
                }
                if (myName != null) {
                    talkerTv.setText(myName);
                }
            }


            TextView talkerSpeedTv = getView().findViewById(R.id.tkTalkerSpeedTxt);
            if (talkerSpeedTv != null){
                if(spd != null){
                    talkerSpeedTv.setVisibility(View.VISIBLE);
                    talkerSpeedTv.setText(spd);
                }else{
                    talkerSpeedTv.setVisibility(View.INVISIBLE);
                }
            }


            Button tkUsersCounterBt = getView().findViewById(R.id.tkUsersCounterBt);
            if (tkUsersCounterBt != null && chus > -1) {
                GlobalVars.ChannelUserCount = chus;
                tkUsersCounterBt.setText("접속자:" + chus);
            }


            Button tkChannelsBt = getView().findViewById(R.id.tkChannelsBt);
            if (tkChannelsBt != null && channel_button != null)
                tkChannelsBt.setText(channel_button);

            TextView tkChannelNameTv = getView().findViewById(R.id.tkChannelNameTv);
            if (tkChannelNameTv != null && channel_title != null)
                tkChannelNameTv.setText(channel_title);

            if (channelUserInfo != null) {
                UsersInChannelFragment usersInChannelFragment = new UsersInChannelFragment();
                usersInChannelFragment.setUserList(channelUserInfo);
                usersInChannelFragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
                usersInChannelFragment.show(getFragmentManager(), UsersInChannelFragment.TAG);
            }

            if (individualUserInfo != null) {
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


            if (emerBlink && micView != null) micView.showEmergency(true);
            else if (micView != null) micView.showEmergency(false);

            if (remain <= 5 && remain >= 0) {
                micView.setCountDown(true, String.valueOf(remain));
            } else {
                micView.setCountDown(false, "");
            }
            if (intent.getBooleanExtra("need_open_channel_list", false)) {
                openChannelList();
            }
            if (tvTalkerSpeed != null && spd != null) tvTalkerSpeed.setText(spd);
            if (picUrl != null) {
                if (picUrl.isEmpty()) {
                    micView.setTalkerPicture(null);
                } else {
                    ImageLoader.getInstance()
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
        }
    };

    private final BroadcastReceiver dialogReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String msg = intent.getStringExtra(TalkieService.EXTRA_DIALOG_MESSAGE);
            String type = intent.getStringExtra(TalkieService.EXTRA_DIALOG_TYPE);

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


    ImageView animMemberView;
//    SettingsContentObserver mSettingsContentObserver;


    Handler trafficHandler;
    Handler publishCountdownHandler = new Handler(new Handler.Callback() {
        int remain = GlobalVars.PublishLimitTime;
        //타이머 시작 메세지
        final static int msgStart = 1;
        //비어있는 메세지
        final static int msgGoOn = 2;
        //타이머 종료 메세지
        final static int msgEnd = -1;
        //타이머 진행 메세지
        final static int msgUpdateVoiceTime = 11;
        //시작 시간
        long startTime = 0;
        //현재 시간
        long lastVoiceTimeMills = 0;

        @Override
        public boolean handleMessage(Message message) {
            switch (message.what) {
                case msgStart:
                    //시간 초기화
                    lastVoiceTimeMills = startTime = System.currentTimeMillis();
                    break;
                case msgUpdateVoiceTime:
                    //시간 업데이트
                    lastVoiceTimeMills = System.currentTimeMillis();
                    return true;
                case msgGoOn:
                    break;
                case msgEnd:
                    break;
                case AACRecorder.MSG_ERROR_AUDIO_RECORD:
                    Toast.makeText(getActivity(), "마이크를 사용할 수 없습니다.", Toast.LENGTH_SHORT).show();
                    WsLog.e("!!! Mike Error !!!!!");
                    stopPublishing();
                    return true;
                default:
                    return false;
            }
            if (micView.getState() != HEARING) {
                TextView locationTxt = (TextView) getView().findViewById(R.id.tkTalkerTxt);
                UserEntity user = SharedPreferencesCache.getCurrentUser();
                LocationSpeed locationSpeed = LocationSpeed.getInstance();

                final PreferenceEntity pref = SharedPreferencesCache.getPreference();

                String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
                if (nickname == null || nickname.isEmpty())
                    nickname = SharedPreferencesCache.getCurrentUser().user_nickname;

                if (pref.showAddress) {
                    if (remain / 3 % 2 == 0) {
                        locationTxt.setText(nickname);
                    } else {
//                        locationTxt.setText(locationSpeed.getAddress());
                    }
                } else {
                    locationTxt.setText(nickname);
                }
            }
/*
            if (System.currentTimeMillis() - lastVoiceTimeMills > 3000){
                stopPublishing();
                Toast.makeText(getActivity(), getString(R.string.stop_cause_mute), Toast.LENGTH_SHORT).show();
                TTSClass.ttsInstecne().speech(getString(R.string.stop_cause_mute));
                WsLog.e("-- Mute - Record end");
                return true;
            }
*/

            //타이머 UI
            final Button timesRemainBt = (Button) getView().findViewById(R.id.tkTimeRemainsBt);
            //표시 시간
            remain = GlobalVars.PublishLimitTime - talkTimes - 1;
            //시간 증가
            talkTimes++;
            //시간 초과 종료 로직
            if (remain <= 0) {
                if (emergencyCall) stopEmergencyCall();
                else stopPublishing();
                remain = GlobalVars.PublishLimitTime;
                stopPublishTimeoutHandler();
                return false;
            } else {
                if (remain < 55) {
                    OperatorEntity op = new OperatorEntity();
                    op.code = OperaterCode.OpPublishTimeRemain;
                    op.time = remain;
                    op.cid = GlobalVars.ChannelId + "";
                    socketInstence().sendOpInThread(buildOpStr(op));
                }
                publishCountdownHandler.sendEmptyMessageDelayed(2, 1000);

                if (remain <= countdownTime) {
                    micView.setCountDown(true, remain + "");
                    micView.invalidate();
                    if (SharedPreferencesCache.getPreference().tts)
                        TTSClass.ttsInstecne().speech(remain + "");
                }

                if (talkTimes * 1000 > minMillsStartRecordDelay) {
                    enableMic = true;
                }

            }
            timesRemainBt.setText(remain + "");
//                    if(remain%2 == 0){
//                        micView.setTalkerPicture(getResources().getDrawable(R.drawable.img_emergengy));
//                    } else {
//                        micView.setTalkerPicture(null);
//                    }
            return true;
        }

    });
    Handler subscribeCountdownHandler;
    //
    Handler publishRequestTimeoutHandler = new Handler(new Handler.Callback() {
        @Override
        public boolean handleMessage(Message message) {
            if (micView.getState() == MicView.StateEnum.REQUEST) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (emergencyCall)
                                socketInstence().sendOp(buildOpStr(OperaterCode.OpEmergencyFinished, false));
                            else
                                socketInstence().sendOp(buildOpStr(OperaterCode.OpPublishFinished, false));

                        } catch (IOException e) {
                            e.printStackTrace();
                            WsLog.e("publishRequestTimeoutHandler:" + e.getMessage());
                        }
                    }
                }).start();


                Toast.makeText(getActivity(), "네트워크가 원활하지 않습니다", Toast.LENGTH_SHORT).show();
                micView.setState(WAIT, true);
            }
            return false;
        }
    });

    BroadcastReceiver receiverFcm;
    BroadcastReceiver micKeyBroadcastReceiver;
    EarphoneIntentReceiver earphoneIntentReceiver;

    boolean flagMicKeyReceiverRegistered;

    //publish 한 시간.
    public int talkTimes = 0;
    int minTalkTimeSec = 2;
    int countdownTime = 5;

    int millsFinishedSignalDelay = 700;
    int minMillsFinishedPlayDelay = 500;
    int minMillsFinishedRecordDelay = millsFinishedSignalDelay + 300;
    int minMillsStartRecordDelay = 2000;

    int NetworkTimeoutOnRequest = 5000;
    boolean enableMic = true;
    boolean ready = false;
    boolean emergencyCall = false;
    boolean emergencyReceived = false;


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
//            case R.id.tkLayoutMic:
//                if (SharedPreferencesCache.getPreference().pttBtnToggle)
//                    break;
//                else
//                    onMicTouch(-1);
//                break;
            case R.id.tkBusLinkBt:
//                ((MainActivity) getActivity()).externalViewToOpenURL(getResources().getString(R.string.url_TBus));
                WsUtils.runExternalAppOrMarket(getActivity(), GlobalVars.TBusPackageName);

                break;
            case R.id.tkCreateChannelBt:
                onClickChannelCreate();
//                ((MainActivity) getActivity()).externalViewToOpenURL("http://blog.daum.net/_blog/ArticleCateList.do?blogid=0rsJe&CATEGORYID=12&dispkind=B2201");
                break;
            case R.id.tkTripBt:
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse("https://onesto.re/0000776638"));
                getActivity().startActivity(intent);
                break;
            case R.id.tkEmergencyBt:
//                service.requestPublishing(true);
                onClickEmergency();
                break;
            case R.id.tkPreferenceBt:
                openPreferenceFragment();
                break;
            case R.id.tkShopBt:
                openShopFragment();
                break;
            case R.id.tkUsersCounterBt:
                requestUserList();
                break;
            case R.id.tkTimeRemainsBt:
                //todo test here

//                boolean agc = WsNormalizer.getInstence().agc.getEnabled();
//                boolean ns = WsNormalizer.getInstence().ns.getEnabled();
//                boolean agc2 = AutomaticGainControl.isAvailable();
//                boolean ns2 = NoiseSuppressor.isAvailable();
//                WsLog.e("/agc2:" + agc2 + "ns2:" + ns2);
//                int n = WsNormalizer.getInstence().eq.getNumberOfPresets();
//                short p = (short)(System.currentTimeMillis() % n);
//                WsNormalizer.getInstence().eq.usePreset(p);
//                Equalizer.Settings set = eq
//                WsLog.e("preset:"+p+"/"+n);
//                WsLog.e("agc:"+agc+"/agc2:"+agc2+"/ns:"+ns+"ns2:"+ns2);

//                EncoderTest test = new EncoderTest();
//                test.testAACEncoders();
//                test.testAMRNBEncoders();
//                BaseApplication.restartApp();
                break;
        }
    }


    //ptt 버튼 클릭
    @Override
    public boolean onTouch(View v, MotionEvent motionEvent) {
        if (v.getId() == R.id.tkLayoutMic && service != null) {
            service.onPttEvent(motionEvent.getAction());
            return true;
        }
        return false;

        /*int action = motionEvent.getAction();
        if (v.getId() == R.id.tkLayoutMic) {
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_UP:
                    onMicTouch(action);
                    return true;
                case MotionEvent.ACTION_MOVE:
//                    if (micView.getState().equals(MicView.StateEnum.WAIT)) {
//                        onMicTouch(MotionEvent.ACTION_DOWN);
//                        return true;
//                    }
                    break;
            }

        }
        return false;*/
    }

    //서버 수신
    Handler onOperatorListenHandler = new Handler() {
        @Override
        public void dispatchMessage(Message msg) {
            super.dispatchMessage(msg);

            final OperatorEntity op = (OperatorEntity) msg.obj;
            switch (op.code) {
                //유저 정보 수신
                case OperaterCode.OpUsersInfoInChannel:
//                    onUsersInfoReceived(op);
                    break;
                //개인 사용자 리스트 수신
                case OperaterCode.OpIndividualUserList:
                    onIndividualUserListReceived(op);
                    break;
                //개인 요청 수신
                case OperaterCode.OpIndividualRequest:
                    onIndividualRequest(op);
                    break;
                //무전 시작
                case OperaterCode.OpPublishStarted:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    startSubscribe(op);
                    break;
                case OperaterCode.OpPublishFinished:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    stopSubscribe();
                    break;
                case OperaterCode.OpPublicationUnderway:
                    startSubscribe(op);
                    break;
                case OperaterCode.OpPublishPermitted:
//                        if (emergencyCall) startEmergencyCall();
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    startPublishing();
                    break;
                case OperaterCode.OpPublishRejected:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    onPublishRejected();
                    break;
                case OperaterCode.OpPublishInterrupted:
                    onPublishInterruptReceived();
                    break;
                case OperaterCode.OpEmergencyPermitted:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    startEmergencyCall();
                    break;
                case OperaterCode.OpEmergencyRejected:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    onEmergencyRejected();
                    break;
                case OperaterCode.OpEmergencyCall:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
//                    onEmergencyReceived(op);
                    break;
                case OperaterCode.OpEmergencyFinished:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    onEmergencyReceiveFinished(op);
                    break;
                case OperaterCode.OpPublishTimeRemain:
                    if (publishRequestTimeoutHandler != null)
                        publishRequestTimeoutHandler.removeMessages(0);
                    onPublishTimeRemain(op);
                    break;
                case OperaterCode.OpUserNumbersInChannel:
                    break;
                case OperaterCode.OpUserEnterChannel:
                case OperaterCode.OpUserLeaveChannel:
                    animationMember(op);
                    break;
            }
        }
    };

    void setupSocketInstance() {
        socketInstence().setHandler(publishCountdownHandler);

        socketInstence().setListener(new OnOpeaterListener() {
            Gson gson = new GsonBuilder().create();

            final int whatServerCheckMsg = 1;
            final int whatRestartApp = 404;

            Handler handler = new Handler(new Handler.Callback() {
                @Override
                public boolean handleMessage(Message message) {
                    switch (message.what) {
                        case whatServerCheckMsg:
                            socketInstence().stopKeepConnection();
                            if (micView.getState() == TALKING) {
                                if (emergencyCall) stopEmergencyCall();
                                else stopPublishing();
                            }
                            if (socketInstence().isPlaying()) stopSubscribe();
                            socketInstence().stopSockets();
                            AlertDialog.Builder alert = new AlertDialog.Builder(getActivity());
                            alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    BaseApplication.restartApp();
                                }
                            });
                            alert.setOnCancelListener(new DialogInterface.OnCancelListener() {
                                @Override
                                public void onCancel(DialogInterface dialogInterface) {
                                    BaseApplication.destroy();
                                }
                            });
                            alert.setMessage(getString(R.string.restart_cause_network));
                            alert.show();
                            return true;
                        case whatRestartApp:
                            BaseApplication.restartApp();
                            return true;

                    }
                    return false;
                }
            });

            @Override
            public void onOperaterCame(String msg) {
                WsLog.d("onOperaterCame:" + msg.trim());

                final OperatorEntity op;
                try {
                    JsonReader reader = new JsonReader(new StringReader(msg));
                    reader.setLenient(true);
                    op = gson.fromJson(reader, OperatorEntity.class);
                } catch (Exception e) {
                    e.printStackTrace();
                    return;
                }
                if (op == null) return;
                Message message = onOperatorListenHandler.obtainMessage();
                message.what = op.code;
                message.obj = op;
                onOperatorListenHandler.sendMessage(message);
            }

            @Override
            public void onChannelClosed() {

                handler.sendEmptyMessage(whatServerCheckMsg);

            }

            @Override
            public void onSocketError(Socket socket) {
                handler.sendEmptyMessage(whatServerCheckMsg);
            }

        });
    }

    private void onPublishTimeRemain(OperatorEntity op) {
        WsLog.d("isRecord:" + socketInstence().isRecording() + "/isPlay:" + socketInstence().isPlaying());
        if (!GlobalVars.ChannelId.equals(op.cid)) return;

        if (micView.getState() == TALKING) {
            if (emergencyCall) stopEmergencyCall();
            else stopPublishing();
        }
//        if (!socketInstence().isPlaying())
        if (micView.getState() != HEARING)
            startSubscribe(op);

        if (subscribeCountdownHandler != null) {
            Message message = subscribeCountdownHandler.obtainMessage();
            message.what = OperaterCode.OpPublishTimeRemain;
            message.arg1 = op.time;
            subscribeCountdownHandler.sendMessage(message);
        }

    }

    private void onPublishRejected() {
        if (micView.getState() == MicView.StateEnum.REQUEST) {
            micView.setState(MicView.StateEnum.WAIT, true);
            Toast.makeText(getActivity(), "이미 키 잡은 사람이 있습니다.", Toast.LENGTH_SHORT).show();
        }
    }

    private void onEmergencyRejected() {
        emergencyCall = false;
        onPublishRejected();
    }

    private void onPublishInterruptReceived() {
        if (SharedPreferencesCache.getPreference().tts)
            TTSClass.ttsInstecne().speech(getString(R.string.publisher_offhook));
        stopSubscribe();
    }

    private void onEmergencyReceived(final OperatorEntity op) {
        //todo emergency receive
        emergencyReceived = true;

        if (micView.getState() == TALKING) {
            talkTimes = 0;

            socketInstence().pauseRecord();
            stopPublishTimeoutHandler();

            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(500);
                        socketInstence().startPlay();
                    } catch (IOException e) {
                        e.printStackTrace();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }

                }
            }).start();

            if (SharedPreferencesCache.getPreference().beepOnStartTalk) {

            } else {
                BeepSoundOperator.getInstance().SoundPoolKeyOnPlay();
            }

            micView.setState(MicView.StateEnum.HEARING, true);
            if (op.user != null) {

                if (op.user.user_picture != null && !op.user.user_picture.equals(""))
                    ImageLoader.getInstance().loadImage(GlobalVars.GetUserPictureFullPath(op.user.user_picture), new SimpleImageLoadingListener() {
                        @Override
                        public void onLoadingComplete(String imageUri, View v, Bitmap loadedImage) {
                            super.onLoadingComplete(imageUri, v, loadedImage);
                            micView.setTalkerPicture(new BitmapDrawable(getResources(), loadedImage));

                        }
                    });
                ((TextView) getView().findViewById(R.id.tkTalkerTxt)).setText(op.user.user_nickname);
                if (op.spd != null) {
                    ((TextView) getView().findViewById(R.id.tkTalkerSpeedTxt)).setText(op.spd + " Km/h");
                }
                if (op.ear != null && op.ear) {
                    getView().findViewById(R.id.tkTalkerEarphoneTxt).setVisibility(View.VISIBLE);
                }
                if (op.blu != null && op.blu)
                    getView().findViewById(R.id.tkTalkerBluetoothImg).setVisibility(View.VISIBLE);
            }
            startSubscribeTimeoutHandler(op);
        } else {
            emergencyReceived = true;
            startSubscribe(op);
            emergencyReceived = true;
        }

//        enableMic = false;
//        new Handler(new Handler.Callback() {
//            @Override
//            public boolean handleMessage(Message message) {
//                enableMic = true;
//                return false;
//            }
//        }).sendEmptyMessageDelayed(0, minMillsFinishedPlayDelay);

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                if (SharedPreferencesCache.getPreference().tts)
                    TTSClass.ttsInstecne().speech(op.user.user_nickname + " " + getString(R.string.emergency));
            }
        }).start();

    }

    private void onEmergencyReceiveFinished(OperatorEntity op) {
        emergencyReceived = false;
        stopSubscribe();
    }

    public void
    onMicTouch(int action) {
        //toso onMicTouch
        switch (action) {
            case MotionEvent.ACTION_UP:
                if (!enableMic) return;
                switch (micView.getState()) {
                    case TALKING:
                        enableMic = false;
                        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);
                        if (emergencyCall) stopEmergencyCall();
                        else stopPublishing();
                        break;
                    default:
                        break;
                }

                break;
            case MotionEvent.ACTION_DOWN:
            case -1:
                if (!enableMic) return;
                enableMic = false;
                micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);

                WsLog.d("OnMic Start !");
                if (GlobalVars.ChannelId.isEmpty()) {
                    openChannelList();
                    return;
                }

                switch (micView.getState()) {
                    case WAIT:
                        if (WtCallReceiver.isOnCall())
                            return;

                        micView.setState(REQUEST, false);
                        if (Build.VERSION.SDK_INT < 34) {
                            //    BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getActivity());
                        }
                        // BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getActivity());
                        if (emergencyCall) requestEmergency();
                        else {
                            requestPublish();
                        }
                        break;
                    case REQUEST:
                        // Do Nothing;
                        break;
                    case TALKING:
                        if (emergencyCall) stopEmergencyCall();
                        else stopPublishing();
                        break;
                    case HEARING:
                        // Do Nothing;
                        break;
                }
                break;
        }

    }

    public void requestPublish() {
        if (GlobalVars.ChannelId.isEmpty()) {
            openChannelList();
            return;
        }
        if (WtCallReceiver.isOnCall()) {
            WsLog.w("통화중 start publish");
            return;
        }

        micView.setState(REQUEST, false);

        new Thread(new Runnable() {
            @Override
            public void run() {
                OperatorEntity op = new OperatorEntity();
                op.code = OperaterCode.OpPublishRequest;

                if (SharedPreferencesCache.getPreference().showMySpeed) {
                    op.spd = LocationSpeed.getInstance().getSpeed() + "";
                    if (BluetoothManager.btInstance().isBluetoothScoConnected())
                        op.blu = BluetoothManager.btInstance().isBluetoothScoConnected();
                    if (earphoneIntentReceiver.isConnected())
                        op.ear = earphoneIntentReceiver.isConnected();
                }

                if (SharedPreferencesCache.getPreference().showAddress) {
//                    op.address = LocationSpeed.getInstance().getAddress();
                }

                try {
                    socketInstence().sendOp(buildOpStr(op, true));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }).start();

        publishRequestTimeoutHandler.sendEmptyMessageDelayed(0, NetworkTimeoutOnRequest);
    }

    public void requestEmergency() {
        if (GlobalVars.ChannelId.isEmpty()) {
            openChannelList();
            return;
        }
        if (WtCallReceiver.isOnCall()) {
            WsLog.w("통화중 start publish");
            return;
        }

        if (micView.getState() == HEARING) {
//            new Thread(new Runnable() {
//                @Override
//                public void run() {
//                    socketInstence().stopPlay();
//                }
//            }).start();
            socketInstence().pausePlayer();
            stopSubscribeTimeoutHandler();
            resetCallerInfoView();
            micView.setTalkerPicture(null);
            micView.setCountDown(false, "");
        }

        micView.setState(REQUEST, true);

        new Thread(new Runnable() {
            @Override
            public void run() {
                OperatorEntity op = new OperatorEntity();
                op.code = OperaterCode.OpEmergencyCall;
                if (SharedPreferencesCache.getPreference().showMySpeed) {
                    op.spd = LocationSpeed.getInstance().getSpeed() + "";
                    if (BluetoothManager.btInstance().isBluetoothScoConnected())
                        op.blu = BluetoothManager.btInstance().isBluetoothScoConnected();
                    if (earphoneIntentReceiver.isConnected())
                        op.ear = earphoneIntentReceiver.isConnected();
                }

                if (SharedPreferencesCache.getPreference().showAddress) {
//                    op.address = LocationSpeed.getInstance().getAddress();
                }

                try {
                    socketInstence().sendOp(buildOpStr(op));
                } catch (IOException e) {
                    e.printStackTrace();
                }

            }
        }).start();

        publishRequestTimeoutHandler.sendEmptyMessageDelayed(0, NetworkTimeoutOnRequest);

    }

    Handler micDelayHandler = new Handler() {
        CreateProgressDialog dialog;

        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            switch (msg.what) {
                case 0:
                    enableMic = true;
//                    if (dialog != null && dialog.isShowing())
//                        dialog.dismiss();
                    break;
                case 1:
                    enableMic = false;
//                    if (dialog == null) {
//                        dialog = new CreateProgressDialog(getActivity());
//                    }
//                    dialog.show();
                    break;
            }
        }
    };/*
    private FloatingService service;
    private boolean bound;*/

    /*private final ServiceConnection conn = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder ib) {
            service = ((FloatingService.LocalBinder) ib).getService();
            bound = true;
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            bound = false; service = null;
        }
    };*/
    void startPublishing() {
//        service.startPublishing();
        enableMic = false;
        publishRequestTimeoutHandler.removeMessages(0);
        micDelayHandler.removeMessages(0);
        socketInstence().pausePlayer();

        if (WtCallReceiver.isOnCall()) {
            WsLog.w("통화중 start publish");
            if (micView.getState() == REQUEST || micView.getState() == TALKING) {
                micView.setState(WAIT, true);
                socketInstence().sendOpInThread(buildOpStr(OperaterCode.OpPublishInterrupted, false));
            }
            return;
        }
//        micView.setState(WAIT, true);
        startPublishTimeoutHandler();

        micView.setState(TALKING, true);

        micDelayHandler.sendEmptyMessage(1);
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsStartRecordDelay);

        new Thread() {
            public void run() {
                if (SharedPreferencesCache.getPreference().beepOnStartTalk)
                    BeepSoundOperator.getInstance().SoundPoolKeyOnPlay();

                try {
                    if (emergencyCall) {
                        if (SharedPreferencesCache.getPreference().tts) {
//                            socketInstence().startPlay();
                            try {
                                Thread.sleep(1000);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }

                            String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
                            if (nickname.isEmpty())
                                nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
                            TTSClass.ttsInstecne().speech(nickname + " " + getString(R.string.emergency));
//                            socketInstence().stopPlay();
                        } else {
                        }
                    }
                    socketInstence().startRecord();

//                    socketInstence().sendOp(buildOpStr(emergencyCall ? OperaterCode.OpEmergencyCall : OperaterCode.OpPublishStarted, false));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }.start();


    }

    void stopPublishing() {
        micDelayHandler.removeMessages(0);
        enableMic = false;
        publishRequestTimeoutHandler.removeMessages(0);
        //                if (talkTimes < minSecTalkTime) return;
        talkTimes = 0;

        new Thread(new Runnable() {
            @Override
            public void run() {
                socketInstence().pauseRecord();
                try {
                    //todo delay stop recording signal
                    Thread.sleep(millsFinishedSignalDelay);
                    socketInstence().sendOp(buildOpStr(emergencyCall ? OperaterCode.OpEmergencyFinished : OperaterCode.OpPublishFinished, false));

                } catch (Exception e) {
                    e.printStackTrace();
                }
                PreferenceEntity pref = SharedPreferencesCache.getPreference();
                if (pref.beepOnFinishTalk) {
                    BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
                }

            }
        }).start();

        String address = "";
        if (SharedPreferencesCache.getPreference().showAddress)
//            address = LocationSpeed.getInstance().getAddress();
        ((TextView) getView().findViewById(R.id.tkTalkerTxt)).setText(address);
        stopPublishTimeoutHandler();

        micView.setCountDown(false, "");
        micView.setState(WAIT, true);

        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);
        emergencyCall = false;
    }

    void stopSubscribeAndStopService() {
        micDelayHandler.removeMessages(0);
        enableMic = false;
        resetCallerInfoView();

        micView.setTalkerPicture(null);
        micView.setCountDown(false, "");
        micView.setState(WAIT, true);
        stopSubscribeTimeoutHandler();

        socketInstence().pausePlayer();
        new Thread(new Runnable() {
            @Override
            public void run() {
//                socketInstence().stopPlay();
                if (SharedPreferencesCache.getPreference().beepOnFinishTalk) {
                    BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
                    getActivity().stopService(new Intent(getActivity(), FloatingService.class));
                }
            }
        }).start();

        emergencyReceived = false;
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedPlayDelay);

    }

    void stopPublishingAndShowService() {
        micDelayHandler.removeMessages(0);
        enableMic = false;
        publishRequestTimeoutHandler.removeMessages(0);
        //                if (talkTimes < minSecTalkTime) return;
        talkTimes = 0;

        new Thread(new Runnable() {
            @Override
            public void run() {
                socketInstence().pauseRecord();
                try {
                    Thread.sleep(millsFinishedSignalDelay);
                    socketInstence().sendOp(buildOpStr(emergencyCall ? OperaterCode.OpEmergencyFinished : OperaterCode.OpPublishFinished, false));
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        PreferenceEntity preference = SharedPreferencesCache.getPreference();
                        if (preference.showFloating) {
                            if (Settings.canDrawOverlays(getContext())) {
                                if (GlobalVars.ChannelId != null) {

                                    if (isPaused) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            if (GlobalVars.ChannelId != null && !GlobalVars.ChannelId.isEmpty() && !GlobalVars.ChannelTitle.equals("")) {
                                                getActivity().startForegroundService(new Intent(getActivity(), FloatingService.class));
                                            }
                                        } else {
                                            getActivity().startService(new Intent(getActivity(), FloatingService.class));

                                        }
                                    }
                                } else {
//                                    Toast.makeText(getActivity(), "채널에 입장해주세요.", Toast.LENGTH_SHORT).show();
                                }
                            } else {
                                Toast.makeText(getActivity(), "오버레이 권한이 필요합니다.", Toast.LENGTH_SHORT).show();
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                PreferenceEntity pref = SharedPreferencesCache.getPreference();
                if (pref.beepOnFinishTalk) {
                    BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
                }

            }
        }).start();

        String address = "";
        if (SharedPreferencesCache.getPreference().showAddress)
//            address = LocationSpeed.getInstance().getAddress();
        ((TextView) getView().findViewById(R.id.tkTalkerTxt)).setText(address);
        stopPublishTimeoutHandler();

        micView.setCountDown(false, "");
        micView.setState(WAIT, true);

        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedRecordDelay);
        emergencyCall = false;
    }

    void startSubscribe(final OperatorEntity op) {
        publishRequestTimeoutHandler.removeMessages(0);

        //내 무전 정지
        if (micView.getState() == TALKING) {
            if (emergencyCall) stopEmergencyCall();
            else stopPublishing();
        }

        //내 무전 듣기 상태로 변경
        micView.setState(HEARING, true);

        if (WtCallReceiver.isOnCall()) {
            WsLog.w("OnCall");
            if (socketInstence().isPlaying()) socketInstence().pausePlayer();
        } else {
            if (Build.VERSION.SDK_INT < 34) {
                //    BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getActivity());
            }

            new Thread(new Runnable() {
                @Override
                public void run() {
                    //무전 시작 소리 재생
                    if (SharedPreferencesCache.getPreference().beepOnStartTalk)
                        BeepSoundOperator.getInstance().SoundPoolKeyOnPlay();
                    try {
                        //무전 재생
                        socketInstence().clearPlayerInputStream();
                        socketInstence().startPlay();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }

                }
            }).start();
        }

        startSubscribeTimeoutHandler(op);

        if (op.user != null) {
            if (op.user.user_picture != null && !op.user.user_picture.equals(""))
                ImageLoader.getInstance().loadImage(GlobalVars.GetUserPictureFullPath(op.user.user_picture), new SimpleImageLoadingListener() {
                    @Override
                    public void onLoadingComplete(String imageUri, View v, Bitmap loadedImage) {
                        super.onLoadingComplete(imageUri, v, loadedImage);
                        micView.setTalkerPicture(new BitmapDrawable(getResources(), loadedImage));

                    }
                });
            ((TextView) getView().findViewById(R.id.tkTalkerTxt)).setText(op.user.user_nickname);
            if (op.spd != null)
                ((TextView) getView().findViewById(R.id.tkTalkerSpeedTxt)).setText(op.spd + " Km/h");
            if (op.ear != null && op.ear)
                getView().findViewById(R.id.tkTalkerEarphoneTxt).setVisibility(View.VISIBLE);
            else
                getView().findViewById(R.id.tkTalkerEarphoneTxt).setVisibility(View.INVISIBLE);
            if (op.blu != null && op.blu)
                getView().findViewById(R.id.tkTalkerBluetoothImg).setVisibility(View.VISIBLE);
            else
                getView().findViewById(R.id.tkTalkerBluetoothImg).setVisibility(View.INVISIBLE);
        }
    }

    void stopSubscribe() {
        micDelayHandler.removeMessages(0);
        enableMic = false;
        resetCallerInfoView();

        micView.setTalkerPicture(null);
        micView.setCountDown(false, "");
        micView.setState(WAIT, true);
        stopSubscribeTimeoutHandler();

        socketInstence().pausePlayer();
        new Thread(new Runnable() {
            @Override
            public void run() {
//                socketInstence().stopPlay();
                if (SharedPreferencesCache.getPreference().beepOnFinishTalk)
                    BeepSoundOperator.getInstance().SoundPoolKeyOffPlay();
            }
        }).start();

        emergencyReceived = false;
        micDelayHandler.sendEmptyMessageDelayed(0, minMillsFinishedPlayDelay);
    }

    void startSubscribeTimeoutHandler(OperatorEntity op) {
        if (subscribeCountdownHandler == null) {
            subscribeCountdownHandler = new Handler(new Handler.Callback() {
                final int UpdateTime = 1;
                int remain = GlobalVars.PublishLimitTime;
                OperatorEntity op;
                int talkTimes = 0;

                @Override
                public boolean handleMessage(Message message) {
                    final Button timesRemainBt = (Button) getView().findViewById(R.id.tkTimeRemainsBt);
                    talkTimes++;
                    switch (message.what) {
                        case OperaterCode.OpTalkerInfo:
                            this.op = (OperatorEntity) message.obj;
                            talkTimes = 0;
                            subscribeCountdownHandler.sendEmptyMessageDelayed(UpdateTime, 1000);
                            break;
                        case OperaterCode.OpPublishTimeRemain:
                            remain = message.arg1;
                            timesRemainBt.setText(remain + "");

                            if (remain <= countdownTime) {
                                micView.setCountDown(true, remain + "");
                                if (SharedPreferencesCache.getPreference().tts)
                                    TTSClass.ttsInstecne().speech(remain + "");
                            }
                            break;
                        case UpdateTime:
                            remain = GlobalVars.PublishLimitTime - talkTimes;
                            if (remain >= 55) {
                                timesRemainBt.setText(remain + "");
                                subscribeCountdownHandler.sendEmptyMessageDelayed(UpdateTime, 1000);
                            }
                    }

                    if (emergencyReceived) {
                        if (remain % 2 == 0) {
                            micView.showEmergency(true);
                        } else micView.showEmergency(false);
                    } else if (remain <= countdownTime) {
                        micView.invalidate();
                    }

                    if (op != null && op.user != null && op.address != null && !op.address.isEmpty()) {
                        TextView talkerTv = (TextView) getView().findViewById(R.id.tkTalkerTxt);
                        if (remain / 3 % 2 == 0) {
                            talkerTv.setText(op.user.user_nickname);
                        } else
                            talkerTv.setText(op.address);
                    }
//                    if (remain <= 0) {
//                        remain = GlobalVars.PublishLimitTime;
//                        stopSubscribeTimeoutHandler();
////                        socketInstence().stopPlay();
//                    } else {
//                        subscribeCountdownHandler.sendEmptyMessageDelayed(1, 1000);
//                    }
//                    timesRemainBt.setText(remain + "");
                    return false;
                }

            }

            );
        }
        Message msg = subscribeCountdownHandler.obtainMessage();
        msg.what = OperaterCode.OpTalkerInfo;
        msg.obj = op;
        subscribeCountdownHandler.sendMessage(msg);
    }

    void stopSubscribeTimeoutHandler() {
        if (subscribeCountdownHandler != null)
            subscribeCountdownHandler.removeCallbacksAndMessages(null);
//        subscribeCountdownHandler = null;
        final Button timesRemainBt = (Button) getView().findViewById(R.id.tkTimeRemainsBt);
        timesRemainBt.setText(GlobalVars.PublishLimitTime + "");
        micView.showEmergency(false);
    }

    void startEmergencyCall() {
        emergencyCall = true;
        startPublishing();

    }

    void stopEmergencyCall() {
        emergencyCall = false;
        stopPublishing();
        emergencyCall = false;
    }

    void resetCallerInfoView() {
        String address = "";
        /*if (SharedPreferencesCache.getPreference().showAddress)
            address = LocationSpeed.getInstance().getAddress();*/
        ((TextView) getView().findViewById(R.id.tkTalkerTxt)).setText(address);
        ((TextView) getView().findViewById(R.id.tkTalkerSpeedTxt)).setText("");
        getView().findViewById(R.id.tkTalkerEarphoneTxt).setVisibility(View.INVISIBLE);
        getView().findViewById(R.id.tkTalkerBluetoothImg).setVisibility(View.INVISIBLE);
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

    private void onUsersInfoReceived(OperatorEntity op) {
        UsersInChannelFragment usersInChannelFragment = new UsersInChannelFragment();

        usersInChannelFragment.setUserList(op.chUserInfo);
        usersInChannelFragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
        usersInChannelFragment.show(getFragmentManager(), UsersInChannelFragment.TAG);
    }

    private void onIndividualUserListReceived(OperatorEntity op) {
        final IndividualFragment individualFragment = IndividualFragment.newInstance(op.chUserInfo);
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
//        fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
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
        /*switch (micView.getState()) {
            case HEARING:
                stopSubscribe();
                break;
            case TALKING:
                if (emergencyCall) stopEmergencyCall();
                else stopPublishing();
                break;
        }

        ChannelsOperator.join(channel, new HttpRequestAsync.OnCompleteListener() {
            @Override
            public void onSuccess(String result) {

                if (result == null || result.equals("")) {
                    onError(ResponseCodes.CodeUnknownException, result);
                    return;
                }

                Gson gson = new Gson();
                ResponseMessageEntity res = gson.fromJson(result, ResponseMessageEntity.class);
                if (res == null) {
                    onError(res.code, result);
                    return;
                }
                switch (res.code) {
                    case CodeOk:

                        GlobalVars.ChannelId = channel.id + "";
                        GlobalVars.ChannelTitle = channel.channel_title;
                        resetCallerInfoView();
                        micView.setState(WAIT, true);

//                        startSocket();

                        Toast.makeText(getActivity(), channel.channel_number + ":" + channel.channel_title + "에 연결되었습니다.", Toast.LENGTH_SHORT).show();

                        ((Button) getView().findViewById(R.id.tkChannelsBt)).setText(getString(R.string.channel));
                        ((TextView) getView().findViewById(R.id.tkChannelNameTv)).setText(channel.channel_title);
                        ((TextView) getView().findViewById(R.id.tkChannelNumberTxt)).setText("채널: " + channel.channel_number);
//                        ((Button) getView().findViewById(R.id.tkUsersCounterBt)).setText(getString(R.string.UserCountInChannel) + res.msg);
                        String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
                        if (nickname.isEmpty())
                            nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
                        ((TextView) getView().findViewById(R.id.tkMyNameTv)).setText(nickname);

                        SharedPreferencesCache.setLastChannel(channel);
                        if (channel.channel_pw != null && !channel.channel_pw.equals(""))
                            SharedPreferencesCache.putChannelPassword(channel.id, channel.channel_pw);


                        break;

                    case CodeChannelIsFull:
                        AlertDialog.Builder alert = new AlertDialog.Builder(getActivity());
                        alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                            }
                        });
                        alert.setMessage("허용인원을 초과했습니다.");
                        alert.show();
                        return;

                    default:
                        onError(res.code, result);
                        return;
                }
            }

            @Override
            public void onFail(String result) {
                getActivity().runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        AlertDialog.Builder alert = new AlertDialog.Builder(getActivity());
                        alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                            }
                        });
                        alert.setMessage(getString(R.string.network_failure));
                        alert.show();

                    }
                });
            }

            @Override
            public void onError(int code, String result) {
                getActivity().runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        AlertDialog.Builder alert = new AlertDialog.Builder(getActivity());
                        alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                            }
                        });
                        alert.setMessage(getString(R.string.network_error));
                        alert.show();

                    }
                });
            }
        });*/
    }

    void startSocket() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    socketInstence().startPlaySocket();

//                    socketInstence().startRecordSocket();
                    socketInstence().startChatSocket();

                } catch (IOException e) {
                    e.printStackTrace();
                    getActivity().runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            AlertDialog.Builder alert = new AlertDialog.Builder(getActivity());
                            alert.setMessage(getString(R.string.network_cannot_access));
                            alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    BaseApplication.restartApp();
                                    dialog.dismiss();
                                }
                            });
                            alert.setNegativeButton(getString(R.string.btn_cancel), new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialogInterface, int i) {
                                    BaseApplication.destroy();
                                    dialogInterface.dismiss();
                                }
                            });
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                                alert.setOnDismissListener(new DialogInterface.OnDismissListener() {
                                    @Override
                                    public void onDismiss(DialogInterface dialogInterface) {
                                        BaseApplication.restartApp();
                                    }
                                });
                            }
                            alert.show();

                        }
                    });
                }
            }
        }).start();
        socketInstence().startKeepConnection();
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
//                    WsLog.i("Traffic:" + amount);
                    trafficHandler.sendEmptyMessageDelayed(1, 1000);

                    return false;
                }
            });
        }
        if (!trafficHandler.hasMessages(1))
            trafficHandler.sendEmptyMessageDelayed(1, 1000);
    }

    void startPublishTimeoutHandler() {

        publishCountdownHandler.sendEmptyMessageDelayed(1, 1000);
    }

    void stopPublishTimeoutHandler() {
        if (publishCountdownHandler != null)
            publishCountdownHandler.removeCallbacksAndMessages(null);
//        publishCountdownHandler = null;
        final Button timesRemainBt = (Button) getView().findViewById(R.id.tkTimeRemainsBt);
        timesRemainBt.setText(GlobalVars.PublishLimitTime + "");
        micView.setTalkerPicture(null);
        micView.setCountDown(false, "");
        micView.showEmergency(false);
    }

    void setupVolumeControl(View view) {
        SeekBar volumeSeekBar = (SeekBar) view.findViewById(R.id.tkVolumeSeek);
        VolumeClass.getInstance().setup(getActivity(), volumeSeekBar);
    }

    void startLocationSpeed() {
        int remain = GlobalVars.PublishLimitTime;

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
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000, 10, locationSpeed);
        if (getView() != null) {
            final TextView mySpeedTxt = (TextView) getView().findViewById(R.id.tkMySpeedTxt);
            if (pref.showMySpeed) {
                if (mySpeedTxt.getText().toString().equals(""))
                    mySpeedTxt.setText("0 Km/h");
            } else {
                mySpeedTxt.setText("");
            }
        }
        if (locationSpeed.getOnChangeSpeedListener() == null)
            locationSpeed.setOnChangeSpeedListener(new LocationSpeed.OnChangeSpeedListener() {
                @Override
                public void onChangeSpeed(int speed) {
                    if (getView() != null) {
                        if (pref.showMySpeed) {
                            TextView mySpeedTxt = (TextView) getView().findViewById(R.id.tkMySpeedTxt);
                            if (mySpeedTxt != null)
                                mySpeedTxt.setText(speed + " Km/h");
                        }
                        if (pref.showAddress && micView.getState() != HEARING) {
                            TextView locationTxt = (TextView) getView().findViewById(R.id.tkTalkerTxt);
//                            locationTxt.setText(locationSpeed.getAddress());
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
                ((TextView) getView().findViewById(R.id.tkTalkerTxt)).setText(address);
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

        if (keyAction == KeyEvent.ACTION_UP) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_VOLUME_DOWN:
                case KeyEvent.KEYCODE_VOLUME_UP:
                    if (!pref.useVolumeBtnPtt) return true;
                case KeyEvent.KEYCODE_MEDIA_PLAY:
                case KeyEvent.KEYCODE_MEDIA_STOP:
                case KeyEvent.KEYCODE_HEADSETHOOK:
                    service.onPttEvent(keyAction);
                    return true;
            }
        } else if (keyAction == KeyEvent.ACTION_DOWN) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_VOLUME_DOWN:
                    if (!pref.useVolumeBtnPtt) {
//                        VolumeClass.getInstance().decreaseVolume();
                        return false;
                    }
                case KeyEvent.KEYCODE_VOLUME_UP:
                    if (!pref.useVolumeBtnPtt) {
//                        VolumeClass.getInstance().increaseVolume();
                        return false;
                    }
                case KeyEvent.KEYCODE_MEDIA_PLAY:
                case KeyEvent.KEYCODE_MEDIA_STOP:
                case KeyEvent.KEYCODE_HEADSETHOOK:
                    service.onPttEvent(keyAction);
                    return true;

            }
        }
        return false;
    }

    public void registerMicKeyBroadcastReceiver() {

        if (micKeyBroadcastReceiver == null)
            micKeyBroadcastReceiver = new BroadcastReceiver() {
                float volume;

                @Override
                public void onReceive(Context context, Intent intent) {
                    String action = intent.getAction();
                    WsLog.w(action + "??");
                    if (action.equals(GlobalVars.IntentKeyMediaButton)) {
                        onMicTouch(MotionEvent.ACTION_DOWN);
                    } else if ("android.media.VOLUME_CHANGED_ACTION".equals(action)) {
                        Integer changedVolume = (Integer) intent.getExtras().get("android.media.EXTRA_VOLUME_STREAM_VALUE");
                        WsLog.i("volume:" + changedVolume);


                    } else if (Intent.EXTRA_KEY_EVENT.equals(action)) {

                        WsLog.w("EXTRA_KEY_EVENT:");
                    } else if (GlobalVars.IntentKeySeecodeBtnPress.equals(action)) {
                        if (!isPaused) {
                            onMicTouch(MotionEvent.ACTION_DOWN);
                        }
                    } else if (GlobalVars.IntentKeySeecodeBtnRelease.equals(action)) {
                        if (!isPaused) {
                            onMicTouch(MotionEvent.ACTION_UP);
                        }
                    } else {

                        try {
                            this.abortBroadcast();
                        } catch (RuntimeException re) {

                        }
                    }
                }
            };

        if (flagMicKeyReceiverRegistered) {
            try {
                unregisterMicKeyBroadcastReceiver();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        IntentFilter filter = new IntentFilter();
        filter.addAction(GlobalVars.IntentKeyMediaButton);
        filter.addAction(GlobalVars.IntentKeySeecodeBtnRelease);
        filter.addAction(GlobalVars.IntentKeySeecodeBtnPress);
//        filter.addAction(Intent.EXTRA_KEY_EVENT);
//        filter.addAction("android.media.VOLUME_CHANGED_ACTION");

        //filter.addAction("android.bluetooth.headset.action.VENDOR_SPECIFIC_HEADSET_EVENT");
//        filter.setPriority(IntentFilter.SYSTEM_HIGH_PRIORITY);
        filter.setPriority(65535);
        ContextCompat.registerReceiver(getActivity(), micKeyBroadcastReceiver, filter, ContextCompat.RECEIVER_EXPORTED);
        flagMicKeyReceiverRegistered = true;
    }

    public void unregisterMicKeyBroadcastReceiver() {
        if (flagMicKeyReceiverRegistered)
            getActivity().unregisterReceiver(micKeyBroadcastReceiver);
        flagMicKeyReceiverRegistered = false;
    }

    public void destroy() {

        if (socketInstence().isPlaying())
            socketInstence().stopPlay();
        if (socketInstence().isRecording())
            socketInstence().stopRecord();

        stopThreads();

/*        new Thread(new Runnable() {
            @Override
            public void run() {
                socketInstence().finish();
            }
        }).start();
*/
        if (onOperatorListenHandler != null) {
            onOperatorListenHandler.removeCallbacksAndMessages(null);
            onOperatorListenHandler = null;
        }
        if (publishCountdownHandler != null) {
            publishCountdownHandler.removeCallbacksAndMessages(null);
            publishCountdownHandler = null;
        }
        if (subscribeCountdownHandler != null) {
            subscribeCountdownHandler.removeCallbacksAndMessages(null);
            subscribeCountdownHandler = null;
        }
        if (trafficHandler != null) {
            trafficHandler.removeCallbacksAndMessages(null);
            trafficHandler = null;
        }

        if (trafficHandler != null) {
            trafficHandler.removeCallbacksAndMessages(null);
            trafficHandler = null;
        }

//        socketInstence().finish();
        LocationSpeed.getInstance().stop();
        unregisterReceivers();
        TTSClass.ttsInstecne().release();
    }

    public void stopThreads() {
        socketInstence().stopOpReader();
        socketInstence().stopKeepConnection();
        socketInstence().releasePlayer();
        socketInstence().stopRecord();
    }

    void registerEarphoneReceiver() {
        if (earphoneIntentReceiver == null) {
            earphoneIntentReceiver = new EarphoneIntentReceiver();
            earphoneIntentReceiver.setOnstatusChangeListener(new EarphoneIntentReceiver.OnStatusChangeListener() {
                @Override
                public void onChange(boolean connected) {
                    LinearLayout layout = getView().findViewById(R.id.tkMyEarphoneLayout);
                    layout.setVisibility(connected ? View.VISIBLE : View.INVISIBLE);
                    ImageView tkMyBluetoothImg = getView().findViewById(R.id.tkBluetoothImg);
                    if (tkMyBluetoothImg == null) return;
                    tkMyBluetoothImg.setVisibility(View.INVISIBLE);
                }
            });
        }
        IntentFilter filter = new IntentFilter(Intent.ACTION_HEADSET_PLUG);
        getActivity().registerReceiver(earphoneIntentReceiver, filter);
    }

    void registerPhoneCall() {
        /*
        WtCallReceiver.setCallEventListener(new WtCallReceiver.OnCallEventListener() {
            @Override
            public void onCallStarted() {
                if (micView == null) return;

                switch (micView.getState()) {
                    case TALKING:
                        getActivity().runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (emergencyCall) stopEmergencyCall();
                                else stopPublishing();
                            }
                        });
                        socketInstence().sendOpInThread(buildOpStr(OperaterCode.OpPublishInterrupted, false));
                        break;
                    case HEARING:
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                socketInstence().stopPlay();
                            }
                        }).start();
                        break;
                }
            }

            @Override
            public void onCallEnded() {
                BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getActivity());

                switch (micView.getState()) {
                    case HEARING:
                        new Thread() {
                            @Override
                            public void run() {
                                try {
                                    socketInstence().startPlay();
                                } catch (IOException e) {
                                    e.printStackTrace();
                                }
                            }
                        }.start();
                        break;
                }
            }
        });
        */

        WtCallReceiver.setCallEventHandler(new Handler(new Handler.Callback() {
            @Override
            public boolean handleMessage(Message message) {
                switch (message.what) {
                    case WtCallReceiver.CallEvent_CallStarted:
                        if (micView == null) return true;

                        switch (micView.getState()) {
                            case TALKING:
                                WsLog.v("stop talking");
                                socketInstence().sendOpInThread(buildOpStr(OperaterCode.OpPublishInterrupted, false));
                                if (emergencyCall) stopEmergencyCall();
                                else stopPublishing();
                                break;
                            case HEARING:
                                WsLog.v("stop paying");
                                new Thread(new Runnable() {
                                    @Override
                                    public void run() {
                                        socketInstence().pausePlayer();
                                    }
                                }).start();
                                break;
                        }
                        break;

                    case WtCallReceiver.CallEvent_CallEnded:
                        BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getActivity());

                        switch (micView.getState()) {
                            case HEARING:
                                WsLog.v("start hearing");

                                new Thread() {
                                    @Override
                                    public void run() {
                                        try {
                                            Thread.sleep(1000);
//                                            socketInstence().clearPlayerInputStream();
                                            socketInstence().startPlay();
                                        } catch (IOException e) {
                                            e.printStackTrace();
                                        } catch (InterruptedException e) {
                                            e.printStackTrace();
                                        }
                                    }
                                }.start();
                                break;
                        }

                        break;
                }
                return true;
            }
        }));

        IntentFilter filter = new IntentFilter("android.intent.action.PHONE_STATE");
        filter.addAction("android.intent.action.NEW_OUTGOING_CALL");
        getActivity().registerReceiver(WtCallReceiver.getInstance(), filter);
    }

    boolean isReceiverRegistered = false;

    void registerReceivers() {
        registerPhoneCall();
//        registerMicKeyBroadcastReceiver();
        BluetoothManager.btInstance().registerBluetoothReceiver(getActivity());
        BluetoothManager.btInstance().setOnBluetoothStatusListener(new BluetoothManager.OnBluetoothStatusListener() {
            @Override
            public void onChange(final boolean connected) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        socketInstence().releasePlayer();
                        WsLog.e("bluetooth changed:releasePlayer");
                    }
                }).start();
                getActivity().runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        ((ImageView) getView().findViewById(R.id.tkBluetoothImg)).setImageResource(connected ? R.drawable.bluetooth_on : R.drawable.bluetooth_off);
//                        setupVolumeControl();
                    }
                });
            }
        });
        BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getActivity());
        BeepSoundOperator.getInstance(); // init beep sound

        registerEarphoneReceiver();
        IntentFilter filter = new IntentFilter("android.net.conn.CONNECTIVITY_CHANGE");
        getActivity().registerReceiver(NetworkStateReceiver.getInstance(), filter);

        AudioManager mAudioManager = (AudioManager) getActivity().getSystemService(Context.AUDIO_SERVICE);
        ComponentName mReceiverComponent = new ComponentName(getActivity(), MediaButtonIntentReceiver.class);
        mAudioManager.registerMediaButtonEventReceiver(mReceiverComponent);
        isReceiverRegistered = true;
    }

    public void unregisterReceivers() {
        try {
            getActivity().unregisterReceiver(NetworkStateReceiver.getInstance());
        } catch (Exception e) {
        }
//        unregisterMicKeyBroadcastReceiver();
        BluetoothManager.btInstance().unregisterBluetoothReceiver(getActivity());
        if (earphoneIntentReceiver != null) {
            try {
                getActivity().unregisterReceiver(earphoneIntentReceiver);
            } catch (Exception e) {
            }
        }
        if (receiverFcm != null)
            LocalBroadcastManager.getInstance(getActivity()).unregisterReceiver(receiverFcm);
        try {
            getActivity().unregisterReceiver(WtCallReceiver.getInstance());
        } catch (Exception e) {
        }
        isReceiverRegistered = false;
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
                UserEntity user = SharedPreferencesCache.getCurrentUser();
                if (getView() != null) {
                    String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
                    if (nickname.isEmpty())
                        nickname = user.user_nickname;
                    ((TextView) getView().findViewById(R.id.tkTalkerTxt)).setText(nickname);
                }
            }
        });
        getFragmentManager().beginTransaction().add(R.id.container_main, preferenceFragment).addToBackStack(null).commit();

    }

    private void openCallSmsFragment() {
        if (GlobalVars.ChannelId.isEmpty() || GlobalVars.ChannelTitle == null || GlobalVars.ChannelTitle.equals("")) {
            AlertDialog.Builder alert = new AlertDialog.Builder(getActivity());
            alert.setMessage("채널에 입장한 후에 사용할 수 있습니다.");
            alert.show();
            return;
        }
        Fragment f = getFragmentManager().findFragmentByTag(CallSmsListFragment.TAG);
        if (f instanceof CallSmsListFragment) {
            getFragmentManager().popBackStackImmediate(f.getClass().getName(), 0);
        } else {

            CallSmsListFragment fragment = CallSmsListFragment.newInstance();
            fragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
            fragment.show(getFragmentManager(), CallSmsListFragment.TAG);
        }
    }

    private void openChannelList() {
        Fragment f = getFragmentManager().findFragmentByTag(ChannelListFragment.TAG);
        if (f instanceof ChannelListFragment) {
            getFragmentManager().popBackStackImmediate(f.getClass().getName(), 0);
        } else {

            ChannelListFragment fragment = ChannelListFragment.newInstance();
            fragment.setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);
            fragment.setOnClickChannelChangeListener(new OnClickChannelChangeListener() {
                @Override
                public void changeChannel(ChannelsEntity channel) {
                    joinChannel(channel);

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

        ((TextView) getView().findViewById(R.id.tkChannelsBt)).setText(getString(R.string.channel) + cid);
        ((TextView) getView().findViewById(R.id.tkChannelNameTv)).setText(IndividualClass.buildChannelTitle(curUser));
        ((TextView) getView().findViewById(R.id.tkUsersCounterBt)).setText("");
    }

    //개인 요청
    void onIndividualRequest(final OperatorEntity op) {

        switch (micView.getState()) {
            case HEARING:
                stopSubscribe();
                break;
            case TALKING:
                if (emergencyCall) stopEmergencyCall();
                else stopPublishing();
                break;
        }

        String channelTitle = IndividualClass.buildChannelTitle(op.user);
        GlobalVars.ChannelId = op.cid;
        GlobalVars.ChannelTitle = channelTitle;

        new Thread(new Runnable() {
            @Override
            public void run() {
                OperatorEntity mediaOp = new OperatorEntity(OperaterCode.OpRecieverInfo);
                mediaOp.cid = op.cid;

                try {
                    socketInstence().sendOp(socketInstence().getMediaSocket(), buildOpStr(mediaOp, true));
                } catch (IOException e) {
                    e.printStackTrace();
                }

                if (SharedPreferencesCache.getPreference().tts && !WtCallReceiver.isOnCall()) {
                    try {
//                        socketInstence().startPlay();
                        Thread.sleep(500);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    TTSClass.ttsInstecne().speech(op.user.user_nickname + getString(R.string.indi_text));
//                    socketInstence().stopPlay();
                } else {
                }

            }
        }).start();

        OperatorEntity chatOp = new OperatorEntity(OperaterCode.OpUserInfo);
        chatOp.cid = op.cid;
        socketInstence().sendOpInThread(buildOpStr(chatOp, true));

        ((Button) getView().findViewById(R.id.tkChannelsBt)).setText(getString(R.string.channel) + op.cid);
        ((TextView) getView().findViewById(R.id.tkChannelNameTv)).setText(channelTitle);

    }

    private void animationMember(final OperatorEntity op) {
        ((Button) getView().findViewById(R.id.tkUsersCounterBt)).setText(getString(R.string.UserCountInChannel) + op.chUs);

        //todo 사진 애니메이션
        /*
        final Animation slide;
        switch (op.code) {
            case OperaterCode.OpUserEnterChannel:
                slide = new TranslateAnimation(
                        Animation.RELATIVE_TO_SELF, 0.0f,
                        Animation.RELATIVE_TO_SELF, 0,
                        Animation.RELATIVE_TO_SELF, -4.0f,
                        Animation.RELATIVE_TO_SELF, 0f);
                break;
            case OperaterCode.OpUserLeaveChannel:
                slide = new TranslateAnimation(
                        Animation.RELATIVE_TO_SELF, 0.0f,
                        Animation.RELATIVE_TO_SELF, 0.0f,
                        Animation.RELATIVE_TO_SELF, 0.0f,
                        Animation.RELATIVE_TO_SELF, -4.0f);
                break;
            default:
                return;
        }

        if (SharedPreferencesCache.getPreference().showPhotoAnimation && op.user != null && op.user.user_picture != null && !op.user.user_picture.isEmpty()) {
            ImageLoader.getInstance().loadImage(GlobalVars.GetUserPictureFullPath(op.user.user_picture),
                    new SimpleImageLoadingListener() {
                        @Override
                        public void onLoadingComplete(String imageUri, View v, Bitmap loadedImage) {
                            super.onLoadingComplete(imageUri, v, loadedImage);

                            Bitmap rounded = WsBitmapTools.getRoundedBitmap(loadedImage, null);
                            if (rounded == null) return;

                            ViewGroup.LayoutParams params = animMemberView.getLayoutParams();
                            params.width = micView.getWidth();
                            params.height = micView.getHeight();
                            int[] location = new int[2];
                            micView.getLocationInWindow(location);
                            WsLog.w("micview: left:" + location[0] + " top:" + location[1]);
                            animMemberView.setLayoutParams(params);
                            animMemberView.setX(WsUtils.getRelativeLeft(micView));
                            animMemberView.setY(WsUtils.getRelativeTop(micView) - WsUtils.getStatusBarHeight(getResources()));
//                            animMemberView.setBackground(new RoundedAvatarDrawable(loadedImage));
                            animMemberView.setBackground(new BitmapDrawable(getResources(), rounded));
                            animMemberView.setVisibility(View.INVISIBLE);

                            animMemberView.getLocationInWindow(location);
                            WsLog.w("micview: left:" + location[0] + " top:" + location[1]);

                            slide.setDuration(1000);
                            slide.setFillAfter(false);
                            slide.setFillEnabled(false);
                            animMemberView.startAnimation(slide);

                        }

                    });
        }
        */
    }

    private void openShopFragment() {

        ShopFragment fragment = ShopFragment.newInstance();
        fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        fragment.show(getFragmentManager(), ShopFragment.TAG);

    }

    @Override
    public void onStart() {
        WsLog.d("onStart");
        super.onStart();

        /*Context c = BaseApplication.getApplication().getApplicationContext();
        Intent i = new Intent(c, FloatingService.class);
        ContextCompat.startForegroundService(c, i);        // 없으면 기동
        c.bindService(i, conn, Context.BIND_AUTO_CREATE);*/
    }

    @Override
    public void onResume() {
        super.onResume();
        WsLog.d("onResume");
        getActivity().stopService(new Intent(getActivity(), FloatingButtonService.class));

        /*if (GlobalVars.ChannelId != null && !GlobalVars.ChannelId.isEmpty()) {
            socketInstence().checkSockets();
            BluetoothManager.btInstance().checkBluetoothConnectionWithThread(getActivity());
        }
        VolumeClass.getInstance().resetVolume();
        getActivity().stopService(new Intent(getActivity(), FloatingService.class));
        registerMicKeyBroadcastReceiver();
        super.onResume();
        setupSocketInstance();
        ChannelsEntity channel = SharedPreferencesCache.getLastChannel();
        if (channel != null) {
            joinChannel(channel);
        }*/

    }

    @Override
    public void onPause() {
        super.onPause();
        getActivity().startService(new Intent(getActivity(), FloatingButtonService.class));

        /*if(bound){
            try{
                getActivity().unbindService(conn);
            } catch (Exception e){
                WsLog.e(e.toString());
            }
            bound = false;
            service=null;
        }
        context.stopService(new Intent(context, TalkieService.class));
        context.unbindService(conn);*/

        /*isPaused = true;
        try {
            unregisterMicKeyBroadcastReceiver();
        }catch (Exception e){
            e.printStackTrace();
        }

        if(micView.getState() == TALKING){
            stopPublishingAndShowService();
        }else {
            PreferenceEntity preference = SharedPreferencesCache.getPreference();
            if(isPaused && preference.showFloating){
//                unregisterReceiverxs();
                if(GlobalVars.ChannelId != null && !GlobalVars.ChannelId.isEmpty() && !GlobalVars.ChannelTitle.equals("")){
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Context c = BaseApplication.getApplication().getApplicationContext();
                        Intent i = new Intent(c, FloatingService.class);
//                        ContextCompat.startForegroundService(c, i);        // 없으면 기동
//                        c.bindService(i, conn, Context.BIND_AUTO_CREATE);
                        getActivity().startForegroundService(new Intent(getActivity(), FloatingService.class));
                    }else {
                        getActivity().startService(new Intent(getActivity(), FloatingService.class));

                    }
                }
            }
        }*/

//        destroy();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        micView = null;
        tvTalker = tvTalkerSpeed = tvChannelName = tvMyName = null;
        btRemain = null;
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
        Context context = getActivity();
        try {
            LocalBroadcastManager.getInstance(context).unregisterReceiver(stateReceiver);
            LocalBroadcastManager.getInstance(context).unregisterReceiver(dialogReceiver);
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


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ImageLoaderInit.initIfNeeded(getActivity());

        Intent intent = new Intent(getActivity(), TalkieService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getActivity().startForegroundService(intent);   // Android 8.0 이상에서는 반드시 이렇게 시작해야 함
        } else {
            getActivity().startService(intent);
        }
        getActivity().bindService(intent, conn, Context.BIND_AUTO_CREATE);

        LocalBroadcastManager.getInstance(getActivity())
                .registerReceiver(stateReceiver, new IntentFilter(TalkieService.ACTION_STATE));

        LocalBroadcastManager.getInstance(getActivity())
                .registerReceiver(myEarphoneReceiver, new IntentFilter(TalkieService.EARPHONE_STATE));
        LocalBroadcastManager.getInstance(getActivity())
                .registerReceiver(talkerEarphoneReceiver, new IntentFilter(TalkieService.TALKER_EARPHONE_STATE));
        LocalBroadcastManager.getInstance(getActivity())
                .registerReceiver(dialogReceiver, new IntentFilter(TalkieService.DIALOG_STATE));

        if(SharedPreferencesCache.getLastChannel() == null){
            openChannelList();

        }

/*        ImageLoaderInit.initIfNeeded(getActivity());

        setupSocketInstance();
        TTSClass.ttsInstecne().initialize();
        registerReceivers();*/
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        final View view = inflater.inflate(R.layout.fragment_talkie, container, false);

        tvTalker = view.findViewById(R.id.tkTalkerTxt);
        tvTalkerSpeed = view.findViewById(R.id.tkTalkerSpeedTxt);
        tvChannelName = view.findViewById(R.id.tkChannelNameTv);
        tvMyName = view.findViewById(R.id.tkMyNameTv);
        btRemain = view.findViewById(R.id.tkTimeRemainsBt);


        view.findViewById(R.id.tkChannelsBt).setOnClickListener(this);
        view.findViewById(R.id.tkCallSmsBt).setOnClickListener(this);
        view.findViewById(R.id.tkShutdownBt).setOnClickListener(this);
        view.findViewById(R.id.tkTripBt).setOnClickListener(this);
        view.findViewById(R.id.tkBusLinkBt).setOnClickListener(this);
        view.findViewById(R.id.tkCreateChannelBt).setOnClickListener(this);
        view.findViewById(R.id.tkUsersCounterBt).setOnClickListener(this);
        view.findViewById(R.id.tkEmergencyBt).setOnClickListener(this);
        view.findViewById(R.id.tkPreferenceBt).setOnClickListener(this);
        view.findViewById(R.id.tkTimeRemainsBt).setOnClickListener(this);
        view.findViewById(R.id.tkIndividualChannelBt).setOnClickListener(this);
        view.findViewById(R.id.tkShopBt).setOnClickListener(this);

        view.findViewById(R.id.btnShare).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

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

                            // 공유할 텍스트 (앱 링크나 설명 등)
                            Intent shareIntent = new Intent(Intent.ACTION_SEND);
                            shareIntent.setType("text/plain");
                            shareIntent.putExtra(Intent.EXTRA_TEXT, uri.toString());

                            // 시스템 기본 공유창 띄우기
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
        });

        UserEntity user = SharedPreferencesCache.getCurrentUser();
        String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
        if (nickname == null || nickname.isEmpty())
            nickname = SharedPreferencesCache.getCurrentUser().user_nickname;

        if (user != null && tvMyName != null) tvMyName.setText(nickname);
        if (GlobalVars.ChannelId != null && !GlobalVars.ChannelId.isEmpty() && !GlobalVars.ChannelTitle.equals("")) {
            ((TextView) view.findViewById(R.id.tkChannelNameTv)).setText(GlobalVars.ChannelTitle);
            ((Button) view.findViewById(R.id.tkUsersCounterBt)).setText("접속자:"+GlobalVars.ChannelUserCount);
        }
        LinearLayout layoutMic = view.findViewById(R.id.tkLayoutMic);

        micView = new MicView(getActivity());
        layoutMic.addView(micView);
        layoutMic.setOnTouchListener(this);
        layoutMic.requestFocus();

        setupVolumeControl(view);

        Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(this::startForegroundNotification, 3000);

        return view;
    }

    private void startForegroundNotification() {
        Intent serviceIntent = new Intent(getContext(), ForegroundNotiService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(getContext(), serviceIntent);
        } else {
            getContext().startService(serviceIntent);
        }
    }

    Uri getAppLink(View v) {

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

        final View view = getView();

/*        LinearLayout layoutMic = (LinearLayout) view.findViewById(R.id.tkLayoutMic);
        micView = new MicView(getActivity());
        layoutMic.addView(micView);
        micView.invalidate();
//        layoutMic.setOnClickListener(this);
        layoutMic.setOnTouchListener(this);
        //  shutter key code = 66 = enter key. 기본 포커스 주자.
        layoutMic.requestFocus();*/

//        animMemberView = (ImageView) view.findViewById(R.id.tkAnimMemberView);

        setupTrafficCalc();
//        setupVolumeControl();


        startLocationSpeed();
        SppClient.sppInstance().startSppSocket(null);
    }
}