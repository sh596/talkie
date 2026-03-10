package com.windnsoft.smartwalkietalkie.Talkie;

import android.app.DialogFragment;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.windnsoft.smartwalkietalkie.Entities.TrafficInfoResponse;
import com.windnsoft.smartwalkietalkie.R;

public class AccDialogFragment extends DialogFragment {
    public static final String TAG = "AccDialogFragment";
    private static final String ARG_ITEM = "traffic_item";

    public AccDialogFragment() {
    }

    public static AccDialogFragment newInstance(TrafficInfoResponse.Item item) {
        AccDialogFragment fragment = new AccDialogFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_ITEM, item);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);

    }
    
    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            getDialog().getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_acc, container, false);
        view.findViewById(R.id.accDialogCloseTxt).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });
        return view;
    }

    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getArguments() != null) {
            TrafficInfoResponse.Item item = (TrafficInfoResponse.Item) getArguments().getSerializable(ARG_ITEM);
            if (item != null) {
                bindData(view, item);
            }
        }
    }

    private void bindData(View view, TrafficInfoResponse.Item item){
        ((TextView)view.findViewById(R.id.accType)).setText(item.eventDetailType);
        if(item.roadDrcType != null && !item.roadDrcType.isEmpty()){
            ((TextView)view.findViewById(R.id.accRoad)).setText(item.roadName + "("+item.roadDrcType+")");
        }else {
            ((TextView)view.findViewById(R.id.accRoad)).setText(item.roadName);
        }
        if(item.message != null)
            ((TextView)view.findViewById(R.id.accMessage1)).setText( item.message);
        if(item.lanesBlocked != null)
            ((TextView)view.findViewById(R.id.accMessage2)).setText(item.lanesBlocked);

    }
}
