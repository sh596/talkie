package com.windnsoft.smartwalkietalkie.Talkie;

import android.Manifest;
import android.app.Activity;
import android.app.DialogFragment;
import android.app.Fragment;
import android.bluetooth.BluetoothDevice;
import android.companion.CompanionDeviceManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.media.AudioManager;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ToggleButton;

import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;

import com.google.gson.GsonBuilder;
import com.nostra13.universalimageloader.core.ImageLoader;
import com.nostra13.universalimageloader.core.listener.SimpleImageLoadingListener;
import com.nostra13.universalimageloader.utils.DiskCacheUtils;
import com.nostra13.universalimageloader.utils.MemoryCacheUtils;
import com.windnsoft.smartwalkietalkie.Bluetooth.BluetoothConnectFragment;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.ImageLoaderInit;
import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.General.TakeFromCameraAndGallery;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.ResponseCodes;
import com.windnsoft.smartwalkietalkie.Http.ResponseMessageEntity;
import com.windnsoft.smartwalkietalkie.MainActivity;
import com.windnsoft.smartwalkietalkie.MediaControl.AACPlayer;
import com.windnsoft.smartwalkietalkie.MediaControl.SilentPlayer;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Users.NicknameChangeFragment;
import com.windnsoft.smartwalkietalkie.Users.PrivacyPolicyFragment;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;
import com.windnsoft.smartwalkietalkie.Users.UsersOperator;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;


public class  PreferenceFragment extends Fragment implements View.OnClickListener {
    public static final String TAG = "PreferenceFragment";
    TakeFromCameraAndGallery mCameraPicture;
    String pathPictureFile;
    private SoundSelectFragment soundSelectFragment;
    OnCompleteListener onCompleteListener;

