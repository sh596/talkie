package com.windnsoft.smartwalkietalkie.Channels;

import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.windnsoft.smartwalkietalkie.R;

import java.util.ArrayList;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class ChannelListAdapter extends RecyclerView.Adapter {

    private ArrayList<ChannelsEntity> items;
    private OnClickChannelChangeListener onClickChangeListener;

    ChannelListAdapter(ArrayList<ChannelsEntity> list, OnClickChannelChangeListener listener) {
        if (list == null || listener == null) {
            throw new IllegalArgumentException("items data must not be null");
        }
        this.items = list;
        this.onClickChangeListener = listener;
    }

    public void setList(ArrayList<ChannelsEntity> list) {
        items = list;
        notifyDataSetChanged();
    }

    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_channels, parent, false);
        return new ChannelListViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder viewHolder, int position) {
        final ChannelsEntity channel = items.get(position);
        ChannelListViewHolder holder = (ChannelListViewHolder) viewHolder;
        holder.channelNumber.setText(String.valueOf(channel.channel_number));
        holder.channelTitle.setText(channel.channel_title);
        if (channel.channel_pw == null || channel.channel_pw.equals(""))
            holder.lock.setVisibility(View.INVISIBLE);
        else
            holder.lock.setVisibility(View.VISIBLE);
//        holder.btnChange.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View v) {
//                onClickChangeListener.changeChannel(channel.channel_number+"");
//            }
//        });
        holder.view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (onClickChangeListener != null)
                    onClickChangeListener.changeChannel(channel);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}
