package com.windnsoft.smartwalkietalkie.Channels;

import android.app.AlertDialog;
import android.app.DialogFragment;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import com.google.gson.Gson;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.ResponseCodes;
import com.windnsoft.smartwalkietalkie.Http.ResponseMessageEntity;
import com.windnsoft.smartwalkietalkie.R;

import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeInsertionExist;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeOk;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class ChannelCreationFragment extends DialogFragment implements View.OnClickListener {
    public final static String TAG = "RegisterFragment";

    OnClickChannelChangeListener onCompleteListener;

    public ChannelCreationFragment() {
    }

    public static ChannelCreationFragment newInstance() {
        ChannelCreationFragment fragment = new ChannelCreationFragment();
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
        View view = inflater.inflate(R.layout.dialog_create_channel, container, false);
        view.findViewById(R.id.ccCancelBt).setOnClickListener(this);
        view.findViewById(R.id.ccOkBt).setOnClickListener(this);

        return view;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.ccCancelBt:
                dismiss();
                break;
            case R.id.ccOkBt:
                create();
                break;
        }
    }

    void create() {
        final EditText numberEt = (EditText) getView().findViewById(R.id.ccNumber);
        if(numberEt.getText().length()<3){
            Toast.makeText(getActivity(), "채널번호를 입력해주세요", Toast.LENGTH_SHORT).show();
            numberEt.requestFocus();
            return;
        }
        long number = Long.parseLong(numberEt.getText().toString());
        if(number <= 100){
            numberEt.setText("");
            Toast.makeText(getActivity(), "채널번호를 입력해주세요", Toast.LENGTH_SHORT).show();
            numberEt.requestFocus();
            return;
        }
        final EditText titleEt = (EditText)getView().findViewById(R.id.ccTitle);
        String title=titleEt.getText().toString();
        if(title.length() <2){
            Toast.makeText(getActivity(), "채널명을 입력해주세요.", Toast.LENGTH_SHORT).show();
            titleEt.requestFocus();
            return;
        }
        final EditText passwordEt = (EditText)getView().findViewById(R.id.ccPassword);
        String password = passwordEt.getText().toString();

        final ChannelsEntity channel = new ChannelsEntity();
        channel.channel_number = number;
        channel.channel_title = title;
        channel.channel_pw = password;

        ChannelsOperator.create(channel, new HttpRequestAsync.OnCompleteListener() {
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
                        int channelId = Integer.parseInt(res.msg);
                        if (channelId <= 0) {
                            onError(ResponseCodes.CodeInsertionExist, result);
                            return;
                        }

                        Toast.makeText(BaseApplication.getApplication().getApplicationContext(), "등록되었습니다.", Toast.LENGTH_LONG).show();
                        if(onCompleteListener!=null){
                            ChannelsEntity resultChannel = channel;
                            channel.id = channelId;
                            onCompleteListener.changeChannel(channel);
                        }
                        dismiss();
                        break;

                    case CodeInsertionExist:
                        AlertDialog.Builder alert = new AlertDialog.Builder(getActivity());
                        alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                                numberEt.requestFocus();
                            }
                        });
                        alert.setMessage(getString(R.string.InputAnother));
                        alert.show();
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

    public void setOnCompleteLister(OnClickChannelChangeListener onCompleteLister){
        this.onCompleteListener = onCompleteLister;
    }

}
