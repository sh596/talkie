package com.windnsoft.smartwalkietalkie.CallSms;

import android.app.DialogFragment;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import com.windnsoft.smartwalkietalkie.Channels.ChannelsEntity;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.ObjectRecursivelyInfo;
import com.windnsoft.smartwalkietalkie.General.PhonebookReader;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;


public class CallSmsConfirmDialog extends DialogFragment implements View.OnClickListener {
    public final static String TAG = "CallSmsConfirmDialog";

    TextView smsContentsTxt;
    Button btnAgree, btnCancel;
    PhonebookReader.Member member;
    String message;

    public CallSmsConfirmDialog() {
    }

    public void setMember(PhonebookReader.Member member) {
        this.member = member;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.dialog_callsms_confirm, container, false);

        smsContentsTxt = (TextView) v.findViewById(R.id.callsmsContentsTxt);
        btnAgree = (Button) v.findViewById(R.id.okBtn);
        btnCancel = (Button) v.findViewById(R.id.cancelBtn);
        btnAgree.setOnClickListener(this);
        btnCancel.setOnClickListener(this);

        UserEntity user = SharedPreferencesCache.getCurrentUser();
        try {
            WsLog.i(ObjectRecursivelyInfo.toStringRecursive(user));
        } catch (Exception e) {
            e.printStackTrace();
        }
        String nick = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
        if (nick.isEmpty()) nick = user.user_nickname;
        message = "[" + getString(R.string.app_name) + "] \n" + user.user_name + " (" + nick + ") 님의 호출: \n" + GlobalVars.ChannelId + " - " + GlobalVars.ChannelTitle + "\n채널 입장하기\n아래 링크를 눌러주세요";

        ChannelsEntity channel = SharedPreferencesCache.getLastChannel();
        if (channel != null) {
            Uri.Builder builder = new Uri.Builder();
            builder.scheme("https")
                    .authority("gangguenhee.github.io")
                    .appendPath("land")
                    .appendPath("index.html")
                    .appendQueryParameter("id", String.valueOf(channel.id))
                    .appendQueryParameter("channel_number", String.valueOf(channel.channel_number))
                    .appendQueryParameter("channel_title", channel.channel_title);
            if(channel.channel_pw != null) {
                builder.appendQueryParameter("channel_pw", channel.channel_pw);
            }
            message += "\n" + builder.build().toString();
        }

        smsContentsTxt.setText(message);
        return v;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onClick(View v) {
        if (v.getId() == btnCancel.getId()) {
            dismiss();
            return;
        } else if (v.getId() == btnAgree.getId()) {
            if (member == null || member.mobilePhone == null) {
                dismiss();
                return;
            }

//            Intent intent = new Intent(Intent.ACTION_SEND);
//            intent.setData(Uri.parse("sms:" + member.mobilePhone));  // This ensures only SMS apps respond
//            intent.putExtra("sms_body", message);
//            if (intent.resolveActivity(getActivity().getPackageManager()) != null) {
//                startActivity(intent);
//            }

            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("sms:" + member.mobilePhone));
            intent.putExtra("sms_body", message);
            startActivity(intent);

            dismiss();
        }
    }


}
