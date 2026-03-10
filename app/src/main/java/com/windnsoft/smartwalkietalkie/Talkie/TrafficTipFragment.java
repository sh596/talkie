package com.windnsoft.smartwalkietalkie.Talkie;

import android.app.DialogFragment;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.naver.maps.map.overlay.Marker;
import com.windnsoft.smartwalkietalkie.Entities.TrafficInfoResponse;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequest;
import com.windnsoft.smartwalkietalkie.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;


public class TrafficTipFragment extends DialogFragment {

    public static final String TAG = "TrafficTipFragment";

    private RecyclerView recyclerView;
    private TrafficTipAdapter trafficTipAdapter;
    private ArrayList<TrafficTipData> list = new ArrayList<>();

    public TrafficTipFragment() {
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
    public static TrafficTipFragment newInstance() {
        TrafficTipFragment fragment = new TrafficTipFragment();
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
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_traffic, container, false);


        view.findViewById(R.id.listsCloseBt).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });
        recyclerView = view.findViewById(R.id.trafficTipNumberList);
        list.add(new TrafficTipData("지역", "전화번호", "기타"));
        list.add(new TrafficTipData("한국도로공사", "1588-2504", ""));
        list.add(new TrafficTipData("부산 교통방송", "080-450-8000", "FM94.9"));
        list.add(new TrafficTipData("경남 교통방송", "080-210-8000", "FM95.5"));
        list.add(new TrafficTipData("경북 교통방송", "080-240-8000", "FM103.5"));
        list.add(new TrafficTipData("울산 교통방송", "080-947-8000", "FM104.1"));
        list.add(new TrafficTipData("대구 교통방송", "080-664-8000", "FM103.9"));
        list.add(new TrafficTipData("경인 교통방송", "080-357-8000", "FM100.5"));
        list.add(new TrafficTipData("전북 교통방송", "080-776-8000", "FM102.5"));
        list.add(new TrafficTipData("충남 교통방송", "080-325-8000", "FM103.9"));
        list.add(new TrafficTipData("충북 교통방송", "080-220-8000", "FM103.3"));
        list.add(new TrafficTipData("광주 교통방송", "080-333-8000", "FM97.3"));
        list.add(new TrafficTipData("대전 교통방송", "080-665-8000", "FM102.9"));
        list.add(new TrafficTipData("강원 교통방송", "080-363-8000", "FM105.9"));
        list.add(new TrafficTipData("제주 교통방송", "080-248-8000", "FM105.5"));

        trafficTipAdapter = new TrafficTipAdapter(list);

        recyclerView.setAdapter(trafficTipAdapter);


        return view;
    }


}
