package com.windnsoft.smartwalkietalkie.Users;

import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.windnsoft.smartwalkietalkie.R;

import java.util.List;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class UsersInChannelAdapter extends RecyclerView.Adapter {

    private List<UserEntity> items;

    UsersInChannelAdapter(List<UserEntity> list) {
        this.items = list;
    }

    public void setList(List<UserEntity> list) {
        items = list;
        notifyDataSetChanged();
    }

    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_users_in_channel, parent, false);
        return new UsersInChannelViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder viewHolder, int position) {
        final UserEntity user = items.get(position);
        UsersInChannelViewHolder holder = (UsersInChannelViewHolder) viewHolder;
        holder.name.setText(String.valueOf(user.user_nickname));
        holder.image.setVisibility(user.onCall ? View.VISIBLE : View.INVISIBLE);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}
