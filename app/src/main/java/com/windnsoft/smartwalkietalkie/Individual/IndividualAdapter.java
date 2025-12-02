package com.windnsoft.smartwalkietalkie.Individual;

import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.windnsoft.smartwalkietalkie.R;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;

import java.util.List;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class IndividualAdapter extends RecyclerView.Adapter {

    private List<UserEntity> items;
    private OnClickIndividualUserListener listener;

    IndividualAdapter(List<UserEntity> list) {
        this.items = list;
    }

    public void setList(List<UserEntity> list) {
        items = list;
        notifyDataSetChanged();
    }

    public void setListener(OnClickIndividualUserListener listener) {
        this.listener = listener;
    }

    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_individual, parent, false);
        return new IndividualViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder viewHolder, int position) {
        final UserEntity user = items.get(position);
        IndividualViewHolder holder = (IndividualViewHolder) viewHolder;
        holder.name.setText(String.valueOf(user.user_nickname));
        holder.view.setTag(R.id.TagUserEntity, user);
        holder.button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (listener != null)
                    listener.onClick(user);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }


}
