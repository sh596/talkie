package com.windnsoft.smartwalkietalkie.Individual;

import androidx.recyclerview.widget.RecyclerView;
import android.view.View;
import android.widget.TextView;

import com.windnsoft.smartwalkietalkie.R;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class IndividualViewHolder extends RecyclerView.ViewHolder {
    public View view;
    public TextView name;
    public TextView button;

    public IndividualViewHolder(View itemView) {
        super(itemView);
        view = itemView;
        name = (TextView) itemView.findViewById(R.id.indiNametxt);
        button = (TextView) itemView.findViewById(R.id.indiConnBtn);
    }
}
