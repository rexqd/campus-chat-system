package com.example.dao;

import com.example.entity.GroupAnnouncement;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface GroupAnnouncementDao extends Mapper<GroupAnnouncement> {

    /**
     * 根据群聊ID查询公告列表（按置顶和时间排序）
     */
    @Select("SELECT * FROM group_announcement WHERE group_id = #{groupId} ORDER BY is_top DESC, create_time DESC")
    List<GroupAnnouncement> findByGroupId(@Param("groupId") Integer groupId);
    
    /**
     * 获取群聊最新公告
     */
    @Select("SELECT * FROM group_announcement WHERE group_id = #{groupId} ORDER BY is_top DESC, create_time DESC LIMIT 1")
    GroupAnnouncement findLatestByGroupId(@Param("groupId") Integer groupId);
}
