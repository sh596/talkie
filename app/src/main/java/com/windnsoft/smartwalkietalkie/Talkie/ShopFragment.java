package com.windnsoft.smartwalkietalkie.Talkie;

import android.app.Dialog;
import android.app.DialogFragment;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.General.DialogDismissListener;
import com.windnsoft.smartwalkietalkie.R;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class ShopFragment extends DialogFragment implements View.OnClickListener {
    public final static String TAG = "ShopFragment";

    public final static String KeyResultOk = "KeyResultOk";

    DialogDismissListener onDismissListener;

    public ShopFragment() {
    }

    public static ShopFragment newInstance() {
        ShopFragment fragment = new ShopFragment();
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

        View view = inflater.inflate(R.layout.dialog_shop, container, false);
        view.findViewById(R.id.shopGoolgPlayBtn).setOnClickListener(this);
        view.findViewById(R.id.shopCancelBtn).setOnClickListener(this);
        return view;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.shopCancelBtn:
                dismiss();
                break;
            case R.id.shopGoolgPlayBtn:
                String url = "market://details?id=" + GlobalVars.ShopPackageName;
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                getActivity().startActivity(i);
                dismiss();
                break;
        }
    }

    @Override
    public void onDismiss(DialogInterface dialog) {
        if (onDismissListener != null)
            onDismissListener.onDismiss(dialog);
        super.onDismiss(dialog);
    }

}
