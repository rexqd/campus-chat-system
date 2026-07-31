package com.example.dao;

import com.example.entity.VoteOption;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface VoteOptionDao extends Mapper<VoteOption> {
    
    @Select("SELECT * FROM vote_option WHERE vote_id = #{voteId} ORDER BY option_order")
    List<VoteOption> findByVoteId(Integer voteId);
    
    @Update("UPDATE vote_option SET vote_count = vote_count + 1 WHERE id = #{optionId}")
    void incrementVoteCount(@Param("optionId") Integer optionId);
}
