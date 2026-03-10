package com.windnsoft.smartwalkietalkie.Talkie;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.windnsoft.smartwalkietalkie.Bluetooth.OnPositionClickListener;
import com.windnsoft.smartwalkietalkie.R;

import java.util.ArrayList;

public class TrafficTipAdapter extends RecyclerView.Adapter<TrafficTipAdapter.DeviceVH> {

    private ArrayList<TrafficTipData> items;


    public TrafficTipAdapter(ArrayList<TrafficTipData> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public DeviceVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_traffic_tip, parent, false);
        return new DeviceVH(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull DeviceVH holder, @SuppressLint("RecyclerView") int position) {
        TrafficTipData s = items.get(position);
        holder.region.setText(s.getRegion());
        holder.number.setText(s.getNumber());
        holder.radio.setText(s.getRadio());

        holder.number.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String phoneNumber = s.getNumber();
                if (phoneNumber != null && !phoneNumber.equals("전화번호")) {
                    Intent intent = new Intent(Intent.ACTION_DIAL);
                    intent.setData(Uri.parse("tel:" + phoneNumber));
                    v.getContext().startActivity(intent);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
    class DeviceVH extends RecyclerView.ViewHolder {
        TextView region;
        TextView number;
        TextView radio;
        DeviceVH(View itemView) {
            super(itemView);
            region = itemView.findViewById(R.id.trafficTipRegion);
            number = itemView.findViewById(R.id.trafficTipNumber);
            radio = itemView.findViewById(R.id.trafficTipRadio);
        }
    }
}