    public static PreferenceFragment newInstance() {
        PreferenceFragment fragment = new PreferenceFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mCameraPicture = new TakeFromCameraAndGallery(this);
        pathPictureFile = getActivity().getCacheDir().toString() + "/temp.png";
        soundSelectFragment = SoundSelectFragment.newInstance();
        setRetainInstance(true);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        final View view = inflater.inflate(R.layout.fragment_preferences, container, false);

        drawUserPicture(view);

        view.findViewById(R.id.prefHomeIb).setOnClickListener(this);
        view.findViewById(R.id.prefCloseIb).setOnClickListener(this);
//        view.findViewById(R.id.prefBluetoothBt).setOnClickListener(this);
        view.findViewById(R.id.prefPhotoBt).setOnClickListener(this);
        view.findViewById(R.id.prefNicknameBt).setOnClickListener(this);
        view.findViewById(R.id.prefNoticeBt).setOnClickListener(this);
        view.findViewById(R.id.prefQuestionBt).setOnClickListener(this);
        view.findViewById(R.id.prefPeraonalAgreementBt).setOnClickListener(this);
        view.findViewById(R.id.prefLanguageBt).setOnClickListener(this);
        view.findViewById(R.id.prefBLEBt).setOnClickListener(this);
        view.findViewById(R.id.prefSelectStartSound).setOnClickListener(this);
        view.findViewById(R.id.prefSelectFinishSound).setOnClickListener(this);

        PreferenceEntity preference = SharedPreferencesCache.getPreference();
        ToggleButton prefPttToggleTb = ((ToggleButton) view.findViewById(R.id.prefPttToggleTb));
        ToggleButton prefVolumeBtnPttTb = ((ToggleButton) view.findViewById(R.id.prefVolumePttTb));
        ToggleButton prefUseVoicePttTb = ((ToggleButton) view.findViewById(R.id.prefUseVoicePttTb));

        RadioButton prefVoiceCallVolumeBtnTb = view.findViewById(R.id.prefVoiceCallVolumeTb);
        RadioButton prefMediaVolumeBtnTb = view.findViewById(R.id.prefMediaVolumeTb);
        ToggleButton prefTTSTb = ((ToggleButton) view.findViewById(R.id.prefTtsTb));
        ToggleButton prefMySpeedTb = ((ToggleButton) view.findViewById(R.id.prefMySpeedTb));
        ToggleButton prefFloating = ((ToggleButton) view.findViewById(R.id.prefFloating));
        ToggleButton prefTimeExtension = ((ToggleButton) view.findViewById(R.id.prefTimeExtension));
        ToggleButton prefTrafficTip = ((ToggleButton) view.findViewById(R.id.prefTrafficTip));

        ToggleButton prefBeepTb = ((ToggleButton) view.findViewById(R.id.prefBeepTb));
        ToggleButton prefBeepFinishTb = ((ToggleButton) view.findViewById(R.id.prefBeepStopTb));
        ToggleButton prefMemberChannelTb = ((ToggleButton) view.findViewById(R.id.prefMemberChannelTb));
        ToggleButton prefPhotoAnimationTb = ((ToggleButton) view.findViewById(R.id.prefPhotoAnimationTb));
        ToggleButton prefLocationTb = ((ToggleButton) view.findViewById(R.id.prefLocationTb));
        ToggleButton prefUseJoinChannelTTSTb = ((ToggleButton) view.findViewById(R.id.prefUseJoinChannelTTSTb));
        ToggleButton prefOnCallStartNotiTb = ((ToggleButton) view.findViewById(R.id.prefOnCallStartNotiTb));
        ToggleButton prefOnCallEndNotiTb = ((ToggleButton) view.findViewById(R.id.prefOnCallEndNotiTb));


        prefPttToggleTb.setOnClickListener(this);
        prefPttToggleTb.setChecked(preference.pttBtnToggle);
        prefPttToggleTb.setText(preference.pttBtnToggle ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefVolumeBtnPttTb.setOnClickListener(this);
        prefVolumeBtnPttTb.setChecked(preference.useVolumeBtnPtt);
        prefVolumeBtnPttTb.setText(preference.useVolumeBtnPtt ? getString(R.string.btn_on) : getString(R.string.btn_off));


        prefUseVoicePttTb.setOnClickListener(this);
        prefUseVoicePttTb.setChecked(preference.useVoicePtt);
        prefUseVoicePttTb.setText(preference.useVoicePtt ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefMediaVolumeBtnTb.setOnClickListener(this);
        prefMediaVolumeBtnTb.setChecked(preference.useMediaVolume);

        prefVoiceCallVolumeBtnTb.setOnClickListener(this);
        prefVoiceCallVolumeBtnTb.setChecked(!preference.useMediaVolume);

        prefTTSTb.setOnClickListener(this);
        prefTTSTb.setChecked(preference.tts);
        prefTTSTb.setText(preference.tts ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefMySpeedTb.setOnClickListener(this);
        prefMySpeedTb.setChecked(preference.showMySpeed);
        prefMySpeedTb.setText(preference.showMySpeed ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefFloating.setOnClickListener(this);
        prefFloating.setChecked(preference.showFloating);
        prefFloating.setText(preference.showFloating ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefTimeExtension.setOnClickListener(this);
        prefTimeExtension.setChecked(preference.useTimeExtension);
        prefTimeExtension.setText(preference.useTimeExtension ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefTrafficTip.setOnClickListener(this);
        prefTrafficTip.setChecked(preference.showTrafficTip);
        prefTrafficTip.setText(preference.showTrafficTip ? getString(R.string.btn_on) : getString(R.string.btn_off));


        prefBeepTb.setOnClickListener(this);
        prefBeepTb.setChecked(preference.beepOnStartTalk);
        prefBeepTb.setText(preference.beepOnStartTalk ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefBeepFinishTb.setOnClickListener(this);
        prefBeepFinishTb.setChecked(preference.beepOnFinishTalk);
        prefBeepFinishTb.setText(preference.beepOnStartTalk ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefMemberChannelTb.setOnClickListener(this);
        prefMemberChannelTb.setChecked(preference.joinedChannel);
        prefMemberChannelTb.setText(preference.joinedChannel ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefLocationTb.setOnClickListener(this);
        prefLocationTb.setChecked(preference.showAddress);
        prefLocationTb.setText(preference.showAddress ? getString(R.string.btn_on) : getString(R.string.btn_off));


        prefUseJoinChannelTTSTb.setOnClickListener(this);
        prefUseJoinChannelTTSTb.setChecked(preference.useJoinChannelTTS);
        prefUseJoinChannelTTSTb.setText(preference.useJoinChannelTTS ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefOnCallStartNotiTb.setOnClickListener(this);
        prefOnCallStartNotiTb.setChecked(preference.useOnCallStartNoti);
        prefOnCallStartNotiTb.setText(preference.useOnCallStartNoti ? getString(R.string.btn_on) : getString(R.string.btn_off));

        prefOnCallEndNotiTb.setOnClickListener(this);
        prefOnCallEndNotiTb.setChecked(preference.useOnCallEndNoti);
        prefOnCallEndNotiTb.setText(preference.useOnCallEndNoti ? getString(R.string.btn_on) : getString(R.string.btn_off));

        if (preference.showPhotoAnimation) {
            preference.showPhotoAnimation = false;
            SharedPreferencesCache.setPreference(preference);
            prefPhotoAnimationTb.setOnClickListener(this);
            prefPhotoAnimationTb.setChecked(preference.showPhotoAnimation);
            prefPhotoAnimationTb.setText(preference.showPhotoAnimation ? getString(R.string.btn_on) : getString(R.string.btn_off));
        }

        UserEntity user = SharedPreferencesCache.getCurrentUser();
        String nick = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
        if (nick.isEmpty()) nick = user.user_nickname;
        ((TextView) view.findViewById(R.id.prefNicknameTv)).setText(user.user_nickname);

        PackageInfo pi = null;
        try {
            pi = getActivity().getPackageManager().getPackageInfo(getActivity().getPackageName(), 0);
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, e.getMessage());
        }
        String appVersion = pi.versionName;
        int appCode = pi.versionCode;
        ((TextView) view.findViewById(R.id.prefVersionTv)).setText(appVersion);

        return view;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        if (mCameraPicture != null)
            mCameraPicture.onRestoreInstanceState(savedInstanceState);
        super.onActivityCreated(savedInstanceState);
        setupVolumeControl();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        if (mCameraPicture != null)
            mCameraPicture.onSaveInstanceState(outState);
        //		outState.putString(Key_CameraFile,mCameraFile);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onViewStateRestored(Bundle savedInstanceState) {
        if (mCameraPicture != null)
            mCameraPicture.onRestoreInstanceState(savedInstanceState);
        super.onViewStateRestored(savedInstanceState);
    }

    public boolean isOwnRequest(int requestCode) {
        return (mCameraPicture.isRequested(requestCode));
    }

    @Override
    public void onDetach() {
        super.onDetach();
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        savePreferences(null);
        PreferenceEntity p = SharedPreferencesCache.getPreference();
        if (onCompleteListener != null) {
            onCompleteListener.onComplete(null);
        }
    }

    public PreferenceFragment setOnCompleteListener(OnCompleteListener onCompleteListener) {
        this.onCompleteListener = onCompleteListener;
        return this;
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void openBluetoothFragment() {
        BluetoothConnectFragment fragment = BluetoothConnectFragment.newInstance();
        fragment.show(getFragmentManager(), BluetoothConnectFragment.TAG);
    }

    private void initSoundUri(){
        RingtoneManager manager = new RingtoneManager(BaseApplication.getApplication());
        manager.setType(RingtoneManager.TYPE_NOTIFICATION);
        Cursor cursor = manager.getCursor();

        String startSound = SharedPreferencesCache.getPreference().startSound;
        String finishSound = SharedPreferencesCache.getPreference().finishSound;

        for(int i = 0; i < cursor.getCount(); i++) {
            String title = manager.getRingtone(i).getTitle(BaseApplication.getApplication());
            if(startSound.equals(title)){
                GlobalVars.startSoundUri = manager.getRingtoneUri(i);
            }
            if(finishSound.equals(title)){
                GlobalVars.finishSoundUri = manager.getRingtoneUri(i);
            }
        }
    }
    private void openStartSoundFragment() {
        soundSelectFragment.setListener(
                new OnCompleteListener() {
                    @Override
                    public void onComplete(Object obj) {

                        PreferenceEntity preference = SharedPreferencesCache.getPreference();
                        try{
                            preference.startSound = (String) obj;
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    initSoundUri();
                                }
                            }).start();

                        }catch (Exception e){
                            e.printStackTrace();
                        }
                        SharedPreferencesCache.setPreference(preference);
                    }
                }
        );
        soundSelectFragment.setSound(SharedPreferencesCache.getPreference().startSound);
        soundSelectFragment.show(getFragmentManager(), SoundSelectFragment.TAG);
    }
    private void openFinishSoundFragment() {
        soundSelectFragment.setListener(
                new OnCompleteListener() {
                    @Override
                    public void onComplete(Object obj) {
                        PreferenceEntity preference = SharedPreferencesCache.getPreference();
                        try{
                            preference.finishSound = (String) obj;
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    initSoundUri();
                                }
                            }).start();
                        }catch (Exception e){
                            e.printStackTrace();
                        }
                        SharedPreferencesCache.setPreference(preference);
                    }
                }
        );
        soundSelectFragment.setSound(SharedPreferencesCache.getPreference().finishSound);
        soundSelectFragment.show(getFragmentManager(), SoundSelectFragment.TAG);
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.prefHomeIb:
                getActivity().getFragmentManager().beginTransaction().remove(this).commit();
                break;
            case R.id.prefCloseIb:
                getActivity().getFragmentManager().beginTransaction().remove(this).commit();
                break;
            case R.id.prefSelectStartSound:
                openStartSoundFragment();
                break;
            case R.id.prefSelectFinishSound:
                openFinishSoundFragment();
                break;
            case R.id.prefBLEBt:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    openBluetoothFragment();
                }
                break;
            case R.id.prefPhotoBt:
                getImageFromGallery();
                break;
            case R.id.prefNicknameBt:
                callNicknameFragment();
                break;

            case R.id.prefMediaVolumeTb:
                clickMedia(view);
                savePreferences(view);
                break;
            case R.id.prefVoiceCallVolumeTb:
                clickVoiceCall(view);
                savePreferences(view);
                break;
            case R.id.prefPttToggleTb:
            case R.id.prefVolumePttTb:
            case R.id.prefBeepTb:
            case R.id.prefMySpeedTb:
            case R.id.prefFloating:
            case R.id.prefTimeExtension:
            case R.id.prefTrafficTip:
            case R.id.prefTtsTb:
            case R.id.prefMemberChannelTb:
            case R.id.prefPhotoAnimationTb:
            case R.id.prefUseVoicePttTb:
            case R.id.prefUseJoinChannelTTSTb:
            case R.id.prefLocationTb:
                savePreferences(view);
                break;
            case R.id.prefNoticeBt:
                ((MainActivity) getActivity()).externalViewToOpenURL(getResources().getString(R.string.url_notice));
                break;
            case R.id.prefQuestionBt:
                // 문자 보낼 전화번호
                String phoneNumber = "+821098484748";

                // 문자 앱 실행 Intent
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse("sms:" + phoneNumber));

                intent.putExtra("sms_body", getString(R.string.msg_inquiry));

                try {
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(((MainActivity) getActivity()), "문자 앱을 실행할 수 없습니다.", Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.prefPeraonalAgreementBt:
                personalAgreements();
                break;
            case R.id.prefLanguageBt:
                showLanguageSetting();
                break;

        }
    }

    public void showDialog(){

    }

    // 5️⃣ GATT 연결 시작 (여기서 BLE 통신 시작)
    private void connectToDevice(BluetoothDevice device) {
        if (ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        System.out.println("선택된 기기: " + device.getName() + " / " + device.getAddress());
//        device.connectGatt(this, false, new MyGattCallback());
    }

    public void callNicknameFragment() {
        NicknameChangeFragment.newInstance().setOnCompleteListener(new OnCompleteListener() {
            @Override
            public void onComplete(Object obj) {
                ((TextView) getView().findViewById(R.id.prefNicknameTv)).setText(String.valueOf(obj));
            }
        }).show(getFragmentManager(), NicknameChangeFragment.TAG);

    }

    public void callCropFragment(final Uri bitmap) {
        CropFragment.newInstance()
                .setBitmap(bitmap)
                .setOnCompleteListener(new OnCompleteListener() {
                    @Override
                    public void onComplete(Object obj) {
                        Uri uri = (Uri)obj;
                        uploadPicture(uri.getPath());
                    }
                })
                .show(getFragmentManager(), CropFragment.TAG);

    }

    public void getImageFromGallery() {

        mCameraPicture.setSaveFilePath(getTempFile().toString());
        mCameraPicture.startIntentGallery();

//        mCameraPicture.startIntentGalleryWithCrop();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        WsLog.w(requestCode + " : " + resultCode);

        if (requestCode == 1001 && resultCode == Activity.RESULT_OK) {
            BluetoothDevice device = data.getParcelableExtra(CompanionDeviceManager.EXTRA_DEVICE);
            if (device != null) {
                connectToDevice(device);
            }
        }
        /*if (requestCode == CropImage.PICK_IMAGE_CHOOSER_REQUEST_CODE) {
            CropImage.activirty(CropImage.getActivityResult(data).getUri()).setGuidelines(CropImageView.Guidelines.ON)
                    .start(getActivity());
            return;
        }*/


        if (resultCode != Activity.RESULT_OK) return;

        switch (requestCode) {
            case TakeFromCameraAndGallery.RequestCode_GalleryCrop:
            case TakeFromCameraAndGallery.RequestCode_CameraCrop:
                Uri resultUri1 = mCameraPicture.getResultUri(data);
                if (resultUri1 == null) return;
                uploadPicture(resultUri1.toString());
                break;

            case TakeFromCameraAndGallery.RequestCode_Gallery:
                try {
                    Uri resultUriGallery = data.getData();
                    if (resultUriGallery == null)
                        resultUriGallery = mCameraPicture.getResultUri(data);
                    else {
//					String uriString = resultUriGallery.toString();
//					String galleryPath = TakeFromCameraAndGallery.getRealPathFromURI(getActivity().getApplicationContext(), data);
//
//					Util_Log.logLongInfo("---galleryPath::"+galleryPath, LogLevel.i);
//					Util_Log.logLongInfo("---uri::"+uriString, LogLevel.i);
//					resultUriGallery = Uri.fromFile(new File(galleryPath));
                    }

                    //use cropimage
                    callCropFragment(resultUriGallery);
//                    CropImage.activity(resultUriGallery)
//                            .setGuidelines(CropImageView.Guidelines.ON)
//                            .start(getActivity());



/*
                    //use mine
                    mCameraPicture.startIntentCrop(resultUriGallery, new HashMap<String, Integer>() {
                        {
                            put("aspectX", 1);
                            put("aspectY", 1);
                            put("outputX", 200);
                            put("outputY", 200);
                        }
                    });
                    */
                } catch (ActivityNotFoundException aNFE) {
                    Toast.makeText(getActivity().getBaseContext(), "이미지가 올바르지 않습니다.", Toast.LENGTH_SHORT).show();
                }

                break;

            case TakeFromCameraAndGallery.RequestCode_Camera:
                Uri resultUriCamera = mCameraPicture.getResultUri(data);
                if (resultUriCamera == null) {
                    return;
                }
                try {
                    mCameraPicture.startIntentCrop(resultUriCamera, null);
                } catch (ActivityNotFoundException aNFE) {
                    Toast.makeText(getActivity().getBaseContext(), "이미지가 올바르지 않습니다.", Toast.LENGTH_SHORT).show();
                }
                break;

            case TakeFromCameraAndGallery.RequestCode_Crop:

                String imgUri = mCameraPicture.getTempFile();
                uploadPicture(imgUri);
                break;

        }
    }


    void uploadPicture(final String file) {
        if (file == null || file.isEmpty()) {
            Toast.makeText(getActivity(), "올바르지 않은 이미지입니다.", Toast.LENGTH_SHORT).show();
            return;
        }


        UsersOperator.uploadPicture(getActivity(), new File(file), new HttpRequestAsync.OnCompleteListener() {
            @Override
            public void onSuccess(String result) {
                ResponseMessageEntity response = new GsonBuilder().create().fromJson(result, ResponseMessageEntity.class);
                if (response.code != ResponseCodes.CodeOk) {
                    onFail(result);
                    return;
                }
                UserEntity user = SharedPreferencesCache.getCurrentUser();
                user.user_picture = response.msg;
                SharedPreferencesCache.setCurrentUser(user);

                ImageLoaderInit.initIfNeeded(getActivity());
                MemoryCacheUtils.removeFromCache(GlobalVars.GetUserPictureFullPath(user.user_picture), ImageLoader.getInstance().getMemoryCache());
                DiskCacheUtils.removeFromCache(GlobalVars.GetUserPictureFullPath(user.user_picture), ImageLoader.getInstance().getDiskCache());
                drawUserPicture(getView());

//                new Thread() {
//                    public void run() {
//                        try {
//                            SocketMediaControl.socketInstence().sendUserInfo();
//                        } catch (IOException e) {
//                            e.printStackTrace();
//                        }
//
//                    }
//                }.start();

            }

            @Override
            public void onFail(String result) {
                Toast.makeText(BaseApplication.getApplication().getApplicationContext(), getString(R.string.network_failure), Toast.LENGTH_LONG).show();
                WsLog.d(result);
                WsLog.d(file);

            }

            @Override
            public void onError(int code, String result) {
                Toast.makeText(BaseApplication.getApplication().getApplicationContext(), getString(R.string.network_failure), Toast.LENGTH_LONG).show();

            }
        });
    }

    File saveBitmapTempFile(Bitmap bitmap) {

        OutputStream out = null;
        File bitmapFile = getTempFile();
        try {
            out = new FileOutputStream(bitmapFile);

            bitmap.compress(Bitmap.CompressFormat.PNG, 90, out);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                out.close();
            } catch (IOException e) {
                e.printStackTrace();

            }
        }
        return bitmapFile;
    }

    private File getTempFile() {
        File tempFile = null;
        try {
            File outputDir = getActivity().getCacheDir();
            tempFile = File.createTempFile("temp", ".png", outputDir);
        } catch (IOException e) {
            e.printStackTrace();
        }

        return tempFile;
    }

    private void clickVoiceCall(View view){
        RadioButton prefVoiceCallVolumeBtnTb = getView().findViewById(R.id.prefVoiceCallVolumeTb);
        RadioButton prefMediaVolumeBtnTb = getView().findViewById(R.id.prefMediaVolumeTb);

        prefMediaVolumeBtnTb.setChecked(!prefVoiceCallVolumeBtnTb.isChecked());
    }
    private void clickMedia(View view){
        RadioButton prefVoiceCallVolumeBtnTb = getView().findViewById(R.id.prefVoiceCallVolumeTb);
        RadioButton prefMediaVolumeBtnTb = getView().findViewById(R.id.prefMediaVolumeTb);

        prefVoiceCallVolumeBtnTb.setChecked(!prefMediaVolumeBtnTb.isChecked());
    }

    void savePreferences(View view) {
        if (view != null) {
            try{
                ToggleButton btn = (ToggleButton) view;
                ((ToggleButton) view).setText(btn.isChecked() ? getString(R.string.btn_on) : getString(R.string.btn_off));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }


        PreferenceEntity preference = SharedPreferencesCache.getPreference();
        preference.pttBtnToggle = ((ToggleButton) getView().findViewById(R.id.prefPttToggleTb)).isChecked();
        preference.useVolumeBtnPtt = ((ToggleButton) getView().findViewById(R.id.prefVolumePttTb)).isChecked();
        preference.useVoicePtt = ((ToggleButton) getView().findViewById(R.id.prefUseVoicePttTb)).isChecked();

        preference.useMediaVolume = ((RadioButton) getView().findViewById(R.id.prefMediaVolumeTb)).isChecked();



        preference.tts = ((ToggleButton) getView().findViewById(R.id.prefTtsTb)).isChecked();
        preference.beepOnStartTalk = ((ToggleButton) getView().findViewById(R.id.prefBeepTb)).isChecked();
        preference.beepOnFinishTalk = ((ToggleButton) getView().findViewById(R.id.prefBeepStopTb)).isChecked();
        preference.showMySpeed = ((ToggleButton) getView().findViewById(R.id.prefMySpeedTb)).isChecked();
        preference.showFloating = ((ToggleButton) getView().findViewById(R.id.prefFloating)).isChecked();
        preference.useTimeExtension = ((ToggleButton) getView().findViewById(R.id.prefTimeExtension)).isChecked();
        preference.showTrafficTip = ((ToggleButton) getView().findViewById(R.id.prefTrafficTip)).isChecked();
        preference.joinedChannel = ((ToggleButton) getView().findViewById(R.id.prefMemberChannelTb)).isChecked();
        preference.showPhotoAnimation = ((ToggleButton) getView().findViewById(R.id.prefPhotoAnimationTb)).isChecked();
        preference.showAddress = ((ToggleButton) getView().findViewById(R.id.prefLocationTb)).isChecked();
        preference.useJoinChannelTTS = ((ToggleButton) getView().findViewById(R.id.prefUseJoinChannelTTSTb)).isChecked();
        preference.useOnCallStartNoti = ((ToggleButton) getView().findViewById(R.id.prefOnCallStartNotiTb)).isChecked();
        preference.useOnCallEndNoti = ((ToggleButton) getView().findViewById(R.id.prefOnCallEndNotiTb)).isChecked();
        preference.ttsVolume = ((SeekBar) getView().findViewById(R.id.prefTtsVolumeSeek)).getProgress();
        preference.beepStartVolume = ((SeekBar) getView().findViewById(R.id.prefBeepStartVolumeSeek)).getProgress();
        preference.beepFinishVolume = ((SeekBar) getView().findViewById(R.id.prefBeepFinishVolumeSeek)).getProgress();

        AudioManager audioManager = getActivity().getSystemService(AudioManager.class);
        if(preference.useMediaVolume){
            audioManager.setMode(AudioManager.MODE_NORMAL);

            getActivity().setVolumeControlStream(AudioManager.STREAM_MUSIC);
        }else {
            audioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
            getActivity().setVolumeControlStream(AudioManager.STREAM_VOICE_CALL);
//            audioManager.setSpeakerphoneOn(!TalkieService.myBlu);
//            audioManager.startBluetoothSco();
//            audioManager.setBluetoothScoOn(true);
        }
        SilentPlayer.getInstance().refresh();
        if(preference.useVoicePtt){
//            HotWordManager.getInstance().startListening();
        }else {
//            HotWordManager.getInstance().stopListening();
        }

        AACPlayer.instence().initAudio();

        SharedPreferencesCache.setPreference(preference);
    }

    void drawUserPicture(final View view) {
        UserEntity user = SharedPreferencesCache.getCurrentUser();
        if (user.user_picture != null) {
            ImageLoaderInit.initIfNeeded(getActivity());
            ImageLoader.getInstance().loadImage(GlobalVars.GetUserPictureFullPath(user.user_picture), new SimpleImageLoadingListener() {
                @Override
                public void onLoadingComplete(String imageUri, View v, Bitmap loadedImage) {
                    super.onLoadingComplete(imageUri, v, loadedImage);
                    ((ImageView)view.findViewById(R.id.prefPhoto)).setImageBitmap(loadedImage);
                }
            });
        }

    }

    void personalAgreements() {
        Bundle arguments = new Bundle();
        arguments.putBoolean("one button", true);
        PrivacyPolicyFragment dialog = new PrivacyPolicyFragment();
        dialog.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        dialog.setArguments(arguments);
        dialog.show(getFragmentManager(), PrivacyPolicyFragment.TAG);

    }

    void showLanguageSetting() {
        Intent i = new Intent(android.provider.Settings.ACTION_LOCALE_SETTINGS);
        startActivity(i);
    }


    void setupVolumeControl() {
//        volumeSeekBar = (SeekBar) getView().findViewById(R.id.prefVolumeSeek);
        PreferenceEntity pref = SharedPreferencesCache.getPreference();

        SeekBar ttsVolumeSb = (SeekBar) getView().findViewById(R.id.prefTtsVolumeSeek);
        SeekBar beepStartVolumeSb = (SeekBar) getView().findViewById(R.id.prefBeepStartVolumeSeek);
        SeekBar beepFinishVolumeSb = (SeekBar) getView().findViewById(R.id.prefBeepFinishVolumeSeek);

        ttsVolumeSb.setMax(SharedPreferencesCache.MaxTTSVolume);
        ttsVolumeSb.setProgress(pref.ttsVolume);
        beepStartVolumeSb.setMax(SharedPreferencesCache.MaxBeepVolume);
        beepStartVolumeSb.setProgress(pref.beepStartVolume);

        beepFinishVolumeSb.setMax(SharedPreferencesCache.MaxBeepVolume);
        beepFinishVolumeSb.setProgress(pref.beepFinishVolume);


    }

}
