package com.windnsoft.smartwalkietalkie.Users;

import android.app.DialogFragment;
import android.os.Bundle;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.windnsoft.smartwalkietalkie.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class UsersInChannelFragment extends DialogFragment implements View.OnClickListener {
    public static final String TAG = "UsersInChannelFragment";

    private List<UserEntity> userList;
    UsersInChannelAdapter adapter;
    private RecyclerView listView;

//    public UsersInChannelFragment() {
//    }

    public static UsersInChannelFragment newInstance() {
        UsersInChannelFragment fragment = new UsersInChannelFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestUserList();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_users_in_channel, container, false);
        view.findViewById(R.id.listsCloseBt).setOnClickListener(this);

        listView = (RecyclerView) view.findViewById(R.id.listsListview);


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

    void requestUserList(){
//        socketInstence().sendOpInThread(buildOpStr(OperaterCode.OpUsersInfoInChannel, false));
    }

    /*
    private void getUsersLists() {
        if (GlobalVars.ChannelId <= 0) return;

        HttpRequestParams params = HttpRequestParams.getInstance().buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathUsersInChannelUrl);
        params.addParam("cid", GlobalVars.ChannelId);

        HttpRequestAsync.excute(params,
                new HttpRequestAsync.OnCompleteListener() {
                    @Override
                    public void onFail(String result) {
                        Toast.makeText(getActivity(), getString(R.string.network_failure), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(int code, String result) {
                        Toast.makeText(getActivity(), getString(R.string.network_error), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onSuccess(String result) {
                        try {
                            Gson gson = new GsonBuilder().create();

                            ResponseMessageEntity res = (ResponseMessageEntity) gson.fromJson(result, ResponseMessageEntity.class);
                            switch (res.code) {
                                case ResponseCodes.CodeOk:
                                    Type listType = new TypeToken<ArrayList<UserEntity>>() {
                                    }.getType();
                                    ArrayList<UserEntity> list = (ArrayList<UserEntity>) gson.fromJson(res.msg, listType);
                                    userList = list;
                                    setListAdapter(list);

                                    break;
                                default:
                                    onError(res.code, res.msg);
                                    break;
                            }


                        } catch (Exception e) {
                            WsLog.w(result);
                            WsLog.e(e.toString());
                            Toast.makeText(getActivity(), getString(R.string.network_error) + "(e200)", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }
*/
    public void setUserList(List<UserEntity> list) {
        userList = list;
    }

    public void setListAdapter(List<UserEntity> list) {
        Collections.reverse(list);


        if(getView()!=null)return;
        adapter = new UsersInChannelAdapter(list);
        if(listView == null)
            listView = (RecyclerView) getView().findViewById(R.id.listsListview);

        listView.setAdapter(adapter);
        listView.invalidate();
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.listsCloseBt:
                dismiss();
                break;
        }
    }
}
