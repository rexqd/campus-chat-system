package com.example.dao;

import com.example.entity.VoteRecord;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface VoteRecordDao extends Mapper<VoteRecord> {
    
    @Select("SELECT * FROM vote_record WHERE vote_id = #{voteId}")
    List<VoteRecord> findByVoteId(Integer voteId);
    
    @Select("SELECT * FROM vote_record WHERE vote_id = #{voteId} AND user_id = #{userId}")
    VoteRecord findByVoteIdAndUserId(Integer voteId, Integer userId);
}
