package com.example.entity;

import javax.persistence.*;

/**
 * 群公告实体类
 */
@Table(name = "group_announcement")
public class GroupAnnouncement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    /** 群聊ID */
    @Column(name = "group_id")
    private Integer groupId;
    
    /** 公告标题 */
    @Column(name = "title")
    private String title;
    
    /** 公告内容 */
    @Column(name = "content")
    private String content;
    
    /** 创建者ID */
    @Column(name = "creator_id")
    private Integer creatorId;
    
    /** 创建者姓名 */
    @Column(name = "creator_name")
    private String creatorName;
    
    /** 创建时间 */
    @Column(name = "create_time")
    private String createTime;
    
    /** 更新时间 */
    @Column(name = "update_time")
    private String updateTime;
    
    /** 是否置顶 */
    @Column(name = "is_top")
    private Integer isTop;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getGroupId() {
        return groupId;
    }

    public void setGroupId(Integer groupId) {
        this.groupId = groupId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getCreatorId() {
        return creatorId;
    }

    public void setCreatorId(Integer creatorId) {
        this.creatorId = creatorId;
    }

    public String getCreatorName() {
        return creatorName;
    }

    public void setCreatorName(String creatorName) {
        this.creatorName = creatorName;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getIsTop() {
        return isTop;
    }

    public void setIsTop(Integer isTop) {
        this.isTop = isTop;
    }
}
