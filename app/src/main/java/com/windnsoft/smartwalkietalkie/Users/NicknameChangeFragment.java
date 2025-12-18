package com.windnsoft.smartwalkietalkie.Users;

import android.app.DialogFragment;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import com.google.gson.Gson;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.ResponseCodes;
import com.windnsoft.smartwalkietalkie.Http.ResponseMessageEntity;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl;

import java.io.IOException;

import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeOk;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class NicknameChangeFragment extends DialogFragment implements View.OnClickListener {
    public static final String TAG = "NicknameChangeFragment";

    OnCompleteListener onCompleteListener;

    public static NicknameChangeFragment newInstance() {
        NicknameChangeFragment fragment = new NicknameChangeFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_nickname, container, false);
        view.findViewById(R.id.nnCancelBt).setOnClickListener(this);
        view.findViewById(R.id.nnOkbt).setOnClickListener(this);
        view.findViewById(R.id.nickAgreementBt).setOnClickListener(this);

        ((EditText) view.findViewById(R.id.nnNicknameEt)).setText(SharedPreferencesCache.getCurrentUser().user_nickname);
        EditText channelNicknameEt = (EditText) view.findViewById(R.id.nnChannelNicknameEt);
        if (GlobalVars.ChannelId.isEmpty()) {
            channelNicknameEt.setEnabled(false);
            channelNicknameEt.setFocusable(false);
        } else {
            channelNicknameEt.setText(SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId));
        }

        return view;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onDetach() {
        super.onDetach();
    }

    public NicknameChangeFragment setOnCompleteListener(OnCompleteListener onCompleteListener) {
        this.onCompleteListener = onCompleteListener;
        return this;
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.nnCancelBt:
                dismiss();
                break;
            case R.id.nnOkbt:
                requestUpdateNickname();
                break;
            case R.id.nickAgreementBt:
                personalAgreements();
                break;
        }
    }

    void requestUpdateNickname() {
        UserEntity user = SharedPreferencesCache.getCurrentUser();
        if (user == null) dismiss();
        EditText nickEd = (EditText) getView().findViewById(R.id.nnNicknameEt);
        final String nick = nickEd.getText().toString();

        if (nick == null || nick.equals("") || nick.length() < 2) {
            Toast.makeText(getActivity(), "새로운 닉네임을 입력하세요", Toast.LENGTH_SHORT).show();
            nickEd.requestFocus();
            return;
        }

        EditText channelNicknameEt = (EditText) getView().findViewById(R.id.nnChannelNicknameEt);
        String channelNick = channelNicknameEt.getText().toString();
        if (!GlobalVars.ChannelId.isEmpty() && channelNick != null && !channelNick.isEmpty()) {
            SharedPreferencesCache.setChannelNickname(GlobalVars.ChannelId, channelNick);
        }

        if (nick.equals(user.user_nickname)) {
            Toast.makeText(getActivity(), "채널 닉네임이 변경되었습니다.", Toast.LENGTH_SHORT).show();
            dismiss();
            return;
        }

        UsersOperator.updateNickname(nick, new HttpRequestAsync.OnCompleteListener() {
            @Override
            public void onSuccess(String result) {

                if (result == null || result.equals("")) {
                    onError(ResponseCodes.CodeUnknownException, result);
                    return;
                }

                Gson gson = new Gson();
                ResponseMessageEntity res = gson.fromJson(result, ResponseMessageEntity.class);
                if (res == null) {
                    onError(ResponseCodes.CodeUnknownException, result);
                    return;
                }

                switch (res.code) {
                    case CodeOk:
                        UserEntity user = SharedPreferencesCache.getCurrentUser();
                        user.user_nickname = nick;
                        SharedPreferencesCache.setCurrentUser(user);
                        if (GlobalVars.ChannelId != null && !GlobalVars.ChannelId.isEmpty()) {
                            new Thread() {
                                public void run() {
                                    try {
                                        SocketMediaControl.socketInstance().sendUserInfo();
                                    } catch (IOException e) {
                                        e.printStackTrace();
                                    }
                                }
                            }.start();
                        }
                        Toast.makeText(getActivity(), "닉네임이 변경되었습니다.", Toast.LENGTH_SHORT).show();
                        dismiss();
                        if (onCompleteListener != null) onCompleteListener.onComplete(nick);
                        break;

                    default:
                        onError(ResponseCodes.CodeUnknownException, result);
                        return;
                }
            }

            @Override
            public void onFail(String result) {
                Toast.makeText(BaseApplication.getApplication().getApplicationContext(), getString(R.string.network_failure), Toast.LENGTH_LONG).show();
            }

            @Override
            public void onError(int code, String result) {
                Toast.makeText(BaseApplication.getApplication().getApplicationContext(), getString(R.string.network_error), Toast.LENGTH_LONG).show();
            }
        });
    }

    void personalAgreements() {
        Bundle arguments = new Bundle();
        arguments.putBoolean("one button", true);
        PrivacyPolicyFragment dialog = new PrivacyPolicyFragment();
        dialog.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        dialog.setArguments(arguments);
        dialog.show(getFragmentManager(), PrivacyPolicyFragment.TAG);
    }

}
