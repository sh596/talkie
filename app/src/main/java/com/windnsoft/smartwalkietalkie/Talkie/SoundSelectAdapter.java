package com.windnsoft.smartwalkietalkie.Talkie;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.windnsoft.smartwalkietalkie.Bluetooth.BleClient;
import com.windnsoft.smartwalkietalkie.Bluetooth.OnPositionClickListener;
import com.windnsoft.smartwalkietalkie.R;

import java.util.ArrayList;
import java.util.Objects;

public class SoundSelectAdapter extends RecyclerView.Adapter<SoundSelectAdapter.DeviceVH> {

    private ArrayList<SoundData> items;
    private OnPositionClickListener listener;


    public SoundSelectAdapter(ArrayList<SoundData> items, OnPositionClickListener listener) {
        this.items = items;
        this.listener=listener;
    }

    @NonNull
    @Override
    public DeviceVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_sound, parent, false);
        return new DeviceVH(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull DeviceVH holder, @SuppressLint("RecyclerView") int position) {
        SoundData s = items.get(position);

        holder.name.setText(s.getName() != null ? s.getName() : "(no name)");
        holder.button.setChecked(s.isSelected());
        holder.itemView.setOnClickListener(new View.OnClickListener() {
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
        TextView name;
        RadioButton button;
        DeviceVH(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvSoundName);
            button = itemView.findViewById(R.id.radioButtonSound);
        }
    }
}
