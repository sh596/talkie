package com.windnsoft.smartwalkietalkie.SocketControl;

import com.windnsoft.smartwalkietalkie.Users.UserEntity;

import java.util.List;

public class OperatorEntity {
    public int code;
    public UserEntity user;
    public String cid;
    public Integer chUs; //channel users
    public String spd; // speed
    public List<UserEntity> chUserInfo; // channel user info
    public Integer time; // publish time remain
    public Boolean blu; //bluetooth
    public Boolean ear; //earphone
    public Long indiUid; //개별 상대
    public String address;
    public Boolean onCall;


    public OperatorEntity(int code){
        this.code = code;
    }
    public OperatorEntity(){}
}
