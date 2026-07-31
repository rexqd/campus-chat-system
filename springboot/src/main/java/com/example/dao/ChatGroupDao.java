package com.example.dao;

import com.example.entity.ChatGroup;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface ChatGroupDao extends Mapper<ChatGroup> {
    
    @Select("SELECT * FROM chat_group WHERE creator_id = #{creatorId} ORDER BY create_time DESC")
    List<ChatGroup> findByCreatorId(Integer creatorId);
    
    @Select("SELECT DISTINCT cg.* FROM chat_group cg " +
            "LEFT JOIN group_member gm ON cg.id = gm.group_id " +
            "WHERE gm.user_id = #{userId} OR cg.id = 1 " +
            "ORDER BY cg.create_time DESC")
    List<ChatGroup> findByUserId(Integer userId);
}
