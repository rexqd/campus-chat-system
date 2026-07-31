package com.example.dao;

import com.example.entity.GroupMember;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface GroupMemberDao extends Mapper<GroupMember> {
    
    @Select("SELECT * FROM group_member WHERE group_id = #{groupId}")
    List<GroupMember> findByGroupId(Integer groupId);
    
    @Select("SELECT * FROM group_member WHERE user_id = #{userId}")
    List<GroupMember> findByUserId(Integer userId);

    @Select("SELECT * FROM group_member WHERE group_id = #{groupId} AND user_id = #{userId} LIMIT 1")
    GroupMember findByGroupIdAndUserId(@Param("groupId") Integer groupId, @Param("userId") Integer userId);
    
    @Delete("DELETE FROM group_member WHERE group_id = #{groupId}")
    void deleteByGroupId(Integer groupId);
    
    @Delete("DELETE FROM group_member WHERE group_id = #{groupId} AND user_id = #{userId}")
    void deleteByGroupIdAndUserId(Integer groupId, Integer userId);
    
    @Update("UPDATE group_member SET is_admin = #{isAdmin} WHERE group_id = #{groupId} AND user_id = #{userId}")
    void setAdmin(@Param("groupId") Integer groupId, @Param("userId") Integer userId, @Param("isAdmin") Integer isAdmin);
    
    @Update("UPDATE group_member SET is_muted = #{isMuted}, muted_by = #{mutedBy}, muted_time = #{mutedTime} WHERE group_id = #{groupId} AND user_id = #{userId}")
    void setMute(@Param("groupId") Integer groupId, @Param("userId") Integer userId, @Param("isMuted") Integer isMuted, @Param("mutedBy") String mutedBy, @Param("mutedTime") String mutedTime);
}
