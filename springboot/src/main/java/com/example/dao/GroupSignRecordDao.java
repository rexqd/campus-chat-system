package com.example.dao;

import com.example.entity.GroupSignRecord;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface GroupSignRecordDao extends Mapper<GroupSignRecord> {

    @Select("SELECT * FROM group_sign_record WHERE task_id = #{taskId} ORDER BY sign_time ASC")
    List<GroupSignRecord> findByTaskId(Integer taskId);

    @Select("SELECT * FROM group_sign_record WHERE task_id = #{taskId} AND user_id = #{userId} LIMIT 1")
    GroupSignRecord findByTaskIdAndUserId(Integer taskId, Integer userId);
}

