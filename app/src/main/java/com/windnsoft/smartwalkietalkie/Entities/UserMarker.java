package com.windnsoft.smartwalkietalkie.Entities;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.cardview.widget.CardView;

import com.naver.maps.map.NaverMap;
import com.naver.maps.map.overlay.Marker;
import com.naver.maps.map.overlay.OverlayImage;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.R;


public class UserMarker {
    public enum MarkerType{
        My,
        Other,
        Talking
    }

    private Long id;
    private Marker marker;
    private View view;

    public UserMarker(Long id, Marker marker, LayoutInflater layoutInflater) {
        this.id = id;
        this.marker = marker;
        this.view = layoutInflater.inflate(R.layout.marker_profile, null);;
    }

    public void setMarkerColor(MarkerType type){
        if(type == MarkerType.Talking){
            ((ImageView)view.findViewById(R.id.markerIcon)).setColorFilter(Color.parseColor("#1DA558"));
            ((CardView)view.findViewById(R.id.markerCard)).setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FCCC00")));
        }else if(type == MarkerType.Other){
            ((ImageView)view.findViewById(R.id.markerIcon)).setColorFilter(Color.parseColor("#FF3B3B"));
            ((CardView)view.findViewById(R.id.markerCard)).setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#ffffff")));
        }else{
            ((ImageView)view.findViewById(R.id.markerIcon)).setColorFilter(Color.parseColor("#3B76FF"));
            ((CardView)view.findViewById(R.id.markerCard)).setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#ffffff")));
        }
    }

    public void showMarker(NaverMap map){
        marker.setIcon(OverlayImage.fromView(view));
        marker.setMap(map);
    }

    public void hideMarker(){
        marker.setMap(null);
    }

    public Long getId() {
        return id;
    }
    public void setId(Long id){
        this.id = id;
    }

    public Marker getMarker() {
        return marker;
    }

    public void setMarker(Marker marker) {
        this.marker = marker;
    }

    public View getView() {
        return view;
    }

    public void setView(View view) {
        this.view = view;
    }
}