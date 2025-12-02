package com.windnsoft.smartwalkietalkie.Channels;

import androidx.recyclerview.widget.RecyclerView;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import com.windnsoft.smartwalkietalkie.R;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class ChannelListViewHolder extends RecyclerView.ViewHolder {
    public View view;
    public TextView channelNumber;
    public TextView channelTitle;
    public ImageView lock;
    public Button btnChange;

    public ChannelListViewHolder(View itemView) {
        super(itemView);
        view = itemView;
        channelNumber = (TextView) itemView.findViewById(R.id.channelsIdTxt);
        channelTitle = (TextView) itemView.findViewById(R.id.channelsTitleTxt);
        lock = (ImageView) itemView.findViewById(R.id.channelsLockImg);
//        btnChange = (Button) itemView.findViewById(R.id.btnChanenlChange);
    }
}
