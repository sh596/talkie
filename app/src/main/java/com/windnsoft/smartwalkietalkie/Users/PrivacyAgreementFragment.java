package com.windnsoft.smartwalkietalkie.Users;

import android.app.Dialog;
import android.app.DialogFragment;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.Toast;

import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.DialogDismissListener;
import com.windnsoft.smartwalkietalkie.R;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class PrivacyAgreementFragment extends DialogFragment implements View.OnClickListener {
    public final static String TAG = "PrivacyAgreementFragment";
    public final static String KeyResultOk = "KeyResultOk";

    DialogDismissListener onDismissListener;

    public PrivacyAgreementFragment() {
    }

    public static PrivacyAgreementFragment newInstance() {
        PrivacyAgreementFragment fragment = new PrivacyAgreementFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.dialog_privacy_agreement, container, false);
        view.findViewById(R.id.agreeAgreeBt).setOnClickListener(this);
        view.findViewById(R.id.agreeCancelBt).setOnClickListener(this);
        view.findViewById(R.id.agreePolicyBt).setOnClickListener(this);

        return view;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.agreePolicyBt:
                showPersonalAgreements();
                break;
            case R.id.agreeCancelBt:
                dismiss();
                break;
            case R.id.agreeAgreeBt:
                checkNext();
                break;

        }
    }

    @Override
    public void onDismiss(DialogInterface dialog) {
        if (onDismissListener != null)
            onDismissListener.onDismiss(dialog);
        super.onDismiss(dialog);
    }

    @Override
    public void onCancel(DialogInterface dialog) {
        super.onCancel(dialog);
        dismiss();
    }

    public void setDismissListener(DialogDismissListener listener) {
        onDismissListener = listener;
    }

    void showPersonalAgreements() {
        Bundle arguments = new Bundle();
        arguments.putBoolean("one button", true);
        PrivacyPolicyFragment dialog = new PrivacyPolicyFragment();
        dialog.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        dialog.setArguments(arguments);
        dialog.show(getFragmentManager(), PrivacyPolicyFragment.TAG);
    }

    void checkNext() {
        CheckBox chkBox = (CheckBox) getView().findViewById(R.id.agreeAgreeChk);
        if (!chkBox.isChecked()) {
            Toast.makeText(getActivity(), "개인정보 취급방침에 동의해야 합니다", Toast.LENGTH_SHORT).show();
            return;
        }

        SharedPreferencesCache.setPolicyAgreement(true);

        if (onDismissListener != null)
            onDismissListener.setValue(KeyResultOk, true);
        dismiss();
    }

}
