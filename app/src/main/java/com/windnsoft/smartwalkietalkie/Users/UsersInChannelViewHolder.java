package com.windnsoft.smartwalkietalkie.Users;

import androidx.recyclerview.widget.RecyclerView;

import android.media.Image;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.ToggleButton;

import com.windnsoft.smartwalkietalkie.R;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class UsersInChannelViewHolder extends RecyclerView.ViewHolder {
    public View view;
    public TextView name;
    public ImageView image;
    public ToggleButton isConnected;

    public UsersInChannelViewHolder(View itemView) {
        super(itemView);
        view = itemView;
        name = (TextView) itemView.findViewById(R.id.ucNametxt);
        image = (ImageView) itemView.findViewById(R.id.isCallImage);
        isConnected = (ToggleButton) itemView.findViewById(R.id.btnIsConneted);
    }
}
