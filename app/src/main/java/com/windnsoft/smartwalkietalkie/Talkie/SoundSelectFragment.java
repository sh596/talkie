package com.windnsoft.smartwalkietalkie.Talkie;

import android.app.DialogFragment;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import com.windnsoft.smartwalkietalkie.Bluetooth.OnPositionClickListener;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.BeepSoundOperator;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.Entities.PreferenceEntity;
import com.windnsoft.smartwalkietalkie.R;

import java.util.ArrayList;

public class SoundSelectFragment extends DialogFragment {
    public static final String TAG = "SoundSelectFragment";

    private RecyclerView recyclerView;
    private SoundSelectAdapter soundSelectAdapter;
    private ArrayList<SoundData> list = new ArrayList<>();
    private ArrayList<Uri> uris = new ArrayList<>();

    private String soundName;
    private OnCompleteListener listener;
    private RingtoneManager manager;
    public SoundSelectFragment() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                manager = new RingtoneManager(BaseApplication.getApplication());
                manager.setType(RingtoneManager.TYPE_NOTIFICATION);
                list.add(new SoundData(GlobalVars.defaultSound, false));
                for (int i = 0; i < manager.getCursor().getCount(); i++) {
                    String title = manager.getRingtone(i).getTitle(BaseApplication.getApplication()); // 알림음 이름
                    Uri uri = manager.getRingtoneUri(i); // 알림음 uri
                    uris.add(uri);
                    list.add(new SoundData(title, false));
                }
            }
        }).start();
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
    public static SoundSelectFragment newInstance() {
        SoundSelectFragment fragment = new SoundSelectFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    public void setListener(OnCompleteListener listener){
        this.listener = listener;

    }

    public void setSound(String soundName){
        this.soundName = soundName;

        for(int i = 0; i < list.size(); i++){
            list.get(i).setSelected(list.get(i).getName().equals(soundName));
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_sound, container, false);


        view.findViewById(R.id.listsClose).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });
        recyclerView = view.findViewById(R.id.soundListview);
        soundSelectAdapter = new SoundSelectAdapter(list, new OnPositionClickListener() {
            @Override
            public void onClick(int position) {
                for (int i = 0; i < list.size(); i++) {
                    list.get(i).setSelected(false);
                }
                list.get(position).setSelected(true);
                if(position > 0){
                    BeepSoundOperator.getInstance().SoundPoolKeyPlayById(BaseApplication.getApplication(), uris.get(position-1), 5);
                }
                listener.onComplete(list.get(position).getName());
                soundSelectAdapter.notifyDataSetChanged();
            }
        });
        recyclerView.setAdapter(soundSelectAdapter);

        return view;
    }
}