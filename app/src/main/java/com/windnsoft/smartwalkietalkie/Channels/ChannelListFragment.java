package com.windnsoft.smartwalkietalkie.Channels;

import android.app.DialogFragment;
import android.content.Context;
import android.content.res.Resources;
import android.os.Bundle;
import androidx.recyclerview.widget.RecyclerView;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Toast;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestAsync;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestParams;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;

import java.lang.reflect.Type;
import java.util.ArrayList;


public class ChannelListFragment extends DialogFragment {
    public static final String TAG = "ChannelListFragment";

    OnClickChannelChangeListener onClickChannelChangeListener;
    OnClickCreateChannelListener onClickCreateChannelListener;
    OnClickCallSmsListener onClickCallSmsListener;
    OnClickShareListener onClickShareListener;

    private ArrayList<ChannelsEntity> channelList;

    private RecyclerView listView;
    private ChannelListAdapter adapter;
    private EditText searchEt;

    public ChannelListFragment() {
    }

    public static ChannelListFragment newInstance() {
        ChannelListFragment fragment = new ChannelListFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getChannelLists();
        setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Holo_Dialog);

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_channel_list, container, false);
        listView = (RecyclerView) view.findViewById(R.id.itemlist_list);

        view.findViewById(R.id.clInviteBt).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onClickShareListener.share();
            }
        });
        view.findViewById(R.id.clCallSmsBt).setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View v) {
                onClickCallSmsListener.callSms();
            }
        });
        view.findViewById(R.id.clCreateBt).setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View v) {
                onClickCreateChannelListener.createChannel();
            }
        });


        searchEt = (EditText) view.findViewById(R.id.itemlist_search);
        searchEt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchList();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        view.findViewById(R.id.clCloseBt).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dismiss();
            }
        });
        return view;
    }
    
    @Override
    public void onStart() {
        super.onStart();
        // 다이얼로그의 너비와 높이를 고정 (예: 너비는 꽉 채우고, 높이는 내용에 따라 늘어나되 최대치 제한)
        if (getDialog() != null && getDialog().getWindow() != null) {
            // 여기서는 가로, 세로 모두 MATCH_PARENT로 하여 처음부터 꽉 찬 화면으로 보여주거나
            // 또는 특정 크기를 지정할 수 있습니다.
            // 사용자의 요청("중간 사이즈였다가 늘어남")을 방지하기 위해 처음부터 꽉 채웁니다.
            int width = ViewGroup.LayoutParams.MATCH_PARENT;
            int height = ViewGroup.LayoutParams.MATCH_PARENT;
            getDialog().getWindow().setLayout(width, height);
            
            // 만약 배경이 투명해야 한다면 아래 코드 추가 가능
            // getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onDetach() {
        super.onDetach();
    }

    private void getChannelLists() {

        HttpRequestParams params = HttpRequestParams.getInstance().buildUrl(GlobalVars.Protocol, GlobalVars.Domain, GlobalVars.PathChannelList);
        if (SharedPreferencesCache.getPreference().joinedChannel) {
            UserEntity user = SharedPreferencesCache.getCurrentUser();
            params.addParam("joined", GlobalVars.TrueOn);
            params.addParam("uid", user.id);
        }

        Resources r = getResources();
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
                            WsLog.d(result);
                            Type listType = new TypeToken<ArrayList<ChannelsEntity>>() {
                            }.getType();
                            ArrayList<ChannelsEntity> list = (ArrayList<ChannelsEntity>) gson.fromJson(result, listType);
                            channelList = list;
                            setListAdapter(list);
                        } catch (Exception e) {
                            WsLog.e(e.toString());
                            Toast.makeText(getActivity(), getString(R.string.network_error) + "(e200)", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private void setListAdapter(ArrayList<ChannelsEntity> list) {
        OnClickChannelChangeListener listener = new OnClickChannelChangeListener() {
            @Override
            public void changeChannel(ChannelsEntity channel) {
                String pw = SharedPreferencesCache.getChannelPassword(channel.id);
                if (channel.channel_pw == null || channel.channel_pw.equals("") || channel.channel_pw.equals(pw)) {
                    dismiss();
                    if (onClickChannelChangeListener != null) {
                        onClickChannelChangeListener.changeChannel(channel);
                    }

                } else {
                    openChannelPasswordFragment(channel);
                }
            }
        };

        try {
            adapter = new ChannelListAdapter(list, listener);
        } catch (IllegalArgumentException e) {
            WsLog.w("Channel list is null");
        }
        listView.setAdapter(adapter);
//        listView.invalidate();
    }

    void openChannelPasswordFragment(final ChannelsEntity channel) {
        ChannelPasswordFragment fragment = ChannelPasswordFragment.newInstance(channel);
        fragment.setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        fragment.setOnCompleteListener(new OnCompleteListener() {
            @Override
            public void onComplete(Object obj) {
                dismiss();
                if (onClickChannelChangeListener != null) {
                    onClickChannelChangeListener.changeChannel(channel);
                }

            }
        });
        fragment.show(getFragmentManager(), ChannelPasswordFragment.TAG);

    }

    private void searchList() {
        if (channelList == null) return;
        ArrayList<ChannelsEntity> list = new ArrayList();
        String str = searchEt.getText().toString();
        String regex = ".*(" + str + ").*";
        for (ChannelsEntity channel : channelList) {
            if (String.valueOf(channel.channel_number).matches(regex) || channel.channel_title.matches(regex)) {
                list.add(channel);
            }
        }
        adapter.setList(list);

    }

    private void showIme() {
        EditText editText = (EditText) getView().findViewById(R.id.itemlist_search);

        InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.showSoftInputFromInputMethod(editText.getWindowToken(), InputMethodManager.SHOW_FORCED);
        getActivity().getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);

    }

    public ChannelListFragment setOnClickChannelChangeListener(OnClickChannelChangeListener onClickChannelChangeListener) {
        this.onClickChannelChangeListener = onClickChannelChangeListener;
        return this;
    }

    public ChannelListFragment setOnClickCreateChannelListener(OnClickCreateChannelListener onClickCreateChannelListener) {
        this.onClickCreateChannelListener = onClickCreateChannelListener;
        return this;
    }
    public ChannelListFragment setOnClickCallSmsListener(OnClickCallSmsListener onClickCallSmsListener) {
        this.onClickCallSmsListener = onClickCallSmsListener;
        return this;
    }
    public ChannelListFragment setOnClickShareListener(OnClickShareListener onClickShareListener) {
        this.onClickShareListener = onClickShareListener;
        return this;
    }
}