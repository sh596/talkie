package com.windnsoft.smartwalkietalkie.Individual;

import android.app.DialogFragment;
import android.os.Bundle;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;

import java.util.List;


public class IndividualFragment extends DialogFragment implements View.OnClickListener {
    public static final String TAG = "IndividualFragment";

    private List<UserEntity> userList;
    IndividualAdapter adapter;
    private RecyclerView listView;
    private OnClickIndividualUserListener listener;

//    public UsersInChannelFragment() {
//    }

    public static IndividualFragment newInstance(List userList) {
        IndividualFragment fragment = new IndividualFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        fragment.setUserList(userList);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_individual, container, false);
        view.findViewById(R.id.indiCloseBt).setOnClickListener(this);

        listView = (RecyclerView) view.findViewById(R.id.indiListView);

        setListAdapter(userList);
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

    public void setUserList(List<UserEntity> list) {
        userList = list;
    }

    public void setListAdapter(List<UserEntity> list) {
        if (getView() != null) return;
        adapter = new IndividualAdapter(list);
        adapter.setListener(listener);
        if (listView == null)
            listView = (RecyclerView) getView().findViewById(R.id.indiListView);

        listView.setAdapter(adapter);
        listView.invalidate();
    }

    public void setListener(OnClickIndividualUserListener listener){
        this.listener = listener;
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.indiCloseBt:
                dismiss();
                break;
        }
    }
}
