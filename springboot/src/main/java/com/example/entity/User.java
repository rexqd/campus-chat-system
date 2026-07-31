package com.example.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import javax.persistence.*;

@Table(name = "user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "name")
    private String name;
    @Column(name = "password")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    @Column(name = "sex")
    private String sex;
    @Column(name = "age")
    private Integer age;
    @Column(name = "phone")
    private String phone;
    @Column(name = "role")
    private String role;
    @Column(name = "avatar")
    private String avatar;
    @Column(name = "status")
    private String status;  // 在线状态：ONLINE-在线, OFFLINE-离线, BUSY-忙碌, INVISIBLE-隐身
    
    @Column(name = "sound_notify")
    private Integer soundNotify;  // 声音提醒 0-关闭 1-开启
    
    @Column(name = "vibrate_notify")
    private Integer vibrateNotify;  // 震动提醒 0-关闭 1-开启
    
    @Column(name = "dnd_mode")
    private Integer dndMode;  // 免打扰模式 0-关闭 1-开启
    
    @Column(name = "dnd_start_time")
    private String dndStartTime;  // 免打扰开始时间 HH:mm
    
    @Column(name = "dnd_end_time")
    private String dndEndTime;  // 免打扰结束时间 HH:mm
    
    @Transient
    private String token;
    @Transient
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String verCode;
    @Transient
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String newPassword;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = sex;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getVerCode() {
        return verCode;
    }

    public void setVerCode(String verCode) {
        this.verCode = verCode;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getSoundNotify() {
        return soundNotify;
    }

    public void setSoundNotify(Integer soundNotify) {
        this.soundNotify = soundNotify;
    }

    public Integer getVibrateNotify() {
        return vibrateNotify;
    }

    public void setVibrateNotify(Integer vibrateNotify) {
        this.vibrateNotify = vibrateNotify;
    }

    public Integer getDndMode() {
        return dndMode;
    }

    public void setDndMode(Integer dndMode) {
        this.dndMode = dndMode;
    }

    public String getDndStartTime() {
        return dndStartTime;
    }

    public void setDndStartTime(String dndStartTime) {
        this.dndStartTime = dndStartTime;
    }

    public String getDndEndTime() {
        return dndEndTime;
    }

    public void setDndEndTime(String dndEndTime) {
        this.dndEndTime = dndEndTime;
    }
}
