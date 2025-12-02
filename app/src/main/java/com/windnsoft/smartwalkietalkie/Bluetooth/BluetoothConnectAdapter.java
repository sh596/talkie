package com.windnsoft.smartwalkietalkie.Bluetooth;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.windnsoft.smartwalkietalkie.Channels.ChannelListViewHolder;
import com.windnsoft.smartwalkietalkie.Channels.ChannelsEntity;
import com.windnsoft.smartwalkietalkie.Channels.OnClickChannelChangeListener;
import com.windnsoft.smartwalkietalkie.R;

import java.util.ArrayList;
import java.util.Objects;

public class BluetoothConnectAdapter extends RecyclerView.Adapter<BluetoothConnectAdapter.DeviceVH> {

    private ArrayList<BluetoothData> items;
    private OnPositionClickListener listener;


    public BluetoothConnectAdapter(ArrayList<BluetoothData> items, OnPositionClickListener listener) {
        this.items = items;
        this.listener=listener;
    }

    @NonNull
    @Override
    public DeviceVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_bluetooth, parent, false);
        return new DeviceVH(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull DeviceVH holder, @SuppressLint("RecyclerView") int position) {
        BluetoothData d = items.get(position);
        holder.name.setText(d.getName() != null ? d.getName() : "(no name)");
        holder.addr.setText(d.getId());
        if(BleClient.getInstance().getGatt() != null){
            if(Objects.equals(BleClient.getInstance().getGatt().getDevice().getAddress(), d.getId())){
                holder.button.setText("해제");
            }else {
                holder.button.setText("연결");
            }
        }else {
            holder.button.setText("연결");
        }
        holder.button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onClick(position);
            }
        });
//        holder.rssi.setText(String.valueOf(d.getRssi()));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
    class DeviceVH extends RecyclerView.ViewHolder {
        TextView name, addr, rssi;
        Button button;
        DeviceVH(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvName);
            addr = itemView.findViewById(R.id.tvAddress);
            button = itemView.findViewById(R.id.btnConnect);
        }
    }
}
