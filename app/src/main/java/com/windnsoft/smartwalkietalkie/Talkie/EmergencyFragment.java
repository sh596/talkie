package com.windnsoft.smartwalkietalkie.Talkie;

import android.app.DialogFragment;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.R;


public class EmergencyFragment extends DialogFragment implements View.OnClickListener {
    public static final String TAG = "EmergencyFragment";

    OnCompleteListener onCompleteListener;

    public static EmergencyFragment newInstance() {
        EmergencyFragment fragment = new EmergencyFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NO_FRAME, android.R.style.Theme_Holo_Dialog);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_call_emergency, container, false);
        view.findViewById(R.id.emCancelBt).setOnClickListener(this);
        view.findViewById(R.id.emOkBt).setOnClickListener(this);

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

    public EmergencyFragment setOnCompleteListener(OnCompleteListener onCompleteListener) {
        this.onCompleteListener = onCompleteListener;
        return this;
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.emCancelBt:
                dismiss();
                break;
            case R.id.emOkBt:
                onClickOk();
                break;
        }
    }

    void onClickOk() {
        if (onCompleteListener != null)
            onCompleteListener.onComplete(null);
    }
}
