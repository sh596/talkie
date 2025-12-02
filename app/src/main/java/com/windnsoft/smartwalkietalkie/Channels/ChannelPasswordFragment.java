package com.windnsoft.smartwalkietalkie.Channels;

import android.app.DialogFragment;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.R;


public class ChannelPasswordFragment extends DialogFragment implements View.OnClickListener {
    public static final String TAG = "ChannelPasswordFragment";

    OnCompleteListener onCompleteListener;
    ChannelsEntity channel;

    public static ChannelPasswordFragment newInstance(ChannelsEntity channel) {
        ChannelPasswordFragment fragment = new ChannelPasswordFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        fragment.channel = channel;
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_password, container, false);
        view.findViewById(R.id.cpCancelBt).setOnClickListener(this);
        view.findViewById(R.id.cpOkbt).setOnClickListener(this);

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

    public ChannelPasswordFragment setOnCompleteListener(OnCompleteListener onCompleteListener) {
        this.onCompleteListener = onCompleteListener;
        return this;
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.cpCancelBt:
                dismiss();
                break;
            case R.id.cpOkbt:
                onClickOk();
                break;
        }
    }

    void onClickOk() {
        if (channel == null) dismiss();
        EditText passEt = (EditText) getView().findViewById(R.id.cpPasswordEt);
        String pass = passEt.getText().toString();

        if (pass.equals(channel.channel_pw)) {
            dismiss();
            if (onCompleteListener != null)
                onCompleteListener.onComplete(pass);
        } else {
            Toast.makeText(getActivity(), "잘못된 비밀번호", Toast.LENGTH_SHORT).show();
            passEt.setText("");
            passEt.requestFocus();
        }
    }
}
