package com.windnsoft.smartwalkietalkie.Users;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import com.google.gson.Gson;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.DialogDismissListener;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.ResponseCodes;
import com.windnsoft.smartwalkietalkie.Http.ResponseMessageEntity;
import com.windnsoft.smartwalkietalkie.R;

import static com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync.TAG;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeForbidden;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeOk;
import static com.windnsoft.smartwalkietalkie.Http.ResponseCodes.CodeSelectNone;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class LoginFragment extends DialogFragment implements View.OnClickListener {
    public final static String TAG = "LoginFragment";

    public final static String KeyResultOk = "KeyResultOk";

    EditText phoneEt,passEt;
    DialogDismissListener onDismissListener;

    public LoginFragment() {
    }

    public static LoginFragment newInstance() {
        LoginFragment fragment = new LoginFragment();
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
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.dialog_login, container, false);
        view.findViewById(R.id.loginAgreementBt).setOnClickListener(this);
        view.findViewById(R.id.loginLoginBt).setOnClickListener(this);
        view.findViewById(R.id.loginRegisterBt).setOnClickListener(this);

        phoneEt = (EditText)view.findViewById(R.id.loginPhonenumberEt);
        passEt = (EditText)view.findViewById(R.id.loginPasswordEt);

        UserEntity user = SharedPreferencesCache.getCurrentUser();
        phoneEt.setText(user.user_phone_number);
        passEt.setText(user.user_pw);
        return view;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()){
            case R.id.loginCancelBt:
                getActivity().finish();
                break;
            case R.id.loginLoginBt:
                login();
                break;
            case R.id.loginRegisterBt:
                showRegisterDialog();
                break;
            case R.id.loginAgreementBt:
                personalAgreements();
                break;
        }
    }

    void login(){
        //todo
        final UserEntity user = SharedPreferencesCache.getCurrentUser();

        String phone = ((EditText) getView().findViewById(R.id.loginPhonenumberEt)).getText().toString();
        String password = ((EditText) getView().findViewById(R.id.loginPasswordEt)).getText().toString();
        user.user_phone_number = phone;
        user.user_pw = password;

        UsersOperator.login(user, new HttpRequestAsync.OnCompleteListener() {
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

                AlertDialog.Builder alert;
                switch (res.code) {
                    case CodeOk:
                        CheckBox autoLoginCb = (CheckBox) getView().findViewById(R.id.loginAutoLoginCb);
                        if(autoLoginCb.isChecked()){
                            SharedPreferencesCache.setData(SharedPreferencesCache.KeyAutoLogin,SharedPreferencesCache.ValueTrue);
                        } else {
                            SharedPreferencesCache.setData(SharedPreferencesCache.KeyAutoLogin,SharedPreferencesCache.ValueFalse);
                        }

                        UserEntity resultUser = gson.fromJson(res.msg, UserEntity.class);
                        resultUser.user_pw = user.user_pw;
                        if (resultUser.id == 0) {
                            onError(ResponseCodes.CodeInsertionExist, result);
                            return;
                        }
                        SharedPreferencesCache.setCurrentUser(resultUser);

                        onDismissListener.setValue(KeyResultOk, true);
                        dismiss();
                        break;

                    case CodeSelectNone:
                        alert = new AlertDialog.Builder(getActivity());
                        alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                                phoneEt.requestFocus();
                            }
                        });
                        alert.setMessage("비밀번호가 틀렸습니다.\n" +
                                "010-9848-4748로 문의하여 주십시오.");
                        alert.show();
                        break;

                    case CodeForbidden:
                        alert = new AlertDialog.Builder(getActivity());
                        alert.setPositiveButton(getString(R.string.confirm), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                                dismiss();
                                BaseApplication.destroy();
                            }
                        });
                        alert.setCancelable(false);
                        alert.setMessage("앱을 실행할 수 없습니다.");
                        alert.show();
                        break;


                    default:
                        onError(ResponseCodes.CodeUnknownException, result);
                        return;
                }
            }

            @Override
            public void onFail(String result) {
                Log.d(TAG, "onFail: "+result);
                Toast.makeText(BaseApplication.getApplication().getApplicationContext(), getString(R.string.network_failure), Toast.LENGTH_LONG).show();
            }

            @Override
            public void onError(int code, String result) {
                Toast.makeText(BaseApplication.getApplication().getApplicationContext(), getString(R.string.network_error), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onCancel(DialogInterface dialog) {
        super.onCancel(dialog);
        getActivity().finish();
    }

    @Override
    public void onDismiss(DialogInterface dialog) {
        if (onDismissListener != null) {
            onDismissListener.onDismiss(dialog);
        }
        super.onDismiss(dialog);
    }

    void showRegisterDialog(){
        RegisterFragment fragment = RegisterFragment.newInstance();
        fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        fragment.show(getFragmentManager(), LoginFragment.TAG);
    }

    public void setDismissListener(DialogDismissListener listener){
        onDismissListener = listener;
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
