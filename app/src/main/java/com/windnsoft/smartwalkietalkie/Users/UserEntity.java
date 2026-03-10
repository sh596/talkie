package com.windnsoft.smartwalkietalkie.Users;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import java.io.Serializable;
import java.sql.Date;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class UserEntity implements Parcelable {
    public long id;
    public String user_name;
    public String user_phone_number;
    public String user_device;
    public String user_pw;
    public String user_authority;
    public String user_nickname;
    public String user_picture;
    public Date user_join_time;
    public String fms_token;
    public String ifkey;
    public Boolean onCall;
    public Boolean forbidden;
    public Boolean nochannel;
    public float lng;
    public float lat;

    public UserEntity() {
    }


    protected UserEntity(Parcel in) {
        id = in.readLong();
        user_name = in.readString();
        user_phone_number = in.readString();
        user_device = in.readString();
        user_pw = in.readString();
        user_authority = in.readString();
        user_nickname = in.readString();
        user_picture = in.readString();
        fms_token = in.readString();
        ifkey = in.readString();
        byte tmpForbidden = in.readByte();
        forbidden = tmpForbidden == 0 ? null : tmpForbidden == 1;
        byte tmpNochannel = in.readByte();
        nochannel = tmpNochannel == 0 ? null : tmpNochannel == 1;
        byte tmpOnCall = in.readByte();
        onCall = tmpOnCall == 0 ? null : tmpOnCall == 1;
        lng = in.readFloat();
        lat = in.readFloat();
    }

    public static final Creator<UserEntity> CREATOR = new Creator<UserEntity>() {
        @Override
        public UserEntity createFromParcel(Parcel in) {
            return new UserEntity(in);
        }

        @Override
        public UserEntity[] newArray(int size) {
            return new UserEntity[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeLong(this.id);
        dest.writeString(this.user_name);
        dest.writeString(this.user_phone_number);
        dest.writeString(this.user_device);
        dest.writeString(this.user_pw);
        dest.writeString(this.user_authority);
        dest.writeString(this.user_nickname);
        dest.writeString(this.user_picture);
        dest.writeSerializable(this.user_join_time);
        dest.writeString(this.fms_token);
        dest.writeString(this.ifkey);
        dest.writeByte(this.forbidden ? (byte) 1 : (byte) 0);
        dest.writeByte(this.nochannel ? (byte) 1 : (byte) 0);
        dest.writeByte(this.onCall ? (byte) 1 : (byte) 0);
        dest.writeFloat(this.lng);
        dest.writeFloat(this.lat);
    }
}
