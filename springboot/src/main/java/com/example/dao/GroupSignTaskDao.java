package com.example.dao;

import com.example.entity.GroupSignTask;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface GroupSignTaskDao extends Mapper<GroupSignTask> {

    @Select("SELECT * FROM group_sign_task WHERE group_id = #{groupId} ORDER BY create_time DESC")
    List<GroupSignTask> findByGroupId(Integer groupId);

    @Select("SELECT * FROM group_sign_task WHERE group_id = #{groupId} AND status = 0 ORDER BY create_time DESC LIMIT 1")
    GroupSignTask findCurrentByGroupId(Integer groupId);

    @Update("UPDATE group_sign_task SET status = 1 WHERE id = #{taskId}")
    void endTask(Integer taskId);
}

