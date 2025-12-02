package com.windnsoft.smartwalkietalkie.Users;

import androidx.recyclerview.widget.RecyclerView;
import android.view.View;
import android.widget.TextView;
import android.widget.ToggleButton;

import com.windnsoft.smartwalkietalkie.R;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class UsersInChannelViewHolder extends RecyclerView.ViewHolder {
    public View view;
    public TextView name;
    public ToggleButton isConnected;

    public UsersInChannelViewHolder(View itemView) {
        super(itemView);
        view = itemView;
        name = (TextView) itemView.findViewById(R.id.ucNametxt);
        isConnected = (ToggleButton) itemView.findViewById(R.id.ucIsConnetedBt);
    }
}
