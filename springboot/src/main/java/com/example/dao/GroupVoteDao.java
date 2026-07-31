package com.example.dao;

import com.example.entity.GroupVote;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface GroupVoteDao extends Mapper<GroupVote> {
    
    @Select("SELECT * FROM group_vote WHERE group_id = #{groupId} ORDER BY create_time DESC")
    List<GroupVote> findByGroupId(Integer groupId);
}
